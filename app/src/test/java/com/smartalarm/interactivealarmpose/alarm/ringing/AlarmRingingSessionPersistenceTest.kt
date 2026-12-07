package com.smartalarm.interactivealarmpose.alarm.ringing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRingingSessionPersistenceTest {
    private val snapshot = AlarmRingingSnapshot(
        7, 6, 30, "Morning", 5, true, "session-7",
        "content://media/internal/audio/media/7",
    )

    @Test fun `session codec restores snapshot and completed count`() {
        val values = AlarmRingingSessionCodec.encode(AlarmRingingSession(snapshot, 3))

        assertEquals(AlarmRingingSession(snapshot, 3), AlarmRingingSessionCodec.decode(values))
        assertEquals(snapshot.ringtoneUri, AlarmRingingSessionCodec.decode(values)?.snapshot?.ringtoneUri)
    }

    @Test fun `session codec rejects incomplete or invalid persisted values`() {
        assertNull(AlarmRingingSessionCodec.decode(emptyMap<String, Any>()))
        assertNull(AlarmRingingSessionCodec.decode(AlarmRingingSessionCodec.encode(AlarmRingingSession(snapshot, 6))))
    }

    @Test fun `session codec retains final valid count until completion clears it`() {
        val completed = AlarmRingingSession(snapshot, snapshot.targetRepetitions)

        assertEquals(completed, AlarmRingingSessionCodec.decode(AlarmRingingSessionCodec.encode(completed)))
    }

    @Test fun `null service intent restores persisted active session`() {
        val persisted = AlarmRingingSession(snapshot, 2)

        assertEquals(persisted, AlarmRingingStartResolver.resolve(null, persisted))
    }

    @Test fun `duplicate session keeps persisted progress`() {
        val persisted = AlarmRingingSession(snapshot, 2)
        assertEquals(persisted, AlarmRingingStartResolver.resolve(snapshot, persisted))
    }

    @Test fun `new session replaces persisted alarm and ringtone`() {
        val persisted = AlarmRingingSession(snapshot, 2)
        val replacement = snapshot.copy(
            id = 8,
            sessionId = "session-8",
            ringtoneUri = "content://media/internal/audio/media/8",
        )

        assertEquals(AlarmRingingSession(replacement, 0), AlarmRingingStartResolver.resolve(replacement, persisted))
    }

    @Test fun `activity prefers persisted active session over stale incoming snapshot`() {
        val persisted = AlarmRingingSession(snapshot, 2)
        val stale = snapshot.copy(id = 8, sessionId = "old-session")

        assertEquals(persisted, AlarmRingingActivityResolver.resolve(stale, persisted))
    }

    @Test fun `activity accepts incoming snapshot only when no session is persisted`() {
        assertEquals(AlarmRingingSession(snapshot, 0), AlarmRingingActivityResolver.resolve(snapshot, null))
    }

    @Test fun `session authorization requires the exact active session not just alarm id`() {
        assertTrue(AlarmRingingSessionAuthorization.matches(snapshot.sessionId, snapshot.sessionId))
        assertFalse(AlarmRingingSessionAuthorization.matches(snapshot.sessionId, "older-session"))
        assertFalse(AlarmRingingSessionAuthorization.matches(null, snapshot.sessionId))
    }

    @Test fun `task removal recovers only a persisted unfinished alarm`() {
        assertTrue(AlarmTaskRemovalRecovery.shouldRestart(AlarmRingingSession(snapshot, 2)))
        assertFalse(AlarmTaskRemovalRecovery.shouldRestart(AlarmRingingSession(snapshot, 5)))
        assertFalse(AlarmTaskRemovalRecovery.shouldRestart(null))
    }
}
