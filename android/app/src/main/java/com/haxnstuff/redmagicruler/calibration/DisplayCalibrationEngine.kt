package com.haxnstuff.redmagicruler.calibration

import android.app.Activity
import android.os.Build
import android.util.DisplayMetrics
import com.haxnstuff.redmagicruler.model.CalibrationSource
import com.haxnstuff.redmagicruler.model.DisplayCalibration
import com.haxnstuff.redmagicruler.model.ParsedPixelSize
import com.haxnstuff.redmagicruler.model.PhonePreset
import java.util.Locale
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
    const val MIN_CUSTOM_WIDTH_PX = 200
    const val MAX_CUSTOM_WIDTH_PX = 6000
    const val MIN_CUSTOM_HEIGHT_PX = 300
    const val MAX_CUSTOM_HEIGHT_PX = 10000
    const val MIN_CUSTOM_DIAGONAL_INCHES = 2.0
    const val MAX_CUSTOM_DIAGONAL_INCHES = 20.0

    private val customPixelSizeRegex = Regex(
        """^(\d+)\s*(?:px)?\s*(?:[*xX×/,_.-]|\s)\s*(\d+)\s*(?:px)?$""",
        RegexOption.IGNORE_CASE
    )
    private val customDiagonalRegex = Regex(
        """^(\d+(?:\.\d+)?)\s*(?:"|″|''|in|inch|inches)?$""",
        RegexOption.IGNORE_CASE
    )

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

    fun ppiFor(widthPx: Int, heightPx: Int, diagonalInches: Double): Double {
        return hypot(widthPx.toDouble(), heightPx.toDouble()) / diagonalInches
    }

    fun activeSizeMm(widthPx: Int, heightPx: Int, diagonalInches: Double): Pair<Double, Double> {
        val shortPx = minOf(widthPx, heightPx).toDouble()
        val longPx = maxOf(widthPx, heightPx).toDouble()
        val ppi = hypot(shortPx, longPx) / diagonalInches
        val pxPerMm = ppi / MM_PER_INCH
        return (shortPx / pxPerMm) to (longPx / pxPerMm)
    }

    fun formatDiagonalInches(diagonalInches: Double): String {
        return String.format(Locale.US, "%.2f", diagonalInches)
            .trimEnd('0')
            .trimEnd('.')
    }

    fun presetActiveSizeMm(preset: PhonePreset): Pair<Double, Double> {
        return activeSizeMm(preset.nativeWidthPx, preset.nativeHeightPx, preset.diagonalInches)
    }

    fun parseCustomPixelSize(raw: String): ParsedPixelSize? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val match = customPixelSizeRegex.matchEntire(trimmed) ?: return null
        val first = match.groupValues[1].toIntOrNull() ?: return null
        val second = match.groupValues[2].toIntOrNull() ?: return null
        val shortPx = minOf(first, second)
        val longPx = maxOf(first, second)
        if (shortPx !in MIN_CUSTOM_WIDTH_PX..MAX_CUSTOM_WIDTH_PX ||
            longPx !in MIN_CUSTOM_HEIGHT_PX..MAX_CUSTOM_HEIGHT_PX
        ) {
            return null
        }
        return ParsedPixelSize(widthPx = shortPx, heightPx = longPx)
    }

    fun parseCustomDiagonalInches(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val match = customDiagonalRegex.matchEntire(trimmed) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        if (value !in MIN_CUSTOM_DIAGONAL_INCHES..MAX_CUSTOM_DIAGONAL_INCHES) return null
        return value
    }

    fun computeCalibration(
        widthPx: Int,
        heightPx: Int,
        systemXdpi: Float,
        systemYdpi: Float,
        source: CalibrationSource = CalibrationSource.REDMAGIC_11_PRO,
        scaleFactor: Float = 1.0f,
        phonePreset: PhonePreset = PhonePreset.REDMAGIC,
        customWidthPx: Int? = null,
        customHeightPx: Int? = null,
        customDiagonalInches: Double? = null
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
                    customWidthPx != null && customWidthPx > 0 &&
                    customHeightPx != null && customHeightPx > 0 &&
                    customDiagonalInches != null && customDiagonalInches > 0.0
                ) {
                    activeSizeMm(customWidthPx, customHeightPx, customDiagonalInches).second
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
