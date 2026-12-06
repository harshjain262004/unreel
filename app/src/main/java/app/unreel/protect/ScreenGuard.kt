package app.unreel.protect

enum class ProtectedScreen { UNINSTALL, APP_INFO, ACCESSIBILITY }

object ScreenGuard {
    private const val APP_LABEL = "unreel"
    private const val SERVICE_DESCRIPTION = "counts the reels you watch"

    private val uninstallWords = listOf("uninstall")
    private val appInfoWords = listOf("force stop", "clear storage", "clear data", "clear cache", "archive", "storage & cache")
    private val accessibilityWords = listOf(SERVICE_DESCRIPTION, "use unreel", "stop unreel", "turn off unreel", "unreel shortcut")

    fun classify(texts: List<String>): ProtectedScreen? {
        val lower = texts.map { it.lowercase() }
        if (lower.none { APP_LABEL in it }) return null
        fun has(words: List<String>) = lower.any { text -> words.any { it in text } }
        return when {
            has(uninstallWords) -> ProtectedScreen.UNINSTALL
            has(accessibilityWords) -> ProtectedScreen.ACCESSIBILITY
            has(appInfoWords) -> ProtectedScreen.APP_INFO
            else -> null
        }
    }
}
