package app.unreel.detect

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerTest {
    @Test
    fun fullScreenReelViewerCounts() {
        assertTrue(Viewer.isFullScreen(1080, 2200, 1080, 2340))
    }

    @Test
    fun reelCardInHomeFeedDoesNotCount() {
        assertFalse(Viewer.isFullScreen(1080, 1350, 1080, 2340))
    }

    @Test
    fun emptyScreenDoesNotCount() {
        assertFalse(Viewer.isFullScreen(0, 0, 0, 0))
    }
}
