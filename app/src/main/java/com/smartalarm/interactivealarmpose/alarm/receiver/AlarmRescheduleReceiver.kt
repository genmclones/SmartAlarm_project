package com.smartalarm.interactivealarmpose.alarm.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in SUPPORTED_ACTIONS) return
        val pendingResult = goAsync()
        val application = context.applicationContext as SmartAlarmApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!application.alarmPermissionManager.canScheduleExactAlarms()) return@launch
                application.alarmRepository.getEnabledAlarms().forEach(application.alarmScheduler::schedule)
                Log.i(TAG, "Enabled alarms rescheduled after ${intent.action}")
            } catch (error: Exception) {
                Log.e(TAG, "Alarm reschedule failed after ${intent.action}", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "AlarmReschedule"
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
