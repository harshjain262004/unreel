package app.unreel.detect

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import app.unreel.UnreelApp
import app.unreel.data.Day
import app.unreel.data.ReelView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ReelCounterService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var rules: Map<String, DetectionRules> = emptyMap()
    private val seenPositions = mutableSetOf<Int>()

    override fun onServiceConnected() {
        rules = DetectionRules.loadAll(assets)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        val appRules = rules[pkg] ?: return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                seenPositions.clear()
                Inspector.record(entryFor(event, null, null, counted = false))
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
        val counted = position != null && seenPositions.add(position)
        if (counted) saveView(pkg)

        Inspector.record(entryFor(event, viewId, parentViewId, counted))
    }

    private fun saveView(pkg: String) {
        val now = System.currentTimeMillis()
        val dao = (application as UnreelApp).db.reels()
        scope.launch { dao.insert(ReelView(day = Day.keyOf(now), timestamp = now, packageName = pkg)) }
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
        scope.cancel()
        super.onDestroy()
    }
}
