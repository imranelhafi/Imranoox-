package com.example.engine

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticManager(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun lightClick() {
        pulse(22L, 90)
    }

    fun gearShiftClean() {
        pulse(38L, 140)
    }

    fun gearGrind() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 35, 25, 45, 25, 55),
                        intArrayOf(0, 220, 0, 240, 0, 200),
                        -1,
                    ),
                )
            } catch (_: Throwable) {
            }
        } else {
            pulse(140L, 200)
        }
    }

    fun stallJolt() {
        pulse(180L, 255)
    }

    fun bump() {
        pulse(130L, 230)
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }
}
