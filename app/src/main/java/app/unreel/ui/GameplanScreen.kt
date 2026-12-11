package app.unreel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.unreel.data.Day
import app.unreel.data.ReelDao
import app.unreel.plan.Plan
import app.unreel.plan.PlanRepository
import app.unreel.plan.ScheduleDay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

private val rules = listOf(
    "Days run 4 AM to 4 AM, so late-night scrolling counts toward the day it started.",
    "The first ${Plan.BASELINE_DAYS} days only count. Day 1 is a warm-up; your budget starts from your average over days 2 and 3.",
    "From day ${Plan.BASELINE_DAYS + 1} the budget shrinks a little every day and reaches zero on day ${Plan.REELS_OFF_DAY}.",
    "Going over budget holds the schedule: tomorrow keeps today's budget. Progress is never reset.",
    "A reel in your feed counts after about 2 seconds on screen.",
    "Once the budget is used, reels are blocked, feed reels are covered and muted, and the Reels tab is hidden.",
    "Payment apps pause Unreel while they are open, and it switches back on as soon as you leave them.",
    "Unreel can only be removed from a computer.",
)

@Composable
fun GameplanScreen(dao: ReelDao, plan: PlanRepository, onBack: () -> Unit) {
    val today = remember { Day.today() }
    val status by remember(today) { plan.statusFlow(today) }.collectAsState(initial = null)
    val schedule by remember(today) { plan.scheduleFlow(today) }.collectAsState(initial = emptyList())
    val reelsToday by remember(today) { dao.countFor(today) }.collectAsState(initial = 0)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pressable(onClick = onBack) {
                        Text("‹", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.headlineMedium)
                    }
                    Text("Gameplan", style = MaterialTheme.typography.titleLarge)
                }
            }

            status?.let { current ->
                item {
                    Panel(Modifier.padding(top = 12.dp)) {
                        Text("Today", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            when {
                                current.isBaseline -> "Baseline, day ${current.planDay} of ${Plan.BASELINE_DAYS}"
                                current.reelsOff -> "Reels are off"
                                else -> "Day ${current.planDay} of ${Plan.REELS_OFF_DAY}"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            todaySummary(current.budget, reelsToday),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        current.baseline?.let {
                            Text("Your baseline: $it reels a day", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { SectionTitle("How it works") }
            item {
                Panel {
                    rules.forEach { rule ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.padding(top = 9.dp).size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
                            Text(rule, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item { SectionTitle("Schedule") }
            if (schedule.none { it.budget != null }) {
                item {
                    Text(
                        "Daily budgets appear once the baseline is done.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(schedule, key = { it.day }) { day -> ScheduleRow(day, isToday = day.day == today) }
        }
    }
}

private fun todaySummary(budget: Int?, used: Int): String = when (budget) {
    null -> "No limit yet. $used reels counted today."
    0 -> "Limit 0. Reels stay off from here."
    else -> "Limit $budget reels. $used used, ${(budget - used).coerceAtLeast(0)} left. Resets at 4 AM."
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        Modifier.padding(top = 20.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ScheduleRow(day: ScheduleDay, isToday: Boolean) {
    val past = day.count != null && !isToday
    val color = when {
        day.budget == null || day.count == null -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
        else -> budgetColor(budgetFraction(day.count, day.budget))
    }
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isToday) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.width(4.dp).height(32.dp).clip(CircleShape).background(color))
        Column(Modifier.weight(1f)) {
            Text(
                if (isToday) "Today" else LocalDate.ofEpochDay(day.day).format(dateFormat),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                when {
                    day.budget == null -> "Baseline, day ${day.planDay}"
                    day.held -> "Day ${day.planDay}, held"
                    else -> "Day ${day.planDay}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            when {
                day.budget == null -> day.count?.let { "$it reels" } ?: "Counting"
                day.count == null -> if (day.budget == 0) "Reels off" else "${day.budget}"
                else -> "${day.count} / ${day.budget}"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = if (past || isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
