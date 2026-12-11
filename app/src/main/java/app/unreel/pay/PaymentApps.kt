package app.unreel.pay

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

object PaymentApps {
    private val knownPackages = setOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.dreamplug.androidapp",
        "com.mobikwik_new",
        "money.super.payments",
        "com.sbi.lotusintouch",
        "com.csam.icici.bank.imobile",
        "com.snapwork.hdfc",
        "com.axis.mobile",
        "com.msf.kbank.mobile",
    )

    fun installed(context: Context): Set<String> {
        val upiHandlers = context.packageManager
            .queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay")), PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
        return (upiHandlers + knownPackages).toSet()
    }
}
