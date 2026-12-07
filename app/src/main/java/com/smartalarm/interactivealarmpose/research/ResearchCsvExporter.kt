package com.smartalarm.interactivealarmpose.research

object ResearchCsvExporter {

    fun exportSessions(sessions: List<ResearchSessionSummary>): String = buildString {
        appendLine("session_id,participant_code,participant_profile,trial_number,camera_distance_cm,algorithm_profile,target_repetitions,detected_repetitions,start_time_ms,end_time_ms,duration_ms,avg_fps,avg_inference_latency_ms,status")
        sessions.forEach { s ->
            appendLine(csvRow(
                s.sessionId,
                s.participantCode,
                s.participantProfile,
                s.trialNumber.toString(),
                s.cameraDistanceCm?.toString() ?: "",
                s.activeAlgorithmProfile,
                s.targetRepetitions.toString(),
                s.detectedRepetitions.toString(),
                s.startTimeEpochMs.toString(),
                s.endTimeEpochMs?.toString() ?: "",
                s.durationMs?.toString() ?: "",
                s.averageFps?.toString() ?: "",
                s.averageInferenceLatencyMs?.toString() ?: "",
                s.status,
            ))
        }
    }

    fun exportEvents(events: List<ResearchEvent>): String = buildString {
        appendLine("session_id,timestamp_ms,event_type,leg_extension_angle,hip_angle,knee_angle,count,phase,rejection_reason")
        events.forEach { e ->
            appendLine(csvRow(
                e.sessionId,
                e.timestampEpochMs.toString(),
                e.eventType,
                e.legExtensionAngle?.toString() ?: "",
                e.hipAngle?.toString() ?: "",
                e.kneeAngle?.toString() ?: "",
                e.count.toString(),
                e.phase,
                e.rejectionReason?.replace(",", ";") ?: "",
            ))
        }
    }

    private fun csvRow(vararg values: String): String = values.joinToString(",") { escape(it) }

    private fun escape(value: String): String {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"${value.replace("\"", "\"\"")}\""
        }
        return value
    }
}
