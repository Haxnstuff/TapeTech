package com.haxnstuff.redmagicruler

import androidx.compose.ui.graphics.Color
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.model.CalibrationSource
import com.haxnstuff.redmagicruler.model.MarkingHaptic
import com.haxnstuff.redmagicruler.model.OriginMode
import com.haxnstuff.redmagicruler.model.PanelCorner
import com.haxnstuff.redmagicruler.model.PanelDockSide
import com.haxnstuff.redmagicruler.model.PanelPosition
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.RulerMath
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.model.ThemeMode
import com.haxnstuff.redmagicruler.model.TickLevel
import com.haxnstuff.redmagicruler.model.TwoFingerGestureMode
import com.haxnstuff.redmagicruler.model.UnitSystem
import com.haxnstuff.redmagicruler.ui.theme.buildCustomRulerColors
import com.haxnstuff.redmagicruler.ui.theme.formatHexColor
import com.haxnstuff.redmagicruler.ui.theme.parseHexColorArgb
import com.haxnstuff.redmagicruler.ui.theme.resolveRulerColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RulerMathTest {

    private val redmagicCalibration = DisplayCalibrationEngine.computeCalibration(
        widthPx = 1216,
        heightPx = 2688,
        systemXdpi = 430f,
        systemYdpi = 430f,
        source = CalibrationSource.REDMAGIC_11_PRO,
        scaleFactor = 1.0f
    )

    @Test
    fun redmagic11ProCalibrationMatchesPhysicalHardware() {
        assertEquals(430.694, redmagicCalibration.effectivePpi, 0.01)
        assertEquals(16.9565, redmagicCalibration.pxPerMm, 0.005)
        assertEquals(71.71, redmagicCalibration.activeWidthMm, 0.05)
        assertEquals(158.52, redmagicCalibration.activeHeightMm, 0.05)
    }

    @Test
    fun edgeRulerTicksRemainLockedAt1To1AcrossAllZoomLevels() {
        val zoomLevels = listOf(0.5f, 1.0f, 2.0f, 4.0f, 8.0f)

        // Metric check: 1 cm (10 mm), 5 cm (50 mm), 10 cm (100 mm)
        val metricReferencePositions = zoomLevels.map { zoom ->
            val ticks = RulerMath.generateEdgeTicks(
                canvasHeightPx = 2688f,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.METRIC,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            listOf(10.0, 50.0, 100.0).map { targetMm ->
                ticks.first { abs(it.valueMm - targetMm) < 1e-4 }.positionPx
            }
        }
        val expectedMetric = metricReferencePositions.first()
        for (positions in metricReferencePositions) {
            positions.forEachIndexed { idx, pos ->
                assertEquals(expectedMetric[idx], pos, 0.001f)
            }
        }

        // Imperial check: 1", 3", 5"
        val imperialReferencePositions = zoomLevels.map { zoom ->
            val ticks = RulerMath.generateEdgeTicks(
                canvasHeightPx = 2688f,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.IMPERIAL,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            listOf(1.0, 3.0, 5.0).map { inches ->
                val targetMm = inches * DisplayCalibrationEngine.MM_PER_INCH
                ticks.first { abs(it.valueMm - targetMm) < 1e-3 }.positionPx
            }
        }
        val expectedImperial = imperialReferencePositions.first()
        for (positions in imperialReferencePositions) {
            positions.forEachIndexed { idx, pos ->
                assertEquals(expectedImperial[idx], pos, 0.001f)
            }
        }
    }

    @Test
    fun zoomLevelsAdjustSubdivisionDetailDensityWithoutScalingRuler() {
        // Metric tiers
        val coarseMetric = RulerMath.generateEdgeTicks(
            2688f, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 0.5f
        )
        assertFalse(coarseMetric.any { abs(it.valueMm - 1.0) < 1e-4 })
        assertTrue(coarseMetric.any { abs(it.valueMm - 5.0) < 1e-4 })

        val standardMetric = RulerMath.generateEdgeTicks(
            2688f, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 1.0f
        )
        assertTrue(standardMetric.any { abs(it.valueMm - 1.0) < 1e-4 })
        assertFalse(standardMetric.any { abs(it.valueMm - 0.5) < 1e-4 })

        val fineMetric = RulerMath.generateEdgeTicks(
            2688f, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 2.5f
        )
        assertTrue(fineMetric.any { abs(it.valueMm - 0.5) < 1e-4 && it.level == TickLevel.ULTRA_FINE })

        // Imperial tiers
        val sixteenthMm = (1.0 / 16.0) * DisplayCalibrationEngine.MM_PER_INCH
        val thirtySecondMm = (1.0 / 32.0) * DisplayCalibrationEngine.MM_PER_INCH

        val coarseImperial = RulerMath.generateEdgeTicks(
            2688f, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 0.5f
        )
        assertFalse(coarseImperial.any { abs(it.valueMm - sixteenthMm) < 1e-3 })

        val standardImperial = RulerMath.generateEdgeTicks(
            2688f, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 1.0f
        )
        assertTrue(standardImperial.any { abs(it.valueMm - sixteenthMm) < 1e-3 })
        assertFalse(standardImperial.any { abs(it.valueMm - thirtySecondMm) < 1e-3 })

        val fineImperial = RulerMath.generateEdgeTicks(
            2688f, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 2.5f
        )
        assertTrue(fineImperial.any { abs(it.valueMm - thirtySecondMm) < 1e-3 })
    }

    @Test
    fun loupeGeneratesOpticallyMagnifiedSubTicks() {
        val loupe2x = RulerMath.generateLoupeTicks(
            centerMm = 50.0,
            loupeHeightPx = 450f,
            calibration = redmagicCalibration,
            unitSystem = UnitSystem.METRIC,
            originMode = OriginMode.TOP_MARGIN,
            zoomLevel = 2.0f
        )
        val tick51At2x = loupe2x.first { abs(it.valueInUnit - 51.0) < 1e-4 }
        assertEquals(redmagicCalibration.pxPerMm.toFloat() * 2.0f, tick51At2x.offsetPx, 0.05f)

        val loupe4x = RulerMath.generateLoupeTicks(
            centerMm = 50.0,
            loupeHeightPx = 450f,
            calibration = redmagicCalibration,
            unitSystem = UnitSystem.METRIC,
            originMode = OriginMode.TOP_MARGIN,
            zoomLevel = 4.0f
        )
        val tick51At4x = loupe4x.first { abs(it.valueInUnit - 51.0) < 1e-4 }
        assertEquals(redmagicCalibration.pxPerMm.toFloat() * 4.0f, tick51At4x.offsetPx, 0.05f)
        assertTrue(loupe4x.any { abs(it.valueInUnit - 50.1) < 1e-4 && it.level == TickLevel.MICRO })

        val loupeImperial = RulerMath.generateLoupeTicks(
            centerMm = 25.4,
            loupeHeightPx = 450f,
            calibration = redmagicCalibration,
            unitSystem = UnitSystem.IMPERIAL,
            originMode = OriginMode.TOP_MARGIN,
            zoomLevel = 4.0f
        )
        assertTrue(
            loupeImperial.any {
                abs(it.valueInUnit - (1.0 + 1.0 / 64.0)) < 1e-5 && it.level == TickLevel.MICRO
            }
        )
    }

    @Test
    fun imperialFractionsReduceCleanly() {
        assertEquals("0\"", RulerMath.formatImperialFraction(0.0, 16))
        assertEquals("1/2\"", RulerMath.formatImperialFraction(0.5, 16))
        assertEquals("1\"", RulerMath.formatImperialFraction(1.0, 16))
        assertEquals("1 3/4\"", RulerMath.formatImperialFraction(1.75, 16))
        assertEquals("1 23/32\"", RulerMath.formatImperialFraction(1.71875, 32))
    }

    @Test
    fun tabletopOriginCompensatesBottomBezelAndMeasuresUpward() {
        val bottomEdgeMm = RulerMath.pixelYToMm(
            yPx = 2688f,
            canvasHeightPx = 2688f,
            pxPerMm = redmagicCalibration.pxPerMm,
            originMode = OriginMode.BOTTOM_TABLETOP
        )
        assertEquals(DisplayCalibrationEngine.BOTTOM_BEZEL_MM, bottomEdgeMm, 0.01)

        val higherUpMm = RulerMath.pixelYToMm(
            yPx = 2688f - (10.0 * redmagicCalibration.pxPerMm).toFloat(),
            canvasHeightPx = 2688f,
            pxPerMm = redmagicCalibration.pxPerMm,
            originMode = OriginMode.BOTTOM_TABLETOP
        )
        assertEquals(DisplayCalibrationEngine.BOTTOM_BEZEL_MM + 10.0, higherUpMm, 0.02)
    }

    @Test
    fun panelRotationFollowsAllFourCardinalsAndHoldsWhenFlat() {
        // Start upright (0) and snap cleanly to each cardinal orientation
        assertEquals(0, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 0, currentUiRotationMod360 = 0))
        assertEquals(270, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 90, currentUiRotationMod360 = 0))
        assertEquals(180, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 180, currentUiRotationMod360 = 0))
        assertEquals(90, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 270, currentUiRotationMod360 = 0))

        // ORIENTATION_UNKNOWN (-1 when phone lies flat) preserves the current UI orientation
        assertEquals(270, RulerMath.snapOrientationToPanelRotation(sensorDegrees = -1, currentUiRotationMod360 = 270))
        assertEquals(90, RulerMath.snapOrientationToPanelRotation(sensorDegrees = -1, currentUiRotationMod360 = 90))
    }

    @Test
    fun panelRotationAppliesHysteresisNearDiagonalBoundaries() {
        // Tilting from upright (0) to 50° stays at 0 (within <= 58° hysteresis window)
        assertEquals(0, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 50, currentUiRotationMod360 = 0))
        // Crossing past 58° to 60° snaps to 270
        assertEquals(270, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 60, currentUiRotationMod360 = 0))
        // Tilting back toward upright to 40° holds 270 (distance to 90° is 50° <= 58°)
        assertEquals(270, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 40, currentUiRotationMod360 = 270))
        // Crossing below 32° (e.g. 30°, distance 60° > 58°) switches back to 0
        assertEquals(0, RulerMath.snapOrientationToPanelRotation(sensorDegrees = 30, currentUiRotationMod360 = 270))
    }

    @Test
    fun shortestTargetAngleAvoidsLongWayWrapAround() {
        var angle = 0f
        angle = RulerMath.shortestTargetAngle(angle, 270)
        assertEquals(-90f, angle, 0.001f)

        angle = RulerMath.shortestTargetAngle(angle, 180)
        assertEquals(-180f, angle, 0.001f)

        angle = RulerMath.shortestTargetAngle(angle, 90)
        assertEquals(-270f, angle, 0.001f)

        angle = RulerMath.shortestTargetAngle(angle, 0)
        assertEquals(-360f, angle, 0.001f)
    }

    @Test
    fun imperialHalfInchTicksIncludeLeadingWholeNumber() {
        val halfInchMm = 0.5 * DisplayCalibrationEngine.MM_PER_INCH
        val oneAndHalfMm = 1.5 * DisplayCalibrationEngine.MM_PER_INCH
        val twoInchMm = 2.0 * DisplayCalibrationEngine.MM_PER_INCH
        val twoAndHalfMm = 2.5 * DisplayCalibrationEngine.MM_PER_INCH
        val threeAndHalfMm = 3.5 * DisplayCalibrationEngine.MM_PER_INCH

        for (zoom in listOf(1.0f, 2.5f)) {
            val ticks = RulerMath.generateEdgeTicks(
                canvasHeightPx = 2688f,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.IMPERIAL,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            assertEquals("1/2", ticks.first { abs(it.valueMm - halfInchMm) < 1e-3 }.label)
            assertEquals("1 1/2", ticks.first { abs(it.valueMm - oneAndHalfMm) < 1e-3 }.label)
            assertEquals("2", ticks.first { abs(it.valueMm - twoInchMm) < 1e-3 }.label)
            assertEquals("2 1/2", ticks.first { abs(it.valueMm - twoAndHalfMm) < 1e-3 }.label)
            assertEquals("3 1/2", ticks.first { abs(it.valueMm - threeAndHalfMm) < 1e-3 }.label)
        }
    }

    @Test
    fun customPhoneSizeParserAcceptsAllTwentyCombinations() {
        val inputs = listOf(
            "1216*2688",
            "1216x2688",
            "1216X2688",
            "1216/2688",
            "1216.2688",
            "1216,2688",
            "1216 2688",
            "1216-2688",
            "1216_2688",
            "1216, 2688",
            "1216. 2688",
            "1216 * 2688",
            "1216 x 2688",
            "1216 X 2688",
            "1216 / 2688",
            "1216 . 2688",
            "1216 , 2688",
            "1216  2688",
            "1216 - 2688",
            "1216 _ 2688",
            "1216 × 2688",
            "1216 x 2688 px",
            "2688 x 1216"
        )
        for (input in inputs) {
            val parsed = DisplayCalibrationEngine.parseCustomPixelSize(input)
            assertNotNull("Expected valid parse for '$input'", parsed)
            assertEquals(1216, parsed!!.widthPx)
            assertEquals(2688, parsed.heightPx)
        }

        assertNull(DisplayCalibrationEngine.parseCustomPixelSize(""))
        assertNull(DisplayCalibrationEngine.parseCustomPixelSize("abc"))
        assertNull(DisplayCalibrationEngine.parseCustomPixelSize("0 x 0"))
        assertNull(DisplayCalibrationEngine.parseCustomPixelSize("71.7 x 158.5"))
        assertNull(DisplayCalibrationEngine.parseCustomPixelSize("100 x 200"))

        assertEquals(6.85, DisplayCalibrationEngine.parseCustomDiagonalInches("6.85")!!, 1e-6)
        assertEquals(6.85, DisplayCalibrationEngine.parseCustomDiagonalInches("6.85\"")!!, 1e-6)
        assertEquals(6.85, DisplayCalibrationEngine.parseCustomDiagonalInches("6.85 in")!!, 1e-6)
        assertEquals(6.1, DisplayCalibrationEngine.parseCustomDiagonalInches("6.1")!!, 1e-6)
        assertNull(DisplayCalibrationEngine.parseCustomDiagonalInches(""))
        assertNull(DisplayCalibrationEngine.parseCustomDiagonalInches("abc"))
        assertNull(DisplayCalibrationEngine.parseCustomDiagonalInches("1.5"))
        assertNull(DisplayCalibrationEngine.parseCustomDiagonalInches("25"))

        assertEquals("6.85", DisplayCalibrationEngine.formatDiagonalInches(6.85))
        assertEquals("6.8", DisplayCalibrationEngine.formatDiagonalInches(6.80))
        assertEquals("7", DisplayCalibrationEngine.formatDiagonalInches(7.0))
    }

    @Test
    fun phonePresetsComputeDistinctPhysicalCalibrations() {
        val apple = DisplayCalibrationEngine.computeCalibration(
            widthPx = 1216,
            heightPx = 2688,
            systemXdpi = 430f,
            systemYdpi = 430f,
            phonePreset = PhonePreset.APPLE
        )
        val pixel = DisplayCalibrationEngine.computeCalibration(
            widthPx = 1216,
            heightPx = 2688,
            systemXdpi = 430f,
            systemYdpi = 430f,
            phonePreset = PhonePreset.PIXEL
        )
        val redmagic = DisplayCalibrationEngine.computeCalibration(
            widthPx = 1216,
            heightPx = 2688,
            systemXdpi = 430f,
            systemYdpi = 430f,
            phonePreset = PhonePreset.REDMAGIC
        )
        val galaxy = DisplayCalibrationEngine.computeCalibration(
            widthPx = 1216,
            heightPx = 2688,
            systemXdpi = 430f,
            systemYdpi = 430f,
            phonePreset = PhonePreset.GALAXY
        )
        assertEquals(158.31, apple.activeHeightMm, 0.2)
        assertEquals(157.58, pixel.activeHeightMm, 0.2)
        assertEquals(158.52, redmagic.activeHeightMm, 0.05)
        assertEquals(159.09, galaxy.activeHeightMm, 0.2)
        assertTrue(pixel.pxPerMm > apple.pxPerMm)
        assertTrue(apple.pxPerMm > galaxy.pxPerMm)

        val customNativeCal = DisplayCalibrationEngine.computeCalibration(
            widthPx = 1080,
            heightPx = 2400,
            systemXdpi = 430f,
            systemYdpi = 430f,
            phonePreset = PhonePreset.CUSTOM,
            customWidthPx = 1080,
            customHeightPx = 2400,
            customDiagonalInches = 6.1
        )
        val expectedPpi61 = kotlin.math.hypot(1080.0, 2400.0) / 6.1
        val expectedPxPerMm61 = expectedPpi61 / DisplayCalibrationEngine.MM_PER_INCH
        assertEquals(expectedPpi61, customNativeCal.effectivePpi, 0.05)
        assertEquals(expectedPxPerMm61, customNativeCal.pxPerMm, 0.01)
        assertEquals(2400.0 / expectedPxPerMm61, customNativeCal.activeHeightMm, 0.05)

        val expectedSizeMm68 = DisplayCalibrationEngine.activeSizeMm(1440, 3120, 6.8)
        val customScaledCal = DisplayCalibrationEngine.computeCalibration(
            widthPx = 1080,
            heightPx = 2340,
            systemXdpi = 430f,
            systemYdpi = 430f,
            phonePreset = PhonePreset.CUSTOM,
            customWidthPx = 1440,
            customHeightPx = 3120,
            customDiagonalInches = 6.8
        )
        assertEquals(expectedSizeMm68.second, customScaledCal.activeHeightMm, 0.05)
        assertEquals(2340.0 / expectedSizeMm68.second, customScaledCal.pxPerMm, 0.01)
    }

    @Test
    fun nearestPanelCornerMapsAllFourQuadrants() {
        assertEquals(PanelCorner.TOP_LEFT, RulerMath.nearestPanelCorner(100f, 100f, 1000f, 2000f))
        assertEquals(PanelCorner.TOP_RIGHT, RulerMath.nearestPanelCorner(900f, 100f, 1000f, 2000f))
        assertEquals(PanelCorner.BOTTOM_LEFT, RulerMath.nearestPanelCorner(100f, 1900f, 1000f, 2000f))
        assertEquals(PanelCorner.BOTTOM_RIGHT, RulerMath.nearestPanelCorner(900f, 1900f, 1000f, 2000f))
    }

    @Test
    fun cornerSnapOnlyTriggersWithinSmallDistanceOfExtremeCorners() {
        val maxX = 400f
        val maxY = 1200f
        val snapThreshold = 60f

        assertEquals(PanelCorner.TOP_LEFT, RulerMath.detectCornerSnap(10f, 10f, maxX, maxY, snapThreshold))
        assertEquals(PanelCorner.TOP_RIGHT, RulerMath.detectCornerSnap(maxX - 10f, 15f, maxX, maxY, snapThreshold))
        assertEquals(PanelCorner.BOTTOM_LEFT, RulerMath.detectCornerSnap(15f, maxY - 10f, maxX, maxY, snapThreshold))
        assertEquals(PanelCorner.BOTTOM_RIGHT, RulerMath.detectCornerSnap(maxX - 10f, maxY - 10f, maxX, maxY, snapThreshold))

        // Anywhere outside the small corner threshold must NOT snap (returns null for free placement)
        assertNull(RulerMath.detectCornerSnap(maxX / 2f, maxY / 2f, maxX, maxY, snapThreshold))
        assertNull(RulerMath.detectCornerSnap(maxX, maxY / 2f, maxX, maxY, snapThreshold))
        assertNull(RulerMath.detectCornerSnap(maxX - 80f, maxY - 80f, maxX, maxY, snapThreshold))
    }

    @Test
    fun nonOverlappingPositionSeparatesCollidingPanelsAndPreservesClearPanels() {
        val areaW = 286f
        val areaH = 1200f
        val distW = 150f
        val distH = 95f
        val zoomW = 172f
        val zoomH = 148f
        val gap = 10f

        // Distance at BOTTOM_RIGHT
        val (distX, distY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            distW,
            distH,
            areaW,
            areaH
        )
        // Zoom wants BOTTOM_LEFT, which overlaps Distance horizontally on a narrow 20:9 screen (172 + 10 + 150 > 286)
        val (rawZoomX, rawZoomY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_LEFT),
            zoomW,
            zoomH,
            areaW,
            areaH
        )
        val (zoomX, zoomY) = RulerMath.resolveNonOverlappingPosition(
            desiredX = rawZoomX,
            desiredY = rawZoomY,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = distX,
            fixedY = distY,
            fixedW = distW,
            fixedH = distH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap
        )
        // Must shift vertically above Distance with at least `gap` clearance and zero intersection
        assertTrue(zoomY + zoomH + gap <= distY + 0.01f)
        assertEquals(rawZoomX, zoomX, 0.01f)

        // When Zoom is at TOP_LEFT (already clear of Distance), position stays unchanged
        val (clearX, clearY) = RulerMath.resolveNonOverlappingPosition(
            desiredX = 0f,
            desiredY = 0f,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = distX,
            fixedY = distY,
            fixedW = distW,
            fixedH = distH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap
        )
        assertEquals(0f, clearX, 0.01f)
        assertEquals(0f, clearY, 0.01f)
    }

    @Test
    fun panelsFitSideBySideInBothPortraitAndSidewaysOnRedmagicScreen() {
        val areaW = 298f
        val areaH = 740f
        val gap = 6f

        // Portrait: Distance (140 x 92) at BOTTOM_RIGHT, compact Zoom (132 x 140) at BOTTOM_LEFT
        val pDistW = 140f
        val pDistH = 92f
        val pZoomW = 132f
        val pZoomH = 140f
        val (pDistX, pDistY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            pDistW,
            pDistH,
            areaW,
            areaH
        )
        val (pRawZoomX, pRawZoomY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_LEFT),
            pZoomW,
            pZoomH,
            areaW,
            areaH
        )
        val (pZoomX, pZoomY) = RulerMath.resolveNonOverlappingPosition(
            desiredX = pRawZoomX,
            desiredY = pRawZoomY,
            panelW = pZoomW,
            panelH = pZoomH,
            fixedX = pDistX,
            fixedY = pDistY,
            fixedW = pDistW,
            fixedH = pDistH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap
        )
        assertEquals(areaH - pZoomH, pZoomY, 0.01f)
        assertTrue(pZoomX + pZoomW + gap <= pDistX + 0.01f)

        // Sideways: Distance rotated (96 x 140) at BOTTOM_RIGHT, Zoom grown back (176 x 140) at BOTTOM_LEFT or BOTTOM_RIGHT
        val sDistW = 96f
        val sDistH = 140f
        val sZoomW = 176f
        val sZoomH = 140f
        val (sDistX, sDistY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            sDistW,
            sDistH,
            areaW,
            areaH
        )
        for (zoomCorner in listOf(PanelCorner.BOTTOM_LEFT, PanelCorner.BOTTOM_RIGHT)) {
            val (sRawZoomX, sRawZoomY) = RulerMath.resolvePanelPositionPx(
                PanelPosition.fromCorner(zoomCorner),
                sZoomW,
                sZoomH,
                areaW,
                areaH
            )
            val (sZoomX, sZoomY) = RulerMath.resolveNonOverlappingPosition(
                desiredX = sRawZoomX,
                desiredY = sRawZoomY,
                panelW = sZoomW,
                panelH = sZoomH,
                fixedX = sDistX,
                fixedY = sDistY,
                fixedW = sDistW,
                fixedH = sDistH,
                areaW = areaW,
                areaH = areaH,
                gapPx = gap
            )
            assertEquals(areaH - sZoomH, sZoomY, 0.01f)
            assertTrue(sZoomX + sZoomW + gap <= sDistX + 0.01f)
        }
    }

    @Test
    fun rotatedBoundsSizeHandlesCardinalsAndDiagonals() {
        val (w0, h0) = RulerMath.rotatedBoundsSize(176f, 140f, 0f)
        assertEquals(176f, w0, 0.01f)
        assertEquals(140f, h0, 0.01f)

        val (w90, h90) = RulerMath.rotatedBoundsSize(176f, 140f, 90f)
        assertEquals(140f, w90, 0.01f)
        assertEquals(176f, h90, 0.01f)

        val (w180, h180) = RulerMath.rotatedBoundsSize(176f, 140f, 180f)
        assertEquals(176f, w180, 0.01f)
        assertEquals(140f, h180, 0.01f)

        val (w270, h270) = RulerMath.rotatedBoundsSize(176f, 140f, 270f)
        assertEquals(140f, w270, 0.01f)
        assertEquals(176f, h270, 0.01f)

        val (wNeg90, hNeg90) = RulerMath.rotatedBoundsSize(176f, 140f, -90f)
        assertEquals(140f, wNeg90, 0.01f)
        assertEquals(176f, hNeg90, 0.01f)

        val (w45, h45) = RulerMath.rotatedBoundsSize(100f, 100f, 45f)
        val expected45 = (100.0 * kotlin.math.sqrt(2.0)).toFloat()
        assertEquals(expected45, w45, 0.05f)
        assertEquals(expected45, h45, 0.05f)
    }

    @Test
    fun tiltedZoomPanelFitsSideBySideWithTiltedDistancePanelWhenSideways() {
        val areaW = 298f
        val areaH = 740f
        val gap = 6f

        val (rotDistW, rotDistH) = RulerMath.rotatedBoundsSize(140f, 96f, -90f)
        val (rotZoomW, rotZoomH) = RulerMath.rotatedBoundsSize(176f, 140f, -90f)
        assertEquals(96f, rotDistW, 0.01f)
        assertEquals(140f, rotDistH, 0.01f)
        assertEquals(140f, rotZoomW, 0.01f)
        assertEquals(176f, rotZoomH, 0.01f)

        val (distX, distY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            rotDistW,
            rotDistH,
            areaW,
            areaH
        )
        for (zoomCorner in listOf(PanelCorner.BOTTOM_LEFT, PanelCorner.BOTTOM_RIGHT)) {
            val (rawZoomX, rawZoomY) = RulerMath.resolvePanelPositionPx(
                PanelPosition.fromCorner(zoomCorner),
                rotZoomW,
                rotZoomH,
                areaW,
                areaH
            )
            val (zoomX, zoomY) = RulerMath.resolveNonOverlappingPosition(
                desiredX = rawZoomX,
                desiredY = rawZoomY,
                panelW = rotZoomW,
                panelH = rotZoomH,
                fixedX = distX,
                fixedY = distY,
                fixedW = rotDistW,
                fixedH = rotDistH,
                areaW = areaW,
                areaH = areaH,
                gapPx = gap
            )
            assertEquals(areaH - rotZoomH, zoomY, 0.01f)
            assertTrue(zoomX + rotZoomW + gap <= distX + 0.01f)
        }
    }

    @Test
    fun shiftTwoPointSpanMovesBothLinesEquallyAndPreservesSpacingAtEdges() {
        val maxH = 2688f
        val (l1, l2) = RulerMath.shiftTwoPointSpan(200f, 600f, 50f, maxH)
        assertEquals(250f, l1, 0.001f)
        assertEquals(650f, l2, 0.001f)
        assertEquals(400f, l2 - l1, 0.001f)

        val (topL1, topL2) = RulerMath.shiftTwoPointSpan(200f, 600f, -300f, maxH)
        assertEquals(0f, topL1, 0.001f)
        assertEquals(400f, topL2, 0.001f)
        assertEquals(400f, topL2 - topL1, 0.001f)

        val (botL1, botL2) = RulerMath.shiftTwoPointSpan(200f, 600f, 2500f, maxH)
        assertEquals(2288f, botL1, 0.001f)
        assertEquals(2688f, botL2, 0.001f)
        assertEquals(400f, botL2 - botL1, 0.001f)

        val (revL1, revL2) = RulerMath.shiftTwoPointSpan(600f, 200f, -250f, maxH)
        assertEquals(400f, revL1, 0.001f)
        assertEquals(0f, revL2, 0.001f)
        assertEquals(400f, revL1 - revL2, 0.001f)
    }

    @Test
    fun classifyTwoFingerGestureDistinguishesParallelPanFromPinchZoom() {
        assertEquals(
            TwoFingerGestureMode.PAN_BOTH_LINES,
            RulerMath.classifyTwoFingerGesture(
                cumDy1 = 22f,
                cumDy2 = 18f,
                totalPanY = 20f,
                totalSpanDelta = 4f,
                thresholdPx = 12f
            )
        )
        assertEquals(
            TwoFingerGestureMode.ZOOM,
            RulerMath.classifyTwoFingerGesture(
                cumDy1 = -18f,
                cumDy2 = 18f,
                totalPanY = 0f,
                totalSpanDelta = 36f,
                thresholdPx = 12f
            )
        )
        assertEquals(
            TwoFingerGestureMode.UNDECIDED,
            RulerMath.classifyTwoFingerGesture(
                cumDy1 = 4f,
                cumDy2 = 4f,
                totalPanY = 4f,
                totalSpanDelta = 2f,
                thresholdPx = 12f
            )
        )
    }

    @Test
    fun interpolatedRotatedLayoutSizeIsMonotonicAndNeverCollidesMidTilt() {
        val (w0, h0) = RulerMath.interpolatedRotatedLayoutSize(140f, 96f, 0f)
        val (w30, h30) = RulerMath.interpolatedRotatedLayoutSize(140f, 96f, 30f)
        val (w45, h45) = RulerMath.interpolatedRotatedLayoutSize(140f, 96f, 45f)
        val (w60, h60) = RulerMath.interpolatedRotatedLayoutSize(140f, 96f, 60f)
        val (w90, h90) = RulerMath.interpolatedRotatedLayoutSize(140f, 96f, 90f)

        assertEquals(140f, w0, 0.01f)
        assertEquals(96f, h0, 0.01f)
        assertEquals(118f, w45, 0.01f)
        assertEquals(118f, h45, 0.01f)
        assertEquals(96f, w90, 0.01f)
        assertEquals(140f, h90, 0.01f)
        assertTrue(w0 >= w30 && w30 >= w45 && w45 >= w60 && w60 >= w90)
        assertTrue(h0 <= h30 && h30 <= h45 && h45 <= h60 && h60 <= h90)

        for (deg in 0..90 step 15) {
            val f = deg / 90f
            val zoomNativeW = 132f + (176f - 132f) * f
            val (distW, _) = RulerMath.interpolatedRotatedLayoutSize(140f, 96f, -deg.toFloat())
            val (zoomW, _) = RulerMath.interpolatedRotatedLayoutSize(zoomNativeW, 140f, -deg.toFloat())
            assertTrue("Expected side-by-side fit at $deg deg: distW=$distW zoomW=$zoomW", distW + zoomW + 6f <= 298f)
        }
    }

    @Test
    fun zoomSupportsUpTo25xAndGeneratesReadableLoupeTicksAt25x() {
        assertEquals(25.0f, RulerMath.MAX_ZOOM, 0.001f)
        assertEquals(25.0f, RulerMath.ZOOM_STOPS.last(), 0.001f)

        var z = RulerMath.MIN_ZOOM
        var steps = 0
        while (z < RulerMath.MAX_ZOOM && steps < 20) {
            z = RulerMath.nextZoomIn(z)
            steps++
        }
        assertEquals(25.0f, z, 0.001f)

        val metricTicks25 = RulerMath.generateLoupeTicks(
            centerMm = 50.0,
            loupeHeightPx = 300f,
            calibration = redmagicCalibration,
            unitSystem = UnitSystem.METRIC,
            originMode = OriginMode.TOP_MARGIN,
            zoomLevel = 25.0f
        )
        assertTrue(metricTicks25.any { abs(it.valueInUnit - 50.1) < 1e-4 && it.label == "50.1" })
        assertTrue(metricTicks25.any { abs(it.valueInUnit - 50.2) < 1e-4 && it.label == "50.2" })
        assertTrue(metricTicks25.any { abs(it.valueInUnit - 50.05) < 1e-4 && it.level == TickLevel.MICRO })

        val imperialTicks25 = RulerMath.generateLoupeTicks(
            centerMm = 25.4,
            loupeHeightPx = 380f,
            calibration = redmagicCalibration,
            unitSystem = UnitSystem.IMPERIAL,
            originMode = OriginMode.TOP_MARGIN,
            zoomLevel = 25.0f
        )
        assertTrue(
            imperialTicks25.any {
                abs(it.valueInUnit - (1.0 + 1.0 / 256.0)) < 1e-5 && it.level == TickLevel.MICRO
            }
        )
        assertTrue(
            imperialTicks25.any {
                abs(it.valueInUnit - (1.0 + 1.0 / 128.0)) < 1e-5 && it.label == "1 1/128\""
            }
        )
        assertTrue(
            imperialTicks25.any {
                abs(it.valueInUnit - (1.0 + 1.0 / 64.0)) < 1e-5 && it.label == "1 1/64\""
            }
        )
    }

    @Test
    fun fullAndHalfMarkingHapticsTriggerOnlyOnFullAndHalfMarksInBothDirections() {
        // Metric: full every 10 mm, half every 5 mm; 1 mm / 2 mm / 3 mm crossings produce NONE
        assertEquals(MarkingHaptic.NONE, RulerMath.detectFullOrHalfMarkingCrossing(1.0, 2.0, UnitSystem.METRIC))
        assertEquals(MarkingHaptic.NONE, RulerMath.detectFullOrHalfMarkingCrossing(3.9, 1.1, UnitSystem.METRIC))
        assertEquals(MarkingHaptic.HALF, RulerMath.detectFullOrHalfMarkingCrossing(4.9, 5.1, UnitSystem.METRIC))
        assertEquals(MarkingHaptic.HALF, RulerMath.detectFullOrHalfMarkingCrossing(5.1, 4.9, UnitSystem.METRIC))
        assertEquals(MarkingHaptic.FULL, RulerMath.detectFullOrHalfMarkingCrossing(9.9, 10.1, UnitSystem.METRIC))
        assertEquals(MarkingHaptic.FULL, RulerMath.detectFullOrHalfMarkingCrossing(10.1, 9.9, UnitSystem.METRIC))

        // Imperial: full every 1" (25.4 mm), half every 1/2" (12.7 mm); 1/16" / 1/4" produce NONE
        val inMm = DisplayCalibrationEngine.MM_PER_INCH
        assertEquals(MarkingHaptic.NONE, RulerMath.detectFullOrHalfMarkingCrossing(0.10 * inMm, 0.25 * inMm, UnitSystem.IMPERIAL))
        assertEquals(MarkingHaptic.NONE, RulerMath.detectFullOrHalfMarkingCrossing(0.35 * inMm, 0.15 * inMm, UnitSystem.IMPERIAL))
        assertEquals(MarkingHaptic.HALF, RulerMath.detectFullOrHalfMarkingCrossing(0.49 * inMm, 0.51 * inMm, UnitSystem.IMPERIAL))
        assertEquals(MarkingHaptic.HALF, RulerMath.detectFullOrHalfMarkingCrossing(0.51 * inMm, 0.49 * inMm, UnitSystem.IMPERIAL))
        assertEquals(MarkingHaptic.FULL, RulerMath.detectFullOrHalfMarkingCrossing(0.99 * inMm, 1.01 * inMm, UnitSystem.IMPERIAL))
        assertEquals(MarkingHaptic.FULL, RulerMath.detectFullOrHalfMarkingCrossing(1.01 * inMm, 0.99 * inMm, UnitSystem.IMPERIAL))
    }

    @Test
    fun zoomPanelDefaultsNextToDistancePanelAndStaysFixedWhenTilting() {
        val defaults = RulerSettings()
        assertEquals(PanelCorner.BOTTOM_RIGHT, defaults.distancePanelPosition.snappedCorner)
        assertEquals(PanelCorner.BOTTOM_LEFT, defaults.zoomPanelPosition.snappedCorner)

        val areaW = 310f
        val areaH = 740f
        val gap = 6f

        // Portrait: even if both start on BOTTOM_RIGHT, Zoom stays on the bottom beside Distance
        val pDistW = 140f
        val pDistH = 96f
        val pZoomW = 132f
        val pZoomH = 140f
        val (pDistX, pDistY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            pDistW,
            pDistH,
            areaW,
            areaH
        )
        val (pRawZoomX, pRawZoomY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            pZoomW,
            pZoomH,
            areaW,
            areaH
        )
        val (pZoomX, pZoomY) = RulerMath.resolveNonOverlappingPosition(
            desiredX = pRawZoomX,
            desiredY = pRawZoomY,
            panelW = pZoomW,
            panelH = pZoomH,
            fixedX = pDistX,
            fixedY = pDistY,
            fixedW = pDistW,
            fixedH = pDistH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap
        )
        assertEquals(areaH - pZoomH, pZoomY, 0.01f)
        assertTrue(pZoomX + pZoomW + gap <= pDistX + 0.01f)
    }

    @Test
    fun bubbleLevelReadingComputesHorizontalFlatAndVerticalPlumbAccurately() {
        // Phone lying flat on back: Z = 9.81 -> flat horizontal, level
        val flat = RulerMath.computeBubbleLevelReading(gx = 0f, gy = 0f, gz = 9.81f)
        assertFalse(flat.isVerticalPlumb)
        assertEquals(0f, flat.tiltDegrees, 0.01f)
        assertTrue(flat.isLevel)

        // Phone resting on long side edge cleanly level: X = 9.81, Y = 0 -> level
        val edgeLevel = RulerMath.computeBubbleLevelReading(gx = 9.81f, gy = 0f, gz = 0f)
        assertFalse(edgeLevel.isVerticalPlumb)
        assertEquals(0f, edgeLevel.tiltDegrees, 0.01f)
        assertTrue(edgeLevel.isLevel)

        // Tilted on edge by ~5.7 deg: opposite signs for tilt vs bubbleNormalized
        val tiltedEdge = RulerMath.computeBubbleLevelReading(gx = 9.76f, gy = 0.98f, gz = 0f)
        assertFalse(tiltedEdge.isVerticalPlumb)
        assertTrue(tiltedEdge.tiltDegrees > 4f)
        assertTrue(tiltedEdge.bubbleNormalized < 0f)
        assertFalse(tiltedEdge.isLevel)

        // Phone held upright plumb: Y = 9.81, X = 0 -> vertical plumb & level
        val uprightPlumb = RulerMath.computeBubbleLevelReading(gx = 0f, gy = 9.81f, gz = 0f)
        assertTrue(uprightPlumb.isVerticalPlumb)
        assertEquals(0f, uprightPlumb.tiltDegrees, 0.01f)
        assertTrue(uprightPlumb.isLevel)

        // Upright tilted right by ~6 deg
        val uprightTilted = RulerMath.computeBubbleLevelReading(gx = -1.0f, gy = 9.75f, gz = 0f)
        assertTrue(uprightTilted.isVerticalPlumb)
        assertTrue(uprightTilted.tiltDegrees > 4f)
        assertFalse(uprightTilted.isLevel)
    }

    @Test
    fun customThemeColorsAndHexParserWorkForDarkAndLightCustomBackgrounds() {
        assertEquals(0xFF00E5FFL, parseHexColorArgb("#00e5ff"))
        assertEquals(0xFFFF3B4EL, parseHexColorArgb("FF3B4E"))
        assertEquals(0xFF123456L, parseHexColorArgb("#80123456"))
        assertNull(parseHexColorArgb("#1234"))
        assertNull(parseHexColorArgb("zzzzzz"))
        assertEquals("#00E5FF", formatHexColor(0xFF00E5FFL))

        val dark = resolveRulerColors(ThemeMode.DARK)
        assertEquals(Color(0xFF000000), dark.background)

        val amoled = resolveRulerColors(ThemeMode.AMOLED)
        assertEquals(Color(0xFF000000), amoled.background)
        assertEquals(Color(0xFF000000), amoled.surface)

        val customDark = buildCustomRulerColors(
            bgArgb = 0xFF000000L,
            accentArgb = 0xFF00E5FFL,
            tickArgb = 0xFFF4F6FAL
        )
        assertTrue(customDark.isDark)
        assertEquals(Color(0xFFF59E0B), customDark.caliperSecondary)

        val customLight = buildCustomRulerColors(
            bgArgb = 0xFFF7F8FAL,
            accentArgb = 0xFFDC2638L,
            tickArgb = 0xFF11151CL
        )
        assertFalse(customLight.isDark)
        assertEquals(Color(0xFF38BDF8), customLight.caliperSecondary)
    }

    @Test
    fun zoomDragSnapsCleanlyToLoupeTicksAcrossUnitsZoomLevelsAndOrigins() {
        // 1. Verify loupeTickStepMm & imperialLoupeDenominator tiers
        assertEquals(0.5, RulerMath.loupeTickStepMm(UnitSystem.METRIC, 1.2f), 1e-6)
        assertEquals(0.1, RulerMath.loupeTickStepMm(UnitSystem.METRIC, 4.0f), 1e-6)
        assertEquals(0.05, RulerMath.loupeTickStepMm(UnitSystem.METRIC, 16.0f), 1e-6)

        assertEquals(16, RulerMath.imperialLoupeDenominator(1.2f))
        assertEquals(32, RulerMath.imperialLoupeDenominator(2.0f))
        assertEquals(64, RulerMath.imperialLoupeDenominator(4.0f))
        assertEquals(128, RulerMath.imperialLoupeDenominator(8.0f))
        assertEquals(256, RulerMath.imperialLoupeDenominator(25.0f))

        val inMm = DisplayCalibrationEngine.MM_PER_INCH
        assertEquals(inMm / 64.0, RulerMath.loupeTickStepMm(UnitSystem.IMPERIAL, 4.0f), 1e-6)
        assertEquals(inMm / 256.0, RulerMath.loupeTickStepMm(UnitSystem.IMPERIAL, 25.0f), 1e-6)

        val canvasH = 2688f
        val pxPerMm = redmagicCalibration.pxPerMm

        // 2. Verify snapping lands directly on a tick emitted by generateLoupeTicks (offsetPx == 0)
        val metricZooms = listOf(1.2f, 4.0f, 16.0f, 25.0f)
        for (zoom in metricZooms) {
            val stepMm = RulerMath.loupeTickStepMm(UnitSystem.METRIC, zoom)
            val offTickPx = RulerMath.mmToPixelY(50.0 + stepMm * 0.37, canvasH, pxPerMm, OriginMode.TOP_MARGIN)
            val (snappedPx, clampedRawPx) = RulerMath.snapZoomDragToLoupeTick(
                rawTargetPx = offTickPx,
                canvasHeightPx = canvasH,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.METRIC,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            assertEquals(offTickPx, clampedRawPx, 0.01f)
            val snappedMm = RulerMath.pixelYToMm(snappedPx, canvasH, pxPerMm, OriginMode.TOP_MARGIN)
            val ticks = RulerMath.generateLoupeTicks(
                centerMm = snappedMm,
                loupeHeightPx = 300f,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.METRIC,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            assertTrue(
                "Expected a loupe tick at 0 offset for Metric $zoom x",
                ticks.any { abs(it.offsetPx) < 0.05f }
            )
        }

        val imperialZooms = listOf(1.2f, 4.0f, 16.0f, 25.0f)
        for (zoom in imperialZooms) {
            val stepMm = RulerMath.loupeTickStepMm(UnitSystem.IMPERIAL, zoom)
            val offTickPx = RulerMath.mmToPixelY(inMm * 2.0 + stepMm * 0.41, canvasH, pxPerMm, OriginMode.TOP_MARGIN)
            val (snappedPx, _) = RulerMath.snapZoomDragToLoupeTick(
                rawTargetPx = offTickPx,
                canvasHeightPx = canvasH,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.IMPERIAL,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            val snappedMm = RulerMath.pixelYToMm(snappedPx, canvasH, pxPerMm, OriginMode.TOP_MARGIN)
            val ticks = RulerMath.generateLoupeTicks(
                centerMm = snappedMm,
                loupeHeightPx = 300f,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.IMPERIAL,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom
            )
            assertTrue(
                "Expected a loupe tick at 0 offset for Imperial $zoom x",
                ticks.any { abs(it.offsetPx) < 0.05f }
            )
        }

        // 3. Accumulating small sub-tick deltas via clampedRawPx advances cleanly across ticks without stalling
        val zoom4x = 4.0f
        val oneStepPx = (0.1 * pxPerMm).toFloat() // 1/10 mm in screen px at 4x Metric
        val startPx = RulerMath.mmToPixelY(50.0, canvasH, pxPerMm, OriginMode.TOP_MARGIN)
        var rawAccum = startPx
        var snappedCurrent = startPx
        // 4 small increments of 0.3 * stepPx (= 1.2 * stepPx total) must advance to 50.1 mm
        repeat(4) {
            val res = RulerMath.snapZoomDragToLoupeTick(
                rawTargetPx = rawAccum + oneStepPx * 0.3f,
                canvasHeightPx = canvasH,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.METRIC,
                originMode = OriginMode.TOP_MARGIN,
                zoomLevel = zoom4x
            )
            snappedCurrent = res.first
            rawAccum = res.second
        }
        val finalMm = RulerMath.pixelYToMm(snappedCurrent, canvasH, pxPerMm, OriginMode.TOP_MARGIN)
        assertEquals(50.1, finalMm, 0.005)

        // 4. Works across TOP_FLUSH and BOTTOM_TABLETOP and clamps accumulator at boundaries (no dead-zone overshoot)
        for (origin in listOf(OriginMode.TOP_FLUSH, OriginMode.TOP_MARGIN, OriginMode.BOTTOM_TABLETOP)) {
            val (pastTopSnapped, pastTopRaw) = RulerMath.snapZoomDragToLoupeTick(
                rawTargetPx = -500f,
                canvasHeightPx = canvasH,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.METRIC,
                originMode = origin,
                zoomLevel = 2.0f
            )
            assertTrue(pastTopSnapped in 0f..canvasH)
            assertTrue(pastTopRaw >= 0f)
            assertEquals(pastTopSnapped, pastTopRaw, 0.02f)

            val (pastBottomSnapped, pastBottomRaw) = RulerMath.snapZoomDragToLoupeTick(
                rawTargetPx = canvasH + 500f,
                canvasHeightPx = canvasH,
                calibration = redmagicCalibration,
                unitSystem = UnitSystem.METRIC,
                originMode = origin,
                zoomLevel = 2.0f
            )
            assertTrue(pastBottomSnapped in 0f..canvasH)
            assertTrue(pastBottomRaw <= canvasH)
            assertEquals(pastBottomSnapped, pastBottomRaw, 0.02f)
        }

        // 5. Snapping onto exact 5 mm / 10 mm / 0.5" / 1" marks via Float pixel round-trip still fires haptics
        val before5Mm = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(4.9, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        val exact5Mm = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(4.99, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        assertEquals(MarkingHaptic.HALF, RulerMath.detectFullOrHalfMarkingCrossing(before5Mm, exact5Mm, UnitSystem.METRIC))

        val before10Mm = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(9.9, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        val exact10Mm = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(9.99, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.METRIC, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        assertEquals(MarkingHaptic.FULL, RulerMath.detectFullOrHalfMarkingCrossing(before10Mm, exact10Mm, UnitSystem.METRIC))

        val beforeHalfIn = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(0.45 * inMm, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        val exactHalfIn = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(0.499 * inMm, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        assertEquals(MarkingHaptic.HALF, RulerMath.detectFullOrHalfMarkingCrossing(beforeHalfIn, exactHalfIn, UnitSystem.IMPERIAL))

        val before1In = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(0.95 * inMm, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        val exact1In = RulerMath.pixelYToMm(
            RulerMath.snapZoomDragToLoupeTick(
                RulerMath.mmToPixelY(0.999 * inMm, canvasH, pxPerMm, OriginMode.TOP_MARGIN),
                canvasH, redmagicCalibration, UnitSystem.IMPERIAL, OriginMode.TOP_MARGIN, 4.0f
            ).first,
            canvasH, pxPerMm, OriginMode.TOP_MARGIN
        )
        assertEquals(MarkingHaptic.FULL, RulerMath.detectFullOrHalfMarkingCrossing(before1In, exact1In, UnitSystem.IMPERIAL))
    }

    @Test
    fun zoomPanelLocksBesideDistancePanelAcrossCornersFreeSpotsAndTilts() {
        val defaults = RulerSettings()
        assertEquals(PanelCorner.BOTTOM_RIGHT, defaults.distancePanelPosition.snappedCorner)
        assertEquals(PanelCorner.BOTTOM_LEFT, defaults.zoomPanelPosition.snappedCorner)
        assertEquals(PanelDockSide.LEFT, defaults.zoomPanelPosition.dockedSide)

        val areaW = 335f
        val areaH = 740f
        val gap = 6f
        val snapThreshold = 22f
        val distW = 140f
        val distH = 88f
        val zoomW = 132f
        val zoomH = 144f

        // 1. Distance at BOTTOM_RIGHT: dragging Zoom right next to Distance locks LEFT beside Distance
        val (distX, distY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            distW, distH, areaW, areaH
        )
        val expectedLeftX = distX - gap - zoomW // 195 - 6 - 132 = 57
        val expectedBottomY = areaH - zoomH // 596

        val directDock = RulerMath.detectAdjacentPanelDock(
            x = expectedLeftX + 12f,
            y = expectedBottomY - 10f,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = distX,
            fixedY = distY,
            fixedW = distW,
            fixedH = distH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap,
            snapThresholdPx = snapThreshold
        )
        assertNotNull(directDock)
        assertEquals(PanelDockSide.LEFT, directDock!!.side)
        assertEquals(expectedLeftX, directDock.x, 0.01f)
        assertEquals(expectedBottomY, directDock.y, 0.01f)

        // 2. Dragging Zoom onto Distance's corner (BOTTOM_RIGHT) also locks LEFT beside Distance
        val overlapDock = RulerMath.detectAdjacentPanelDock(
            x = areaW - zoomW,
            y = expectedBottomY,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = distX,
            fixedY = distY,
            fixedW = distW,
            fixedH = distH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap,
            snapThresholdPx = snapThreshold
        )
        assertNotNull(overlapDock)
        assertEquals(PanelDockSide.LEFT, overlapDock!!.side)
        assertEquals(expectedLeftX, overlapDock.x, 0.01f)

        // 3. Dragging Zoom well ABOVE Distance does NOT falsely dock beside it
        val aboveNoDock = RulerMath.detectAdjacentPanelDock(
            x = areaW - zoomW,
            y = distY - gap - zoomH - 20f,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = distX,
            fixedY = distY,
            fixedW = distW,
            fixedH = distH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap,
            snapThresholdPx = snapThreshold
        )
        assertNull(aboveNoDock)

        // 4. Dragging Zoom to far BOTTOM_LEFT corner on wide screen remains distinct from dock slot
        val farLeftNoDock = RulerMath.detectAdjacentPanelDock(
            x = 0f,
            y = expectedBottomY,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = distX,
            fixedY = distY,
            fixedW = distW,
            fixedH = distH,
            areaW = 360f,
            areaH = areaH,
            gapPx = gap,
            snapThresholdPx = snapThreshold
        )
        assertNull(farLeftNoDock)

        // 5. Resolving a LEFT-docked Zoom stays flush beside Distance even when rotating sideways
        val (sDistW, sDistH) = RulerMath.rotatedBoundsSize(distW, distH, -90f)
        val (sZoomW, sZoomH) = RulerMath.rotatedBoundsSize(176f, zoomH, -90f)
        val (sDistX, sDistY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT),
            sDistW, sDistH, areaW, areaH
        )
        val (sZoomX, sZoomY) = RulerMath.resolveDockedPanelPosition(
            pos = defaults.zoomPanelPosition,
            panelW = sZoomW,
            panelH = sZoomH,
            fixedX = sDistX,
            fixedY = sDistY,
            fixedW = sDistW,
            fixedH = sDistH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap
        )
        assertEquals(sDistX - gap - sZoomW, sZoomX, 0.01f)
        assertEquals(areaH - sZoomH, sZoomY, 0.01f)

        // 6. If Distance moves to BOTTOM_LEFT, a LEFT-docked Zoom auto-flips to RIGHT beside Distance
        val (blDistX, blDistY) = RulerMath.resolvePanelPositionPx(
            PanelPosition.fromCorner(PanelCorner.BOTTOM_LEFT),
            distW, distH, areaW, areaH
        )
        val (flippedZoomX, flippedZoomY) = RulerMath.resolveDockedPanelPosition(
            pos = defaults.zoomPanelPosition,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = blDistX,
            fixedY = blDistY,
            fixedW = distW,
            fixedH = distH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gap
        )
        assertEquals(blDistX + distW + gap, flippedZoomX, 0.01f)
        assertEquals(areaH - zoomH, flippedZoomY, 0.01f)

        // 7. Sub-pixel rounding (-0.4px) and tall/short bottom alignment still stay side-by-side
        val tightAreaW = distW + zoomW + gap - 0.4f
        val tightDistX = tightAreaW - distW
        val (tightZoomX, tightZoomY) = RulerMath.resolveNonOverlappingPosition(
            desiredX = 0f,
            desiredY = areaH - zoomH - 22f,
            panelW = zoomW,
            panelH = zoomH,
            fixedX = tightDistX,
            fixedY = areaH - distH,
            fixedW = distW,
            fixedH = distH,
            areaW = tightAreaW,
            areaH = areaH,
            gapPx = gap
        )
        assertEquals(0f, tightZoomX, 0.01f)
        assertEquals(areaH - zoomH - 22f, tightZoomY, 0.01f)
    }
}
