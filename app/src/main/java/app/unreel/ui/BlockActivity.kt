package app.unreel.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        render(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        render(intent)
    }

    private fun render(intent: Intent) {
        val used = intent.getIntExtra(EXTRA_USED, 0)
        val limit = intent.getIntExtra(EXTRA_LIMIT, 0)
        val protected = intent.getStringExtra(EXTRA_MODE) == MODE_PROTECTED
        val reelsOff = limit == 0
        val title = when {
            protected -> "Unreel is protected."
            reelsOff -> "Reels are off."
            else -> "That's today's reels."
        }
        val body = when {
            protected -> "Removing Unreel takes a 24\u00A0hour wait. Open Unreel and request removal, and it unlocks tomorrow."
            reelsOff -> "You made it through the taper. DMs and the rest of Instagram still work."
            else -> "You watched $used of $limit. Your budget resets at 4\u00A0AM, and DMs still work."
        }
        setContent {
            UnreelTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp)) {
                        Spacer(Modifier.weight(1f))
                        Text(title, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (protected) {
                                PrimaryButton("Open Unreel", onClick = ::openApp)
                                SecondaryButton("Close", onClick = ::finish)
                            } else {
                                PrimaryButton("Close", onClick = ::finish)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openApp() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_PROTECTED = "protected"
        const val EXTRA_USED = "used"
        const val EXTRA_LIMIT = "limit"
    }
}
