package com.haxnstuff.redmagicruler.calibration

import android.app.Activity
import android.os.Build
import android.util.DisplayMetrics
import com.haxnstuff.redmagicruler.model.CalibrationSource
import com.haxnstuff.redmagicruler.model.CustomSizeUnit
import com.haxnstuff.redmagicruler.model.DisplayCalibration
import com.haxnstuff.redmagicruler.model.ParsedPhoneSize
import com.haxnstuff.redmagicruler.model.PhonePreset
import kotlin.math.hypot

data class ScreenMetrics(
    val widthPx: Int,
    val heightPx: Int,
    val systemXdpi: Float,
    val systemYdpi: Float
)

object DisplayCalibrationEngine {
    const val DEVICE_NAME = "Redmagic 11 Pro"
    const val MODEL_CODE = "NX809J"
    const val DISPLAY_PANEL = "6.85\" BOE X10 AMOLED"
    const val DIAGONAL_INCHES = 6.85
    const val NATIVE_WIDTH_PX = 1216
    const val NATIVE_HEIGHT_PX = 2688
    const val BODY_HEIGHT_MM = 163.82
    const val BOTTOM_BEZEL_MM = 2.65
    const val TOP_MARGIN_MM = 6.0
    const val MM_PER_INCH = 25.4
    const val ISO_CARD_SHORT_EDGE_MM = 53.98
    const val ISO_CARD_LONG_EDGE_MM = 85.60
    const val MIN_SCALE_FACTOR = 0.95f
    const val MAX_SCALE_FACTOR = 1.05f

    fun readScreenMetrics(activity: Activity): ScreenMetrics {
        val displayMetrics = activity.resources.displayMetrics
        val (widthPx, heightPx) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = activity.windowManager.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val realMetrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay.getRealMetrics(realMetrics)
            realMetrics.widthPixels to realMetrics.heightPixels
        }

        return ScreenMetrics(
            widthPx = widthPx.coerceAtLeast(1),
            heightPx = heightPx.coerceAtLeast(1),
            systemXdpi = displayMetrics.xdpi,
            systemYdpi = displayMetrics.ydpi
        )
    }

    fun presetActiveSizeMm(preset: PhonePreset): Pair<Double, Double> {
        val ppi = hypot(preset.nativeWidthPx.toDouble(), preset.nativeHeightPx.toDouble()) /
            preset.diagonalInches
        val pxPerMm = ppi / MM_PER_INCH
        return (preset.nativeWidthPx / pxPerMm) to (preset.nativeHeightPx / pxPerMm)
    }

    fun parseCustomPhoneSize(raw: String): ParsedPhoneSize? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val patterns = listOf(
            Regex("""^(\d+(?:\.\d+)?)\s*[*xX/,_\-]\s*(\d+(?:\.\d+)?)$"""),
            Regex("""^(\d+(?:\.\d+)?)\s+(\d+(?:\.\d+)?)$"""),
            Regex("""^(\d+(?:\.\d+)?)(?:\s+\.\s*|\s*\.\s+)(\d+(?:\.\d+)?)$"""),
            Regex("""^(\d+\.\d+)\.(\d+\.\d+)$"""),
            Regex("""^(\d+)\.(\d+)$""")
        )

        val match = patterns.firstNotNullOfOrNull { it.matchEntire(trimmed) } ?: return null
        val first = match.groupValues[1].toDoubleOrNull() ?: return null
        val second = match.groupValues[2].toDoubleOrNull() ?: return null
        if (first <= 0.0 || second <= 0.0) return null

        return ParsedPhoneSize(
            shortSide = minOf(first, second),
            longSide = maxOf(first, second)
        )
    }

    fun customSizeToMm(parsed: ParsedPhoneSize, unit: CustomSizeUnit): Pair<Double, Double>? {
        val multiplier = when (unit) {
            CustomSizeUnit.MM -> 1.0
            CustomSizeUnit.INCHES -> MM_PER_INCH
        }
        val shortMm = parsed.shortSide * multiplier
        val longMm = parsed.longSide * multiplier
        if (shortMm !in 20.0..350.0 || longMm !in 30.0..500.0) return null
        return shortMm to longMm
    }

    fun computeCalibration(
        widthPx: Int,
        heightPx: Int,
        systemXdpi: Float,
        systemYdpi: Float,
        source: CalibrationSource = CalibrationSource.REDMAGIC_11_PRO,
        scaleFactor: Float = 1.0f,
        phonePreset: PhonePreset = PhonePreset.REDMAGIC,
        customWidthMm: Double? = null,
        customHeightMm: Double? = null
    ): DisplayCalibration {
        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)

        val basePpi = when (source) {
            CalibrationSource.ANDROID_SYSTEM_DPI -> {
                if (systemYdpi > 10f) {
                    systemYdpi.toDouble()
                } else {
                    hypot(safeWidth.toDouble(), safeHeight.toDouble()) / DIAGONAL_INCHES
                }
            }

            CalibrationSource.REDMAGIC_11_PRO -> {
                val targetHeightMm = if (
                    phonePreset == PhonePreset.CUSTOM &&
                    customHeightMm != null &&
                    customHeightMm > 10.0
                ) {
                    maxOf(customWidthMm ?: customHeightMm, customHeightMm)
                } else {
                    val effectivePreset = if (phonePreset == PhonePreset.CUSTOM) {
                        PhonePreset.REDMAGIC
                    } else {
                        phonePreset
                    }
                    presetActiveSizeMm(effectivePreset).second
                }
                val basePxPerMm = safeHeight.toDouble() / targetHeightMm
                basePxPerMm * MM_PER_INCH
            }
        }

        val clampedScale = scaleFactor.coerceIn(MIN_SCALE_FACTOR, MAX_SCALE_FACTOR)
        val effectivePpi = basePpi * clampedScale.toDouble()
        val pxPerInch = effectivePpi
        val pxPerMm = effectivePpi / MM_PER_INCH

        return DisplayCalibration(
            source = source,
            widthPx = safeWidth,
            heightPx = safeHeight,
            basePpi = basePpi,
            effectivePpi = effectivePpi,
            pxPerInch = pxPerInch,
            pxPerMm = pxPerMm,
            activeWidthMm = safeWidth.toDouble() / pxPerMm,
            activeHeightMm = safeHeight.toDouble() / pxPerMm,
            scaleFactor = clampedScale
        )
    }
}
