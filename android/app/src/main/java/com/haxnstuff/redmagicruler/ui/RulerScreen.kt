package com.haxnstuff.redmagicruler.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.OrientationEventListener
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.model.BubbleLevelReading
import com.haxnstuff.redmagicruler.model.DisplayCalibration
import com.haxnstuff.redmagicruler.model.MarkingHaptic
import com.haxnstuff.redmagicruler.model.MeasureMode
import com.haxnstuff.redmagicruler.model.OriginMode
import com.haxnstuff.redmagicruler.model.PanelCorner
import com.haxnstuff.redmagicruler.model.PanelDockCandidate
import com.haxnstuff.redmagicruler.model.PanelDockSide
import com.haxnstuff.redmagicruler.model.PanelPosition
import com.haxnstuff.redmagicruler.model.RulerEdge
import com.haxnstuff.redmagicruler.model.RulerMath
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.model.TickLevel
import com.haxnstuff.redmagicruler.model.TwoFingerGestureMode
import com.haxnstuff.redmagicruler.model.UnitSystem
import com.haxnstuff.redmagicruler.model.ZoomDetailTier
import com.haxnstuff.redmagicruler.ui.theme.LocalRulerColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class DraggablePanel {
    DISTANCE,
    ZOOM
}

private data class DevicePanelOrientation(
    val animatedRotation: Float,
    val isSideways: Boolean
)

private class PanelLayoutMetrics {
    var areaW: Float = 0f
    var areaH: Float = 0f
    var distX: Float = 0f
    var distY: Float = 0f
    var distW: Float = 0f
    var distH: Float = 0f
    var zoomX: Float = 0f
    var zoomY: Float = 0f
    var zoomW: Float = 0f
    var zoomH: Float = 0f
}

@Composable
fun RulerScreen(
    settings: RulerSettings,
    calibration: DisplayCalibration,
    measureMode: MeasureMode,
    onMeasureModeChange: (MeasureMode) -> Unit,
    zoomLevel: Float,
    onZoomLevelChange: (Float) -> Unit,
    line1Px: Float,
    onLine1PxChange: (Float) -> Unit,
    line2Px: Float,
    onLine2PxChange: (Float) -> Unit,
    activeLineIndex: Int,
    onActiveLineIndexChange: (Int) -> Unit,
    onCanvasHeightChange: (Float) -> Unit,
    onUpdateSettings: (RulerSettings) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDetailedView: () -> Unit
) {
    val colors = LocalRulerColors.current
    val haptics = rememberRulerHaptics()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val panelOrientation = rememberDevicePanelRotation()
    val panelRotation = panelOrientation.animatedRotation
    val isSideways = panelOrientation.isSideways
    val bubbleLevelReading = rememberBubbleLevelReading(enabled = settings.showBubbleLevel)
    val preferredZoomWidth by animateDpAsState(
        targetValue = if (isSideways) 176.dp else 132.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "zoom_panel_width"
    )

    var canvasSizePx by remember { mutableStateOf(Size.Zero) }
    var zoomPanelBounds by remember { mutableStateOf<Rect?>(null) }

    var movingPanel by remember { mutableStateOf<DraggablePanel?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredCorner by remember { mutableStateOf<PanelCorner?>(null) }
    var hoveredDockCandidate by remember { mutableStateOf<PanelDockCandidate?>(null) }
    var detailHoldProgress by remember { mutableFloatStateOf(0f) }
    var anchorPanel by remember { mutableStateOf(DraggablePanel.DISTANCE) }
    var zoomDragRawPx by remember { mutableFloatStateOf(Float.NaN) }
    val layoutMetrics = remember { PanelLayoutMetrics() }
    val snapThresholdPx = with(density) { 22.dp.toPx() }
    val panelGapPx = with(density) { 6.dp.toPx() }

    val currentSettings by rememberUpdatedState(settings)
    val currentCalibration by rememberUpdatedState(calibration)
    val currentCanvasHeight by rememberUpdatedState(canvasSizePx.height)
    val currentMeasureMode by rememberUpdatedState(measureMode)
    val currentZoom by rememberUpdatedState(zoomLevel)
    val currentLine1 by rememberUpdatedState(line1Px)
    val currentLine2 by rememberUpdatedState(line2Px)
    val currentActiveLineIndex by rememberUpdatedState(activeLineIndex)
    val currentOnZoomLevelChange by rememberUpdatedState(onZoomLevelChange)
    val currentOnLine1PxChange by rememberUpdatedState(onLine1PxChange)
    val currentOnLine2PxChange by rememberUpdatedState(onLine2PxChange)
    val currentOnActiveLineIndexChange by rememberUpdatedState(onActiveLineIndexChange)
    val currentOnUpdateSettings by rememberUpdatedState(onUpdateSettings)
    val currentOnOpenDetailedView by rememberUpdatedState(onOpenDetailedView)

    val line1Mm = remember(line1Px, canvasSizePx.height, calibration.pxPerMm, settings.originMode) {
        if (canvasSizePx.height > 0f) {
            RulerMath.pixelYToMm(line1Px, canvasSizePx.height, calibration.pxPerMm, settings.originMode)
        } else 0.0
    }
    val line2Mm = remember(line2Px, canvasSizePx.height, calibration.pxPerMm, settings.originMode) {
        if (canvasSizePx.height > 0f) {
            RulerMath.pixelYToMm(line2Px, canvasSizePx.height, calibration.pxPerMm, settings.originMode)
        } else 0.0
    }

    val measuredMm = remember(measureMode, line1Mm, line2Mm) {
        when (measureMode) {
            MeasureMode.SINGLE_ZERO -> line1Mm
            MeasureMode.TWO_POINT -> abs(line2Mm - line1Mm)
        }
    }

    val activeLinePx = if (measureMode == MeasureMode.TWO_POINT && activeLineIndex == 2) {
        line2Px
    } else {
        line1Px
    }
    val activeLineMm = if (measureMode == MeasureMode.TWO_POINT && activeLineIndex == 2) {
        line2Mm
    } else {
        line1Mm
    }

    val detailTier = remember(zoomLevel) { RulerMath.detailTierForZoom(zoomLevel) }
    val highPrecision = zoomLevel > 1.05f

    val primaryReadout = remember(measuredMm, settings.unitSystem, highPrecision, zoomLevel) {
        when (settings.unitSystem) {
            UnitSystem.METRIC -> RulerMath.formatMetricPrimary(measuredMm, highPrecision)
            UnitSystem.IMPERIAL -> {
                val inches = measuredMm / DisplayCalibrationEngine.MM_PER_INCH
                val denom = when {
                    zoomLevel >= 16.0f -> 256
                    zoomLevel >= 8.0f -> 128
                    zoomLevel >= 3.0f -> 64
                    zoomLevel >= 1.75f -> 32
                    zoomLevel < 0.85f -> 8
                    else -> 16
                }
                RulerMath.formatImperialFraction(inches, denom)
            }
        }
    }

    val secondaryReadout = remember(measuredMm, settings.unitSystem, highPrecision) {
        when (settings.unitSystem) {
            UnitSystem.METRIC -> RulerMath.formatMetricSecondary(measuredMm, highPrecision)
            UnitSystem.IMPERIAL -> {
                val inches = measuredMm / DisplayCalibrationEngine.MM_PER_INCH
                RulerMath.formatImperialDecimal(inches)
            }
        }
    }

    val edgeTicks = remember(
        canvasSizePx.height,
        calibration,
        settings.unitSystem,
        settings.originMode,
        zoomLevel
    ) {
        RulerMath.generateEdgeTicks(
            canvasHeightPx = canvasSizePx.height,
            calibration = calibration,
            unitSystem = settings.unitSystem,
            originMode = settings.originMode,
            zoomLevel = zoomLevel
        )
    }

    val tickTextStyle = remember(colors.tickMajor) {
        TextStyle(
            color = colors.tickMajor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum"
        )
    }
    val halfTickTextStyle = remember(colors.tickHalf) {
        TextStyle(
            color = colors.tickHalf,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum"
        )
    }
    val handleTextStyle = remember(colors.textPrimary) {
        TextStyle(
            color = colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum"
        )
    }

    val triggerTickHaptic: () -> Unit = { haptics.tick(currentSettings.hapticsEnabled) }
    val triggerMajorTickHaptic: () -> Unit = { haptics.majorTick(currentSettings.hapticsEnabled) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .onSizeChanged { intSize ->
                canvasSizePx = Size(intSize.width.toFloat(), intSize.height.toFloat())
                onCanvasHeightChange(intSize.height.toFloat())
            }
    ) {
        // 1:1 True-Scale Physical Ruler Canvas + Pinch & Drag Layer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        var wasMultiTouch = false
                        val draggingIndex = if (currentMeasureMode == MeasureMode.SINGLE_ZERO) {
                            1
                        } else {
                            if (abs(firstDown.position.y - currentLine1) <=
                                abs(firstDown.position.y - currentLine2)
                            ) {
                                1
                            } else {
                                2
                            }
                        }
                        currentOnActiveLineIndexChange(draggingIndex)
                        var localLine1 = currentLine1
                        var localLine2 = currentLine2

                        var twoFingerMode = TwoFingerGestureMode.UNDECIDED
                        var trackedPair: Pair<PointerId, PointerId>? = null
                        var pairStartP1 = Offset.Zero
                        var pairStartP2 = Offset.Zero
                        var pairStartSpan = 0f
                        var pairStartMidY = 0f
                        var prevPairMidY = 0f
                        val disambiguationSlop = (viewConfiguration.touchSlop * 0.75f).coerceAtLeast(10f)

                        do {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            val pressedCount = pressedChanges.size
                            if (pressedCount >= 2) {
                                wasMultiTouch = true

                                fun applyPinchZoom() {
                                    val zoomChange = event.calculateZoom()
                                    if (abs(zoomChange - 1f) > 0.002f) {
                                        val prevZoom = currentZoom
                                        val nextZoom = (prevZoom * zoomChange)
                                            .coerceIn(RulerMath.MIN_ZOOM, RulerMath.MAX_ZOOM)
                                        currentOnZoomLevelChange(nextZoom)
                                        event.changes.forEach { it.consume() }
                                    }
                                }

                                if (currentMeasureMode == MeasureMode.SINGLE_ZERO) {
                                    applyPinchZoom()
                                } else {
                                    val pair = trackedPair
                                    val p1 = pair?.let { idPair ->
                                        pressedChanges.firstOrNull { it.id == idPair.first }
                                    }
                                    val p2 = pair?.let { idPair ->
                                        pressedChanges.firstOrNull { it.id == idPair.second }
                                    }
                                    if (p1 == null || p2 == null) {
                                        val firstP = pressedChanges[0]
                                        val secondP = pressedChanges[1]
                                        trackedPair = firstP.id to secondP.id
                                        pairStartP1 = firstP.position
                                        pairStartP2 = secondP.position
                                        pairStartSpan = (firstP.position - secondP.position).getDistance()
                                        pairStartMidY = (firstP.position.y + secondP.position.y) / 2f
                                        prevPairMidY = pairStartMidY
                                        event.changes.forEach { it.consume() }
                                    } else {
                                        val currMidY = (p1.position.y + p2.position.y) / 2f
                                        val currSpan = (p1.position - p2.position).getDistance()

                                        if (twoFingerMode == TwoFingerGestureMode.UNDECIDED) {
                                            val cumDy1 = p1.position.y - pairStartP1.y
                                            val cumDy2 = p2.position.y - pairStartP2.y
                                            val totalPanY = abs(currMidY - pairStartMidY)
                                            val totalSpanDelta = abs(currSpan - pairStartSpan)
                                            twoFingerMode = RulerMath.classifyTwoFingerGesture(
                                                cumDy1 = cumDy1,
                                                cumDy2 = cumDy2,
                                                totalPanY = totalPanY,
                                                totalSpanDelta = totalSpanDelta,
                                                thresholdPx = disambiguationSlop
                                            )
                                            if (twoFingerMode == TwoFingerGestureMode.PAN_BOTH_LINES) {
                                                val maxH = currentCanvasHeight
                                                val initialDeltaY = currMidY - pairStartMidY
                                                if (maxH > 0f && abs(initialDeltaY) > 0.05f) {
                                                    val prevL1 = localLine1
                                                    val (nextL1, nextL2) = RulerMath.shiftTwoPointSpan(
                                                        line1Px = localLine1,
                                                        line2Px = localLine2,
                                                        deltaY = initialDeltaY,
                                                        maxHeightPx = maxH
                                                    )
                                                    localLine1 = nextL1
                                                    localLine2 = nextL2
                                                    currentOnLine1PxChange(nextL1)
                                                    currentOnLine2PxChange(nextL2)
                                                    emitCrossingStepHaptic(
                                                        prevPx = prevL1,
                                                        nextPx = nextL1,
                                                        canvasHeightPx = maxH,
                                                        calibration = currentCalibration,
                                                        unitSystem = currentSettings.unitSystem,
                                                        originMode = currentSettings.originMode,
                                                        onHalfTick = triggerTickHaptic,
                                                        onFullTick = triggerMajorTickHaptic
                                                    )
                                                }
                                                prevPairMidY = currMidY
                                            } else if (twoFingerMode == TwoFingerGestureMode.ZOOM) {
                                                applyPinchZoom()
                                            }
                                            event.changes.forEach { it.consume() }
                                        } else if (twoFingerMode == TwoFingerGestureMode.PAN_BOTH_LINES) {
                                            val deltaY = currMidY - prevPairMidY
                                            prevPairMidY = currMidY
                                            val maxH = currentCanvasHeight
                                            if (maxH > 0f && abs(deltaY) > 0.05f) {
                                                val prevL1 = localLine1
                                                val (nextL1, nextL2) = RulerMath.shiftTwoPointSpan(
                                                    line1Px = localLine1,
                                                    line2Px = localLine2,
                                                    deltaY = deltaY,
                                                    maxHeightPx = maxH
                                                )
                                                localLine1 = nextL1
                                                localLine2 = nextL2
                                                currentOnLine1PxChange(nextL1)
                                                currentOnLine2PxChange(nextL2)
                                                emitCrossingStepHaptic(
                                                    prevPx = prevL1,
                                                    nextPx = nextL1,
                                                    canvasHeightPx = maxH,
                                                    calibration = currentCalibration,
                                                    unitSystem = currentSettings.unitSystem,
                                                    originMode = currentSettings.originMode,
                                                    onHalfTick = triggerTickHaptic,
                                                    onFullTick = triggerMajorTickHaptic
                                                )
                                            }
                                            event.changes.forEach { it.consume() }
                                        } else {
                                            applyPinchZoom()
                                        }
                                    }
                                }
                            } else if (!wasMultiTouch && pressedCount == 1) {
                                val change = pressedChanges.first()
                                val deltaY = change.positionChange().y
                                val maxH = currentCanvasHeight
                                if (maxH > 0f && abs(deltaY) > 0.05f) {
                                    val prevPx = if (draggingIndex == 1) localLine1 else localLine2
                                    val updatedY = (prevPx + deltaY).coerceIn(0f, maxH)
                                    if (draggingIndex == 1) {
                                        localLine1 = updatedY
                                        currentOnLine1PxChange(updatedY)
                                    } else {
                                        localLine2 = updatedY
                                        currentOnLine2PxChange(updatedY)
                                    }

                                    emitCrossingStepHaptic(
                                        prevPx = prevPx,
                                        nextPx = updatedY,
                                        canvasHeightPx = maxH,
                                        calibration = currentCalibration,
                                        unitSystem = currentSettings.unitSystem,
                                        originMode = currentSettings.originMode,
                                        onHalfTick = triggerTickHaptic,
                                        onFullTick = triggerMajorTickHaptic
                                    )
                                    change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val majorLen = with(density) {
                (if (settings.rulerEdge == RulerEdge.BOTH) 26.dp else 32.dp).toPx()
            }
            val halfLen = with(density) {
                (if (settings.rulerEdge == RulerEdge.BOTH) 18.dp else 22.dp).toPx()
            }
            val quarterLen = with(density) { 16.dp.toPx() }
            val minorLen = with(density) { 12.dp.toPx() }
            val ultraFineLen = with(density) { 8.5.dp.toPx() }
            val microLen = with(density) { 6.dp.toPx() }
            val labelGap = with(density) { 6.dp.toPx() }

            val majorStroke = with(density) { 1.6.dp.toPx() }
            val halfStroke = with(density) { 1.25.dp.toPx() }
            val minorStroke = with(density) { 0.95.dp.toPx() }
            val fineStroke = with(density) { 0.7.dp.toPx() }

            // 1. Subtle horizontal drafting lines at Major increments (1 cm or 1")
            if (settings.showGridLines) {
                for (tick in edgeTicks) {
                    if (tick.level == TickLevel.MAJOR) {
                        drawLine(
                            color = colors.gridHairline,
                            start = Offset(0f, tick.positionPx),
                            end = Offset(w, tick.positionPx),
                            strokeWidth = 1f
                        )
                    }
                }
            }

            // 2. Zero datum guide line
            val originY = RulerMath.originYpx(h, calibration.pxPerMm, settings.originMode)
            if (originY in -2f..(h + 2f)) {
                val clampedOriginY = originY.coerceIn(1f, h - 1f)
                drawLine(
                    color = colors.accent.copy(alpha = 0.45f),
                    start = Offset(0f, clampedOriginY),
                    end = Offset(w, clampedOriginY),
                    strokeWidth = with(density) { 1.2.dp.toPx() },
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            // 3. Draw 1:1 true-scale edge ticks
            for (tick in edgeTicks) {
                val (len, stroke, color) = when (tick.level) {
                    TickLevel.MAJOR -> Triple(majorLen, majorStroke, colors.tickMajor)
                    TickLevel.HALF -> Triple(halfLen, halfStroke, colors.tickHalf)
                    TickLevel.QUARTER -> Triple(quarterLen, minorStroke, colors.tickMinor)
                    TickLevel.MINOR -> Triple(minorLen, minorStroke, colors.tickMinor)
                    TickLevel.ULTRA_FINE -> Triple(ultraFineLen, fineStroke, colors.tickFine)
                    TickLevel.MICRO -> Triple(microLen, fineStroke, colors.tickFine)
                }
                val y = tick.positionPx

                if (settings.rulerEdge == RulerEdge.LEFT || settings.rulerEdge == RulerEdge.BOTH) {
                    drawLine(
                        color = color,
                        start = Offset(0f, y),
                        end = Offset(len, y),
                        strokeWidth = stroke,
                        cap = StrokeCap.Butt
                    )
                }
                if (settings.rulerEdge == RulerEdge.RIGHT || settings.rulerEdge == RulerEdge.BOTH) {
                    drawLine(
                        color = color,
                        start = Offset(w, y),
                        end = Offset(w - len, y),
                        strokeWidth = stroke,
                        cap = StrokeCap.Butt
                    )
                }

                // Draw tick labels beside major / half marks, tilted to match device orientation
                val labelText = tick.label
                if (labelText != null) {
                    val style = if (tick.level == TickLevel.MAJOR) tickTextStyle else halfTickTextStyle
                    val layoutResult = textMeasurer.measure(labelText, style)
                    val tw = layoutResult.size.width.toFloat()
                    val th = layoutResult.size.height.toFloat()
                    val (rotW, rotH) = RulerMath.rotatedBoundsSize(tw, th, panelRotation)
                    val minCy = 4f + rotH / 2f
                    val maxCy = (h - 4f - rotH / 2f).coerceAtLeast(minCy)
                    val centerY = y.coerceIn(minCy, maxCy)

                    if (settings.rulerEdge == RulerEdge.LEFT || settings.rulerEdge == RulerEdge.BOTH) {
                        val leftCenterX = majorLen + labelGap + rotW / 2f
                        rotate(degrees = panelRotation, pivot = Offset(leftCenterX, centerY)) {
                            drawText(
                                textLayoutResult = layoutResult,
                                topLeft = Offset(leftCenterX - tw / 2f, centerY - th / 2f)
                            )
                        }
                    }
                    if (settings.rulerEdge == RulerEdge.RIGHT || settings.rulerEdge == RulerEdge.BOTH) {
                        val rightCenterX = w - majorLen - labelGap - rotW / 2f
                        rotate(degrees = panelRotation, pivot = Offset(rightCenterX, centerY)) {
                            drawText(
                                textLayoutResult = layoutResult,
                                topLeft = Offset(rightCenterX - tw / 2f, centerY - th / 2f)
                            )
                        }
                    }
                }
            }

            // 4. Two-point shaded measurement span
            if (measureMode == MeasureMode.TWO_POINT) {
                val topY = minOf(line1Px, line2Px)
                val bottomY = maxOf(line1Px, line2Px)
                drawRect(
                    color = colors.accentSoft,
                    topLeft = Offset(0f, topY),
                    size = Size(w, (bottomY - topY).coerceAtLeast(1f))
                )
            }

            // 5. Measurement hairlines extending flush to the glass edge
            val lineStroke = with(density) { 1.6.dp.toPx() }
            drawLine(
                color = colors.accent,
                start = Offset(0f, line1Px),
                end = Offset(w, line1Px),
                strokeWidth = lineStroke
            )

            // Draw Line 1 handle away from the measuring edge
            if (measureMode == MeasureMode.SINGLE_ZERO) {
                val circleRadius = with(density) { 12.dp.toPx() }
                val ringStroke = with(density) { 2.5.dp.toPx() }
                val centerX = when (settings.rulerEdge) {
                    RulerEdge.LEFT -> w - circleRadius - with(density) { 14.dp.toPx() }
                    RulerEdge.RIGHT -> circleRadius + with(density) { 14.dp.toPx() }
                    RulerEdge.BOTH -> w / 2f
                }
                val minCy = circleRadius + 4f
                val maxCy = (h - circleRadius - 4f).coerceAtLeast(minCy)
                val centerY = line1Px.coerceIn(minCy, maxCy)

                drawCircle(
                    color = colors.background,
                    radius = circleRadius,
                    center = Offset(centerX, centerY)
                )
                drawLine(
                    color = colors.accent,
                    start = Offset(centerX - circleRadius, centerY),
                    end = Offset(centerX + circleRadius, centerY),
                    strokeWidth = with(density) { 2.6.dp.toPx() },
                    cap = StrokeCap.Butt
                )
                drawCircle(
                    color = colors.accent,
                    radius = circleRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = ringStroke)
                )
                val dashHalfWidth = with(density) { 5.5.dp.toPx() }
                drawLine(
                    color = Color(0xFFF4F6FA),
                    start = Offset(centerX - dashHalfWidth, centerY),
                    end = Offset(centerX + dashHalfWidth, centerY),
                    strokeWidth = with(density) { 1.5.dp.toPx() },
                    cap = StrokeCap.Butt
                )
            } else {
                val l1Layout = textMeasurer.measure("A", handleTextStyle)
                val tagPadX = with(density) { 8.dp.toPx() }
                val tagPadY = with(density) { 4.dp.toPx() }
                val tagW = l1Layout.size.width + tagPadX * 2f
                val tagH = l1Layout.size.height + tagPadY * 2f
                val tag1X = when (settings.rulerEdge) {
                    RulerEdge.LEFT -> w - tagW - with(density) { 14.dp.toPx() }
                    RulerEdge.RIGHT -> with(density) { 14.dp.toPx() }
                    RulerEdge.BOTH -> (w - tagW) / 2f
                }
                val tag1Y = (line1Px - tagH / 2f).coerceIn(4f, h - tagH - 4f)
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(tag1X, tag1Y),
                    size = Size(tagW, tagH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(tagH / 2f, tagH / 2f)
                )
                rotate(
                    degrees = panelRotation,
                    pivot = Offset(tag1X + tagW / 2f, tag1Y + tagH / 2f)
                ) {
                    drawText(
                        textLayoutResult = l1Layout,
                        color = Color.White,
                        topLeft = Offset(tag1X + tagPadX, tag1Y + tagPadY)
                    )
                }

                drawLine(
                    color = colors.caliperSecondary,
                    start = Offset(0f, line2Px),
                    end = Offset(w, line2Px),
                    strokeWidth = lineStroke
                )
                val l2Layout = textMeasurer.measure("B", handleTextStyle)
                val tag2W = l2Layout.size.width + tagPadX * 2f
                val tag2H = l2Layout.size.height + tagPadY * 2f
                val tag2X = when (settings.rulerEdge) {
                    RulerEdge.LEFT -> w - tag2W - with(density) { 14.dp.toPx() }
                    RulerEdge.RIGHT -> with(density) { 14.dp.toPx() }
                    RulerEdge.BOTH -> (w - tag2W) / 2f
                }
                val tag2Y = (line2Px - tag2H / 2f).coerceIn(4f, h - tag2H - 4f)
                drawRoundRect(
                    color = colors.caliperSecondary,
                    topLeft = Offset(tag2X, tag2Y),
                    size = Size(tag2W, tag2H),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(tag2H / 2f, tag2H / 2f)
                )
                rotate(
                    degrees = panelRotation,
                    pivot = Offset(tag2X + tag2W / 2f, tag2Y + tag2H / 2f)
                ) {
                    drawText(
                        textLayoutResult = l2Layout,
                        color = Color.White,
                        topLeft = Offset(tag2X + tagPadX, tag2Y + tagPadY)
                    )
                }
            }

            // 6. Zoom panel leader line pointing to exact 1:1 edge position
            val currentZoomPanel = zoomPanelBounds
            if (zoomLevel > 1.05f && currentZoomPanel != null) {
                val activeColor = if (measureMode == MeasureMode.TWO_POINT && activeLineIndex == 2) {
                    colors.caliperSecondary
                } else {
                    colors.accent
                }
                val edgeAnchorX = when (settings.rulerEdge) {
                    RulerEdge.LEFT -> with(density) { 10.dp.toPx() }
                    RulerEdge.RIGHT -> w - with(density) { 10.dp.toPx() }
                    RulerEdge.BOTH -> with(density) { 10.dp.toPx() }
                }
                val targetX = if (edgeAnchorX < currentZoomPanel.center.x) {
                    currentZoomPanel.left
                } else {
                    currentZoomPanel.right
                }
                val targetY = currentZoomPanel.center.y
                drawLine(
                    color = activeColor.copy(alpha = 0.7f),
                    start = Offset(edgeAnchorX, activeLinePx),
                    end = Offset(targetX, targetY),
                    strokeWidth = with(density) { 1.25.dp.toPx() },
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawCircle(
                    color = activeColor,
                    radius = with(density) { 4.dp.toPx() },
                    center = Offset(edgeAnchorX, activeLinePx)
                )
            }
        }

        // Top-Center Brand Watermark
        Text(
            text = "HAXNSTUFF",
            color = Color(0xFF7F0000).copy(alpha = 0.84f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.6.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        )

        // Top Bar: Optional Scale Badge + Optional Zoom Controls + Top-Right Settings Icon
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = 24.dp,
                    start = if (settings.rulerEdge == RulerEdge.RIGHT) 16.dp else 72.dp,
                    end = if (settings.rulerEdge == RulerEdge.LEFT) 16.dp else 44.dp
                )
        ) {
            if (settings.showScaleBadge) {
                Surface(
                    modifier = Modifier.align(Alignment.CenterStart),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.badgeBg,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.surfaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "1:1 · %.0f PPI",
                                calibration.effectivePpi
                            ),
                            color = colors.textSecondary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (settings.showZoomControls) {
                    ZoomControlPill(
                        zoomLevel = zoomLevel,
                        onZoomOut = { onZoomLevelChange(RulerMath.nextZoomOut(zoomLevel)) },
                        onZoomReset = { onZoomLevelChange(1.0f) },
                        onZoomIn = { onZoomLevelChange(RulerMath.nextZoomIn(zoomLevel)) }
                    )
                } else if (abs(zoomLevel - 1.0f) > 0.05f) {
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onZoomLevelChange(1.0f) },
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surface,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, colors.surfaceBorder),
                        shadowElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${formatZoom(zoomLevel)}× · Reset",
                                color = colors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape,
                    color = colors.surface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.surfaceBorder),
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClick = onOpenSettings
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = colors.textPrimary,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = panelRotation }
                        )
                    }
                }
            }
        }

        if (settings.showBubbleLevel) {
            val levelAlignment = if (settings.rulerEdge == RulerEdge.RIGHT) {
                Alignment.CenterEnd
            } else {
                Alignment.CenterStart
            }
            val edgeOffset = if (settings.unitSystem == UnitSystem.METRIC) 54.dp else 64.dp
            BubbleLevelVial(
                reading = bubbleLevelReading,
                panelRotation = panelRotation,
                modifier = Modifier
                    .align(levelAlignment)
                    .padding(
                        start = if (settings.rulerEdge == RulerEdge.RIGHT) 0.dp else edgeOffset,
                        end = if (settings.rulerEdge == RulerEdge.RIGHT) edgeOffset else 0.dp
                    )
            )
        }

        // Movable & Holdable Corner Panels Container
        val rulerClearance = if (settings.unitSystem == UnitSystem.METRIC) 58.dp else 68.dp
        val bubbleLevelPad = if (settings.showBubbleLevel) 30.dp else 0.dp
        val startEdgePad = when (settings.rulerEdge) {
            RulerEdge.RIGHT -> 12.dp
            RulerEdge.LEFT, RulerEdge.BOTH -> rulerClearance + bubbleLevelPad
        }
        val endEdgePad = when (settings.rulerEdge) {
            RulerEdge.LEFT -> 12.dp
            RulerEdge.RIGHT -> rulerClearance + bubbleLevelPad
            RulerEdge.BOTH -> rulerClearance
        }
        val topCornerPad = 74.dp
        val bottomCornerPad = 22.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = startEdgePad,
                    end = endEdgePad,
                    top = topCornerPad,
                    bottom = bottomCornerPad
                )
        ) {
            if (movingPanel != null) {
                for (corner in PanelCorner.entries) {
                    val isHighlighted = hoveredDockCandidate == null && hoveredCorner == corner
                    Box(
                        modifier = Modifier
                            .align(cornerToAlignment(corner))
                            .size(width = 88.dp, height = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isHighlighted) colors.accentSoft else Color.Transparent)
                            .border(
                                width = if (isHighlighted) 2.dp else 1.dp,
                                color = if (isHighlighted) {
                                    colors.accent
                                } else {
                                    colors.surfaceBorder.copy(alpha = 0.35f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                    )
                }

                val activeMoving = movingPanel
                val canShowDockZones = zoomLevel > 1.05f &&
                    layoutMetrics.areaW > 0f &&
                    layoutMetrics.areaH > 0f &&
                    ((activeMoving == DraggablePanel.ZOOM) ||
                        (activeMoving == DraggablePanel.DISTANCE &&
                            settings.zoomPanelPosition.dockedSide == null))
                if (canShowDockZones && activeMoving != null) {
                    val movingW = if (activeMoving == DraggablePanel.ZOOM) layoutMetrics.zoomW else layoutMetrics.distW
                    val movingH = if (activeMoving == DraggablePanel.ZOOM) layoutMetrics.zoomH else layoutMetrics.distH
                    val otherX = if (activeMoving == DraggablePanel.ZOOM) layoutMetrics.distX else layoutMetrics.zoomX
                    val otherY = if (activeMoving == DraggablePanel.ZOOM) layoutMetrics.distY else layoutMetrics.zoomY
                    val otherW = if (activeMoving == DraggablePanel.ZOOM) layoutMetrics.distW else layoutMetrics.zoomW
                    val otherH = if (activeMoving == DraggablePanel.ZOOM) layoutMetrics.distH else layoutMetrics.zoomH

                    if (movingW > 0f && movingH > 0f && otherW > 0f && otherH > 0f) {
                        val dockZones = RulerMath.adjacentPanelDockCandidates(
                            panelW = movingW,
                            panelH = movingH,
                            fixedX = otherX,
                            fixedY = otherY,
                            fixedW = otherW,
                            fixedH = otherH,
                            areaW = layoutMetrics.areaW,
                            areaH = layoutMetrics.areaH,
                            gapPx = panelGapPx
                        )
                        val zoneWidthDp = with(density) { movingW.toDp() }
                        val zoneHeightDp = with(density) { movingH.toDp() }
                        for (dock in dockZones) {
                            val isHighlighted = hoveredDockCandidate?.side == dock.side
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(dock.x.roundToInt(), dock.y.roundToInt())
                                    }
                                    .size(width = zoneWidthDp, height = zoneHeightDp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isHighlighted) colors.accentSoft else Color.Transparent)
                                    .border(
                                        width = if (isHighlighted) 2.dp else 1.dp,
                                        color = if (isHighlighted) {
                                            colors.accent
                                        } else {
                                            colors.accent.copy(alpha = 0.4f)
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            )
                        }
                    }
                }
            }

            val renderDistancePanel: @Composable () -> Unit = {
                MovableHoldPanelContainer(
                    panelId = DraggablePanel.DISTANCE,
                    movingPanel = movingPanel,
                    dragOffset = dragOffset,
                    detailHoldProgress = detailHoldProgress,
                    holdForDetailsEnabled = settings.holdForDetailsEnabled,
                    canDockToOtherPanel = zoomLevel > 1.05f && settings.zoomPanelPosition.dockedSide == null,
                    layoutMetrics = layoutMetrics,
                    gapPx = panelGapPx,
                    snapThresholdPx = snapThresholdPx,
                    onStartMove = { id ->
                        movingPanel = id
                        dragOffset = Offset.Zero
                        hoveredCorner = null
                        hoveredDockCandidate = null
                        detailHoldProgress = 0f
                    },
                    onUpdateDrag = { clampedDelta, targetCorner, targetDock ->
                        dragOffset = clampedDelta
                        hoveredCorner = targetCorner
                        hoveredDockCandidate = targetDock
                    },
                    onDetailHoldProgress = { progress ->
                        detailHoldProgress = progress
                    },
                    onOpenDetailedView = currentOnOpenDetailedView,
                    onCommitPosition = { newPosition ->
                        val zoomIsDockedToDistance = currentSettings.zoomPanelPosition.dockedSide != null
                        val updatedSettings = if (zoomIsDockedToDistance) {
                            anchorPanel = DraggablePanel.DISTANCE
                            currentSettings.copy(
                                distancePanelPosition = newPosition.copy(dockedSide = null)
                            )
                        } else if (newPosition.dockedSide != null) {
                            anchorPanel = DraggablePanel.ZOOM
                            currentSettings.copy(
                                distancePanelPosition = newPosition,
                                zoomPanelPosition = currentSettings.zoomPanelPosition.copy(dockedSide = null)
                            )
                        } else {
                            anchorPanel = if (currentZoom > 1.05f) {
                                DraggablePanel.ZOOM
                            } else {
                                DraggablePanel.DISTANCE
                            }
                            currentSettings.copy(distancePanelPosition = newPosition)
                        }
                        currentOnUpdateSettings(updatedSettings)
                        movingPanel = null
                        dragOffset = Offset.Zero
                        hoveredCorner = null
                        hoveredDockCandidate = null
                        detailHoldProgress = 0f
                    },
                    onCancelMove = {
                        movingPanel = null
                        dragOffset = Offset.Zero
                        hoveredCorner = null
                        hoveredDockCandidate = null
                        detailHoldProgress = 0f
                    },
                    onTapHaptic = {},
                    onHoldHaptic = {}
                ) { isMoving, holdProgress ->
                    Box(modifier = Modifier.rotatedLayoutBounds(panelRotation)) {
                        Surface(
                            modifier = Modifier.widthIn(min = 126.dp, max = 160.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.badgeBg,
                            tonalElevation = 0.dp,
                            border = BorderStroke(
                                width = 1.25.dp,
                                color = if (isMoving) colors.accent else colors.surfaceBorder
                            ),
                            shadowElevation = if (isMoving) 12.dp else 6.dp
                        ) {
                            Box(
                                modifier = Modifier.drawWithContent {
                                    drawContent()
                                    if (isMoving && holdProgress > 0f) {
                                        drawRect(
                                            color = colors.accent,
                                            topLeft = Offset.Zero,
                                            size = Size(
                                                width = size.width * holdProgress.coerceIn(0f, 1f),
                                                height = 3.dp.toPx()
                                            )
                                        )
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when {
                                            measureMode == MeasureMode.TWO_POINT -> "BETWEEN A & B"
                                            settings.originMode == OriginMode.BOTTOM_TABLETOP -> "HEIGHT"
                                            else -> "DISTANCE"
                                        },
                                        color = colors.textMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = primaryReadout,
                                        color = colors.textPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )

                                    if (settings.showSecondaryUnits) {
                                        Text(
                                            text = secondaryReadout,
                                            color = colors.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }

                                    if (settings.showZoomDetails) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val stepLabel = when (detailTier) {
                                            ZoomDetailTier.COARSE ->
                                                if (settings.unitSystem == UnitSystem.METRIC) "5 mm" else "1/4\""
                                            ZoomDetailTier.STANDARD ->
                                                if (settings.unitSystem == UnitSystem.METRIC) "1 mm" else "1/16\""
                                            ZoomDetailTier.FINE ->
                                                if (settings.unitSystem == UnitSystem.METRIC) "0.5 mm" else "1/32\""
                                        }
                                        Text(
                                            text = "${formatZoom(zoomLevel)}× · $stepLabel",
                                            color = colors.textSecondary,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Mode switcher: From 0 vs A ↔ B
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.surfaceElevated)
                                            .padding(2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        ModeChip(
                                            label = "From 0",
                                            selected = measureMode == MeasureMode.SINGLE_ZERO,
                                            modifier = Modifier.widthIn(min = 50.dp),
                                            onClick = {
                                                onMeasureModeChange(MeasureMode.SINGLE_ZERO)
                                                onActiveLineIndexChange(1)
                                            }
                                        )
                                        ModeChip(
                                            label = "A ↔ B",
                                            selected = measureMode == MeasureMode.TWO_POINT,
                                            modifier = Modifier.widthIn(min = 50.dp),
                                            onClick = {
                                                onMeasureModeChange(MeasureMode.TWO_POINT)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val renderZoomPanel: @Composable () -> Unit = {
                MovableHoldPanelContainer(
                    panelId = DraggablePanel.ZOOM,
                    movingPanel = movingPanel,
                    dragOffset = dragOffset,
                    detailHoldProgress = detailHoldProgress,
                    holdForDetailsEnabled = settings.holdForDetailsEnabled,
                    canDockToOtherPanel = true,
                    layoutMetrics = layoutMetrics,
                    gapPx = panelGapPx,
                    snapThresholdPx = snapThresholdPx,
                    onStartMove = { id ->
                        movingPanel = id
                        dragOffset = Offset.Zero
                        hoveredCorner = null
                        hoveredDockCandidate = null
                        detailHoldProgress = 0f
                    },
                    onUpdateDrag = { clampedDelta, targetCorner, targetDock ->
                        dragOffset = clampedDelta
                        hoveredCorner = targetCorner
                        hoveredDockCandidate = targetDock
                    },
                    onDetailHoldProgress = { progress ->
                        detailHoldProgress = progress
                    },
                    onOpenDetailedView = currentOnOpenDetailedView,
                    onCommitPosition = { newPosition ->
                        anchorPanel = DraggablePanel.DISTANCE
                        val nextDistPos = if (newPosition.dockedSide != null &&
                            currentSettings.distancePanelPosition.dockedSide != null
                        ) {
                            currentSettings.distancePanelPosition.copy(dockedSide = null)
                        } else {
                            currentSettings.distancePanelPosition
                        }
                        currentOnUpdateSettings(
                            currentSettings.copy(
                                distancePanelPosition = nextDistPos,
                                zoomPanelPosition = newPosition
                            )
                        )
                        movingPanel = null
                        dragOffset = Offset.Zero
                        hoveredCorner = null
                        hoveredDockCandidate = null
                        detailHoldProgress = 0f
                    },
                    onCancelMove = {
                        movingPanel = null
                        dragOffset = Offset.Zero
                        hoveredCorner = null
                        hoveredDockCandidate = null
                        detailHoldProgress = 0f
                    },
                    onTapHaptic = {},
                    onHoldHaptic = {}
                ) { isMoving, holdProgress ->
                    ZoomPanelCard(
                        modifier = Modifier,
                        zoomLevel = zoomLevel,
                        centerMm = activeLineMm,
                        calibration = calibration,
                        settings = settings,
                        rotationDegrees = panelRotation,
                        preferredWidth = preferredZoomWidth,
                        isSecondaryLine = measureMode == MeasureMode.TWO_POINT && activeLineIndex == 2,
                        isMoving = isMoving,
                        detailHoldProgress = holdProgress,
                        onFineDragStart = {
                            val isLine2 = currentMeasureMode == MeasureMode.TWO_POINT &&
                                currentActiveLineIndex == 2
                            zoomDragRawPx = if (isLine2) currentLine2 else currentLine1
                        },
                        onFineDragPx = { deltaZoomY ->
                            val maxH = currentCanvasHeight
                            if (movingPanel == null &&
                                maxH > 0f &&
                                currentZoom > 0.1f &&
                                currentCalibration.pxPerMm > 0.0
                            ) {
                                val realDelta = deltaZoomY / currentZoom
                                val isLine2 = currentMeasureMode == MeasureMode.TWO_POINT &&
                                    currentActiveLineIndex == 2
                                val prevPx = if (isLine2) currentLine2 else currentLine1
                                val startRawPx = if (zoomDragRawPx.isNaN()) prevPx else zoomDragRawPx
                                val (snappedPx, clampedRawPx) = RulerMath.snapZoomDragToLoupeTick(
                                    rawTargetPx = startRawPx + realDelta,
                                    canvasHeightPx = maxH,
                                    calibration = currentCalibration,
                                    unitSystem = currentSettings.unitSystem,
                                    originMode = currentSettings.originMode,
                                    zoomLevel = currentZoom
                                )
                                zoomDragRawPx = clampedRawPx

                                if (abs(snappedPx - prevPx) > 1e-3f) {
                                    if (isLine2) {
                                        currentOnLine2PxChange(snappedPx)
                                    } else {
                                        currentOnLine1PxChange(snappedPx)
                                    }

                                    emitCrossingStepHaptic(
                                        prevPx = prevPx,
                                        nextPx = snappedPx,
                                        canvasHeightPx = maxH,
                                        calibration = currentCalibration,
                                        unitSystem = currentSettings.unitSystem,
                                        originMode = currentSettings.originMode,
                                        onHalfTick = triggerTickHaptic,
                                        onFullTick = triggerMajorTickHaptic
                                    )
                                }
                            }
                        },
                        onFineDragEnd = {
                            zoomDragRawPx = Float.NaN
                        },
                        onResetZoom = {
                            currentOnZoomLevelChange(1.0f)
                        },
                        onBoundsChanged = { rect -> zoomPanelBounds = rect }
                    )
                }
            }

            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    renderDistancePanel()
                    if (zoomLevel > 1.05f) {
                        renderZoomPanel()
                    }
                }
            ) { measurables, constraints ->
                val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                val distPlaceable = measurables[0].measure(childConstraints)

                val areaW = constraints.maxWidth.toFloat()
                val areaH = constraints.maxHeight.toFloat()
                val gapPx = panelGapPx

                val distW = distPlaceable.width.toFloat()
                val distH = distPlaceable.height.toFloat()

                val zoomPlaceable = measurables.getOrNull(1)?.let { zoomMeasurable ->
                    val minZoomPx = with(density) { 84.dp.toPx() }
                    val maxSideBySideZoomPx = floor((areaW - distW - gapPx).coerceAtLeast(minZoomPx))
                        .toInt()
                        .coerceIn(1, constraints.maxWidth.coerceAtLeast(1))
                    zoomMeasurable.measure(
                        Constraints(
                            minWidth = 0,
                            maxWidth = maxSideBySideZoomPx,
                            minHeight = 0,
                            maxHeight = constraints.maxHeight
                        )
                    )
                }
                val (rawDistX, rawDistY) = RulerMath.resolvePanelPositionPx(
                    pos = settings.distancePanelPosition,
                    panelW = distW,
                    panelH = distH,
                    areaW = areaW,
                    areaH = areaH
                )

                val finalDistPos: Pair<Float, Float>
                val finalZoomPos: Pair<Float, Float>?

                if (zoomPlaceable != null) {
                    val zoomW = zoomPlaceable.width.toFloat()
                    val zoomH = zoomPlaceable.height.toFloat()
                    val (rawZoomX, rawZoomY) = RulerMath.resolvePanelPositionPx(
                        pos = settings.zoomPanelPosition,
                        panelW = zoomW,
                        panelH = zoomH,
                        areaW = areaW,
                        areaH = areaH
                    )
                    if (settings.zoomPanelPosition.dockedSide != null) {
                        finalDistPos = rawDistX to rawDistY
                        finalZoomPos = RulerMath.resolveDockedPanelPosition(
                            pos = settings.zoomPanelPosition,
                            panelW = zoomW,
                            panelH = zoomH,
                            fixedX = finalDistPos.first,
                            fixedY = finalDistPos.second,
                            fixedW = distW,
                            fixedH = distH,
                            areaW = areaW,
                            areaH = areaH,
                            gapPx = gapPx
                        )
                    } else if (settings.distancePanelPosition.dockedSide != null) {
                        finalZoomPos = rawZoomX to rawZoomY
                        finalDistPos = RulerMath.resolveDockedPanelPosition(
                            pos = settings.distancePanelPosition,
                            panelW = distW,
                            panelH = distH,
                            fixedX = finalZoomPos.first,
                            fixedY = finalZoomPos.second,
                            fixedW = zoomW,
                            fixedH = zoomH,
                            areaW = areaW,
                            areaH = areaH,
                            gapPx = gapPx
                        )
                    } else if (anchorPanel == DraggablePanel.DISTANCE) {
                        finalDistPos = rawDistX to rawDistY
                        finalZoomPos = RulerMath.resolveNonOverlappingPosition(
                            desiredX = rawZoomX,
                            desiredY = rawZoomY,
                            panelW = zoomW,
                            panelH = zoomH,
                            fixedX = finalDistPos.first,
                            fixedY = finalDistPos.second,
                            fixedW = distW,
                            fixedH = distH,
                            areaW = areaW,
                            areaH = areaH,
                            gapPx = gapPx
                        )
                    } else {
                        finalZoomPos = rawZoomX to rawZoomY
                        finalDistPos = RulerMath.resolveNonOverlappingPosition(
                            desiredX = rawDistX,
                            desiredY = rawDistY,
                            panelW = distW,
                            panelH = distH,
                            fixedX = finalZoomPos.first,
                            fixedY = finalZoomPos.second,
                            fixedW = zoomW,
                            fixedH = zoomH,
                            areaW = areaW,
                            areaH = areaH,
                            gapPx = gapPx
                        )
                    }
                    layoutMetrics.zoomX = finalZoomPos.first
                    layoutMetrics.zoomY = finalZoomPos.second
                    layoutMetrics.zoomW = zoomW
                    layoutMetrics.zoomH = zoomH
                } else {
                    finalDistPos = rawDistX to rawDistY
                    finalZoomPos = null
                }

                layoutMetrics.areaW = areaW
                layoutMetrics.areaH = areaH
                layoutMetrics.distX = finalDistPos.first
                layoutMetrics.distY = finalDistPos.second
                layoutMetrics.distW = distW
                layoutMetrics.distH = distH

                layout(constraints.maxWidth, constraints.maxHeight) {
                    val distZ = if (movingPanel == DraggablePanel.DISTANCE) 10f else 1f
                    val zoomZ = if (movingPanel == DraggablePanel.ZOOM) 10f else 2f

                    distPlaceable.placeRelative(
                        x = finalDistPos.first.roundToInt(),
                        y = finalDistPos.second.roundToInt(),
                        zIndex = distZ
                    )
                    if (zoomPlaceable != null && finalZoomPos != null) {
                        zoomPlaceable.placeRelative(
                            x = finalZoomPos.first.roundToInt(),
                            y = finalZoomPos.second.roundToInt(),
                            zIndex = zoomZ
                        )
                    }
                }
            }
        }
    }
}

private fun cornerToAlignment(corner: PanelCorner): Alignment = when (corner) {
    PanelCorner.TOP_LEFT -> Alignment.TopStart
    PanelCorner.TOP_RIGHT -> Alignment.TopEnd
    PanelCorner.BOTTOM_LEFT -> Alignment.BottomStart
    PanelCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
}

@Composable
private fun MovableHoldPanelContainer(
    panelId: DraggablePanel,
    movingPanel: DraggablePanel?,
    dragOffset: Offset,
    detailHoldProgress: Float,
    holdForDetailsEnabled: Boolean,
    canDockToOtherPanel: Boolean,
    layoutMetrics: PanelLayoutMetrics,
    gapPx: Float,
    snapThresholdPx: Float,
    onStartMove: (DraggablePanel) -> Unit,
    onUpdateDrag: (Offset, PanelCorner?, PanelDockCandidate?) -> Unit,
    onDetailHoldProgress: (Float) -> Unit,
    onOpenDetailedView: () -> Unit,
    onCommitPosition: (PanelPosition) -> Unit,
    onCancelMove: () -> Unit,
    onTapHaptic: () -> Unit,
    onHoldHaptic: () -> Unit,
    content: @Composable (isMoving: Boolean, holdProgress: Float) -> Unit
) {
    val isMoving = movingPanel == panelId
    val animatedScale by animateFloatAsState(
        targetValue = if (isMoving) 1.04f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "panel_move_scale"
    )

    val currentHoldForDetailsEnabled by rememberUpdatedState(holdForDetailsEnabled)
    val currentCanDockToOtherPanel by rememberUpdatedState(canDockToOtherPanel)
    val currentGapPx by rememberUpdatedState(gapPx)
    val currentSnapThresholdPx by rememberUpdatedState(snapThresholdPx)
    val currentOnStartMove by rememberUpdatedState(onStartMove)
    val currentOnUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val currentOnDetailHoldProgress by rememberUpdatedState(onDetailHoldProgress)
    val currentOnOpenDetailedView by rememberUpdatedState(onOpenDetailedView)
    val currentOnCommitPosition by rememberUpdatedState(onCommitPosition)
    val currentOnCancelMove by rememberUpdatedState(onCancelMove)
    val currentOnTapHaptic by rememberUpdatedState(onTapHaptic)
    val currentOnHoldHaptic by rememberUpdatedState(onHoldHaptic)

    Box(
        modifier = Modifier
            .zIndex(if (isMoving) 10f else 1f)
            .pointerInput(panelId) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        val downPos = down.position
                        val touchSlop = viewConfiguration.touchSlop

                        var stillHolding = true
                        val reachedHoldThreshold = withTimeoutOrNull(1200L) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pressedChanges = event.changes.filter { it.pressed }
                                val tracked = event.changes.firstOrNull { it.id == down.id }
                                if (tracked == null || !tracked.pressed || pressedChanges.size > 1) {
                                    stillHolding = false
                                    break
                                }
                                if ((tracked.position - downPos).getDistance() > touchSlop) {
                                    stillHolding = false
                                    break
                                }
                            }
                            false
                        } ?: stillHolding

                        if (!reachedHoldThreshold) return@awaitEachGesture

                        currentOnHoldHaptic()
                        currentOnStartMove(panelId)

                        var hasDragged = false
                        var openedDetails = false
                        var pendingPosition: PanelPosition? = null

                        val detailJob = if (currentHoldForDetailsEnabled) {
                            launch {
                                val totalDetailMs = 2800L
                                val startMs = System.currentTimeMillis()
                                while (true) {
                                    val elapsed = System.currentTimeMillis() - startMs
                                    val p = (elapsed.toFloat() / totalDetailMs.toFloat()).coerceIn(0f, 1f)
                                    currentOnDetailHoldProgress(p)
                                    if (p >= 1f) break
                                    delay(16L)
                                }
                                if (!hasDragged) {
                                    openedDetails = true
                                    currentOnHoldHaptic()
                                    currentOnCancelMove()
                                    currentOnOpenDetailedView()
                                }
                            }
                        } else {
                            null
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val tracked = event.changes.firstOrNull { it.id == down.id }
                                if (tracked == null || !tracked.pressed) {
                                    tracked?.consume()
                                    break
                                }
                                event.changes.forEach { it.consume() }

                                val rawDelta = tracked.position - downPos
                                if (!hasDragged && rawDelta.getDistance() > touchSlop) {
                                    hasDragged = true
                                    detailJob?.cancel()
                                    currentOnDetailHoldProgress(0f)
                                }
                                if (hasDragged && !openedDetails) {
                                    val restX = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.distX
                                    } else {
                                        layoutMetrics.zoomX
                                    }
                                    val restY = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.distY
                                    } else {
                                        layoutMetrics.zoomY
                                    }
                                    val panelW = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.distW
                                    } else {
                                        layoutMetrics.zoomW
                                    }
                                    val panelH = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.distH
                                    } else {
                                        layoutMetrics.zoomH
                                    }
                                    val maxX = (layoutMetrics.areaW - panelW).coerceAtLeast(0f)
                                    val maxY = (layoutMetrics.areaH - panelH).coerceAtLeast(0f)
                                    val targetX = (restX + rawDelta.x).coerceIn(0f, maxX)
                                    val targetY = (restY + rawDelta.y).coerceIn(0f, maxY)
                                    val clampedDelta = Offset(targetX - restX, targetY - restY)

                                    val otherX = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.zoomX
                                    } else {
                                        layoutMetrics.distX
                                    }
                                    val otherY = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.zoomY
                                    } else {
                                        layoutMetrics.distY
                                    }
                                    val otherW = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.zoomW
                                    } else {
                                        layoutMetrics.distW
                                    }
                                    val otherH = if (panelId == DraggablePanel.DISTANCE) {
                                        layoutMetrics.zoomH
                                    } else {
                                        layoutMetrics.distH
                                    }

                                    val snapDock = if (currentCanDockToOtherPanel && otherW > 0f && otherH > 0f) {
                                        RulerMath.detectAdjacentPanelDock(
                                            x = targetX,
                                            y = targetY,
                                            panelW = panelW,
                                            panelH = panelH,
                                            fixedX = otherX,
                                            fixedY = otherY,
                                            fixedW = otherW,
                                            fixedH = otherH,
                                            areaW = layoutMetrics.areaW,
                                            areaH = layoutMetrics.areaH,
                                            gapPx = currentGapPx,
                                            snapThresholdPx = currentSnapThresholdPx
                                        )
                                    } else {
                                        null
                                    }

                                    val snapCorner = if (snapDock == null) {
                                        RulerMath.detectCornerSnap(
                                            x = targetX,
                                            y = targetY,
                                            maxX = maxX,
                                            maxY = maxY,
                                            snapThresholdPx = currentSnapThresholdPx
                                        )
                                    } else {
                                        null
                                    }

                                    pendingPosition = when {
                                        snapDock != null -> PanelPosition.docked(
                                            side = snapDock.side,
                                            fallbackCorner = null,
                                            xFraction = if (maxX > 0f) (snapDock.x / maxX).coerceIn(0f, 1f) else 1f,
                                            yFraction = if (maxY > 0f) (snapDock.y / maxY).coerceIn(0f, 1f) else 1f
                                        )
                                        snapCorner != null -> PanelPosition.fromCorner(snapCorner)
                                        else -> PanelPosition(
                                            snappedCorner = null,
                                            xFraction = if (maxX > 0f) (targetX / maxX).coerceIn(0f, 1f) else 1f,
                                            yFraction = if (maxY > 0f) (targetY / maxY).coerceIn(0f, 1f) else 1f,
                                            dockedSide = null
                                        )
                                    }
                                    currentOnUpdateDrag(clampedDelta, snapCorner, snapDock)
                                }
                            }
                        } finally {
                            detailJob?.cancel()
                            if (!openedDetails) {
                                val finalPos = pendingPosition
                                if (hasDragged && finalPos != null) {
                                    currentOnTapHaptic()
                                    currentOnCommitPosition(finalPos)
                                } else {
                                    currentOnCancelMove()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                translationX = if (isMoving) dragOffset.x else 0f
                translationY = if (isMoving) dragOffset.y else 0f
                scaleX = animatedScale
                scaleY = animatedScale
            }
        ) {
            content(isMoving, if (isMoving) detailHoldProgress else 0f)
        }
    }
}

@Composable
private fun ZoomControlPill(
    zoomLevel: Float,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onZoomIn: () -> Unit
) {
    val colors = LocalRulerColors.current
    Surface(
        modifier = Modifier.height(44.dp),
        shape = RoundedCornerShape(999.dp),
        color = colors.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.surfaceBorder),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            IconButton(
                onClick = onZoomOut,
                enabled = zoomLevel > RulerMath.MIN_ZOOM + 0.01f,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Zoom out",
                    tint = if (zoomLevel > RulerMath.MIN_ZOOM + 0.01f) {
                        colors.textPrimary
                    } else {
                        colors.textMuted
                    },
                    modifier = Modifier.size(15.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onZoomReset)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${formatZoom(zoomLevel)}×",
                    color = if (abs(zoomLevel - 1.0f) < 0.05f) colors.textPrimary else colors.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            IconButton(
                onClick = onZoomIn,
                enabled = zoomLevel < RulerMath.MAX_ZOOM - 0.01f,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Zoom in",
                    tint = if (zoomLevel < RulerMath.MAX_ZOOM - 0.01f) {
                        colors.textPrimary
                    } else {
                        colors.textMuted
                    },
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalRulerColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) colors.accent else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) androidx.compose.ui.graphics.Color.White else colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ZoomPanelCard(
    modifier: Modifier = Modifier,
    zoomLevel: Float,
    centerMm: Double,
    calibration: DisplayCalibration,
    settings: RulerSettings,
    rotationDegrees: Float,
    preferredWidth: Dp,
    isSecondaryLine: Boolean,
    isMoving: Boolean,
    detailHoldProgress: Float,
    onFineDragStart: () -> Unit,
    onFineDragPx: (Float) -> Unit,
    onFineDragEnd: () -> Unit,
    onResetZoom: () -> Unit,
    onBoundsChanged: (Rect) -> Unit
) {
    val colors = LocalRulerColors.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val accentColor = if (isSecondaryLine) colors.caliperSecondary else colors.accent
    var zoomCanvasHeightPx by remember { mutableFloatStateOf(0f) }
    val currentOnFineDragStart by rememberUpdatedState(onFineDragStart)
    val currentOnFineDragPx by rememberUpdatedState(onFineDragPx)
    val currentOnFineDragEnd by rememberUpdatedState(onFineDragEnd)

    val zoomTicks = remember(
        centerMm,
        zoomCanvasHeightPx,
        calibration,
        settings.unitSystem,
        settings.originMode,
        zoomLevel
    ) {
        RulerMath.generateLoupeTicks(
            centerMm = centerMm,
            loupeHeightPx = zoomCanvasHeightPx,
            calibration = calibration,
            unitSystem = settings.unitSystem,
            originMode = settings.originMode,
            zoomLevel = zoomLevel
        )
    }

    val zoomLabelStyle = remember(colors.tickMajor) {
        TextStyle(
            color = colors.tickMajor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum"
        )
    }

    val activeReadingText = remember(centerMm, settings.unitSystem, zoomLevel) {
        when (settings.unitSystem) {
            UnitSystem.METRIC -> RulerMath.formatMetricPrimary(centerMm, highPrecision = true)
            UnitSystem.IMPERIAL -> {
                val inches = centerMm / DisplayCalibrationEngine.MM_PER_INCH
                val denom = if (zoomLevel < 0.85f) {
                    8
                } else {
                    RulerMath.imperialLoupeDenominator(zoomLevel)
                }
                RulerMath.formatImperialFraction(inches, denom)
            }
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                onBoundsChanged(coordinates.boundsInRoot())
            }
            .rotatedLayoutBounds(rotationDegrees)
    ) {
        Surface(
            modifier = Modifier.width(preferredWidth),
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = 1.25.dp,
                color = if (isMoving) colors.accent else accentColor.copy(alpha = 0.7f)
            ),
            shadowElevation = if (isMoving) 12.dp else 6.dp
        ) {
            Box(
                modifier = Modifier.drawWithContent {
                    drawContent()
                    if (isMoving && detailHoldProgress > 0f) {
                        drawRect(
                            color = colors.accent,
                            topLeft = Offset.Zero,
                            size = Size(
                                width = size.width * detailHoldProgress.coerceIn(0f, 1f),
                                height = 3.dp.toPx()
                            )
                        )
                    }
                }
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onResetZoom)
                                .padding(horizontal = 3.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${formatZoom(zoomLevel)}×",
                                color = colors.textPrimary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Text(
                            text = activeReadingText,
                            color = accentColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .height(112.dp)
                            .onSizeChanged { zoomCanvasHeightPx = it.height.toFloat() }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { currentOnFineDragStart() },
                                    onDragEnd = { currentOnFineDragEnd() },
                                    onDragCancel = { currentOnFineDragEnd() }
                                ) { change, dragAmount ->
                                    change.consume()
                                    currentOnFineDragPx(dragAmount)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val lw = size.width
                            val lh = size.height
                            val centerY = lh / 2f
                            val isCompact = lw < with(density) { 150.dp.toPx() }

                            val majorLen = with(density) { (if (isCompact) 24.dp else 34.dp).toPx() }
                            val halfLen = with(density) { (if (isCompact) 19.dp else 27.dp).toPx() }
                            val quarterLen = with(density) { (if (isCompact) 15.dp else 21.dp).toPx() }
                            val minorLen = with(density) { (if (isCompact) 11.dp else 15.dp).toPx() }
                            val ultraLen = with(density) { (if (isCompact) 8.dp else 11.dp).toPx() }
                            val microLen = with(density) { (if (isCompact) 6.dp else 8.dp).toPx() }
                            val labelX = majorLen + with(density) { (if (isCompact) 6.dp else 8.dp).toPx() }

                            for (tick in zoomTicks) {
                                val y = centerY + tick.offsetPx
                                if (y < 0f || y > lh) continue

                                val (len, stroke, color) = when (tick.level) {
                                    TickLevel.MAJOR -> Triple(majorLen, with(density) { 2.dp.toPx() }, colors.tickMajor)
                                    TickLevel.HALF -> Triple(halfLen, with(density) { 1.5.dp.toPx() }, colors.tickHalf)
                                    TickLevel.QUARTER -> Triple(quarterLen, with(density) { 1.2.dp.toPx() }, colors.tickMinor)
                                    TickLevel.MINOR -> Triple(minorLen, with(density) { 1.0.dp.toPx() }, colors.tickMinor)
                                    TickLevel.ULTRA_FINE -> Triple(ultraLen, with(density) { 0.8.dp.toPx() }, colors.tickFine)
                                    TickLevel.MICRO -> Triple(microLen, with(density) { 0.7.dp.toPx() }, colors.tickFine)
                                }

                                drawLine(
                                    color = color,
                                    start = Offset(0f, y),
                                    end = Offset(len, y),
                                    strokeWidth = stroke
                                )

                                tick.label?.let { label ->
                                    val measured = textMeasurer.measure(label, zoomLabelStyle)
                                    val labelY = (y - measured.size.height / 2f)
                                        .coerceIn(2f, lh - measured.size.height - 2f)
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(labelX, labelY)
                                    )
                                }
                            }

                            // Fixed optical center crosshair
                            drawLine(
                                color = accentColor,
                                start = Offset(0f, centerY),
                                end = Offset(lw, centerY),
                                strokeWidth = with(density) { 1.5.dp.toPx() }
                            )
                            drawCircle(
                                color = accentColor,
                                radius = with(density) { 3.5.dp.toPx() },
                                center = Offset(lw - with(density) { 14.dp.toPx() }, centerY)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatZoom(zoom: Float): String {
    return String.format(Locale.US, "%.1f", zoom)
}

@Composable
private fun rememberBubbleLevelReading(enabled: Boolean): BubbleLevelReading {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reading by remember { mutableStateOf(BubbleLevelReading()) }

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            reading = BubbleLevelReading()
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(SensorManager::class.java)
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var filteredX = 0f
        var filteredY = 0f
        var filteredZ = 0f
        var initialized = false
        val alpha = 0.18f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                if (!initialized) {
                    filteredX = x
                    filteredY = y
                    filteredZ = z
                    initialized = true
                } else {
                    filteredX += alpha * (x - filteredX)
                    filteredY += alpha * (y - filteredY)
                    filteredZ += alpha * (z - filteredZ)
                }
                reading = RulerMath.computeBubbleLevelReading(filteredX, filteredY, filteredZ)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensorManager.registerListener(
                    listener,
                    sensor,
                    SensorManager.SENSOR_DELAY_GAME
                )
                Lifecycle.Event.ON_PAUSE -> sensorManager.unregisterListener(listener)
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
        }
    }

    return reading
}

@Composable
private fun BubbleLevelVial(
    reading: BubbleLevelReading,
    panelRotation: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalRulerColors.current
    val density = LocalDensity.current
    val levelGreen = Color(0xFF22C55E)
    val vialAccent by animateColorAsState(
        targetValue = if (reading.isLevel) levelGreen else colors.accent,
        label = "bubble_accent"
    )
    val bubbleFrac by animateFloatAsState(
        targetValue = reading.bubbleNormalized,
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bubble_pos"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(width = 24.dp, height = 176.dp),
            shape = RoundedCornerShape(12.dp),
            color = colors.badgeBg,
            tonalElevation = 0.dp,
            border = BorderStroke(1.2.dp, vialAccent.copy(alpha = 0.8f)),
            shadowElevation = 4.dp
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val vw = size.width
                val vh = size.height
                val centerX = vw / 2f
                val centerY = vh / 2f

                // Subtle spirit fluid backdrop
                drawRoundRect(
                    color = vialAccent.copy(alpha = if (reading.isLevel) 0.14f else 0.05f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(vw / 2f, vw / 2f)
                )

                // Vial tick gradations along edges
                val sideTickW = with(density) { 4.dp.toPx() }
                for (frac in listOf(0.25f, 0.5f, 0.75f)) {
                    val ty = vh * frac
                    drawLine(
                        color = colors.textMuted.copy(alpha = 0.55f),
                        start = Offset(0f, ty),
                        end = Offset(sideTickW, ty),
                        strokeWidth = with(density) { 1.dp.toPx() }
                    )
                    drawLine(
                        color = colors.textMuted.copy(alpha = 0.55f),
                        start = Offset(vw - sideTickW, ty),
                        end = Offset(vw, ty),
                        strokeWidth = with(density) { 1.dp.toPx() }
                    )
                }

                // Floating outlined spirit bubble oval with accent centerline + centered white dash (matching From-0/logo motif)
                val bubbleW = with(density) { 14.dp.toPx() }
                val bubbleH = with(density) { 26.dp.toPx() }
                val endPad = with(density) { 6.dp.toPx() }
                val maxTravel = (vh / 2f - bubbleH / 2f - endPad).coerceAtLeast(0f)
                val bubbleCenterY = centerY + bubbleFrac * maxTravel
                val bubbleTop = bubbleCenterY - bubbleH / 2f
                val bubbleLeft = centerX - bubbleW / 2f
                val ringStroke = with(density) { 2.2.dp.toPx() }
                val centerLineStroke = with(density) { 2.4.dp.toPx() }
                val dashHalfHeight = with(density) { 5.5.dp.toPx() }
                val dashStroke = with(density) { 1.4.dp.toPx() }

                drawOval(
                    color = colors.background,
                    topLeft = Offset(bubbleLeft, bubbleTop),
                    size = Size(bubbleW, bubbleH)
                )
                drawLine(
                    color = vialAccent,
                    start = Offset(centerX, bubbleTop),
                    end = Offset(centerX, bubbleTop + bubbleH),
                    strokeWidth = centerLineStroke,
                    cap = StrokeCap.Butt
                )
                drawOval(
                    color = vialAccent,
                    topLeft = Offset(bubbleLeft, bubbleTop),
                    size = Size(bubbleW, bubbleH),
                    style = Stroke(width = ringStroke)
                )
                drawLine(
                    color = Color(0xFFF4F6FA),
                    start = Offset(centerX, bubbleCenterY - dashHalfHeight),
                    end = Offset(centerX, bubbleCenterY + dashHalfHeight),
                    strokeWidth = dashStroke,
                    cap = StrokeCap.Butt
                )

                // Precision center target brackets (30.dp span around 26.dp bubble)
                val bracketHalfSpan = with(density) { 15.dp.toPx() }
                val bracketStroke = with(density) { 1.25.dp.toPx() }
                drawLine(
                    color = colors.textPrimary.copy(alpha = 0.8f),
                    start = Offset(with(density) { 2.dp.toPx() }, centerY - bracketHalfSpan),
                    end = Offset(vw - with(density) { 2.dp.toPx() }, centerY - bracketHalfSpan),
                    strokeWidth = bracketStroke
                )
                drawLine(
                    color = colors.textPrimary.copy(alpha = 0.8f),
                    start = Offset(with(density) { 2.dp.toPx() }, centerY + bracketHalfSpan),
                    end = Offset(vw - with(density) { 2.dp.toPx() }, centerY + bracketHalfSpan),
                    strokeWidth = bracketStroke
                )
            }
        }

        Surface(
            modifier = Modifier.rotatedLayoutBounds(panelRotation),
            shape = RoundedCornerShape(8.dp),
            color = colors.badgeBg,
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (reading.isLevel) vialAccent else colors.surfaceBorder
            ),
            shadowElevation = 3.dp
        ) {
            Text(
                text = String.format(Locale.US, "%.1f°", abs(reading.tiltDegrees)),
                color = if (reading.isLevel) vialAccent else colors.textPrimary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

private fun emitCrossingStepHaptic(
    prevPx: Float,
    nextPx: Float,
    canvasHeightPx: Float,
    calibration: DisplayCalibration,
    unitSystem: UnitSystem,
    originMode: OriginMode,
    onHalfTick: () -> Unit,
    onFullTick: () -> Unit
) {
    if (canvasHeightPx <= 0f || calibration.pxPerMm <= 0.0) return
    val prevMm = RulerMath.pixelYToMm(prevPx, canvasHeightPx, calibration.pxPerMm, originMode)
    val nextMm = RulerMath.pixelYToMm(nextPx, canvasHeightPx, calibration.pxPerMm, originMode)
    when (RulerMath.detectFullOrHalfMarkingCrossing(prevMm, nextMm, unitSystem)) {
        MarkingHaptic.FULL -> onFullTick()
        MarkingHaptic.HALF -> onHalfTick()
        MarkingHaptic.NONE -> Unit
    }
}

@Composable
private fun rememberDevicePanelRotation(): DevicePanelOrientation {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var snappedMod360 by remember { mutableIntStateOf(0) }
    var targetAngle by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, lifecycleOwner) {
        val listener = object : OrientationEventListener(context, SensorManager.SENSOR_DELAY_UI) {
            override fun onOrientationChanged(orientation: Int) {
                val nextMod360 = RulerMath.snapOrientationToPanelRotation(
                    sensorDegrees = orientation,
                    currentUiRotationMod360 = snappedMod360
                )
                if (nextMod360 != snappedMod360) {
                    snappedMod360 = nextMod360
                    targetAngle = RulerMath.shortestTargetAngle(targetAngle, nextMod360)
                }
            }
        }

        val canDetect = listener.canDetectOrientation()
        val observer = LifecycleEventObserver { _, event ->
            if (!canDetect) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> listener.enable()
                Lifecycle.Event.ON_PAUSE -> listener.disable()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (canDetect && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            listener.enable()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            listener.disable()
        }
    }

    val animatedRotation by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "panel_rotation"
    )
    return DevicePanelOrientation(
        animatedRotation = animatedRotation,
        isSideways = snappedMod360 == 90 || snappedMod360 == 270
    )
}

private fun Modifier.rotatedLayoutBounds(degrees: Float): Modifier = this.layout { measurable, constraints ->
    val rad = degrees * PI / 180.0
    val s = sin(rad)
    val sidewaysFraction = (s * s).toFloat()
    val childMaxW = (constraints.maxWidth * (1f - sidewaysFraction) +
        constraints.maxHeight * sidewaysFraction).roundToInt().coerceAtLeast(1)
    val childMaxH = (constraints.maxHeight * (1f - sidewaysFraction) +
        constraints.maxWidth * sidewaysFraction).roundToInt().coerceAtLeast(1)
    val placeable = measurable.measure(
        Constraints(
            minWidth = 0,
            maxWidth = childMaxW,
            minHeight = 0,
            maxHeight = childMaxH
        )
    )
    val (rawWF, rawHF) = RulerMath.interpolatedRotatedLayoutSize(
        placeable.width.toFloat(),
        placeable.height.toFloat(),
        degrees
    )
    val layoutW = constraints.constrainWidth(rawWF.roundToInt())
    val layoutH = constraints.constrainHeight(rawHF.roundToInt())

    layout(layoutW, layoutH) {
        placeable.placeWithLayer(
            x = (layoutW - placeable.width) / 2,
            y = (layoutH - placeable.height) / 2
        ) {
            rotationZ = degrees
        }
    }
}
