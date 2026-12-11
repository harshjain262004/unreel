package app.unreel.watch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import app.unreel.UnreelApp
import app.unreel.data.DailyUsage
import app.unreel.data.Day
import app.unreel.usage.UsageTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppWatchService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (!running) {
            running = true
            scope.launch { watchForeground() }
            scope.launch { snapshotUsage() }
        }
        return START_STICKY
    }

    private suspend fun watchForeground() {
        val usage = getSystemService(UsageStatsManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        var lastQuery = System.currentTimeMillis() - LOOKBACK_MS
        var foreground: String? = null
        var enabled: Boolean? = null

        while (scope.isActive) {
            if (!power.isInteractive) {
                delay(SCREEN_OFF_POLL_MS)
                continue
            }
            val now = System.currentTimeMillis()
            foreground = latestResumed(usage, lastQuery, now) ?: foreground
            lastQuery = now
            val wanted = WatchedApps.needsAccessibility(foreground)
            if (wanted != enabled && AccessibilitySwitch.canSwitch(this)) {
                AccessibilitySwitch.setEnabled(this, wanted)
                enabled = wanted
            }
            delay(POLL_MS)
        }
    }

    private fun latestResumed(usage: UsageStatsManager, from: Long, to: Long): String? {
        val events = usage.queryEvents(from, to)
        val event = UsageEvents.Event()
        var latest: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) latest = event.packageName
        }
        return latest
    }

    private suspend fun snapshotUsage() {
        val db = (application as UnreelApp).db
        while (scope.isActive) {
            if (UsageTime.hasUsageAccess(this)) {
                val now = System.currentTimeMillis()
                val today = Day.today()
                val rows = (today - 1..today).flatMap { day ->
                    val start = Day.startMillis(day)
                    val end = minOf(Day.startMillis(day + 1), now)
                    val opens = UsageTime.opens(this, UsageTime.FEED_APPS.keys, start, end)
                    UsageTime.foregroundMillis(this, UsageTime.FEED_APPS.keys, start, end)
                        .map { (pkg, millis) -> DailyUsage(day, pkg, millis, opens[pkg] ?: 0) }
                }
                db.usage().upsert(rows)
            }
            delay(USAGE_SNAPSHOT_MS)
        }
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Unreel running", NotificationManager.IMPORTANCE_MIN))
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Unreel is active")
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "watch"
        private const val NOTIFICATION_ID = 1
        private const val POLL_MS = 300L
        private const val SCREEN_OFF_POLL_MS = 2_000L
        private const val LOOKBACK_MS = 60_000L
        private const val USAGE_SNAPSHOT_MS = 15 * 60_000L

        fun start(context: Context) {
            context.startForegroundService(Intent(context, AppWatchService::class.java))
        }
    }
}
