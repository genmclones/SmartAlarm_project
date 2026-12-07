package com.smartalarm.interactivealarmpose.pose.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionResult
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.pose.transform.PoseCoordinateTransformer
import com.smartalarm.interactivealarmpose.ui.theme.Periwinkle
import com.smartalarm.interactivealarmpose.ui.theme.Coral

@Composable
fun PoseOverlay(state: PoseDetectionState, modifier: Modifier = Modifier) {
    val result = when (state) {
        is PoseDetectionState.PoseDetected -> state.result
        is PoseDetectionState.PartialPose -> state.result
        else -> null
    } ?: return
    val lineColor = Color.White.copy(alpha = 0.35f)
    Canvas(modifier) { drawPose(result, lineColor) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPose(result: PoseDetectionResult, color: Color) {
    val points = result.landmarks.associate { landmark ->
        landmark.index to PoseCoordinateTransformer.transform(landmark.x, landmark.y, result.imageWidth, result.imageHeight, size.width, size.height, result.mirrored)
    }
    CONNECTIONS.forEach { (start, end) ->
        val a = points[start] ?: return@forEach
        val b = points[end] ?: return@forEach
        drawLine(color, Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 3f, cap = StrokeCap.Round)
    }
    result.landmarks.filter { it.visibility >= 0.5f && it.presence >= 0.5f }.forEach { landmark ->
        val point = points[landmark.index] ?: return@forEach
        drawCircle(Color.White, radius = 5f, center = Offset(point.x, point.y))
        drawCircle(Coral, radius = 2.5f, center = Offset(point.x, point.y))
    }
}

private val CONNECTIONS = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 7, 0 to 4, 4 to 5, 5 to 6, 6 to 8,
    9 to 10, 11 to 12, 11 to 13, 13 to 15, 15 to 17, 15 to 19, 15 to 21,
    12 to 14, 14 to 16, 16 to 18, 16 to 20, 16 to 22, 11 to 23, 12 to 24,
    23 to 24, 23 to 25, 25 to 27, 27 to 29, 29 to 31, 27 to 31,
    24 to 26, 26 to 28, 28 to 30, 30 to 32, 28 to 32,
)



