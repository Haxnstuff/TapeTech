import Combine
import Foundation

final class SettingsStore: ObservableObject {
    private static let storageKey = "com.haxnstuff.tapetech.settings.v1"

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
            decoded.calibrationScaleFactor = min(
                max(decoded.calibrationScaleFactor, DisplayCalibrationEngine.minScaleFactor),
                DisplayCalibrationEngine.maxScaleFactor
            )
            self.settings = decoded
        } else {
            self.settings = RulerSettings()
        }
    }

    func update(_ transform: (inout RulerSettings) -> Void) {
        var copy = settings
        transform(&copy)
        copy.calibrationScaleFactor = min(
            max(copy.calibrationScaleFactor, DisplayCalibrationEngine.minScaleFactor),
            DisplayCalibrationEngine.maxScaleFactor
        )
        settings = copy
    }

    private func save(_ value: RulerSettings) {
        guard let data = try? JSONEncoder().encode(value) else { return }
        defaults.set(data, forKey: Self.storageKey)
    }
}
