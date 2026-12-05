package com.haxnstuff.redmagicruler.calibration

import android.app.Activity
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import com.haxnstuff.redmagicruler.model.CalibrationSource
import com.haxnstuff.redmagicruler.model.DetectedScreenSize
import com.haxnstuff.redmagicruler.model.DisplayCalibration
import com.haxnstuff.redmagicruler.model.ParsedPixelSize
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.ScreenDetectionSource
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToLong

data class ScreenMetrics(
    val widthPx: Int,
    val heightPx: Int,
    val systemXdpi: Float,
    val systemYdpi: Float,
    val densityDpi: Int = 0,
    val physicalWidthPx: Int = widthPx,
    val physicalHeightPx: Int = heightPx,
    val maxSupportedWidthPx: Int = widthPx,
    val maxSupportedHeightPx: Int = heightPx,
    val buildModel: String = "",
    val buildDevice: String = "",
    val buildManufacturer: String = ""
)

private data class KnownDeviceSpec(
    val exactModels: Set<String> = emptySet(),
    val modelPrefixes: List<String> = emptyList(),
    val label: String,
    val nativeWidthPx: Int,
    val nativeHeightPx: Int,
    val diagonalInches: Double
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

    private val knownDeviceSpecs = listOf(
        // Redmagic 8 / 9 / 10 / 11 Pro
        KnownDeviceSpec(setOf("NX729J"), listOf("NX729J"), "Redmagic 8 Pro", 1116, 2480, 6.80),
        KnownDeviceSpec(setOf("NX769J"), listOf("NX769J"), "Redmagic 9 Pro", 1116, 2480, 6.80),
        KnownDeviceSpec(setOf("NX789J"), listOf("NX789J"), "Redmagic 10 Pro", 1216, 2688, 6.85),
        KnownDeviceSpec(setOf("NX809J"), listOf("NX809J"), "Redmagic 11 Pro", 1216, 2688, 6.85),
        // Google Pixel 7 - 11 (exact model names so "Pixel 9" never collides with "Pixel 9 Pro" / "XL")
        KnownDeviceSpec(exactModels = setOf("Pixel 7"), label = "Pixel 7", nativeWidthPx = 1080, nativeHeightPx = 2400, diagonalInches = 6.30),
        KnownDeviceSpec(exactModels = setOf("Pixel 7 Pro"), label = "Pixel 7 Pro", nativeWidthPx = 1440, nativeHeightPx = 3120, diagonalInches = 6.70),
        KnownDeviceSpec(exactModels = setOf("Pixel 8"), label = "Pixel 8", nativeWidthPx = 1080, nativeHeightPx = 2400, diagonalInches = 6.20),
        KnownDeviceSpec(exactModels = setOf("Pixel 8 Pro"), label = "Pixel 8 Pro", nativeWidthPx = 1344, nativeHeightPx = 2992, diagonalInches = 6.70),
        KnownDeviceSpec(exactModels = setOf("Pixel 9"), label = "Pixel 9", nativeWidthPx = 1080, nativeHeightPx = 2424, diagonalInches = 6.30),
        KnownDeviceSpec(exactModels = setOf("Pixel 9 Pro"), label = "Pixel 9 Pro", nativeWidthPx = 1280, nativeHeightPx = 2856, diagonalInches = 6.30),
        KnownDeviceSpec(exactModels = setOf("Pixel 9 Pro XL"), label = "Pixel 9 Pro XL", nativeWidthPx = 1344, nativeHeightPx = 2992, diagonalInches = 6.80),
        KnownDeviceSpec(exactModels = setOf("Pixel 10"), label = "Pixel 10", nativeWidthPx = 1080, nativeHeightPx = 2424, diagonalInches = 6.30),
        KnownDeviceSpec(exactModels = setOf("Pixel 10 Pro"), label = "Pixel 10 Pro", nativeWidthPx = 1280, nativeHeightPx = 2856, diagonalInches = 6.30),
        KnownDeviceSpec(exactModels = setOf("Pixel 10 Pro XL"), label = "Pixel 10 Pro XL", nativeWidthPx = 1344, nativeHeightPx = 2992, diagonalInches = 6.80),
        KnownDeviceSpec(exactModels = setOf("Pixel 11 Pro XL"), label = "Pixel 11 Pro XL", nativeWidthPx = 1344, nativeHeightPx = 2992, diagonalInches = 6.80),
        // Samsung Galaxy S23 - S26
        KnownDeviceSpec(modelPrefixes = listOf("SM-S918"), label = "Galaxy S23 Ultra", nativeWidthPx = 1440, nativeHeightPx = 3088, diagonalInches = 6.80),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S921"), label = "Galaxy S24", nativeWidthPx = 1080, nativeHeightPx = 2340, diagonalInches = 6.20),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S926"), label = "Galaxy S24+", nativeWidthPx = 1440, nativeHeightPx = 3120, diagonalInches = 6.70),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S928"), label = "Galaxy S24 Ultra", nativeWidthPx = 1440, nativeHeightPx = 3120, diagonalInches = 6.80),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S931"), label = "Galaxy S25", nativeWidthPx = 1080, nativeHeightPx = 2340, diagonalInches = 6.20),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S936"), label = "Galaxy S25+", nativeWidthPx = 1440, nativeHeightPx = 3120, diagonalInches = 6.70),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S938"), label = "Galaxy S25 Ultra", nativeWidthPx = 1440, nativeHeightPx = 3120, diagonalInches = 6.90),
        KnownDeviceSpec(modelPrefixes = listOf("SM-S948"), label = "Galaxy S26 Ultra", nativeWidthPx = 1440, nativeHeightPx = 3120, diagonalInches = 6.90),
        // Samsung Galaxy Z Fold 5 / 6 cover and inner displays
        KnownDeviceSpec(modelPrefixes = listOf("SM-F946"), label = "Galaxy Z Fold 5 (Cover)", nativeWidthPx = 904, nativeHeightPx = 2316, diagonalInches = 6.20),
        KnownDeviceSpec(modelPrefixes = listOf("SM-F946"), label = "Galaxy Z Fold 5 (Main)", nativeWidthPx = 1812, nativeHeightPx = 2176, diagonalInches = 7.60),
        KnownDeviceSpec(modelPrefixes = listOf("SM-F956"), label = "Galaxy Z Fold 6 (Cover)", nativeWidthPx = 968, nativeHeightPx = 2376, diagonalInches = 6.30),
        KnownDeviceSpec(modelPrefixes = listOf("SM-F956"), label = "Galaxy Z Fold 6 (Main)", nativeWidthPx = 1856, nativeHeightPx = 2160, diagonalInches = 7.60),
        // OnePlus 12 / 13
        KnownDeviceSpec(modelPrefixes = listOf("CPH2581", "CPH2583", "PJD110"), label = "OnePlus 12", nativeWidthPx = 1440, nativeHeightPx = 3168, diagonalInches = 6.82),
        KnownDeviceSpec(modelPrefixes = listOf("CPH2653", "CPH2655", "PJZ110"), label = "OnePlus 13", nativeWidthPx = 1440, nativeHeightPx = 3168, diagonalInches = 6.82)
    )

    fun readScreenMetrics(activity: Activity): ScreenMetrics {
        val resMetrics = activity.resources.displayMetrics
        @Suppress("DEPRECATION")
        val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display ?: activity.windowManager.defaultDisplay
        } else {
            activity.windowManager.defaultDisplay
        }

        val realMetrics = DisplayMetrics()
        if (activeDisplay != null) {
            @Suppress("DEPRECATION")
            activeDisplay.getRealMetrics(realMetrics)
        } else {
            realMetrics.setTo(resMetrics)
        }

        val (widthPx, heightPx) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = activity.windowManager.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            realMetrics.widthPixels to realMetrics.heightPixels
        }

        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)

        // Align xdpi/ydpi orientation if realMetrics orientation ever disagrees with bounds
        val boundsLandscape = safeWidth > safeHeight
        val realLandscape = realMetrics.widthPixels > realMetrics.heightPixels
        val xdpi = if (boundsLandscape != realLandscape) realMetrics.ydpi else realMetrics.xdpi
        val ydpi = if (boundsLandscape != realLandscape) realMetrics.xdpi else realMetrics.ydpi
        val densityDpi = if (realMetrics.densityDpi > 0) realMetrics.densityDpi else resMetrics.densityDpi

        val currentMode = activeDisplay?.mode
        val physW = currentMode?.physicalWidth ?: safeWidth
        val physH = currentMode?.physicalHeight ?: safeHeight
        val bestSupported = activeDisplay?.supportedModes?.maxByOrNull {
            it.physicalWidth.toLong() * it.physicalHeight.toLong()
        }
        val maxSuppW = bestSupported?.physicalWidth ?: physW
        val maxSuppH = bestSupported?.physicalHeight ?: physH

        return ScreenMetrics(
            widthPx = safeWidth,
            heightPx = safeHeight,
            systemXdpi = xdpi,
            systemYdpi = ydpi,
            densityDpi = densityDpi,
            physicalWidthPx = physW.coerceAtLeast(1),
            physicalHeightPx = physH.coerceAtLeast(1),
            maxSupportedWidthPx = maxSuppW.coerceAtLeast(1),
            maxSupportedHeightPx = maxSuppH.coerceAtLeast(1),
            buildModel = Build.MODEL ?: "",
            buildDevice = Build.DEVICE ?: "",
            buildManufacturer = Build.MANUFACTURER ?: ""
        )
    }

    fun detectScreenSize(metrics: ScreenMetrics): DetectedScreenSize {
        val rawW = metrics.widthPx.coerceAtLeast(1)
        val rawH = metrics.heightPx.coerceAtLeast(1)
        val shortPx = minOf(rawW, rawH)
        val longPx = maxOf(rawW, rawH)
        val currentAspect = longPx.toDouble() / shortPx.toDouble()

        val model = metrics.buildModel.trim().uppercase(Locale.US)
        if (model.isNotEmpty()) {
            var matchedSpecs = knownDeviceSpecs.filter { spec ->
                spec.exactModels.any { it.equals(model, ignoreCase = true) } &&
                    isAspectMatch(currentAspect, spec)
            }
            if (matchedSpecs.isEmpty()) {
                var bestPrefixLen = -1
                val prefixMatches = mutableListOf<KnownDeviceSpec>()
                for (spec in knownDeviceSpecs) {
                    for (prefix in spec.modelPrefixes) {
                        val upperPrefix = prefix.uppercase(Locale.US)
                        if (model.startsWith(upperPrefix) && isAspectMatch(currentAspect, spec)) {
                            if (upperPrefix.length > bestPrefixLen) {
                                bestPrefixLen = upperPrefix.length
                                prefixMatches.clear()
                                prefixMatches.add(spec)
                            } else if (upperPrefix.length == bestPrefixLen) {
                                prefixMatches.add(spec)
                            }
                        }
                    }
                }
                matchedSpecs = prefixMatches
            }
            val matched = matchedSpecs.firstOrNull()
            if (matched != null) {
                return DetectedScreenSize(
                    widthPx = matched.nativeWidthPx.coerceIn(MIN_CUSTOM_WIDTH_PX, MAX_CUSTOM_WIDTH_PX),
                    heightPx = matched.nativeHeightPx.coerceIn(MIN_CUSTOM_HEIGHT_PX, MAX_CUSTOM_HEIGHT_PX),
                    diagonalInches = round2Decimals(
                        matched.diagonalInches.coerceIn(MIN_CUSTOM_DIAGONAL_INCHES, MAX_CUSTOM_DIAGONAL_INCHES)
                    ),
                    source = ScreenDetectionSource.DEVICE_SPEC,
                    deviceLabel = matched.label
                )
            }
        }

        // Tier 2: Physical HAL xdpi / ydpi validated against range & densityDpi
        val xdpi = metrics.systemXdpi.toDouble()
        val ydpi = metrics.systemYdpi.toDouble()
        val hasDensity = metrics.densityDpi in 70..1000
        val densityDouble = metrics.densityDpi.toDouble()

        fun isAxisValid(dpi: Double): Boolean {
            if (!dpi.isFinite() || dpi !in 70.0..1000.0) return false
            if (hasDensity) {
                val ratio = dpi / densityDouble
                if (ratio !in 0.55..1.80) return false
            }
            return true
        }

        val xOk = isAxisValid(xdpi)
        val yOk = isAxisValid(ydpi)
        val rawDiag: Double? = when {
            xOk && yOk && (maxOf(xdpi, ydpi) / minOf(xdpi, ydpi) <= 1.15) -> {
                hypot(rawW.toDouble() / xdpi, rawH.toDouble() / ydpi)
            }
            xOk && !yOk -> hypot(rawW.toDouble(), rawH.toDouble()) / xdpi
            yOk && !xOk -> hypot(rawW.toDouble(), rawH.toDouble()) / ydpi
            xOk && yOk -> {
                val chosenAxis = if (hasDensity) {
                    if (abs(xdpi - densityDouble) <= abs(ydpi - densityDouble)) xdpi else ydpi
                } else {
                    (xdpi + ydpi) / 2.0
                }
                hypot(rawW.toDouble(), rawH.toDouble()) / chosenAxis
            }
            else -> null
        }

        if (rawDiag != null &&
            rawDiag.isFinite() &&
            rawDiag in MIN_CUSTOM_DIAGONAL_INCHES..MAX_CUSTOM_DIAGONAL_INCHES
        ) {
            return DetectedScreenSize(
                widthPx = shortPx.coerceIn(MIN_CUSTOM_WIDTH_PX, MAX_CUSTOM_WIDTH_PX),
                heightPx = longPx.coerceIn(MIN_CUSTOM_HEIGHT_PX, MAX_CUSTOM_HEIGHT_PX),
                diagonalInches = round2Decimals(rawDiag),
                source = ScreenDetectionSource.HARDWARE_DPI
            )
        }

        // Tier 3: Density bucket fallback
        val fallbackDiag = if (hasDensity) {
            (hypot(rawW.toDouble(), rawH.toDouble()) / densityDouble)
                .coerceIn(MIN_CUSTOM_DIAGONAL_INCHES, MAX_CUSTOM_DIAGONAL_INCHES)
        } else {
            DIAGONAL_INCHES
        }

        return DetectedScreenSize(
            widthPx = shortPx.coerceIn(MIN_CUSTOM_WIDTH_PX, MAX_CUSTOM_WIDTH_PX),
            heightPx = longPx.coerceIn(MIN_CUSTOM_HEIGHT_PX, MAX_CUSTOM_HEIGHT_PX),
            diagonalInches = round2Decimals(fallbackDiag),
            source = ScreenDetectionSource.DENSITY_FALLBACK
        )
    }

    private fun isAspectMatch(currentAspect: Double, spec: KnownDeviceSpec): Boolean {
        val specAspect = spec.nativeHeightPx.toDouble() / spec.nativeWidthPx.toDouble()
        return abs(currentAspect - specAspect) / specAspect <= 0.03
    }

    private fun round2Decimals(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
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
