package io.github.vol17a17

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.VibrationAttributes
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Android 17 system-style haptics for the volume UI. These use the platform
 * Vibrator + predefined VibrationEffect constants directly (not the app's
 * "触感反馈" preference and not View.performHapticFeedback, which is gated by
 * the system haptic setting).
 */
object A17Haptics {
    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private fun vibrate(context: Context, predefinedEffect: Int) {
        try {
            val v = vibrator(context) ?: return
            if (v.hasVibrator()) {
                val effect = VibrationEffect.createPredefined(predefinedEffect)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // USAGE_ACCESSIBILITY is the only public usage AOSP allows
                    // when Settings.System.VIBRATE_ON is off; USAGE_TOUCH would
                    // respect the user's vibration/haptic switch.
                    v.vibrate(
                        effect,
                        VibrationAttributes.createForUsage(
                            VibrationAttributes.USAGE_ACCESSIBILITY
                        ),
                    )
                } else {
                    v.vibrate(effect)
                }
            }
        } catch (_: Throwable) {
        }
    }

    /** Back-gesture haptic: the strongest of the required set. */
    fun back(context: Context) {
        vibrate(context, VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    /** Deactivation tick when a back gesture falls below the threshold. */
    fun backCancel(context: Context) {
        vibrate(context, VibrationEffect.EFFECT_TICK)
    }

    /**
     * Ringer mode switch: NORMAL silent, SILENT low, VIBRATE high.
     * These are intentionally smaller than [back].
     */
    fun ringerMode(context: Context, mode: Int) {
        when (mode) {
            AudioManager.RINGER_MODE_SILENT ->
                vibrate(context, VibrationEffect.EFFECT_CLICK)
            AudioManager.RINGER_MODE_VIBRATE ->
                vibrate(context, VibrationEffect.EFFECT_DOUBLE_CLICK)
            // RINGER_MODE_NORMAL: no vibration.
        }
    }
}
