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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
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

    // ---- Gemini photo analysis (needs internet + user key) ----
    suspend fun analyzePhoto(file: File, apiKey: String, model: String): List<DetectedFood> =
        analyzeBytes(file.readBytes(), "image/jpeg", apiKey, model)

    /** Analyse an image the user picked from the gallery (content Uri). */
    suspend fun analyzeImageUri(ctx: Context, uri: Uri, apiKey: String, model: String): List<DetectedFood> =
        withContext(Dispatchers.IO) {
            val mime = ctx.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw RuntimeException("Couldn't read the selected image")
            analyzeBytes(bytes, if (mime.startsWith("image/")) mime else "image/jpeg", apiKey, model)
        }

    private suspend fun analyzeBytes(bytes: ByteArray, mime: String, apiKey: String, model: String): List<DetectedFood> =
        withContext(Dispatchers.IO) {
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val prompt = "Identify each distinct food in this image and estimate the macros for the " +
                "portion visible. Reply ONLY with a JSON array, no prose, each element: " +
                "{\"name\":string,\"calories\":number,\"protein_g\":number,\"carbs_g\":number," +
                "\"fat_g\":number,\"serving\":string}."
            val body = buildJsonObject {
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", prompt) })
                            add(buildJsonObject {
                                put("inline_data", buildJsonObject {
                                    put("mime_type", mime)
                                    put("data", b64)
                                })
                            })
                        })
                    })
                })
            }.toString()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
            val req = Request.Builder().url(url)
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string() ?: return@withContext emptyList()
                if (!resp.isSuccessful) throw RuntimeException("HTTP ${resp.code}: ${text.take(140)}")
                val root = json.parseToJsonElement(text).jsonObject
                val parts = root["candidates"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
                val out = StringBuilder()
                parts?.forEach { out.append(it.jsonObject["text"]?.jsonPrimitive?.contentOrNull ?: "") }
                parseFoodJson(out.toString())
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
