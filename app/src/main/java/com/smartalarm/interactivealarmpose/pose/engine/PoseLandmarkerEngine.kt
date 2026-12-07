package com.smartalarm.interactivealarmpose.pose.engine

import com.google.mediapipe.framework.image.MPImage
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import kotlinx.coroutines.flow.StateFlow

interface PoseLandmarkerEngine : AutoCloseable {
    val state: StateFlow<PoseDetectionState>
    fun detectAsync(image: MPImage, timestampMs: Long, imageWidth: Int, imageHeight: Int, mirrored: Boolean)
    fun clearResult()
}
