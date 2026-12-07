package com.smartalarm.interactivealarmpose.alarm.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingContract
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot

class AlarmRingingNotificationFactory(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Alarm berbunyi", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Alarm aktif yang memerlukan perhatian segera"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
    }

    fun build(snapshot: AlarmRingingSnapshot): Notification {
        createChannel()
        val contentIntent = PendingIntent.getActivity(appContext, AlarmRingingContract.contentRequestCode(snapshot.id), AlarmRingingContract.activityIntent(appContext, snapshot), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val fullScreenIntent = PendingIntent.getActivity(appContext, AlarmRingingContract.fullScreenRequestCode(snapshot.id), AlarmRingingContract.activityIntent(appContext, snapshot), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(snapshot.label)
            .setContentText("${snapshot.formattedTime} · Target ${snapshot.targetRepetitions} Squat")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(contentIntent)
            .setFullScreenIntent(fullScreenIntent, true)
            .build()
    }

    companion object { const val CHANNEL_ID = "ringing_alarm" }
}
