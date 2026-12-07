package com.smartalarm.interactivealarmpose.squatjump.smoothing

import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFrameEvaluation

class FeatureSmoother(private val alpha: Float = .35f) {
    private var previous: SquatJumpFrameEvaluation? = null

    fun smooth(current: SquatJumpFrameEvaluation): SquatJumpFrameEvaluation {
        val old = previous
        val result = if (old == null || old.side != current.side) current else current.copy(
            legExtensionAngle = ema(old.legExtensionAngle, current.legExtensionAngle),
            hipAngle = ema(old.hipAngle, current.hipAngle),
            bodyY = ema(old.bodyY, current.bodyY),
            verticalVelocity = ema(old.verticalVelocity, current.verticalVelocity),
            kneeAngle = smoothingPair(old.kneeAngle, current.kneeAngle),
        )
        previous = result
        return result
    }

    fun reset() {
        previous = null
    }

    private fun ema(old: Float, current: Float) = alpha * current + (1f - alpha) * old

    private fun smoothingPair(old: Float?, current: Float?): Float? {
        if (current == null) return null
        if (old == null) return current
        return ema(old, current)
    }
}
