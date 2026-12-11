package app.unreel.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.unreel.BuildConfig
import app.unreel.data.Day
import app.unreel.data.ReelDao
import app.unreel.data.UsageDao
import app.unreel.detect.ReelCounterService
import app.unreel.watch.AccessibilitySwitch
import app.unreel.plan.Plan
import app.unreel.plan.PlanRepository
import app.unreel.plan.PlanStatus
import app.unreel.usage.UsageTime
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val HISTORY_DAYS = 14
private const val USAGE_REFRESH_MS = 30_000L
private const val FILL_MS = 700
private const val INSTAGRAM = "com.instagram.android"
private const val REDDIT = "com.reddit.frontpage"
private val NeutralBar = Color(0xFF9A9AA0)
private val InstagramColor = Color(0xFFF0507E)
private val RedditColor = Color(0xFFFF6A2B)

@Composable
fun TodayScreen(dao: ReelDao, usageDao: UsageDao, plan: PlanRepository, onOpenGameplan: () -> Unit, onOpenInspector: () -> Unit) {
    val context = LocalContext.current
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        onPauseOrDispose { }
    }

    val today = remember(resumeTick) { Day.today() }
    val reelsToday by remember(today) { dao.countFor(today) }.collectAsState(initial = 0)
    val status by remember(today) { plan.statusFlow(today) }.collectAsState(initial = null)
    val schedule by remember(today) { plan.scheduleFlow(today) }.collectAsState(initial = emptyList())
    val history by remember(today) { dao.dailyCounts(today - HISTORY_DAYS + 1) }.collectAsState(initial = emptyList())

    val paymentModeOn = remember(resumeTick) { AccessibilitySwitch.canSwitch(context) }
    val serviceOn = remember(resumeTick) { paymentModeOn || UsageTime.isServiceEnabled(context, ReelCounterService::class.java) }
    val usageOn = remember(resumeTick) { UsageTime.hasUsageAccess(context) }

    var usage by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var opensToday by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(today, usageOn) {
        while (usageOn) {
            val start = Day.startMillis(today)
            val now = System.currentTimeMillis()
            usage = UsageTime.foregroundMillis(context, UsageTime.FEED_APPS.keys, start, now)
            opensToday = UsageTime.opens(context, setOf(INSTAGRAM, REDDIT), start, now)
            delay(USAGE_REFRESH_MS)
        }
    }
    val storedUsage by remember(today) { usageDao.since(today - HISTORY_DAYS + 1) }.collectAsState(initial = emptyList())
    fun opensHistory(pkg: String) =
        storedUsage.filter { it.packageName == pkg }.associate { it.day to it.opens } + (today to (opensToday[pkg] ?: 0))

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(36.dp),
        ) {
            Header(today)

            if (!serviceOn || !usageOn || !paymentModeOn) {
                Setup(
                    serviceOn = serviceOn,
                    usageOn = usageOn,
                    paymentModeOn = paymentModeOn,
                    openAccessibility = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    openUsage = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                )
            }

            if (usageOn) OpensCorners(opensToday)

            status?.let { Hero(it, reelsToday, today, onOpenGameplan) }

            if (usageOn) TimeToday(usage)

            History(today, history.associate { it.day to it.count }, schedule.associate { it.day to it.budget })

            if (usageOn) {
                OpensHistory(today, "Instagram", opensHistory(INSTAGRAM), InstagramColor)
                OpensHistory(today, "Reddit", opensHistory(REDDIT), RedditColor)
            }

            if (BuildConfig.DEBUG) Pressable(onClick = onOpenInspector, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(
                    "Detection inspector",
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Header(today: Long) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Unreel", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        Text(
            LocalDate.ofEpochDay(today).format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Hero(status: PlanStatus, reelsToday: Int, today: Long, onOpenGameplan: () -> Unit) {
    val budget = status.budget
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            val fraction = budget?.let { budgetFraction(reelsToday, it).coerceAtMost(1f) } ?: 0f
            Ring(fraction, showProgress = budget != null)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$reelsToday", style = MaterialTheme.typography.displayLarge)
                Text(
                    when {
                        budget == null -> "reels today"
                        status.reelsOff -> "reels are off"
                        else -> "of $budget reels"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                status.isBaseline -> {
                    val limitsStart = LocalDate.ofEpochDay(today + Plan.BASELINE_DAYS - status.planDay + 1)
                    Stat("Baseline", "Day ${status.planDay} of ${Plan.BASELINE_DAYS}", Modifier.weight(1f))
                    Stat("Limits start", limitsStart.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()), Modifier.weight(1f))
                }
                status.reelsOff -> {
                    Stat("Plan", "Day ${status.planDay}", Modifier.weight(1f))
                    Stat("Reels", "Off for good", Modifier.weight(1f))
                }
                else -> {
                    Stat("Plan", "Day ${status.planDay} of ${Plan.REELS_OFF_DAY}", Modifier.weight(1f))
                    Stat("Tomorrow", "${Plan.budgetFor(status.planDay + 1, status.baseline ?: 0)} reels", Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Pressable(onClick = onOpenGameplan, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Gameplan", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (status.heldDays > 0) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Schedule held ${status.heldDays} ${if (status.heldDays == 1) "day" else "days"} for going over budget",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Ring(fraction: Float, showProgress: Boolean) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val sweep by animateFloatAsState(fraction, tween(FILL_MS, easing = EaseOut), label = "ring")
    val accent = budgetColor(sweep)
    Canvas(Modifier.fillMaxSize()) {
        if (showProgress) {
            drawCircle(
                Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)),
                radius = size.minDimension * 0.62f,
            )
        }
        val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke.width, size.height - stroke.width)
        val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
        drawArc(track, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        if (showProgress && sweep > 0f) {
            drawArc(accent, -90f, 360f * sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TimeToday(usage: Map<String, Long>) {
    val max = (usage.values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    Section("Time today", trailing = formatDuration(usage.values.sum())) {
        Panel {
            UsageTime.FEED_APPS.forEach { (pkg, label) ->
                val millis = usage[pkg] ?: 0L
                val fill by animateFloatAsState(millis / max.toFloat(), tween(FILL_MS, easing = EaseOut), label = "usage")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            formatDuration(millis),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (millis == 0L) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box(
                        Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
                    }
                }
            }
        }
    }
}

@Composable
private fun History(today: Long, counts: Map<Long, Int>, budgets: Map<Long, Int?>) {
    val past = counts.filterKeys { it < today }.values
    val trailing = if (past.isEmpty()) null else "avg ${past.sum() / past.size} a day"
    Section("Reels, last $HISTORY_DAYS days", trailing = trailing) {
        Panel {
            DayBarChart(historyDays(today), today, counts, color = { day, value -> barColor(value, budgets[day]) })
        }
    }
}

@Composable
private fun OpensHistory(today: Long, label: String, opens: Map<Long, Int>, color: Color) {
    val past = opens.filterKeys { it < today }.values
    val trailing = if (past.isEmpty()) null else "avg ${past.sum() / past.size} a day"
    Section("$label opens, last $HISTORY_DAYS days", trailing = trailing) {
        Panel {
            DayBarChart(historyDays(today), today, opens, color = { _, _ -> color }, height = 110)
        }
    }
}

private fun historyDays(today: Long) = (today - HISTORY_DAYS + 1..today).toList()

@Composable
private fun OpensCorners(opens: Map<String, Int>) {
    Row(Modifier.fillMaxWidth()) {
        OpensStat(opens[INSTAGRAM] ?: 0, "Instagram opens", Alignment.Start, Modifier.weight(1f))
        OpensStat(opens[REDDIT] ?: 0, "Reddit opens", Alignment.End, Modifier.weight(1f))
    }
}

@Composable
private fun OpensStat(count: Int, label: String, alignment: Alignment.Horizontal, modifier: Modifier) {
    Column(modifier, horizontalAlignment = alignment) {
        Text("$count", style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// Solid colours so the black bar labels stay readable in dark mode.
private fun barColor(count: Int, budget: Int?): Color =
    if (budget == null) NeutralBar else budgetColor(budgetFraction(count, budget))

@Composable
private fun Setup(serviceOn: Boolean, usageOn: Boolean, paymentModeOn: Boolean, openAccessibility: () -> Unit, openUsage: () -> Unit) {
    Section("Finish setup") {
        Panel {
            SetupStep(
                number = 1,
                done = serviceOn,
                title = "Turn on reel counting",
                body = "Enable Unreel under Accessibility. It only watches Instagram and has no internet access.",
                onClick = openAccessibility,
            )
            SetupStep(
                number = 2,
                done = usageOn,
                title = "Allow usage access",
                body = "Shows how long you spend in each app.",
                onClick = openUsage,
            )
            SetupStep(
                number = 3,
                done = paymentModeOn,
                title = "Enable payment mode",
                body = "Payment apps refuse to work while Unreel is on. Connect to a computer and run make grant so Unreel only switches on inside Instagram and Settings.",
                onClick = {},
            )
        }
    }
}

@Composable
private fun SetupStep(number: Int, done: Boolean, title: String, body: String, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(28.dp).clip(CircleShape)
                    .background(if (done) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (done) "✓" else "$number",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (!done) Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val minutes = millis / 60_000
    return if (minutes < 60) "${minutes}m" else "${minutes / 60}h ${minutes % 60}m"
}
