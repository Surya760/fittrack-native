package com.surya.fittrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch

val Accent = Color(0xFF3DDC97)
val Accent2 = Color(0xFF4AA8FF)
val Warn = Color(0xFFFFB020)
val Bad = Color(0xFFFF5C5C)
val Bg = Color(0xFF0F1115)
val Panel = Color(0xFF171A21)
val Panel2 = Color(0xFF1E222B)
val Line = Color(0xFF2A2F3A)
val Mut = Color(0xFF9AA3B2)
val Txt = Color(0xFFE8EAED)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appCtx = LocalContext.current.applicationContext
            val store = remember { Store(appCtx) }
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    background = Bg,
                    surface = Panel,
                    onPrimary = Color(0xFF06251A),
                    onBackground = Txt,
                    onSurface = Txt
                )
            ) {
                App(store)
            }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(store: Store) {
    var tab by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }
    val showUndo: (String, () -> Unit) -> Unit = { msg, action ->
        scope.launch {
            val res = snackbar.showSnackbar(msg, actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) action()
        }
    }

    val tabs = listOf(
        Tab("Home", Icons.Filled.Home),
        Tab("Workout", Icons.Filled.FitnessCenter),
        Tab("Foods", Icons.Filled.Add),
        Tab("Weight", Icons.Filled.MonitorWeight),
        Tab("Goals", Icons.Filled.Settings)
    )

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(tabs[tab].label, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Panel, titleContentColor = Txt
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent,
                            selectedTextColor = Accent,
                            indicatorColor = Panel2,
                            unselectedIconColor = Mut,
                            unselectedTextColor = Mut
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> HomeScreen(store, toast, showUndo)
                1 -> WorkoutScreen(store, toast)
                2 -> FoodsScreen(store, toast)
                3 -> WeightScreen(store, toast)
                else -> GoalsScreen(store, toast)
            }
        }
    }
}
