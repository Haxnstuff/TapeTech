import Combine
import Foundation

final class SettingsStore: ObservableObject {
    private static let storageKey = "com.haxnstuff.tapetech.settings.v1"
    private static let migratedZoomDockKey = "com.haxnstuff.tapetech.migratedZoomDockV2"

    @Published var settings: RulerSettings {
        didSet {
            if settings != oldValue {
                save(settings)
            }
        }
    }

    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        if let data = defaults.data(forKey: Self.storageKey),
           var decoded = try? JSONDecoder().decode(RulerSettings.self, from: data) {
            Self.clamp(&decoded)
            if !defaults.bool(forKey: Self.migratedZoomDockKey) {
                defaults.set(true, forKey: Self.migratedZoomDockKey)
                if decoded.distancePanelPosition.snappedCorner == .bottomRight &&
                    (decoded.zoomPanelPosition.snappedCorner == .bottomLeft ||
                     decoded.zoomPanelPosition.snappedCorner == .bottomRight) &&
                    decoded.zoomPanelPosition.dockedSide == nil {
                    decoded.zoomPanelPosition = .docked(.left, fallbackCorner: .bottomLeft)
                    if let updated = try? JSONEncoder().encode(decoded) {
                        defaults.set(updated, forKey: Self.storageKey)
                    }
                }
            }
            self.settings = decoded
        } else {
            defaults.set(true, forKey: Self.migratedZoomDockKey)
            self.settings = RulerSettings()
        }
    }

    func update(_ transform: (inout RulerSettings) -> Void) {
        var copy = settings
        transform(&copy)
        Self.clamp(&copy)
        settings = copy
    }

    private static func clamp(_ settings: inout RulerSettings) {
        settings.calibrationScaleFactor = min(
            max(settings.calibrationScaleFactor, DisplayCalibrationEngine.minScaleFactor),
            DisplayCalibrationEngine.maxScaleFactor
        )
        settings.customPhoneWidthPx = min(
            max(settings.customPhoneWidthPx, DisplayCalibrationEngine.minCustomWidthPx),
            DisplayCalibrationEngine.maxCustomWidthPx
        )
        settings.customPhoneHeightPx = min(
            max(settings.customPhoneHeightPx, DisplayCalibrationEngine.minCustomHeightPx),
            DisplayCalibrationEngine.maxCustomHeightPx
        )
        settings.customPhoneDiagonalInches = min(
            max(settings.customPhoneDiagonalInches, DisplayCalibrationEngine.minCustomDiagonalInches),
            DisplayCalibrationEngine.maxCustomDiagonalInches
        )
    }

    private func save(_ value: RulerSettings) {
        guard let data = try? JSONEncoder().encode(value) else { return }
        defaults.set(data, forKey: Self.storageKey)
    }
}
