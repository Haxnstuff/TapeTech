import SwiftUI
import UIKit

struct PhoneSettingsScreen: View {
    let settings: RulerSettings
    let calibration: DisplayCalibration
    let colors: RulerColors
    let onUpdateSettings: ((inout RulerSettings) -> Void) -> Void
    let onBack: () -> Void

    private let usLocale = Locale(identifier: "en_US_POSIX")

    var body: some View {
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
                .accessibilityLabel("Back to settings")

                Text("Phone")
                    .font(.system(size: 22.0, weight: .bold))
                    .foregroundColor(colors.textPrimary)

                Spacer()
            }
            .padding(.horizontal, 16.0)
            .padding(.vertical, 8.0)

            ScrollView {
                VStack(alignment: .leading, spacing: 12.0) {
                    Text("PHONE TYPE")
                        .font(.system(size: 11.0, weight: .bold))
                        .tracking(1.1)
                        .foregroundColor(colors.textMuted)
                        .padding(.horizontal, 4.0)

                    ForEach(PhonePreset.allCases) { preset in
                        let isSelected = settings.phonePreset == preset
                        Button(action: {
                            onUpdateSettings { $0.phonePreset = preset }
                        }) {
                            HStack(spacing: 12.0) {
                                Image(systemName: "iphone")
                                    .font(.system(size: 20.0, weight: .semibold))
                                    .foregroundColor(isSelected ? colors.accent : colors.textSecondary)

                                VStack(alignment: .leading, spacing: 2.0) {
                                    Text(preset.displayName)
                                        .font(.system(size: 15.0, weight: .bold))
                                        .foregroundColor(colors.textPrimary)
                                    Text(subtitle(for: preset))
                                        .font(.system(size: 12.0, design: .monospaced))
                                        .foregroundColor(colors.textSecondary)
                                        .multilineTextAlignment(.leading)
                                }

                                Spacer(minLength: 4.0)

                                if isSelected {
                                    Image(systemName: "checkmark.circle.fill")
                                        .font(.system(size: 20.0))
                                        .foregroundColor(colors.accent)
                                }
                            }
                            .padding(.horizontal, 16.0)
                            .padding(.vertical, 14.0)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(
                                RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                                    .fill(isSelected ? colors.accentSoft : colors.surface)
                            )
                            .overlay(
                                RoundedRectangle(cornerRadius: 16.0, style: .continuous)
                                    .strokeBorder(
                                        isSelected ? colors.accent : colors.surfaceBorder,
                                        lineWidth: isSelected ? 1.5 : 1.0
                                    )
                            )
                        }
                        .buttonStyle(.plain)
                    }

                    if settings.phonePreset == .custom {
                        Spacer().frame(height: 4.0)

                        Text("CUSTOM SCREEN SIZE")
                            .font(.system(size: 11.0, weight: .bold))
                            .tracking(1.1)
                            .foregroundColor(colors.textMuted)
                            .padding(.horizontal, 4.0)

                        customSizeEditorCard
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

    private func subtitle(for preset: PhonePreset) -> String {
        switch preset {
        case .custom:
            return String(
                format: "%.1f × %.1f mm (%.2f × %.2f in)",
                locale: usLocale,
                settings.customPhoneWidthMm,
                settings.customPhoneHeightMm,
                settings.customPhoneWidthMm / DisplayCalibrationEngine.mmPerInch,
                settings.customPhoneHeightMm / DisplayCalibrationEngine.mmPerInch
            )
        case .apple:
            let hwPpi = DisplayCalibrationEngine.hardwarePpi(
                for: calibration.deviceIdentifier,
                screenScale: calibration.screenScale,
                isPad: UIDevice.current.userInterfaceIdiom == .pad
            )
            let metrics = DisplayCalibrationEngine.readScreenMetrics(
                overrideSizePt: CGSize(width: calibration.widthPt, height: calibration.heightPt)
            )
            let appleCal = DisplayCalibrationEngine.computeCalibration(
                metrics: metrics,
                source: settings.calibrationSource,
                scaleFactor: 1.0,
                phonePreset: .apple
            )
            return String(
                format: "Auto %.0f PPI · %.1f × %.1f mm",
                locale: usLocale,
                hwPpi,
                appleCal.activeWidthMm,
                appleCal.activeHeightMm
            )
        default:
            let dims = DisplayCalibrationEngine.presetActiveSizeMm(preset)
            return String(
                format: "%@ · %.1f × %.1f mm",
                locale: usLocale,
                preset.modelSummary,
                dims.widthMm,
                dims.heightMm
            )
        }
    }

    private var customSizeEditorCard: some View {
        let trimmed = settings.customPhoneSizeInput.trimmingCharacters(in: .whitespacesAndNewlines)
        let parsedCurrent = DisplayCalibrationEngine.parseCustomPhoneSize(trimmed)
        let validMm = parsedCurrent.flatMap {
            DisplayCalibrationEngine.customSizeToMm($0, unit: settings.customPhoneSizeUnit)
        }
        let placeholderText = (settings.customPhoneSizeUnit == .mm) ? "e.g. 72 x 159" : "e.g. 2.82 x 6.24"

        let statusText: String
        let statusColor: Color
        if trimmed.isEmpty {
            statusText = "Enter your screen's width & height using any separator (x, *, /, ., ,, -, _, space)."
            statusColor = colors.textSecondary
        } else if let mmPair = validMm {
            statusText = String(
                format: "Active: %.1f × %.1f mm (%.2f × %.2f in)",
                locale: usLocale,
                mmPair.widthMm,
                mmPair.heightMm,
                mmPair.widthMm / DisplayCalibrationEngine.mmPerInch,
                mmPair.heightMm / DisplayCalibrationEngine.mmPerInch
            )
            statusColor = colors.accent
        } else {
            statusText = "Enter width & height (e.g. 72 x 159, 72*159, 72, 159)"
            statusColor = colors.textMuted
        }

        return VStack(alignment: .leading, spacing: 12.0) {
            // Unit toggle: mm vs in
            HStack(spacing: 4.0) {
                unitSegmentButton(unit: .mm, label: "mm")
                unitSegmentButton(unit: .inches, label: "in")
            }
            .padding(4.0)
            .background(
                RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                    .fill(colors.surfaceElevated)
            )

            TextField(
                placeholderText,
                text: Binding(
                    get: { settings.customPhoneSizeInput },
                    set: { newText in
                        let parsed = DisplayCalibrationEngine.parseCustomPhoneSize(newText)
                        let mmPair = parsed.flatMap {
                            DisplayCalibrationEngine.customSizeToMm($0, unit: settings.customPhoneSizeUnit)
                        }
                        onUpdateSettings { s in
                            s.customPhoneSizeInput = newText
                            if let mmPair = mmPair {
                                s.customPhoneWidthMm = mmPair.widthMm
                                s.customPhoneHeightMm = mmPair.heightMm
                            }
                        }
                    }
                )
            )
            .font(.system(size: 14.0, design: .monospaced))
            .foregroundColor(colors.textPrimary)
            .keyboardType(.numbersAndPunctuation)
            .disableAutocorrection(true)
            .padding(.horizontal, 12.0)
            .padding(.vertical, 10.0)
            .background(
                RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                    .fill(colors.surfaceElevated)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                    .strokeBorder(validMm != nil ? colors.accent : colors.surfaceBorder, lineWidth: 1.0)
            )

            Text(statusText)
                .font(validMm != nil ? .system(size: 12.0, design: .monospaced) : .system(size: 12.0))
                .foregroundColor(statusColor)
                .fixedSize(horizontal: false, vertical: true)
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

    private func unitSegmentButton(unit: CustomSizeUnit, label: String) -> some View {
        let selected = settings.customPhoneSizeUnit == unit
        return Button(action: {
            let parsed = DisplayCalibrationEngine.parseCustomPhoneSize(settings.customPhoneSizeInput)
            let converted = parsed.flatMap {
                DisplayCalibrationEngine.customSizeToMm($0, unit: unit)
            }
            onUpdateSettings { s in
                s.customPhoneSizeUnit = unit
                if let converted = converted {
                    s.customPhoneWidthMm = converted.widthMm
                    s.customPhoneHeightMm = converted.heightMm
                }
            }
        }) {
            Text(label)
                .font(.system(size: 12.0, weight: .semibold))
                .foregroundColor(selected ? colors.onAccent : colors.textSecondary)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 8.0)
                .background(
                    RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                        .fill(selected ? colors.accent : Color.clear)
                )
        }
        .buttonStyle(.plain)
    }
}
