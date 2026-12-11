package app.unreel.pay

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
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PaymentWatchService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (!started) {
            started = true
            scope.launch { watch(intent?.getStringExtra(EXTRA_PACKAGE)) }
        }
        return START_NOT_STICKY
    }

    private suspend fun watch(paymentPackage: String?) {
        val paymentApps = PaymentApps.installed(this)
        val usage = getSystemService(UsageStatsManager::class.java)
        val startedAt = SystemClock.elapsedRealtime()
        var foreground = paymentPackage
        var lastQuery = System.currentTimeMillis() - LOOKBACK_MS

        while (scope.isActive) {
            delay(POLL_MS)
            val now = System.currentTimeMillis()
            foreground = latestResumed(usage, lastQuery, now) ?: foreground
            lastQuery = now
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            if (PaymentWatch.shouldResume(foreground, paymentApps, elapsed)) break
        }
        AccessibilitySwitch.setEnabled(this, true)
        stopSelf()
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

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Payment mode", NotificationManager.IMPORTANCE_LOW))
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Payment mode")
            .setContentText("Unreel is paused while a payment app is open.")
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "payment_mode"
        private const val NOTIFICATION_ID = 1
        private const val EXTRA_PACKAGE = "package"
        private const val POLL_MS = 500L
        private const val LOOKBACK_MS = 5_000L

        fun start(context: Context, paymentPackage: String) {
            context.startForegroundService(
                Intent(context, PaymentWatchService::class.java).putExtra(EXTRA_PACKAGE, paymentPackage)
            )
        }
    }
}
