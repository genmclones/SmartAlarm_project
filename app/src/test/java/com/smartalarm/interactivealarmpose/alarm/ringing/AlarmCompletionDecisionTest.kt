package com.smartalarm.interactivealarmpose.alarm.ringing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmCompletionDecisionTest {
    @Test fun `matching active alarm completion is accepted`() {
        assertTrue(AlarmCompletionDecision.accept(activeSessionId = "current", completedSessionId = "current"))
    }

    @Test fun `missing and mismatched session completions are rejected`() {
        assertFalse(AlarmCompletionDecision.accept(activeSessionId = null, completedSessionId = "current"))
        assertFalse(AlarmCompletionDecision.accept(activeSessionId = "current", completedSessionId = "older"))
        assertFalse(AlarmCompletionDecision.accept(activeSessionId = "current", completedSessionId = ""))
    }
}
