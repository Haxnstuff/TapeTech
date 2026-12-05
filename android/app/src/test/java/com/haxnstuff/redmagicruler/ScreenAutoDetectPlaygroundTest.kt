package com.haxnstuff.redmagicruler

import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.calibration.ScreenMetrics
import com.haxnstuff.redmagicruler.model.CalibrationSource
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.ScreenDetectionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ScreenAutoDetectPlaygroundTest {

    private data class Scenario(
        val name: String,
        val metrics: ScreenMetrics,
        val expectedSource: ScreenDetectionSource,
        val expectedWidthPx: Int,
        val expectedHeightPx: Int,
        val expectedDiagonalInches: Double,
        val trueActiveHeightMm: Double,
        val maxErrPer100Mm: Double,
        val verifyCardAccuracy: Boolean = true
    )

    @Test
    fun androidAutoDetectPlaygroundPassesAllSixteenDeviceScenarios() {
        val scenarios = listOf(
            Scenario(
                name = "A01 Redmagic 11 Pro exact",
                metrics = ScreenMetrics(1216, 2688, 430.69f, 430.69f, 480, buildModel = "NX809J"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1216,
                expectedHeightPx = 2688,
                expectedDiagonalInches = 6.85,
                trueActiveHeightMm = 158.52,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A02 Redmagic 11 Pro noisy DPI",
                metrics = ScreenMetrics(1216, 2688, 445.0f, 445.0f, 480, buildModel = "NX809J"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1216,
                expectedHeightPx = 2688,
                expectedDiagonalInches = 6.85,
                trueActiveHeightMm = 158.52,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A03 Pixel 9 Pro XL",
                metrics = ScreenMetrics(1344, 2992, 482.0f, 482.0f, 480, buildModel = "Pixel 9 Pro XL"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1344,
                expectedHeightPx = 2992,
                expectedDiagonalInches = 6.8,
                trueActiveHeightMm = 157.58,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A04 Pixel 9 (no prefix collision)",
                metrics = ScreenMetrics(1080, 2424, 422.0f, 422.0f, 420, buildModel = "Pixel 9"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1080,
                expectedHeightPx = 2424,
                expectedDiagonalInches = 6.3,
                trueActiveHeightMm = 146.15,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A05 Galaxy S26 Ultra QHD+",
                metrics = ScreenMetrics(1440, 3120, 498.0f, 498.0f, 560, buildModel = "SM-S948U"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1440,
                expectedHeightPx = 3120,
                expectedDiagonalInches = 6.9,
                trueActiveHeightMm = 159.09,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A06 Galaxy S26 Ultra scaled FHD+",
                metrics = ScreenMetrics(1080, 2340, 373.5f, 373.5f, 420, buildModel = "SM-S948U"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1440,
                expectedHeightPx = 3120,
                expectedDiagonalInches = 6.9,
                trueActiveHeightMm = 159.09,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A07 Galaxy Z Fold 6 Cover",
                metrics = ScreenMetrics(968, 2376, 410.0f, 410.0f, 420, buildModel = "SM-F956B"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 968,
                expectedHeightPx = 2376,
                expectedDiagonalInches = 6.3,
                trueActiveHeightMm = 148.20,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A08 Galaxy Z Fold 6 Main",
                metrics = ScreenMetrics(1856, 2160, 374.0f, 374.0f, 420, buildModel = "SM-F956B"),
                expectedSource = ScreenDetectionSource.DEVICE_SPEC,
                expectedWidthPx = 1856,
                expectedHeightPx = 2160,
                expectedDiagonalInches = 7.6,
                trueActiveHeightMm = 146.47,
                maxErrPer100Mm = 0.05
            ),
            Scenario(
                name = "A09 Unknown compact 5.4in",
                metrics = ScreenMetrics(1080, 2340, 476.0f, 476.0f, 480, buildModel = "GenericCompact"),
                expectedSource = ScreenDetectionSource.HARDWARE_DPI,
                expectedWidthPx = 1080,
                expectedHeightPx = 2340,
                expectedDiagonalInches = 5.41,
                trueActiveHeightMm = 2340.0 / 476.0 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.20
            ),
            Scenario(
                name = "A10 Unknown 6.67in int-mm HAL",
                metrics = ScreenMetrics(1080, 2400, 391.89f, 393.29f, 440, buildModel = "GenericMid"),
                expectedSource = ScreenDetectionSource.HARDWARE_DPI,
                expectedWidthPx = 1080,
                expectedHeightPx = 2400,
                expectedDiagonalInches = 6.7,
                trueActiveHeightMm = 2400.0 / 393.29 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.25
            ),
            Scenario(
                name = "A11 Unknown 4K phone 6.5in",
                metrics = ScreenMetrics(1644, 3840, 643.0f, 643.0f, 480, buildModel = "SonyUnknown"),
                expectedSource = ScreenDetectionSource.HARDWARE_DPI,
                expectedWidthPx = 1644,
                expectedHeightPx = 3840,
                expectedDiagonalInches = 6.5,
                trueActiveHeightMm = 3840.0 / 643.0 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.15
            ),
            Scenario(
                name = "A12 Unknown 14.6in landscape tablet",
                metrics = ScreenMetrics(2960, 1848, 239.3f, 239.3f, 240, buildModel = "TabUnknown"),
                expectedSource = ScreenDetectionSource.HARDWARE_DPI,
                expectedWidthPx = 1848,
                expectedHeightPx = 2960,
                expectedDiagonalInches = 14.58,
                trueActiveHeightMm = 2960.0 / 239.3 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.15
            ),
            Scenario(
                name = "A13 Unknown Display Size Smallest",
                metrics = ScreenMetrics(1080, 2400, 395.0f, 395.0f, 320, buildModel = "GenericScaledDpi"),
                expectedSource = ScreenDetectionSource.HARDWARE_DPI,
                expectedWidthPx = 1080,
                expectedHeightPx = 2400,
                expectedDiagonalInches = 6.66,
                trueActiveHeightMm = 2400.0 / 395.0 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.15
            ),
            Scenario(
                name = "A14 Single-axis corrupt HAL",
                metrics = ScreenMetrics(1216, 2688, 160.0f, 430.7f, 440, buildModel = "UnknownCorruptX"),
                expectedSource = ScreenDetectionSource.HARDWARE_DPI,
                expectedWidthPx = 1216,
                expectedHeightPx = 2688,
                expectedDiagonalInches = 6.85,
                trueActiveHeightMm = 2688.0 / 430.7 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.10
            ),
            Scenario(
                name = "A15 Both-axes broken HAL",
                metrics = ScreenMetrics(1080, 2400, 160.0f, 160.0f, 420, buildModel = "UnknownBrokenBoth"),
                expectedSource = ScreenDetectionSource.DENSITY_FALLBACK,
                expectedWidthPx = 1080,
                expectedHeightPx = 2400,
                expectedDiagonalInches = 6.27,
                trueActiveHeightMm = 2400.0 / 420.0 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.20,
                verifyCardAccuracy = false
            ),
            Scenario(
                name = "A16 Zero DPI fallback",
                metrics = ScreenMetrics(1080, 2400, 0.0f, 0.0f, 400, buildModel = "UnknownZero"),
                expectedSource = ScreenDetectionSource.DENSITY_FALLBACK,
                expectedWidthPx = 1080,
                expectedHeightPx = 2400,
                expectedDiagonalInches = 6.58,
                trueActiveHeightMm = 2400.0 / 400.0 * DisplayCalibrationEngine.MM_PER_INCH,
                maxErrPer100Mm = 0.20,
                verifyCardAccuracy = false
            )
        )

        for (scenario in scenarios) {
            val detected = DisplayCalibrationEngine.detectScreenSize(scenario.metrics)
            assertEquals(scenario.name, scenario.expectedSource, detected.source)
            assertEquals(scenario.name, scenario.expectedWidthPx, detected.widthPx)
            assertEquals(scenario.name, scenario.expectedHeightPx, detected.heightPx)
            assertEquals(scenario.name, scenario.expectedDiagonalInches, detected.diagonalInches, 1e-6)

            // Verify input text round-trip consistency
            val pxInput = "${detected.widthPx} x ${detected.heightPx}"
            val diagInput = DisplayCalibrationEngine.formatDiagonalInches(detected.diagonalInches)
            val parsedPx = DisplayCalibrationEngine.parseCustomPixelSize(pxInput)
            val parsedDiag = DisplayCalibrationEngine.parseCustomDiagonalInches(diagInput)
            assertNotNull(scenario.name, parsedPx)
            assertEquals(scenario.name, detected.widthPx, parsedPx!!.widthPx)
            assertEquals(scenario.name, detected.heightPx, parsedPx.heightPx)
            assertNotNull(scenario.name, parsedDiag)
            assertEquals(scenario.name, detected.diagonalInches, parsedDiag!!, 1e-6)

            // Verify end-to-end 1:1 physical calibration accuracy (portrait active height)
            val activeLongPx = maxOf(scenario.metrics.widthPx, scenario.metrics.heightPx)
            val cal = DisplayCalibrationEngine.computeCalibration(
                widthPx = minOf(scenario.metrics.widthPx, scenario.metrics.heightPx),
                heightPx = activeLongPx,
                systemXdpi = scenario.metrics.systemXdpi,
                systemYdpi = scenario.metrics.systemYdpi,
                source = CalibrationSource.REDMAGIC_11_PRO,
                scaleFactor = 1.0f,
                phonePreset = PhonePreset.CUSTOM,
                customWidthPx = detected.widthPx,
                customHeightPx = detected.heightPx,
                customDiagonalInches = detected.diagonalInches
            )
            val truePxPerMm = activeLongPx.toDouble() / scenario.trueActiveHeightMm
            val errPer100Mm = abs((100.0 * cal.pxPerMm) / truePxPerMm - 100.0)
            assertTrue(
                "${scenario.name}: errPer100Mm=$errPer100Mm > ${scenario.maxErrPer100Mm}",
                errPer100Mm <= scenario.maxErrPer100Mm
            )
            if (scenario.verifyCardAccuracy) {
                val cardErrMm = abs(
                    (DisplayCalibrationEngine.ISO_CARD_SHORT_EDGE_MM * cal.pxPerMm) / truePxPerMm -
                        DisplayCalibrationEngine.ISO_CARD_SHORT_EDGE_MM
                )
                assertTrue("${scenario.name}: cardErrMm=$cardErrMm > 0.15", cardErrMm <= 0.15)
            }
        }
    }
}
