package com.smartalarm.interactivealarmpose.ui.theme

import java.time.LocalTime

enum class DayPhase { Morning, Day, Dusk, Night }

fun resolveDayPhase(time: LocalTime): DayPhase = when (time.hour) {
    in 5..9 -> DayPhase.Morning
    in 10..15 -> DayPhase.Day
    in 16..18 -> DayPhase.Dusk
    else -> DayPhase.Night
}
