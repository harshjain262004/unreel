package app.unreel.detect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedReelsTest {
    @Test
    fun mostlyVisibleReelIsFocused() {
        val posts = listOf(
            FeedPost(3, isReel = false, visibleFraction = 1f),
            FeedPost(4, isReel = true, visibleFraction = 0.85f),
        )
        assertEquals(4, FeedReels.focusedReel(posts))
    }

    @Test
    fun reelScrollingPastIsNotFocused() {
        assertNull(FeedReels.focusedReel(listOf(FeedPost(4, isReel = true, visibleFraction = 0.4f))))
    }

    @Test
    fun photoPostsAreNeverFocused() {
        assertNull(FeedReels.focusedReel(listOf(FeedPost(2, isReel = false, visibleFraction = 1f))))
    }

    @Test
    fun mostVisibleReelWins() {
        val posts = listOf(FeedPost(5, true, 0.72f), FeedPost(6, true, 0.95f))
        assertEquals(6, FeedReels.focusedReel(posts))
    }

    @Test
    fun eachReelCountsOnce() {
        val tracker = FeedReelTracker()
        assertTrue(tracker.shouldCount(4))
        assertFalse(tracker.shouldCount(4))
        tracker.reset()
        assertTrue(tracker.shouldCount(4))
    }
}
