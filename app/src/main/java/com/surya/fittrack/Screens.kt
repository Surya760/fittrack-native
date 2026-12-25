@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.surya.fittrack

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import kotlin.math.min

/* ---------------- shared helpers ---------------- */

@Composable
private fun tf() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Txt, unfocusedTextColor = Txt,
    focusedContainerColor = Card, unfocusedContainerColor = Card,
    focusedBorderColor = Accent, unfocusedBorderColor = Line, cursorColor = Accent,
    focusedPlaceholderColor = Mut, unfocusedPlaceholderColor = Mut
)

@Composable
private fun Screen(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
private fun Header(title: String, accentWord: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row {
            Text(title, color = Txt, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (accentWord != null) Text(accentWord, color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        if (trailing != null) trailing() else Text(
            LocalDate.now().let { d -> d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() } + " " + d.dayOfMonth + " " + d.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() } },
            color = Mut, fontSize = 13.sp
        )
    }
}

@Composable
private fun Sec(title: String?, bg: Color = Card, titleColor: Color = Mut, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).padding(16.dp)) {
        if (title != null) {
            Text(title.uppercase(), color = titleColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

@Composable
private fun VegDot(veg: String) {
    val c = when (veg) { "nonveg" -> Pink; "egg" -> Amber; else -> Accent }
    Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(c))
}

@Composable
private fun MacroRing(eaten: Int, goal: Int) {
    val pct = if (goal > 0) min(1f, eaten.toFloat() / goal) else 0f
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
        Canvas(Modifier.size(96.dp)) {
            val st = 11.dp.toPx(); val d = size.minDimension - st
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(Color(0x22000000), 0f, 360f, false, tl, Size(d, d), style = Stroke(st, cap = StrokeCap.Round))
            drawArc(if (eaten > goal) Pink else Accent, -90f, 360f * pct, false, tl, Size(d, d), style = Stroke(st, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(goal - eaten).coerceAtLeast(0)}", color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("kcal left", color = Mut, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MacroBar(name: String, v: Int, goal: Int, color: Color) {
    Column(Modifier.padding(vertical = 3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, color = Txt, fontSize = 12.sp)
            Text("$v / $goal g", color = Mut, fontSize = 12.sp)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp))) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color(0x22000000), size = size)
                val w = if (goal > 0) min(1f, v.toFloat() / goal) else 0f
                drawRect(color, size = Size(size.width * w, size.height))
            }
        }
    }
}

@Composable
private fun Bar(frac: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0x22000000), size = size)
            drawRect(color, size = Size(size.width * frac.coerceIn(0f, 1f), size.height))
        }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, dot: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (selected) Accent else Soft)
            .clickable { onClick() }.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dot != null) VegDot(dot)
        Text(text, color = if (selected) Color.White else Mut, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MethodIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Soft).clickable { onClick() },
        contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = Txt, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun FilledBtn(text: String, modifier: Modifier = Modifier, bg: Color = Accent, fg: Color = Color.White, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(50)).background(bg).clickable { onClick() }.padding(vertical = 11.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun GhostBtn(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(50)).background(Soft).clickable { onClick() }.padding(vertical = 11.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = Txt, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/* ---------------- food logging (shared by Home + Foods) ---------------- */

@Composable
private fun LogControls(store: Store, toast: (String) -> Unit, showMealChips: Boolean = true) {
    store.tick
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var meal by remember { mutableStateOf(store.currentMeal) }
    var parseText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var detTitle by remember { mutableStateOf("") }
    var detected by remember { mutableStateOf<List<DetectedFood>>(emptyList()) }
    var pending by remember { mutableStateOf("") }
    var reanalyze by remember { mutableStateOf<(suspend (String) -> List<DetectedFood>)?>(null) }

    val photoFile = remember { File(ctx.cacheDir, "images").apply { mkdirs() }.let { File(it, "cap.jpg") } }
    val photoUri = remember { FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", photoFile) }

    val takePic = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (!ok) return@rememberLauncherForActivityResult
        if (pending == "barcode") {
            reanalyze = null; detTitle = "Reading barcode…"; detected = emptyList()
            scope.launch {
                val code = Net.scanBarcode(photoFile)
                if (code == null) { toast("No barcode found"); detTitle = ""; return@launch }
                val food = Net.lookupBarcode(code)
                if (food == null) { toast("Not in OpenFoodFacts ($code)"); detTitle = "" }
                else { detTitle = "Scanned product"; detected = listOf(food) }
            }
        } else {
            reanalyze = { h -> Net.analyzePhoto(photoFile, store.s.aiBase, store.s.aiKey, store.s.aiModel, h) }
            detTitle = "Analysing photo…"; detected = emptyList()
            scope.launch {
                try {
                    val items = Net.analyzePhoto(photoFile, store.s.aiBase, store.s.aiKey, store.s.aiModel)
                    if (items.isEmpty()) { toast("Nothing detected"); detTitle = "" } else { detTitle = "Detected in photo"; detected = items }
                } catch (e: Exception) { toast("Photo failed: ${e.message}"); detTitle = "" }
            }
        }
    }
    val pickImg = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (store.s.aiKey.isBlank()) { toast("Set your AI model in Settings"); return@rememberLauncherForActivityResult }
        reanalyze = { h -> Net.analyzeImageUri(ctx, uri, store.s.aiBase, store.s.aiKey, store.s.aiModel, h) }
        detTitle = "Analysing image…"; detected = emptyList()
        scope.launch {
            try {
                val items = Net.analyzeImageUri(ctx, uri, store.s.aiBase, store.s.aiKey, store.s.aiModel)
                if (items.isEmpty()) { toast("Nothing detected"); detTitle = "" } else { detTitle = "Detected in image"; detected = items }
            } catch (e: Exception) { toast("Image failed: ${e.message}"); detTitle = "" }
        }
    }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val t = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (t != null) { store.currentMeal = meal; val r = MealParser.parse(t, store.allFoods()); r.added.forEach { (f, q) -> store.addFood(f, q) }; toast(if (r.added.isNotEmpty()) "${r.added.size} logged" else "Couldn't match") }
    }

    if (showMealChips) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Breakfast" to "veg", "Lunch" to "veg", "Dinner" to "veg", "Snack" to "nonveg").forEach { (m, _) ->
                Pill(m, meal == m) { meal = m; store.currentMeal = m }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MethodIcon(Icons.Filled.Mic, "Voice") {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            }
            try { voice.launch(i) } catch (e: Exception) { toast("Voice not available") }
        }
        MethodIcon(Icons.Filled.CameraAlt, "Photo") {
            if (store.s.aiKey.isBlank()) toast("Set your AI model in Settings")
            else { pending = "photo"; try { takePic.launch(photoUri) } catch (e: Exception) { toast("Camera unavailable") } }
        }
        MethodIcon(Icons.Filled.QrCodeScanner, "Barcode") {
            pending = "barcode"; try { takePic.launch(photoUri) } catch (e: Exception) { toast("Camera unavailable") }
        }
        MethodIcon(Icons.Filled.PhotoLibrary, "Upload") {
            if (store.s.aiKey.isBlank()) toast("Set your AI model in Settings")
            else pickImg.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(parseText, { parseText = it }, placeholder = { Text("2 roti, dal, chai") },
            singleLine = true, colors = tf(), modifier = Modifier.weight(1f))
        FilledBtn("Add", Modifier.width(70.dp)) {
            store.currentMeal = meal
            val r = MealParser.parse(parseText, store.allFoods())
            r.added.forEach { (f, q) -> store.addFood(f, q) }
            parseText = ""
            toast(if (r.added.isNotEmpty() && r.misses.isEmpty()) "${r.added.size} logged"
                else if (r.added.isNotEmpty()) "${r.added.size} logged · missed: ${r.misses.joinToString(", ")}"
                else "Couldn't match")
        }
    }
    if (detTitle.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        DetectedCard(detTitle, detected,
            onAdd = { store.currentMeal = meal; store.addDetected(it); toast("${it.n} added") },
            onAddAll = { store.currentMeal = meal; detected.forEach { store.addDetected(it) }; detected = emptyList(); detTitle = "" },
            onDismiss = { detected = emptyList(); detTitle = "" },
            onRecheck = reanalyze?.let { re ->
                { hint ->
                    detTitle = "Re-checking…"; detected = emptyList()
                    scope.launch {
                        try { val items = re(hint); if (items.isEmpty()) { toast("Still nothing"); detTitle = "" } else { detTitle = "Re-checked"; detected = items } }
                        catch (e: Exception) { toast("Re-check failed: ${e.message}"); detTitle = "" }
                    }
                }
            })
    }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(searchText, { searchText = it }, placeholder = { Text("Search a food") },
        singleLine = true, colors = tf(), modifier = Modifier.fillMaxWidth())
    if (searchText.isNotBlank()) {
        val q = searchText.lowercase()
        store.allFoods().filter { it.n.lowercase().contains(q) || it.k.any { k -> k.contains(q) } }.take(6).forEach { f ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    VegDot(f.veg); Spacer(Modifier.width(8.dp)); Text(f.n, color = Txt, fontSize = 13.sp)
                }
                GhostBtn("Add", Modifier.width(64.dp)) { store.currentMeal = meal; store.addFood(f); searchText = ""; toast("${f.n} added") }
            }
        }
    }
}

@Composable
private fun DetectedCard(
    title: String, items: List<DetectedFood>,
    onAdd: (DetectedFood) -> Unit, onAddAll: () -> Unit, onDismiss: () -> Unit, onRecheck: ((String) -> Unit)?
) {
    var correction by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(TGreen)
        .border(1.dp, Accent, RoundedCornerShape(12.dp)).padding(12.dp)) {
        Text(title, color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        items.forEach { it0 ->
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(it0.n, color = Txt, fontSize = 13.sp)
                    Text("${it0.cal} kcal · P${it0.p} C${it0.c} F${it0.f}", color = Mut, fontSize = 11.sp)
                }
                FilledBtn("Add", Modifier.width(64.dp)) { onAdd(it0) }
            }
        }
        if (items.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledBtn("Add all", Modifier.weight(1f)) { onAddAll() }
                GhostBtn("Dismiss", Modifier.weight(1f)) { onDismiss() }
            }
        }
        if (onRecheck != null) {
            Spacer(Modifier.height(10.dp))
            Text("Wrong? Tell the AI what it is:", color = Mut, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(correction, { correction = it }, placeholder = { Text("e.g. 2 aloo parathas") },
                    singleLine = true, colors = tf(), modifier = Modifier.weight(1f))
                FilledBtn("Re-check", Modifier.width(96.dp)) { if (correction.isNotBlank()) onRecheck.invoke(correction.trim()) }
            }
        }
    }
}

/* ---------------- HOME ---------------- */

@Composable
fun HomeScreen(store: Store, toast: (String) -> Unit, showUndo: (String, () -> Unit) -> Unit) {
    store.tick
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val totals = store.totals()
    val g = store.s.goals
    val day = store.day()

    val hcPerm = rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { gp ->
        if (gp.isNotEmpty()) {
            Health.scheduleSync(ctx)
            scope.launch { try { store.syncHealth(Health.readToday(ctx)); toast("Synced from Health Connect") } catch (e: Exception) { toast("Sync failed: ${e.message}") } }
        } else toast("Permission not granted")
    }
    fun sync() { if (Health.available(ctx)) hcPerm.launch(Health.permissions) else toast("Health Connect unavailable") }

    Screen {
        Header("Fit", "Track")
        if (store.streak() > 0) Text("\uD83D\uDD25 ${store.streak()} day streak", color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Medium)

        Sec("Today summary", TBlue, Blue) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MacroRing(totals[0], g.cal)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    MacroBar("Protein", totals[1], g.p, Accent)
                    MacroBar("Carbs", totals[2], g.c, Blue)
                    MacroBar("Fat", totals[3], g.f, Amber)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Sec("Steps", TGreen, Accent, Modifier.weight(1f)) {
                val goal = g.stepGoal.coerceAtLeast(1)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("%,d".format(day.steps), color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Filled.Refresh, "Sync", tint = Accent, modifier = Modifier.size(18.dp).clickable { sync() })
                }
                Text("${(day.steps * 100 / goal).coerceAtMost(100)}% of ${"%,d".format(goal)}", color = Mut, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp)); Bar(day.steps.toFloat() / goal, Accent)
            }
            Sec("Water", TBlue, Blue, Modifier.weight(1f)) {
                Column(Modifier.fillMaxWidth().clickable { store.addWater(1) }) {
                    Text("%.1fL".format(day.water * 0.25), color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("of 2.5L · tap +250ml", color = Mut, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp)); Bar(day.water / 10f, Blue)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Sec("Calories", TAmber, Amber, Modifier.weight(1f)) {
                Text("${day.burned}", color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("kcal burned", color = Mut, fontSize = 11.sp)
            }
            Sec("HR data", TPink, Pink, Modifier.weight(1f)) {
                Text(if (day.restHr > 0) "${day.restHr}" else "—", color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("bpm avg" + if (day.sleepMin > 0) " · ${day.sleepMin / 60}h sleep" else "", color = Mut, fontSize = 11.sp)
            }
        }

        Sec("Log food", Card) { LogControls(store, toast) }
        Spacer(Modifier.height(60.dp))
    }
}

/* ---------------- FOODS ---------------- */

@Composable
fun FoodsScreen(store: Store, toast: (String) -> Unit, showUndo: (String, () -> Unit) -> Unit) {
    store.tick
    val day = store.day()
    val logged = day.log.sumOf { it.cal }
    Screen {
        Header("Foods")
        Sec("Log food", Card) {
            Text("Logged: ${"%,d".format(logged)} / ${"%,d".format(store.s.goals.cal)} kcal", color = Mut, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            LogControls(store, toast)
        }
        Sec("Today's meals", Card) {
            listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { meal ->
                val items = day.log.withIndex().filter { it.value.meal == meal }
                val total = items.sumOf { it.value.cal }
                Spacer(Modifier.height(6.dp))
                Text("${meal.uppercase()}  ·  $total kcal", color = Txt, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                items.forEach { (idx, x) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${x.n} · ${x.cal} kcal", color = Mut, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text("✕", color = Mut, fontSize = 14.sp, modifier = Modifier.padding(4.dp).clickable {
                            val removed = store.removeLog(idx); if (removed != null) showUndo("Removed ${removed.n}") { store.readdLog(removed) }
                        })
                    }
                }
                Text("+ Add ${meal.lowercase()} item", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(vertical = 5.dp).clickable { store.currentMeal = meal; toast("Adding to $meal — use Log food above") })
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(60.dp))
    }
}

/* ---------------- WORKOUT ---------------- */

@Composable
fun WorkoutScreen(store: Store, toast: (String) -> Unit) {
    store.tick
    var session by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showPlan by remember { mutableStateOf(false) }
    val sess = session
    if (sess != null) { SessionView(store, sess.first, sess.second, toast) { session = null }; return }

    val preDone = remember { mutableStateListOf(false, false, false) }
    val postDone = remember { mutableStateListOf(false, false, false) }
    val exDone = remember { mutableStateMapOf<String, Boolean>() }
    val pre = listOf("Arm Circles · 2 min", "Band Pull-Aparts · 2×15", "Shoulder Dislocations · 10 reps")
    val post = listOf("Doorway Chest Stretch", "Cross-Body Shoulder Stretch", "Overhead Tricep Stretch")

    Box(Modifier.fillMaxSize()) {
        Screen {
            Header("Workout") { }
            WeekStrip()

            Sec("Pre-workout stretches", TAmber, Amber) {
                pre.forEachIndexed { i, s -> CheckRow(s, preDone[i]) { preDone[i] = !preDone[i] } }
            }

            val routine = store.s.routines.firstOrNull()
            if (routine != null && routine.days.isNotEmpty()) {
                val dayIdx = if (routine.rotation) routine.rotIdx.coerceIn(0, routine.days.size - 1) else 0
                val d = routine.days[dayIdx]
                val done = d.exercises.indices.count { exDone["$dayIdx-$it"] == true }
                Sec(null, Card) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${routine.name} — current routine", color = Txt, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("$done/${d.exercises.size} exercises · ${d.label}", color = Mut, fontSize = 12.sp)
                        }
                        FilledBtn("Start", Modifier.width(78.dp)) { session = 0 to dayIdx }
                    }
                    Spacer(Modifier.height(8.dp))
                    d.exercises.forEachIndexed { i, ex ->
                        val key = "$dayIdx-$i"; val on = exDone[key] == true
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(if (on) Accent else Soft)
                                .clickable { exDone[key] = !on }, contentAlignment = Alignment.Center) {
                                if (on) Text("✓", color = Color.White, fontSize = 13.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ex.name, color = Txt, fontSize = 14.sp)
                                Text("${ex.sets} sets × ${ex.reps} reps" + if (ex.notes.isNotBlank()) " · ${ex.notes}" else "", color = Mut, fontSize = 11.sp)
                            }
                            Icon(Icons.Filled.Edit, "Edit", tint = Mut, modifier = Modifier.size(16.dp).clickable { showPlan = true })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    GhostBtn("Full workout plan", Modifier.fillMaxWidth()) { showPlan = !showPlan }
                }
            } else {
                Sec("Current routine", Card) {
                    Text("No routine yet. Build one in the full plan.", color = Mut, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    GhostBtn("Full workout plan", Modifier.fillMaxWidth()) { showPlan = !showPlan }
                }
            }

            Sec("Post-workout stretches", TBlue, Blue) {
                post.forEachIndexed { i, s -> CheckRow(s, postDone[i]) { postDone[i] = !postDone[i] } }
            }

            if (store.s.workoutLogs.isNotEmpty()) {
                Sec("Recent sessions", Card) {
                    store.s.workoutLogs.take(5).forEach { log ->
                        val vol = log.entries.values.flatten().sumOf { it.w * it.reps }.toInt()
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.date} · ${log.day}", color = Txt, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("${log.entries.size} ex · ${"%,d".format(vol)} kg", color = Mut, fontSize = 11.sp)
                        }
                    }
                }
            }

            run {
                val cutoff = LocalDate.now().minusDays(30).toString()
                val vol = linkedMapOf<String, Double>()
                store.s.workoutLogs.filter { it.date >= cutoff }.forEach { log ->
                    log.entries.forEach { (ex, sets) ->
                        val m = ExerciseLib.muscleOf(ex) ?: "Other"
                        vol[m] = (vol[m] ?: 0.0) + sets.sumOf { if (it.w > 0) it.w * it.reps else it.reps.toDouble() }
                    }
                }
                if (vol.isNotEmpty()) {
                    val mx = vol.values.maxOrNull() ?: 1.0
                    Sec("Muscle volume · 30 days", Card) {
                        vol.entries.sortedByDescending { it.value }.forEach { (m, v) ->
                            Text(m, color = Txt, fontSize = 12.sp)
                            Spacer(Modifier.height(3.dp)); Bar((v / mx).toFloat(), Accent); Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (showPlan) PlanManager(store, toast) { di -> session = 0 to di }
            Spacer(Modifier.height(72.dp))
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(52.dp).clip(CircleShape).background(Accent)
            .clickable { showPlan = true }, contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.AutoAwesome, "Build routine", tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun WeekStrip() {
    val today = LocalDate.now()
    val monday = today.minusDays(((today.dayOfWeek.value + 6) % 7).toLong())
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0..6) {
            val d = monday.plusDays(i.toLong()); val isToday = d == today
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }, color = Mut, fontSize = 10.sp)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.size(30.dp).clip(CircleShape).background(if (isToday) Accent else Color.Transparent),
                    contentAlignment = Alignment.Center) {
                    Text("${d.dayOfMonth}", color = if (isToday) Color.White else Txt, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, done: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onToggle() }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Txt, fontSize = 13.sp)
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(if (done) Accent else Color(0x33000000)),
            contentAlignment = Alignment.Center) { if (done) Text("✓", color = Color.White, fontSize = 13.sp) }
    }
}

@Composable
private fun PlanManager(store: Store, toast: (String) -> Unit, onStartDay: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var req by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun handle(block: suspend () -> Routine?) {
        if (store.s.aiKey.isBlank()) { toast("Set your AI model in Settings"); return }
        busy = true
        scope.launch {
            try { val r = block(); if (r == null) toast("Couldn't read a routine") else { store.addRoutine(r); toast("Saved: ${r.name}") } }
            catch (e: Exception) { toast("Failed: ${e.message}") } finally { busy = false }
        }
    }
    val pickPlan = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) handle { Net.extractRoutineFromImageUri(ctx, uri, store.s.aiBase, store.s.aiKey, store.s.aiModel) }
    }
    Sec("Starter plans", TGreen, Accent) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StarterPlans.all.forEach { (name, make) ->
                Pill(name, false) { store.addRoutine(make()); toast("Loaded $name") }
            }
        }
    }
    Sec("Build with AI", TViolet, Violet) {
        OutlinedTextField(req, { req = it }, placeholder = { Text("4-day push/pull/legs, gym") }, colors = tf(), minLines = 2, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        FilledBtn(if (busy) "Working…" else "Generate routine", Modifier.fillMaxWidth()) {
            if (req.isBlank()) toast("Describe what you want") else handle { Net.buildRoutine(req, store.s.aiBase, store.s.aiKey, store.s.aiModel) }
        }
        Spacer(Modifier.height(8.dp))
        GhostBtn("Import plan from image", Modifier.fillMaxWidth()) {
            if (store.s.aiKey.isBlank()) toast("Set your AI model in Settings")
            else pickPlan.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    BuildYourOwn(store, toast)
    Sec("My routines", Card) {
        if (store.s.routines.isEmpty()) Text("No routines yet.", color = Mut, fontSize = 13.sp)
        else store.s.routines.forEachIndexed { i, r ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            RoutineCard(store, i, r, onStartDay)
        }
    }
}

@Composable
private fun BuildYourOwn(store: Store, toast: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var rotation by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("All") }
    var addType by remember { mutableStateOf("normal") }
    var addRest by remember { mutableStateOf("90") }
    val picked = remember { mutableStateListOf<Exercise>() }
    Sec("Build your own", Card) {
        OutlinedTextField(name, { name = it }, placeholder = { Text("Routine name") }, singleLine = true, colors = tf(), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Rotation (A/B/C…)", color = Txt, fontSize = 13.sp); Switch(rotation, { rotation = it })
        }
        Spacer(Modifier.height(8.dp))
        Text("Set type for added exercises", color = Mut, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("normal", "warmup", "drop", "timed").forEach { t -> Pill(t.replaceFirstChar { it.uppercase() }, addType == t) { addType = t } }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Rest (s)", color = Mut, fontSize = 12.sp)
            OutlinedTextField(addRest, { addRest = it }, singleLine = true, colors = tf(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(100.dp))
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExerciseLib.muscles.forEach { m -> Pill(m, muscle == m) { muscle = m } }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(q, { q = it }, placeholder = { Text("Search exercises") }, singleLine = true, colors = tf(), modifier = Modifier.fillMaxWidth())
        ExerciseLib.search(q, muscle).take(14).forEach { e ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.name, color = Txt, fontSize = 13.sp)
                    Text("${e.muscle} · ${e.equip}", color = Mut, fontSize = 11.sp)
                }
                GhostBtn("Add", Modifier.width(64.dp)) {
                    val reps = if (addType == "timed") "30s" else if (e.bodyweight) "10" else "8-10"
                    val sets = if (addType == "timed") 1 else 3
                    picked.add(Exercise(e.name, sets, reps, type = addType, restSec = addRest.toIntOrNull() ?: 90))
                    toast("Added ${e.name}")
                }
            }
        }
        if (picked.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("In this routine:", color = Mut, fontSize = 11.sp)
            picked.forEachIndexed { i, ex ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("• ${ex.name} · ${ex.sets}×${ex.reps}" + if (ex.type != "normal") " · ${ex.type}" else "", color = Txt, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text("✕", color = Mut, fontSize = 14.sp, modifier = Modifier.padding(4.dp).clickable { picked.removeAt(i) })
                }
            }
            Spacer(Modifier.height(10.dp))
            FilledBtn("Save routine", Modifier.fillMaxWidth()) {
                store.addRoutine(Routine(name.ifBlank { "My routine" }, mutableListOf(WorkoutDay("Day 1", picked.toMutableList())), rotation, 0))
                name = ""; picked.clear(); rotation = false; toast("Routine saved")
            }
        }
    }
}

@Composable
private fun RoutineCard(store: Store, i: Int, r: Routine, onStartDay: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soft).padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(r.name, color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("✕", color = Mut, fontSize = 15.sp, modifier = Modifier.padding(4.dp).clickable { store.removeRoutine(i) })
        }
        r.days.forEachIndexed { d, day ->
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(day.label, color = Txt, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text("▶ Start", color = Blue, fontSize = 12.sp, modifier = Modifier.clickable { onStartDay(d) })
            }
            day.exercises.forEach { ex ->
                Text("•  ${ex.name}  ·  ${ex.sets}×${ex.reps}", color = Mut, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

private fun fmt(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()

/** Double-progression style next-session target from last logged sets. */
private fun progressionTarget(store: Store, ex: Exercise): String? {
    val last = store.lastSets(ex.name) ?: return null
    if (ex.type == "timed") { val t = last.maxOfOrNull { it.reps } ?: return null; return "Target: ${t + 5}s" }
    val top = last.maxWithOrNull(compareBy({ it.w }, { it.reps })) ?: return null
    val nums = Regex("\\d+").findAll(ex.reps).map { it.value.toInt() }.toList()
    val lo = nums.firstOrNull() ?: 8; val hi = nums.lastOrNull() ?: lo
    return when {
        top.w <= 0 -> "Target: ${top.reps + 1} reps"
        top.reps >= hi -> "Target: ${fmt(top.w + 2.5)} kg × $lo"
        else -> "Target: ${fmt(top.w)} kg × ${top.reps + 1}"
    }
}

@Composable
private fun SessionView(store: Store, ri: Int, di: Int, toast: (String) -> Unit, onFinish: () -> Unit) {
    val routine = store.s.routines.getOrNull(ri)
    val day = routine?.days?.getOrNull(di)
    if (routine == null || day == null) { onFinish(); return }
    val wMap = remember(ri, di) { mutableStateMapOf<String, String>() }
    val rMap = remember(ri, di) { mutableStateMapOf<String, String>() }
    var rest by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(rest) { if (rest > 0) { kotlinx.coroutines.delay(1000); rest -= 1; if (rest == 0) toast("Rest over 💪") } }
    androidx.compose.runtime.LaunchedEffect(ri, di) {
        day.exercises.forEachIndexed { ei, ex ->
            val last = store.lastSets(ex.name)
            for (si in 0 until ex.sets) {
                val k = "$ei-$si"
                if (!wMap.containsKey(k)) {
                    wMap[k] = last?.getOrNull(si)?.w?.takeIf { it > 0 }?.let { fmt(it) } ?: ""
                    rMap[k] = last?.getOrNull(si)?.reps?.takeIf { it > 0 }?.toString() ?: ""
                }
            }
        }
    }
    fun volume(): Int {
        var v = 0.0
        wMap.keys.forEach { k -> v += (wMap[k]?.toDoubleOrNull() ?: 0.0) * (rMap[k]?.toIntOrNull() ?: 0) }
        return v.toInt()
    }
    fun finish() {
        val entries = mutableMapOf<String, MutableList<SetLog>>()
        val prs = mutableListOf<String>()
        day.exercises.forEachIndexed { ei, ex ->
            val list = mutableListOf<SetLog>()
            var best = 0.0
            for (si in 0 until ex.sets) {
                val k = "$ei-$si"; val w = wMap[k]?.toDoubleOrNull() ?: 0.0; val r = rMap[k]?.toIntOrNull() ?: 0
                if (r > 0) { list.add(SetLog(w, r)); best = maxOf(best, w * (1 + r / 30.0)) }
            }
            if (list.isNotEmpty()) {
                entries[ex.name] = list
                val prev = store.est1rm(ex.name)
                if (best > 0 && (prev == null || best > prev + 0.01)) prs.add(ex.name)
            }
        }
        store.logSession(routine.name, day.label, entries)
        store.advanceRotation(ri, di)
        toast(if (prs.isEmpty()) "Session saved" else "Saved · PR: ${prs.joinToString(", ")}")
        onFinish()
    }
    Screen {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(routine.name, color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${day.label} · volume ${"%,d".format(volume())} kg", color = Mut, fontSize = 12.sp)
            }
            FilledBtn("Finish", Modifier.width(90.dp)) { finish() }
        }
        Sec("Rest timer", TAmber, Amber) {
            if (rest > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("$rest s", color = Amber, fontSize = 28.sp, fontWeight = FontWeight.Bold); GhostBtn("Stop", Modifier.width(80.dp)) { rest = 0 }
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60, 90, 120).forEach { s -> GhostBtn("${s}s", Modifier.weight(1f)) { rest = s } }
            }
        }
        day.exercises.forEachIndexed { ei, ex ->
            Sec("${ex.name} · ${ex.sets}×${ex.reps}", Card) {
                val e1 = store.est1rm(ex.name)
                if (ex.type != "normal") Text(ex.type.replaceFirstChar { it.uppercase() } + " · rest ${ex.restSec}s", color = Mut, fontSize = 11.sp)
                if (e1 != null) Text("Best ~1RM ${fmt((e1 * 10).toInt() / 10.0)} kg", color = Mut, fontSize = 11.sp)
                progressionTarget(store, ex)?.let { Text(it, color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
                for (si in 0 until ex.sets) {
                    val k = "$ei-$si"
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Set ${si + 1}", color = Mut, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                        if (ex.type == "timed") {
                            OutlinedTextField(rMap[k] ?: "", { rMap[k] = it }, placeholder = { Text("seconds") }, singleLine = true,
                                colors = tf(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        } else {
                            OutlinedTextField(wMap[k] ?: "", { wMap[k] = it }, placeholder = { Text("kg") }, singleLine = true,
                                colors = tf(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(rMap[k] ?: "", { rMap[k] = it }, placeholder = { Text("reps") }, singleLine = true,
                                colors = tf(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(60.dp))
    }
}

/* ---------------- SETTINGS ---------------- */

@Composable
fun SettingsScreen(store: Store, toast: (String) -> Unit) {
    store.tick
    val ctx = LocalContext.current
    Screen {
        Header("Settings")

        Sec(null, Card) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(TGreen), contentAlignment = Alignment.Center) {
                    Text(store.s.name.take(1).ifBlank { "U" }.uppercase(), color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(store.s.name.ifBlank { "Your name" }, color = Txt, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(store.s.email.ifBlank { "on-device · private" }, color = Mut, fontSize = 12.sp)
                }
            }
        }

        var name by remember { mutableStateOf(store.s.name) }
        var email by remember { mutableStateOf(store.s.email) }
        var mobile by remember { mutableStateOf(store.s.mobile) }
        Sec("Personal data", Card) {
            LabeledField("Name", name) { name = it }
            LabeledField("Email", email) { email = it }
            LabeledField("Mobile", mobile) { mobile = it }
            Spacer(Modifier.height(10.dp))
            FilledBtn("Save profile", Modifier.fillMaxWidth()) { store.saveProfile(name.trim(), email.trim(), mobile.trim()); toast("Profile saved") }
        }

        val g = store.s.goals
        var weight by remember { mutableStateOf(store.s.weights.lastOrNull()?.kg?.toString() ?: "") }
        var height by remember { mutableStateOf(store.s.heightCm?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
        var target by remember { mutableStateOf(g.wGoal?.toString() ?: "") }
        var bodyFat by remember { mutableStateOf(store.s.bodyFat?.toString() ?: "") }
        var stepGoal by remember { mutableStateOf(g.stepGoal.toString()) }
        Sec("Stats & metrics", Card) {
            LabeledField("Weight (kg)", weight, KeyboardType.Decimal) { weight = it }
            LabeledField("Height (cm)", height, KeyboardType.Decimal) { height = it }
            val bmi = store.bmi()
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("BMI", color = Mut, fontSize = 13.sp)
                Text(if (bmi == null) "—" else "%.1f (%s)".format(bmi, when { bmi < 18.5 -> "Underweight"; bmi < 25 -> "Normal"; bmi < 30 -> "Overweight"; else -> "Obese" }), color = Txt, fontSize = 13.sp)
            }
            LabeledField("Target weight (kg)", target, KeyboardType.Decimal) { target = it }
            LabeledField("Body fat (%)", bodyFat, KeyboardType.Decimal) { bodyFat = it }
            LabeledField("Daily step goal", stepGoal, KeyboardType.Number) { stepGoal = it }
            Spacer(Modifier.height(10.dp))
            FilledBtn("Save stats", Modifier.fillMaxWidth()) {
                weight.toDoubleOrNull()?.let { store.logWeight(it) }
                store.setHeight(height.toDoubleOrNull())
                store.setBodyFat(bodyFat.toDoubleOrNull())
                store.saveGoals(Goals(g.cal, g.p, g.c, g.f, target.toDoubleOrNull(), stepGoal.toIntOrNull() ?: 8000))
                toast("Stats saved")
            }
        }

        var cal by remember { mutableStateOf(g.cal.toString()) }
        var p by remember { mutableStateOf(g.p.toString()) }
        var c by remember { mutableStateOf(g.c.toString()) }
        var f by remember { mutableStateOf(g.f.toString()) }
        Sec("Daily nutrition goals", Card) {
            LabeledField("Calories", cal, KeyboardType.Number) { cal = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { LabeledField("Protein", p, KeyboardType.Number) { p = it } }
                Box(Modifier.weight(1f)) { LabeledField("Carbs", c, KeyboardType.Number) { c = it } }
                Box(Modifier.weight(1f)) { LabeledField("Fat", f, KeyboardType.Number) { f = it } }
            }
            Spacer(Modifier.height(10.dp))
            FilledBtn("Save goals", Modifier.fillMaxWidth()) {
                store.saveGoals(Goals(cal.toIntOrNull() ?: 2000, p.toIntOrNull() ?: 0, c.toIntOrNull() ?: 0, f.toIntOrNull() ?: 0, g.wGoal, g.stepGoal))
                toast("Goals saved")
            }
        }

        var aiBase by remember { mutableStateOf(store.s.aiBase) }
        var aiKey by remember { mutableStateOf(store.s.aiKey) }
        var aiModel by remember { mutableStateOf(store.s.aiModel) }
        Sec("AI model (open)", Card) {
            Text("Gemma 4 via Gemini API, OpenRouter, or local. Stored on-device.", color = Mut, fontSize = 11.sp)
            LabeledField("Base URL", aiBase) { aiBase = it }
            LabeledField("Model", aiModel) { aiModel = it }
            LabeledField("API key", aiKey) { aiKey = it }
            Spacer(Modifier.height(10.dp))
            FilledBtn("Save AI settings", Modifier.fillMaxWidth()) { store.saveAi(aiBase.trim(), aiKey.trim(), aiModel.trim()); toast("AI settings saved") }
        }

        var remOn by remember { mutableStateOf(store.s.reminderOn) }
        var remHour by remember { mutableStateOf(store.s.reminderHour.toString()) }
        Sec("Daily reminder", Card) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable reminder", color = Txt, fontSize = 14.sp); Switch(remOn, { remOn = it })
            }
            LabeledField("Hour (0–23)", remHour, KeyboardType.Number) { remHour = it }
            Spacer(Modifier.height(10.dp))
            FilledBtn("Save reminder", Modifier.fillMaxWidth()) {
                val h = remHour.toIntOrNull()?.coerceIn(0, 23) ?: 20
                store.saveReminder(remOn, h)
                if (remOn) {
                    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                        toast("Allow notifications for reminders")
                    Reminder.schedule(ctx, h); toast("Reminder set for $h:00")
                } else { Reminder.cancel(ctx); toast("Reminder off") }
            }
        }

        Sec("History & data", Card) {
            val w = store.s.weights
            Text("Weight entries: ${w.size}", color = Mut, fontSize = 12.sp)
            if (w.size >= 2) {
                Spacer(Modifier.height(8.dp))
                val last = w.takeLast(14); val mx = last.maxOf { it.kg }; val mn = last.minOf { it.kg }; val span = (mx - mn).coerceAtLeast(0.0001)
                Row(Modifier.fillMaxWidth().height(80.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    last.forEach { e -> Box(Modifier.weight(1f).fillMaxHeight((0.15 + (e.kg - mn) / span * 0.85).toFloat()).clip(RoundedCornerShape(3.dp))) { Canvas(Modifier.fillMaxSize()) { drawRect(Blue, size = size) } } }
                }
            }
        }

        FilledBtn("Erase all data", Modifier.fillMaxWidth(), bg = TPink, fg = Pink) {
            store.wipe(); toast("All data erased")
        }
        Spacer(Modifier.height(60.dp))
    }
}

@Composable
private fun LabeledField(label: String, value: String, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, color = Mut, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(value, onChange, singleLine = true, colors = tf(),
            keyboardOptions = KeyboardOptions(keyboardType = type), modifier = Modifier.fillMaxWidth())
    }
}
