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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.calibration.ScreenMetrics
import com.haxnstuff.redmagicruler.model.DetectedScreenSize
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.model.ScreenDetectionSource
import com.haxnstuff.redmagicruler.ui.theme.LocalRulerColors
import java.util.Locale

@Composable
fun PhoneSettingsScreen(
    settings: RulerSettings,
    onUpdateSettings: (RulerSettings) -> Unit,
    onAutoDetectScreenMetrics: () -> ScreenMetrics,
    onBack: () -> Unit
) {
    val colors = LocalRulerColors.current
    val haptics = rememberRulerHaptics()
    val scrollState = rememberScrollState()
    var lastDetected by remember { mutableStateOf<DetectedScreenSize?>(null) }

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
                    val (wMm, hMm) = DisplayCalibrationEngine.activeSizeMm(
                        settings.customPhoneWidthPx,
                        settings.customPhoneHeightPx,
                        settings.customPhoneDiagonalInches
                    )
                    val diagStr = DisplayCalibrationEngine.formatDiagonalInches(
                        settings.customPhoneDiagonalInches
                    )
                    String.format(
                        Locale.US,
                        "%d × %d px · %s\" · %.1f × %.1f mm",
                        settings.customPhoneWidthPx,
                        settings.customPhoneHeightPx,
                        diagStr,
                        wMm,
                        hMm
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
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    role = androidx.compose.ui.semantics.Role.Button
                                ) {
                                    val detected = DisplayCalibrationEngine.detectScreenSize(
                                        onAutoDetectScreenMetrics()
                                    )
                                    haptics.click(settings.hapticsEnabled)
                                    lastDetected = detected
                                    onUpdateSettings(
                                        settings.copy(
                                            phonePreset = PhonePreset.CUSTOM,
                                            customPhoneSizeInput = "${detected.widthPx} x ${detected.heightPx}",
                                            customPhoneDiagonalInput = DisplayCalibrationEngine.formatDiagonalInches(
                                                detected.diagonalInches
                                            ),
                                            customPhoneWidthPx = detected.widthPx,
                                            customPhoneHeightPx = detected.heightPx,
                                            customPhoneDiagonalInches = detected.diagonalInches
                                        )
                                    )
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.accentSoft,
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.dp, colors.accent)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Auto Detect Screen Size",
                                    color = colors.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Screen Resolution (px)",
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = settings.customPhoneSizeInput,
                                onValueChange = { newText ->
                                    lastDetected = null
                                    val parsed = DisplayCalibrationEngine.parseCustomPixelSize(newText)
                                    if (parsed != null) {
                                        onUpdateSettings(
                                            settings.copy(
                                                customPhoneSizeInput = newText,
                                                customPhoneWidthPx = parsed.widthPx,
                                                customPhoneHeightPx = parsed.heightPx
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
                                        text = "e.g. 1216 x 2688",
                                        color = colors.textMuted,
                                        fontFamily = FontFamily.Monospace
                                    )
                                },
                                trailingIcon = {
                                    Text(
                                        text = "px",
                                        color = colors.textMuted,
                                        fontSize = 13.sp,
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
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Diagonal Size",
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = settings.customPhoneDiagonalInput,
                                onValueChange = { newText ->
                                    lastDetected = null
                                    val parsedDiag = DisplayCalibrationEngine.parseCustomDiagonalInches(newText)
                                    if (parsedDiag != null) {
                                        onUpdateSettings(
                                            settings.copy(
                                                customPhoneDiagonalInput = newText,
                                                customPhoneDiagonalInches = parsedDiag
                                            )
                                        )
                                    } else {
                                        onUpdateSettings(settings.copy(customPhoneDiagonalInput = newText))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                placeholder = {
                                    Text(
                                        text = "e.g. 6.85",
                                        color = colors.textMuted,
                                        fontFamily = FontFamily.Monospace
                                    )
                                },
                                trailingIcon = {
                                    Text(
                                        text = "\"",
                                        color = colors.textMuted,
                                        fontSize = 13.sp,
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
                        }

                        val trimmedPx = settings.customPhoneSizeInput.trim()
                        val trimmedDiag = settings.customPhoneDiagonalInput.trim()
                        val parsedPx = DisplayCalibrationEngine.parseCustomPixelSize(trimmedPx)
                        val parsedDiag = DisplayCalibrationEngine.parseCustomDiagonalInches(trimmedDiag)
                        val isPxInvalid = trimmedPx.isNotEmpty() && parsedPx == null
                        val isDiagInvalid = trimmedDiag.isNotEmpty() && parsedDiag == null
                        val isAllEmpty = trimmedPx.isEmpty() && trimmedDiag.isEmpty()

                        val statusText: String
                        val statusColor: Color
                        val isSummaryMonospace: Boolean
                        when {
                            isPxInvalid -> {
                                statusText =
                                    "Enter pixel width & height between 200–6000 × 300–10000 px (e.g. 1216 x 2688, 1080*2400, 1440, 3120)."
                                statusColor = colors.textMuted
                                isSummaryMonospace = false
                            }
                            isDiagInvalid -> {
                                statusText =
                                    "Enter screen diagonal between 2.0\" and 20.0\" (e.g. 6.85)."
                                statusColor = colors.textMuted
                                isSummaryMonospace = false
                            }
                            isAllEmpty -> {
                                statusText =
                                    "Enter pixel width & height using any separator (x, *, /, ., ,, -, _, space) and your screen's diagonal size."
                                statusColor = colors.textSecondary
                                isSummaryMonospace = false
                            }
                            else -> {
                                val effectiveW = parsedPx?.widthPx ?: settings.customPhoneWidthPx
                                val effectiveH = parsedPx?.heightPx ?: settings.customPhoneHeightPx
                                val effectiveDiag = parsedDiag ?: settings.customPhoneDiagonalInches
                                val ppi = DisplayCalibrationEngine.ppiFor(effectiveW, effectiveH, effectiveDiag)
                                val (wMm, hMm) = DisplayCalibrationEngine.activeSizeMm(
                                    effectiveW,
                                    effectiveH,
                                    effectiveDiag
                                )
                                val diagStr = DisplayCalibrationEngine.formatDiagonalInches(effectiveDiag)
                                val prefix = when (val det = lastDetected) {
                                    null -> "Active"
                                    else -> when (det.source) {
                                        ScreenDetectionSource.DEVICE_SPEC ->
                                            "Auto-detected (${det.deviceLabel ?: "Device Spec"})"
                                        ScreenDetectionSource.HARDWARE_DPI ->
                                            "Auto-detected (Display DPI)"
                                        ScreenDetectionSource.DENSITY_FALLBACK ->
                                            "Auto-detected (Estimated — verify with credit card in Settings)"
                                    }
                                }
                                statusText = String.format(
                                    Locale.US,
                                    "%s: %d × %d px · %s\" · %.0f PPI (%.1f × %.1f mm)",
                                    prefix,
                                    effectiveW,
                                    effectiveH,
                                    diagStr,
                                    ppi,
                                    wMm,
                                    hMm
                                )
                                statusColor = colors.accent
                                isSummaryMonospace = true
                            }
                        }

                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 12.sp,
                            fontFamily = if (isSummaryMonospace) FontFamily.Monospace else FontFamily.Default
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
