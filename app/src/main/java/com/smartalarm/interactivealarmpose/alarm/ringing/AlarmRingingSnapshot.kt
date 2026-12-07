package com.smartalarm.interactivealarmpose.alarm.ringing

data class AlarmRingingSnapshot(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val label: String,
    val targetRepetitions: Int,
    val vibrationEnabled: Boolean,
    val sessionId: String,
    val ringtoneUri: String? = null,
) {
    fun isValid(): Boolean = id > 0 && hour in 0..23 && minute in 0..59 && label.isNotBlank() &&
        targetRepetitions > 0 && sessionId.isNotBlank()

    val formattedTime: String get() = "%02d:%02d".format(hour, minute)
}
