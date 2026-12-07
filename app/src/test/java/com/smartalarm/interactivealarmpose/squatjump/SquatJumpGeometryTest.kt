package com.smartalarm.interactivealarmpose.squatjump

import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData
import com.smartalarm.interactivealarmpose.squatjump.angle.AngleCalculator
import com.smartalarm.interactivealarmpose.squatjump.feature.BodyPoint
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFeatureExtractor
import com.smartalarm.interactivealarmpose.squatjump.side.BodySide
import com.smartalarm.interactivealarmpose.squatjump.side.BodySideSelector
import com.smartalarm.interactivealarmpose.squatjump.smoothing.FeatureSmoother
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SquatJumpGeometryTest {

    @Test fun `body descent tracks hip center rather than limb or torso movement`() {
        val extractor = SquatJumpFeatureExtractor()
        fun frame(shoulderX: Float, shoulderY: Float) = listOf(
            landmark(11, shoulderX, shoulderY), landmark(23, 0f, .5f), landmark(25, 0f, .8f),
        )
        val standing = extractor.extract(frame(0f, .2f), BodySide.Left, 100)!!
        val foldedTorso = extractor.extract(frame(.3f, .5f), BodySide.Left, 200)!!

        assertEquals(standing.bodyY, foldedTorso.bodyY, .001f)
    }
    private fun landmark(index: Int, x: Float, y: Float, quality: Float = 1f) =
        PoseLandmarkData(index, x, y, 0f, quality, quality)

    @Test fun `angle calculator handles right straight and degenerate angles`() {
        assertEquals(90f, AngleCalculator.angleDegrees(BodyPoint(1f, 0f), BodyPoint(0f, 0f), BodyPoint(0f, 1f))!!, .01f)
        assertEquals(180f, AngleCalculator.angleDegrees(BodyPoint(-1f, 0f), BodyPoint(0f, 0f), BodyPoint(1f, 0f))!!, .01f)
        assertNull(AngleCalculator.angleDegrees(BodyPoint(0f, 0f), BodyPoint(0f, 0f), BodyPoint(1f, 0f)))
    }

    @Test fun `selector requires shoulder hip and knee at threshold`() {
        val selector = BodySideSelector()
        val upperLeg = listOf(landmark(11, 0f, 0f), landmark(23, 0f, 1f), landmark(25, 0f, 2f))
        assertEquals(BodySide.Left, selector.select(upperLeg))
    }

    @Test fun `selector switches only after five frames with point fifteen advantage`() {
        val selector = BodySideSelector()
        fun frame(left: Float, right: Float) = listOf(
            landmark(11, 0f, 0f, left), landmark(23, 0f, 1f, left), landmark(25, 0f, 2f, left),
            landmark(12, 1f, 0f, right), landmark(24, 1f, 1f, right), landmark(26, 1f, 2f, right),
        )
        assertEquals(BodySide.Left, selector.select(frame(.8f, .7f)))
        repeat(4) { assertEquals(BodySide.Left, selector.select(frame(.6f, .9f))) }
        assertEquals(BodySide.Right, selector.select(frame(.6f, .9f)))
    }

    @Test fun `extractor produces angles body position velocity quality and debug points`() {
        val extractor = SquatJumpFeatureExtractor()
        val standing = listOf(
            landmark(11, 0f, 0f, .8f), landmark(23, 0f, 1f, .9f),
            landmark(25, 0f, 2f, .7f),
        )
        val first = extractor.extract(standing, BodySide.Left, 1_000)!!
        val risen = extractor.extract(standing.map { it.copy(y = it.y - .3f) }, BodySide.Left, 1_100)!!
        assertEquals(180f, first.legExtensionAngle, .01f)
        assertEquals(180f, first.hipAngle, .01f)
        assertEquals(.5f, first.bodyY, .01f)
        assertEquals(-1.5f, risen.verticalVelocity, .01f)
        assertEquals(.7f, first.quality, .01f)
        assertEquals(3, first.debugPoints.size)
    }

    @Test fun `vertical position and velocity are normalized by body scale`() {
        fun body(scale: Float, offsetY: Float) = listOf(
            landmark(11, 0f, offsetY),
            landmark(23, 0f, offsetY + scale / 2f),
            landmark(25, 0f, offsetY + scale),
        )

        val near = SquatJumpFeatureExtractor()
        val far = SquatJumpFeatureExtractor()
        val nearStanding = near.extract(body(3f, 0f), BodySide.Left, 1_000)!!
        val farStanding = far.extract(body(1.5f, 0f), BodySide.Left, 1_000)!!
        val nearRise = near.extract(body(3f, -.3f), BodySide.Left, 1_100)!!
        val farRise = far.extract(body(1.5f, -.15f), BodySide.Left, 1_100)!!

        assertEquals(nearStanding.bodyY, farStanding.bodyY, .01f)
        assertEquals(nearRise.bodyY, farRise.bodyY, .01f)
        assertEquals(nearRise.verticalVelocity, farRise.verticalVelocity, .01f)
    }

    @Test fun `extractor rejects low quality nonfinite and nonmonotonic frames`() {
        val extractor = SquatJumpFeatureExtractor()
        val valid = listOf(landmark(11, 0f, 0f), landmark(23, 0f, 1f), landmark(25, 0f, 2f))
        assertNull(extractor.extract(valid.map { if (it.index == 25) it.copy(presence = .49f) else it }, BodySide.Left, 1_000))
        assertNull(extractor.extract(valid.map { if (it.index == 23) it.copy(x = Float.NaN) else it }, BodySide.Left, 1_000))
        extractor.extract(valid, BodySide.Left, 1_000)
        assertNull(extractor.extract(valid, BodySide.Left, 1_000))
    }

    @Test fun `EMA smooths numeric features and resets`() {
        val smoother = FeatureSmoother(.35f)
        val first = evaluation(legExtension = 100f, hip = 120f, bodyY = .5f, velocity = -1f)
        assertEquals(first, smoother.smooth(first))
        val second = smoother.smooth(evaluation(legExtension = 140f, hip = 160f, bodyY = .1f, velocity = -3f, time = 200))
        assertEquals(114f, second.legExtensionAngle, .01f)
        assertEquals(134f, second.hipAngle, .01f)
        assertEquals(.36f, second.bodyY, .01f)
        assertEquals(-1.7f, second.verticalVelocity, .01f)
        smoother.reset()
        assertEquals(140f, smoother.smooth(evaluation(legExtension = 140f)).legExtensionAngle, .01f)
    }
}
