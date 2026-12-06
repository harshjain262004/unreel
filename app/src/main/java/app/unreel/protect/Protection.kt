package app.unreel.protect

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProtectionState(val removalRequestedAt: Long?) {
    fun unlocksAt(): Long? = removalRequestedAt?.plus(UNLOCK_DELAY_MS)

    fun isUnlocked(now: Long): Boolean = unlocksAt()?.let { now >= it } == true

    fun remainingMillis(now: Long): Long = unlocksAt()?.let { (it - now).coerceAtLeast(0) } ?: 0

    companion object {
        const val UNLOCK_DELAY_MS = 24 * 60 * 60 * 1000L
    }
}

class Protection(context: Context) {
    private val prefs = context.getSharedPreferences("protection", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<ProtectionState> = _state.asStateFlow()

    fun requestRemoval(now: Long = System.currentTimeMillis()) = write(now)

    fun cancelRemoval() = write(null)

    private fun read() = ProtectionState(prefs.getLong(KEY_REQUESTED_AT, -1).takeIf { it >= 0 })

    private fun write(requestedAt: Long?) {
        prefs.edit().apply { if (requestedAt == null) remove(KEY_REQUESTED_AT) else putLong(KEY_REQUESTED_AT, requestedAt) }.apply()
        _state.value = ProtectionState(requestedAt)
    }

    private companion object {
        const val KEY_REQUESTED_AT = "removal_requested_at"
    }
}
