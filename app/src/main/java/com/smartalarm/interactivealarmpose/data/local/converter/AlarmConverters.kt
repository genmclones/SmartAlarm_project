package com.smartalarm.interactivealarmpose.data.local.converter

import androidx.room.TypeConverter

class AlarmConverters {
    @TypeConverter
    fun fromRepeatDays(days: List<Int>): String = days
        .filter { it in 1..7 }
        .distinct()
        .sorted()
        .joinToString(",")

    @TypeConverter
    fun toRepeatDays(value: String): List<Int> = value
        .split(',')
        .mapNotNull(String::toIntOrNull)
        .filter { it in 1..7 }
        .distinct()
        .sorted()
}

