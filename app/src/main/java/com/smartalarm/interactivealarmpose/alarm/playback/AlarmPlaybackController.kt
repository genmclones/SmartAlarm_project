package com.smartalarm.interactivealarmpose.alarm.playback

interface AlarmPlaybackController {
    fun start(ringtoneUri: String? = null)
    fun stop()
}
