package app.unreel.detect

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import app.unreel.UnreelApp
import app.unreel.data.DailyUsage
import app.unreel.data.Day
import app.unreel.data.ReelView
import app.unreel.protect.ScreenGuard
import app.unreel.ui.BlockActivity
import app.unreel.usage.UsageTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReelCounterService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val app get() = application as UnreelApp
    private var rules: Map<String, DetectionRules> = emptyMap()
    private val seenPositions = mutableSetOf<Int>()

    private var budgetDay = -1L
    private var used = 0
    private var limit: Int? = null
    private var lastBackAt = 0L
    private var lastGuardCheckAt = 0L
    private var reelCheck: Job? = null
    private var lastFeedInspectAt = 0L
    private var feedFocus: Int? = null
    private var feedJob: Job? = null
    private val feedTracker = FeedReelTracker()
    private lateinit var overlays: ReelOverlays
    private var launcherPackage: String? = null

    override fun onServiceConnected() {
        rules = DetectionRules.loadAll(assets)
        overlays = ReelOverlays(this)
        Inspector.logFile = java.io.File(filesDir, "inspector.log")
        launcherPackage = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            ?.activityInfo?.packageName
        refreshBudget()
        scope.launch {
            while (isActive) {
                snapshotUsage()
                delay(USAGE_SNAPSHOT_MS)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg !in rules && pkg != SYSTEM_UI_PACKAGE) {
            resetFeed()
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || (pkg in rules && isOverBudget())) {
            scheduleReelCheck()
        }
        if (isGuarded(pkg)) {
            guard(event)
            return
        }
        val appRules = rules[pkg] ?: return
        if (Day.today() != budgetDay) refreshBudget()

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                seenPositions.clear()
                Inspector.record(entryFor(event, inspectableIds(), null, counted = false))
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> onScrolled(event, pkg, appRules)
        }
    }

    private fun onScrolled(event: AccessibilityEvent, pkg: String, appRules: DetectionRules) {
        val source = event.source
        val viewId = source?.viewIdResourceName
        val parentViewId = source?.parent?.viewIdResourceName
        val isPager = viewId in appRules.pagerViewIds || parentViewId in appRules.pagerViewIds

        // Count a settled page, or the page a first swipe starts from, so the opening reel is not missed.
        val position = when {
            !isPager || event.fromIndex < 0 -> null
            event.fromIndex == event.toIndex -> event.fromIndex
            seenPositions.isEmpty() -> event.fromIndex
            else -> null
        }
        val counted = position != null && position !in seenPositions && !isOverBudget()
        if (counted) {
            seenPositions.add(position!!)
            saveView(pkg)
        }

        Inspector.record(entryFor(event, viewId, parentViewId, counted))
        if (!isPager && source != null) {
            inspectFeed(source)
            if (viewId in appRules.feedListViewIds) onFeedScrolled(event, source, pkg, appRules)
        }
    }

    private fun onFeedScrolled(event: AccessibilityEvent, list: AccessibilityNodeInfo, pkg: String, appRules: DetectionRules) {
        val listBounds = Rect().also(list::getBoundsInScreen)
        val firstPosition = event.fromIndex.coerceAtLeast(0)
        val children = (0 until list.childCount).mapNotNull { i -> list.getChild(i)?.let { i to it } }
        val bounds = mutableMapOf<Int, Rect>()
        val posts = children.map { (i, child) ->
            val rect = Rect().also(child::getBoundsInScreen)
            val position = firstPosition + i
            bounds[position] = rect
            val visible = Rect(rect).takeIf { it.intersect(listBounds) }?.height() ?: 0
            FeedPost(
                position = position,
                isReel = appRules.feedReelViewIds.any { child.findAccessibilityNodeInfosByViewId(it).isNotEmpty() },
                visibleFraction = if (rect.height() > 0) visible / rect.height().toFloat() else 0f,
            )
        }

        val focused = FeedReels.focusedReel(posts)
        if (focused == feedFocus) return
        feedFocus = focused
        feedJob?.cancel()
        if (focused == null) return
        val reelBounds = bounds.getValue(focused)
        feedJob = scope.launch {
            delay(if (isOverBudget()) FEED_SKIP_DELAY_MS else FEED_COUNT_DWELL_MS)
            if (isOverBudget()) {
                feedFocus = null
                skipFeedReel(reelBounds, listBounds)
            } else if (feedTracker.shouldCount(focused)) {
                saveView(pkg)
            }
        }
    }

    private fun skipFeedReel(reel: Rect, list: Rect) {
        val x = list.exactCenterX()
        val startY = list.bottom - list.height() * SWIPE_START_INSET
        val endY = maxOf(list.top + SWIPE_EDGE_PX, startY - (reel.bottom - list.top))
        val swipe = GestureDescription.StrokeDescription(
            Path().apply { moveTo(x, startY); lineTo(x, endY) }, 0, SWIPE_MS, true,
        )
        // Holding still at the end releases with no velocity, so the feed stops instead of flinging past other posts.
        val hold = swipe.continueStroke(Path().apply { moveTo(x, endY) }, 0, SWIPE_HOLD_MS, false)
        dispatchGesture(
            GestureDescription.Builder().addStroke(swipe).build(),
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    dispatchGesture(GestureDescription.Builder().addStroke(hold).build(), null, null)
                }
            },
            null,
        )
        Toast.makeText(this, "Reel skipped", Toast.LENGTH_SHORT).show()
    }

    private fun resetFeed() {
        feedJob?.cancel()
        feedFocus = null
        feedTracker.reset()
    }

    private fun inspectFeed(list: AccessibilityNodeInfo) {
        if (!Inspector.enabled.value) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastFeedInspectAt < FEED_INSPECT_THROTTLE_MS) return
        lastFeedInspectAt = now

        val screen = Rect().also { rootInActiveWindow?.getBoundsInScreen(it) }
        if (screen.isEmpty) return
        val posts = (0 until list.childCount).mapNotNull { i ->
            val child = list.getChild(i) ?: return@mapNotNull null
            val bounds = Rect().also(child::getBoundsInScreen)
            val visible = Rect(bounds).takeIf { it.intersect(screen) }?.height() ?: 0
            val ids = sortedSetOf<String>()
            var reelLabel = false
            findNode(child, maxNodes = FEED_NODES_PER_POST) { node ->
                node.viewIdResourceName?.substringAfter(":id/")?.let(ids::add)
                val label = "${node.contentDescription ?: ""} ${node.text ?: ""}"
                if (label.contains("reel", ignoreCase = true)) reelLabel = true
                false
            }
            "#$i ${visible * 100 / screen.height()}% reelLabel=$reelLabel ids=[${ids.joinToString(",")}]"
        }
        Inspector.record(
            InspectorEntry(
                timestamp = System.currentTimeMillis(),
                type = "FEED",
                className = list.className?.toString(),
                viewId = list.viewIdResourceName,
                parentViewId = posts.joinToString(" | "),
                fromIndex = -1,
                toIndex = -1,
                itemCount = list.childCount,
                counted = false,
            )
        )
    }

    private fun isGuarded(pkg: String) =
        pkg == SETTINGS_PACKAGE || pkg == launcherPackage || "packageinstaller" in pkg

    private fun guard(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastGuardCheckAt < GUARD_THROTTLE_MS) return
        lastGuardCheckAt = now

        val root = rootInActiveWindow ?: return
        if (ScreenGuard.classify(visibleTexts(root)) == null) return
        performGlobalAction(GLOBAL_ACTION_HOME)
        // The home transition would cover the notice if it opened immediately.
        scope.launch {
            delay(HOME_SETTLE_MS)
            startActivity(
                Intent(this@ReelCounterService, BlockActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun visibleTexts(root: AccessibilityNodeInfo): List<String> {
        val texts = mutableListOf<String>()
        val queue = ArrayDeque(listOf(root))
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_GUARD_NODES) {
            val node = queue.removeFirst()
            visited++
            node.text?.let { texts += it.toString() }
            node.contentDescription?.let { texts += it.toString() }
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::addLast)
        }
        return texts
    }

    private fun isOverBudget() = Inspector.forceBlock.value || limit?.let { used >= it } == true

    private fun scheduleReelCheck() {
        if (reelCheck?.isActive == true) return
        reelCheck = scope.launch {
            delay(REEL_CHECK_DELAY_MS)
            checkReels()
        }
    }

    private fun checkReels() {
        val root = rootInActiveWindow
        val appRules = root?.packageName?.toString()?.let(rules::get)
        if (appRules == null || !isOverBudget()) {
            overlays.uncoverTab()
            return
        }

        val screen = Rect().also(root::getBoundsInScreen)
        val viewerOpen = appRules.pagerViewIds.any { id ->
            root.findAccessibilityNodeInfosByViewId(id).any { node ->
                node.isVisibleToUser && Viewer.isFullScreen(Rect().also(node::getBoundsInScreen), screen)
            }
        }
        if (viewerOpen) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastBackAt > BACK_THROTTLE_MS) {
                lastBackAt = now
                seenPositions.clear()
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
            overlays.showBlock(used, limit ?: used, onDismiss = overlays::hideBlock)
        }

        val tab = reelsTabBounds(root, appRules)
        if (tab != null) overlays.coverTab(tab) else overlays.uncoverTab()
    }

    private fun reelsTabBounds(root: AccessibilityNodeInfo, appRules: DetectionRules): Rect? {
        val byId = appRules.reelsTabViewIds.firstNotNullOfOrNull { id ->
            root.findAccessibilityNodeInfosByViewId(id).firstOrNull { it.isVisibleToUser }
        }
        val node = byId ?: findNode(root) { node ->
            node.isVisibleToUser && node.contentDescription?.toString() in appRules.reelsTabDescriptions
        }
        return node?.let { Rect().also(it::getBoundsInScreen) }?.takeIf { !it.isEmpty }
    }

    private fun inspectableIds(): String? {
        if (!Inspector.enabled.value) return null
        val root = rootInActiveWindow ?: return null
        val ids = sortedSetOf<String>()
        findNode(root) { node ->
            node.viewIdResourceName?.substringAfter(":id/")
                ?.takeIf { id -> INSPECT_ID_HINTS.any { it in id } }
                ?.let(ids::add)
            false
        }
        return ids.joinToString(", ").ifEmpty { null }
    }

    private fun findNode(
        root: AccessibilityNodeInfo,
        maxNodes: Int = MAX_GUARD_NODES,
        match: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque(listOf(root))
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val node = queue.removeFirst()
            visited++
            if (match(node)) return node
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::addLast)
        }
        return null
    }

    private fun refreshBudget() {
        val today = Day.today()
        budgetDay = today
        scope.launch {
            val status = app.plan.status(today)
            used = app.db.reels().countOn(today)
            limit = status.budget
        }
    }

    private fun saveView(pkg: String) {
        used++
        val now = System.currentTimeMillis()
        scope.launch { app.db.reels().insert(ReelView(day = Day.keyOf(now), timestamp = now, packageName = pkg)) }
    }

    private suspend fun snapshotUsage() {
        if (!UsageTime.hasUsageAccess(this)) return
        val now = System.currentTimeMillis()
        val today = Day.today()
        val rows = withContext(Dispatchers.IO) {
            (today - 1..today).flatMap { day ->
                val end = minOf(Day.startMillis(day + 1), now)
                UsageTime.foregroundMillis(this@ReelCounterService, UsageTime.FEED_APPS.keys, Day.startMillis(day), end)
                    .map { (pkg, millis) -> DailyUsage(day, pkg, millis) }
            }
        }
        app.db.usage().upsert(rows)
    }

    private fun entryFor(event: AccessibilityEvent, viewId: String?, parentViewId: String?, counted: Boolean) =
        InspectorEntry(
            timestamp = System.currentTimeMillis(),
            type = AccessibilityEvent.eventTypeToString(event.eventType),
            className = event.className?.toString(),
            viewId = viewId,
            parentViewId = parentViewId,
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
            itemCount = event.itemCount,
            counted = counted,
        )

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (::overlays.isInitialized) overlays.hideAll()
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val BACK_THROTTLE_MS = 1_500L
        const val REEL_CHECK_DELAY_MS = 150L
        const val FEED_INSPECT_THROTTLE_MS = 1_000L
        const val FEED_COUNT_DWELL_MS = 2_000L
        const val FEED_SKIP_DELAY_MS = 600L
        const val SWIPE_MS = 450L
        const val SWIPE_HOLD_MS = 120L
        const val SWIPE_START_INSET = 0.1f
        const val SWIPE_EDGE_PX = 10f
        const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        const val FEED_NODES_PER_POST = 80
        val INSPECT_ID_HINTS = listOf("clips", "reel", "tab", "viewer", "pager")
        const val GUARD_THROTTLE_MS = 400L
        const val HOME_SETTLE_MS = 500L
        const val MAX_GUARD_NODES = 500
        const val SETTINGS_PACKAGE = "com.android.settings"
        const val USAGE_SNAPSHOT_MS = 15 * 60_000L
    }
}
