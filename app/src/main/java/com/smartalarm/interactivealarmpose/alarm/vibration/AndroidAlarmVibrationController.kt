package com.smartalarm.interactivealarmpose.alarm.vibration

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AndroidAlarmVibrationController(context: Context) : AlarmVibrationController {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    } else {
        @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    }

    override fun start() {
        stop()
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 300, 700, 600), 1))
    }

    override fun stop() = vibrator.cancel()
}
