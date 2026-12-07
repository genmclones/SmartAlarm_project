package com.smartalarm.interactivealarmpose.alarm.scheduler

import java.time.ZonedDateTime

object AlarmTimeCalculator {
    fun calculateNextTrigger(
        hour: Int,
        minute: Int,
        repeatDays: List<Int>,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        if (hour !in 0..23 || minute !in 0..59 || repeatDays.any { it !in 1..7 }) return null

        if (repeatDays.isEmpty()) {
            val today = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            return if (today.isAfter(now)) today else today.plusDays(1)
        }

        val selectedDays = repeatDays.toSet()
        for (dayOffset in 0..7) {
            val candidateDate = now.plusDays(dayOffset.toLong())
            if (candidateDate.dayOfWeek.value !in selectedDays) continue
            val candidate = candidateDate.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
            if (candidate.isAfter(now)) return candidate
        }
        return null
    }
}
