package com.smartalarm.interactivealarmpose.pose.engine

import android.content.Context
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.smartalarm.interactivealarmpose.pose.metrics.PoseFpsTracker
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionResult
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData
import com.smartalarm.interactivealarmpose.pose.model.PosePerformanceMetrics
import com.smartalarm.interactivealarmpose.pose.model.PoseWorldLandmarkData
import com.smartalarm.interactivealarmpose.pose.validation.PoseLandmarkValidator
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaPipePoseLandmarkerEngine(context: Context) : PoseLandmarkerEngine {
    private val mutableState = MutableStateFlow<PoseDetectionState>(PoseDetectionState.Initializing)
    override val state: StateFlow<PoseDetectionState> = mutableState.asStateFlow()
    private val metadata = ConcurrentHashMap<Long, FrameMetadata>()
    private val validator = PoseLandmarkValidator()
    private val fpsTracker = PoseFpsTracker()
    @Volatile private var closed = false
    private val landmarker: PoseLandmarker

    init {
        val baseOptions = BaseOptions.builder().setModelAssetPath(MODEL_ASSET).build()
        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setOutputSegmentationMasks(false)
            .setResultListener(::onResult)
            .setErrorListener { error -> if (!closed) mutableState.value = PoseDetectionState.Error(error.message ?: "Deteksi pose gagal.") }
            .build()
        landmarker = PoseLandmarker.createFromOptions(context.applicationContext, options)
    }

    override fun detectAsync(image: MPImage, timestampMs: Long, imageWidth: Int, imageHeight: Int, mirrored: Boolean) {
        if (closed) return
        metadata[timestampMs] = FrameMetadata(imageWidth, imageHeight, mirrored, System.nanoTime())
        landmarker.detectAsync(image, timestampMs)
    }

    private fun onResult(result: PoseLandmarkerResult, input: MPImage) {
        if (closed) return
        val timestamp = result.timestampMs()
        val frame = metadata.remove(timestamp) ?: FrameMetadata(input.width, input.height, false, System.nanoTime())
        val metrics = PosePerformanceMetrics(
            inferenceLatencyMs = ((System.nanoTime() - frame.startedNanos) / 1_000_000).coerceAtLeast(0),
            analysisFps = fpsTracker.record(timestamp),
            timestampMs = timestamp,
        )
        val firstPose = result.landmarks().firstOrNull()
        if (firstPose == null) {
            mutableState.value = PoseDetectionState.NoPose(metrics)
            return
        }
        val landmarks = firstPose.mapIndexed { index, landmark ->
            PoseLandmarkData(index, landmark.x(), landmark.y(), landmark.z(), landmark.visibility().orElse(0f), landmark.presence().orElse(0f))
        }
        val world = result.worldLandmarks().firstOrNull().orEmpty().mapIndexed { index, landmark ->
            PoseWorldLandmarkData(index, landmark.x(), landmark.y(), landmark.z(), landmark.visibility().orElse(0f), landmark.presence().orElse(0f))
        }
        val mapped = PoseDetectionResult(landmarks, world, frame.width, frame.height, frame.mirrored, metrics)
        val missing = validator.missingImportant(landmarks)
        mutableState.value = if (missing.isEmpty()) PoseDetectionState.PoseDetected(mapped) else PoseDetectionState.PartialPose(mapped, missing)
    }

    override fun clearResult() { if (!closed) mutableState.value = PoseDetectionState.NoPose() }

    override fun close() {
        if (closed) return
        closed = true
        metadata.clear()
        landmarker.close()
    }

    private data class FrameMetadata(val width: Int, val height: Int, val mirrored: Boolean, val startedNanos: Long)
    companion object { private const val MODEL_ASSET = "pose_landmarker_lite.task" }
}
