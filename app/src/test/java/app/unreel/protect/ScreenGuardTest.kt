package app.unreel.protect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenGuardTest {
    @Test
    fun appInfoPageIsProtected() {
        val texts = listOf("Unreel", "Archive", "Uninstall", "Force stop", "Notifications", "Storage & cache", "App info")
        assertEquals(ProtectedScreen.UNINSTALL, ScreenGuard.classify(texts))
    }

    @Test
    fun storagePageIsProtected() {
        assertEquals(ProtectedScreen.APP_INFO, ScreenGuard.classify(listOf("Unreel", "Storage", "Clear storage", "Clear cache")))
    }

    @Test
    fun uninstallDialogIsProtected() {
        val texts = listOf("Unreel", "Do you want to uninstall this app?", "Cancel", "OK")
        assertEquals(ProtectedScreen.UNINSTALL, ScreenGuard.classify(texts))
    }

    @Test
    fun accessibilityDetailPageIsProtected() {
        val texts = listOf(
            "Unreel", "Use Unreel", "Unreel shortcut", "Off", "App info",
            "Counts the reels you watch in Instagram. Everything stays on this phone: Unreel has no internet access.",
        )
        assertEquals(ProtectedScreen.ACCESSIBILITY, ScreenGuard.classify(texts))
    }

    @Test
    fun accessibilityListIsNotProtected() {
        val texts = listOf("Accessibility", "Downloaded apps", "Unreel", "Off", "TalkBack", "Display size and text")
        assertNull(ScreenGuard.classify(texts))
    }

    @Test
    fun otherAppsUninstallIsNotProtected() {
        assertNull(ScreenGuard.classify(listOf("Instagram", "Do you want to uninstall this app?", "OK")))
    }

    @Test
    fun removalUnlocksAfter24Hours() {
        val state = ProtectionState(removalRequestedAt = 1_000L)
        assertFalse(state.isUnlocked(1_000L + ProtectionState.UNLOCK_DELAY_MS - 1))
        assertTrue(state.isUnlocked(1_000L + ProtectionState.UNLOCK_DELAY_MS))
        assertFalse(ProtectionState(null).isUnlocked(Long.MAX_VALUE))
    }
}
