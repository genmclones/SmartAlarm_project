package com.smartalarm.interactivealarmpose.camera.controller

import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import com.smartalarm.interactivealarmpose.camera.model.CameraUiState
import kotlinx.coroutines.flow.StateFlow

interface AlarmCameraController : AutoCloseable {
    val state: StateFlow<CameraUiState>
    fun bind(previewView: PreviewView, lifecycleOwner: LifecycleOwner)
    fun switchCamera()
    fun retry()
}
