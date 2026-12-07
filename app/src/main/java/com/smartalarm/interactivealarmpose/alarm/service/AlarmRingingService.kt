package com.smartalarm.interactivealarmpose.alarm.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingContract
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmCompletionDecision
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingDecision
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingStartResolver
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmTaskRemovalRecovery
import com.smartalarm.interactivealarmpose.alarm.ringing.StartDecision

class AlarmRingingService : Service() {
    private val applicationDependencies get() = application as SmartAlarmApplication

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AlarmRingingContract.ACTION_COMPLETE -> completeRinging(intent)
            AlarmRingingContract.ACTION_START -> startRinging(AlarmRingingContract.readSnapshot(intent))
            AlarmRingingContract.ACTION_RECOVER -> startRinging(null)
            else -> startRinging(null)
        }
        return START_REDELIVER_INTENT
    }

    private fun startRinging(incoming: com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot?) {
        val dependencies = applicationDependencies
        val session = AlarmRingingStartResolver.resolve(incoming, dependencies.alarmRingingSessionStore.load())
            ?: run { stopSelf(); return }
        val snapshot = session.snapshot
        dependencies.alarmServiceRecoveryScheduler.cancel()
        when (AlarmRingingDecision.decide(dependencies.alarmRingingStateHolder.state.value?.sessionId, snapshot.sessionId)) {
            StartDecision.IgnoreDuplicate -> {
                startForegroundCompat(snapshot.id, dependencies.alarmRingingNotificationFactory.build(snapshot))
                dependencies.alarmPlaybackController.start(snapshot.ringtoneUri)
                return
            }
            StartDecision.ReplaceActive -> releaseResources()
            StartDecision.Start -> Unit
        }
        dependencies.alarmRingingSessionStore.save(session)
        dependencies.alarmRingingStateHolder.set(snapshot)
        startForegroundCompat(snapshot.id, dependencies.alarmRingingNotificationFactory.build(snapshot))
        dependencies.alarmPlaybackController.start(snapshot.ringtoneUri)
        if (snapshot.vibrationEnabled) dependencies.alarmVibrationController.start()
        Log.i(TAG, "Alarm ringing started: id=${snapshot.id}, session=${snapshot.sessionId}, customRingtone=${snapshot.ringtoneUri != null}")
    }

    private fun startForegroundCompat(alarmId: Long, notification: android.app.Notification) {
        val id = AlarmRingingContract.notificationId(alarmId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(id, notification)
    }

    private fun completeRinging(intent: Intent) {
        val activeSessionId = applicationDependencies.alarmRingingSessionStore.load()?.snapshot?.sessionId
        val completedSessionId = AlarmRingingContract.readSessionId(intent)
        if (!AlarmCompletionDecision.accept(activeSessionId, completedSessionId)) {
            Log.w(TAG, "Rejected alarm completion for a non-active session")
            return
        }
        releaseResources()
        applicationDependencies.alarmRingingSessionStore.clear()
        applicationDependencies.alarmServiceRecoveryScheduler.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseResources() {
        applicationDependencies.alarmPlaybackController.stop()
        applicationDependencies.alarmVibrationController.stop()
        applicationDependencies.alarmRingingStateHolder.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (AlarmTaskRemovalRecovery.shouldRestart(applicationDependencies.alarmRingingSessionStore.load())) {
            applicationDependencies.alarmServiceRecoveryScheduler.schedule()
            Log.i(TAG, "Alarm recovery scheduled after task removal")
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object { private const val TAG = "AlarmRingingService" }
}
