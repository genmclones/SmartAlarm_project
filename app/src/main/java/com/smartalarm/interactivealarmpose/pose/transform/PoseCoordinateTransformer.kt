package com.smartalarm.interactivealarmpose.pose.transform

import kotlin.math.max

data class OverlayPoint(val x: Float, val y: Float)

object PoseCoordinateTransformer {
    fun transform(x: Float, y: Float, imageWidth: Int, imageHeight: Int, viewportWidth: Float, viewportHeight: Float, mirrored: Boolean): OverlayPoint {
        if (imageWidth <= 0 || imageHeight <= 0 || viewportWidth <= 0 || viewportHeight <= 0) return OverlayPoint(0f, 0f)
        val scale = max(viewportWidth / imageWidth, viewportHeight / imageHeight)
        val cropX = (imageWidth * scale - viewportWidth) / 2f
        val cropY = (imageHeight * scale - viewportHeight) / 2f
        val mappedX = x * imageWidth * scale - cropX
        val mappedY = y * imageHeight * scale - cropY
        return OverlayPoint(if (mirrored) viewportWidth - mappedX else mappedX, mappedY)
    }
}
