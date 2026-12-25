@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.surya.fittrack

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max
import kotlin.math.min

@Composable
private fun tfColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Txt, unfocusedTextColor = Txt,
    focusedContainerColor = Panel2, unfocusedContainerColor = Panel2,
    focusedBorderColor = Accent, unfocusedBorderColor = Line,
    cursorColor = Accent,
    focusedLabelColor = Mut, unfocusedLabelColor = Mut,
    focusedPlaceholderColor = Mut, unfocusedPlaceholderColor = Mut
)

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title.uppercase(), color = Mut, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun Pill(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Txt, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Mut, fontSize = 11.sp)
    }
}

@Composable
private fun MacroRing(eaten: Int, goal: Int) {
    val pct = if (goal > 0) min(1f, eaten.toFloat() / goal) else 0f
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(130.dp)) {
        Canvas(Modifier.size(130.dp)) {
            val stroke = 12.dp.toPx()
            val d = size.minDimension - stroke
            val topLeft = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(Panel2, 0f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(
                if (eaten > goal) Bad else Accent, -90f, 360f * pct, false,
                topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${goal - eaten}", color = Txt, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("kcal left", color = Mut, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MacroBar(name: String, v: Int, goal: Int, color: Color) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, color = Txt, fontSize = 13.sp)
            Text("$v / $goal g", color = Txt, fontSize = 13.sp)
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).let { it }) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Panel2, size = size)
                    val w = if (goal > 0) min(1f, v.toFloat() / goal) else 0f
                    drawRect(color, size = Size(size.width * w, size.height))
                }
            }
        }
    }
}

@Composable
private fun AccentButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF06251A))
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun OutlineButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = Panel2, contentColor = Txt)
    ) { Text(text) }
}

@Composable
fun HomeScreen(store: Store, toast: (String) -> Unit, showUndo: (String, () -> Unit) -> Unit) {
    store.tick // subscribe to changes
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current

    var meal by remember { mutableStateOf(store.currentMeal) }
    var parseText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var detectedTitle by remember { mutableStateOf("") }
    var detected by remember { mutableStateOf<List<DetectedFood>>(emptyList()) }
    var pendingMode by remember { mutableStateOf("") }
    var reanalyze by remember { mutableStateOf<(suspend (String) -> List<DetectedFood>)?>(null) }

    val photoFile = remember { File(ctx.cacheDir, "images").apply { mkdirs() }.let { File(it, "capture.jpg") } }
    val photoUri = remember {
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", photoFile)
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (!ok) return@rememberLauncherForActivityResult
        if (pendingMode == "barcode") {
            reanalyze = null
            detectedTitle = "Reading barcode…"; detected = emptyList()
            scope.launch {
                val code = Net.scanBarcode(photoFile)
                if (code == null) { toast("No barcode found — fill the frame and retry"); detectedTitle = ""; return@launch }
                val food = Net.lookupBarcode(code)
                if (food == null) { toast("Not in OpenFoodFacts ($code) — add it under Foods"); detectedTitle = "" }
                else { detectedTitle = "Scanned product"; detected = listOf(food) }
            }
        } else {
            reanalyze = { hint -> Net.analyzePhoto(photoFile, store.s.aiBase, store.s.aiKey, store.s.aiModel, hint) }
            detectedTitle = "Analysing photo…"; detected = emptyList()
            scope.launch {
                try {
                    val items = Net.analyzePhoto(photoFile, store.s.aiBase, store.s.aiKey, store.s.aiModel)
                    if (items.isEmpty()) { toast("Nothing detected — try again or type it"); detectedTitle = "" }
                    else { detectedTitle = "Detected in photo"; detected = items }
                } catch (e: Exception) {
                    toast("Photo analysis failed: ${e.message}"); detectedTitle = ""
                }
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (store.s.aiKey.isBlank()) { toast("Set your AI model under Goals first"); return@rememberLauncherForActivityResult }
        reanalyze = { hint -> Net.analyzeImageUri(ctx, uri, store.s.aiBase, store.s.aiKey, store.s.aiModel, hint) }
        detectedTitle = "Analysing image…"; detected = emptyList()
        scope.launch {
            try {
                val items = Net.analyzeImageUri(ctx, uri, store.s.aiBase, store.s.aiKey, store.s.aiModel)
                if (items.isEmpty()) { toast("Nothing detected — try another image or type it"); detectedTitle = "" }
                else { detectedTitle = "Detected in image"; detected = items }
            } catch (e: Exception) {
                toast("Image analysis failed: ${e.message}"); detectedTitle = ""
            }
        }
    }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (text != null) { parseText = text; runParse(store, meal, parseText) { m -> toast(m); parseText = "" } }
    }

    val totals = store.totals()
    val g = store.s.goals

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        val streak = store.streak()
        if (streak > 0) {
            Text("🔥 $streak day streak", color = Warn, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 10.dp))
        }
        SectionCard("Today") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MacroRing(totals[0], g.cal)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    MacroBar("Protein", totals[1], g.p, Accent)
                    MacroBar("Carbs", totals[2], g.c, Accent2)
                    MacroBar("Fat", totals[3], g.f, Warn)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Pill("${totals[0]}", "eaten")
                Pill("${g.cal}", "goal")
                Pill("${store.day().water}", "water")
            }
        }

        StepsCard(store, toast)

        SectionCard("Water") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton("−") { store.addWater(-1) }
                Pill("${store.day().water}", "of 8 glasses", Modifier.weight(1f))
                AccentButton("+ glass") { store.addWater(1) }
            }
        }

        SectionCard("Last 7 days") {
            val data = store.last7Calories()
            val mx = maxOf(g.cal, data.maxOf { it.second }).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(110.dp), verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                data.forEach { (_, cal) ->
                    val h = (cal.toFloat() / mx).coerceIn(0.02f, 1f)
                    Box(Modifier.weight(1f).fillMaxHeight(h).clip(RoundedCornerShape(4.dp))) {
                        Canvas(Modifier.fillMaxSize()) { drawRect(if (cal > g.cal) Bad else Accent, size = size) }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                data.forEach { (lbl, _) ->
                    Text(lbl, color = Mut, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            val logged = data.map { it.second }.filter { it > 0 }
            val avg = if (logged.isEmpty()) 0 else logged.average().toInt()
            Spacer(Modifier.height(8.dp))
            Text("Avg $avg kcal on logged days · goal ${g.cal}", color = Mut, fontSize = 12.sp)
        }

        SectionCard("Log food") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { m ->
                    FilterChip(
                        selected = meal == m,
                        onClick = { meal = m; store.currentMeal = m },
                        label = { Text(m, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Accent,
                            selectedLabelColor = Color(0xFF06251A),
                            containerColor = Panel2,
                            labelColor = Mut
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("🎤 Speak", Modifier.weight(1f)) {
                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Say your meal")
                    }
                    try { voice.launch(i) } catch (e: Exception) { toast("Voice not available — type instead") }
                }
                OutlineButton("📷 Photo", Modifier.weight(1f)) {
                    if (store.s.aiKey.isBlank()) { toast("Set your AI model under Goals first") }
                    else { pendingMode = "photo"; try { takePicture.launch(photoUri) } catch (e: Exception) { toast("Camera unavailable") } }
                }
                OutlineButton("▦ Barcode", Modifier.weight(1f)) {
                    pendingMode = "barcode"; try { takePicture.launch(photoUri) } catch (e: Exception) { toast("Camera unavailable") }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlineButton("🖼️  Upload image from gallery", Modifier.fillMaxWidth()) {
                if (store.s.aiKey.isBlank()) toast("Set your AI model under Goals first")
                else pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = parseText, onValueChange = { parseText = it },
                    placeholder = { Text("Type a meal: 2 roti, dal, chai") },
                    singleLine = true, colors = tfColors(), modifier = Modifier.weight(1f)
                )
                AccentButton("Add") {
                    runParse(store, meal, parseText) { m -> toast(m); parseText = "" }
                }
            }

            if (detectedTitle.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                DetectedCard(detectedTitle, detected,
                    onAdd = { store.addDetected(it); toast("${it.n} added") },
                    onAddAll = { detected.forEach { store.addDetected(it) }; detected = emptyList(); detectedTitle = "" },
                    onDismiss = { detected = emptyList(); detectedTitle = "" },
                    onRecheck = reanalyze?.let { re ->
                        { hint ->
                            detectedTitle = "Re-checking…"; detected = emptyList()
                            scope.launch {
                                try {
                                    val items = re(hint)
                                    if (items.isEmpty()) { toast("Still nothing — try describing it differently"); detectedTitle = "" }
                                    else { detectedTitle = "Re-checked"; detected = items }
                                } catch (e: Exception) { toast("Re-check failed: ${e.message}"); detectedTitle = "" }
                            }
                        }
                    })
            }

            if (store.s.recent.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Recent", color = Mut, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.s.recent.forEach { f ->
                        Text(f.n, color = Txt, fontSize = 12.sp, modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Panel2)
                            .clickable { store.addFood(f); toast("${f.n} added") }
                            .padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchText, onValueChange = { searchText = it },
                placeholder = { Text("…or search a single food") },
                singleLine = true, colors = tfColors(), modifier = Modifier.fillMaxWidth()
            )
            if (searchText.isNotBlank()) {
                val q = searchText.lowercase()
                val hits = store.allFoods().filter {
                    it.n.lowercase().contains(q) || it.k.any { k -> k.contains(q) }
                }.take(6)
                hits.forEach { f ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            VegDot(f.veg)
                            Spacer(Modifier.width(8.dp))
                            Text(f.n, color = Txt, fontSize = 13.sp)
                        }
                        OutlineButton("Add") { store.addFood(f); searchText = ""; toast("${f.n} added") }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            val log = store.day().log
            if (log.isEmpty()) {
                Text("Nothing logged yet today.", color = Mut, fontSize = 13.sp)
            } else {
                log.forEachIndexed { i, x ->
                    HorizontalDivider(color = Line)
                    key(x) {
                        val dismiss = rememberSwipeToDismissBoxState(
                            confirmValueChange = { v ->
                                if (v != SwipeToDismissBoxValue.Settled) {
                                    val removed = store.removeLog(i)
                                    if (removed != null) showUndo("Removed ${removed.n}") { store.readdLog(removed) }
                                    true
                                } else false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismiss,
                            backgroundContent = {
                                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                                    Text("Delete", color = Bad, fontSize = 13.sp,
                                        modifier = Modifier.align(Alignment.CenterEnd))
                                }
                            }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().background(Panel).padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(x.n, color = Txt, fontSize = 14.sp)
                                    Text("${x.meal} · ${x.cal} kcal · P${x.p} C${x.c} F${x.f}", color = Mut, fontSize = 12.sp)
                                }
                                Text("✕", color = Mut, fontSize = 16.sp, modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                                    .clickable {
                                        val removed = store.removeLog(i)
                                        if (removed != null) showUndo("Removed ${removed.n}") { store.readdLog(removed) }
                                    })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectedCard(
    title: String, items: List<DetectedFood>,
    onAdd: (DetectedFood) -> Unit, onAddAll: () -> Unit, onDismiss: () -> Unit,
    onRecheck: ((String) -> Unit)? = null
) {
    var correction by remember { mutableStateOf("") }
    Card(colors = CardDefaults.cardColors(containerColor = Panel2), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            items.forEach { it0 ->
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(it0.n, color = Txt, fontSize = 13.sp)
                        Text("${it0.cal} kcal · P${it0.p} C${it0.c} F${it0.f} · ${it0.s}", color = Mut, fontSize = 11.sp)
                    }
                    AccentButton("Add") { onAdd(it0) }
                }
            }
            if (items.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentButton("Add all") { onAddAll() }
                    OutlineButton("Dismiss") { onDismiss() }
                }
                Text("AI/label estimates — review before trusting.", color = Mut, fontSize = 11.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
            if (onRecheck != null) {
                Spacer(Modifier.height(12.dp))
                Text("Wrong? Tell the AI what it is:", color = Mut, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = correction, onValueChange = { correction = it },
                        placeholder = { Text("e.g. 2 aloo parathas with curd") },
                        singleLine = true, colors = tfColors(), modifier = Modifier.weight(1f)
                    )
                    AccentButton("Re-check") { if (correction.isNotBlank()) onRecheck?.invoke(correction.trim()) }
                }
            }
        }
    }
}

@Composable
private fun StepsCard(store: Store, toast: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    fun syncHealth() {
        scope.launch {
            try {
                store.syncHealth(Health.readToday(ctx))
                toast("Synced from Health Connect")
            } catch (e: Exception) { toast("Sync failed: ${e.message}") }
        }
    }
    val hcPerm = rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { grantedPerms ->
        if (grantedPerms.isNotEmpty()) { Health.scheduleSync(ctx); syncHealth() }
        else toast("Health Connect permission not granted")
    }
    var granted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 29 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) perm.launch(Manifest.permission.ACTIVITY_RECOGNITION) }
    if (granted) {
        DisposableEffect(Unit) {
            val sm = ctx.getSystemService(SensorManager::class.java)
            val sensor = sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) { store.setStepsFromSensor(e.values[0].toInt()) }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            if (sensor != null) sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm?.unregisterListener(listener) }
        }
    }
    val steps = store.day().steps
    val goal = store.s.goals.stepGoal.coerceAtLeast(1)
    var manual by remember { mutableStateOf("") }
    val burned = store.day().burned
    SectionCard("Steps") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("$steps", color = Txt, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("of $goal steps" + if (burned > 0) "  ·  $burned kcal burned" else "", color = Mut, fontSize = 12.sp)
            }
            Text("${(steps * 100 / goal).coerceAtMost(100)}%", color = Accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        OutlineButton("⌚ Sync watch (Fitbit / Samsung)", Modifier.fillMaxWidth()) {
            if (Health.available(ctx)) hcPerm.launch(Health.permissions)
            else toast("Health Connect isn't available on this device")
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Panel2, size = size)
                drawRect(Accent, size = Size(size.width * (steps.toFloat() / goal).coerceIn(0f, 1f), size.height))
            }
        }
        val hr = store.day().restHr
        val sleepMin = store.day().sleepMin
        if (hr > 0 || sleepMin > 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                (if (hr > 0) "❤ $hr bpm avg" else "") +
                    (if (hr > 0 && sleepMin > 0) "   ·   " else "") +
                    (if (sleepMin > 0) "😴 ${sleepMin / 60}h ${sleepMin % 60}m" else ""),
                color = Mut, fontSize = 13.sp
            )
        }
        if (!granted) {
            Spacer(Modifier.height(10.dp))
            Text("No step permission — enter manually:", color = Mut, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(manual, { manual = it }, placeholder = { Text("steps") }, singleLine = true,
                    colors = tfColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f))
                AccentButton("Save") { manual.toIntOrNull()?.let { store.setStepsManual(it); manual = ""; toast("Steps saved") } }
            }
        }
    }
}

private fun runParse(store: Store, meal: String, text: String, done: (String) -> Unit) {
    if (text.isBlank()) { done("Type what you ate"); return }
    store.currentMeal = meal
    val r = MealParser.parse(text, store.allFoods())
    r.added.forEach { (f, q) -> store.addFood(f, q) }
    val msg = when {
        r.added.isNotEmpty() && r.misses.isEmpty() -> "${r.added.size} item(s) logged"
        r.added.isNotEmpty() -> "${r.added.size} logged · couldn't match: ${r.misses.joinToString(", ")}"
        else -> "Couldn't match: ${r.misses.joinToString(", ")}"
    }
    done(msg)
}

@Composable
fun WeightScreen(store: Store, toast: (String) -> Unit) {
    store.tick
    var input by remember { mutableStateOf("") }
    var heightInput by remember {
        mutableStateOf(store.s.heightCm?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionCard("Log weight") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it },
                    placeholder = { Text("kg") }, singleLine = true, colors = tfColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                AccentButton("Save") {
                    val v = input.toDoubleOrNull()
                    if (v == null) toast("Enter a weight") else { store.logWeight(v); input = ""; toast("Weight saved") }
                }
            }
        }
        SectionCard("Body & BMI") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = heightInput, onValueChange = { heightInput = it },
                    placeholder = { Text("Height (cm)") }, singleLine = true, colors = tfColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                AccentButton("Save") { store.setHeight(heightInput.toDoubleOrNull()); toast("Height saved") }
            }
            Spacer(Modifier.height(10.dp))
            val bmi = store.bmi()
            if (bmi == null) {
                Text("Add your height and log a weight to see your BMI.", color = Mut, fontSize = 12.sp)
            } else {
                val cat = when {
                    bmi < 18.5 -> "Underweight"; bmi < 25 -> "Normal"; bmi < 30 -> "Overweight"; else -> "Obese"
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Pill(String.format("%.1f", bmi), "BMI")
                    Pill(cat, "category")
                }
            }
        }
        SectionCard("Trend") {
            val w = store.s.weights
            val now = w.lastOrNull()?.kg
            val start = w.firstOrNull()?.kg
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Pill(now?.let { "$it kg" } ?: "—", "current")
                Pill(store.s.goals.wGoal?.let { "$it kg" } ?: "—", "goal")
                Pill(if (now != null && start != null) {
                    val ch = now - start; (if (ch > 0) "+" else "") + String.format("%.1f", ch) + " kg"
                } else "—", "since start")
            }
            Spacer(Modifier.height(10.dp))
            if (w.isEmpty()) {
                Text("No entries yet — log your first weight above.", color = Mut, fontSize = 13.sp)
            } else {
                val last = w.takeLast(14)
                val mx = last.maxOf { it.kg }; val mn = last.minOf { it.kg }; val span = max(0.0001, mx - mn)
                Row(Modifier.fillMaxWidth().height(120.dp), verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    last.forEach { e ->
                        val h = (0.15 + (e.kg - mn) / span * 0.85).toFloat()
                        Box(Modifier.weight(1f).fillMaxHeight(h).clip(RoundedCornerShape(4.dp))) {
                            Canvas(Modifier.fillMaxSize()) { drawRect(Accent2, size = size) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FoodsScreen(store: Store, toast: (String) -> Unit) {
    store.tick
    var name by remember { mutableStateOf("") }
    var cal by remember { mutableStateOf("") }
    var serve by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    var f by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionCard("Add a custom food") {
            FieldLabel("Name"); FTF(name) { name = it }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("Calories"); FTF(cal, KeyboardType.Number) { cal = it } }
                Column(Modifier.weight(1f)) { FieldLabel("Serving"); FTF(serve) { serve = it } }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("Protein g"); FTF(p, KeyboardType.Number) { p = it } }
                Column(Modifier.weight(1f)) { FieldLabel("Carbs g"); FTF(c, KeyboardType.Number) { c = it } }
            }
            Spacer(Modifier.height(10.dp))
            FieldLabel("Fat g"); FTF(f, KeyboardType.Number) { f = it }
            Spacer(Modifier.height(12.dp))
            AccentButton("Save food") {
                val kc = cal.toIntOrNull()
                if (name.isBlank() || kc == null) toast("Name and calories required")
                else {
                    store.addCustom(Food(name.trim(), kc, p.toIntOrNull() ?: 0, c.toIntOrNull() ?: 0,
                        f.toIntOrNull() ?: 0, serve.ifBlank { "1 serving" }, listOf(name.lowercase())))
                    name = ""; cal = ""; serve = ""; p = ""; c = ""; f = ""; toast("Food saved")
                }
            }
        }
        SectionCard("My foods") {
            if (store.s.custom.isEmpty()) {
                Text("Your custom foods will appear here.", color = Mut, fontSize = 13.sp)
            } else {
                store.s.custom.forEachIndexed { i, food ->
                    HorizontalDivider(color = Line)
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(food.n, color = Txt, fontSize = 14.sp)
                            Text("${food.cal} kcal · ${food.s} · P${food.p} C${food.c} F${food.f}", color = Mut, fontSize = 12.sp)
                        }
                        Text("✕", color = Mut, fontSize = 16.sp,
                            modifier = Modifier.padding(8.dp).clickable { store.removeCustom(i) })
                    }
                }
            }
        }
    }
}

@Composable
fun GoalsScreen(store: Store, toast: (String) -> Unit) {
    store.tick
    val g = store.s.goals
    var cal by remember { mutableStateOf(g.cal.toString()) }
    var p by remember { mutableStateOf(g.p.toString()) }
    var c by remember { mutableStateOf(g.c.toString()) }
    var f by remember { mutableStateOf(g.f.toString()) }
    var w by remember { mutableStateOf(g.wGoal?.toString() ?: "") }
    var stepGoal by remember { mutableStateOf(g.stepGoal.toString()) }
    var aiBase by remember { mutableStateOf(store.s.aiBase) }
    var key by remember { mutableStateOf(store.s.aiKey) }
    var model by remember { mutableStateOf(store.s.aiModel) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionCard("Daily goals") {
            FieldLabel("Calorie target"); FTF(cal, KeyboardType.Number) { cal = it }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("Protein g"); FTF(p, KeyboardType.Number) { p = it } }
                Column(Modifier.weight(1f)) { FieldLabel("Carbs g"); FTF(c, KeyboardType.Number) { c = it } }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { FieldLabel("Fat g"); FTF(f, KeyboardType.Number) { f = it } }
                Column(Modifier.weight(1f)) { FieldLabel("Weight goal kg"); FTF(w, KeyboardType.Decimal) { w = it } }
            }
            Spacer(Modifier.height(10.dp))
            FieldLabel("Daily step goal"); FTF(stepGoal, KeyboardType.Number) { stepGoal = it }
            Spacer(Modifier.height(12.dp))
            AccentButton("Save goals") {
                store.saveGoals(Goals(cal.toIntOrNull() ?: 2000, p.toIntOrNull() ?: 0,
                    c.toIntOrNull() ?: 0, f.toIntOrNull() ?: 0, w.toDoubleOrNull(), stepGoal.toIntOrNull() ?: 8000))
                toast("Goals saved")
            }
        }
        SectionCard("AI model (open)") {
            Text("Used for photo macros and AI workout routines. Defaults to Google's Gemma 4 " +
                "(open model) via the Gemini API's OpenAI-compatible endpoint — paste your free " +
                "Google AI Studio key below. Also works with OpenRouter/Groq, or a local Ollama " +
                "server (leave the key blank). Settings stay on this device.", color = Mut, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            FieldLabel("Base URL"); FTF(aiBase) { aiBase = it }
            Spacer(Modifier.height(10.dp))
            FieldLabel("Model"); FTF(model) { model = it }
            Spacer(Modifier.height(10.dp))
            FieldLabel("API key (blank for local)"); FTF(key) { key = it }
            Spacer(Modifier.height(12.dp))
            AccentButton("Save") { store.saveAi(aiBase.trim(), key.trim(), model.trim()); toast("AI settings saved") }
        }

        SectionCard("Daily reminder") {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            var on by remember { mutableStateOf(store.s.reminderOn) }
            var hour by remember { mutableStateOf(store.s.reminderHour.toString()) }
            val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                val h = hour.toIntOrNull()?.coerceIn(0, 23) ?: 20
                if (granted) { Reminder.schedule(ctx, h); toast("Reminder set for $h:00") }
                else { on = false; store.saveReminder(false, h); toast("Notifications permission denied") }
            }
            Text("A daily nudge to log your meals.", color = Mut, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Enable reminder", color = Txt, fontSize = 14.sp)
                Switch(checked = on, onCheckedChange = { on = it })
            }
            Spacer(Modifier.height(10.dp))
            FieldLabel("Hour (0–23)"); FTF(hour, KeyboardType.Number) { hour = it }
            Spacer(Modifier.height(12.dp))
            AccentButton("Save reminder") {
                val h = hour.toIntOrNull()?.coerceIn(0, 23) ?: 20
                store.saveReminder(on, h)
                if (on) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else { Reminder.schedule(ctx, h); toast("Reminder set for $h:00") }
                } else { Reminder.cancel(ctx); toast("Reminder off") }
            }
        }
    }
}

@Composable
fun WorkoutScreen(store: Store, toast: (String) -> Unit) {
    store.tick
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current

    var requirement by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var manualName by remember { mutableStateOf("") }
    var exName by remember { mutableStateOf("") }
    var exSets by remember { mutableStateOf("") }
    var exReps by remember { mutableStateOf("") }
    val manualEx = remember { mutableStateListOf<Exercise>() }
    var session by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val planFile = remember { File(ctx.cacheDir, "images").apply { mkdirs() }.let { File(it, "plan.jpg") } }
    val planUri = remember { FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", planFile) }

    fun handleRoutine(block: suspend () -> Routine?) {
        if (store.s.aiKey.isBlank()) { toast("Set your AI model under Goals first"); return }
        busy = true
        scope.launch {
            try {
                val r = block()
                if (r == null) toast("Couldn't read a routine — try again")
                else { store.addRoutine(r); toast("Saved: ${r.name}") }
            } catch (e: Exception) {
                toast("Failed: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    val pickPlan = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) handleRoutine { Net.extractRoutineFromImageUri(ctx, uri, store.s.aiBase, store.s.aiKey, store.s.aiModel) }
    }
    val scanPlan = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) handleRoutine {
            Net.extractRoutineFromImageUri(ctx, android.net.Uri.fromFile(planFile), store.s.aiBase, store.s.aiKey, store.s.aiModel)
        }
    }

    val sess = session
    if (sess != null) {
        SessionView(store, sess.first, sess.second, toast) { session = null }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {

        SectionCard(if (busy) "Build with AI  •  working…" else "Build with AI") {
            Text("Describe what you want and let Gemini draft a routine.", color = Mut, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = requirement, onValueChange = { requirement = it },
                placeholder = { Text("e.g. 4-day push/pull/legs for muscle gain, gym, intermediate") },
                colors = tfColors(), minLines = 2, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            AccentButton(if (busy) "Working…" else "Generate routine") {
                if (requirement.isBlank()) toast("Describe what you want first")
                else handleRoutine { Net.buildRoutine(requirement, store.s.aiBase, store.s.aiKey, store.s.aiModel) }
            }
        }

        SectionCard("From an image") {
            Text("Have a plan as a photo or screenshot? Extract it into an editable routine.", color = Mut, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("🖼️ Upload", Modifier.weight(1f)) {
                    if (store.s.aiKey.isBlank()) toast("Set your AI model under Goals first")
                    else pickPlan.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                OutlineButton("📷 Scan", Modifier.weight(1f)) {
                    if (store.s.aiKey.isBlank()) toast("Set your AI model under Goals first")
                    else try { scanPlan.launch(planUri) } catch (e: Exception) { toast("Camera unavailable") }
                }
            }
        }

        SectionCard("Create manually") {
            FieldLabel("Routine name"); FTF(manualName) { manualName = it }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(2f)) { FieldLabel("Exercise"); FTF(exName) { exName = it } }
                Column(Modifier.weight(1f)) { FieldLabel("Sets"); FTF(exSets, KeyboardType.Number) { exSets = it } }
                Column(Modifier.weight(1f)) { FieldLabel("Reps"); FTF(exReps) { exReps = it } }
            }
            Spacer(Modifier.height(8.dp))
            OutlineButton("+ Add exercise") {
                if (exName.isBlank()) toast("Enter an exercise name")
                else {
                    manualEx.add(Exercise(exName.trim(), exSets.toIntOrNull() ?: 3, exReps.ifBlank { "10" }))
                    exName = ""; exSets = ""; exReps = ""
                }
            }
            manualEx.forEachIndexed { i, e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("• ${e.name} — ${e.sets}×${e.reps}", color = Txt, fontSize = 13.sp)
                    Text("✕", color = Mut, fontSize = 15.sp, modifier = Modifier.padding(4.dp).clickable { manualEx.removeAt(i) })
                }
            }
            if (manualEx.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                AccentButton("Save routine") {
                    val nm = manualName.ifBlank { "My routine" }
                    store.addRoutine(Routine(nm, mutableListOf(WorkoutDay("Routine", manualEx.toMutableList()))))
                    manualName = ""; manualEx.clear(); toast("Routine saved")
                }
            }
        }

        SectionCard("My routines") {
            if (store.s.routines.isEmpty()) {
                Text("No routines yet — build one above.", color = Mut, fontSize = 13.sp)
            } else {
                store.s.routines.forEachIndexed { i, r ->
                    if (i > 0) Spacer(Modifier.height(8.dp))
                    RoutineCard(store, i, r) { di -> session = i to di }
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(store: Store, i: Int, r: Routine, onStartDay: (Int) -> Unit) {
    var editing by remember(i) { mutableStateOf(false) }
    var nameField by remember(i, r.name) { mutableStateOf(r.name) }
    var newDay by remember(i) { mutableStateOf("") }
    Card(colors = CardDefaults.cardColors(containerColor = Panel2), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                if (editing) {
                    OutlinedTextField(nameField, { nameField = it }, singleLine = true,
                        colors = tfColors(), modifier = Modifier.weight(1f))
                } else {
                    Text(r.name, color = Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (editing) "Done" else "Edit", color = Accent2, fontSize = 13.sp,
                    modifier = Modifier.padding(4.dp).clickable {
                        if (editing && nameField.trim() != r.name) store.renameRoutine(i, nameField.trim())
                        editing = !editing
                    })
                Text("✕", color = Mut, fontSize = 16.sp,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp).clickable { store.removeRoutine(i) })
            }
            r.days.forEachIndexed { d, day ->
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(day.label, color = Txt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    if (editing) Text("remove day", color = Bad, fontSize = 11.sp,
                        modifier = Modifier.clickable { store.removeDay(i, d) })
                    else if (day.exercises.isNotEmpty()) Text("▶ Start", color = Accent2, fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onStartDay(d) })
                }
                day.exercises.forEachIndexed { e, ex ->
                    Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        val extra = if (ex.notes.isNotBlank()) " — ${ex.notes}" else ""
                        Text("•  ${ex.name}  ·  ${ex.sets}×${ex.reps}$extra", color = Mut, fontSize = 12.sp,
                            modifier = Modifier.weight(1f))
                        if (editing) Text("✕", color = Mut, fontSize = 13.sp,
                            modifier = Modifier.padding(start = 6.dp).clickable { store.removeExercise(i, d, e) })
                    }
                }
                if (editing) AddExerciseRow(store, i, d)
            }
            if (editing) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) { FieldLabel("New day (e.g. Day 2 - Pull)"); FTF(newDay) { newDay = it } }
                    OutlineButton("+ Day") { store.addDay(i, newDay.trim()); newDay = "" }
                }
            }
        }
    }
}

@Composable
private fun SessionView(store: Store, ri: Int, di: Int, toast: (String) -> Unit, onFinish: () -> Unit) {
    val routine = store.s.routines.getOrNull(ri)
    val day = routine?.days?.getOrNull(di)
    if (routine == null || day == null) { onFinish(); return }

    val checked = remember(ri, di) { mutableStateMapOf<String, Boolean>() }
    var rest by remember { mutableIntStateOf(0) }
    LaunchedEffect(rest) {
        if (rest > 0) {
            delay(1000)
            rest -= 1
            if (rest == 0) toast("Rest over 💪")
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(routine.name, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(day.label, color = Mut, fontSize = 12.sp)
            }
            AccentButton("Finish") { onFinish() }
        }
        Spacer(Modifier.height(14.dp))

        SectionCard("Rest timer") {
            if (rest > 0) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$rest s", color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    OutlineButton("Stop") { rest = 0 }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120).forEach { secs ->
                        OutlineButton("${secs}s", Modifier.weight(1f)) { rest = secs }
                    }
                }
            }
        }

        day.exercises.forEachIndexed { ei, ex ->
            SectionCard("${ex.name} · ${ex.sets}×${ex.reps}") {
                if (ex.notes.isNotBlank()) {
                    Text(ex.notes, color = Mut, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (si in 0 until ex.sets) {
                        val keyStr = "$ei-$si"
                        val done = checked[keyStr] == true
                        Box(Modifier.size(40.dp).clip(CircleShape)
                            .background(if (done) Accent else Panel2)
                            .clickable { checked[keyStr] = !done },
                            contentAlignment = Alignment.Center) {
                            Text("${si + 1}", color = if (done) Color(0xFF06251A) else Mut,
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AddExerciseRow(store: Store, i: Int, d: Int) {
    var n by remember(i, d) { mutableStateOf("") }
    var s by remember(i, d) { mutableStateOf("") }
    var reps by remember(i, d) { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(2f)) { FieldLabel("Exercise"); FTF(n) { n = it } }
        Column(Modifier.weight(1f)) { FieldLabel("Sets"); FTF(s, KeyboardType.Number) { s = it } }
        Column(Modifier.weight(1f)) { FieldLabel("Reps"); FTF(reps) { reps = it } }
        OutlineButton("+") {
            if (n.isNotBlank()) {
                store.addExercise(i, d, Exercise(n.trim(), s.toIntOrNull() ?: 3, reps.ifBlank { "10" }))
                n = ""; s = ""; reps = ""
            }
        }
    }
}

@Composable
private fun VegDot(veg: String) {
    val c = when (veg) { "nonveg" -> Bad; "egg" -> Warn; else -> Accent }
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c))
}

@Composable
private fun FieldLabel(t: String) { Text(t, color = Mut, fontSize = 12.sp) }

@Composable
private fun FTF(value: String, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true, colors = tfColors(),
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth()
    )
}
