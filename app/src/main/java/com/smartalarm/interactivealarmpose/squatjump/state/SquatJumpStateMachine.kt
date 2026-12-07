package com.smartalarm.interactivealarmpose.squatjump.state

import com.smartalarm.interactivealarmpose.squatjump.config.SquatJumpDetectionConfig
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFrameEvaluation

enum class SquatJumpPhase { BodyNotReady, Calibrating, StandingReady, SquatDown, TargetCompleted }

class SquatJumpStateMachine(
    private val config: SquatJumpDetectionConfig = SquatJumpDetectionConfig(),
    initialCount: Int = 0,
) {
    var phase: SquatJumpPhase = SquatJumpPhase.Calibrating
        private set
    var count: Int = initialCount.coerceAtLeast(0)
        private set
    var rejectionReason: String? = null
        private set

    private var calibrationCount = 0
    private var stableCount = 0
    private var repStartedAt = 0L
    private var baselineAngle = 180f
    private var minimumAngle = 180f
    private var lastTimestamp: Long? = null

    private val useKnee = config.useKneeAngle
    private fun primaryAngle(frame: SquatJumpFrameEvaluation): Float =
        if (useKnee) frame.kneeAngle ?: Float.NaN else frame.legExtensionAngle

    private val standingThreshold = if (useKnee) config.standingKneeAngle else config.standingLegExtensionAngle
    private val squatEnterThreshold = if (useKnee) config.squatKneeAngle else config.squatExitAngle
    private val recoveryThreshold = if (useKnee) config.recoveryKneeAngle else config.recoveryLegExtensionAngle
    private val minAmplitude = if (useKnee) config.minimumKneeAmplitude else config.minimumSquatAmplitude

    fun process(frame: SquatJumpFrameEvaluation): Boolean {
        if (!valid(frame)) {
            rejectionReason = "Data pose tidak valid."
            return false
        }
        if (lastTimestamp != null && frame.timestampMs <= lastTimestamp!!) {
            rejectionReason = "Durasi repetisi tidak valid."
            return false
        }
        lastTimestamp = frame.timestampMs
        if (phase == SquatJumpPhase.TargetCompleted) return false

        when (phase) {
            SquatJumpPhase.BodyNotReady -> phase = SquatJumpPhase.Calibrating
            SquatJumpPhase.Calibrating -> calibrate(frame)
            SquatJumpPhase.StandingReady -> awaitSquat(frame)
            SquatJumpPhase.SquatDown -> return processSquat(frame)
            SquatJumpPhase.TargetCompleted -> Unit
        }
        return false
    }

    fun markTargetCompleted() {
        phase = SquatJumpPhase.TargetCompleted
    }

    fun resetReadiness() {
        phase = SquatJumpPhase.Calibrating
        calibrationCount = 0
        stableCount = 0
        clearAttempt()
        lastTimestamp = null
    }

    fun invalidateAttempt() {
        if (phase == SquatJumpPhase.SquatDown) {
            phase = SquatJumpPhase.StandingReady
        }
        clearAttempt()
    }

    private fun calibrate(frame: SquatJumpFrameEvaluation) {
        val angle = primaryAngle(frame)
        if (angle >= standingThreshold && frame.hipAngle >= config.standingHipAngle) {
            calibrationCount++
            baselineAngle = angle
            if (calibrationCount >= config.calibrationFrames) phase = SquatJumpPhase.StandingReady
        } else {
            calibrationCount = 0
        }
    }

    private fun awaitSquat(frame: SquatJumpFrameEvaluation) {
        val angle = primaryAngle(frame)
        if (angle < squatEnterThreshold) {
            repStartedAt = frame.timestampMs
            minimumAngle = angle
            stableCount = 0
            rejectionReason = null
            phase = SquatJumpPhase.SquatDown
        }
    }

    private fun processSquat(frame: SquatJumpFrameEvaluation): Boolean {
        val angle = primaryAngle(frame)
        minimumAngle = minOf(minimumAngle, angle)
        val amplitude = baselineAngle - minimumAngle
        if (angle >= recoveryThreshold && frame.hipAngle >= config.standingHipAngle) {
            stableCount++
        } else {
            stableCount = 0
        }
        if (stableCount < config.recoveryStableFrames) return false

        val duration = frame.timestampMs - repStartedAt
        val valid = amplitude >= minAmplitude &&
            duration in config.minimumRepDurationMs..config.maximumRepDurationMs
        if (valid) count++ else rejectionReason = when {
            amplitude < minAmplitude -> "Turun sedikit lalu berdiri kembali."
            else -> "Ulangi gerakan dengan lebih tenang."
        }
        phase = SquatJumpPhase.StandingReady
        clearAttempt()
        return valid
    }

    private fun clearAttempt() {
        stableCount = 0
        repStartedAt = 0L
        minimumAngle = 180f
    }

    private fun valid(frame: SquatJumpFrameEvaluation) =
        frame.legExtensionAngle.isFinite() && frame.hipAngle.isFinite() && frame.bodyY.isFinite() &&
            frame.verticalVelocity.isFinite() && frame.bodyScale.isFinite() && frame.bodyScale > 0f &&
            frame.quality.isFinite() && frame.quality >= .5f &&
            (!useKnee || (frame.kneeAngle != null && frame.kneeAngle.isFinite()))
}
