package com.smartalarm.interactivealarmpose.data.model

data class AlarmUiModel(
    val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val repeatDays: Set<AlarmDay>,
    val targetRepetitions: Int,
    val isVibrationEnabled: Boolean,
    val isEnabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val ringtoneUri: String? = null,
)

enum class AlarmDay {
    MONDAY,
    TUESDAY,
    WEDNESDAY,
    THURSDAY,
    FRIDAY,
    SATURDAY,
    SUNDAY,
}
