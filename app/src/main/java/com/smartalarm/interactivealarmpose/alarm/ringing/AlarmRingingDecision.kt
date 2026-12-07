package com.smartalarm.interactivealarmpose.alarm.ringing

enum class StartDecision { Start, IgnoreDuplicate, ReplaceActive }

object AlarmRingingDecision {
    fun decide(activeSessionId: String?, incomingSessionId: String): StartDecision = when {
        activeSessionId == null -> StartDecision.Start
        activeSessionId == incomingSessionId -> StartDecision.IgnoreDuplicate
        else -> StartDecision.ReplaceActive
    }
}
