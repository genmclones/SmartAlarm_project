package com.smartalarm.interactivealarmpose.pose.model

data class PoseLandmarkData(val index: Int, val x: Float, val y: Float, val z: Float, val visibility: Float, val presence: Float)
data class PoseWorldLandmarkData(val index: Int, val x: Float, val y: Float, val z: Float, val visibility: Float, val presence: Float)
data class PosePerformanceMetrics(val inferenceLatencyMs: Long = 0, val analysisFps: Float = 0f, val timestampMs: Long = 0)
data class PoseDetectionResult(
    val landmarks: List<PoseLandmarkData>,
    val worldLandmarks: List<PoseWorldLandmarkData>,
    val imageWidth: Int,
    val imageHeight: Int,
    val mirrored: Boolean,
    val metrics: PosePerformanceMetrics,
)
sealed interface PoseDetectionState {
    data object Initializing : PoseDetectionState
    data class NoPose(val metrics: PosePerformanceMetrics = PosePerformanceMetrics()) : PoseDetectionState
    data class PartialPose(val result: PoseDetectionResult, val missingImportantLandmarks: List<Int>) : PoseDetectionState
    data class PoseDetected(val result: PoseDetectionResult) : PoseDetectionState
    data class Error(val message: String) : PoseDetectionState
}
