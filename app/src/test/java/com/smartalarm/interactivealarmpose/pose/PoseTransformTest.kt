package com.smartalarm.interactivealarmpose.pose

import com.smartalarm.interactivealarmpose.pose.transform.MonotonicTimestamp
import com.smartalarm.interactivealarmpose.pose.transform.PoseCoordinateTransformer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseTransformTest {
    @Test fun `center remains centered with fill center crop`() {
        val point = PoseCoordinateTransformer.transform(.5f, .5f, 640, 480, 300f, 600f, false)
        assertEquals(150f, point.x, .01f)
        assertEquals(300f, point.y, .01f)
    }

    @Test fun `front camera mirrors horizontal coordinate`() {
        val back = PoseCoordinateTransformer.transform(.25f, .5f, 640, 480, 400f, 400f, false)
        val front = PoseCoordinateTransformer.transform(.25f, .5f, 640, 480, 400f, 400f, true)
        assertEquals(400f - back.x, front.x, .01f)
    }

    @Test fun `timestamp always increases`() {
        val timestamps = MonotonicTimestamp()
        val first = timestamps.next(100)
        val second = timestamps.next(100)
        assertTrue(second > first)
    }
}
