package com.smartalarm.interactivealarmpose.alarm.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.smartalarm.interactivealarmpose.MainActivity
import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity

class AlarmNotificationManager(context: Context) {
    private val appContext = context.applicationContext
    private val notificationManager = appContext.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Notifikasi ketika alarm terpicu"
                    setSound(null, null)
                },
            )
        }
    }

    fun showAlarm(alarm: AlarmEntity) {
        createChannel()
        val openApp = PendingIntent.getActivity(
            appContext,
            alarm.id.stableNotificationId(),
            Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(appContext, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION") Notification.Builder(appContext)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(alarm.label)
            .setContentText("Waktunya bangun · Target ${alarm.targetSitUp} Squat")
            .setCategory(Notification.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        runCatching { notificationManager.notify(alarm.id.stableNotificationId(), notification) }
    }

    private fun Long.stableNotificationId(): Int = ((this xor (this ushr 32)).toInt() and 0x3FFFFFFF) + 20_000

    companion object {
        const val CHANNEL_ID = "alarm_events"
    }
}
