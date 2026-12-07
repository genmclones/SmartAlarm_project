package com.smartalarm.interactivealarmpose.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartalarm.interactivealarmpose.ui.theme.DayPhase
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun CelestialAlarmScene(
    phase: DayPhase,
    time: LocalTime,
    palette: HomeSkyPalette,
    alarmTime: String,
    alarmLabel: String,
    alarmDetail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(palette.skyTop, palette.skyMiddle, palette.skyBottom)),
                RoundedCornerShape(28.dp),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Alarm berikutnya $alarmTime, $alarmLabel, $alarmDetail" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCelestialSky(phase, time, palette)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .background(palette.surface.copy(alpha = 0.92f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = alarmTime,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = palette.primaryText,
            )
            Text(
                text = alarmLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText,
            )
            Text(
                text = alarmDetail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText,
            )
        }
    }
}

private fun DrawScope.drawCelestialSky(phase: DayPhase, time: LocalTime, palette: HomeSkyPalette) {
    if (palette.showStars) {
        STAR_POSITIONS.forEachIndexed { index, point ->
            drawCircle(
                color = Color.White.copy(alpha = if (index % 3 == 0) .8f else .45f),
                radius = if (index % 4 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                center = Offset(size.width * point.x, size.height * point.y),
            )
        }
    }

    val progress = phaseProgress(phase, time)
    val celestialX = size.width * (.16f + progress * .68f)
    val celestialY = size.height * (.42f - sin(progress * PI).toFloat() * .25f)
    val celestialCenter = Offset(celestialX, celestialY)
    drawCircle(palette.celestialGlow.copy(alpha = .18f), 44.dp.toPx(), celestialCenter)
    drawCircle(palette.celestialGlow.copy(alpha = .24f), 32.dp.toPx(), celestialCenter)
    drawCircle(palette.celestial, 21.dp.toPx(), celestialCenter)
    if (phase == DayPhase.Night) {
        drawCircle(palette.skyTop, 18.dp.toPx(), celestialCenter + Offset(9.dp.toPx(), -6.dp.toPx()))
    }

    if (palette.showClouds) {
        drawCloud(size.width * .18f, size.height * .34f, size.width * .22f, Color.White.copy(alpha = .18f))
        drawCloud(size.width * .70f, size.height * .25f, size.width * .18f, Color.White.copy(alpha = .13f))
    }

    val back = Path().apply {
        moveTo(0f, size.height * .68f)
        cubicTo(size.width * .18f, size.height * .52f, size.width * .34f, size.height * .72f, size.width * .52f, size.height * .59f)
        cubicTo(size.width * .70f, size.height * .47f, size.width * .83f, size.height * .67f, size.width, size.height * .53f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(back, palette.ridgeBack.copy(alpha = .9f))

    val front = Path().apply {
        moveTo(0f, size.height * .78f)
        cubicTo(size.width * .20f, size.height * .63f, size.width * .38f, size.height * .82f, size.width * .58f, size.height * .70f)
        cubicTo(size.width * .76f, size.height * .59f, size.width * .88f, size.height * .77f, size.width, size.height * .68f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(front, palette.ridgeFront)
}

private fun DrawScope.drawCloud(x: Float, y: Float, width: Float, color: Color) {
    val radius = width * .12f
    drawCircle(color, radius * 1.15f, Offset(x + radius, y))
    drawCircle(color, radius * 1.45f, Offset(x + radius * 2.15f, y - radius * .28f))
    drawCircle(color, radius, Offset(x + radius * 3.35f, y + radius * .08f))
    drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = androidx.compose.ui.geometry.Size(width * .54f, radius * 1.2f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
    )
}

private fun phaseProgress(phase: DayPhase, time: LocalTime): Float {
    val minute = time.hour * 60 + time.minute
    val (start, duration) = when (phase) {
        DayPhase.Morning -> 5 * 60 to 5 * 60
        DayPhase.Day -> 10 * 60 to 6 * 60
        DayPhase.Dusk -> 16 * 60 to 3 * 60
        DayPhase.Night -> if (minute >= 19 * 60) 19 * 60 to 10 * 60 else -5 * 60 to 10 * 60
    }
    return ((minute - start).toFloat() / duration).coerceIn(0f, 1f)
}

private val STAR_POSITIONS = listOf(
    Offset(.08f, .15f), Offset(.17f, .28f), Offset(.28f, .11f), Offset(.39f, .24f),
    Offset(.51f, .12f), Offset(.62f, .31f), Offset(.73f, .16f), Offset(.84f, .28f),
    Offset(.92f, .10f), Offset(.12f, .43f), Offset(.46f, .39f), Offset(.88f, .42f),
)
