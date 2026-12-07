package com.smartalarm.interactivealarmpose.alarm.ringing

import android.content.Context

data class AlarmRingingSession(
    val snapshot: AlarmRingingSnapshot,
    val completedCount: Int,
)

object AlarmRingingStartResolver {
    fun resolve(incoming: AlarmRingingSnapshot?, persisted: AlarmRingingSession?): AlarmRingingSession? = when {
        incoming == null -> persisted
        persisted?.snapshot?.sessionId == incoming.sessionId -> persisted
        else -> AlarmRingingSession(incoming, 0)
    }
}

object AlarmRingingActivityResolver {
    fun resolve(incoming: AlarmRingingSnapshot?, persisted: AlarmRingingSession?): AlarmRingingSession? = when {
        persisted != null -> persisted
        incoming != null -> AlarmRingingSession(incoming, 0)
        else -> null
    }
}

object AlarmRingingSessionAuthorization {
    fun matches(activeSessionId: String?, incomingSessionId: String?) =
        !activeSessionId.isNullOrBlank() && activeSessionId == incomingSessionId
}

object AlarmTaskRemovalRecovery {
    fun shouldRestart(session: AlarmRingingSession?) =
        session != null && session.completedCount < session.snapshot.targetRepetitions
}

object AlarmRingingSessionCodec {
    private const val ID = "id"
    private const val HOUR = "hour"
    private const val MINUTE = "minute"
    private const val LABEL = "label"
    private const val TARGET = "target"
    private const val VIBRATION = "vibration"
    private const val COUNT = "count"
    private const val SESSION_ID = "session_id"
    private const val RINGTONE_URI = "ringtone_uri"

    fun encode(session: AlarmRingingSession): Map<String, Any> = with(session.snapshot) {
        buildMap {
            put(ID, id)
            put(HOUR, hour)
            put(MINUTE, minute)
            put(LABEL, label)
            put(TARGET, targetRepetitions)
            put(VIBRATION, vibrationEnabled)
            put(COUNT, session.completedCount)
            put(SESSION_ID, sessionId)
            ringtoneUri?.let { put(RINGTONE_URI, it) }
        }
    }

    fun decode(values: Map<String, *>): AlarmRingingSession? {
        val snapshot = AlarmRingingSnapshot(
            id = values[ID] as? Long ?: return null,
            hour = values[HOUR] as? Int ?: return null,
            minute = values[MINUTE] as? Int ?: return null,
            label = values[LABEL] as? String ?: return null,
            targetRepetitions = values[TARGET] as? Int ?: return null,
            vibrationEnabled = values[VIBRATION] as? Boolean ?: return null,
            sessionId = values[SESSION_ID] as? String ?: return null,
            ringtoneUri = values[RINGTONE_URI] as? String,
        )
        val count = values[COUNT] as? Int ?: return null
        return AlarmRingingSession(snapshot, count).takeIf {
            snapshot.isValid() && count in 0..snapshot.targetRepetitions
        }
    }
}

class AlarmRingingSessionStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun load(): AlarmRingingSession? = AlarmRingingSessionCodec.decode(preferences.all)

    fun save(session: AlarmRingingSession) {
        val editor = preferences.edit().clear()
        AlarmRingingSessionCodec.encode(session).forEach { (key, value) ->
            when (value) {
                is Long -> editor.putLong(key, value)
                is Int -> editor.putInt(key, value)
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
            }
        }
        editor.commit()
    }

    fun clear() {
        preferences.edit().clear().commit()
    }

    private companion object { const val PREFERENCES = "active_alarm_ringing_session" }
}
