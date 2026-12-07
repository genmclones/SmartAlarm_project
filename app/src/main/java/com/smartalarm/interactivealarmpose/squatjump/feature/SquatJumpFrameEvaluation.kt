package com.smartalarm.interactivealarmpose.squatjump.feature

import com.smartalarm.interactivealarmpose.squatjump.side.BodySide

data class BodyPoint(val x: Float, val y: Float)

data class SquatJumpFrameEvaluation(
    val side: BodySide,
    val legExtensionAngle: Float,
    val hipAngle: Float,
    val bodyY: Float,
    val verticalVelocity: Float,
    val bodyScale: Float,
    val timestampMs: Long,
    val quality: Float,
    val debugPoints: List<BodyPoint>,
    val kneeAngle: Float? = null,
)
