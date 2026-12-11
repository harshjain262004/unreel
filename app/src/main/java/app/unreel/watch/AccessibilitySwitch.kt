package app.unreel.watch

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import app.unreel.detect.ReelCounterService

object AccessibilitySwitch {
    fun canSwitch(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun setEnabled(context: Context, enabled: Boolean) {
        val resolver = context.contentResolver
        val current = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val component = ComponentName(context, ReelCounterService::class.java).flattenToString()
        Settings.Secure.putString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, withService(current, component, enabled))
        if (enabled) Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
    }

    fun withService(current: String?, component: String, enabled: Boolean): String {
        val others = current.orEmpty().split(':').filter { it.isNotBlank() && !it.equals(component, ignoreCase = true) }
        return (if (enabled) others + component else others).joinToString(":")
    }
}
