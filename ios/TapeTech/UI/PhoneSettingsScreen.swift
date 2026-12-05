import SwiftUI
import UIKit

struct PhoneSettingsScreen: View {
    let settings: RulerSettings
    let calibration: DisplayCalibration
    let colors: RulerColors
    let onUpdateSettings: ((inout RulerSettings) -> Void) -> Void
    let onBack: () -> Void

    private let usLocale = Locale(identifier: "en_US_POSIX")
    @State private var lastDetected: DetectedScreenSize? = nil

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
            let dims = DisplayCalibrationEngine.activeSizeMm(
                widthPx: settings.customPhoneWidthPx,
                heightPx: settings.customPhoneHeightPx,
                diagonalInches: settings.customPhoneDiagonalInches
            )
            let diagStr = DisplayCalibrationEngine.formatDiagonalInches(settings.customPhoneDiagonalInches)
            return String(
                format: "%d × %d px · %@\" · %.1f × %.1f mm",
                locale: usLocale,
                settings.customPhoneWidthPx,
                settings.customPhoneHeightPx,
                diagStr,
                dims.widthMm,
                dims.heightMm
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
        let trimmedPx = settings.customPhonePxInput.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedDiag = settings.customPhoneDiagonalInput.trimmingCharacters(in: .whitespacesAndNewlines)
        let parsedPx = DisplayCalibrationEngine.parseCustomPixelSize(trimmedPx)
        let parsedDiag = DisplayCalibrationEngine.parseCustomDiagonalInches(trimmedDiag)
        let isPxInvalid = !trimmedPx.isEmpty && parsedPx == nil
        let isDiagInvalid = !trimmedDiag.isEmpty && parsedDiag == nil
        let isAllEmpty = trimmedPx.isEmpty && trimmedDiag.isEmpty

        let statusText: String
        let statusColor: Color
        let isSummaryMonospace: Bool

        if isPxInvalid {
            statusText = "Enter pixel width & height between 200–6000 × 300–10000 px (e.g. 1320 x 2868, 1216*2688, 1179, 2556)."
            statusColor = colors.textMuted
            isSummaryMonospace = false
        } else if isDiagInvalid {
            statusText = "Enter screen diagonal between 2.0\" and 20.0\" (e.g. 6.86)."
            statusColor = colors.textMuted
            isSummaryMonospace = false
        } else if isAllEmpty {
            statusText = "Enter pixel width & height using any separator (x, *, /, ., ,, -, _, space) and your screen's diagonal size."
            statusColor = colors.textSecondary
            isSummaryMonospace = false
        } else {
            let effectiveW = parsedPx?.widthPx ?? settings.customPhoneWidthPx
            let effectiveH = parsedPx?.heightPx ?? settings.customPhoneHeightPx
            let effectiveDiag = parsedDiag ?? settings.customPhoneDiagonalInches
            let ppi = DisplayCalibrationEngine.ppiFor(
                widthPx: effectiveW,
                heightPx: effectiveH,
                diagonalInches: effectiveDiag
            )
            let dims = DisplayCalibrationEngine.activeSizeMm(
                widthPx: effectiveW,
                heightPx: effectiveH,
                diagonalInches: effectiveDiag
            )
            let diagStr = DisplayCalibrationEngine.formatDiagonalInches(effectiveDiag)
            let prefix: String
            if let det = lastDetected {
                switch det.source {
                case .deviceSpec:
                    prefix = "Auto-detected (\(det.deviceLabel ?? "Device Spec"))"
                case .hardwareDpi:
                    prefix = "Auto-detected (Display DPI)"
                case .densityFallback:
                    prefix = "Auto-detected (Estimated — verify with credit card in Settings)"
                }
            } else {
                prefix = "Active"
            }
            statusText = String(
                format: "%@: %d × %d px · %@\" · %.0f PPI (%.1f × %.1f mm)",
                locale: usLocale,
                prefix,
                effectiveW,
                effectiveH,
                diagStr,
                ppi,
                dims.widthMm,
                dims.heightMm
            )
            statusColor = colors.accent
            isSummaryMonospace = true
        }

        return VStack(alignment: .leading, spacing: 12.0) {
            Button(action: {
                let liveMetrics = DisplayCalibrationEngine.readScreenMetrics()
                let detected = DisplayCalibrationEngine.detectScreenSize(metrics: liveMetrics)
                RulerHaptics.shared.click(enabled: settings.hapticsEnabled)
                lastDetected = detected
                onUpdateSettings { s in
                    s.phonePreset = .custom
                    s.customPhonePxInput = "\(detected.widthPx) x \(detected.heightPx)"
                    s.customPhoneDiagonalInput = DisplayCalibrationEngine.formatDiagonalInches(detected.diagonalInches)
                    s.customPhoneWidthPx = detected.widthPx
                    s.customPhoneHeightPx = detected.heightPx
                    s.customPhoneDiagonalInches = detected.diagonalInches
                }
            }) {
                HStack(spacing: 8.0) {
                    Image(systemName: "wand.and.stars")
                        .font(.system(size: 14.0, weight: .semibold))
                        .foregroundColor(colors.accent)
                    Text("Auto Detect Screen Size")
                        .font(.system(size: 13.0, weight: .semibold))
                        .foregroundColor(colors.accent)
                }
                .frame(maxWidth: .infinity)
                .padding(.horizontal, 12.0)
                .padding(.vertical, 10.0)
                .background(
                    RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                        .fill(colors.accentSoft)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                        .strokeBorder(colors.accent, lineWidth: 1.0)
                )
            }
            .buttonStyle(.plain)

            VStack(alignment: .leading, spacing: 6.0) {
                Text("Screen Resolution (px)")
                    .font(.system(size: 13.0, weight: .semibold))
                    .foregroundColor(colors.textPrimary)

                HStack(spacing: 8.0) {
                    TextField(
                        "e.g. 1320 x 2868",
                        text: Binding(
                            get: { settings.customPhonePxInput },
                            set: { newText in
                                lastDetected = nil
                                let parsed = DisplayCalibrationEngine.parseCustomPixelSize(newText)
                                onUpdateSettings { s in
                                    s.customPhonePxInput = newText
                                    if let parsed = parsed {
                                        s.customPhoneWidthPx = parsed.widthPx
                                        s.customPhoneHeightPx = parsed.heightPx
                                    }
                                }
                            }
                        )
                    )
                    .font(.system(size: 14.0, design: .monospaced))
                    .foregroundColor(colors.textPrimary)
                    .keyboardType(.numbersAndPunctuation)
                    .disableAutocorrection(true)

                    Text("px")
                        .font(.system(size: 13.0, design: .monospaced))
                        .foregroundColor(colors.textMuted)
                }
                .padding(.horizontal, 12.0)
                .padding(.vertical, 10.0)
                .background(
                    RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                        .fill(colors.surfaceElevated)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                        .strokeBorder(parsedPx != nil ? colors.accent : colors.surfaceBorder, lineWidth: 1.0)
                )
            }

            VStack(alignment: .leading, spacing: 6.0) {
                Text("Diagonal Size")
                    .font(.system(size: 13.0, weight: .semibold))
                    .foregroundColor(colors.textPrimary)

                HStack(spacing: 8.0) {
                    TextField(
                        "e.g. 6.86",
                        text: Binding(
                            get: { settings.customPhoneDiagonalInput },
                            set: { newText in
                                lastDetected = nil
                                let parsed = DisplayCalibrationEngine.parseCustomDiagonalInches(newText)
                                onUpdateSettings { s in
                                    s.customPhoneDiagonalInput = newText
                                    if let parsed = parsed {
                                        s.customPhoneDiagonalInches = parsed
                                    }
                                }
                            }
                        )
                    )
                    .font(.system(size: 14.0, design: .monospaced))
                    .foregroundColor(colors.textPrimary)
                    .keyboardType(.decimalPad)
                    .disableAutocorrection(true)

                    Text("\"")
                        .font(.system(size: 13.0, design: .monospaced))
                        .foregroundColor(colors.textMuted)
                }
                .padding(.horizontal, 12.0)
                .padding(.vertical, 10.0)
                .background(
                    RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                        .fill(colors.surfaceElevated)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 10.0, style: .continuous)
                        .strokeBorder(parsedDiag != nil ? colors.accent : colors.surfaceBorder, lineWidth: 1.0)
                )
            }

            Text(statusText)
                .font(isSummaryMonospace ? .system(size: 12.0, design: .monospaced) : .system(size: 12.0))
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
}
