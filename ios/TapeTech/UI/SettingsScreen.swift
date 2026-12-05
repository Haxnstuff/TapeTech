import SwiftUI

struct SettingsScreen: View {
    let settings: RulerSettings
    let calibration: DisplayCalibration
    let colors: RulerColors
    let onUpdateSettings: ((inout RulerSettings) -> Void) -> Void
    let onOpenPhoneSettings: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0.0) {
            // Header Bar
            HStack(spacing: 12.0) {
                Button(action: onBack) {
                    Image(systemName: "arrow.left")
                        .font(.system(size: 18.0, weight: .semibold))
                        .foregroundColor(colors.textPrimary)
                        .frame(width: 44.0, height: 44.0)
                        .background(Circle().fill(colors.surface))
                        .overlay(Circle().strokeBorder(colors.surfaceBorder, lineWidth: 1.0))
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Back to ruler")

                Text("Settings")
                    .font(.system(size: 22.0, weight: .bold))
                    .foregroundColor(colors.textPrimary)

                Spacer()

                Button(action: onOpenPhoneSettings) {
                    HStack(spacing: 6.0) {
                        Image(systemName: "iphone")
                            .font(.system(size: 14.0, weight: .semibold))
                            .foregroundColor(colors.accent)
                        Text("Phone")
                            .font(.system(size: 13.0, weight: .semibold))
                            .foregroundColor(colors.textPrimary)
                    }
                    .padding(.horizontal, 14.0)
                    .padding(.vertical, 10.0)
                    .background(Capsule().fill(colors.surface))
                    .overlay(Capsule().strokeBorder(colors.surfaceBorder, lineWidth: 1.0))
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 16.0)
            .padding(.vertical, 8.0)

            ScrollView {
                VStack(alignment: .leading, spacing: 18.0) {
                    // 1. Measurement Units
                    sectionLabel("MEASUREMENT UNITS")
                    HStack(spacing: 12.0) {
                        optionCard(
                            title: "Metric",
                            subtitle: "cm · mm · 0.5 mm",
                            systemImage: "ruler",
                            selected: settings.unitSystem == .metric
                        ) {
                            onUpdateSettings { $0.unitSystem = .metric }
                        }
                        optionCard(
                            title: "Imperial",
                            subtitle: "in · 1/16 · 1/32\"",
                            systemImage: "ruler",
                            selected: settings.unitSystem == .imperial
                        ) {
                            onUpdateSettings { $0.unitSystem = .imperial }
                        }
                    }

                    // 2. Theme Appearance
                    sectionLabel("APPEARANCE")
                    VStack(spacing: 12.0) {
                        HStack(spacing: 12.0) {
                            optionCard(
                                title: "Dark",
                                subtitle: "Black · Slate Cards",
                                systemImage: "moon.fill",
                                selected: settings.themeMode == .dark
                            ) {
                                onUpdateSettings { $0.themeMode = .dark }
                            }
                            optionCard(
                                title: "AMOLED",
                                subtitle: "Pure Pitch Black",
                                systemImage: "circle.lefthalf.filled",
                                selected: settings.themeMode == .amoled
                            ) {
                                onUpdateSettings { $0.themeMode = .amoled }
                            }
                        }
                        HStack(spacing: 12.0) {
                            optionCard(
                                title: "Light",
                                subtitle: "Drafting Ivory",
                                systemImage: "sun.max.fill",
                                selected: settings.themeMode == .light
                            ) {
                                onUpdateSettings { $0.themeMode = .light }
                            }
                            optionCard(
                                title: "Custom",
                                subtitle: "Your Own Colors",
                                systemImage: "paintpalette.fill",
                                selected: settings.themeMode == .custom
                            ) {
                                onUpdateSettings { $0.themeMode = .custom }
                            }
                        }
                    }

                    if settings.themeMode == .custom {
                        CustomThemeEditorCard(
                            colors: colors,
                            bgArgb: settings.customThemeBgArgb,
                            accentArgb: settings.customThemeAccentArgb,
                            tickArgb: settings.customThemeTickArgb,
                            onBgChange: { value in onUpdateSettings { $0.customThemeBgArgb = value } },
                            onAccentChange: { value in onUpdateSettings { $0.customThemeAccentArgb = value } },
                            onTickChange: { value in onUpdateSettings { $0.customThemeTickArgb = value } },
                            onReset: {
                                onUpdateSettings {
                                    $0.customThemeBgArgb = 0xFF000000
                                    $0.customThemeAccentArgb = 0xFF00E5FF
                                    $0.customThemeTickArgb = 0xFFF4F6FA
                                }
                            }
                        )
                    }

                    // 3. On-Screen Info Options
                    sectionLabel("ON-SCREEN INFO")
                    settingsSurfaceCard {
                        VStack(spacing: 14.0) {
                            toggleRow(
                                title: "Secondary Unit Readout",
                                subtitle: "Show mm under cm, or decimal inches under fractions",
                                isOn: Binding(
                                    get: { settings.showSecondaryUnits },
                                    set: { val in onUpdateSettings { $0.showSecondaryUnits = val } }
                                )
                            )
                            toggleRow(
                                title: "Zoom & Precision Info",
                                subtitle: "Show zoom level and tick step in the distance panel",
                                isOn: Binding(
                                    get: { settings.showZoomDetails },
                                    set: { val in onUpdateSettings { $0.showZoomDetails = val } }
                                )
                            )
                            toggleRow(
                                title: "Scale & PPI Badge",
                                subtitle: "Show the 1:1 scale and PPI badge at the top",
                                isOn: Binding(
                                    get: { settings.showScaleBadge },
                                    set: { val in onUpdateSettings { $0.showScaleBadge = val } }
                                )
                            )
                            toggleRow(
                                title: "On-Screen Zoom Buttons",
                                subtitle: "Show − / 1.0× / + buttons (pinch-to-zoom always works)",
                                isOn: Binding(
                                    get: { settings.showZoomControls },
                                    set: { val in onUpdateSettings { $0.showZoomControls = val } }
                                )
                            )
                            toggleRow(
                                title: "Grid Guide Lines",
                                subtitle: "Draw subtle lines across each major cm or inch mark",
                                isOn: Binding(
                                    get: { settings.showGridLines },
                                    set: { val in onUpdateSettings { $0.showGridLines = val } }
                                )
                            )
                            toggleRow(
                                title: "Bubble Level",
                                subtitle: "Show a live spirit level right next to the ruler",
                                isOn: Binding(
                                    get: { settings.showBubbleLevel },
                                    set: { val in onUpdateSettings { $0.showBubbleLevel = val } }
                                )
                            )
                            toggleRow(
                                title: "Hold 4s for Detailed View",
                                subtitle: "Hold a panel for 4 seconds to open full measurement details",
                                isOn: Binding(
                                    get: { settings.holdForDetailsEnabled },
                                    set: { val in onUpdateSettings { $0.holdForDetailsEnabled = val } }
                                )
                            )
                        }
                    }

                    // 4. Ruler Edge & Zero Point
                    sectionLabel("RULER EDGE & ZERO POINT")
                    settingsSurfaceCard {
                        VStack(alignment: .leading, spacing: 14.0) {
                            VStack(alignment: .leading, spacing: 6.0) {
                                Text("Measuring Edge")
                                    .font(.system(size: 14.0, weight: .semibold))
                                    .foregroundColor(colors.textPrimary)
                                segmentedRow(
                                    options: [
                                        (.left, "Left"),
                                        (.right, "Right"),
                                        (.both, "Both")
                                    ],
                                    selected: settings.rulerEdge
                                ) { chosen in
                                    onUpdateSettings { $0.rulerEdge = chosen }
                                }
                            }

                            VStack(alignment: .leading, spacing: 6.0) {
                                Text("Zero Point")
                                    .font(.system(size: 14.0, weight: .semibold))
                                    .foregroundColor(colors.textPrimary)
                                segmentedRow(
                                    options: [
                                        (.topMargin, "6mm Safe"),
                                        (.topFlush, "Top Flush"),
                                        (.bottomTabletop, "Tabletop")
                                    ],
                                    selected: settings.originMode
                                ) { chosen in
                                    onUpdateSettings { $0.originMode = chosen }
                                }
                                Text(originDescription)
                                    .font(.system(size: 12.0))
                                    .foregroundColor(colors.textSecondary)
                            }

                            toggleRow(
                                title: "Haptic Feedback",
                                subtitle: "Vibrate only when sliding across full and half markings",
                                isOn: Binding(
                                    get: { settings.hapticsEnabled },
                                    set: { enabled in
                                        onUpdateSettings { $0.hapticsEnabled = enabled }
                                        if enabled {
                                            RulerHaptics.shared.click(enabled: true)
                                        }
                                    }
                                )
                            )
                        }
                    }

                    // 5. Calibration
                    sectionLabel("CALIBRATION")
                    settingsSurfaceCard {
                        VStack(alignment: .leading, spacing: 10.0) {
                            Text("Match a standard credit card's short edge (53.98 mm) to the bar below:")
                                .font(.system(size: 12.0))
                                .foregroundColor(colors.textSecondary)

                            // Drawn strictly at real physical dimensions: 53.98 mm * ptPerMm
                            Canvas { context, size in
                                let targetPt = CGFloat(DisplayCalibrationEngine.isoCardShortEdgeMm * calibration.ptPerMm)
                                let clampedPt = min(targetPt, max(size.width - 8.0, 1.0))
                                let startX = (size.width - clampedPt) / 2.0
                                let endX = startX + clampedPt
                                let midY = size.height / 2.0

                                var spanLine = Path()
                                spanLine.move(to: CGPoint(x: startX, y: midY))
                                spanLine.addLine(to: CGPoint(x: endX, y: midY))
                                context.stroke(spanLine, with: .color(colors.accent), lineWidth: 2.5)

                                var leftBracket = Path()
                                leftBracket.move(to: CGPoint(x: startX, y: 4.0))
                                leftBracket.addLine(to: CGPoint(x: startX, y: size.height - 4.0))
                                context.stroke(leftBracket, with: .color(colors.textPrimary), lineWidth: 2.0)

                                var rightBracket = Path()
                                rightBracket.move(to: CGPoint(x: endX, y: 4.0))
                                rightBracket.addLine(to: CGPoint(x: endX, y: size.height - 4.0))
                                context.stroke(rightBracket, with: .color(colors.textPrimary), lineWidth: 2.0)
                            }
                            .frame(maxWidth: .infinity)
                            .frame(height: 36.0)

                            HStack {
                                Text(String(format: "Scale: %.1f%%", locale: Locale(identifier: "en_US_POSIX"), settings.calibrationScaleFactor * 100.0))
                                    .font(.system(size: 12.0, weight: .medium, design: .monospaced).monospacedDigit())
                                    .foregroundColor(colors.textPrimary)

                                Spacer()

                                Button(action: {
                                    onUpdateSettings { $0.calibrationScaleFactor = 1.0 }
                                }) {
                                    HStack(spacing: 4.0) {
                                        Image(systemName: "arrow.counterclockwise")
                                            .font(.system(size: 12.0, weight: .semibold))
                                        Text("Reset")
                                            .font(.system(size: 12.0, weight: .semibold))
                                    }
                                    .foregroundColor(colors.accent)
                                    .padding(.vertical, 4.0)
                                    .padding(.horizontal, 6.0)
                                }
                                .buttonStyle(.plain)
                            }

                            Slider(
                                value: Binding(
                                    get: { settings.calibrationScaleFactor },
                                    set: { updated in
                                        onUpdateSettings { $0.calibrationScaleFactor = updated }
                                    }
                                ),
                                in: DisplayCalibrationEngine.minScaleFactor...DisplayCalibrationEngine.maxScaleFactor
                            )
                            .tint(colors.accent)
                        }
                    }

                    Spacer().frame(height: 24.0)
                }
                .padding(.horizontal, 16.0)
                .padding(.vertical, 12.0)
            }
        }
        .background(colors.background.ignoresSafeArea())
        .statusBarHidden(true)
    }

    private var originDescription: String {
        switch settings.originMode {
        case .topMargin:
            return "Starts 6.0 mm below the top glass edge so rounded corners never crop 0."
        case .topFlush:
            return "Starts at pixel row 0 (top display edge)."
        case .bottomTabletop:
            return "Stand phone upright on a flat surface; compensates +2.65 mm bottom bezel."
        }
    }

    private func sectionLabel(_ text: String) -> some View {
        Text(text)
            .font(.system(size: 11.0, weight: .bold))
            .tracking(1.1)
            .foregroundColor(colors.textMuted)
            .padding(.horizontal, 4.0)
    }

    private func settingsSurfaceCard<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        content()
            .padding(16.0)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(
                RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                    .fill(colors.surface)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                    .strokeBorder(colors.surfaceBorder, lineWidth: 1.0)
            )
    }

    private func optionCard(
        title: String,
        subtitle: String,
        systemImage: String,
        selected: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 6.0) {
                Image(systemName: systemImage)
                    .font(.system(size: 18.0, weight: .semibold))
                    .foregroundColor(selected ? colors.accent : colors.textSecondary)
                Text(title)
                    .font(.system(size: 15.0, weight: .bold))
                    .foregroundColor(colors.textPrimary)
                Text(subtitle)
                    .font(.system(size: 11.0, design: .monospaced))
                    .foregroundColor(colors.textSecondary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.85)
            }
            .padding(14.0)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(
                RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                    .fill(selected ? colors.accentSoft : colors.surface)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                    .strokeBorder(selected ? colors.accent : colors.surfaceBorder, lineWidth: selected ? 1.5 : 1.0)
            )
        }
        .buttonStyle(.plain)
    }

    private func segmentedRow<T: Equatable>(
        options: [(T, String)],
        selected: T,
        onSelect: @escaping (T) -> Void
    ) -> some View {
        HStack(spacing: 4.0) {
            ForEach(0..<options.count, id: \.self) { idx in
                let (value, label) = options[idx]
                let isSelected = value == selected
                Button(action: { onSelect(value) }) {
                    Text(label)
                        .font(.system(size: 12.0, weight: .semibold))
                        .foregroundColor(isSelected ? colors.onAccent : colors.textSecondary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8.0)
                        .background(
                            RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                                .fill(isSelected ? colors.accent : Color.clear)
                        )
                }
                .buttonStyle(.plain)
            }
        }
        .padding(4.0)
        .background(
            RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                .fill(colors.surfaceElevated)
        )
    }

    private func toggleRow(title: String, subtitle: String, isOn: Binding<Bool>) -> some View {
        HStack(spacing: 12.0) {
            VStack(alignment: .leading, spacing: 2.0) {
                Text(title)
                    .font(.system(size: 14.0, weight: .semibold))
                    .foregroundColor(colors.textPrimary)
                Text(subtitle)
                    .font(.system(size: 12.0))
                    .foregroundColor(colors.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 4.0)
            Toggle("", isOn: isOn)
                .labelsHidden()
                .tint(colors.accent)
        }
    }
}

private struct CustomThemeEditorCard: View {
    let colors: RulerColors
    let bgArgb: UInt64
    let accentArgb: UInt64
    let tickArgb: UInt64
    let onBgChange: (UInt64) -> Void
    let onAccentChange: (UInt64) -> Void
    let onTickChange: (UInt64) -> Void
    let onReset: () -> Void

    private let bgSwatches: [UInt64] = [
        0xFF000000, 0xFF0B111E, 0xFF141418, 0xFF0D1021,
        0xFF08140F, 0xFF160A0E, 0xFFF7F8FA, 0xFFF4EFE6
    ]
    private let accentSwatches: [UInt64] = [
        0xFFFF3B4E, 0xFF00E5FF, 0xFF22C55E, 0xFFF59E0B,
        0xFFA855F7, 0xFFEC4899, 0xFF3B82F6, 0xFFFFFFFF
    ]
    private let tickSwatches: [UInt64] = [
        0xFFF4F6FA, 0xFFFFFFFF, 0xFFF5E9D6, 0xFFBAE6FD,
        0xFFBBF7D0, 0xFFFDE68A, 0xFF11151C, 0xFF272B36
    ]

    private var previewColors: RulerColors {
        RulerColors.custom(bgArgb: bgArgb, accentArgb: accentArgb, tickArgb: tickArgb)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14.0) {
            HStack {
                Text("Custom Theme Colors")
                    .font(.system(size: 14.0, weight: .semibold))
                    .foregroundColor(colors.textPrimary)
                Spacer()
                Button(action: onReset) {
                    HStack(spacing: 4.0) {
                        Image(systemName: "arrow.counterclockwise")
                            .font(.system(size: 12.0, weight: .semibold))
                        Text("Reset")
                            .font(.system(size: 12.0, weight: .semibold))
                    }
                    .foregroundColor(colors.accent)
                }
                .buttonStyle(.plain)
            }

            // Live mini ruler strip preview
            ZStack(alignment: .bottomTrailing) {
                Canvas { context, size in
                    let w = size.width
                    let h = size.height
                    for i in 1...23 {
                        let x = w * (CGFloat(i) / 24.0)
                        let tickH: CGFloat
                        if i % 6 == 0 {
                            tickH = h * 0.56
                        } else if i % 3 == 0 {
                            tickH = h * 0.38
                        } else {
                            tickH = h * 0.24
                        }
                        let tickColor = (i % 6 == 0) ? previewColors.tickMajor : previewColors.tickMinor
                        var path = Path()
                        path.move(to: CGPoint(x: x, y: 0.0))
                        path.addLine(to: CGPoint(x: x, y: tickH))
                        context.stroke(path, with: .color(tickColor), lineWidth: (i % 6 == 0) ? 1.8 : 1.0)
                    }
                    let markerX = w * 0.62
                    var markerLine = Path()
                    markerLine.move(to: CGPoint(x: markerX, y: 0.0))
                    markerLine.addLine(to: CGPoint(x: markerX, y: h))
                    context.stroke(markerLine, with: .color(previewColors.accent), lineWidth: 2.0)

                    let markerBox = CGRect(x: markerX - 4.0, y: h - 8.0, width: 8.0, height: 8.0)
                    context.fill(Path(markerBox), with: .color(previewColors.accent))
                }

                Text("4.25 cm")
                    .font(.system(size: 10.0, weight: .bold, design: .monospaced).monospacedDigit())
                    .foregroundColor(previewColors.textPrimary)
                    .padding(.horizontal, 6.0)
                    .padding(.vertical, 2.0)
                    .background(
                        RoundedRectangle(cornerRadius: 6.0, style: .continuous)
                            .fill(previewColors.badgeBg)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 6.0, style: .continuous)
                            .strokeBorder(previewColors.surfaceBorder, lineWidth: 1.0)
                    )
                    .padding(.trailing, 8.0)
                    .padding(.bottom, 6.0)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 44.0)
            .background(previewColors.background)
            .clipShape(RoundedRectangle(cornerRadius: 10.0, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                    .strokeBorder(previewColors.surfaceBorder, lineWidth: 1.0)
            )

            CustomColorPickerRow(
                label: "Background",
                colorArgb: bgArgb,
                swatches: bgSwatches,
                colors: colors,
                onSelectColor: onBgChange
            )
            CustomColorPickerRow(
                label: "Accent & Hairline",
                colorArgb: accentArgb,
                swatches: accentSwatches,
                colors: colors,
                onSelectColor: onAccentChange
            )
            CustomColorPickerRow(
                label: "Ticks & Text",
                colorArgb: tickArgb,
                swatches: tickSwatches,
                colors: colors,
                onSelectColor: onTickChange
            )
        }
        .padding(16.0)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                .fill(colors.surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                .strokeBorder(colors.surfaceBorder, lineWidth: 1.0)
        )
    }
}

private struct CustomColorPickerRow: View {
    let label: String
    let colorArgb: UInt64
    let swatches: [UInt64]
    let colors: RulerColors
    let onSelectColor: (UInt64) -> Void

    @State private var hexText: String = ""

    private var isHexError: Bool {
        !hexText.isEmpty && parseHexColorARGB(hexText) == nil
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8.0) {
            HStack(spacing: 10.0) {
                Circle()
                    .fill(swiftUIColor(argb: colorArgb))
                    .frame(width: 20.0, height: 20.0)
                    .overlay(Circle().strokeBorder(colors.surfaceBorder, lineWidth: 1.0))

                Text(label)
                    .font(.system(size: 13.0, weight: .medium))
                    .foregroundColor(colors.textPrimary)

                Spacer()

                TextField("#000000", text: $hexText)
                    .font(.system(size: 12.0, design: .monospaced))
                    .foregroundColor(colors.textPrimary)
                    .textInputAutocapitalization(.characters)
                    .disableAutocorrection(true)
                    .padding(.horizontal, 10.0)
                    .padding(.vertical, 7.0)
                    .frame(width: 112.0)
                    .background(
                        RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                            .fill(colors.surfaceElevated)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                            .strokeBorder(
                                isHexError ? swiftUIColor(argb: 0xFFFF4D4F) : colors.surfaceBorder,
                                lineWidth: 1.0
                            )
                    )
                    .onChange(of: hexText) { updated in
                        let clamped = String(updated.prefix(9))
                        if clamped != updated {
                            hexText = clamped
                        }
                        if let valid = parseHexColorARGB(clamped),
                           (valid & 0x00FFFFFF) != (colorArgb & 0x00FFFFFF) {
                            onSelectColor(valid)
                        }
                    }
            }

            HStack {
                ForEach(swatches, id: \.self) { swatch in
                    let isSelected = (colorArgb & 0x00FFFFFF) == (swatch & 0x00FFFFFF)
                    Button(action: {
                        onSelectColor(swatch)
                        hexText = formatHexColor(swatch)
                    }) {
                        Circle()
                            .fill(swiftUIColor(argb: swatch))
                            .frame(width: 28.0, height: 28.0)
                            .overlay(
                                Circle().strokeBorder(
                                    isSelected ? colors.accent : colors.surfaceBorder,
                                    lineWidth: isSelected ? 2.5 : 1.0
                                )
                            )
                    }
                    .buttonStyle(.plain)

                    if swatch != swatches.last {
                        Spacer(minLength: 4.0)
                    }
                }
            }
        }
        .onAppear {
            hexText = formatHexColor(colorArgb)
        }
        .onChange(of: colorArgb) { updatedArgb in
            let formatted = formatHexColor(updatedArgb)
            if parseHexColorARGB(hexText) != updatedArgb {
                hexText = formatted
            }
        }
    }
}
