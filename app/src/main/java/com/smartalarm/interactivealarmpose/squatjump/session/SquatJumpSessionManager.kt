package com.smartalarm.interactivealarmpose.squatjump.session

import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.squatjump.config.SquatJumpDetectionConfig
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFeatureExtractor
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFrameEvaluation
import com.smartalarm.interactivealarmpose.squatjump.side.BodySide
import com.smartalarm.interactivealarmpose.squatjump.side.BodySideSelector
import com.smartalarm.interactivealarmpose.squatjump.smoothing.FeatureSmoother
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpPhase
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpStateMachine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SquatJumpCounterState(
    val target: Int,
    val count: Int = 0,
    val phase: SquatJumpPhase = SquatJumpPhase.BodyNotReady,
    val guidance: String = "Pastikan tubuh terlihat dari bahu sampai lutut",
    val side: BodySide = BodySide.Unknown,
    val latestFeature: SquatJumpFrameEvaluation? = null,
    val rejectionReason: String? = null,
    val targetCompleted: Boolean = false,
) {
    val progress: Float get() = (count.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
}

class SquatJumpSessionManager(
    private val target: Int,
    config: SquatJumpDetectionConfig = SquatJumpDetectionConfig(),
    initialCount: Int = 0,
) {
    private val selector = BodySideSelector()
    private val extractor = SquatJumpFeatureExtractor()
    private val smoother = FeatureSmoother(config.smoothingAlpha)
    private val machine = SquatJumpStateMachine(config, initialCount.coerceAtMost(target.coerceAtLeast(1))).apply {
        if (count >= target.coerceAtLeast(1)) markTargetCompleted()
    }
    private val mutableState = MutableStateFlow(
        SquatJumpCounterState(
            target = target.coerceAtLeast(1),
            count = machine.count,
            phase = machine.phase,
            guidance = guidance(machine.phase),
            targetCompleted = machine.phase == SquatJumpPhase.TargetCompleted,
        ),
    )
    val state: StateFlow<SquatJumpCounterState> = mutableState.asStateFlow()
    private var bodyLostAt: Long? = null
    private var lastSide = BodySide.Unknown

    @Synchronized
    fun process(pose: PoseDetectionState, nowMs: Long): Boolean {
        if (mutableState.value.targetCompleted) return false
        val result = when (pose) {
            is PoseDetectionState.PoseDetected -> pose.result
            is PoseDetectionState.PartialPose -> pose.result
            else -> null
        }
        if (result == null) {
            processBodyLost(nowMs)
            return false
        }

        val side = selector.select(result.landmarks)
        if (side == BodySide.Unknown) {
            processBodyLost(nowMs)
            return false
        }
        bodyLostAt = null
        if (lastSide != BodySide.Unknown && side != lastSide) resetReadiness()
        lastSide = side
        val timestamp = result.metrics.timestampMs.takeIf { it > 0L } ?: nowMs
        val raw = extractor.extract(result.landmarks, side, timestamp)
        if (raw == null) {
            processBodyLost(nowMs)
            return false
        }
        return processFeature(smoother.smooth(raw), side)
    }

    @Synchronized
    internal fun process(frame: SquatJumpFrameEvaluation, nowMs: Long): Boolean {
        if (mutableState.value.targetCompleted) return false
        bodyLostAt = null
        return processFeature(frame, frame.side)
    }

    private fun processFeature(frame: SquatJumpFrameEvaluation, side: BodySide): Boolean {
        val counted = machine.process(frame)
        val completed = machine.count >= target.coerceAtLeast(1)
        if (completed) machine.markTargetCompleted()
        mutableState.value = SquatJumpCounterState(
            target.coerceAtLeast(1),
            machine.count,
            machine.phase,
            guidance(machine.phase),
            side,
            frame,
            machine.rejectionReason,
            completed,
        )
        return counted && completed
    }

    private fun processBodyLost(nowMs: Long) {
        val lostAt = bodyLostAt ?: nowMs.also { bodyLostAt = it }
        if (nowMs - lostAt >= POSE_LOSS_GRACE_MS) {
            extractor.reset()
            smoother.reset()
            machine.invalidateAttempt()
        }
        if (nowMs - lostAt >= 3_000L) {
            selector.reset()
            resetReadiness()
            lastSide = BodySide.Unknown
        }
        mutableState.value = mutableState.value.copy(
            phase = SquatJumpPhase.BodyNotReady,
            guidance = "Tetap di dalam kamera",
            side = BodySide.Unknown,
            latestFeature = null,
        )
    }

    private fun resetReadiness() {
        extractor.reset()
        smoother.reset()
        machine.resetReadiness()
    }

    private fun guidance(phase: SquatJumpPhase) = when (phase) {
        SquatJumpPhase.BodyNotReady -> "Pastikan bahu, pinggul, dan lutut terlihat"
        SquatJumpPhase.Calibrating -> "Berdiri sebentar"
        SquatJumpPhase.StandingReady -> "Turunkan badan sedikit"
        SquatJumpPhase.SquatDown -> "Berdiri kembali"
        SquatJumpPhase.TargetCompleted -> "TARGET SELESAI"
    }

    private companion object { const val POSE_LOSS_GRACE_MS = 750L }
}
