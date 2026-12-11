package app.unreel.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchTest {
    private val unreel = "app.unreel/app.unreel.detect.ReelCounterService"
    private val other = "com.microsoft.appmanager/com.microsoft.Mirroring"

    @Test
    fun onlyWatchedAppsNeedAccessibility() {
        assertTrue(WatchedApps.needsAccessibility("com.instagram.android"))
        assertTrue(WatchedApps.needsAccessibility("com.android.settings"))
        assertTrue(WatchedApps.needsAccessibility("com.google.android.packageinstaller"))
        assertFalse(WatchedApps.needsAccessibility("com.google.android.apps.nbu.paisa.user"))
        assertFalse(WatchedApps.needsAccessibility("com.sec.android.app.launcher"))
        assertFalse(WatchedApps.needsAccessibility(null))
    }

    @Test
    fun disablingKeepsOtherServices() {
        assertEquals(other, AccessibilitySwitch.withService("$other:$unreel", unreel, enabled = false))
    }

    @Test
    fun enablingAddsOnce() {
        assertEquals("$other:$unreel", AccessibilitySwitch.withService("$other:$unreel", unreel, enabled = true))
        assertEquals(unreel, AccessibilitySwitch.withService(null, unreel, enabled = true))
    }
}
