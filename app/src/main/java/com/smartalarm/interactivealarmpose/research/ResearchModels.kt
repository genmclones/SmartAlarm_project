package com.smartalarm.interactivealarmpose.research

data class ResearchConfig(
    val participantCode: String = "",
    val participantProfile: String = "",
    val trialNumber: Int = 1,
    val cameraDistanceCm: Float? = null,
    val algorithmLabel: String = "SmartAlarm Developed",
)

data class ResearchSessionSummary(
    val sessionId: String,
    val participantCode: String,
    val participantProfile: String,
    val trialNumber: Int,
    val cameraDistanceCm: Float?,
    val activeAlgorithmProfile: String,
    val targetRepetitions: Int,
    val detectedRepetitions: Int,
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long?,
    val durationMs: Long?,
    val averageFps: Float?,
    val averageInferenceLatencyMs: Float?,
    val status: String,
)

data class ResearchEvent(
    val sessionId: String,
    val timestampEpochMs: Long,
    val eventType: String,
    val legExtensionAngle: Float?,
    val hipAngle: Float?,
    val kneeAngle: Float?,
    val count: Int,
    val phase: String,
    val rejectionReason: String?,
)
