package com.smartalarm.interactivealarmpose

import android.app.Application
import com.smartalarm.interactivealarmpose.alarm.notification.AlarmNotificationManager
import com.smartalarm.interactivealarmpose.alarm.notification.AlarmRingingNotificationFactory
import com.smartalarm.interactivealarmpose.alarm.playback.AndroidAlarmPlaybackController
import com.smartalarm.interactivealarmpose.alarm.permission.FullScreenIntentPermissionManager
import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmPermissionManager
import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmScheduler
import com.smartalarm.interactivealarmpose.alarm.service.AlarmServiceRecoveryScheduler
import com.smartalarm.interactivealarmpose.alarm.scheduler.AndroidAlarmScheduler
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSessionStore
import com.smartalarm.interactivealarmpose.alarm.state.AlarmRingingStateHolder
import com.smartalarm.interactivealarmpose.alarm.vibration.AndroidAlarmVibrationController
import com.smartalarm.interactivealarmpose.data.local.AlarmDatabase
import com.smartalarm.interactivealarmpose.data.repository.AlarmRepository
import com.smartalarm.interactivealarmpose.research.ResearchRepository

class SmartAlarmApplication : Application() {
    val database: AlarmDatabase by lazy { AlarmDatabase.getInstance(this) }
    val alarmRepository: AlarmRepository by lazy { AlarmRepository(database.alarmDao()) }
    val alarmPermissionManager: AlarmPermissionManager by lazy { AlarmPermissionManager(this) }
    val alarmScheduler: AlarmScheduler by lazy { AndroidAlarmScheduler(this, alarmPermissionManager) }
    val alarmNotificationManager: AlarmNotificationManager by lazy { AlarmNotificationManager(this) }
    val alarmRingingNotificationFactory by lazy { AlarmRingingNotificationFactory(this) }
    val fullScreenIntentPermissionManager by lazy { FullScreenIntentPermissionManager(this) }
    val alarmPlaybackController by lazy { AndroidAlarmPlaybackController(this) }
    val alarmVibrationController by lazy { AndroidAlarmVibrationController(this) }
    val alarmRingingStateHolder by lazy { AlarmRingingStateHolder() }
    val alarmRingingSessionStore by lazy { AlarmRingingSessionStore(this) }
    val alarmServiceRecoveryScheduler by lazy { AlarmServiceRecoveryScheduler(this) }

    override fun onCreate() {
        super.onCreate()
        alarmNotificationManager.createChannel()
        alarmRingingNotificationFactory.createChannel()
        ResearchRepository.init(this)
    }
}

