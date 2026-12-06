package app.unreel.detect

import java.io.File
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
    var logFile: File? = null

    fun record(entry: InspectorEntry) {
        if (!enabled.value) return
        entries.update { (listOf(entry) + it).take(MAX_ENTRIES) }
        logFile?.appendText(
            "${entry.timestamp} ${entry.type} class=${entry.className} id=${entry.viewId} " +
                "parent=${entry.parentViewId} from=${entry.fromIndex} to=${entry.toIndex} counted=${entry.counted}\n"
        )
    }

    fun clear() {
        entries.update { emptyList() }
        logFile?.delete()
    }
}
