import SwiftUI
import UIKit

private enum AppScreen: Equatable {
    case ruler
    case settings
    case phoneSettings
    case detailedView
}

@main
struct TapeTechApp: App {
    @StateObject private var settingsStore = SettingsStore()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            TapeTechRootView(settingsStore: settingsStore)
                .onAppear {
                    UIApplication.shared.isIdleTimerDisabled = true
                }
                .onChange(of: scenePhase) { phase in
                    UIApplication.shared.isIdleTimerDisabled = (phase == .active)
                }
        }
    }
}

private struct TapeTechRootView: View {
    @ObservedObject var settingsStore: SettingsStore

    @State private var currentScreen: AppScreen = .ruler
    @State private var canvasSizePt: CGSize = UIScreen.main.bounds.size
    @State private var measureMode: MeasureMode = .singleZero
    @State private var zoomLevel: Double = 1.0
    @State private var line1Pt: CGFloat = 0.0
    @State private var line2Pt: CGFloat = 0.0
    @State private var linesInitialized: Bool = false
    @State private var activeLineIndex: Int = 1

    private var settings: RulerSettings {
        settingsStore.settings
    }

    private var colors: RulerColors {
        RulerColors.resolve(for: settings)
    }

    private var calibration: DisplayCalibration {
        let overrideSize: CGSize? = (canvasSizePt.width > 10.0 && canvasSizePt.height > 10.0)
            ? canvasSizePt
            : nil
        let metrics = DisplayCalibrationEngine.readScreenMetrics(overrideSizePt: overrideSize)
        return DisplayCalibrationEngine.computeCalibration(
            metrics: metrics,
            source: settings.calibrationSource,
            scaleFactor: settings.calibrationScaleFactor,
            phonePreset: settings.phonePreset,
            customWidthPx: settings.customPhoneWidthPx,
            customHeightPx: settings.customPhoneHeightPx,
            customDiagonalInches: settings.customPhoneDiagonalInches
        )
    }

    private var line1Mm: Double {
        guard canvasSizePt.height > 0.0 else { return 0.0 }
        return RulerMath.ptYToMm(
            line1Pt,
            canvasHeightPt: canvasSizePt.height,
            ptPerMm: calibration.ptPerMm,
            originMode: settings.originMode
        )
    }

    private var line2Mm: Double {
        guard canvasSizePt.height > 0.0 else { return 0.0 }
        return RulerMath.ptYToMm(
            line2Pt,
            canvasHeightPt: canvasSizePt.height,
            ptPerMm: calibration.ptPerMm,
            originMode: settings.originMode
        )
    }

    var body: some View {
        ZStack {
            colors.background.ignoresSafeArea()

            switch currentScreen {
            case .ruler:
                RulerScreen(
                    settings: settings,
                    calibration: calibration,
                    colors: colors,
                    measureMode: measureMode,
                    onMeasureModeChange: { measureMode = $0 },
                    zoomLevel: zoomLevel,
                    onZoomLevelChange: { zoomLevel = $0 },
                    line1Pt: line1Pt,
                    onLine1PtChange: { line1Pt = $0 },
                    line2Pt: line2Pt,
                    onLine2PtChange: { line2Pt = $0 },
                    activeLineIndex: activeLineIndex,
                    onActiveLineIndexChange: { activeLineIndex = $0 },
                    onCanvasSizeChange: { newSize in
                        canvasSizePt = newSize
                        ensureLinesReady(heightPt: newSize.height)
                    },
                    onUpdateSettings: { transform in
                        settingsStore.update(transform)
                    },
                    onOpenSettings: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            currentScreen = .settings
                        }
                    },
                    onOpenDetailedView: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            currentScreen = .detailedView
                        }
                    }
                )
                .transition(.opacity)

            case .settings:
                SettingsScreen(
                    settings: settings,
                    calibration: calibration,
                    colors: colors,
                    onUpdateSettings: { transform in
                        settingsStore.update(transform)
                    },
                    onOpenPhoneSettings: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            currentScreen = .phoneSettings
                        }
                    },
                    onBack: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            currentScreen = .ruler
                        }
                    }
                )
                .transition(.opacity)

            case .phoneSettings:
                PhoneSettingsScreen(
                    settings: settings,
                    calibration: calibration,
                    colors: colors,
                    onUpdateSettings: { transform in
                        settingsStore.update(transform)
                    },
                    onBack: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            currentScreen = .settings
                        }
                    }
                )
                .transition(.opacity)

            case .detailedView:
                DetailedMeasurementScreen(
                    settings: settings,
                    calibration: calibration,
                    colors: colors,
                    measureMode: measureMode,
                    line1Mm: line1Mm,
                    line2Mm: line2Mm,
                    line1Pt: line1Pt,
                    line2Pt: line2Pt,
                    zoomLevel: zoomLevel,
                    onBack: {
                        withAnimation(.easeInOut(duration: 0.2)) {
                            currentScreen = .ruler
                        }
                    }
                )
                .transition(.opacity)
            }
        }
        .preferredColorScheme(colors.isDark ? .dark : .light)
        .onAppear {
            ensureLinesReady(heightPt: canvasSizePt.height)
        }
        .onChange(of: settings.originMode) { _ in
            ensureLinesReady(heightPt: canvasSizePt.height)
        }
    }

    private func ensureLinesReady(heightPt: CGFloat) {
        guard heightPt > 10.0 else { return }
        if !linesInitialized {
            let maxClamp = max(heightPt - 24.0, 24.0)
            let raw1 = RulerMath.mmToPtY(
                45.0,
                canvasHeightPt: heightPt,
                ptPerMm: calibration.ptPerMm,
                originMode: settings.originMode
            )
            let raw2 = RulerMath.mmToPtY(
                95.0,
                canvasHeightPt: heightPt,
                ptPerMm: calibration.ptPerMm,
                originMode: settings.originMode
            )
            line1Pt = min(max(raw1, 24.0), maxClamp)
            line2Pt = min(max(raw2, 24.0), maxClamp)
            linesInitialized = true
        } else {
            line1Pt = min(max(line1Pt, 0.0), heightPt)
            line2Pt = min(max(line2Pt, 0.0), heightPt)
        }
    }
}
