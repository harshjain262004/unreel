package app.unreel.detect

import android.graphics.Rect

object Viewer {
    private const val MIN_SCREEN_FRACTION = 0.8f

    // Reels inside the home feed reuse viewer IDs, so only a near full screen view counts as the reel viewer.
    fun isFullScreen(viewWidth: Int, viewHeight: Int, screenWidth: Int, screenHeight: Int): Boolean =
        screenWidth > 0 && screenHeight > 0 &&
            viewWidth >= screenWidth * MIN_SCREEN_FRACTION &&
            viewHeight >= screenHeight * MIN_SCREEN_FRACTION

    fun isFullScreen(view: Rect, screen: Rect) = isFullScreen(view.width(), view.height(), screen.width(), screen.height())
}
