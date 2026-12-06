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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as UnreelApp
        setContent {
            UnreelTheme {
                var showInspector by rememberSaveable { mutableStateOf(false) }
                if (showInspector) {
                    BackHandler { showInspector = false }
                    InspectorScreen(onBack = { showInspector = false })
                } else {
                    TodayScreen(dao = app.db.reels(), plan = app.plan, protection = app.protection, onOpenInspector = { showInspector = true })
                }
            }
        }
    }
}
