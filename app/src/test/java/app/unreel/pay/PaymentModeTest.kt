package app.unreel.pay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentModeTest {
    private val unreel = "app.unreel/app.unreel.detect.ReelCounterService"
    private val other = "com.microsoft.appmanager/com.microsoft.Mirroring"
    private val gpay = "com.google.android.apps.nbu.paisa.user"

    @Test
    fun disablingKeepsOtherServices() {
        assertEquals(other, AccessibilitySwitch.withService("$other:$unreel", unreel, enabled = false))
    }

    @Test
    fun enablingAddsOnce() {
        assertEquals("$other:$unreel", AccessibilitySwitch.withService("$other:$unreel", unreel, enabled = true))
        assertEquals(unreel, AccessibilitySwitch.withService(null, unreel, enabled = true))
    }

    @Test
    fun staysPausedWhilePaymentAppIsInFront() {
        assertFalse(PaymentWatch.shouldResume(gpay, setOf(gpay), 1_000))
        assertFalse(PaymentWatch.shouldResume(null, setOf(gpay), 1_000))
    }

    @Test
    fun resumesWhenAnyOtherAppComesToFront() {
        assertTrue(PaymentWatch.shouldResume("com.instagram.android", setOf(gpay), 1_000))
        assertTrue(PaymentWatch.shouldResume("com.android.settings", setOf(gpay), 1_000))
    }

    @Test
    fun resumesAfterMaxPause() {
        assertTrue(PaymentWatch.shouldResume(gpay, setOf(gpay), PaymentWatch.MAX_PAUSE_MS))
    }
}
