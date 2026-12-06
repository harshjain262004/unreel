package app.unreel.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object Day {
    private const val RESET_HOUR = 4L

    fun keyOf(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
            .minusHours(RESET_HOUR).toLocalDate().toEpochDay()

    fun today(): Long = keyOf(System.currentTimeMillis())

    fun startMillis(day: Long): Long =
        LocalDate.ofEpochDay(day).atTime(RESET_HOUR.toInt(), 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
