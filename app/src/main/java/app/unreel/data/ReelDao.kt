package app.unreel.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReelDao {
    @Insert
    suspend fun insert(view: ReelView)

    @Query("SELECT COUNT(*) FROM reel_views WHERE day = :day")
    fun countFor(day: Long): Flow<Int>

    @Query("SELECT day, COUNT(*) AS count FROM reel_views WHERE day >= :fromDay GROUP BY day ORDER BY day")
    fun dailyCounts(fromDay: Long): Flow<List<DayCount>>
}
