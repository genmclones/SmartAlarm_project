package com.smartalarm.interactivealarmpose.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartalarm.interactivealarmpose.ui.theme.Coral
import com.smartalarm.interactivealarmpose.ui.theme.LocalAppPalette
import kotlin.math.sin

@Composable
fun SmartAlarmLogo(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    coreColor: Color? = null,
    arcColor: Color? = null,
) {
    val palette = LocalAppPalette.current
    val resolvedCoreColor = coreColor ?: palette.accent
    val resolvedArcColor = arcColor ?: palette.primaryText.copy(alpha = 0.85f)
    // Elegant slow breathing pulse for the core logo matahari
    val transition = rememberInfiniteTransition(label = "logo-breath")
    val breathScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    Canvas(modifier.size(size).semantics { contentDescription = "Logo SmartAlarm" }) {
        val c = center
        val radius = this.size.minDimension * 0.32f * breathScale
        
        // Clean central orange sunrise dot
        drawCircle(resolvedCoreColor, radius, c)
        
        // Minimal surrounding arc representing sleep cycle
        drawArc(
            color = resolvedArcColor,
            startAngle = -220f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(c.x - radius * 1.3f, c.y - radius * 1.3f),
            size = androidx.compose.ui.geometry.Size(radius * 2.6f, radius * 2.6f),
            style = Stroke(width = this.size.minDimension * 0.08f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun SleepWakeCurve(
    hour: Int,
    minute: Int,
    modifier: Modifier = Modifier,
    curveColor: Color = Color.White.copy(alpha = 0.25f),
    highlightColor: Color = Coral
) {
    Canvas(modifier.semantics { contentDescription = "Kurva alarm %02d:%02d".format(hour, minute) }) {
        val w = size.width
        val h = size.height
        
        // Draw horizontal line (horizon)
        val horizonY = h * 0.7f
        drawLine(
            color = curveColor.copy(alpha = 0.12f),
            start = Offset(0f, horizonY),
            end = Offset(w, horizonY),
            strokeWidth = 2f
        )
        
        // Draw dotted curve (sine wave) peeking above horizon
        val dotsCount = 30
        val dotRadius = 3f
        
        for (i in 0..dotsCount) {
            val x = (i.toFloat() / dotsCount) * w
            val y = horizonY - (sin((i.toFloat() / dotsCount) * Math.PI).toFloat() * (h * 0.4f))
            drawCircle(curveColor, dotRadius, Offset(x, y))
        }
        
        // Map time (0-24h) to position along the curve (0.0 to 1.0)
        val totalMinutes = hour * 60 + minute
        val timeFraction = (totalMinutes % 1440) / 1440f
        
        // Draw marker
        val markerX = timeFraction * w
        val markerY = horizonY - (sin(timeFraction * Math.PI).toFloat() * (h * 0.4f))
        
        // Glow effect
        drawCircle(
            color = highlightColor.copy(alpha = 0.15f),
            radius = 16f,
            center = Offset(markerX, markerY)
        )
        drawCircle(
            color = highlightColor,
            radius = 7f,
            center = Offset(markerX, markerY)
        )
        drawCircle(
            color = Color.White,
            radius = 3f,
            center = Offset(markerX, markerY)
        )
    }
}
