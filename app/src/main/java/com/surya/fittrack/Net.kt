package com.surya.fittrack

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

object Net {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    // ---- on-device barcode (offline) ----
    suspend fun scanBarcode(file: File): String? = withContext(Dispatchers.IO) {
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext null
        val image = InputImage.fromBitmap(bmp, 0)
        val scanner = BarcodeScanning.getClient()
        try {
            val codes = Tasks.await(scanner.process(image))
            codes.firstOrNull()?.rawValue
        } catch (e: Exception) {
            null
        } finally {
            scanner.close()
        }
    }

    // ---- OpenFoodFacts lookup (needs internet) ----
    suspend fun lookupBarcode(code: String): DetectedFood? = withContext(Dispatchers.IO) {
        val url = "https://world.openfoodfacts.org/api/v2/product/$code.json?fields=product_name,nutriments,serving_size"
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val root = json.parseToJsonElement(resp.body!!.string()).jsonObject
                if (root["status"]?.jsonPrimitive?.contentOrNull != "1") return@withContext null
                val product = root["product"]?.jsonObject ?: return@withContext null
                val nu = product["nutriments"]?.jsonObject ?: JsonObject(emptyMap())
                val name = product["product_name"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "Item $code"
                val perServ = nu["energy-kcal_serving"] != null
                fun g(k: String): Int {
                    val key = if (perServ) "${k}_serving" else "${k}_100g"
                    return (nu[key]?.jsonPrimitive?.doubleOrNull ?: 0.0).let { Math.round(it).toInt() }
                }
                val cal = (nu[if (perServ) "energy-kcal_serving" else "energy-kcal_100g"]
                    ?.jsonPrimitive?.doubleOrNull ?: 0.0).let { Math.round(it).toInt() }
                val serving = if (perServ)
                    (product["serving_size"]?.jsonPrimitive?.contentOrNull ?: "1 serving")
                else "per 100 g"
                DetectedFood(name, cal, g("proteins"), g("carbohydrates"), g("fat"), serving)
            }
        } catch (e: Exception) {
            null
        }
    }

    private const val FOOD_PROMPT =
        "Identify each distinct food in this image and estimate the macros for the portion visible. " +
            "Reply ONLY with a JSON array, no prose, each element: " +
            "{\"name\":string,\"calories\":number,\"protein_g\":number,\"carbs_g\":number,\"fat_g\":number,\"serving\":string}."

    suspend fun analyzePhoto(file: File, base: String, apiKey: String, model: String, hint: String = ""): List<DetectedFood> =
        analyzeBytes(file.readBytes(), "image/jpeg", base, apiKey, model, hint)

    /** Analyse an image the user picked from the gallery (content Uri). */
    suspend fun analyzeImageUri(ctx: Context, uri: Uri, base: String, apiKey: String, model: String, hint: String = ""): List<DetectedFood> =
        withContext(Dispatchers.IO) {
            val (bytes, mime) = readImage(ctx, uri)
            analyzeBytes(bytes, mime, base, apiKey, model, hint)
        }

    private suspend fun analyzeBytes(bytes: ByteArray, mime: String, base: String, apiKey: String, model: String, hint: String): List<DetectedFood> {
        val prompt = if (hint.isBlank()) FOOD_PROMPT
            else "$FOOD_PROMPT The user says the detection was wrong and the food actually is: \"$hint\". " +
                "Trust this correction, identify accordingly and estimate the macros for the portion visible."
        return parseFoodJson(chatVision(base, apiKey, model, prompt, bytes, mime))
    }

    private fun readImage(ctx: Context, uri: Uri): Pair<ByteArray, String> {
        val mime = (ctx.contentResolver.getType(uri) ?: "image/jpeg").let {
            if (it.startsWith("image/")) it else "image/jpeg"
        }
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw RuntimeException("Couldn't read the selected image")
        return bytes to mime
    }

    private const val ROUTINE_SCHEMA =
        "{\"name\":string,\"days\":[{\"label\":string,\"exercises\":" +
            "[{\"name\":string,\"sets\":number,\"reps\":string,\"notes\":string}]}]}"

    /** Generate a routine from a free-text requirement. */
    suspend fun buildRoutine(requirement: String, base: String, apiKey: String, model: String): Routine? {
        val prompt = "Create a workout routine for this requirement: $requirement. " +
            "Reply ONLY with JSON, no prose: $ROUTINE_SCHEMA. " +
            "Keep it realistic and concise, 3-6 exercises per day, use the number of days the user asked for."
        return parseRoutine(chatText(base, apiKey, model, prompt))
    }

    /** Extract a routine from a photo/screenshot of a workout plan. */
    suspend fun extractRoutineFromImageUri(ctx: Context, uri: Uri, base: String, apiKey: String, model: String): Routine? =
        withContext(Dispatchers.IO) {
            val (bytes, mime) = readImage(ctx, uri)
            val prompt = "This image shows a workout plan or routine. Extract it faithfully as JSON, " +
                "no prose: $ROUTINE_SCHEMA."
            parseRoutine(chatVision(base, apiKey, model, prompt, bytes, mime))
        }

    // ---- OpenAI-compatible chat (works with OpenRouter, Groq, Ollama, etc.) ----
    private suspend fun chatText(base: String, apiKey: String, model: String, prompt: String): String =
        chat(base, apiKey, model, buildJsonArray {
            add(buildJsonObject { put("role", "user"); put("content", prompt) })
        })

    private suspend fun chatVision(base: String, apiKey: String, model: String, prompt: String, bytes: ByteArray, mime: String): String {
        val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        return chat(base, apiKey, model, buildJsonArray {
            add(buildJsonObject {
                put("role", "user")
                put("content", buildJsonArray {
                    add(buildJsonObject { put("type", "text"); put("text", prompt) })
                    add(buildJsonObject {
                        put("type", "image_url")
                        put("image_url", buildJsonObject { put("url", dataUrl) })
                    })
                })
            })
        })
    }

    private suspend fun chat(base: String, apiKey: String, model: String, messages: JsonArray): String =
        withContext(Dispatchers.IO) {
            val body = buildJsonObject {
                put("model", model)
                put("messages", messages)
                put("temperature", 0.3)
            }.toString()
            val url = base.trimEnd('/') + "/chat/completions"
            val builder = Request.Builder().url(url)
                .post(body.toRequestBody("application/json".toMediaType()))
                .addHeader("X-Title", "FitTrack")
            if (apiKey.isNotBlank()) builder.addHeader("Authorization", "Bearer $apiKey")
            client.newCall(builder.build()).execute().use { resp ->
                val text = resp.body?.string() ?: ""
                if (!resp.isSuccessful) throw RuntimeException("HTTP ${resp.code}: ${text.take(160)}")
                val root = json.parseToJsonElement(text).jsonObject
                root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull ?: ""
            }
        }

    private fun parseRoutine(txt: String): Routine? {
        var s = txt.replace("```json", "", ignoreCase = true).replace("```", "").trim()
        val a = s.indexOf('{'); val b = s.lastIndexOf('}')
        if (a >= 0 && b > a) s = s.substring(a, b + 1)
        return try {
            val o = json.parseToJsonElement(s).jsonObject
            val name = o["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "Routine"
            val days = o["days"]?.jsonArray?.map { dEl ->
                val d = dEl.jsonObject
                val label = d["label"]?.jsonPrimitive?.contentOrNull ?: "Day"
                val ex = d["exercises"]?.jsonArray?.map { eEl ->
                    val e = eEl.jsonObject
                    Exercise(
                        e["name"]?.jsonPrimitive?.contentOrNull ?: "Exercise",
                        e["sets"]?.jsonPrimitive?.intOrNull
                            ?: e["sets"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 3,
                        e["reps"]?.jsonPrimitive?.contentOrNull ?: "10",
                        e["notes"]?.jsonPrimitive?.contentOrNull ?: ""
                    )
                }?.toMutableList() ?: mutableListOf()
                WorkoutDay(label, ex)
            }?.toMutableList() ?: mutableListOf()
            if (days.isEmpty()) null else Routine(name, days)
        } catch (e: Exception) {
            null
        }
    }

    private fun parseFoodJson(txt: String): List<DetectedFood> {
        var s = txt.replace("```json", "", ignoreCase = true).replace("```", "").trim()
        val a = s.indexOf('['); val b = s.lastIndexOf(']')
        if (a >= 0 && b > a) s = s.substring(a, b + 1)
        return try {
            val arr: JsonArray = json.parseToJsonElement(s).jsonArray
            arr.mapNotNull { el ->
                val o = el.jsonObject
                fun num(k: String) = (o[k]?.jsonPrimitive?.doubleOrNull ?: 0.0).let { Math.round(it).toInt() }
                val cal = num("calories")
                if (cal <= 0) null
                else DetectedFood(
                    o["name"]?.jsonPrimitive?.contentOrNull ?: "Food",
                    cal, num("protein_g"), num("carbs_g"), num("fat_g"),
                    o["serving"]?.jsonPrimitive?.contentOrNull ?: "1 serving"
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
