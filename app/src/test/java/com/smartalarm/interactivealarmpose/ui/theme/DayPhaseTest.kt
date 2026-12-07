package com.smartalarm.interactivealarmpose.ui.theme

import androidx.compose.ui.graphics.luminance
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DayPhaseTest {
    @Test fun `night ends at five in the morning`() {
        assertEquals(DayPhase.Night, resolveDayPhase(LocalTime.of(4, 59)))
        assertEquals(DayPhase.Morning, resolveDayPhase(LocalTime.of(5, 0)))
    }

    @Test fun `morning ends at ten`() {
        assertEquals(DayPhase.Morning, resolveDayPhase(LocalTime.of(9, 59)))
        assertEquals(DayPhase.Day, resolveDayPhase(LocalTime.of(10, 0)))
    }

    @Test fun `day ends at four in the afternoon`() {
        assertEquals(DayPhase.Day, resolveDayPhase(LocalTime.of(15, 59)))
        assertEquals(DayPhase.Dusk, resolveDayPhase(LocalTime.of(16, 0)))
    }

    @Test fun `dusk ends at seven in the evening`() {
        assertEquals(DayPhase.Dusk, resolveDayPhase(LocalTime.of(18, 59)))
        assertEquals(DayPhase.Night, resolveDayPhase(LocalTime.of(19, 0)))
    }

    @Test fun `each day phase has a distinct complete application palette`() {
        val palettes = DayPhase.entries.map(DayPhase::appPalette)

        assertEquals(DayPhase.entries.size, palettes.map { it.backgroundTop }.distinct().size)
        palettes.forEach { palette ->
            assertNotEquals(palette.backgroundTop, palette.backgroundBottom)
            assertNotEquals(palette.surface, palette.primaryText)
            assertNotEquals(palette.accent, palette.onAccent)
        }
    }

    @Test fun `application backgrounds keep text readable in every phase`() {
        DayPhase.entries.map(DayPhase::appPalette).forEach { palette ->
            listOf(palette.backgroundTop, palette.backgroundMiddle, palette.backgroundBottom).forEach { background ->
                check(contrastRatio(palette.primaryText.luminance(), background.luminance()) >= 4.5)
                check(contrastRatio(palette.secondaryText.luminance(), background.luminance()) >= 4.5)
            }
        }
    }

    private fun contrastRatio(first: Float, second: Float): Float {
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
