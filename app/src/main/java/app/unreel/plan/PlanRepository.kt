package app.unreel.plan

import android.content.Context
import app.unreel.data.Day
import app.unreel.data.ReelDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class PlanRepository(context: Context, private val dao: ReelDao) {
    private val prefs = context.getSharedPreferences("plan", Context.MODE_PRIVATE)

    suspend fun startDay(): Long {
        if (prefs.contains(KEY_START_DAY)) return prefs.getLong(KEY_START_DAY, 0)
        val start = dao.earliestDay() ?: Day.today()
        prefs.edit().putLong(KEY_START_DAY, start).apply()
        return start
    }

    suspend fun status(today: Long): PlanStatus {
        val start = startDay()
        return Plan.status(start, today, dao.countsSince(start).associate { it.day to it.count })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun statusFlow(today: Long): Flow<PlanStatus> =
        flow { emit(startDay()) }.flatMapLatest { start ->
            dao.dailyCounts(start).map { counts -> Plan.status(start, today, counts.associate { it.day to it.count }) }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun scheduleFlow(today: Long): Flow<List<ScheduleDay>> =
        flow { emit(startDay()) }.flatMapLatest { start ->
            dao.dailyCounts(start).map { counts -> Plan.schedule(start, today, counts.associate { it.day to it.count }) }
        }

    private companion object {
        const val KEY_START_DAY = "start_day"
    }
}
