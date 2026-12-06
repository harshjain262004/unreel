package app.unreel.detect

data class FeedPost(val position: Int, val isReel: Boolean, val visibleFraction: Float)

object FeedReels {
    private const val MIN_VISIBLE = 0.7f

    fun focusedReel(posts: List<FeedPost>): Int? =
        posts.filter { it.isReel && it.visibleFraction >= MIN_VISIBLE }
            .maxByOrNull { it.visibleFraction }
            ?.position
}

class FeedReelTracker {
    private val counted = mutableSetOf<Int>()

    fun shouldCount(position: Int): Boolean = counted.add(position)

    fun reset() = counted.clear()
}
