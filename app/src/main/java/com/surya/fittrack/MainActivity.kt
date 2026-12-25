package com.surya.fittrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.lightColorScheme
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
import kotlinx.coroutines.launch

val Bg = Color(0xFFF3F5F9)
val Card = Color(0xFFFFFFFF)
val Soft = Color(0xFFEEF1F6)
val Line = Color(0xFFE3E7EE)
val Txt = Color(0xFF1A1C20)
val Mut = Color(0xFF5C6470)
val Accent = Color(0xFF1A8F5F)
val Blue = Color(0xFF2F6FE0)
val Amber = Color(0xFFB5730A)
val Pink = Color(0xFFC43A66)
val Violet = Color(0xFF6B40C4)
val TBlue = Color(0xFFE8F0FE)
val TGreen = Color(0xFFE7F6EC)
val TAmber = Color(0xFFFFF3E0)
val TPink = Color(0xFFFDE9EF)
val TViolet = Color(0xFFEEE8FB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appCtx = LocalContext.current.applicationContext
            val store = remember { Store(appCtx) }
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Accent, background = Bg, surface = Card,
                    onPrimary = Color.White, onBackground = Txt, onSurface = Txt
                )
            ) { App(store) }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

@Composable
fun App(store: Store) {
    var tab by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val toast: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }
    val showUndo: (String, () -> Unit) -> Unit = { msg, action ->
        scope.launch {
            val r = snackbar.showSnackbar(msg, actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) action()
        }
    }
    val tabs = listOf(
        Tab("Home", Icons.Filled.Home),
        Tab("Workout", Icons.Filled.FitnessCenter),
        Tab("Foods", Icons.Filled.Restaurant),
        Tab("Settings", Icons.Filled.Settings)
    )
    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Card) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent, selectedTextColor = Accent,
                            indicatorColor = TGreen, unselectedIconColor = Mut, unselectedTextColor = Mut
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
                2 -> FoodsScreen(store, toast, showUndo)
                else -> SettingsScreen(store, toast)
            }
        }
    }
}
