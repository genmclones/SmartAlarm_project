package com.smartalarm.interactivealarmpose.squatjump

import com.smartalarm.interactivealarmpose.squatjump.feature.BodyPoint
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFrameEvaluation
import com.smartalarm.interactivealarmpose.squatjump.side.BodySide

internal fun evaluation(
    legExtension: Float = 170f,
    hip: Float = 165f,
    bodyY: Float = .5f,
    velocity: Float = 0f,
    scale: Float = 1f,
    time: Long = 100,
    side: BodySide = BodySide.Left,
    knee: Float? = null,
) = SquatJumpFrameEvaluation(
    side = side,
    legExtensionAngle = legExtension,
    hipAngle = hip,
    bodyY = bodyY,
    verticalVelocity = velocity,
    bodyScale = scale,
    timestampMs = time,
    quality = 1f,
    debugPoints = listOf(BodyPoint(0f, 0f)),
    kneeAngle = knee,
)
