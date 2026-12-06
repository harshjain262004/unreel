package app.unreel.plan

import kotlin.math.pow
import kotlin.math.roundToInt

data class PlanStatus(
    val planDay: Int,
    val baseline: Int?,
    val budget: Int?,
    val heldDays: Int,
) {
    val isBaseline get() = budget == null
    val reelsOff get() = planDay >= Plan.REELS_OFF_DAY
}

data class ScheduleDay(
    val day: Long,
    val planDay: Int,
    val budget: Int?,
    val count: Int?,
    val held: Boolean,
)

object Plan {
    const val BASELINE_DAYS = 3
    private const val WARM_UP_DAYS = 1
    const val REELS_OFF_DAY = 30
    private const val LAST_TAPER_BUDGET = 3.0

    fun budgetFor(planDay: Int, baseline: Int): Int? {
        if (planDay <= BASELINE_DAYS) return null
        if (planDay >= REELS_OFF_DAY) return 0
        val start = baseline.coerceAtLeast(1)
        val ratio = (LAST_TAPER_BUDGET / start).pow(1.0 / (REELS_OFF_DAY - 1 - BASELINE_DAYS))
        return (start * ratio.pow(planDay - BASELINE_DAYS)).roundToInt().coerceAtMost(start)
    }

    // A day over budget holds the schedule instead of advancing it, so progress is never lost.
    fun status(startDay: Long, today: Long, counts: Map<Long, Int>): PlanStatus {
        val elapsed = (today - startDay).toInt() + 1
        if (elapsed <= BASELINE_DAYS) return PlanStatus(elapsed.coerceAtLeast(1), null, null, 0)

        val baseline = baselineOf(startDay, counts)
        var planDay = BASELINE_DAYS + 1
        var held = 0
        for (day in startDay + BASELINE_DAYS until today) {
            if ((counts[day] ?: 0) > budgetFor(planDay, baseline)!!) held++ else planDay++
        }
        return PlanStatus(planDay, baseline, budgetFor(planDay, baseline), held)
    }

    // The install day is partial, so only the full baseline days after it set the average.
    private fun baselineOf(startDay: Long, counts: Map<Long, Int>): Int =
        (WARM_UP_DAYS until BASELINE_DAYS).sumOf { counts[startDay + it] ?: 0 } / (BASELINE_DAYS - WARM_UP_DAYS)

    // Past days use real counts and holds; days after today assume the budget is kept.
    fun schedule(startDay: Long, today: Long, counts: Map<Long, Int>): List<ScheduleDay> {
        val days = (0 until BASELINE_DAYS).map { i ->
            val day = startDay + i
            ScheduleDay(day, i + 1, null, if (day <= today) counts[day] ?: 0 else null, held = false)
        }.toMutableList()
        if (today < startDay + BASELINE_DAYS) return days

        val baseline = baselineOf(startDay, counts)
        var planDay = BASELINE_DAYS + 1
        var day = startDay + BASELINE_DAYS
        while (planDay <= REELS_OFF_DAY) {
            val budget = budgetFor(planDay, baseline)!!
            val count = if (day <= today) counts[day] ?: 0 else null
            val held = day < today && count != null && count > budget
            days += ScheduleDay(day, planDay, budget, count, held)
            if (!held) planDay++
            day++
        }
        return days
    }
}
