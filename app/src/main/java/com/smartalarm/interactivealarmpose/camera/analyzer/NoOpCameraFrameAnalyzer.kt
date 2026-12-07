package com.smartalarm.interactivealarmpose.camera.analyzer

import androidx.camera.core.ImageProxy

class NoOpCameraFrameAnalyzer : CameraFrameAnalyzer {
    override fun analyze(image: ImageProxy) = image.close()
}
