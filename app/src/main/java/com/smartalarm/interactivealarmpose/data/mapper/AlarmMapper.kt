package com.smartalarm.interactivealarmpose.data.mapper

import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import com.smartalarm.interactivealarmpose.data.model.AlarmDay
import com.smartalarm.interactivealarmpose.data.model.AlarmUiModel

fun AlarmEntity.toUiModel(): AlarmUiModel = AlarmUiModel(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    repeatDays = repeatDays.mapNotNull(Int::toAlarmDay).toSet(),
    targetRepetitions = targetSitUp,
    isVibrationEnabled = isVibrationEnabled,
    isEnabled = isEnabled,
    createdAt = createdAt,
    updatedAt = updatedAt,
    ringtoneUri = ringtoneUri,
)

fun AlarmUiModel.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    repeatDays = repeatDays.map(AlarmDay::databaseValue).sorted(),
    targetSitUp = targetRepetitions,
    isVibrationEnabled = isVibrationEnabled,
    isEnabled = isEnabled,
    createdAt = createdAt,
    updatedAt = updatedAt,
    ringtoneUri = ringtoneUri,
)

private val AlarmDay.databaseValue: Int
    get() = ordinal + 1

private fun Int.toAlarmDay(): AlarmDay? = AlarmDay.entries.getOrNull(this - 1)

