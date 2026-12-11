package app.unreel.usage

import org.junit.Assert.assertEquals
import org.junit.Test

class OpensTest {
    private val ig = "com.instagram.android"
    private val reddit = "com.reddit.frontpage"
    private val home = "com.sec.android.app.launcher"
    private val unreel = "app.unreel"

    private fun count(vararg resumed: String) = Opens.count(resumed.toList(), setOf(ig, reddit), setOf(unreel))

    @Test
    fun eachReturnFromAnotherAppIsAnOpen() {
        assertEquals(mapOf(ig to 2, reddit to 1), count(home, ig, home, reddit, ig))
    }

    @Test
    fun movingWithinTheSameAppIsNotAnOpen() {
        assertEquals(1, count(home, ig, ig, ig)[ig])
    }

    @Test
    fun unreelBlockScreenDoesNotCreateAnOpen() {
        assertEquals(1, count(home, ig, unreel, ig)[ig])
    }
}
