package com.haxnstuff.redmagicruler.model

enum class UnitSystem {
    METRIC,
    IMPERIAL
}

enum class ThemeMode {
    DARK,
    AMOLED,
    LIGHT,
    CUSTOM
}

enum class RulerEdge {
    LEFT,
    RIGHT,
    BOTH
}

enum class OriginMode {
    TOP_MARGIN,
    TOP_FLUSH,
    BOTTOM_TABLETOP
}

enum class CalibrationSource {
    REDMAGIC_11_PRO,
    ANDROID_SYSTEM_DPI
}

enum class MeasureMode {
    SINGLE_ZERO,
    TWO_POINT
}

enum class ZoomDetailTier {
    COARSE,
    STANDARD,
    FINE
}

enum class TickLevel {
    MAJOR,
    HALF,
    QUARTER,
    MINOR,
    ULTRA_FINE,
    MICRO
}

enum class TwoFingerGestureMode {
    UNDECIDED,
    PAN_BOTH_LINES,
    ZOOM
}

enum class MarkingHaptic {
    NONE,
    HALF,
    FULL
}

data class BubbleLevelReading(
    val tiltDegrees: Float = 0f,
    val bubbleNormalized: Float = 0f,
    val isLevel: Boolean = true,
    val isVerticalPlumb: Boolean = false
)

enum class PanelCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

enum class PanelDockSide {
    LEFT,
    RIGHT
}

data class PanelDockCandidate(
    val side: PanelDockSide,
    val x: Float,
    val y: Float
)

data class PanelPosition(
    val snappedCorner: PanelCorner? = PanelCorner.BOTTOM_RIGHT,
    val xFraction: Float = 1f,
    val yFraction: Float = 1f,
    val dockedSide: PanelDockSide? = null
) {
    companion object {
        fun fromCorner(corner: PanelCorner): PanelPosition = when (corner) {
            PanelCorner.TOP_LEFT -> PanelPosition(corner, 0f, 0f, null)
            PanelCorner.TOP_RIGHT -> PanelPosition(corner, 1f, 0f, null)
            PanelCorner.BOTTOM_LEFT -> PanelPosition(corner, 0f, 1f, null)
            PanelCorner.BOTTOM_RIGHT -> PanelPosition(corner, 1f, 1f, null)
        }

        fun docked(
            side: PanelDockSide,
            fallbackCorner: PanelCorner? = null,
            xFraction: Float = if (side == PanelDockSide.LEFT) 0f else 1f,
            yFraction: Float = 1f
        ): PanelPosition = PanelPosition(
            snappedCorner = fallbackCorner,
            xFraction = xFraction,
            yFraction = yFraction,
            dockedSide = side
        )
    }
}

enum class PhonePreset(
    val displayName: String,
    val modelSummary: String,
    val diagonalInches: Double,
    val nativeWidthPx: Int,
    val nativeHeightPx: Int
) {
    APPLE("Apple", "iPhone 18 Pro Max · 6.9\"", 6.86, 1320, 2868),
    PIXEL("Pixel", "Pixel 11 Pro XL · 6.8\"", 6.80, 1344, 2992),
    REDMAGIC("Redmagic", "Redmagic 12 / 11 Pro · 6.85\"", 6.85, 1216, 2688),
    GALAXY("Galaxy", "Galaxy S26 Ultra · 6.9\"", 6.90, 1440, 3120),
    CUSTOM("Custom", "Custom screen size", 6.85, 1216, 2688)
}

data class ParsedPixelSize(
    val widthPx: Int,
    val heightPx: Int
)

enum class ScreenDetectionSource {
    DEVICE_SPEC,
    HARDWARE_DPI,
    DENSITY_FALLBACK
}

data class DetectedScreenSize(
    val widthPx: Int,
    val heightPx: Int,
    val diagonalInches: Double,
    val source: ScreenDetectionSource,
    val deviceLabel: String? = null
)

data class RulerSettings(
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val rulerEdge: RulerEdge = RulerEdge.LEFT,
    val originMode: OriginMode = OriginMode.TOP_MARGIN,
    val calibrationSource: CalibrationSource = CalibrationSource.REDMAGIC_11_PRO,
    val calibrationScaleFactor: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val showSecondaryUnits: Boolean = false,
    val showZoomDetails: Boolean = false,
    val showScaleBadge: Boolean = false,
    val showZoomControls: Boolean = false,
    val showGridLines: Boolean = false,
    val showBubbleLevel: Boolean = false,
    val holdForDetailsEnabled: Boolean = true,
    val distancePanelPosition: PanelPosition = PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
    val zoomPanelPosition: PanelPosition = PanelPosition.docked(
        side = PanelDockSide.LEFT,
        fallbackCorner = PanelCorner.BOTTOM_LEFT
    ),
    val phonePreset: PhonePreset = PhonePreset.REDMAGIC,
    val customPhoneSizeInput: String = "",
    val customPhoneDiagonalInput: String = "",
    val customPhoneWidthPx: Int = 1216,
    val customPhoneHeightPx: Int = 2688,
    val customPhoneDiagonalInches: Double = 6.85,
    val customThemeBgArgb: Long = 0xFF000000L,
    val customThemeAccentArgb: Long = 0xFF00E5FFL,
    val customThemeTickArgb: Long = 0xFFF4F6FAL
)

data class DisplayCalibration(
    val source: CalibrationSource,
    val widthPx: Int,
    val heightPx: Int,
    val basePpi: Double,
    val effectivePpi: Double,
    val pxPerInch: Double,
    val pxPerMm: Double,
    val activeWidthMm: Double,
    val activeHeightMm: Double,
    val scaleFactor: Float
)

data class TickMark(
    val positionPx: Float,
    val valueMm: Double,
    val level: TickLevel,
    val label: String? = null
)

data class LoupeTick(
    val offsetPx: Float,
    val valueInUnit: Double,
    val level: TickLevel,
    val label: String? = null
)
