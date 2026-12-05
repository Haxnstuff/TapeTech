package com.haxnstuff.redmagicruler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.model.DisplayCalibration
import com.haxnstuff.redmagicruler.model.OriginMode
import com.haxnstuff.redmagicruler.model.RulerEdge
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.model.ThemeMode
import com.haxnstuff.redmagicruler.model.UnitSystem
import com.haxnstuff.redmagicruler.ui.theme.LocalRulerColors
import com.haxnstuff.redmagicruler.ui.theme.buildCustomRulerColors
import com.haxnstuff.redmagicruler.ui.theme.formatHexColor
import com.haxnstuff.redmagicruler.ui.theme.parseHexColorArgb
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: RulerSettings,
    calibration: DisplayCalibration,
    onUpdateSettings: (RulerSettings) -> Unit,
    onOpenPhoneSettings: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalRulerColors.current
    val haptics = rememberRulerHaptics()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = 20.dp)
    ) {
        // Header bar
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
            Text(
                text = "Settings",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenPhoneSettings),
                shape = RoundedCornerShape(999.dp),
                color = colors.surface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.surfaceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Phone",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Measurement Units
            SectionLabel("MEASUREMENT UNITS")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OptionCard(
                    title = "Metric",
                    subtitle = "cm · mm · 0.5 mm",
                    icon = Icons.Rounded.Straighten,
                    selected = settings.unitSystem == UnitSystem.METRIC,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onUpdateSettings(settings.copy(unitSystem = UnitSystem.METRIC))
                    }
                )
                OptionCard(
                    title = "Imperial",
                    subtitle = "in · 1/16 · 1/32\"",
                    icon = Icons.Rounded.Straighten,
                    selected = settings.unitSystem == UnitSystem.IMPERIAL,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onUpdateSettings(settings.copy(unitSystem = UnitSystem.IMPERIAL))
                    }
                )
            }

            // 2. Theme Appearance
            SectionLabel("APPEARANCE")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OptionCard(
                        title = "Dark",
                        subtitle = "Black · Slate Cards",
                        icon = Icons.Rounded.DarkMode,
                        selected = settings.themeMode == ThemeMode.DARK,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateSettings(settings.copy(themeMode = ThemeMode.DARK))
                        }
                    )
                    OptionCard(
                        title = "AMOLED",
                        subtitle = "Pure Pitch Black",
                        icon = Icons.Rounded.Contrast,
                        selected = settings.themeMode == ThemeMode.AMOLED,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateSettings(settings.copy(themeMode = ThemeMode.AMOLED))
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OptionCard(
                        title = "Light",
                        subtitle = "Drafting Ivory",
                        icon = Icons.Rounded.LightMode,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateSettings(settings.copy(themeMode = ThemeMode.LIGHT))
                        }
                    )
                    OptionCard(
                        title = "Custom",
                        subtitle = "Your Own Colors",
                        icon = Icons.Rounded.Palette,
                        selected = settings.themeMode == ThemeMode.CUSTOM,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateSettings(settings.copy(themeMode = ThemeMode.CUSTOM))
                        }
                    )
                }
            }

            if (settings.themeMode == ThemeMode.CUSTOM) {
                CustomThemeEditorCard(
                    bgArgb = settings.customThemeBgArgb,
                    accentArgb = settings.customThemeAccentArgb,
                    tickArgb = settings.customThemeTickArgb,
                    onBgChange = { onUpdateSettings(settings.copy(customThemeBgArgb = it)) },
                    onAccentChange = { onUpdateSettings(settings.copy(customThemeAccentArgb = it)) },
                    onTickChange = { onUpdateSettings(settings.copy(customThemeTickArgb = it)) },
                    onReset = {
                        onUpdateSettings(
                            settings.copy(
                                customThemeBgArgb = 0xFF000000L,
                                customThemeAccentArgb = 0xFF00E5FFL,
                                customThemeTickArgb = 0xFFF4F6FAL
                            )
                        )
                    }
                )
            }

            // 3. On-Screen Info Options
            SectionLabel("ON-SCREEN INFO")
            SettingsSurfaceCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        title = "Secondary Unit Readout",
                        subtitle = "Show mm under cm, or decimal inches under fractions",
                        checked = settings.showSecondaryUnits,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(showSecondaryUnits = it))
                        }
                    )
                    SettingsToggleRow(
                        title = "Zoom & Precision Info",
                        subtitle = "Show zoom level and tick step in the distance panel",
                        checked = settings.showZoomDetails,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(showZoomDetails = it))
                        }
                    )
                    SettingsToggleRow(
                        title = "Scale & PPI Badge",
                        subtitle = "Show the 1:1 scale and PPI badge at the top",
                        checked = settings.showScaleBadge,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(showScaleBadge = it))
                        }
                    )
                    SettingsToggleRow(
                        title = "On-Screen Zoom Buttons",
                        subtitle = "Show − / 1.0× / + buttons (pinch-to-zoom always works)",
                        checked = settings.showZoomControls,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(showZoomControls = it))
                        }
                    )
                    SettingsToggleRow(
                        title = "Grid Guide Lines",
                        subtitle = "Draw subtle lines across each major cm or inch mark",
                        checked = settings.showGridLines,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(showGridLines = it))
                        }
                    )
                    SettingsToggleRow(
                        title = "Bubble Level",
                        subtitle = "Show a live spirit level right next to the ruler",
                        checked = settings.showBubbleLevel,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(showBubbleLevel = it))
                        }
                    )
                    SettingsToggleRow(
                        title = "Hold 4s for Detailed View",
                        subtitle = "Hold a panel for 4 seconds to open full measurement details",
                        checked = settings.holdForDetailsEnabled,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(holdForDetailsEnabled = it))
                        }
                    )
                }
            }

            // 4. Ruler Edge & Zero Point
            SectionLabel("RULER EDGE & ZERO POINT")
            SettingsSurfaceCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Measuring Edge",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        SegmentedRow(
                            options = listOf(
                                RulerEdge.LEFT to "Left",
                                RulerEdge.RIGHT to "Right",
                                RulerEdge.BOTH to "Both"
                            ),
                            selected = settings.rulerEdge,
                            onSelect = {
                                onUpdateSettings(settings.copy(rulerEdge = it))
                            }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Zero Point",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        SegmentedRow(
                            options = listOf(
                                OriginMode.TOP_MARGIN to "6mm Safe",
                                OriginMode.TOP_FLUSH to "Top Flush",
                                OriginMode.BOTTOM_TABLETOP to "Tabletop"
                            ),
                            selected = settings.originMode,
                            onSelect = {
                                onUpdateSettings(settings.copy(originMode = it))
                            }
                        )
                        Text(
                            text = when (settings.originMode) {
                                OriginMode.TOP_MARGIN ->
                                    "Starts 6.0 mm below the top glass edge so rounded corners never crop 0."
                                OriginMode.TOP_FLUSH ->
                                    "Starts at pixel row 0 (top display edge)."
                                OriginMode.BOTTOM_TABLETOP ->
                                    "Stand phone upright on a flat surface; compensates +2.65 mm bottom bezel."
                            },
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }

                    SettingsToggleRow(
                        title = "Haptic Feedback",
                        subtitle = "Vibrate only when sliding across full and half markings",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(settings.copy(hapticsEnabled = enabled))
                            if (enabled) {
                                haptics.click(true)
                            }
                        }
                    )
                }
            }

            // 5. Calibration
            SectionLabel("CALIBRATION")
            SettingsSurfaceCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Match a standard credit card's short edge (53.98 mm) to the bar below:",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )

                    // Drawn strictly in raw physical canvas pixels (pxPerMm * 53.98), NEVER dp
                    val cardBarColor = colors.accent
                    val cardTickColor = colors.textPrimary
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                    ) {
                        val targetPx = (DisplayCalibrationEngine.ISO_CARD_SHORT_EDGE_MM *
                            calibration.pxPerMm).toFloat()
                        val clampedPx = targetPx.coerceAtMost(size.width - 8f)
                        val startX = (size.width - clampedPx) / 2f
                        val endX = startX + clampedPx
                        val midY = size.height / 2f

                        // Main physical span line
                        drawLine(
                            color = cardBarColor,
                            start = Offset(startX, midY),
                            end = Offset(endX, midY),
                            strokeWidth = 5f
                        )
                        // End brackets
                        drawLine(
                            color = cardTickColor,
                            start = Offset(startX, 4f),
                            end = Offset(startX, size.height - 4f),
                            strokeWidth = 4f
                        )
                        drawLine(
                            color = cardTickColor,
                            start = Offset(endX, 4f),
                            end = Offset(endX, size.height - 4f),
                            strokeWidth = 4f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "Scale: %.1f%%",
                                settings.calibrationScaleFactor * 100f
                            ),
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        TextButton(
                            onClick = {
                                onUpdateSettings(settings.copy(calibrationScaleFactor = 1.0f))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Reset", color = colors.accent, fontSize = 12.sp)
                        }
                    }

                    Slider(
                        value = settings.calibrationScaleFactor,
                        onValueChange = { updated ->
                            onUpdateSettings(settings.copy(calibrationScaleFactor = updated))
                        },
                        valueRange = DisplayCalibrationEngine.MIN_SCALE_FACTOR..DisplayCalibrationEngine.MAX_SCALE_FACTOR,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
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
private fun SettingsSurfaceCard(content: @Composable () -> Unit) {
    val colors = LocalRulerColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.surfaceBorder)
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun OptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalRulerColors.current
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accentSoft else colors.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.accent else colors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun <T> SegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalRulerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceElevated)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for ((value, label) in options) {
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) colors.accent else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.White else colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalRulerColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent
            )
        )
    }
}

@Composable
private fun CustomThemeEditorCard(
    bgArgb: Long,
    accentArgb: Long,
    tickArgb: Long,
    onBgChange: (Long) -> Unit,
    onAccentChange: (Long) -> Unit,
    onTickChange: (Long) -> Unit,
    onReset: () -> Unit
) {
    val colors = LocalRulerColors.current
    val previewColors = buildCustomRulerColors(bgArgb, accentArgb, tickArgb)

    val bgSwatches = listOf(
        0xFF000000L, 0xFF0B111EL, 0xFF141418L, 0xFF0D1021L,
        0xFF08140FL, 0xFF160A0EL, 0xFFF7F8FAL, 0xFFF4EFE6L
    )
    val accentSwatches = listOf(
        0xFFFF3B4EL, 0xFF00E5FFL, 0xFF22C55EL, 0xFFF59E0BL,
        0xFFA855F7L, 0xFFEC4899L, 0xFF3B82F6L, 0xFFFFFFFFL
    )
    val tickSwatches = listOf(
        0xFFF4F6FAL, 0xFFFFFFFFL, 0xFFF5E9D6L, 0xFFBAE6FDL,
        0xFFBBF7D0L, 0xFFFDE68AL, 0xFF11151CL, 0xFF272B36L
    )

    SettingsSurfaceCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Custom Theme Colors",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onReset) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Reset", color = colors.accent, fontSize = 12.sp)
                }
            }

            // Live mini ruler strip preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(previewColors.background)
                    .border(1.dp, previewColors.surfaceBorder, RoundedCornerShape(10.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    for (i in 1..23) {
                        val x = w * (i / 24f)
                        val tickH = when {
                            i % 6 == 0 -> h * 0.56f
                            i % 3 == 0 -> h * 0.38f
                            else -> h * 0.24f
                        }
                        val tickColor = if (i % 6 == 0) previewColors.tickMajor else previewColors.tickMinor
                        drawLine(
                            color = tickColor,
                            start = Offset(x, 0f),
                            end = Offset(x, tickH),
                            strokeWidth = if (i % 6 == 0) 3.5f else 2f
                        )
                    }
                    val markerX = w * 0.62f
                    drawLine(
                        color = previewColors.accent,
                        start = Offset(markerX, 0f),
                        end = Offset(markerX, h),
                        strokeWidth = 4f
                    )
                    drawRect(
                        color = previewColors.accent,
                        topLeft = Offset(markerX - 5f, h - 10f),
                        size = Size(10f, 10f)
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 6.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = previewColors.badgeBg,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, previewColors.surfaceBorder)
                ) {
                    Text(
                        text = "4.25 cm",
                        color = previewColors.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            CustomColorPickerRow(
                label = "Background",
                colorArgb = bgArgb,
                swatches = bgSwatches,
                onSelectColor = onBgChange
            )
            CustomColorPickerRow(
                label = "Accent & Hairline",
                colorArgb = accentArgb,
                swatches = accentSwatches,
                onSelectColor = onAccentChange
            )
            CustomColorPickerRow(
                label = "Ticks & Text",
                colorArgb = tickArgb,
                swatches = tickSwatches,
                onSelectColor = onTickChange
            )
        }
    }
}

@Composable
private fun CustomColorPickerRow(
    label: String,
    colorArgb: Long,
    swatches: List<Long>,
    onSelectColor: (Long) -> Unit
) {
    val colors = LocalRulerColors.current
    var hexText by remember(colorArgb) { mutableStateOf(formatHexColor(colorArgb)) }
    val hexParsed = parseHexColorArgb(hexText)
    val isHexError = hexText.isNotEmpty() && hexParsed == null

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(1.dp, colors.surfaceBorder, CircleShape)
            )
            Text(
                text = label,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = hexText,
                onValueChange = { updated ->
                    val trimmed = updated.take(9)
                    hexText = trimmed
                    val valid = parseHexColorArgb(trimmed)
                    if (valid != null) {
                        onSelectColor(valid)
                    }
                },
                singleLine = true,
                isError = isHexError,
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.surfaceBorder,
                    errorBorderColor = Color(0xFFFF4D4F),
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.width(116.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (swatch in swatches) {
                val selected = (colorArgb and 0x00FFFFFFL) == (swatch and 0x00FFFFFFL)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(swatch))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) colors.accent else colors.surfaceBorder,
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(swatch) }
                )
            }
        }
    }
}
