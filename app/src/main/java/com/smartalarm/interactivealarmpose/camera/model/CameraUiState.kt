package com.smartalarm.interactivealarmpose.camera.model

sealed interface CameraUiState {
    data class PermissionRequired(val permanentlyDenied: Boolean = false) : CameraUiState
    data class Loading(val requestedLens: CameraLens = CameraLens.Back) : CameraUiState
    data class Active(val activeLens: CameraLens, val canSwitch: Boolean) : CameraUiState
    data object Unavailable : CameraUiState
    data class Error(val message: String) : CameraUiState
}
