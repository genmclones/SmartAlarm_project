package com.smartalarm.interactivealarmpose.alarm.ringing

object AlarmCompletionDecision {
    fun accept(activeSessionId: String?, completedSessionId: String?) =
        AlarmRingingSessionAuthorization.matches(activeSessionId, completedSessionId)
}
