package com.smartalarm.interactivealarmpose.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import java.time.LocalTime
import kotlinx.coroutines.delay

private fun AppPalette.materialColorScheme(): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = surfaceRaised,
    onPrimaryContainer = primaryText,
    secondary = celestial,
    onSecondary = onAccent,
    secondaryContainer = surface,
    onSecondaryContainer = primaryText,
    background = backgroundBottom,
    onBackground = primaryText,
    surface = surface,
    onSurface = primaryText,
    surfaceVariant = surfaceRaised,
    onSurfaceVariant = secondaryText,
    outline = border,
    outlineVariant = border.copy(alpha = 0.65f),
)

@Composable
fun InteractiveAlarmPoseTheme(
    dayPhase: DayPhase? = null,
    content: @Composable () -> Unit,
) {
    val currentPhase by produceState(initialValue = dayPhase ?: resolveDayPhase(LocalTime.now()), dayPhase) {
        if (dayPhase != null) {
            value = dayPhase
            return@produceState
        }
        while (true) {
            value = resolveDayPhase(LocalTime.now())
            delay(60_000L)
        }
    }
    val palette = currentPhase.appPalette()
    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalDayPhase provides currentPhase,
    ) {
        MaterialTheme(
            colorScheme = palette.materialColorScheme(),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
