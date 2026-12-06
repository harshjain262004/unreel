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
}
