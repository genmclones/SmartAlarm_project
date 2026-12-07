package com.smartalarm.interactivealarmpose.pose.analyzer

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.smartalarm.interactivealarmpose.camera.analyzer.CameraFrameAnalyzer
import com.smartalarm.interactivealarmpose.camera.model.CameraLens
import com.smartalarm.interactivealarmpose.pose.engine.PoseLandmarkerEngine
import com.smartalarm.interactivealarmpose.pose.transform.MonotonicTimestamp

class PoseFrameAnalyzer(
    private val engine: PoseLandmarkerEngine,
    private val minimumIntervalMs: Long = 66L,
) : CameraFrameAnalyzer {
    private val timestamps = MonotonicTimestamp()
    @Volatile private var lens = CameraLens.Back
    private var lastSubmissionMs = 0L

    override fun onLensChanged(lens: CameraLens) {
        this.lens = lens
        engine.clearResult()
    }

    override fun analyze(image: ImageProxy) {
        try {
            val now = SystemClock.uptimeMillis()
            if (now - lastSubmissionMs < minimumIntervalMs) return
            lastSubmissionMs = now
            val bitmap = image.toBitmap()
            val rotated = bitmap.rotate(image.imageInfo.rotationDegrees)
            if (rotated !== bitmap) bitmap.recycle()
            val mpImage = BitmapImageBuilder(rotated).build()
            engine.detectAsync(mpImage, timestamps.next(now), rotated.width, rotated.height, lens == CameraLens.Front)
            mpImage.close()
            rotated.recycle()
        } finally {
            image.close()
        }
    }

    private fun Bitmap.rotate(degrees: Int): Bitmap {
        if (degrees == 0) return this
        return Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
    }
}

