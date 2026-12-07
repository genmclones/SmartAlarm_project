package com.smartalarm.interactivealarmpose.pose

import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData
import com.smartalarm.interactivealarmpose.pose.validation.PoseLandmarkValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseLandmarkValidatorTest {
    private fun landmarks() = (0..32).map { PoseLandmarkData(it, .5f, .5f, 0f, 1f, 1f) }

    @Test fun `one complete body side is ready`() = assertTrue(
        PoseLandmarkValidator().missingImportant(landmarks().filterNot { it.index in listOf(12, 24, 26, 28) }).isEmpty(),
    )

    @Test fun `ankles are optional when shoulder hip and knee are visible`() = assertTrue(
        PoseLandmarkValidator().missingImportant(landmarks().filterNot { it.index == 27 || it.index == 28 }).isEmpty(),
    )

    @Test fun `missing knee on both sides is reported`() = assertEquals(
        listOf(25, 26),
        PoseLandmarkValidator().missingImportant(landmarks().filterNot { it.index == 25 || it.index == 26 }),
    )

    @Test fun `low quality on both shoulders is reported`() = assertEquals(
        listOf(11, 12),
        PoseLandmarkValidator().missingImportant(landmarks().map { if (it.index == 11 || it.index == 12) it.copy(visibility = .2f) else it }),
    )
}
