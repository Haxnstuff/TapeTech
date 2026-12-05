package com.haxnstuff.redmagicruler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.model.DisplayCalibration
import com.haxnstuff.redmagicruler.model.MeasureMode
import com.haxnstuff.redmagicruler.model.OriginMode
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.RulerEdge
import com.haxnstuff.redmagicruler.model.RulerMath
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.model.UnitSystem
import com.haxnstuff.redmagicruler.model.ZoomDetailTier
import com.haxnstuff.redmagicruler.ui.theme.LocalRulerColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DetailedMeasurementScreen(
    settings: RulerSettings,
    calibration: DisplayCalibration,
    measureMode: MeasureMode,
    line1Mm: Double,
    line2Mm: Double,
    line1Px: Float,
    line2Px: Float,
    zoomLevel: Float,
    onBack: () -> Unit
) {
    val colors = LocalRulerColors.current
    val scrollState = rememberScrollState()

    val measuredMm = when (measureMode) {
        MeasureMode.SINGLE_ZERO -> line1Mm
        MeasureMode.TWO_POINT -> abs(line2Mm - line1Mm)
    }
    val absMm = abs(measuredMm)
    val cm = absMm / 10.0
    val inches = absMm / DisplayCalibrationEngine.MM_PER_INCH
    val meters = absMm / 1000.0
    val feet = inches / 12.0
    val pixels = (absMm * calibration.pxPerMm).roundToInt()

    val primaryReadout = when (settings.unitSystem) {
        UnitSystem.METRIC -> RulerMath.formatMetricPrimary(measuredMm, highPrecision = true)
        UnitSystem.IMPERIAL -> RulerMath.formatImperialFraction(measuredMm / DisplayCalibrationEngine.MM_PER_INCH, 64)
    }

    val modeLabel = when {
        measureMode == MeasureMode.TWO_POINT -> "Between A & B"
        settings.originMode == OriginMode.BOTTOM_TABLETOP -> "Tabletop Height"
        else -> "From 0"
    }

    val detailTier = RulerMath.detailTierForZoom(zoomLevel)
    val tickStepLabel = when (detailTier) {
        ZoomDetailTier.COARSE -> if (settings.unitSystem == UnitSystem.METRIC) "5 mm" else "1/4\""
        ZoomDetailTier.STANDARD -> if (settings.unitSystem == UnitSystem.METRIC) "1 mm" else "1/16\""
        ZoomDetailTier.FINE -> if (settings.unitSystem == UnitSystem.METRIC) "0.5 mm" else "1/32\""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(top = 20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = colors.surface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.surfaceBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .clickable(
                            role = androidx.compose.ui.semantics.Role.Button,
                            onClick = onBack
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to ruler",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Detailed View",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$modeLabel · ${settings.phonePreset.displayName}",
                    color = colors.textMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Primary Measurement & Unit Conversions
            DetailSection("MEASUREMENT & CONVERSIONS") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = modeLabel.uppercase(Locale.US),
                            color = colors.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = primaryReadout,
                            color = colors.accent,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    DetailRowDivider()
                    DetailRow(
                        label = "Millimeters",
                        value = String.format(Locale.US, "%.2f mm", absMm)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Centimeters",
                        value = String.format(Locale.US, "%.3f cm", cm)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Inches (Fraction)",
                        value = RulerMath.formatImperialFraction(inches, 64)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Inches (Decimal)",
                        value = String.format(Locale.US, "%.4f in", inches)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Meters",
                        value = String.format(Locale.US, "%.4f m", meters)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Feet",
                        value = String.format(Locale.US, "%.4f ft", feet)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Screen Pixels",
                        value = String.format(Locale.US, "%,d px", pixels)
                    )
                }
            }

            // 2. Markers & Ruler State
            DetailSection("MARKERS & RULER STATE") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DetailRow(label = "Mode", value = modeLabel)
                    DetailRowDivider()
                    DetailRow(
                        label = if (measureMode == MeasureMode.TWO_POINT) "Point A" else "Line Position",
                        value = String.format(Locale.US, "%.2f mm", line1Mm),
                        secondaryValue = String.format(
                            Locale.US,
                            "%.3f in · y = %,d px",
                            line1Mm / DisplayCalibrationEngine.MM_PER_INCH,
                            line1Px.roundToInt()
                        )
                    )
                    if (measureMode == MeasureMode.TWO_POINT) {
                        DetailRowDivider()
                        DetailRow(
                            label = "Point B",
                            value = String.format(Locale.US, "%.2f mm", line2Mm),
                            secondaryValue = String.format(
                                Locale.US,
                                "%.3f in · y = %,d px",
                                line2Mm / DisplayCalibrationEngine.MM_PER_INCH,
                                line2Px.roundToInt()
                            )
                        )
                    }
                    DetailRowDivider()
                    DetailRow(
                        label = "Zero Point",
                        value = when (settings.originMode) {
                            OriginMode.TOP_MARGIN -> "6mm Safe"
                            OriginMode.TOP_FLUSH -> "Top Flush"
                            OriginMode.BOTTOM_TABLETOP -> "Tabletop"
                        },
                        secondaryValue = if (settings.originMode == OriginMode.BOTTOM_TABLETOP) {
                            "+2.65 mm bezel"
                        } else {
                            null
                        }
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Measuring Edge",
                        value = when (settings.rulerEdge) {
                            RulerEdge.LEFT -> "Left"
                            RulerEdge.RIGHT -> "Right"
                            RulerEdge.BOTH -> "Both"
                        }
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Zoom & Tick Step",
                        value = String.format(Locale.US, "%.1f× · %s", zoomLevel, tickStepLabel)
                    )
                }
            }

            // 3. Phone & Calibration
            DetailSection("PHONE & CALIBRATION") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DetailRow(
                        label = "Phone Profile",
                        value = settings.phonePreset.displayName,
                        secondaryValue = if (settings.phonePreset == PhonePreset.CUSTOM) {
                            "${settings.customPhoneWidthPx} × ${settings.customPhoneHeightPx} px · " +
                                "${DisplayCalibrationEngine.formatDiagonalInches(settings.customPhoneDiagonalInches)}\""
                        } else {
                            settings.phonePreset.modelSummary
                        }
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Screen Resolution",
                        value = "${calibration.widthPx} × ${calibration.heightPx} px"
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Density",
                        value = String.format(Locale.US, "%.2f PPI", calibration.effectivePpi),
                        secondaryValue = String.format(Locale.US, "%.3f px/mm", calibration.pxPerMm)
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Active Screen Size",
                        value = String.format(
                            Locale.US,
                            "%.2f × %.2f mm",
                            calibration.activeWidthMm,
                            calibration.activeHeightMm
                        ),
                        secondaryValue = String.format(
                            Locale.US,
                            "%.2f × %.2f in",
                            calibration.activeWidthMm / DisplayCalibrationEngine.MM_PER_INCH,
                            calibration.activeHeightMm / DisplayCalibrationEngine.MM_PER_INCH
                        )
                    )
                    DetailRowDivider()
                    DetailRow(
                        label = "Calibration Scale",
                        value = String.format(Locale.US, "%.1f%%", settings.calibrationScaleFactor * 100f)
                    )
                }
            }

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Back to Ruler",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailSectionLabel(title)
        DetailSurfaceCard(content)
    }
}

@Composable
private fun DetailSectionLabel(text: String) {
    val colors = LocalRulerColors.current
    Text(
        text = text,
        color = colors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun DetailSurfaceCard(content: @Composable () -> Unit) {
    val colors = LocalRulerColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.surfaceBorder)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            content()
        }
    }
}

@Composable
private fun DetailRowDivider() {
    HorizontalDivider(
        thickness = 0.75.dp,
        color = LocalRulerColors.current.surfaceBorder.copy(alpha = 0.55f)
    )
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    secondaryValue: String? = null
) {
    val colors = LocalRulerColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline()
            )
        }
        if (secondaryValue != null) {
            Text(
                text = secondaryValue,
                color = colors.textMuted,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
