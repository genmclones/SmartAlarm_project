package com.smartalarm.interactivealarmpose.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingContract
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot
import com.smartalarm.interactivealarmpose.alarm.scheduler.ScheduleResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_ALARM) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0) return
        val pendingResult = goAsync()
        val application = context.applicationContext as SmartAlarmApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val alarm = application.alarmRepository.getAlarmById(alarmId)
                if (alarm == null || !alarm.isEnabled) return@launch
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
                ContextCompat.startForegroundService(context, AlarmRingingContract.startIntent(context, snapshot))
                if (alarm.repeatDays.isEmpty()) {
                    application.alarmRepository.setAlarmEnabled(alarm.id, false)
                } else {
                    when (val result = application.alarmScheduler.schedule(alarm)) {
                        is ScheduleResult.Success -> Log.i(TAG, "Recurring alarm rescheduled: ${result.triggerAtMillis}")
                        else -> Log.w(TAG, "Recurring alarm was not rescheduled: $result")
                    }
                }
                Log.i(TAG, "Alarm received: id=$alarmId")
            } catch (error: Exception) {
                Log.e(TAG, "Alarm receiver failed: id=$alarmId", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.smartalarm.interactivealarmpose.action.TRIGGER_ALARM"
        const val EXTRA_ALARM_ID = "alarm_id"
        private const val TAG = "AlarmReceiver"
    }
}
