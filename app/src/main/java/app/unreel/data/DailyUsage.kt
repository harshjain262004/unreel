package app.unreel.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Upsert

@Entity(tableName = "daily_usage", primaryKeys = ["day", "packageName"])
data class DailyUsage(val day: Long, val packageName: String, val millis: Long)

@Dao
interface UsageDao {
    @Upsert
    suspend fun upsert(rows: List<DailyUsage>)
}
