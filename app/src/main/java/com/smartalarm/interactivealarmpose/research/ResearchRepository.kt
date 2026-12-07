package com.smartalarm.interactivealarmpose.research

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

object ResearchRepository {
    private const val TAG = "ResearchRepo"

    private val sessions = mutableListOf<ResearchSessionSummary>()
    private val eventsBySession = mutableMapOf<String, List<ResearchEvent>>()
    private var prefs: SharedPreferences? = null
    private var loaded = false

    var activeConfig: ResearchConfig? = null
    var activeLogger: ResearchLogger? = null
        private set

    val isActive get() = activeLogger != null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("research_repository", Context.MODE_PRIVATE)
            Log.d(TAG, "init: SharedPreferences created")
        }
        ensureLoaded()
    }

    private fun ensureLoaded() {
        if (loaded) return
        val p = prefs
        if (p == null) {
            Log.w(TAG, "ensureLoaded: prefs is null, cannot load")
            return
        }
        loaded = true
        val raw = p.getString(KEY_SESSIONS, null) ?: run {
            Log.d(TAG, "ensureLoaded: no saved data found")
            return
        }
        Log.d(TAG, "ensureLoaded: found saved data, length=${raw.length}")
        try {
            val arr = JSONArray(raw)
            Log.d(TAG, "ensureLoaded: parsing ${arr.length()} sessions")
            for (i in 0 until arr.length()) {
                try {
                    val obj = arr.getJSONObject(i)
                    val session = jsonToSession(obj)
                    sessions.add(session)
                    val eventsJson = obj.optJSONArray("events")
                    if (eventsJson != null) {
                        val events = mutableListOf<ResearchEvent>()
                        for (j in 0 until eventsJson.length()) {
                            try {
                                events.add(jsonToEvent(eventsJson.getJSONObject(j)))
                            } catch (e: Exception) {
                                Log.e(TAG, "ensureLoaded: failed to parse event $j in session ${session.sessionId}", e)
                            }
                        }
                        eventsBySession[session.sessionId] = events
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "ensureLoaded: failed to parse session at index $i", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "ensureLoaded: failed to parse saved JSON, data may be lost", e)
            loaded = false // allow retry
            return
        }
        Log.d(TAG, "ensureLoaded: loaded ${sessions.size} sessions")
    }

    fun startSession(config: ResearchConfig, targetRepetitions: Int): ResearchLogger {
        abortActiveSession()
        val logger = ResearchLogger(config, targetRepetitions)
        activeConfig = config
        activeLogger = logger
        Log.d(TAG, "startSession: id=${logger.sessionId}, participant=${config.participantCode}")
        return logger
    }

    fun completeSession() {
        val logger = activeLogger ?: run {
            Log.w(TAG, "completeSession: no active logger")
            return
        }
        val detectedCount = logger.getEvents().lastOrNull()?.count ?: 0
        val session = logger.finalize(detectedCount, "COMPLETED")
        sessions.add(session)
        eventsBySession[session.sessionId] = logger.getEvents()
        activeLogger = null
        Log.d(TAG, "completeSession: id=${session.sessionId}, events=${logger.getEvents().size}, totalSessions=${sessions.size}")
        persist()
    }

    fun abortSession() {
        val logger = activeLogger ?: run {
            Log.w(TAG, "abortSession: no active logger")
            return
        }
        val detectedCount = logger.getEvents().lastOrNull()?.count ?: 0
        val session = logger.finalize(detectedCount, "ABORTED")
        sessions.add(session)
        eventsBySession[session.sessionId] = logger.getEvents()
        activeLogger = null
        Log.d(TAG, "abortSession: id=${session.sessionId}, events=${logger.getEvents().size}")
        persist()
    }

    fun abortActiveSession() {
        if (activeLogger != null) abortSession()
    }

    fun getSessions(): List<ResearchSessionSummary> {
        ensureLoaded()
        return sessions.toList()
    }

    fun getEvents(sessionId: String): List<ResearchEvent> {
        ensureLoaded()
        return eventsBySession[sessionId] ?: emptyList()
    }

    fun getParticipants(): List<String> {
        ensureLoaded()
        return sessions.map { it.participantCode }.distinct().sorted()
    }

    fun getSessionsByParticipant(participantCode: String): List<ResearchSessionSummary> {
        ensureLoaded()
        return sessions.filter { it.participantCode == participantCode }
    }

    fun clearAll() {
        sessions.clear()
        eventsBySession.clear()
        activeConfig = null
        activeLogger = null
        prefs?.edit()?.clear()?.apply()
        Log.d(TAG, "clearAll: all data cleared")
    }

    fun deleteSession(sessionId: String): Boolean {
        val removed = sessions.removeAll { it.sessionId == sessionId }
        eventsBySession.remove(sessionId)
        if (removed) {
            persist()
            Log.d(TAG, "deleteSession: id=$sessionId removed=$removed")
        } else {
            Log.w(TAG, "deleteSession: session not found id=$sessionId")
        }
        return removed
    }

    fun deleteAllSessions() {
        sessions.clear()
        eventsBySession.clear()
        persist()
        Log.d(TAG, "deleteAllSessions: all sessions cleared and persisted")
    }

    private fun persist() {
        val p = prefs
        if (p == null) {
            Log.e(TAG, "persist FAILED: SharedPreferences is null — init() not called")
            return
        }
        Log.d(TAG, "persist() called: sessions=${sessions.size}")
        try {
            val arr = JSONArray()
            for (session in sessions) {
                val obj = sessionToJson(session)
                val events = eventsBySession[session.sessionId]
                if (events != null) {
                    val evtArr = JSONArray()
                    for (e in events) {
                        evtArr.put(eventToJson(e))
                    }
                    obj.put("events", evtArr)
                }
                arr.put(obj)
            }
            val json = arr.toString()
            val success = p.edit().putString(KEY_SESSIONS, json).commit()
            Log.d(TAG, "persist: commit=$success, jsonLength=${json.length}")
        } catch (e: Exception) {
            Log.e(TAG, "persist FAILED", e)
        }
    }

    private fun sessionToJson(s: ResearchSessionSummary) = JSONObject().apply {
        put("sessionId", s.sessionId)
        put("participantCode", s.participantCode)
        put("participantProfile", s.participantProfile)
        put("trialNumber", s.trialNumber)
        if (s.cameraDistanceCm != null && s.cameraDistanceCm.isFinite())
            put("cameraDistanceCm", s.cameraDistanceCm.toDouble())
        put("activeAlgorithmProfile", s.activeAlgorithmProfile)
        put("targetRepetitions", s.targetRepetitions)
        put("detectedRepetitions", s.detectedRepetitions)
        put("startTimeEpochMs", s.startTimeEpochMs)
        put("endTimeEpochMs", s.endTimeEpochMs ?: -1L)
        put("durationMs", s.durationMs ?: -1L)
        if (s.averageFps != null && s.averageFps.isFinite())
            put("averageFps", s.averageFps.toDouble())
        if (s.averageInferenceLatencyMs != null && s.averageInferenceLatencyMs.isFinite())
            put("averageInferenceLatencyMs", s.averageInferenceLatencyMs.toDouble())
        put("status", s.status)
    }

    private fun jsonToSession(obj: JSONObject) = ResearchSessionSummary(
        sessionId = obj.getString("sessionId"),
        participantCode = obj.getString("participantCode"),
        participantProfile = obj.optString("participantProfile", ""),
        trialNumber = obj.getInt("trialNumber"),
        cameraDistanceCm = if (obj.has("cameraDistanceCm") && !obj.isNull("cameraDistanceCm"))
            obj.getDouble("cameraDistanceCm").toFloat() else null,
        activeAlgorithmProfile = obj.getString("activeAlgorithmProfile"),
        targetRepetitions = obj.getInt("targetRepetitions"),
        detectedRepetitions = obj.getInt("detectedRepetitions"),
        startTimeEpochMs = obj.getLong("startTimeEpochMs"),
        endTimeEpochMs = obj.optLong("endTimeEpochMs").takeIf { it != -1L },
        durationMs = obj.optLong("durationMs").takeIf { it != -1L },
        averageFps = if (obj.has("averageFps") && !obj.isNull("averageFps"))
            obj.getDouble("averageFps").toFloat() else null,
        averageInferenceLatencyMs = if (obj.has("averageInferenceLatencyMs") && !obj.isNull("averageInferenceLatencyMs"))
            obj.getDouble("averageInferenceLatencyMs").toFloat() else null,
        status = obj.getString("status"),
    )

    private fun eventToJson(e: ResearchEvent) = JSONObject().apply {
        put("sessionId", e.sessionId)
        put("timestampEpochMs", e.timestampEpochMs)
        put("eventType", e.eventType)
        if (e.legExtensionAngle != null && e.legExtensionAngle.isFinite())
            put("legExtensionAngle", e.legExtensionAngle.toDouble())
        if (e.hipAngle != null && e.hipAngle.isFinite())
            put("hipAngle", e.hipAngle.toDouble())
        if (e.kneeAngle != null && e.kneeAngle.isFinite())
            put("kneeAngle", e.kneeAngle.toDouble())
        put("count", e.count)
        put("phase", e.phase)
        put("rejectionReason", e.rejectionReason ?: "")
    }

    private fun jsonToEvent(obj: JSONObject) = ResearchEvent(
        sessionId = obj.getString("sessionId"),
        timestampEpochMs = obj.getLong("timestampEpochMs"),
        eventType = obj.getString("eventType"),
        legExtensionAngle = if (obj.has("legExtensionAngle") && !obj.isNull("legExtensionAngle"))
            obj.getDouble("legExtensionAngle").toFloat() else null,
        hipAngle = if (obj.has("hipAngle") && !obj.isNull("hipAngle"))
            obj.getDouble("hipAngle").toFloat() else null,
        kneeAngle = if (obj.has("kneeAngle") && !obj.isNull("kneeAngle"))
            obj.getDouble("kneeAngle").toFloat() else null,
        count = obj.getInt("count"),
        phase = obj.getString("phase"),
        rejectionReason = obj.optString("rejectionReason").takeIf { it.isNotEmpty() },
    )

    private const val KEY_SESSIONS = "sessions_json"
}
