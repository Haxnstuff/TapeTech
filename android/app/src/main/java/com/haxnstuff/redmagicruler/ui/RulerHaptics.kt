package com.haxnstuff.redmagicruler.ui

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.CombinedVibration
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Hardware-backed haptic dispatcher using [VibratorManager] / [Vibrator] with explicit
 * media-usage [VibrationAttributes], dual-motor [CombinedVibration], and LRA hardware
 * primitives so haptics stay crisp and reliable on Android 13-16 / Redmagic OS.
 */
class RulerHaptics(
    context: Context,
    private val view: View
) {
    private val vibratorManager: VibratorManager? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    } else {
        null
    }

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val supportsClickPrimitive: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator?.hasVibrator() == true &&
            runCatching {
                vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) == true
            }.getOrDefault(false)

    private val supportsThudPrimitive: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator?.hasVibrator() == true &&
            runCatching {
                vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) == true
            }.getOrDefault(false)

    private var lastTickElapsedMs: Long = 0L

    fun tick(enabled: Boolean) {
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickElapsedMs < 28L) return
        lastTickElapsedMs = now
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsClickPrimitive) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f)
                .compose()
        } else {
            oneShot(durationMs = 25L, amplitude = 210)
        }
        dispatch(effect = effect, fallbackConstant = HapticFeedbackConstants.CLOCK_TICK)
    }

    fun majorTick(enabled: Boolean) {
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickElapsedMs < 16L) return
        lastTickElapsedMs = now
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsClickPrimitive) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                .compose()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        } else {
            oneShot(durationMs = 38L, amplitude = 255)
        }
        dispatch(effect = effect, fallbackConstant = HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun click(enabled: Boolean) {
        if (!enabled) return
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsClickPrimitive) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                .compose()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        } else {
            oneShot(durationMs = 30L, amplitude = 230)
        }
        dispatch(effect = effect, fallbackConstant = HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun heavyClick(enabled: Boolean) {
        if (!enabled) return
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsThudPrimitive) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                .compose()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsClickPrimitive) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 35)
                .compose()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        } else {
            oneShot(durationMs = 55L, amplitude = 255)
        }
        dispatch(effect = effect, fallbackConstant = HapticFeedbackConstants.LONG_PRESS)
    }

    private fun oneShot(durationMs: Long, amplitude: Int): VibrationEffect {
        val resolvedAmplitude = if (vibrator?.hasAmplitudeControl() == true) {
            amplitude.coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        return VibrationEffect.createOneShot(durationMs, resolvedAmplitude)
    }

    private fun dispatch(effect: VibrationEffect, fallbackConstant: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_MEDIA)
                .build()
            val mgr = vibratorManager
            if (mgr != null && mgr.vibratorIds.isNotEmpty()) {
                val ok = runCatching {
                    mgr.vibrate(CombinedVibration.createParallel(effect), attrs)
                    true
                }.getOrDefault(false)
                if (ok) return
            }
            val vib = vibrator
            if (vib != null && vib.hasVibrator()) {
                val ok = runCatching {
                    vib.vibrate(effect, attrs)
                    true
                }.getOrDefault(false)
                if (ok) return
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = vibratorManager
            if (mgr != null && mgr.vibratorIds.isNotEmpty()) {
                val ok = runCatching {
                    mgr.vibrate(CombinedVibration.createParallel(effect))
                    true
                }.getOrDefault(false)
                if (ok) return
            }
        }

        val hwVibrator = vibrator
        if (hwVibrator != null && hwVibrator.hasVibrator()) {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val ok = runCatching {
                @Suppress("DEPRECATION")
                hwVibrator.vibrate(effect, audioAttrs)
                true
            }.getOrDefault(false)
            if (ok) return
        }

        view.performHapticFeedback(fallbackConstant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
    }
}

@Composable
fun rememberRulerHaptics(): RulerHaptics {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) {
        RulerHaptics(context = context, view = view)
    }
}
