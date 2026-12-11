package app.unreel.pay

object PaymentWatch {
    const val MAX_PAUSE_MS = 15 * 60 * 1000L

    fun shouldResume(foreground: String?, paymentApps: Set<String>, elapsedMs: Long): Boolean =
        elapsedMs >= MAX_PAUSE_MS || (foreground != null && foreground !in paymentApps)
}
