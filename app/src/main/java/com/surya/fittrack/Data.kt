package com.surya.fittrack

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

@Serializable
data class Food(
    val n: String,
    val cal: Int,
    val p: Int,
    val c: Int,
    val f: Int,
    val s: String,
    val k: List<String> = emptyList()
)

@Serializable
data class LogItem(val n: String, val cal: Int, val p: Int, val c: Int, val f: Int, val meal: String)

@Serializable
data class DayData(val log: MutableList<LogItem> = mutableListOf(), var water: Int = 0, var steps: Int = 0)

@Serializable
data class WeightEntry(val d: String, var kg: Double)

@Serializable
data class Goals(
    var cal: Int = 2000,
    var p: Int = 120,
    var c: Int = 220,
    var f: Int = 60,
    var wGoal: Double? = null,
    var stepGoal: Int = 8000
)

@Serializable
data class Exercise(val name: String, val sets: Int = 3, val reps: String = "10", val notes: String = "")

@Serializable
data class WorkoutDay(val label: String, val exercises: MutableList<Exercise> = mutableListOf())

@Serializable
data class Routine(val name: String, val days: MutableList<WorkoutDay> = mutableListOf())

@Serializable
data class AppState(
    val goals: Goals = Goals(),
    val custom: MutableList<Food> = mutableListOf(),
    val days: MutableMap<String, DayData> = mutableMapOf(),
    val weights: MutableList<WeightEntry> = mutableListOf(),
    val routines: MutableList<Routine> = mutableListOf(),
    val recent: MutableList<Food> = mutableListOf(),
    var heightCm: Double? = null,
    var stepBaseline: Int = -1,
    var stepBaseDate: String = "",
    var reminderOn: Boolean = false,
    var reminderHour: Int = 20,
    var aiBase: String = "https://generativelanguage.googleapis.com/v1beta/openai",
    var aiKey: String = "",
    var aiModel: String = "gemma-4-26b-a4b-it"
)

object FoodDb {
    val items = listOf(
        Food("Idli (2 pcs)", 116, 4, 24, 1, "2 pieces", listOf("idli", "idly")),
        Food("Masala Dosa", 290, 6, 40, 12, "1 dosa", listOf("masala dosa", "dosa")),
        Food("Plain Dosa", 168, 4, 28, 4, "1 dosa", listOf("plain dosa", "dosa")),
        Food("Poha", 206, 4, 38, 5, "1 bowl", listOf("poha")),
        Food("Upma", 250, 6, 40, 8, "1 bowl", listOf("upma")),
        Food("Roti / Chapati", 104, 3, 18, 2, "1 roti", listOf("roti", "chapati", "chapathi", "phulka")),
        Food("Rice (cooked)", 206, 4, 45, 0, "1 cup", listOf("rice", "cooked rice", "white rice", "steamed rice")),
        Food("Dal (toor/moong)", 180, 9, 25, 4, "1 bowl", listOf("dal", "daal", "dhal", "toor dal", "moong dal", "lentil")),
        Food("Rajma", 215, 12, 32, 4, "1 bowl", listOf("rajma", "kidney beans")),
        Food("Chole", 245, 11, 33, 8, "1 bowl", listOf("chole", "chana", "chickpea curry", "chana masala")),
        Food("Paneer (100g)", 265, 18, 4, 21, "100 g", listOf("paneer", "cottage cheese")),
        Food("Curd / Dahi", 98, 5, 7, 5, "1 cup", listOf("curd", "dahi", "yogurt", "yoghurt")),
        Food("Egg (boiled)", 78, 6, 1, 5, "1 egg", listOf("egg", "boiled egg", "eggs")),
        Food("Egg (omelette)", 154, 11, 1, 12, "2 eggs", listOf("omelette", "omelet")),
        Food("Chicken curry", 280, 27, 6, 16, "1 bowl", listOf("chicken curry", "chicken masala", "chicken gravy")),
        Food("Grilled chicken", 165, 31, 0, 4, "100 g", listOf("grilled chicken", "chicken breast", "chicken")),
        Food("Fish fry", 220, 22, 8, 11, "1 piece", listOf("fish fry", "fish", "fried fish")),
        Food("Sambar", 140, 6, 20, 4, "1 bowl", listOf("sambar", "sambhar")),
        Food("Veg biryani", 290, 7, 48, 9, "1 plate", listOf("veg biryani", "vegetable biryani", "biryani veg")),
        Food("Chicken biryani", 390, 20, 45, 14, "1 plate", listOf("chicken biryani", "biryani")),
        Food("Banana", 105, 1, 27, 0, "1 medium", listOf("banana")),
        Food("Apple", 95, 0, 25, 0, "1 medium", listOf("apple")),
        Food("Milk (toned)", 120, 6, 11, 5, "1 cup", listOf("milk", "toned milk")),
        Food("Chai (with sugar)", 90, 2, 12, 3, "1 cup", listOf("chai", "tea", "masala chai")),
        Food("Coffee (with milk)", 70, 2, 9, 2, "1 cup", listOf("coffee", "filter coffee")),
        Food("Peanuts (handful)", 170, 7, 5, 14, "30 g", listOf("peanuts", "groundnut")),
        Food("Almonds (10)", 70, 3, 2, 6, "10 nuts", listOf("almonds", "badam")),
        Food("Oats (cooked)", 150, 5, 27, 3, "1 bowl", listOf("oats", "oatmeal")),
        Food("Whey protein scoop", 120, 24, 3, 1, "1 scoop", listOf("whey", "protein", "protein shake", "whey protein")),
        Food("Samosa", 262, 4, 32, 13, "1 piece", listOf("samosa")),
        Food("Bread (2 slices)", 160, 5, 30, 2, "2 slices", listOf("bread", "toast", "slice bread")),
        Food("Vada (1)", 97, 3, 12, 4, "1 piece", listOf("vada", "medu vada")),
        Food("Paratha (plain)", 180, 4, 26, 7, "1 piece", listOf("paratha", "parantha")),
        Food("Aloo paratha", 260, 6, 36, 10, "1 piece", listOf("aloo paratha", "potato paratha"))
    )
}

/** Simple snapshot-observable store persisted to a JSON file in filesDir. */
class Store(private val ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file get() = File(ctx.filesDir, "fittrack.json")

    var s: AppState = load()
        private set

    var tick by mutableIntStateOf(0)

    private fun load(): AppState = try {
        if (file.exists()) json.decodeFromString<AppState>(file.readText()) else AppState()
    } catch (e: Exception) {
        AppState()
    }

    private fun persist() {
        try {
            file.writeText(json.encodeToString(s))
        } catch (_: Exception) {
        }
        tick++
    }

    fun today(): String = LocalDate.now().toString()

    fun day(): DayData = s.days.getOrPut(today()) { DayData() }

    fun allFoods(): List<Food> = s.custom + FoodDb.items

    private fun pushRecent(f: Food) {
        s.recent.removeAll { it.n == f.n }
        s.recent.add(0, f)
        while (s.recent.size > 8) s.recent.removeAt(s.recent.size - 1)
    }

    fun addFood(f: Food, qty: Double = 1.0) {
        fun r(v: Int) = Math.round(v * qty).toInt()
        val label = if (qty != 1.0) "${f.n} ×${if (qty % 1.0 == 0.0) qty.toInt().toString() else qty.toString()}" else f.n
        day().log.add(LogItem(label, r(f.cal), r(f.p), r(f.c), r(f.f), currentMeal))
        pushRecent(f)
        persist()
    }

    fun addDetected(d: DetectedFood) {
        day().log.add(LogItem(d.n, d.cal, d.p, d.c, d.f, currentMeal))
        pushRecent(Food(d.n, d.cal, d.p, d.c, d.f, d.s))
        persist()
    }

    fun removeLog(index: Int): LogItem? {
        val d = day()
        return if (index in d.log.indices) {
            val item = d.log.removeAt(index); persist(); item
        } else null
    }

    fun readdLog(item: LogItem) { day().log.add(item); persist() }

    fun addWater(delta: Int) {
        val d = day(); d.water = (d.water + delta).coerceAtLeast(0); persist()
    }

    fun logWeight(kg: Double) {
        val t = today()
        val ex = s.weights.find { it.d == t }
        if (ex != null) ex.kg = kg else s.weights.add(WeightEntry(t, kg))
        s.weights.sortBy { it.d }
        persist()
    }

    fun addCustom(f: Food) { s.custom.add(f); persist() }
    fun removeCustom(index: Int) { if (index in s.custom.indices) { s.custom.removeAt(index); persist() } }

    fun addRoutine(r: Routine) { s.routines.add(0, r); persist() }
    fun removeRoutine(index: Int) { if (index in s.routines.indices) { s.routines.removeAt(index); persist() } }
    fun renameRoutine(i: Int, name: String) {
        if (i in s.routines.indices) { s.routines[i] = s.routines[i].copy(name = name.ifBlank { "Routine" }); persist() }
    }
    fun addDay(i: Int, label: String) {
        if (i in s.routines.indices) { s.routines[i].days.add(WorkoutDay(label.ifBlank { "Day ${s.routines[i].days.size + 1}" })); persist() }
    }
    fun removeDay(i: Int, d: Int) {
        if (i in s.routines.indices && d in s.routines[i].days.indices) { s.routines[i].days.removeAt(d); persist() }
    }
    fun addExercise(i: Int, d: Int, ex: Exercise) {
        if (i in s.routines.indices && d in s.routines[i].days.indices) { s.routines[i].days[d].exercises.add(ex); persist() }
    }
    fun removeExercise(i: Int, d: Int, e: Int) {
        if (i in s.routines.indices && d in s.routines[i].days.indices && e in s.routines[i].days[d].exercises.indices) {
            s.routines[i].days[d].exercises.removeAt(e); persist()
        }
    }

    fun saveGoals(g: Goals) {
        s.goals.cal = g.cal; s.goals.p = g.p; s.goals.c = g.c; s.goals.f = g.f; s.goals.wGoal = g.wGoal; s.goals.stepGoal = g.stepGoal
        persist()
    }

    fun saveAi(base: String, key: String, model: String) {
        s.aiBase = base.ifBlank { "https://generativelanguage.googleapis.com/v1beta/openai" }
        s.aiKey = key
        s.aiModel = model.ifBlank { "gemma-4-26b-a4b-it" }
        persist()
    }

    fun totals(): IntArray {
        var cal = 0; var p = 0; var c = 0; var f = 0
        day().log.forEach { cal += it.cal; p += it.p; c += it.c; f += it.f }
        return intArrayOf(cal, p, c, f)
    }

    fun setHeight(cm: Double?) { s.heightCm = cm; persist() }

    /** Hardware step counter is cumulative since boot; derive today's count from a per-day baseline. */
    fun setStepsFromSensor(total: Int) {
        val t = today()
        if (s.stepBaseDate != t || s.stepBaseline < 0 || total < s.stepBaseline) {
            s.stepBaseline = total; s.stepBaseDate = t
        }
        val todaySteps = (total - s.stepBaseline).coerceAtLeast(0)
        if (todaySteps != day().steps) { day().steps = todaySteps; persist() }
    }

    fun setStepsManual(n: Int) { day().steps = n.coerceAtLeast(0); persist() }

    fun saveReminder(on: Boolean, hour: Int) { s.reminderOn = on; s.reminderHour = hour.coerceIn(0, 23); persist() }

    fun bmi(): Double? {
        val h = s.heightCm ?: return null
        val w = s.weights.lastOrNull()?.kg ?: return null
        if (h <= 0) return null
        val m = h / 100.0
        return w / (m * m)
    }

    /** Consecutive days (ending today, or yesterday if today isn't logged yet) with at least one logged food. */
    fun streak(): Int {
        val startOffset = if (s.days[today()]?.log?.isNotEmpty() == true) 0L else 1L
        var count = 0
        var d = LocalDate.now().minusDays(startOffset)
        while (s.days[d.toString()]?.log?.isNotEmpty() == true) {
            count++; d = d.minusDays(1)
        }
        return count
    }

    /** Calories per day for the last 7 days (oldest first), with a one-letter weekday label. */
    fun last7Calories(): List<Pair<String, Int>> {
        val out = ArrayList<Pair<String, Int>>()
        for (i in 6 downTo 0) {
            val day = LocalDate.now().minusDays(i.toLong())
            val cal = s.days[day.toString()]?.log?.sumOf { it.cal } ?: 0
            out.add(day.dayOfWeek.name.take(1) to cal)
        }
        return out
    }

    var currentMeal: String = "Breakfast"
}

data class DetectedFood(val n: String, val cal: Int, val p: Int, val c: Int, val f: Int, val s: String)

/** Offline natural-language meal parser: "2 roti, bowl of dal, chai". */
object MealParser {
    private val numWords = mapOf(
        "a" to 1.0, "an" to 1.0, "one" to 1.0, "two" to 2.0, "three" to 3.0,
        "four" to 4.0, "five" to 5.0, "six" to 6.0, "half" to 0.5, "quarter" to 0.25
    )
    private val filler = setOf(
        "of", "a", "an", "the", "bowl", "bowls", "cup", "cups", "plate", "plates",
        "piece", "pieces", "pcs", "glass", "glasses", "scoop", "scoops", "some",
        "with", "and", "plus", "g", "gram", "grams"
    )

    data class Result(val added: List<Pair<Food, Double>>, val misses: List<String>)

    fun parse(raw: String, foods: List<Food>): Result {
        val chunks = raw.split(Regex("(,|\\band\\b|\\+|\\bwith\\b)", RegexOption.IGNORE_CASE))
            .map { it.trim() }.filter { it.isNotEmpty() }
        val added = mutableListOf<Pair<Food, Double>>()
        val misses = mutableListOf<String>()
        for (chunkRaw in chunks) {
            var chunk = chunkRaw
            var qty = 1.0
            val m = Regex("^\\s*(\\d+(?:\\.\\d+)?|a|an|one|two|three|four|five|six|half|quarter)\\b", RegexOption.IGNORE_CASE)
                .find(chunk)
            if (m != null) {
                val t = m.groupValues[1].lowercase()
                qty = numWords[t] ?: t.toDoubleOrNull() ?: 1.0
                chunk = chunk.substring(m.value.length)
            }
            val f = match(chunk, foods)
            if (f != null) added.add(f to qty) else misses.add(chunk.trim())
        }
        return Result(added, misses)
    }

    private fun match(txt: String, foods: List<Food>): Food? {
        val q = txt.lowercase().replace(Regex("[^a-z ]"), " ").split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it !in filler }
        if (q.isEmpty()) return null
        var best: Food? = null
        var bestScore = 0
        val joined = q.joinToString(" ")
        for (f in foods) {
            val keys = listOf(f.n.lowercase()) + f.k
            var score = 0
            for (key in keys) {
                val kt = key.replace(Regex("[^a-z ]"), " ").split(Regex("\\s+")).filter { it.isNotEmpty() }
                var s = 0
                for (w in q) {
                    if (kt.contains(w)) s += 2
                    else if (w.length >= 3 && kt.any { it.contains(w) }) s += 1
                }
                if (key.contains(joined)) s += 3
                if (s > score) score = s
            }
            if (score > bestScore) { bestScore = score; best = f }
        }
        return if (bestScore >= 2) best else null
    }
}
