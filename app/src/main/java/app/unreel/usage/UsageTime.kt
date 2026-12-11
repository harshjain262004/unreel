package app.unreel.usage

import android.accessibilityservice.AccessibilityService
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Process
import android.provider.Settings

object UsageTime {
    val FEED_APPS = linkedMapOf(
        "com.instagram.android" to "Instagram",
        "com.reddit.frontpage" to "Reddit",
        "com.google.android.youtube" to "YouTube",
        "com.linkedin.android" to "LinkedIn",
    )

    fun foregroundMillis(context: Context, packages: Set<String>, from: Long, to: Long): Map<String, Long> {
        val manager = context.getSystemService(UsageStatsManager::class.java)
        val events = manager.queryEvents(from, to)
        val openedAt = mutableMapOf<String, Long>()
        val totals = packages.associateWith { 0L }.toMutableMap()
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName
            if (pkg !in packages) continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> openedAt.putIfAbsent(pkg, event.timeStamp)
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val start = openedAt.remove(pkg) ?: from
                    totals[pkg] = totals.getValue(pkg) + (event.timeStamp - start)
                }
            }
        }
        openedAt.forEach { (pkg, start) -> totals[pkg] = totals.getValue(pkg) + (to - start) }
        return totals
    }

    fun opens(context: Context, packages: Set<String>, from: Long, to: Long): Map<String, Int> {
        val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, to)
        val event = UsageEvents.Event()
        val resumed = mutableListOf<String>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) resumed += event.packageName
        }
        return Opens.count(resumed, packages, setOf(context.packageName))
    }

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isServiceEnabled(context: Context, service: Class<out AccessibilityService>): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val name = ComponentName(context, service).flattenToString()
        return enabled?.split(':')?.any { it.equals(name, ignoreCase = true) } == true
    }
}
