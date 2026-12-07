package com.smartalarm.interactivealarmpose.camera.analyzer

import androidx.camera.core.ImageAnalysis
import com.smartalarm.interactivealarmpose.camera.model.CameraLens

interface CameraFrameAnalyzer : ImageAnalysis.Analyzer {
    fun onLensChanged(lens: CameraLens) = Unit
}
