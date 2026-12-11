package app.unreel.watch

object WatchedApps {
    const val INSTAGRAM = "com.instagram.android"
    const val SETTINGS = "com.android.settings"
    val INSTALLERS = setOf("com.google.android.packageinstaller", "com.android.packageinstaller")

    // Payment apps block payments while a third party accessibility service is on, so it only runs where it is needed.
    val NEEDING_ACCESSIBILITY = setOf(INSTAGRAM, SETTINGS) + INSTALLERS

    fun needsAccessibility(foreground: String?): Boolean = foreground in NEEDING_ACCESSIBILITY
}
