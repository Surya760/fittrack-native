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
    val k: List<String> = emptyList(),
    val veg: String = "veg" // "veg" | "nonveg" | "egg"
)

@Serializable
data class LogItem(val n: String, val cal: Int, val p: Int, val c: Int, val f: Int, val meal: String)

@Serializable
data class DayData(
    val log: MutableList<LogItem> = mutableListOf(),
    var water: Int = 0, var steps: Int = 0, var burned: Int = 0,
    var restHr: Int = 0, var sleepMin: Int = 0
)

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
data class Exercise(
    val name: String, val sets: Int = 3, val reps: String = "10", val notes: String = "",
    val type: String = "normal", // normal | warmup | drop | timed
    val restSec: Int = 90
)

@Serializable
data class WorkoutDay(val label: String, val exercises: MutableList<Exercise> = mutableListOf())

@Serializable
data class Routine(
    val name: String, val days: MutableList<WorkoutDay> = mutableListOf(),
    var rotation: Boolean = false, var rotIdx: Int = 0
)

@Serializable
data class SetLog(val w: Double = 0.0, val reps: Int = 0)

@Serializable
data class WorkoutLog(
    val date: String, val routine: String, val day: String,
    val entries: MutableMap<String, MutableList<SetLog>> = mutableMapOf()
)

@Serializable
data class AppState(
    val goals: Goals = Goals(),
    val custom: MutableList<Food> = mutableListOf(),
    val days: MutableMap<String, DayData> = mutableMapOf(),
    val weights: MutableList<WeightEntry> = mutableListOf(),
    val routines: MutableList<Routine> = mutableListOf(),
    val recent: MutableList<Food> = mutableListOf(),
    val workoutLogs: MutableList<WorkoutLog> = mutableListOf(),
    var heightCm: Double? = null,
    var bodyFat: Double? = null,
    var name: String = "",
    var email: String = "",
    var mobile: String = "",
    var stepBaseline: Int = -1,
    var stepBaseDate: String = "",
    var reminderOn: Boolean = false,
    var reminderHour: Int = 20,
    var aiBase: String = "https://generativelanguage.googleapis.com/v1beta/openai",
    var aiKey: String = "",
    var aiModel: String = "gemma-4-26b-a4b-it"
)

object FoodDb {
    // India-first dish list. Macros are reasonable estimates per the household serving shown.
    val items = listOf(
        // --- Breakfast / tiffin ---
        Food("Idli (2 pcs)", 116, 4, 24, 1, "2 pieces", listOf("idli", "idly"), "veg"),
        Food("Masala Dosa", 290, 6, 40, 12, "1 dosa", listOf("masala dosa"), "veg"),
        Food("Plain Dosa", 168, 4, 28, 4, "1 dosa", listOf("plain dosa", "dosa"), "veg"),
        Food("Rava Dosa", 206, 4, 30, 8, "1 dosa", listOf("rava dosa"), "veg"),
        Food("Set Dosa (2)", 220, 6, 38, 5, "2 pieces", listOf("set dosa"), "veg"),
        Food("Uttapam", 180, 5, 30, 4, "1 piece", listOf("uttapam", "uttapa"), "veg"),
        Food("Medu Vada", 97, 3, 12, 4, "1 piece", listOf("vada", "medu vada"), "veg"),
        Food("Pongal", 260, 8, 40, 8, "1 bowl", listOf("pongal", "ven pongal"), "veg"),
        Food("Poha", 206, 4, 38, 5, "1 bowl", listOf("poha"), "veg"),
        Food("Upma", 250, 6, 40, 8, "1 bowl", listOf("upma"), "veg"),
        Food("Dhokla (4 pcs)", 160, 6, 24, 4, "4 pieces", listOf("dhokla"), "veg"),
        Food("Thepla", 120, 3, 18, 4, "1 piece", listOf("thepla"), "veg"),
        Food("Besan Chilla", 110, 6, 10, 4, "1 piece", listOf("chilla", "besan chilla", "cheela"), "veg"),
        Food("Puri (2)", 200, 4, 26, 9, "2 pieces", listOf("puri", "poori"), "veg"),
        Food("Appam (2)", 240, 4, 46, 4, "2 pieces", listOf("appam"), "veg"),
        Food("Idiyappam (2)", 200, 4, 44, 1, "2 pieces", listOf("idiyappam", "string hopper"), "veg"),
        Food("Sabudana Khichdi", 290, 4, 42, 12, "1 bowl", listOf("sabudana", "sabudana khichdi"), "veg"),
        Food("Cornflakes with milk", 200, 7, 36, 4, "1 bowl", listOf("cornflakes"), "veg"),
        Food("Oats (cooked)", 150, 5, 27, 3, "1 bowl", listOf("oats", "oatmeal"), "veg"),
        Food("Muesli with milk", 250, 9, 40, 6, "1 bowl", listOf("muesli"), "veg"),
        // --- Breads ---
        Food("Roti / Chapati", 104, 3, 18, 2, "1 roti", listOf("roti", "chapati", "chapathi", "phulka"), "veg"),
        Food("Tandoori Roti", 130, 4, 22, 3, "1 roti", listOf("tandoori roti"), "veg"),
        Food("Naan", 260, 7, 44, 6, "1 naan", listOf("naan"), "veg"),
        Food("Butter Naan", 320, 7, 45, 12, "1 naan", listOf("butter naan"), "veg"),
        Food("Garlic Naan", 300, 7, 45, 10, "1 naan", listOf("garlic naan"), "veg"),
        Food("Paratha (plain)", 180, 4, 26, 7, "1 piece", listOf("paratha", "parantha"), "veg"),
        Food("Lachha Paratha", 240, 5, 32, 11, "1 piece", listOf("lachha paratha", "laccha"), "veg"),
        Food("Missi Roti", 160, 6, 24, 4, "1 roti", listOf("missi roti"), "veg"),
        Food("Jowar Roti", 120, 3, 24, 1, "1 roti", listOf("jowar roti", "jowar bhakri"), "veg"),
        Food("Bajra Roti", 130, 4, 24, 2, "1 roti", listOf("bajra roti", "bajra bhakri"), "veg"),
        Food("Aloo Paratha", 260, 6, 36, 10, "1 piece", listOf("aloo paratha", "potato paratha"), "veg"),
        Food("Gobi Paratha", 240, 6, 34, 9, "1 piece", listOf("gobi paratha"), "veg"),
        Food("Paneer Paratha", 300, 11, 34, 13, "1 piece", listOf("paneer paratha"), "veg"),
        Food("Bread (2 slices)", 160, 5, 30, 2, "2 slices", listOf("bread", "toast", "slice bread"), "veg"),
        // --- Rice dishes ---
        Food("Rice (cooked)", 206, 4, 45, 0, "1 cup", listOf("rice", "cooked rice", "white rice", "steamed rice"), "veg"),
        Food("Jeera Rice", 240, 4, 44, 6, "1 cup", listOf("jeera rice"), "veg"),
        Food("Ghee Rice", 290, 5, 44, 11, "1 cup", listOf("ghee rice"), "veg"),
        Food("Curd Rice", 210, 6, 34, 5, "1 cup", listOf("curd rice", "dahi rice"), "veg"),
        Food("Lemon Rice", 250, 4, 42, 8, "1 cup", listOf("lemon rice"), "veg"),
        Food("Tamarind Rice", 270, 5, 44, 9, "1 cup", listOf("tamarind rice", "puliyogare", "pulihora"), "veg"),
        Food("Veg Pulao", 270, 6, 44, 8, "1 plate", listOf("pulao", "veg pulao", "pulav"), "veg"),
        Food("Veg Biryani", 290, 7, 48, 9, "1 plate", listOf("veg biryani", "vegetable biryani"), "veg"),
        Food("Veg Fried Rice", 280, 6, 46, 8, "1 plate", listOf("fried rice", "veg fried rice"), "veg"),
        Food("Khichdi", 220, 8, 36, 5, "1 bowl", listOf("khichdi", "khichdi"), "veg"),
        Food("Bisi Bele Bath", 300, 9, 46, 9, "1 bowl", listOf("bisi bele bath", "bisibelebath"), "veg"),
        Food("Egg Biryani", 360, 14, 46, 13, "1 plate", listOf("egg biryani"), "egg"),
        Food("Chicken Biryani", 390, 20, 45, 14, "1 plate", listOf("chicken biryani", "biryani"), "nonveg"),
        Food("Mutton Biryani", 450, 22, 46, 20, "1 plate", listOf("mutton biryani"), "nonveg"),
        // --- Dals & legumes ---
        Food("Dal (toor/moong)", 180, 9, 25, 4, "1 bowl", listOf("dal", "daal", "dhal", "toor dal", "moong dal", "lentil"), "veg"),
        Food("Dal Tadka", 200, 9, 24, 7, "1 bowl", listOf("dal tadka", "dal fry"), "veg"),
        Food("Dal Makhani", 280, 11, 24, 15, "1 bowl", listOf("dal makhani"), "veg"),
        Food("Rajma", 215, 12, 32, 4, "1 bowl", listOf("rajma", "kidney beans"), "veg"),
        Food("Chole", 245, 11, 33, 8, "1 bowl", listOf("chole", "chana masala", "chickpea curry"), "veg"),
        Food("Kala Chana", 200, 11, 30, 4, "1 bowl", listOf("kala chana", "black chana"), "veg"),
        Food("Lobia", 200, 11, 30, 4, "1 bowl", listOf("lobia", "black eyed peas"), "veg"),
        Food("Sprouts (moong)", 120, 9, 18, 1, "1 bowl", listOf("sprouts", "moong sprouts"), "veg"),
        Food("Kadhi", 180, 6, 18, 9, "1 bowl", listOf("kadhi"), "veg"),
        Food("Sambar", 140, 6, 20, 4, "1 bowl", listOf("sambar", "sambhar"), "veg"),
        Food("Rasam", 60, 2, 9, 2, "1 cup", listOf("rasam"), "veg"),
        // --- Veg curries / sabzi ---
        Food("Aloo Gobi", 180, 4, 22, 9, "1 bowl", listOf("aloo gobi"), "veg"),
        Food("Aloo Matar", 190, 5, 26, 7, "1 bowl", listOf("aloo matar"), "veg"),
        Food("Bhindi Masala", 160, 3, 14, 10, "1 bowl", listOf("bhindi", "okra", "bhindi masala"), "veg"),
        Food("Baingan Bharta", 150, 3, 14, 9, "1 bowl", listOf("baingan bharta", "brinjal"), "veg"),
        Food("Mixed Veg Curry", 170, 4, 18, 9, "1 bowl", listOf("mix veg", "mixed veg", "veg curry"), "veg"),
        Food("Palak Paneer", 280, 13, 12, 20, "1 bowl", listOf("palak paneer"), "veg"),
        Food("Paneer Butter Masala", 330, 13, 14, 25, "1 bowl", listOf("paneer butter masala", "paneer makhani"), "veg"),
        Food("Shahi Paneer", 340, 13, 14, 26, "1 bowl", listOf("shahi paneer"), "veg"),
        Food("Matar Paneer", 300, 13, 16, 20, "1 bowl", listOf("matar paneer", "mutter paneer"), "veg"),
        Food("Kadai Paneer", 310, 14, 14, 22, "1 bowl", listOf("kadai paneer", "karahi paneer"), "veg"),
        Food("Malai Kofta", 350, 9, 22, 25, "1 bowl", listOf("malai kofta"), "veg"),
        Food("Dum Aloo", 220, 4, 24, 12, "1 bowl", listOf("dum aloo"), "veg"),
        Food("Veg Kurma", 220, 5, 20, 13, "1 bowl", listOf("kurma", "veg kurma", "korma"), "veg"),
        Food("Cabbage Poriyal", 110, 3, 12, 6, "1 bowl", listOf("cabbage", "poriyal", "cabbage poriyal"), "veg"),
        Food("Beans Poriyal", 120, 4, 12, 6, "1 bowl", listOf("beans poriyal", "beans"), "veg"),
        Food("Aviyal", 180, 4, 16, 11, "1 bowl", listOf("aviyal", "avial"), "veg"),
        // --- Non-veg ---
        Food("Chicken Curry", 280, 27, 6, 16, "1 bowl", listOf("chicken curry", "chicken masala", "chicken gravy"), "nonveg"),
        Food("Butter Chicken", 340, 26, 10, 22, "1 bowl", listOf("butter chicken", "murgh makhani"), "nonveg"),
        Food("Chicken Tikka Masala", 320, 28, 10, 19, "1 bowl", listOf("chicken tikka masala"), "nonveg"),
        Food("Tandoori Chicken (2 pcs)", 260, 34, 2, 13, "2 pieces", listOf("tandoori chicken"), "nonveg"),
        Food("Chicken 65 (6 pcs)", 300, 24, 12, 18, "6 pieces", listOf("chicken 65"), "nonveg"),
        Food("Grilled Chicken", 165, 31, 0, 4, "100 g", listOf("grilled chicken", "chicken breast", "chicken"), "nonveg"),
        Food("Chicken Kebab (2)", 220, 26, 4, 11, "2 pieces", listOf("chicken kebab", "seekh kebab"), "nonveg"),
        Food("Egg Curry", 220, 13, 8, 15, "1 bowl (2 eggs)", listOf("egg curry", "anda curry"), "egg"),
        Food("Egg (boiled)", 78, 6, 1, 5, "1 egg", listOf("egg", "boiled egg", "eggs"), "egg"),
        Food("Egg Omelette", 154, 11, 1, 12, "2 eggs", listOf("omelette", "omelet"), "egg"),
        Food("Egg Bhurji", 220, 13, 4, 17, "2 eggs", listOf("egg bhurji", "anda bhurji"), "egg"),
        Food("Fish Curry", 200, 22, 6, 10, "1 bowl", listOf("fish curry", "meen"), "nonveg"),
        Food("Fish Fry", 220, 22, 8, 11, "1 piece", listOf("fish fry", "fish", "fried fish"), "nonveg"),
        Food("Prawn Masala", 230, 24, 8, 11, "1 bowl", listOf("prawn", "prawns", "prawn masala", "shrimp"), "nonveg"),
        Food("Mutton Curry", 320, 24, 6, 23, "1 bowl", listOf("mutton curry", "mutton", "lamb curry"), "nonveg"),
        Food("Mutton Rogan Josh", 340, 25, 6, 25, "1 bowl", listOf("rogan josh"), "nonveg"),
        Food("Chicken Keema", 300, 25, 8, 19, "1 bowl", listOf("keema", "kheema"), "nonveg"),
        // --- Dairy & basics ---
        Food("Curd / Dahi", 98, 5, 7, 5, "1 cup", listOf("curd", "dahi", "yogurt", "yoghurt"), "veg"),
        Food("Buttermilk (Chaas)", 40, 2, 4, 1, "1 glass", listOf("buttermilk", "chaas", "chhaas", "majjiga"), "veg"),
        Food("Sweet Lassi", 180, 6, 28, 5, "1 glass", listOf("lassi"), "veg"),
        Food("Milk (toned)", 120, 6, 11, 5, "1 cup", listOf("milk", "toned milk"), "veg"),
        Food("Paneer (100g)", 265, 18, 4, 21, "100 g", listOf("paneer", "cottage cheese"), "veg"),
        Food("Ghee", 45, 0, 0, 5, "1 tsp", listOf("ghee"), "veg"),
        Food("Butter", 36, 0, 0, 4, "1 tsp", listOf("butter"), "veg"),
        Food("Cheese slice", 70, 4, 1, 5, "1 slice", listOf("cheese"), "veg"),
        // --- Snacks / street food ---
        Food("Samosa", 262, 4, 32, 13, "1 piece", listOf("samosa"), "veg"),
        Food("Kachori", 180, 4, 20, 9, "1 piece", listOf("kachori"), "veg"),
        Food("Pakora (4)", 180, 4, 18, 10, "4 pieces", listOf("pakora", "bhaji", "bajji"), "veg"),
        Food("Vada Pav", 290, 7, 42, 11, "1 piece", listOf("vada pav"), "veg"),
        Food("Pav Bhaji", 400, 9, 50, 18, "1 plate", listOf("pav bhaji"), "veg"),
        Food("Bhel Puri", 200, 5, 34, 6, "1 plate", listOf("bhel", "bhel puri"), "veg"),
        Food("Pani Puri (6)", 180, 4, 32, 5, "6 pieces", listOf("pani puri", "golgappa", "puchka"), "veg"),
        Food("Dahi Puri (6)", 240, 6, 34, 9, "6 pieces", listOf("dahi puri"), "veg"),
        Food("Aloo Tikki", 150, 3, 20, 7, "1 piece", listOf("aloo tikki", "tikki"), "veg"),
        Food("Veg Momos (6)", 220, 7, 36, 5, "6 pieces", listOf("momos", "momo"), "veg"),
        Food("Chole Bhature", 450, 12, 52, 22, "1 plate", listOf("chole bhature", "bhature"), "veg"),
        Food("Maggi", 290, 6, 40, 12, "1 pack", listOf("maggi", "noodles"), "veg"),
        Food("French Fries", 310, 4, 40, 15, "1 medium", listOf("fries", "french fries"), "veg"),
        Food("Veg Sandwich", 220, 7, 32, 7, "1 sandwich", listOf("sandwich", "veg sandwich"), "veg"),
        // --- Sweets ---
        Food("Gulab Jamun (2)", 300, 4, 44, 12, "2 pieces", listOf("gulab jamun", "jamun"), "veg"),
        Food("Rasgulla (2)", 220, 4, 44, 3, "2 pieces", listOf("rasgulla", "rosogolla"), "veg"),
        Food("Jalebi (2)", 300, 2, 48, 12, "2 pieces", listOf("jalebi"), "veg"),
        Food("Besan Ladoo", 180, 3, 22, 9, "1 piece", listOf("ladoo", "laddu", "besan ladoo"), "veg"),
        Food("Kheer", 220, 6, 36, 6, "1 bowl", listOf("kheer", "payasam"), "veg"),
        Food("Gajar Halwa", 280, 5, 38, 12, "1 bowl", listOf("gajar halwa", "carrot halwa"), "veg"),
        Food("Rasmalai (1)", 180, 5, 22, 8, "1 piece", listOf("rasmalai"), "veg"),
        // --- Fruits ---
        Food("Banana", 105, 1, 27, 0, "1 medium", listOf("banana"), "veg"),
        Food("Apple", 95, 0, 25, 0, "1 medium", listOf("apple"), "veg"),
        Food("Orange", 62, 1, 15, 0, "1 medium", listOf("orange"), "veg"),
        Food("Mango", 150, 1, 38, 1, "1 medium", listOf("mango"), "veg"),
        Food("Papaya", 55, 1, 14, 0, "1 cup", listOf("papaya"), "veg"),
        Food("Watermelon", 46, 1, 12, 0, "1 cup", listOf("watermelon"), "veg"),
        Food("Grapes", 62, 1, 16, 0, "1 cup", listOf("grapes"), "veg"),
        Food("Guava", 68, 3, 14, 1, "1 medium", listOf("guava"), "veg"),
        // --- Nuts / supplements ---
        Food("Peanuts (handful)", 170, 7, 5, 14, "30 g", listOf("peanuts", "groundnut"), "veg"),
        Food("Almonds (10)", 70, 3, 2, 6, "10 nuts", listOf("almonds", "badam"), "veg"),
        Food("Cashews (10)", 90, 3, 5, 7, "10 nuts", listOf("cashew", "cashews", "kaju"), "veg"),
        Food("Dates (2)", 120, 1, 32, 0, "2 dates", listOf("dates", "khajur"), "veg"),
        Food("Whey Protein scoop", 120, 24, 3, 1, "1 scoop", listOf("whey", "protein", "protein shake", "whey protein"), "veg"),
        // --- Beverages ---
        Food("Chai (with sugar)", 90, 2, 12, 3, "1 cup", listOf("chai", "tea", "masala chai"), "veg"),
        Food("Coffee (with milk)", 70, 2, 9, 2, "1 cup", listOf("coffee", "filter coffee"), "veg"),
        Food("Black Coffee", 5, 0, 1, 0, "1 cup", listOf("black coffee"), "veg"),
        Food("Green Tea", 2, 0, 0, 0, "1 cup", listOf("green tea"), "veg"),
        Food("Nimbu Pani", 60, 0, 15, 0, "1 glass", listOf("nimbu pani", "lemonade", "shikanji"), "veg"),
        Food("Coconut Water", 45, 2, 9, 0, "1 glass", listOf("coconut water", "nariyal pani"), "veg"),
        Food("Cola (1 can)", 140, 0, 39, 0, "1 can", listOf("cola", "coke", "soft drink"), "veg")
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

    fun logSession(routine: String, day: String, entries: Map<String, List<SetLog>>) {
        val m = entries.filterValues { it.isNotEmpty() }
            .mapValues { it.value.toMutableList() }.toMutableMap()
        if (m.isEmpty()) return
        s.workoutLogs.add(0, WorkoutLog(today(), routine, day, m))
        persist()
    }

    /** Most recent logged sets for an exercise (for pre-filling next time). */
    fun lastSets(ex: String): List<SetLog>? =
        s.workoutLogs.firstOrNull { it.entries.containsKey(ex) }?.entries?.get(ex)

    private fun epley(set: SetLog) = set.w * (1 + set.reps / 30.0)

    /** Best estimated 1RM ever logged for an exercise. */
    fun est1rm(ex: String): Double? =
        s.workoutLogs.flatMap { it.entries[ex] ?: emptyList() }.maxOfOrNull { epley(it) }

    /** Heaviest single set ever logged for an exercise. */
    fun prWeight(ex: String): Double? =
        s.workoutLogs.flatMap { it.entries[ex] ?: emptyList() }.maxOfOrNull { it.w }

    fun advanceRotation(ri: Int, di: Int) {
        val r = s.routines.getOrNull(ri) ?: return
        if (r.rotation && r.days.isNotEmpty()) { r.rotIdx = (di + 1) % r.days.size; persist() }
    }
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
    fun setBodyFat(pct: Double?) { s.bodyFat = pct; persist() }
    fun saveProfile(name: String, email: String, mobile: String) {
        s.name = name; s.email = email; s.mobile = mobile; persist()
    }

    fun wipe() { s = AppState(); persist() }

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

    fun syncHealth(snap: HealthSnapshot) {
        val d = day()
        if (snap.steps > 0) d.steps = snap.steps
        d.burned = snap.kcal
        d.restHr = snap.hr
        d.sleepMin = snap.sleepMin
        snap.weightKg?.let { kg -> if (kg > 0) logWeight(Math.round(kg * 10) / 10.0) }
        persist()
    }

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
