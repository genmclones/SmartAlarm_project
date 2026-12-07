package com.smartalarm.interactivealarmpose.pose.engine

import com.google.mediapipe.framework.image.MPImage
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FailedPoseLandmarkerEngine(message: String) : PoseLandmarkerEngine {
    override val state: StateFlow<PoseDetectionState> = MutableStateFlow(PoseDetectionState.Error(message))
    override fun detectAsync(image: MPImage, timestampMs: Long, imageWidth: Int, imageHeight: Int, mirrored: Boolean) = Unit
    override fun clearResult() = Unit
    override fun close() = Unit
}
