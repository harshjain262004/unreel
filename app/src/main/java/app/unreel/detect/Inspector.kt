package app.unreel.detect

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

data class InspectorEntry(
    val timestamp: Long,
    val type: String,
    val className: String?,
    val viewId: String?,
    val parentViewId: String?,
    val fromIndex: Int,
    val toIndex: Int,
    val itemCount: Int,
    val counted: Boolean,
)

object Inspector {
    private const val MAX_ENTRIES = 200

    val enabled = MutableStateFlow(false)
    val forceBlock = MutableStateFlow(false)
    val entries = MutableStateFlow<List<InspectorEntry>>(emptyList())

    fun record(entry: InspectorEntry) {
        if (enabled.value) entries.update { (listOf(entry) + it).take(MAX_ENTRIES) }
    }

    fun clear() = entries.update { emptyList() }
}
