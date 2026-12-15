package com.example.game.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticManager(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    var enabled: Boolean = true

    fun pulseHeartbeat(intensity: Float) {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
        val amp = (65 + (intensity * 165).toInt()).coerceIn(30, 230)
        vibrateMs(45L, amp)
    }

    fun impactScare() {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
        vibrateMs(180L, 245)
    }

    fun thunderRumble() {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
        vibrateMs(120L, 150)
    }

    fun clickLight() {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
        vibrateMs(22L, 70)
    }

    private fun vibrateMs(ms: Long, amplitude: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }
}
