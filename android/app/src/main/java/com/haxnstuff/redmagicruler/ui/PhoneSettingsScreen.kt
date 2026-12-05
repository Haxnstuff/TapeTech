package com.haxnstuff.redmagicruler.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.model.CustomSizeUnit
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.ui.theme.LocalRulerColors
import java.util.Locale

@Composable
fun PhoneSettingsScreen(
    settings: RulerSettings,
    onUpdateSettings: (RulerSettings) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalRulerColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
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
                        contentDescription = "Back to settings",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = "Phone",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "PHONE TYPE",
                color = colors.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            for (preset in PhonePreset.entries) {
                val isSelected = settings.phonePreset == preset
                val subtitle = if (preset == PhonePreset.CUSTOM) {
                    String.format(
                        Locale.US,
                        "%.1f × %.1f mm (%.2f × %.2f in)",
                        settings.customPhoneWidthMm,
                        settings.customPhoneHeightMm,
                        settings.customPhoneWidthMm / DisplayCalibrationEngine.MM_PER_INCH,
                        settings.customPhoneHeightMm / DisplayCalibrationEngine.MM_PER_INCH
                    )
                } else {
                    val (wMm, hMm) = DisplayCalibrationEngine.presetActiveSizeMm(preset)
                    String.format(
                        Locale.US,
                        "%s · %.1f × %.1f mm",
                        preset.modelSummary,
                        wMm,
                        hMm
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateSettings(settings.copy(phonePreset = preset))
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) colors.accentSoft else colors.surface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.accent else colors.surfaceBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = if (isSelected) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.displayName,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = subtitle,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (settings.phonePreset == PhonePreset.CUSTOM) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "CUSTOM SCREEN SIZE",
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.surfaceBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Unit Toggle: mm vs in
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val unitOptions = listOf(
                                CustomSizeUnit.MM to "mm",
                                CustomSizeUnit.INCHES to "in"
                            )
                            for ((unit, label) in unitOptions) {
                                val selected = settings.customPhoneSizeUnit == unit
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.accent else Color.Transparent)
                                        .clickable {
                                            val parsed = DisplayCalibrationEngine.parseCustomPhoneSize(
                                                settings.customPhoneSizeInput
                                            )
                                            val converted = parsed?.let {
                                                DisplayCalibrationEngine.customSizeToMm(it, unit)
                                            }
                                            if (converted != null) {
                                                onUpdateSettings(
                                                    settings.copy(
                                                        customPhoneSizeUnit = unit,
                                                        customPhoneWidthMm = converted.first,
                                                        customPhoneHeightMm = converted.second
                                                    )
                                                )
                                            } else {
                                                onUpdateSettings(settings.copy(customPhoneSizeUnit = unit))
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        val placeholderText = when (settings.customPhoneSizeUnit) {
                            CustomSizeUnit.MM -> "e.g. 72 x 159"
                            CustomSizeUnit.INCHES -> "e.g. 2.82 x 6.24"
                        }

                        OutlinedTextField(
                            value = settings.customPhoneSizeInput,
                            onValueChange = { newText ->
                                val parsed = DisplayCalibrationEngine.parseCustomPhoneSize(newText)
                                val mmPair = parsed?.let {
                                    DisplayCalibrationEngine.customSizeToMm(it, settings.customPhoneSizeUnit)
                                }
                                if (mmPair != null) {
                                    onUpdateSettings(
                                        settings.copy(
                                            customPhoneSizeInput = newText,
                                            customPhoneWidthMm = mmPair.first,
                                            customPhoneHeightMm = mmPair.second
                                        )
                                    )
                                } else {
                                    onUpdateSettings(settings.copy(customPhoneSizeInput = newText))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = placeholderText,
                                    color = colors.textMuted,
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.surfaceBorder,
                                cursorColor = colors.accent
                            )
                        )

                        val trimmed = settings.customPhoneSizeInput.trim()
                        val parsedCurrent = DisplayCalibrationEngine.parseCustomPhoneSize(trimmed)
                        val validMm = parsedCurrent?.let {
                            DisplayCalibrationEngine.customSizeToMm(it, settings.customPhoneSizeUnit)
                        }

                        val statusText = when {
                            trimmed.isEmpty() ->
                                "Enter your screen's width & height using any separator (x, *, /, ., ,, -, _, space)."
                            validMm != null ->
                                String.format(
                                    Locale.US,
                                    "Active: %.1f × %.1f mm (%.2f × %.2f in)",
                                    validMm.first,
                                    validMm.second,
                                    validMm.first / DisplayCalibrationEngine.MM_PER_INCH,
                                    validMm.second / DisplayCalibrationEngine.MM_PER_INCH
                                )
                            else ->
                                "Enter width & height (e.g. 72 x 159, 72*159, 72, 159)"
                        }
                        val statusColor = when {
                            trimmed.isEmpty() -> colors.textSecondary
                            validMm != null -> colors.accent
                            else -> colors.textMuted
                        }

                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 12.sp,
                            fontFamily = if (validMm != null) FontFamily.Monospace else FontFamily.Default
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
