package com.smartalarm.interactivealarmpose.squatjump.feature

import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData
import com.smartalarm.interactivealarmpose.squatjump.angle.AngleCalculator
import com.smartalarm.interactivealarmpose.squatjump.side.BodySide
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

class SquatJumpFeatureExtractor(private val qualityThreshold: Float = .5f) {
    private var previousBodyY: Float? = null
    private var previousTimestamp: Long? = null

    fun extract(landmarks: List<PoseLandmarkData>, side: BodySide, timestampMs: Long): SquatJumpFrameEvaluation? {
        val indices = when (side) {
            BodySide.Left -> intArrayOf(11, 23, 25)
            BodySide.Right -> intArrayOf(12, 24, 26)
            BodySide.Unknown -> return null
        }
        val points = indices.map { index -> landmarks.firstOrNull { it.index == index } ?: return null }
        if (points.any { !it.x.isFinite() || !it.y.isFinite() || it.visibility < qualityThreshold || it.presence < qualityThreshold }) return null
        val lastTimestamp = previousTimestamp
        if (lastTimestamp != null && timestampMs <= lastTimestamp) return null

        val debugPoints = points.map { BodyPoint(it.x, it.y) }
        val shoulder = debugPoints[0]
        val hip = debugPoints[1]
        val knee = debugPoints[2]
        val thighTilt = Math.toDegrees(atan2(abs(knee.x - hip.x), abs(knee.y - hip.y)).toDouble()).toFloat()
        val legExtensionAngle = 180f - thighTilt
        val hipAngle = AngleCalculator.angleDegrees(shoulder, hip, knee) ?: return null
        val bodyScale = hypot(shoulder.x - hip.x, shoulder.y - hip.y) +
            hypot(hip.x - knee.x, hip.y - knee.y)
        if (bodyScale <= 1e-6f) return null

        val ankleIndex = if (side == BodySide.Left) 27 else 28
        val ankleLandmark = landmarks.firstOrNull { it.index == ankleIndex }
        val kneeAngle = ankleLandmark?.let { ankle ->
            if (!ankle.x.isFinite() || !ankle.y.isFinite() ||
                ankle.visibility < qualityThreshold || ankle.presence < qualityThreshold
            ) return@let null
            AngleCalculator.angleDegrees(hip, knee, BodyPoint(ankle.x, ankle.y))
        }

        // Normalize against visible body length so jump thresholds stay comparable across camera distances.
        val bodyY = hip.y / bodyScale
        val velocity = previousBodyY?.let { (bodyY - it) * 1_000f / (timestampMs - lastTimestamp!!).coerceAtLeast(1L) } ?: 0f
        previousBodyY = bodyY
        previousTimestamp = timestampMs
        return SquatJumpFrameEvaluation(
            side,
            legExtensionAngle,
            hipAngle,
            bodyY,
            velocity,
            bodyScale,
            timestampMs,
            points.minOf { minOf(it.visibility, it.presence) },
            debugPoints,
            kneeAngle,
        )
    }

    fun reset() {
        previousBodyY = null
        previousTimestamp = null
    }
}
