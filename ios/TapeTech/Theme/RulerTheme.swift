import SwiftUI

struct RGBColor: Equatable {
    let r: Double
    let g: Double
    let b: Double
    let a: Double

    init(argb: UInt64) {
        self.a = Double((argb >> 24) & 0xFF) / 255.0
        self.r = Double((argb >> 16) & 0xFF) / 255.0
        self.g = Double((argb >> 8) & 0xFF) / 255.0
        self.b = Double(argb & 0xFF) / 255.0
    }

    init(r: Double, g: Double, b: Double, a: Double = 1.0) {
        self.r = r
        self.g = g
        self.b = b
        self.a = a
    }

    var luminance: Double {
        0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    func withAlpha(_ alpha: Double) -> RGBColor {
        RGBColor(r: r, g: g, b: b, a: alpha)
    }

    func lerp(to other: RGBColor, fraction: Double) -> RGBColor {
        let t = min(max(fraction, 0.0), 1.0)
        return RGBColor(
            r: r + (other.r - r) * t,
            g: g + (other.g - g) * t,
            b: b + (other.b - b) * t,
            a: a + (other.a - a) * t
        )
    }

    var color: Color {
        Color(.sRGB, red: r, green: g, blue: b, opacity: a)
    }

    static let white = RGBColor(r: 1.0, g: 1.0, b: 1.0, a: 1.0)
    static let black = RGBColor(r: 0.0, g: 0.0, b: 0.0, a: 1.0)
}

func swiftUIColor(argb: UInt64) -> Color {
    RGBColor(argb: argb).color
}

func parseHexColorARGB(_ input: String) -> UInt64? {
    var clean = input.trimmingCharacters(in: .whitespacesAndNewlines)
    if clean.hasPrefix("#") {
        clean.removeFirst()
    }
    guard clean.count == 6 || clean.count == 8 else { return nil }
    guard let parsed = UInt64(clean, radix: 16) else { return nil }
    return 0xFF000000 | (parsed & 0x00FFFFFF)
}

func formatHexColor(_ argb: UInt64) -> String {
    String(format: "#%06X", locale: Locale(identifier: "en_US_POSIX"), UInt32(argb & 0x00FFFFFF))
}

struct RulerColors: Equatable {
    let isDark: Bool
    let background: Color
    let surface: Color
    let surfaceElevated: Color
    let surfaceBorder: Color
    let textPrimary: Color
    let textSecondary: Color
    let textMuted: Color
    let tickMajor: Color
    let tickHalf: Color
    let tickMinor: Color
    let tickFine: Color
    let gridHairline: Color
    let accent: Color
    let accentSoft: Color
    let onAccent: Color
    let caliperSecondary: Color
    let caliperSecondarySoft: Color
    let badgeBg: Color

    static let dark = RulerColors(
        isDark: true,
        background: swiftUIColor(argb: 0xFF000000),
        surface: swiftUIColor(argb: 0xFF14171E),
        surfaceElevated: swiftUIColor(argb: 0xFF1C202A),
        surfaceBorder: swiftUIColor(argb: 0xFF282D3B),
        textPrimary: swiftUIColor(argb: 0xFFF4F6FA),
        textSecondary: swiftUIColor(argb: 0xFFA9B2C3),
        textMuted: swiftUIColor(argb: 0xFF6B7487),
        tickMajor: swiftUIColor(argb: 0xFFF4F6FA),
        tickHalf: swiftUIColor(argb: 0xFFD5DCE8),
        tickMinor: swiftUIColor(argb: 0xFF8C96A8),
        tickFine: swiftUIColor(argb: 0xFF5D6678),
        gridHairline: swiftUIColor(argb: 0x14FFFFFF),
        accent: swiftUIColor(argb: 0xFFFF3B4E),
        accentSoft: swiftUIColor(argb: 0x29FF3B4E),
        onAccent: Color.white,
        caliperSecondary: swiftUIColor(argb: 0xFF38BDF8),
        caliperSecondarySoft: swiftUIColor(argb: 0x2638BDF8),
        badgeBg: swiftUIColor(argb: 0xE014171E)
    )

    static let amoled = RulerColors(
        isDark: true,
        background: swiftUIColor(argb: 0xFF000000),
        surface: swiftUIColor(argb: 0xFF000000),
        surfaceElevated: swiftUIColor(argb: 0xFF0C0E12),
        surfaceBorder: swiftUIColor(argb: 0xFF262B38),
        textPrimary: swiftUIColor(argb: 0xFFFFFFFF),
        textSecondary: swiftUIColor(argb: 0xFFB4BDCB),
        textMuted: swiftUIColor(argb: 0xFF6F7889),
        tickMajor: swiftUIColor(argb: 0xFFFFFFFF),
        tickHalf: swiftUIColor(argb: 0xFFDCE2EC),
        tickMinor: swiftUIColor(argb: 0xFF8C96A8),
        tickFine: swiftUIColor(argb: 0xFF565E70),
        gridHairline: swiftUIColor(argb: 0x16FFFFFF),
        accent: swiftUIColor(argb: 0xFFFF2E43),
        accentSoft: swiftUIColor(argb: 0x2EFF2E43),
        onAccent: Color.white,
        caliperSecondary: swiftUIColor(argb: 0xFF38BDF8),
        caliperSecondarySoft: swiftUIColor(argb: 0x2638BDF8),
        badgeBg: swiftUIColor(argb: 0xEB000000)
    )

    static let light = RulerColors(
        isDark: false,
        background: swiftUIColor(argb: 0xFFF7F8FA),
        surface: swiftUIColor(argb: 0xFFFFFFFF),
        surfaceElevated: swiftUIColor(argb: 0xFFF0F2F6),
        surfaceBorder: swiftUIColor(argb: 0xFFD8DEE8),
        textPrimary: swiftUIColor(argb: 0xFF11151C),
        textSecondary: swiftUIColor(argb: 0xFF475061),
        textMuted: swiftUIColor(argb: 0xFF7B8494),
        tickMajor: swiftUIColor(argb: 0xFF11151C),
        tickHalf: swiftUIColor(argb: 0xFF2B3342),
        tickMinor: swiftUIColor(argb: 0xFF5D677A),
        tickFine: swiftUIColor(argb: 0xFF8E97A8),
        gridHairline: swiftUIColor(argb: 0x1011151C),
        accent: swiftUIColor(argb: 0xFFDC2638),
        accentSoft: swiftUIColor(argb: 0x1FDC2638),
        onAccent: Color.white,
        caliperSecondary: swiftUIColor(argb: 0xFF0284C7),
        caliperSecondarySoft: swiftUIColor(argb: 0x1F0284C7),
        badgeBg: swiftUIColor(argb: 0xEBFFFFFF)
    )

    static func custom(bgArgb: UInt64, accentArgb: UInt64, tickArgb: UInt64) -> RulerColors {
        let bg = RGBColor(argb: 0xFF000000 | (bgArgb & 0x00FFFFFF))
        let accent = RGBColor(argb: 0xFF000000 | (accentArgb & 0x00FFFFFF))
        let tick = RGBColor(argb: 0xFF000000 | (tickArgb & 0x00FFFFFF))

        let isDark = bg.luminance < 0.45

        let surface: RGBColor
        let surfaceElevated: RGBColor
        let surfaceBorder: RGBColor
        let badgeBg: RGBColor
        let textSecondary: RGBColor
        let textMuted: RGBColor
        let tickMinor: RGBColor
        let tickFine: RGBColor
        let gridHairline: RGBColor

        if isDark {
            surface = bg.lerp(to: .white, fraction: 0.06)
            surfaceElevated = bg.lerp(to: .white, fraction: 0.11)
            surfaceBorder = bg.lerp(to: .white, fraction: 0.19)
            badgeBg = surface.withAlpha(0.88)
            textSecondary = tick.withAlpha(0.72)
            textMuted = tick.withAlpha(0.48)
            tickMinor = tick.withAlpha(0.58)
            tickFine = tick.withAlpha(0.38)
            gridHairline = tick.withAlpha(0.08)
        } else {
            surface = bg.lerp(to: .white, fraction: 0.75)
            surfaceElevated = bg.lerp(to: .black, fraction: 0.05)
            surfaceBorder = bg.lerp(to: .black, fraction: 0.14)
            badgeBg = surface.withAlpha(0.92)
            textSecondary = tick.withAlpha(0.76)
            textMuted = tick.withAlpha(0.52)
            tickMinor = tick.withAlpha(0.62)
            tickFine = tick.withAlpha(0.40)
            gridHairline = tick.withAlpha(0.07)
        }

        let caliperSecondary: RGBColor = (accent.b > accent.r + 0.25)
            ? RGBColor(argb: 0xFFF59E0B)
            : RGBColor(argb: 0xFF38BDF8)

        let onAccent: Color = accent.luminance > 0.65 ? .black : .white

        return RulerColors(
            isDark: isDark,
            background: bg.color,
            surface: surface.color,
            surfaceElevated: surfaceElevated.color,
            surfaceBorder: surfaceBorder.color,
            textPrimary: tick.color,
            textSecondary: textSecondary.color,
            textMuted: textMuted.color,
            tickMajor: tick.color,
            tickHalf: tick.withAlpha(0.86).color,
            tickMinor: tickMinor.color,
            tickFine: tickFine.color,
            gridHairline: gridHairline.color,
            accent: accent.color,
            accentSoft: accent.withAlpha(isDark ? 0.17 : 0.13).color,
            onAccent: onAccent,
            caliperSecondary: caliperSecondary.color,
            caliperSecondarySoft: caliperSecondary.withAlpha(0.15).color,
            badgeBg: badgeBg.color
        )
    }

    static func resolve(for settings: RulerSettings) -> RulerColors {
        switch settings.themeMode {
        case .dark:
            return .dark
        case .amoled:
            return .amoled
        case .light:
            return .light
        case .custom:
            return .custom(
                bgArgb: settings.customThemeBgArgb,
                accentArgb: settings.customThemeAccentArgb,
                tickArgb: settings.customThemeTickArgb
            )
        }
    }
}
