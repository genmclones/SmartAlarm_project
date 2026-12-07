package com.smartalarm.interactivealarmpose.alarm.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log

class AndroidAlarmPlaybackController(context: Context) : AlarmPlaybackController {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private var player: MediaPlayer? = null
    private var shouldPlay = false
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> if (shouldPlay) player?.start()
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> player?.pause()
                AudioManager.AUDIOFOCUS_LOSS -> stop()
            }
        }.build()

    override fun start(ringtoneUri: String?) {
        if (player != null) return
        shouldPlay = true
        if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        val candidates = listOfNotNull(
            ringtoneUri?.let(Uri::parse),
            RingtoneManager.getActualDefaultRingtoneUri(appContext, RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
        ).distinct()
        player = candidates.firstNotNullOfOrNull { uri ->
            createPlayer(uri)?.also {
                Log.i(TAG, "Alarm audio started from ${if (ringtoneUri != null && uri.toString() == ringtoneUri) "selected ringtone" else "system fallback"}")
            }
        }
        if (player == null) stop()
    }

    private fun createPlayer(uri: Uri): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(attributes)
            setDataSource(appContext, uri)
            isLooping = true
            prepare()
            start()
        }
    }.onFailure { Log.w(TAG, "Unable to play an alarm ringtone candidate", it) }.getOrNull()

    override fun stop() {
        shouldPlay = false
        player?.runCatching { stop() }
        player?.release()
        player = null
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    private companion object { const val TAG = "AlarmPlayback" }
}
