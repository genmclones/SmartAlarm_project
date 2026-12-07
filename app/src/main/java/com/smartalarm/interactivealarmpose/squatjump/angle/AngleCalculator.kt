package com.smartalarm.interactivealarmpose.squatjump.angle

import com.smartalarm.interactivealarmpose.squatjump.feature.BodyPoint
import kotlin.math.acos
import kotlin.math.hypot

object AngleCalculator {
    fun angleDegrees(a: BodyPoint, vertex: BodyPoint, c: BodyPoint): Float? {
        val ax = a.x - vertex.x
        val ay = a.y - vertex.y
        val cx = c.x - vertex.x
        val cy = c.y - vertex.y
        val aLength = hypot(ax, ay)
        val cLength = hypot(cx, cy)
        if (aLength <= 1e-6f || cLength <= 1e-6f) return null
        val cosine = ((ax * cx + ay * cy) / (aLength * cLength)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cosine).toDouble()).toFloat()
    }
}
