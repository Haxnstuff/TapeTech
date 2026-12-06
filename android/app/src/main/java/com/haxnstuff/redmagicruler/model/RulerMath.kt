package com.haxnstuff.redmagicruler.model

import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

object RulerMath {
    const val MIN_ZOOM = 0.5f
    const val MAX_ZOOM = 25.0f
    val ZOOM_STOPS = listOf(0.5f, 1.0f, 2.0f, 4.0f, 8.0f, 12.0f, 16.0f, 20.0f, 25.0f)

    fun detailTierForZoom(zoomLevel: Float): ZoomDetailTier = when {
        zoomLevel < 0.85f -> ZoomDetailTier.COARSE
        zoomLevel < 1.75f -> ZoomDetailTier.STANDARD
        else -> ZoomDetailTier.FINE
    }

    fun nextZoomIn(current: Float): Float {
        return ZOOM_STOPS.firstOrNull { it > current + 0.05f } ?: MAX_ZOOM
    }

    fun nextZoomOut(current: Float): Float {
        return ZOOM_STOPS.lastOrNull { it < current - 0.05f } ?: MIN_ZOOM
    }

    fun originYpx(
        canvasHeightPx: Float,
        pxPerMm: Double,
        originMode: OriginMode
    ): Float = when (originMode) {
        OriginMode.TOP_MARGIN -> (DisplayCalibrationEngine.TOP_MARGIN_MM * pxPerMm).toFloat()
        OriginMode.TOP_FLUSH -> 0f
        OriginMode.BOTTOM_TABLETOP -> {
            canvasHeightPx + (DisplayCalibrationEngine.BOTTOM_BEZEL_MM * pxPerMm).toFloat()
        }
    }

    fun mmToPixelY(
        mm: Double,
        canvasHeightPx: Float,
        pxPerMm: Double,
        originMode: OriginMode
    ): Float {
        val origin = originYpx(canvasHeightPx, pxPerMm, originMode).toDouble()
        return when (originMode) {
            OriginMode.TOP_MARGIN, OriginMode.TOP_FLUSH -> (origin + mm * pxPerMm).toFloat()
            OriginMode.BOTTOM_TABLETOP -> (origin - mm * pxPerMm).toFloat()
        }
    }

    fun pixelYToMm(
        yPx: Float,
        canvasHeightPx: Float,
        pxPerMm: Double,
        originMode: OriginMode
    ): Double {
        if (pxPerMm <= 0.0) return 0.0
        val origin = originYpx(canvasHeightPx, pxPerMm, originMode).toDouble()
        return when (originMode) {
            OriginMode.TOP_MARGIN, OriginMode.TOP_FLUSH -> (yPx.toDouble() - origin) / pxPerMm
            OriginMode.BOTTOM_TABLETOP -> (origin - yPx.toDouble()) / pxPerMm
        }
    }

    /**
     * Generates edge ruler ticks strictly at 1:1 true real-world pixel coordinates.
     * [zoomLevel] only controls subdivision density (0.5mm / 1/32" visibility), never scale.
     */
    fun generateEdgeTicks(
        canvasHeightPx: Float,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        zoomLevel: Float
    ): List<TickMark> {
        if (canvasHeightPx <= 0f || calibration.pxPerMm <= 0.0) return emptyList()

        val tier = detailTierForZoom(zoomLevel)
        val pxPerMm = calibration.pxPerMm

        val topMm = pixelYToMm(0f, canvasHeightPx, pxPerMm, originMode)
        val bottomMm = pixelYToMm(canvasHeightPx, canvasHeightPx, pxPerMm, originMode)
        val minVisibleMm = maxOf(0.0, minOf(topMm, bottomMm))
        val maxVisibleMm = maxOf(topMm, bottomMm)
        if (maxVisibleMm < 0.0) return emptyList()

        return when (unitSystem) {
            UnitSystem.METRIC -> generateMetricEdgeTicks(
                minVisibleMm = minVisibleMm,
                maxVisibleMm = maxVisibleMm,
                canvasHeightPx = canvasHeightPx,
                pxPerMm = pxPerMm,
                originMode = originMode,
                tier = tier
            )

            UnitSystem.IMPERIAL -> generateImperialEdgeTicks(
                minVisibleMm = minVisibleMm,
                maxVisibleMm = maxVisibleMm,
                canvasHeightPx = canvasHeightPx,
                pxPerMm = pxPerMm,
                originMode = originMode,
                tier = tier
            )
        }
    }

    private fun generateMetricEdgeTicks(
        minVisibleMm: Double,
        maxVisibleMm: Double,
        canvasHeightPx: Float,
        pxPerMm: Double,
        originMode: OriginMode,
        tier: ZoomDetailTier
    ): List<TickMark> {
        val (stepMm, unitsPerCm) = when (tier) {
            ZoomDetailTier.COARSE -> 5.0 to 2
            ZoomDetailTier.STANDARD -> 1.0 to 10
            ZoomDetailTier.FINE -> 0.5 to 20
        }

        val startIndex = ceil((minVisibleMm - 1e-6) / stepMm).toInt().coerceAtLeast(0)
        val endIndex = floor((maxVisibleMm + 1e-6) / stepMm).toInt()
        if (endIndex < startIndex) return emptyList()

        val ticks = ArrayList<TickMark>(endIndex - startIndex + 1)
        val halfCmUnits = unitsPerCm / 2
        val oneMmUnits = when (tier) {
            ZoomDetailTier.FINE -> 2
            else -> 1
        }

        for (index in startIndex..endIndex) {
            val valueMm = index * stepMm
            val posPx = mmToPixelY(valueMm, canvasHeightPx, pxPerMm, originMode)
            if (posPx < -2f || posPx > canvasHeightPx + 2f) continue

            val level = when {
                index % unitsPerCm == 0 -> TickLevel.MAJOR
                index % halfCmUnits == 0 -> TickLevel.HALF
                tier == ZoomDetailTier.FINE && index % oneMmUnits != 0 -> TickLevel.ULTRA_FINE
                else -> TickLevel.MINOR
            }
            val label = if (level == TickLevel.MAJOR) {
                (index / unitsPerCm).toString()
            } else {
                null
            }
            ticks.add(TickMark(positionPx = posPx, valueMm = valueMm, level = level, label = label))
        }
        return ticks
    }

    private fun generateImperialEdgeTicks(
        minVisibleMm: Double,
        maxVisibleMm: Double,
        canvasHeightPx: Float,
        pxPerMm: Double,
        originMode: OriginMode,
        tier: ZoomDetailTier
    ): List<TickMark> {
        val denom = when (tier) {
            ZoomDetailTier.COARSE -> 4
            ZoomDetailTier.STANDARD -> 16
            ZoomDetailTier.FINE -> 32
        }

        val minInches = minVisibleMm / DisplayCalibrationEngine.MM_PER_INCH
        val maxInches = maxVisibleMm / DisplayCalibrationEngine.MM_PER_INCH

        val startIndex = ceil((minInches - 1e-6) * denom).toInt().coerceAtLeast(0)
        val endIndex = floor((maxInches + 1e-6) * denom).toInt()
        if (endIndex < startIndex) return emptyList()

        val ticks = ArrayList<TickMark>(endIndex - startIndex + 1)
        for (index in startIndex..endIndex) {
            val valueInches = index.toDouble() / denom
            val valueMm = valueInches * DisplayCalibrationEngine.MM_PER_INCH
            val posPx = mmToPixelY(valueMm, canvasHeightPx, pxPerMm, originMode)
            if (posPx < -2f || posPx > canvasHeightPx + 2f) continue

            val level = imperialTickLevel(index, denom)
            val label = when (level) {
                TickLevel.MAJOR -> (index / denom).toString()
                TickLevel.HALF -> if (tier != ZoomDetailTier.COARSE) {
                    val whole = index / denom
                    if (whole == 0) "1/2" else "$whole 1/2"
                } else {
                    null
                }
                else -> null
            }
            ticks.add(TickMark(positionPx = posPx, valueMm = valueMm, level = level, label = label))
        }
        return ticks
    }

    private fun imperialTickLevel(index: Int, denom: Int): TickLevel {
        if (index % denom == 0) return TickLevel.MAJOR
        val halfStep = denom / 2
        if (halfStep > 0 && index % halfStep == 0) return TickLevel.HALF
        val quarterStep = denom / 4
        if (quarterStep > 0 && index % quarterStep == 0) return TickLevel.QUARTER
        val eighthStep = denom / 8
        if (eighthStep > 0 && index % eighthStep == 0) return TickLevel.MINOR
        val sixteenthStep = denom / 16
        if (sixteenthStep > 0 && index % sixteenthStep == 0) return TickLevel.ULTRA_FINE
        return TickLevel.MICRO
    }

    fun imperialLoupeDenominator(zoomLevel: Float): Int {
        val effectiveZoom = zoomLevel.coerceIn(MIN_ZOOM, MAX_ZOOM)
        return when {
            effectiveZoom >= 16.0f -> 256
            effectiveZoom >= 8.0f -> 128
            effectiveZoom >= 3.0f -> 64
            effectiveZoom >= 1.75f -> 32
            else -> 16
        }
    }

    fun loupeTickStepMm(unitSystem: UnitSystem, zoomLevel: Float): Double {
        val effectiveZoom = zoomLevel.coerceIn(MIN_ZOOM, MAX_ZOOM).toDouble()
        return when (unitSystem) {
            UnitSystem.METRIC -> when {
                effectiveZoom >= 12.0 -> 0.05
                effectiveZoom >= 2.5 -> 0.1
                else -> 0.5
            }
            UnitSystem.IMPERIAL -> {
                DisplayCalibrationEngine.MM_PER_INCH / imperialLoupeDenominator(zoomLevel).toDouble()
            }
        }
    }

    /**
     * Generates optically magnified ticks for the precision Loupe viewport centered on [centerMm].
     * Emits up to 0.05 mm (Metric) or 1/256 in (Imperial) subdivisions depending on zoom level.
     */
    fun generateLoupeTicks(
        centerMm: Double,
        loupeHeightPx: Float,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        zoomLevel: Float
    ): List<LoupeTick> {
        if (loupeHeightPx <= 0f || calibration.pxPerMm <= 0.0) return emptyList()
        val effectiveZoom = zoomLevel.coerceIn(MIN_ZOOM, MAX_ZOOM).toDouble()
        val zoomedPxPerMm = calibration.pxPerMm * effectiveZoom
        val halfSpanMm = (loupeHeightPx / 2.0) / zoomedPxPerMm
        val minMm = maxOf(0.0, centerMm - halfSpanMm)
        val maxMm = centerMm + halfSpanMm
        if (maxMm < 0.0) return emptyList()

        val directionSign = when (originMode) {
            OriginMode.TOP_MARGIN, OriginMode.TOP_FLUSH -> 1.0
            OriginMode.BOTTOM_TABLETOP -> -1.0
        }

        return when (unitSystem) {
            UnitSystem.METRIC -> {
                val stepMm = loupeTickStepMm(UnitSystem.METRIC, zoomLevel)
                val unitsPerCm = (10.0 / stepMm).roundToInt()
                val unitsPer5Mm = (5.0 / stepMm).roundToInt()
                val unitsPer1Mm = (1.0 / stepMm).roundToInt()
                val unitsPerHalfMm = (0.5 / stepMm).roundToInt().coerceAtLeast(1)
                val unitsPer02Mm = (0.2 / stepMm).roundToInt().coerceAtLeast(1)
                val unitsPer01Mm = (0.1 / stepMm).roundToInt().coerceAtLeast(1)

                val startIndex = ceil((minMm - 1e-6) / stepMm).toInt().coerceAtLeast(0)
                val endIndex = floor((maxMm + 1e-6) / stepMm).toInt()
                val result = ArrayList<LoupeTick>()
                for (index in startIndex..endIndex) {
                    val valueMm = index * stepMm
                    val offsetPx = ((valueMm - centerMm) * zoomedPxPerMm * directionSign).toFloat()
                    if (abs(offsetPx) > loupeHeightPx / 2f + 2f) continue

                    val level = when {
                        index % unitsPerCm == 0 -> TickLevel.MAJOR
                        index % unitsPer5Mm == 0 -> TickLevel.HALF
                        index % unitsPer1Mm == 0 -> TickLevel.QUARTER
                        stepMm <= 0.1 && index % unitsPerHalfMm == 0 -> TickLevel.MINOR
                        stepMm < 0.1 && index % unitsPer01Mm == 0 -> TickLevel.ULTRA_FINE
                        stepMm < 0.5 -> TickLevel.MICRO
                        else -> TickLevel.MINOR
                    }
                    val label = when {
                        index % unitsPerCm == 0 -> "${index / unitsPerCm} cm"
                        index % unitsPer1Mm == 0 && effectiveZoom >= 2.0 -> "${index / unitsPer1Mm}"
                        stepMm <= 0.1 && index % unitsPerHalfMm == 0 && effectiveZoom >= 8.0 ->
                            String.format(Locale.US, "%.1f", valueMm)
                        stepMm <= 0.1 && index % unitsPer02Mm == 0 && effectiveZoom >= 14.0 ->
                            String.format(Locale.US, "%.1f", valueMm)
                        stepMm <= 0.1 && index % unitsPer01Mm == 0 && effectiveZoom >= 20.0 ->
                            String.format(Locale.US, "%.1f", valueMm)
                        else -> null
                    }
                    result.add(
                        LoupeTick(
                            offsetPx = offsetPx,
                            valueInUnit = valueMm,
                            level = level,
                            label = label
                        )
                    )
                }
                result
            }

            UnitSystem.IMPERIAL -> {
                val denom = imperialLoupeDenominator(zoomLevel)
                val minIn = minMm / DisplayCalibrationEngine.MM_PER_INCH
                val maxIn = maxMm / DisplayCalibrationEngine.MM_PER_INCH
                val startIndex = ceil((minIn - 1e-6) * denom).toInt().coerceAtLeast(0)
                val endIndex = floor((maxIn + 1e-6) * denom).toInt()
                val result = ArrayList<LoupeTick>()
                for (index in startIndex..endIndex) {
                    val valueIn = index.toDouble() / denom
                    val valueMm = valueIn * DisplayCalibrationEngine.MM_PER_INCH
                    val offsetPx = ((valueMm - centerMm) * zoomedPxPerMm * directionSign).toFloat()
                    if (abs(offsetPx) > loupeHeightPx / 2f + 2f) continue

                    val level = when {
                        index % denom == 0 -> TickLevel.MAJOR
                        index % (denom / 2) == 0 -> TickLevel.HALF
                        index % (denom / 4) == 0 -> TickLevel.QUARTER
                        index % (denom / 8) == 0 -> TickLevel.MINOR
                        denom >= 16 && index % (denom / 16) == 0 -> TickLevel.MINOR
                        denom >= 32 && index % (denom / 32) == 0 -> TickLevel.ULTRA_FINE
                        else -> TickLevel.MICRO
                    }
                    val label = when {
                        index % denom == 0 -> "${index / denom}\""
                        denom >= 8 && index % (denom / 4) == 0 -> formatImperialFraction(valueIn, 4)
                        denom >= 16 && index % (denom / 8) == 0 && effectiveZoom >= 3.0 ->
                            formatImperialFraction(valueIn, 8)
                        denom >= 32 && index % (denom / 16) == 0 && effectiveZoom >= 6.0 ->
                            formatImperialFraction(valueIn, 16)
                        denom >= 64 && index % (denom / 32) == 0 && effectiveZoom >= 12.0 ->
                            formatImperialFraction(valueIn, 32)
                        denom >= 128 && index % (denom / 64) == 0 && effectiveZoom >= 16.0 ->
                            formatImperialFraction(valueIn, 64)
                        denom >= 256 && index % (denom / 128) == 0 && effectiveZoom >= 20.0 ->
                            formatImperialFraction(valueIn, 128)
                        else -> null
                    }
                    result.add(
                        LoupeTick(
                            offsetPx = offsetPx,
                            valueInUnit = valueIn,
                            level = level,
                            label = label
                        )
                    )
                }
                result
            }
        }
    }

    /**
     * Snaps an accumulated [rawTargetPx] position during zoom-panel scrolling onto the nearest
     * visible loupe tick mark, returning `(snappedPx, clampedRawPx)`.
     */
    fun snapZoomDragToLoupeTick(
        rawTargetPx: Float,
        canvasHeightPx: Float,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        zoomLevel: Float
    ): Pair<Float, Float> {
        if (canvasHeightPx <= 0f || calibration.pxPerMm <= 0.0) {
            return rawTargetPx to rawTargetPx
        }
        val pxPerMm = calibration.pxPerMm
        val stepMm = loupeTickStepMm(unitSystem, zoomLevel)
        val topMm = pixelYToMm(0f, canvasHeightPx, pxPerMm, originMode)
        val bottomMm = pixelYToMm(canvasHeightPx, canvasHeightPx, pxPerMm, originMode)
        val minVisibleMm = maxOf(0.0, minOf(topMm, bottomMm))
        val maxVisibleMm = maxOf(topMm, bottomMm)
        val minIndex = ceil((minVisibleMm - 1e-6) / stepMm).toInt().coerceAtLeast(0)
        val maxIndex = floor((maxVisibleMm + 1e-6) / stepMm).toInt()
        if (maxIndex < minIndex) {
            val clamped = rawTargetPx.coerceIn(0f, canvasHeightPx)
            return clamped to clamped
        }

        val minTickPx = mmToPixelY(minIndex * stepMm, canvasHeightPx, pxPerMm, originMode)
            .coerceIn(0f, canvasHeightPx)
        val maxTickPx = mmToPixelY(maxIndex * stepMm, canvasHeightPx, pxPerMm, originMode)
            .coerceIn(0f, canvasHeightPx)
        val lowPx = minOf(minTickPx, maxTickPx)
        val highPx = maxOf(minTickPx, maxTickPx)
        val clampedRawPx = rawTargetPx.coerceIn(lowPx, highPx)

        val rawMm = pixelYToMm(clampedRawPx, canvasHeightPx, pxPerMm, originMode)
        val snappedIndex = (rawMm / stepMm).roundToInt().coerceIn(minIndex, maxIndex)
        val snappedPx = mmToPixelY(snappedIndex * stepMm, canvasHeightPx, pxPerMm, originMode)
            .coerceIn(0f, canvasHeightPx)
        return snappedPx to clampedRawPx
    }

    fun formatMetricPrimary(mm: Double, highPrecision: Boolean): String {
        val cm = abs(mm) / 10.0
        val sign = if (mm < -0.005) "-" else ""
        return if (highPrecision) {
            String.format(Locale.US, "%s%.3f cm", sign, cm)
        } else {
            String.format(Locale.US, "%s%.2f cm", sign, cm)
        }
    }

    fun formatMetricSecondary(mm: Double, highPrecision: Boolean): String {
        val absMm = abs(mm)
        val sign = if (mm < -0.005) "-" else ""
        return if (highPrecision) {
            String.format(Locale.US, "%s%.2f mm", sign, absMm)
        } else {
            String.format(Locale.US, "%s%.1f mm", sign, absMm)
        }
    }

    fun formatImperialFraction(inches: Double, denominator: Int = 16): String {
        val safeDenom = denominator.coerceAtLeast(1)
        val sign = if (inches < -1e-5) "-" else ""
        val absInches = abs(inches)
        val totalTicks = (absInches * safeDenom).roundToInt()
        val whole = totalTicks / safeDenom
        val remainder = totalTicks % safeDenom
        if (remainder == 0) {
            return "$sign$whole\""
        }
        val divisor = gcd(remainder, safeDenom)
        val num = remainder / divisor
        val den = safeDenom / divisor
        return if (whole == 0) {
            "$sign$num/$den\""
        } else {
            "$sign$whole $num/$den\""
        }
    }

    fun formatImperialDecimal(inches: Double): String {
        return String.format(Locale.US, "%.3f in", inches)
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = abs(a)
        var y = abs(b)
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0) 1 else x
    }

    /**
     * Maps raw Android OrientationEventListener degrees (0..359 CW, or -1 when flat)
     * to a cardinal UI counter-rotation in {0, 90, 180, 270} with hysteresis.
     */
    fun snapOrientationToPanelRotation(sensorDegrees: Int, currentUiRotationMod360: Int): Int {
        val normalizedCurrent = (((currentUiRotationMod360 % 360) + 360) % 360).let {
            (((it + 45) / 90) % 4) * 90
        }
        if (sensorDegrees < 0) return normalizedCurrent

        val normalizedSensor = ((sensorDegrees % 360) + 360) % 360
        val currentSensorTarget = (360 - normalizedCurrent) % 360
        val rawDiff = abs(normalizedSensor - currentSensorTarget)
        val dist = minOf(rawDiff, 360 - rawDiff)
        if (dist <= 58) return normalizedCurrent

        val snappedSensor = (((normalizedSensor + 45) / 90) % 4) * 90
        return (360 - snappedSensor) % 360
    }

    /**
     * Adjusts [currentTargetDeg] by the shortest signed delta [-180, 180] to reach
     * [nextUiRotationMod360] without spinning the long way around 360°.
     */
    fun shortestTargetAngle(currentTargetDeg: Float, nextUiRotationMod360: Int): Float {
        val currentMod = ((currentTargetDeg % 360f) + 360f) % 360f
        val nextMod = ((nextUiRotationMod360 % 360) + 360) % 360
        var delta = (nextMod - currentMod + 540f) % 360f - 180f
        if (delta >= 180f) delta -= 360f
        return currentTargetDeg + delta
    }

    /**
     * Computes the axis-aligned bounding box size `(rotW, rotH)` of a [width] × [height]
     * rectangle rotated by [degrees].
     */
    fun rotatedBoundsSize(width: Float, height: Float, degrees: Float): Pair<Float, Float> {
        val rad = degrees * PI / 180.0
        val absCos = abs(cos(rad)).toFloat()
        val absSin = abs(sin(rad)).toFloat()
        val rotW = width * absCos + height * absSin
        val rotH = width * absSin + height * absCos
        return rotW to rotH
    }

    /**
     * Smoothly interpolates layout footprint between `(width, height)` at 0°/180° and
     * `(height, width)` at 90°/270° without expanding mid-tilt bounding boxes.
     */
    fun interpolatedRotatedLayoutSize(width: Float, height: Float, degrees: Float): Pair<Float, Float> {
        val rad = degrees * PI / 180.0
        val s = sin(rad)
        val sidewaysFraction = (s * s).toFloat()
        val layoutW = width * (1f - sidewaysFraction) + height * sidewaysFraction
        val layoutH = height * (1f - sidewaysFraction) + width * sidewaysFraction
        return layoutW to layoutH
    }

    /**
     * Translates both A and B lines together by [deltaY] while preserving their exact spacing
     * when either line reaches the top (`0f`) or bottom (`maxHeightPx`) canvas boundary.
     */
    fun shiftTwoPointSpan(
        line1Px: Float,
        line2Px: Float,
        deltaY: Float,
        maxHeightPx: Float
    ): Pair<Float, Float> {
        if (maxHeightPx <= 0f) return line1Px to line2Px
        val minLine = minOf(line1Px, line2Px)
        val maxLine = maxOf(line1Px, line2Px)
        val clampedDelta = deltaY.coerceIn(-minLine, maxHeightPx - maxLine)
        return (line1Px + clampedDelta).coerceIn(0f, maxHeightPx) to
            (line2Px + clampedDelta).coerceIn(0f, maxHeightPx)
    }

    /**
     * Distinguishes a two-finger parallel vertical drag from a pinch-to-zoom gesture.
     */
    fun classifyTwoFingerGesture(
        cumDy1: Float,
        cumDy2: Float,
        totalPanY: Float,
        totalSpanDelta: Float,
        thresholdPx: Float
    ): TwoFingerGestureMode {
        if (maxOf(totalPanY, totalSpanDelta) < thresholdPx) {
            return TwoFingerGestureMode.UNDECIDED
        }
        val sameYDirection = (cumDy1 > 1f && cumDy2 > 1f) || (cumDy1 < -1f && cumDy2 < -1f)
        return if (sameYDirection && totalPanY >= totalSpanDelta * 0.85f) {
            TwoFingerGestureMode.PAN_BOTH_LINES
        } else {
            TwoFingerGestureMode.ZOOM
        }
    }

    fun nearestPanelCorner(
        centerX: Float,
        centerY: Float,
        screenWidth: Float,
        screenHeight: Float
    ): PanelCorner {
        val isRight = centerX >= screenWidth / 2f
        val isBottom = centerY >= screenHeight / 2f
        return when {
            !isRight && !isBottom -> PanelCorner.TOP_LEFT
            isRight && !isBottom -> PanelCorner.TOP_RIGHT
            !isRight && isBottom -> PanelCorner.BOTTOM_LEFT
            else -> PanelCorner.BOTTOM_RIGHT
        }
    }

    fun resolvePanelPositionPx(
        pos: PanelPosition,
        panelW: Float,
        panelH: Float,
        areaW: Float,
        areaH: Float
    ): Pair<Float, Float> {
        val maxX = (areaW - panelW).coerceAtLeast(0f)
        val maxY = (areaH - panelH).coerceAtLeast(0f)
        return when (pos.snappedCorner) {
            PanelCorner.TOP_LEFT -> 0f to 0f
            PanelCorner.TOP_RIGHT -> maxX to 0f
            PanelCorner.BOTTOM_LEFT -> 0f to maxY
            PanelCorner.BOTTOM_RIGHT -> maxX to maxY
            null -> (pos.xFraction.coerceIn(0f, 1f) * maxX) to (pos.yFraction.coerceIn(0f, 1f) * maxY)
        }
    }

    fun detectCornerSnap(
        x: Float,
        y: Float,
        maxX: Float,
        maxY: Float,
        snapThresholdPx: Float
    ): PanelCorner? {
        val snapX = if (maxX > 1f) minOf(snapThresholdPx, maxX * 0.22f) else snapThresholdPx
        val snapY = if (maxY > 1f) minOf(snapThresholdPx, maxY * 0.22f) else snapThresholdPx
        val corners = listOf(
            PanelCorner.TOP_LEFT to (0f to 0f),
            PanelCorner.TOP_RIGHT to (maxX to 0f),
            PanelCorner.BOTTOM_LEFT to (0f to maxY),
            PanelCorner.BOTTOM_RIGHT to (maxX to maxY)
        )
        return corners
            .filter { (_, pt) -> abs(x - pt.first) <= snapX && abs(y - pt.second) <= snapY }
            .minByOrNull { (_, pt) -> hypot(x - pt.first, y - pt.second) }
            ?.first
    }

    fun adjacentPanelDockCandidates(
        panelW: Float,
        panelH: Float,
        fixedX: Float,
        fixedY: Float,
        fixedW: Float,
        fixedH: Float,
        areaW: Float,
        areaH: Float,
        gapPx: Float
    ): List<PanelDockCandidate> {
        val maxX = (areaW - panelW).coerceAtLeast(0f)
        val maxY = (areaH - panelH).coerceAtLeast(0f)
        val eps = 0.5f

        val anchorInBottomHalf = (fixedY + fixedH / 2f) >= areaH / 2f
        val dockY = if (anchorInBottomHalf) {
            (fixedY + fixedH - panelH).coerceIn(0f, maxY)
        } else {
            fixedY.coerceIn(0f, maxY)
        }

        val candidates = ArrayList<PanelDockCandidate>(2)
        val leftX = fixedX - gapPx - panelW
        if (leftX >= -eps) {
            candidates.add(PanelDockCandidate(PanelDockSide.LEFT, leftX.coerceIn(0f, maxX), dockY))
        }
        val rightX = fixedX + fixedW + gapPx
        if (rightX <= maxX + eps) {
            candidates.add(PanelDockCandidate(PanelDockSide.RIGHT, rightX.coerceIn(0f, maxX), dockY))
        }
        return candidates
    }

    fun detectAdjacentPanelDock(
        x: Float,
        y: Float,
        panelW: Float,
        panelH: Float,
        fixedX: Float,
        fixedY: Float,
        fixedW: Float,
        fixedH: Float,
        areaW: Float,
        areaH: Float,
        gapPx: Float,
        snapThresholdPx: Float
    ): PanelDockCandidate? {
        val candidates = adjacentPanelDockCandidates(
            panelW = panelW,
            panelH = panelH,
            fixedX = fixedX,
            fixedY = fixedY,
            fixedW = fixedW,
            fixedH = fixedH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gapPx
        )
        if (candidates.isEmpty()) return null

        val dockThresholdX = snapThresholdPx * 1.35f
        val dockThresholdY = snapThresholdPx * 1.5f
        val directMatch = candidates
            .filter { cand ->
                abs(x - cand.x) <= dockThresholdX && abs(y - cand.y) <= dockThresholdY
            }
            .minByOrNull { cand -> hypot(x - cand.x, y - cand.y) }
        if (directMatch != null) return directMatch

        val eps = 0.5f
        val overlapsHorizontally = x < fixedX + fixedW + gapPx - eps &&
            x + panelW + gapPx - eps > fixedX
        val verticalOverlap = minOf(y + panelH, fixedY + fixedH) - maxOf(y, fixedY)
        val minPanelH = minOf(panelH, fixedH).coerceAtLeast(1f)
        val nearDockBand = candidates.any { abs(y - it.y) <= dockThresholdY }
        if (overlapsHorizontally && (verticalOverlap >= minPanelH * 0.4f || nearDockBand)) {
            return candidates.minByOrNull { cand -> hypot(x - cand.x, y - cand.y) }
        }

        return null
    }

    fun resolveDockedPanelPosition(
        pos: PanelPosition,
        panelW: Float,
        panelH: Float,
        fixedX: Float,
        fixedY: Float,
        fixedW: Float,
        fixedH: Float,
        areaW: Float,
        areaH: Float,
        gapPx: Float
    ): Pair<Float, Float> {
        val preferredSide = pos.dockedSide
        if (preferredSide != null) {
            val candidates = adjacentPanelDockCandidates(
                panelW = panelW,
                panelH = panelH,
                fixedX = fixedX,
                fixedY = fixedY,
                fixedW = fixedW,
                fixedH = fixedH,
                areaW = areaW,
                areaH = areaH,
                gapPx = gapPx
            )
            val exact = candidates.firstOrNull { it.side == preferredSide }
            if (exact != null) return exact.x to exact.y
            val opposite = candidates.firstOrNull()
            if (opposite != null) return opposite.x to opposite.y
        }

        val (rawX, rawY) = resolvePanelPositionPx(pos, panelW, panelH, areaW, areaH)
        return resolveNonOverlappingPosition(
            desiredX = rawX,
            desiredY = rawY,
            panelW = panelW,
            panelH = panelH,
            fixedX = fixedX,
            fixedY = fixedY,
            fixedW = fixedW,
            fixedH = fixedH,
            areaW = areaW,
            areaH = areaH,
            gapPx = gapPx
        )
    }

    fun resolveNonOverlappingPosition(
        desiredX: Float,
        desiredY: Float,
        panelW: Float,
        panelH: Float,
        fixedX: Float,
        fixedY: Float,
        fixedW: Float,
        fixedH: Float,
        areaW: Float,
        areaH: Float,
        gapPx: Float
    ): Pair<Float, Float> {
        val maxX = (areaW - panelW).coerceAtLeast(0f)
        val maxY = (areaH - panelH).coerceAtLeast(0f)
        val cx = desiredX.coerceIn(0f, maxX)
        val cy = desiredY.coerceIn(0f, maxY)

        val eps = 0.5f
        val overlaps = cx < fixedX + fixedW + gapPx - eps &&
            cx + panelW + gapPx - eps > fixedX &&
            cy < fixedY + fixedH + gapPx - eps &&
            cy + panelH + gapPx - eps > fixedY

        if (!overlaps) return cx to cy

        val horizontalCandidates = ArrayList<Pair<Float, Float>>(2)
        val leftX = fixedX - gapPx - panelW
        if (leftX >= -eps) horizontalCandidates.add(leftX.coerceIn(0f, maxX) to cy)
        val rightX = fixedX + fixedW + gapPx
        if (rightX <= maxX + eps) horizontalCandidates.add(rightX.coerceIn(0f, maxX) to cy)

        val verticalCandidates = ArrayList<Pair<Float, Float>>(2)
        val aboveY = fixedY - gapPx - panelH
        if (aboveY >= -eps) verticalCandidates.add(cx to aboveY.coerceIn(0f, maxY))
        val belowY = fixedY + fixedH + gapPx
        if (belowY <= maxY + eps) verticalCandidates.add(cx to belowY.coerceIn(0f, maxY))

        val verticalOverlap = minOf(cy + panelH, fixedY + fixedH) - maxOf(cy, fixedY)
        val minPanelH = minOf(panelH, fixedH).coerceAtLeast(1f)
        val topAligned = abs(cy - fixedY) <= maxOf(panelH, fixedH) * 0.5f
        val bottomAligned = abs((cy + panelH) - (fixedY + fixedH)) <= maxOf(panelH, fixedH) * 0.5f

        if (horizontalCandidates.isNotEmpty() &&
            (verticalOverlap >= minPanelH * 0.35f || topAligned || bottomAligned)
        ) {
            return horizontalCandidates.minBy { (candX, candY) -> hypot(candX - cx, candY - cy) }
        }

        val allCandidates = horizontalCandidates + verticalCandidates
        if (allCandidates.isNotEmpty()) {
            return allCandidates.minBy { (candX, candY) -> hypot(candX - cx, candY - cy) }
        }
        val fallbackY = if (fixedY > areaH - (fixedY + fixedH)) 0f else maxY
        return cx to fallbackY
    }

    /**
     * Returns [MarkingHaptic.FULL] or [MarkingHaptic.HALF] only when moving from [prevMm] to
     * [nextMm] crosses a full unit (1 cm / 1 in) or half unit (5 mm / 0.5 in) mark.
     */
    fun detectFullOrHalfMarkingCrossing(
        prevMm: Double,
        nextMm: Double,
        unitSystem: UnitSystem
    ): MarkingHaptic {
        val halfStepMm = when (unitSystem) {
            UnitSystem.METRIC -> 5.0
            UnitSystem.IMPERIAL -> DisplayCalibrationEngine.MM_PER_INCH / 2.0
        }
        val prevIdx = floor((prevMm + 1e-4) / halfStepMm).toInt()
        val nextIdx = floor((nextMm + 1e-4) / halfStepMm).toInt()
        if (prevIdx == nextIdx) return MarkingHaptic.NONE
        val low = minOf(prevIdx, nextIdx) + 1
        val high = maxOf(prevIdx, nextIdx)
        for (idx in low..high) {
            if (idx % 2 == 0) return MarkingHaptic.FULL
        }
        return MarkingHaptic.HALF
    }

    /**
     * Computes tilt degrees and normalized bubble position along the vertical edge ruler axis
     * from gravity/accelerometer vector `(gx, gy, gz)`.
     */
    fun computeBubbleLevelReading(gx: Float, gy: Float, gz: Float): BubbleLevelReading {
        val absGx = abs(gx)
        val absGy = abs(gy)
        val absGz = abs(gz)
        val isVerticalPlumb = absGy > maxOf(absGx, absGz)
        val tiltDegrees = if (isVerticalPlumb) {
            val verticalSign = if (gy >= 0f) 1.0 else -1.0
            Math.toDegrees(atan2(-gx.toDouble() * verticalSign, absGy.toDouble())).toFloat()
        } else {
            val perp = hypot(gx.toDouble(), gz.toDouble()).coerceAtLeast(0.001)
            Math.toDegrees(atan2(gy.toDouble(), perp)).toFloat()
        }
        val clampedTilt = tiltDegrees.coerceIn(-45f, 45f)
        val bubbleNormalized = (-clampedTilt / 12f).coerceIn(-1f, 1f)
        return BubbleLevelReading(
            tiltDegrees = clampedTilt,
            bubbleNormalized = bubbleNormalized,
            isLevel = abs(clampedTilt) <= 0.6f,
            isVerticalPlumb = isVerticalPlumb
        )
    }
}
