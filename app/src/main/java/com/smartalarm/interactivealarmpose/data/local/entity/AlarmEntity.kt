package com.smartalarm.interactivealarmpose.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val repeatDays: List<Int>,
    val targetSitUp: Int,
    val isVibrationEnabled: Boolean,
    val isEnabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val ringtoneUri: String? = null,
)

