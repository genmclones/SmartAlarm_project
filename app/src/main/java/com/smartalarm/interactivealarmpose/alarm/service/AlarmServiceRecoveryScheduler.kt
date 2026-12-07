package com.smartalarm.interactivealarmpose.alarm.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.SystemClock
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingContract

class AlarmServiceRecoveryScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun schedule() {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + RECOVERY_DELAY_MS,
            pendingIntent(),
        )
    }

    fun cancel() = alarmManager.cancel(pendingIntent())

    private fun pendingIntent() = PendingIntent.getForegroundService(
        appContext,
        RECOVERY_REQUEST_CODE,
        AlarmRingingContract.recoveryIntent(appContext),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val RECOVERY_DELAY_MS = 250L
        const val RECOVERY_REQUEST_CODE = 60_001
    }
}
