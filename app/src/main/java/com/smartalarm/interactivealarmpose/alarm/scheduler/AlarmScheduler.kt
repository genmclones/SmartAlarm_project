package com.smartalarm.interactivealarmpose.alarm.scheduler

import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity

interface AlarmScheduler {
    fun schedule(alarm: AlarmEntity): ScheduleResult
    fun scheduleTest(alarm: AlarmEntity, delayMillis: Long = 60_000): ScheduleResult
    fun cancel(alarmId: Long)
}

sealed interface ScheduleResult {
    data class Success(val triggerAtMillis: Long) : ScheduleResult
    data object ExactAlarmPermissionRequired : ScheduleResult
    data object InvalidSchedule : ScheduleResult
    data class Failure(val message: String) : ScheduleResult
}
