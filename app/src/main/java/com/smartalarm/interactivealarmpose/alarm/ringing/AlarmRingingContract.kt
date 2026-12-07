package com.smartalarm.interactivealarmpose.alarm.ringing

import android.content.Context
import android.content.Intent
import com.smartalarm.interactivealarmpose.alarm.service.AlarmRingingService
import com.smartalarm.interactivealarmpose.alarm.ui.AlarmRingingActivity

object AlarmRingingContract {
    const val ACTION_START = "com.smartalarm.interactivealarmpose.action.START_RINGING"
    const val ACTION_COMPLETE = "com.smartalarm.interactivealarmpose.action.COMPLETE_RINGING"
    const val ACTION_RECOVER = "com.smartalarm.interactivealarmpose.action.RECOVER_RINGING"
    private const val EXTRA_ID = "alarm_id"
    private const val EXTRA_HOUR = "alarm_hour"
    private const val EXTRA_MINUTE = "alarm_minute"
    private const val EXTRA_LABEL = "alarm_label"
    private const val EXTRA_TARGET = "alarm_target"
    private const val EXTRA_VIBRATION = "alarm_vibration"
    private const val EXTRA_SESSION_ID = "alarm_session_id"
    private const val EXTRA_RINGTONE_URI = "alarm_ringtone_uri"

    fun startIntent(context: Context, snapshot: AlarmRingingSnapshot) =
        Intent(context, AlarmRingingService::class.java).setAction(ACTION_START).putSnapshot(snapshot)

    fun completionIntent(context: Context, sessionId: String) =
        Intent(context, AlarmRingingService::class.java).setAction(ACTION_COMPLETE).putExtra(EXTRA_SESSION_ID, sessionId)

    fun recoveryIntent(context: Context) =
        Intent(context, AlarmRingingService::class.java).setAction(ACTION_RECOVER)

    fun readAlarmId(intent: Intent?) = intent?.getLongExtra(EXTRA_ID, -1L) ?: -1L

    fun readSessionId(intent: Intent?) = intent?.getStringExtra(EXTRA_SESSION_ID)

    fun activityIntent(context: Context, snapshot: AlarmRingingSnapshot) =
        Intent(context, AlarmRingingActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putSnapshot(snapshot)

    fun readSnapshot(intent: Intent?): AlarmRingingSnapshot? {
        if (intent == null) return null
        val snapshot = AlarmRingingSnapshot(
            id = intent.getLongExtra(EXTRA_ID, -1),
            hour = intent.getIntExtra(EXTRA_HOUR, -1),
            minute = intent.getIntExtra(EXTRA_MINUTE, -1),
            label = intent.getStringExtra(EXTRA_LABEL).orEmpty(),
            targetRepetitions = intent.getIntExtra(EXTRA_TARGET, -1),
            vibrationEnabled = intent.getBooleanExtra(EXTRA_VIBRATION, false),
            sessionId = intent.getStringExtra(EXTRA_SESSION_ID).orEmpty(),
            ringtoneUri = intent.getStringExtra(EXTRA_RINGTONE_URI),
        )
        return snapshot.takeIf(AlarmRingingSnapshot::isValid)
    }

    fun notificationId(id: Long): Int = stableId(id, 30_000)
    fun contentRequestCode(id: Long): Int = stableId(id, 40_000)
    fun fullScreenRequestCode(id: Long): Int = stableId(id, 50_000)

    private fun stableId(id: Long, offset: Int) = ((id xor (id ushr 32)).toInt() and 0x0FFFFFFF) + offset

    private fun Intent.putSnapshot(snapshot: AlarmRingingSnapshot) = apply {
        putExtra(EXTRA_ID, snapshot.id)
        putExtra(EXTRA_HOUR, snapshot.hour)
        putExtra(EXTRA_MINUTE, snapshot.minute)
        putExtra(EXTRA_LABEL, snapshot.label)
        putExtra(EXTRA_TARGET, snapshot.targetRepetitions)
        putExtra(EXTRA_VIBRATION, snapshot.vibrationEnabled)
        putExtra(EXTRA_SESSION_ID, snapshot.sessionId)
        putExtra(EXTRA_RINGTONE_URI, snapshot.ringtoneUri)
    }
}
