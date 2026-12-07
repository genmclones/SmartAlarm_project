package com.smartalarm.interactivealarmpose.pose.validation

import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData

class PoseLandmarkValidator(private val threshold: Float = 0.5f) {
    fun missingImportant(landmarks: List<PoseLandmarkData>): List<Int> {
        val byIndex = landmarks.associateBy(PoseLandmarkData::index)
        if (LEFT.all { byIndex[it].isUsable() } || RIGHT.all { byIndex[it].isUsable() }) return emptyList()
        return REQUIRED.filterNot { byIndex[it].isUsable() }
    }

    private fun PoseLandmarkData?.isUsable() = this != null && visibility >= threshold && presence >= threshold

    companion object {
        val LEFT = listOf(11, 23, 25)
        val RIGHT = listOf(12, 24, 26)
        val REQUIRED = listOf(11, 12, 23, 24, 25, 26)
    }
}
