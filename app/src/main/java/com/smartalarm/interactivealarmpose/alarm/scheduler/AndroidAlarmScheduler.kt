package com.smartalarm.interactivealarmpose.alarm.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.smartalarm.interactivealarmpose.MainActivity
import com.smartalarm.interactivealarmpose.alarm.receiver.AlarmReceiver
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingContract
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot
import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import java.time.ZonedDateTime
import java.util.UUID

class AndroidAlarmScheduler(
    context: Context,
    private val permissionManager: AlarmPermissionManager,
) : AlarmScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    override fun schedule(alarm: AlarmEntity): ScheduleResult {
        if (alarm.id <= 0 || !alarm.isEnabled) return ScheduleResult.InvalidSchedule
        val trigger = AlarmTimeCalculator.calculateNextTrigger(
            alarm.hour,
            alarm.minute,
            alarm.repeatDays,
            ZonedDateTime.now(),
        ) ?: return ScheduleResult.InvalidSchedule
        return scheduleAt(alarm, trigger.toInstant().toEpochMilli())
    }

    override fun scheduleTest(alarm: AlarmEntity, delayMillis: Long): ScheduleResult {
        if (alarm.id <= 0 || !alarm.isEnabled || delayMillis <= 0) return ScheduleResult.InvalidSchedule
        if (!permissionManager.canScheduleExactAlarms()) return ScheduleResult.ExactAlarmPermissionRequired
        val triggerAtMillis = System.currentTimeMillis() + delayMillis
        val snapshot = AlarmRingingSnapshot(
            id = alarm.id,
            hour = alarm.hour,
            minute = alarm.minute,
            label = alarm.label,
            targetRepetitions = alarm.targetSitUp,
            vibrationEnabled = alarm.isVibrationEnabled,
            sessionId = UUID.randomUUID().toString(),
            ringtoneUri = alarm.ringtoneUri,
        )
        return try {
            val operation = PendingIntent.getForegroundService(
                appContext,
                TEST_REQUEST_CODE,
                AlarmRingingContract.startIntent(appContext, snapshot).apply {
                    data = Uri.parse("interactivealarmpose://alarm/test/${alarm.id}")
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val showIntent = PendingIntent.getActivity(
                appContext,
                SHOW_REQUEST_CODE,
                Intent(appContext, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), operation)
            Log.i(TAG, "Debug alarm scheduled: id=${alarm.id}, trigger=$triggerAtMillis")
            ScheduleResult.Success(triggerAtMillis)
        } catch (error: SecurityException) {
            ScheduleResult.ExactAlarmPermissionRequired
        } catch (error: RuntimeException) {
            Log.e(TAG, "Debug alarm scheduling failed: id=${alarm.id}", error)
            ScheduleResult.Failure(error.message ?: "Gagal menjadwalkan alarm uji.")
        }
    }

    override fun cancel(alarmId: Long) {
        if (alarmId <= 0) return
        alarmManager.cancel(alarmPendingIntent(alarmId))
        Log.i(TAG, "Alarm cancelled: id=$alarmId")
    }

    private fun scheduleAt(alarm: AlarmEntity, triggerAtMillis: Long): ScheduleResult {
        if (!permissionManager.canScheduleExactAlarms()) {
            return ScheduleResult.ExactAlarmPermissionRequired
        }
        return try {
            val operation = alarmPendingIntent(alarm.id)
            val showIntent = PendingIntent.getActivity(
                appContext,
                SHOW_REQUEST_CODE,
                Intent(appContext, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), operation)
            Log.i(TAG, "Alarm scheduled: id=${alarm.id}, trigger=$triggerAtMillis")
            ScheduleResult.Success(triggerAtMillis)
        } catch (error: SecurityException) {
            ScheduleResult.ExactAlarmPermissionRequired
        } catch (error: RuntimeException) {
            Log.e(TAG, "Alarm scheduling failed: id=${alarm.id}", error)
            ScheduleResult.Failure(error.message ?: "Gagal menjadwalkan alarm.")
        }
    }

    private fun alarmPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            data = Uri.parse("interactivealarmpose://alarm/$alarmId")
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            alarmId.stableRequestCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun Long.stableRequestCode(): Int = (this xor (this ushr 32)).toInt()

    private companion object {
        const val TAG = "AlarmScheduler"
        const val SHOW_REQUEST_CODE = 10_001
        const val TEST_REQUEST_CODE = 10_002
    }
}

