package com.smartalarm.interactivealarmpose.data.repository

import com.smartalarm.interactivealarmpose.data.local.dao.AlarmDao
import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val alarmDao: AlarmDao) {
    fun observeAllAlarms(): Flow<List<AlarmEntity>> = alarmDao.observeAllAlarms()

    suspend fun getAlarmById(alarmId: Long): AlarmEntity? = alarmDao.getAlarmById(alarmId)

    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabledAlarms()

    suspend fun insertAlarm(alarm: AlarmEntity): Long = alarmDao.insertAlarm(alarm)

    suspend fun updateAlarm(alarm: AlarmEntity) = alarmDao.updateAlarm(alarm)

    suspend fun deleteAlarm(alarm: AlarmEntity) = alarmDao.deleteAlarm(alarm)

    suspend fun setAlarmEnabled(alarmId: Long, enabled: Boolean) {
        check(alarmDao.updateAlarmEnabled(alarmId, enabled, System.currentTimeMillis()) > 0) {
            "Alarm tidak ditemukan."
        }
    }
}


