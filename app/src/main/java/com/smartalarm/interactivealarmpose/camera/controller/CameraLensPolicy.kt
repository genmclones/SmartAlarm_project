package com.smartalarm.interactivealarmpose.camera.controller

import com.smartalarm.interactivealarmpose.camera.model.CameraLens

object CameraLensPolicy {
    fun initial(backAvailable: Boolean, frontAvailable: Boolean): CameraLens? = when {
        backAvailable -> CameraLens.Back
        frontAvailable -> CameraLens.Front
        else -> null
    }

    fun switch(current: CameraLens, backAvailable: Boolean, frontAvailable: Boolean): CameraLens = when (current) {
        CameraLens.Back -> if (frontAvailable) CameraLens.Front else current
        CameraLens.Front -> if (backAvailable) CameraLens.Back else current
    }
}
