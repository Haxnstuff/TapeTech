package com.haxnstuff.redmagicruler.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.haxnstuff.redmagicruler.model.ThemeMode
import java.util.Locale

@Immutable
data class RulerColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val tickMajor: Color,
    val tickHalf: Color,
    val tickMinor: Color,
    val tickFine: Color,
    val gridHairline: Color,
    val accent: Color,
    val accentSoft: Color,
    val caliperSecondary: Color,
    val caliperSecondarySoft: Color,
    val badgeBg: Color
)

private val DarkRulerColors = RulerColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF14171E),
    surfaceElevated = Color(0xFF1C202A),
    surfaceBorder = Color(0xFF282D3B),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFA9B2C3),
    textMuted = Color(0xFF6B7487),
    tickMajor = Color(0xFFF4F6FA),
    tickHalf = Color(0xFFD5DCE8),
    tickMinor = Color(0xFF8C96A8),
    tickFine = Color(0xFF5D6678),
    gridHairline = Color(0x14FFFFFF),
    accent = Color(0xFFFF3B4E),
    accentSoft = Color(0x29FF3B4E),
    caliperSecondary = Color(0xFF38BDF8),
    caliperSecondarySoft = Color(0x2638BDF8),
    badgeBg = Color(0xE014171E)
)

private val AmoledRulerColors = RulerColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceElevated = Color(0xFF0C0E12),
    surfaceBorder = Color(0xFF262B38),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFB4BDCB),
    textMuted = Color(0xFF6F7889),
    tickMajor = Color(0xFFFFFFFF),
    tickHalf = Color(0xFFDCE2EC),
    tickMinor = Color(0xFF8C96A8),
    tickFine = Color(0xFF565E70),
    gridHairline = Color(0x16FFFFFF),
    accent = Color(0xFFFF2E43),
    accentSoft = Color(0x2EFF2E43),
    caliperSecondary = Color(0xFF38BDF8),
    caliperSecondarySoft = Color(0x2638BDF8),
    badgeBg = Color(0xEB000000)
)

private val LightRulerColors = RulerColors(
    isDark = false,
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF0F2F6),
    surfaceBorder = Color(0xFFD8DEE8),
    textPrimary = Color(0xFF11151C),
    textSecondary = Color(0xFF475061),
    textMuted = Color(0xFF7B8494),
    tickMajor = Color(0xFF11151C),
    tickHalf = Color(0xFF2B3342),
    tickMinor = Color(0xFF5D677A),
    tickFine = Color(0xFF8E97A8),
    gridHairline = Color(0x1011151C),
    accent = Color(0xFFDC2638),
    accentSoft = Color(0x1FDC2638),
    caliperSecondary = Color(0xFF0284C7),
    caliperSecondarySoft = Color(0x1F0284C7),
    badgeBg = Color(0xEBFFFFFF)
)

val LocalRulerColors = staticCompositionLocalOf { DarkRulerColors }

fun parseHexColorArgb(input: String): Long? {
    val clean = input.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    return 0xFF000000L or (parsed and 0x00FFFFFFL)
}

fun formatHexColor(argb: Long): String {
    return String.format(Locale.US, "#%06X", argb and 0x00FFFFFFL)
}

fun buildCustomRulerColors(
    bgArgb: Long,
    accentArgb: Long,
    tickArgb: Long
): RulerColors {
    val bg = Color(0xFF000000L or (bgArgb and 0x00FFFFFFL))
    val accent = Color(0xFF000000L or (accentArgb and 0x00FFFFFFL))
    val tick = Color(0xFF000000L or (tickArgb and 0x00FFFFFFL))

    val lum = 0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue
    val isDark = lum < 0.45f

    val surface: Color
    val surfaceElevated: Color
    val surfaceBorder: Color
    val badgeBg: Color
    val textSecondary: Color
    val textMuted: Color
    val tickMinor: Color
    val tickFine: Color
    val gridHairline: Color

    if (isDark) {
        surface = lerp(bg, Color.White, 0.06f)
        surfaceElevated = lerp(bg, Color.White, 0.11f)
        surfaceBorder = lerp(bg, Color.White, 0.19f)
        badgeBg = surface.copy(alpha = 0.88f)
        textSecondary = tick.copy(alpha = 0.72f)
        textMuted = tick.copy(alpha = 0.48f)
        tickMinor = tick.copy(alpha = 0.58f)
        tickFine = tick.copy(alpha = 0.38f)
        gridHairline = tick.copy(alpha = 0.08f)
    } else {
        surface = lerp(bg, Color.White, 0.75f)
        surfaceElevated = lerp(bg, Color.Black, 0.05f)
        surfaceBorder = lerp(bg, Color.Black, 0.14f)
        badgeBg = surface.copy(alpha = 0.92f)
        textSecondary = tick.copy(alpha = 0.76f)
        textMuted = tick.copy(alpha = 0.52f)
        tickMinor = tick.copy(alpha = 0.62f)
        tickFine = tick.copy(alpha = 0.40f)
        gridHairline = tick.copy(alpha = 0.07f)
    }

    val caliperSecondary = if (accent.blue > accent.red + 0.25f) {
        Color(0xFFF59E0B)
    } else {
        Color(0xFF38BDF8)
    }

    return RulerColors(
        isDark = isDark,
        background = bg,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceBorder = surfaceBorder,
        textPrimary = tick,
        textSecondary = textSecondary,
        textMuted = textMuted,
        tickMajor = tick,
        tickHalf = tick.copy(alpha = 0.86f),
        tickMinor = tickMinor,
        tickFine = tickFine,
        gridHairline = gridHairline,
        accent = accent,
        accentSoft = accent.copy(alpha = if (isDark) 0.17f else 0.13f),
        caliperSecondary = caliperSecondary,
        caliperSecondarySoft = caliperSecondary.copy(alpha = 0.15f),
        badgeBg = badgeBg
    )
}

fun resolveRulerColors(
    themeMode: ThemeMode,
    customBgArgb: Long = 0xFF000000L,
    customAccentArgb: Long = 0xFF00E5FFL,
    customTickArgb: Long = 0xFFF4F6FAL
): RulerColors = when (themeMode) {
    ThemeMode.DARK -> DarkRulerColors
    ThemeMode.AMOLED -> AmoledRulerColors
    ThemeMode.LIGHT -> LightRulerColors
    ThemeMode.CUSTOM -> buildCustomRulerColors(customBgArgb, customAccentArgb, customTickArgb)
}

@Composable
fun RulerTheme(
    themeMode: ThemeMode,
    customBgArgb: Long = 0xFF000000L,
    customAccentArgb: Long = 0xFF00E5FFL,
    customTickArgb: Long = 0xFFF4F6FAL,
    content: @Composable () -> Unit
) {
    val rulerColors = resolveRulerColors(
        themeMode = themeMode,
        customBgArgb = customBgArgb,
        customAccentArgb = customAccentArgb,
        customTickArgb = customTickArgb
    )
    val accentLum = 0.2126f * rulerColors.accent.red +
        0.7152f * rulerColors.accent.green +
        0.0722f * rulerColors.accent.blue
    val onAccent = if (accentLum > 0.65f) Color.Black else Color.White

    val materialScheme = if (rulerColors.isDark) {
        darkColorScheme(
            primary = rulerColors.accent,
            onPrimary = onAccent,
            background = rulerColors.background,
            onBackground = rulerColors.textPrimary,
            surface = rulerColors.surface,
            onSurface = rulerColors.textPrimary,
            surfaceVariant = rulerColors.surfaceElevated,
            onSurfaceVariant = rulerColors.textSecondary,
            outline = rulerColors.surfaceBorder
        )
    } else {
        lightColorScheme(
            primary = rulerColors.accent,
            onPrimary = onAccent,
            background = rulerColors.background,
            onBackground = rulerColors.textPrimary,
            surface = rulerColors.surface,
            onSurface = rulerColors.textPrimary,
            surfaceVariant = rulerColors.surfaceElevated,
            onSurfaceVariant = rulerColors.textSecondary,
            outline = rulerColors.surfaceBorder
        )
    }

    CompositionLocalProvider(LocalRulerColors provides rulerColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = Typography(),
            content = content
        )
    }
}
