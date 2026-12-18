package com.spintraining.ui

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

class AndroidAppHapticManager(private val context: Context) : AppHapticManager {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @RequiresPermission(Manifest.permission.VIBRATE)
    override fun perform(type: HapticType) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                when (type) {
                    HapticType.TICK -> {
                        // Micro-cran franc et net (18ms) bien perceptible
                        vib.vibrate(VibrationEffect.createOneShot(18, 160))
                    }
                    HapticType.CLICK -> {
                        vib.vibrate(VibrationEffect.createOneShot(30, 200))
                    }
                    HapticType.SUCCESS -> {
                        // Double impulsion nette
                        val timings = longArrayOf(0, 35, 60, 50)
                        val amplitudes = intArrayOf(0, 180, 0, 255)
                        vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    }
                    HapticType.WINNER -> {
                        // Célébration finale progressive
                        val timings = longArrayOf(0, 40, 50, 60, 50, 140)
                        val amplitudes = intArrayOf(0, 140, 0, 200, 0, 255)
                        vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                when (type) {
                    HapticType.TICK -> vib.vibrate(18)
                    HapticType.CLICK -> vib.vibrate(30)
                    HapticType.SUCCESS -> vib.vibrate(longArrayOf(0, 35, 60, 50), -1)
                    HapticType.WINNER -> vib.vibrate(longArrayOf(0, 40, 50, 60, 50, 140), -1)
                }
            }
        } catch (_: Exception) {
            // Sécurité matérielle
        }
    }
}

@Composable
actual fun rememberAppHapticManager(): AppHapticManager {
    val context = LocalContext.current
    return remember(context) { AndroidAppHapticManager(context) }
}