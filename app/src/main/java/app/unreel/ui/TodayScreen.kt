package app.unreel.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.unreel.data.Day
import app.unreel.data.ReelDao
import app.unreel.detect.ReelCounterService
import app.unreel.usage.UsageTime
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private const val HISTORY_DAYS = 14
private const val USAGE_REFRESH_MS = 30_000L

private val trackedApps = linkedMapOf(
    "com.instagram.android" to "Instagram",
    "com.reddit.frontpage" to "Reddit",
    "com.google.android.youtube" to "YouTube",
    "com.linkedin.android" to "LinkedIn",
)

@Composable
fun TodayScreen(dao: ReelDao, onOpenInspector: () -> Unit) {
    val context = LocalContext.current
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        onPauseOrDispose { }
    }

    val today = remember(resumeTick) { Day.today() }
    val reelsToday by remember(today) { dao.countFor(today) }.collectAsState(initial = 0)
    val history by remember(today) { dao.dailyCounts(today - HISTORY_DAYS + 1) }.collectAsState(initial = emptyList())

    val serviceOn = remember(resumeTick) { UsageTime.isServiceEnabled(context, ReelCounterService::class.java) }
    val usageOn = remember(resumeTick) { UsageTime.hasUsageAccess(context) }

    var usage by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    LaunchedEffect(today, usageOn) {
        while (usageOn) {
            usage = UsageTime.foregroundMillis(context, trackedApps.keys, Day.startMillis(today), System.currentTimeMillis())
            delay(USAGE_REFRESH_MS)
        }
    }

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!serviceOn) {
                SetupCard(
                    title = "Turn on reel counting",
                    body = "Enable Unreel under Accessibility. It only watches Instagram and never sends anything off this phone.",
                    action = "Open Accessibility settings",
                ) { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            }
            if (!usageOn) {
                SetupCard(
                    title = "Allow usage access",
                    body = "Needed to show how many minutes you spend in each app.",
                    action = "Open usage access settings",
                ) { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            }

            Text("Reels today", style = MaterialTheme.typography.titleMedium)
            Text("$reelsToday", style = MaterialTheme.typography.displayLarge)

            if (usageOn) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Time today", style = MaterialTheme.typography.titleMedium)
                        trackedApps.forEach { (pkg, label) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label)
                                Text("${(usage[pkg] ?: 0L) / 60_000} min")
                            }
                        }
                    }
                }
            }

            Text("Last $HISTORY_DAYS days", style = MaterialTheme.typography.titleMedium)
            HistoryBars(today, history.associate { it.day to it.count })

            TextButton(onClick = onOpenInspector) { Text("Detection inspector") }
        }
    }
}

@Composable
private fun SetupCard(title: String, body: String, action: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onClick) { Text(action) }
        }
    }
}

@Composable
private fun HistoryBars(today: Long, counts: Map<Long, Int>) {
    val days = (today - HISTORY_DAYS + 1..today).toList()
    val max = (counts.values.maxOrNull() ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(140.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEach { day ->
            val count = counts[day] ?: 0
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", style = MaterialTheme.typography.labelSmall)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(count / max.toFloat())
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
