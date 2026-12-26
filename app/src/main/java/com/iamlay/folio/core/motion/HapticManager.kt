package com.iamlay.folio.core.motion

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object HapticManager {
    private var vibrator: Vibrator? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun init(context: Context) {
        val appCtx = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val amp = amplitude.coerceIn(1, 255)
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
        }
    }

    fun cardTap() = pulse(14L, 120)
    fun cardFlip() = pulse(18L, 155)
    fun stampImpact() = pulse(34L, 240)
    fun copy() = pulse(10L, 90)
    fun printerWarmup() = pulse(16L, 110)

    fun printerStep(intensity: Float = 0.34f) {
        val amp = (intensity.coerceIn(0.1f, 1.0f) * 200f).toInt().coerceIn(24, 210)
        pulse(10L, amp)
    }

    fun printerCutter() = pulse(24L, 220)

    fun printerTear() {
        pulse(18L, 160)
        mainHandler.postDelayed({ pulse(28L, 225) }, 45L)
    }

    fun success() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val timings = longArrayOf(0L, 18L, 48L, 26L)
            val amplitudes = intArrayOf(0, 140, 0, 215)
            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }
}
