package app.unreel.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.unreel.UnreelApp
import app.unreel.watch.AppWatchService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as UnreelApp
        AppWatchService.start(this)
        setContent {
            UnreelTheme {
                var screen by rememberSaveable { mutableStateOf(Screen.TODAY) }
                if (screen != Screen.TODAY) BackHandler { screen = Screen.TODAY }
                when (screen) {
                    Screen.TODAY -> TodayScreen(
                        dao = app.db.reels(),
                        usageDao = app.db.usage(),
                        plan = app.plan,
                        onOpenGameplan = { screen = Screen.GAMEPLAN },
                        onOpenInspector = { screen = Screen.INSPECTOR },
                    )
                    Screen.GAMEPLAN -> GameplanScreen(dao = app.db.reels(), plan = app.plan, onBack = { screen = Screen.TODAY })
                    Screen.INSPECTOR -> InspectorScreen(onBack = { screen = Screen.TODAY })
                }
            }
        }
    }
}

private enum class Screen { TODAY, GAMEPLAN, INSPECTOR }
