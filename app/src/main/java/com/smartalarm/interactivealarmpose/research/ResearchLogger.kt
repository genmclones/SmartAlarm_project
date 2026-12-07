package com.smartalarm.interactivealarmpose.research

import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFrameEvaluation
import com.smartalarm.interactivealarmpose.squatjump.session.SquatJumpCounterState
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpPhase

class ResearchLogger(
    private val config: ResearchConfig,
    targetRepetitions: Int,
) {
    val sessionId = "${config.participantCode}_T${config.trialNumber}_${System.currentTimeMillis()}"
    val startTimeEpochMs = System.currentTimeMillis()

    private val events = mutableListOf<ResearchEvent>()
    private val fpsSamples = mutableListOf<Float>()
    private val latencySamples = mutableListOf<Long>()
    val target = targetRepetitions

    private var prevPhase: SquatJumpPhase? = null
    private var prevCount = 0
    private var prevRejection: String? = null

    @Synchronized
    fun onPoseState(poseState: PoseDetectionState) {
        val metrics = when (poseState) {
            is PoseDetectionState.PoseDetected -> poseState.result.metrics
            is PoseDetectionState.PartialPose -> poseState.result.metrics
            else -> return
        }
        if (metrics.analysisFps > 0) fpsSamples.add(metrics.analysisFps)
        if (metrics.inferenceLatencyMs > 0) latencySamples.add(metrics.inferenceLatencyMs)
    }

    @Synchronized
    fun onSessionState(state: SquatJumpCounterState) {
        val feature = state.latestFeature
        val now = System.currentTimeMillis()

        if (state.phase != prevPhase) {
            val eventType = when (state.phase) {
                SquatJumpPhase.Calibrating -> "CALIBRATING"
                SquatJumpPhase.StandingReady -> {
                    if (prevPhase == SquatJumpPhase.SquatDown) "RECOVERY" else "STANDING"
                }
                SquatJumpPhase.SquatDown -> "SQUAT_DOWN"
                SquatJumpPhase.BodyNotReady -> "POSE_LOST"
                SquatJumpPhase.TargetCompleted -> "SESSION_END"
            }
            events.add(buildEvent(now, eventType, feature, state.count, state.phase, null))
        }

        if (state.count > prevCount) {
            events.add(buildEvent(now, "COUNT", feature, state.count, state.phase, null))
        }

        val rejection = state.rejectionReason
        if (rejection != null && rejection != prevRejection) {
            events.add(buildEvent(now, "FRAME_REJECTED", feature, state.count, state.phase, rejection))
        }

        prevPhase = state.phase
        prevCount = state.count
        prevRejection = state.rejectionReason
    }

    @Synchronized
    fun finalize(detectedCount: Int, status: String): ResearchSessionSummary {
        val endTime = System.currentTimeMillis()
        return ResearchSessionSummary(
            sessionId = sessionId,
            participantCode = config.participantCode,
            participantProfile = config.participantProfile,
            trialNumber = config.trialNumber,
            cameraDistanceCm = config.cameraDistanceCm,
            activeAlgorithmProfile = config.algorithmLabel,
            targetRepetitions = target,
            detectedRepetitions = detectedCount,
            startTimeEpochMs = startTimeEpochMs,
            endTimeEpochMs = endTime,
            durationMs = endTime - startTimeEpochMs,
            averageFps = fpsSamples.takeIf { it.isNotEmpty() }?.let { it.average().toFloat() },
            averageInferenceLatencyMs = latencySamples.takeIf { it.isNotEmpty() }?.let { it.sum().toFloat() / it.size },
            status = status,
        )
    }

    fun getEvents(): List<ResearchEvent> = synchronized(events) { events.toList() }

    private fun buildEvent(
        now: Long,
        type: String,
        feature: SquatJumpFrameEvaluation?,
        count: Int,
        phase: SquatJumpPhase,
        rejection: String?,
    ) = ResearchEvent(
        sessionId = sessionId,
        timestampEpochMs = now,
        eventType = type,
        legExtensionAngle = feature?.legExtensionAngle,
        hipAngle = feature?.hipAngle,
        kneeAngle = feature?.kneeAngle,
        count = count,
        phase = phase.name,
        rejectionReason = rejection,
    )
}
