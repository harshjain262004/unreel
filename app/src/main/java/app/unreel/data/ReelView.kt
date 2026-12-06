package app.unreel.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "reel_views", indices = [Index("day")])
data class ReelView(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val timestamp: Long,
    val packageName: String,
)

data class DayCount(val day: Long, val count: Int)
