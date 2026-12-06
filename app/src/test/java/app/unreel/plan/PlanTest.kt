package app.unreel.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTest {
    private val start = 100L

    private fun baselineOf(perDay: Int) = (0 until Plan.BASELINE_DAYS).associate { start + it to perDay }

    @Test
    fun firstThreeDaysAreBaselineWithoutBudget() {
        for (offset in 0 until Plan.BASELINE_DAYS) {
            val status = Plan.status(start, start + offset, emptyMap())
            assertTrue(status.isBaseline)
            assertNull(status.budget)
            assertEquals(offset + 1, status.planDay)
        }
    }

    @Test
    fun taperFollowsCurveFromBaseline() {
        assertEquals(170, Plan.budgetFor(4, 200))
        assertEquals(65, Plan.budgetFor(10, 200))
        assertEquals(13, Plan.budgetFor(20, 200))
        assertEquals(3, Plan.budgetFor(29, 200))
        assertEquals(0, Plan.budgetFor(30, 200))
    }

    @Test
    fun budgetNeverRisesAboveSmallBaseline() {
        assertEquals(2, Plan.budgetFor(4, 2))
        assertEquals(1, Plan.budgetFor(10, 0))
    }

    @Test
    fun dayAfterBaselineStartsTaper() {
        val status = Plan.status(start, start + 3, baselineOf(200))
        assertEquals(4, status.planDay)
        assertEquals(200, status.baseline)
        assertEquals(170, status.budget)
    }

    @Test
    fun overBudgetDayHoldsTheSchedule() {
        val counts = baselineOf(200) + mapOf(start + 3 to 171, start + 4 to 100)
        val status = Plan.status(start, start + 5, counts)
        assertEquals(5, status.planDay)
        assertEquals(1, status.heldDays)
    }

    @Test
    fun reelsTurnOffAfterDay30() {
        val status = Plan.status(start, start + 40, baselineOf(200))
        assertTrue(status.reelsOff)
        assertEquals(0, status.budget)
    }

    @Test
    fun scheduleDuringBaselineListsOnlyBaselineDays() {
        val days = Plan.schedule(start, start + 1, mapOf(start to 120))
        assertEquals(listOf(1, 2, 3), days.map { it.planDay })
        assertEquals(listOf(120, 0, null), days.map { it.count })
        assertTrue(days.all { it.budget == null })
    }

    @Test
    fun scheduleRunsToReelsOffDay() {
        val days = Plan.schedule(start, start + 3, baselineOf(200))
        assertEquals(Plan.REELS_OFF_DAY, days.size)
        assertEquals(170, days[3].budget)
        assertEquals(0, days.last().budget)
        assertNull(days.last().count)
    }

    @Test
    fun heldDayRepeatsTheSameBudget() {
        val counts = baselineOf(200) + mapOf(start + 3 to 171)
        val days = Plan.schedule(start, start + 4, counts)
        assertTrue(days[3].held)
        assertEquals(days[3].budget, days[4].budget)
        assertEquals(Plan.REELS_OFF_DAY + 1, days.size)
    }

    @Test
    fun partialInstallDayIsLeftOutOfBaseline() {
        val counts = mapOf(start to 12, start + 1 to 200, start + 2 to 180)
        assertEquals(190, Plan.status(start, start + 3, counts).baseline)
    }
}
