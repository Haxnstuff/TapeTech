import SwiftUI

struct DetailedMeasurementScreen: View {
    let settings: RulerSettings
    let calibration: DisplayCalibration
    let colors: RulerColors
    let measureMode: MeasureMode
    let line1Mm: Double
    let line2Mm: Double
    let line1Pt: CGFloat
    let line2Pt: CGFloat
    let zoomLevel: Double
    let onBack: () -> Void

    private let usLocale = Locale(identifier: "en_US_POSIX")

    private var measuredMm: Double {
        switch measureMode {
        case .singleZero: return line1Mm
        case .twoPoint: return abs(line2Mm - line1Mm)
        }
    }

    private var modeLabel: String {
        if measureMode == .twoPoint { return "Between A & B" }
        if settings.originMode == .bottomTabletop { return "Tabletop Height" }
        return "From 0"
    }

    private var primaryReadout: String {
        switch settings.unitSystem {
        case .metric:
            return RulerMath.formatMetricPrimary(measuredMm, highPrecision: true)
        case .imperial:
            return RulerMath.formatImperialFraction(
                measuredMm / DisplayCalibrationEngine.mmPerInch,
                denominator: 64
            )
        }
    }

    private var tickStepLabel: String {
        switch RulerMath.detailTierForZoom(zoomLevel) {
        case .coarse: return settings.unitSystem == .metric ? "5 mm" : "1/4\""
        case .standard: return settings.unitSystem == .metric ? "1 mm" : "1/16\""
        case .fine: return settings.unitSystem == .metric ? "0.5 mm" : "1/32\""
        }
    }

    private func formatInteger(_ value: Int) -> String {
        let formatter = NumberFormatter()
        formatter.locale = usLocale
        formatter.numberStyle = .decimal
        return formatter.string(from: NSNumber(value: value)) ?? "\(value)"
    }

    var body: some View {
        let absMm = abs(measuredMm)
        let cm = absMm / 10.0
        let inches = absMm / DisplayCalibrationEngine.mmPerInch
        let meters = absMm / 1000.0
        let feet = inches / 12.0
        let pixels = Int((absMm * calibration.pxPerMm).rounded())
        let line1Px = Int((Double(line1Pt) * Double(calibration.screenScale)).rounded())
        let line2Px = Int((Double(line2Pt) * Double(calibration.screenScale)).rounded())

        VStack(spacing: 0.0) {
            // Header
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

                VStack(alignment: .leading, spacing: 2.0) {
                    Text("Detailed View")
                        .font(.system(size: 22.0, weight: .bold))
                        .foregroundColor(colors.textPrimary)
                        .lineLimit(1)
                    Text("\(modeLabel) · \(settings.phonePreset.displayName)")
                        .font(.system(size: 12.0, design: .monospaced))
                        .foregroundColor(colors.textMuted)
                        .lineLimit(1)
                }

                Spacer()
            }
            .padding(.horizontal, 16.0)
            .padding(.vertical, 8.0)

            ScrollView {
                VStack(alignment: .leading, spacing: 20.0) {
                    // 1. Measurement & Conversions
                    detailSection("MEASUREMENT & CONVERSIONS") {
                        VStack(spacing: 0.0) {
                            VStack(spacing: 4.0) {
                                Text(modeLabel.uppercased(with: usLocale))
                                    .font(.system(size: 10.0, weight: .bold))
                                    .tracking(1.0)
                                    .foregroundColor(colors.textMuted)
                                Text(primaryReadout)
                                    .font(.system(size: 34.0, weight: .bold, design: .monospaced).monospacedDigit())
                                    .foregroundColor(colors.accent)
                                    .multilineTextAlignment(.center)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.top, 8.0)
                            .padding(.bottom, 14.0)

                            rowDivider
                            detailRow(
                                label: "Millimeters",
                                value: String(format: "%.2f mm", locale: usLocale, absMm)
                            )
                            rowDivider
                            detailRow(
                                label: "Centimeters",
                                value: String(format: "%.3f cm", locale: usLocale, cm)
                            )
                            rowDivider
                            detailRow(
                                label: "Inches (Fraction)",
                                value: RulerMath.formatImperialFraction(inches, denominator: 64)
                            )
                            rowDivider
                            detailRow(
                                label: "Inches (Decimal)",
                                value: String(format: "%.4f in", locale: usLocale, inches)
                            )
                            rowDivider
                            detailRow(
                                label: "Meters",
                                value: String(format: "%.4f m", locale: usLocale, meters)
                            )
                            rowDivider
                            detailRow(
                                label: "Feet",
                                value: String(format: "%.4f ft", locale: usLocale, feet)
                            )
                            rowDivider
                            detailRow(
                                label: "Screen Pixels",
                                value: "\(formatInteger(pixels)) px"
                            )
                        }
                    }

                    // 2. Markers & Ruler State
                    detailSection("MARKERS & RULER STATE") {
                        VStack(spacing: 0.0) {
                            detailRow(label: "Mode", value: modeLabel)
                            rowDivider
                            detailRow(
                                label: measureMode == .twoPoint ? "Point A" : "Line Position",
                                value: String(format: "%.2f mm", locale: usLocale, line1Mm),
                                secondaryValue: String(
                                    format: "%.3f in · y = %@ px",
                                    locale: usLocale,
                                    line1Mm / DisplayCalibrationEngine.mmPerInch,
                                    formatInteger(line1Px)
                                )
                            )
                            if measureMode == .twoPoint {
                                rowDivider
                                detailRow(
                                    label: "Point B",
                                    value: String(format: "%.2f mm", locale: usLocale, line2Mm),
                                    secondaryValue: String(
                                        format: "%.3f in · y = %@ px",
                                        locale: usLocale,
                                        line2Mm / DisplayCalibrationEngine.mmPerInch,
                                        formatInteger(line2Px)
                                    )
                                )
                            }
                            rowDivider
                            detailRow(
                                label: "Zero Point",
                                value: originLabel,
                                secondaryValue: settings.originMode == .bottomTabletop ? "+2.65 mm bezel" : nil
                            )
                            rowDivider
                            detailRow(label: "Measuring Edge", value: edgeLabel)
                            rowDivider
                            detailRow(
                                label: "Zoom & Tick Step",
                                value: String(format: "%.1f× · %@", locale: usLocale, zoomLevel, tickStepLabel)
                            )
                        }
                    }

                    // 3. Phone & Calibration
                    detailSection("PHONE & CALIBRATION") {
                        VStack(spacing: 0.0) {
                            detailRow(
                                label: "Phone Profile",
                                value: settings.phonePreset.displayName,
                                secondaryValue: settings.phonePreset == .custom
                                    ? "\(settings.customPhoneWidthPx) × \(settings.customPhoneHeightPx) px · \(DisplayCalibrationEngine.formatDiagonalInches(settings.customPhoneDiagonalInches))\""
                                    : settings.phonePreset.modelSummary
                            )
                            rowDivider
                            detailRow(
                                label: "Screen Resolution",
                                value: "\(calibration.widthPx) × \(calibration.heightPx) px"
                            )
                            rowDivider
                            detailRow(
                                label: "Density",
                                value: String(format: "%.2f PPI", locale: usLocale, calibration.effectivePpi),
                                secondaryValue: String(
                                    format: "%.3f px/mm · %.3f pt/mm",
                                    locale: usLocale,
                                    calibration.pxPerMm,
                                    calibration.ptPerMm
                                )
                            )
                            rowDivider
                            detailRow(
                                label: "Active Screen Size",
                                value: String(
                                    format: "%.2f × %.2f mm",
                                    locale: usLocale,
                                    calibration.activeWidthMm,
                                    calibration.activeHeightMm
                                ),
                                secondaryValue: String(
                                    format: "%.2f × %.2f in",
                                    locale: usLocale,
                                    calibration.activeWidthMm / DisplayCalibrationEngine.mmPerInch,
                                    calibration.activeHeightMm / DisplayCalibrationEngine.mmPerInch
                                )
                            )
                            rowDivider
                            detailRow(
                                label: "Calibration Scale",
                                value: String(format: "%.1f%%", locale: usLocale, settings.calibrationScaleFactor * 100.0)
                            )
                        }
                    }

                    Button(action: onBack) {
                        Text("Back to Ruler")
                            .font(.system(size: 14.0, weight: .bold))
                            .foregroundColor(colors.onAccent)
                            .frame(maxWidth: .infinity)
                            .frame(height: 48.0)
                            .background(
                                RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                                    .fill(colors.accent)
                            )
                    }
                    .buttonStyle(.plain)

                    Spacer().frame(height: 16.0)
                }
                .padding(.horizontal, 16.0)
                .padding(.vertical, 12.0)
            }
        }
        .background(colors.background.ignoresSafeArea())
        .statusBarHidden(true)
    }

    private var originLabel: String {
        switch settings.originMode {
        case .topMargin: return "6mm Safe"
        case .topFlush: return "Top Flush"
        case .bottomTabletop: return "Tabletop"
        }
    }

    private var edgeLabel: String {
        switch settings.rulerEdge {
        case .left: return "Left"
        case .right: return "Right"
        case .both: return "Both"
        }
    }

    private func detailSection<Content: View>(
        _ title: String,
        @ViewBuilder content: () -> Content
    ) -> some View {
        VStack(alignment: .leading, spacing: 8.0) {
            Text(title)
                .font(.system(size: 11.0, weight: .bold))
                .tracking(1.1)
                .foregroundColor(colors.textMuted)
                .padding(.horizontal, 4.0)

            content()
                .padding(.horizontal, 16.0)
                .padding(.vertical, 8.0)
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

    private var rowDivider: some View {
        Rectangle()
            .fill(colors.surfaceBorder.opacity(0.55))
            .frame(height: 0.75)
    }

    private func detailRow(
        label: String,
        value: String,
        secondaryValue: String? = nil
    ) -> some View {
        VStack(alignment: .trailing, spacing: 3.0) {
            HStack(alignment: .firstTextBaseline, spacing: 12.0) {
                Text(label)
                    .font(.system(size: 13.0))
                    .foregroundColor(colors.textSecondary)
                    .lineLimit(1)
                Spacer(minLength: 4.0)
                Text(value)
                    .font(.system(size: 13.0, weight: .semibold, design: .monospaced).monospacedDigit())
                    .foregroundColor(colors.textPrimary)
                    .multilineTextAlignment(.trailing)
            }
            if let secondaryValue = secondaryValue {
                Text(secondaryValue)
                    .font(.system(size: 11.5, design: .monospaced).monospacedDigit())
                    .foregroundColor(colors.textMuted)
                    .multilineTextAlignment(.trailing)
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
        }
        .padding(.vertical, 9.0)
    }
}
