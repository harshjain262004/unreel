package app.unreel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.unreel.BuildConfig
import app.unreel.detect.Inspector
import app.unreel.detect.InspectorEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InspectorScreen(onBack: () -> Unit) {
    val enabled by Inspector.enabled.collectAsState()
    val entries by Inspector.entries.collectAsState()
    val forceBlock by Inspector.forceBlock.collectAsState()

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Text("Detection inspector", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = Inspector::clear) { Text("Clear") }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Record Instagram events", Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { Inspector.enabled.value = it })
            }
            if (BuildConfig.DEBUG) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Test blocking (debug only): treat budget as used up", Modifier.weight(1f))
                    Switch(checked = forceBlock, onCheckedChange = { Inspector.forceBlock.value = it })
                }
            }
            Text(
                "Turn this on, scroll a few reels, then come back. Rows marked COUNTED were counted as reels. " +
                    "If swipes are not counted, the view IDs below tell us what to add to the detection rules.",
                style = MaterialTheme.typography.bodySmall,
            )
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(entries) { entry ->
                    EntryRow(entry)
                    HorizontalDivider()
                }
            }
        }
    }
}

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

@Composable
private fun EntryRow(entry: InspectorEntry) {
    val style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(
            "${timeFormat.format(Date(entry.timestamp))} ${entry.type}${if (entry.counted) "  COUNTED" else ""}",
            style = style,
            color = if (entry.counted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        Text("class=${entry.className}", style = style)
        Text("id=${entry.viewId} parent=${entry.parentViewId}", style = style)
        Text("from=${entry.fromIndex} to=${entry.toIndex} items=${entry.itemCount}", style = style)
    }
}
