package com.smartalarm.interactivealarmpose.alarm.ringing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRingingDecisionTest {
    @Test
    fun `no active alarm starts incoming alarm`() {
        assertEquals(StartDecision.Start, AlarmRingingDecision.decide(null, "session-7"))
    }

    @Test
    fun `same active session ignores duplicate start`() {
        assertEquals(StartDecision.IgnoreDuplicate, AlarmRingingDecision.decide("session-7", "session-7"))
    }

    @Test
    fun `different session replaces active alarm even for same alarm id`() {
        assertEquals(StartDecision.ReplaceActive, AlarmRingingDecision.decide("session-old", "session-new"))
    }

    @Test
    fun `snapshot validates required alarm data`() {
        val valid = AlarmRingingSnapshot(
            id = 1L,
            hour = 6,
            minute = 30,
            label = "Morning",
            targetRepetitions = 10,
            vibrationEnabled = true,
            sessionId = "session-1",
        )
        val invalid = valid.copy(id = 0L)
        assertTrue(valid.isValid())
        assertFalse(invalid.isValid())
    }

    @Test
    fun `snapshot requires positive repetitions`() {
        val snapshot = AlarmRingingSnapshot(
            id = 1L,
            hour = 6,
            minute = 30,
            label = "Morning",
            targetRepetitions = 0,
            vibrationEnabled = true,
            sessionId = "session-1",
        )

        assertFalse(snapshot.isValid())
    }
}
