import CoreGraphics
import Foundation
import UIKit

final class RulerHaptics {
    static let shared = RulerHaptics()

    private let mediumGenerator = UIImpactFeedbackGenerator(style: .medium)
    private let lightGenerator = UIImpactFeedbackGenerator(style: .light)
    private var lastTickUptime: TimeInterval = 0.0

    init() {
        mediumGenerator.prepare()
        lightGenerator.prepare()
    }

    func halfTick(enabled: Bool) {
        guard enabled else { return }
        let now = ProcessInfo.processInfo.systemUptime
        guard now - lastTickUptime >= 0.028 else { return }
        lastTickUptime = now
        lightGenerator.impactOccurred(intensity: 0.7)
        lightGenerator.prepare()
    }

    func majorTick(enabled: Bool) {
        guard enabled else { return }
        let now = ProcessInfo.processInfo.systemUptime
        guard now - lastTickUptime >= 0.016 else { return }
        lastTickUptime = now
        mediumGenerator.impactOccurred(intensity: 1.0)
        mediumGenerator.prepare()
    }

    func click(enabled: Bool) {
        guard enabled else { return }
        mediumGenerator.impactOccurred(intensity: 0.85)
        mediumGenerator.prepare()
    }

    func emitCrossingStepHaptic(
        prevPt: CGFloat,
        nextPt: CGFloat,
        canvasHeightPt: CGFloat,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        enabled: Bool
    ) {
        guard enabled, canvasHeightPt > 0.0, calibration.ptPerMm > 0.0 else { return }
        let prevMm = RulerMath.ptYToMm(
            prevPt,
            canvasHeightPt: canvasHeightPt,
            ptPerMm: calibration.ptPerMm,
            originMode: originMode
        )
        let nextMm = RulerMath.ptYToMm(
            nextPt,
            canvasHeightPt: canvasHeightPt,
            ptPerMm: calibration.ptPerMm,
            originMode: originMode
        )
        switch RulerMath.detectFullOrHalfMarkingCrossing(
            prevMm: prevMm,
            nextMm: nextMm,
            unitSystem: unitSystem
        ) {
        case .full:
            majorTick(enabled: true)
        case .half:
            halfTick(enabled: true)
        case .none:
            break
        }
    }
}
