package app.unreel.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "daily_usage", primaryKeys = ["day", "packageName"])
data class DailyUsage(
    val day: Long,
    val packageName: String,
    val millis: Long,
    @ColumnInfo(defaultValue = "0") val opens: Int = 0,
)

@Dao
interface UsageDao {
    @Upsert
    suspend fun upsert(rows: List<DailyUsage>)

    @Query("SELECT * FROM daily_usage WHERE day >= :fromDay")
    fun since(fromDay: Long): Flow<List<DailyUsage>>
}
