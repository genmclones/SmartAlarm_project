package com.smartalarm.interactivealarmpose.alarm.scheduler

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmTimeCalculatorTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun `one shot uses today when time is still ahead`() {
        val now = time("2026-07-13T05:30:00+07:00[Asia/Jakarta]")

        val result = AlarmTimeCalculator.calculateNextTrigger(6, 0, emptyList(), now)

        assertEquals(time("2026-07-13T06:00:00+07:00[Asia/Jakarta]"), result)
    }

    @Test
    fun `one shot uses tomorrow when time has passed`() {
        val now = time("2026-07-13T07:00:00+07:00[Asia/Jakarta]")

        val result = AlarmTimeCalculator.calculateNextTrigger(6, 0, emptyList(), now)

        assertEquals(time("2026-07-14T06:00:00+07:00[Asia/Jakarta]"), result)
    }

    @Test
    fun `recurring uses selected today when time is ahead`() {
        val now = time("2026-07-13T05:30:00+07:00[Asia/Jakarta]")

        val result = AlarmTimeCalculator.calculateNextTrigger(6, 0, listOf(1, 3, 5), now)

        assertEquals(time("2026-07-13T06:00:00+07:00[Asia/Jakarta]"), result)
    }

    @Test
    fun `recurring skips selected today when time has passed`() {
        val now = time("2026-07-13T07:00:00+07:00[Asia/Jakarta]")

        val result = AlarmTimeCalculator.calculateNextTrigger(6, 0, listOf(1, 3, 5), now)

        assertEquals(time("2026-07-15T06:00:00+07:00[Asia/Jakarta]"), result)
    }

    @Test
    fun `recurring wraps into next week`() {
        val now = time("2026-07-19T09:00:00+07:00[Asia/Jakarta]")

        val result = AlarmTimeCalculator.calculateNextTrigger(6, 0, listOf(1), now)

        assertEquals(time("2026-07-20T06:00:00+07:00[Asia/Jakarta]"), result)
    }

    @Test
    fun `invalid time or repeat day returns null`() {
        val now = time("2026-07-13T05:30:00+07:00[Asia/Jakarta]")

        assertNull(AlarmTimeCalculator.calculateNextTrigger(24, 0, emptyList(), now))
        assertNull(AlarmTimeCalculator.calculateNextTrigger(6, 60, emptyList(), now))
        assertNull(AlarmTimeCalculator.calculateNextTrigger(6, 0, listOf(0, 8), now))
    }

    private fun time(value: String): ZonedDateTime = ZonedDateTime.parse(value).withZoneSameInstant(zone)
}
