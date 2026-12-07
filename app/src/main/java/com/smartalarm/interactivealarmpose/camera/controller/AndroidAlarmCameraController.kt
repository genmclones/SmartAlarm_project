package com.smartalarm.interactivealarmpose.camera.controller

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.smartalarm.interactivealarmpose.camera.analyzer.CameraFrameAnalyzer
import com.smartalarm.interactivealarmpose.camera.model.CameraLens
import com.smartalarm.interactivealarmpose.camera.model.CameraUiState
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidAlarmCameraController(
    context: Context,
    private val analyzer: CameraFrameAnalyzer,
) : AlarmCameraController {
    private val appContext = context.applicationContext
    private val providerFuture = ProcessCameraProvider.getInstance(appContext)
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mutableState = MutableStateFlow<CameraUiState>(CameraUiState.Loading())
    override val state: StateFlow<CameraUiState> = mutableState.asStateFlow()
    private var previewView: PreviewView? = null
    private var lifecycleOwner: LifecycleOwner? = null
    private var activeLens: CameraLens = CameraLens.Back
    private var closed = false

    override fun bind(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        if (closed) return
        this.previewView = previewView
        this.lifecycleOwner = lifecycleOwner
        bindPreferredLens()
    }

    override fun retry() {
        if (!closed && previewView != null && lifecycleOwner != null) bindPreferredLens(activeLens)
    }

    override fun switchCamera() {
        val active = mutableState.value as? CameraUiState.Active ?: return
        if (!active.canSwitch) return
        val next = CameraLensPolicy.switch(active.activeLens, backAvailable = true, frontAvailable = true)
        bindPreferredLens(next)
    }

    private fun bindPreferredLens(preferred: CameraLens = CameraLens.Back) {
        mutableState.value = CameraUiState.Loading(preferred)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                val backAvailable = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                val frontAvailable = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                val chosen = when {
                    preferred == CameraLens.Back && backAvailable -> CameraLens.Back
                    preferred == CameraLens.Front && frontAvailable -> CameraLens.Front
                    else -> CameraLensPolicy.initial(backAvailable, frontAvailable)
                }
                if (chosen == null) {
                    provider.unbindAll()
                    mutableState.value = CameraUiState.Unavailable
                    return@runCatching
                }
                bindUseCases(provider, chosen, backAvailable && frontAvailable)
            }.onFailure { error ->
                mutableState.value = CameraUiState.Error(error.message ?: "Kamera tidak dapat dimulai.")
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private fun bindUseCases(provider: ProcessCameraProvider, lens: CameraLens, canSwitch: Boolean) {
        val view = previewView ?: return
        val owner = lifecycleOwner ?: return
        val selector = if (lens == CameraLens.Back) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
        val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
        val analysis = ImageAnalysis.Builder()
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(analysisExecutor, analyzer) }
        provider.unbindAll()
        provider.bindToLifecycle(owner, selector, preview, analysis)
        activeLens = lens
        analyzer.onLensChanged(lens)
        mutableState.value = CameraUiState.Active(lens, canSwitch)
    }

    override fun close() {
        if (closed) return
        closed = true
        if (providerFuture.isDone) runCatching { providerFuture.get().unbindAll() }
        analysisExecutor.shutdownNow()
        previewView = null
        lifecycleOwner = null
    }
}



