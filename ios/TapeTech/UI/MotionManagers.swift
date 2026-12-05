import Combine
import CoreMotion
import SwiftUI

final class RulerMotionManager: ObservableObject {
    @Published private(set) var targetAngle: Double = 0.0
    @Published private(set) var snappedMod360: Int = 0
    @Published private(set) var bubbleLevelReading: BubbleLevelReading = BubbleLevelReading()

    var isSideways: Bool {
        snappedMod360 == 90 || snappedMod360 == 270
    }

    private let motionManager = CMMotionManager()
    private var isRunning = false
    private var bubbleLevelEnabled = false

    private var filteredX: Double = 0.0
    private var filteredY: Double = 0.0
    private var filteredZ: Double = 0.0
    private var filterInitialized = false
    private let lowPassAlpha: Double = 0.18

    func start(bubbleLevelEnabled: Bool) {
        self.bubbleLevelEnabled = bubbleLevelEnabled
        if !bubbleLevelEnabled {
            bubbleLevelReading = BubbleLevelReading()
        }
        guard !isRunning else { return }
        guard motionManager.isDeviceMotionAvailable else { return }

        isRunning = true
        filterInitialized = false
        motionManager.deviceMotionUpdateInterval = 1.0 / 60.0
        motionManager.startDeviceMotionUpdates(to: .main) { [weak self] motion, _ in
            guard let self = self, let motion = motion else { return }
            self.processGravity(motion.gravity)
        }
    }

    func setBubbleLevelEnabled(_ enabled: Bool) {
        bubbleLevelEnabled = enabled
        if !enabled {
            bubbleLevelReading = BubbleLevelReading()
            filterInitialized = false
        }
    }

    func stop() {
        guard isRunning else { return }
        isRunning = false
        motionManager.stopDeviceMotionUpdates()
    }

    deinit {
        motionManager.stopDeviceMotionUpdates()
    }

    private func processGravity(_ gravity: CMAcceleration) {
        // Convert CoreMotion gravity vector (downward in g) to Android Sensor.TYPE_GRAVITY
        // reaction vector (upward in m/s^2, where upright portrait is (0, +9.81, 0)).
        let gx = -gravity.x * 9.81
        let gy = -gravity.y * 9.81
        let gz = -gravity.z * 9.81

        // 1. Cardinal panel counter-rotation with 58° hysteresis
        let ax = gravity.x * 9.81
        let ay = gravity.y * 9.81
        let az = gravity.z * 9.81
        let magnitudeSq = ax * ax + ay * ay
        let sensorDegrees: Int
        if magnitudeSq * 4.0 >= az * az {
            let angle = atan2(-ay, ax) * 180.0 / .pi
            let raw = 90 - Int(angle.rounded())
            sensorDegrees = ((raw % 360) + 360) % 360
        } else {
            sensorDegrees = -1
        }

        let nextMod360 = RulerMath.snapOrientationToPanelRotation(
            sensorDegrees: sensorDegrees,
            currentUiRotationMod360: snappedMod360
        )
        if nextMod360 != snappedMod360 {
            snappedMod360 = nextMod360
            targetAngle = RulerMath.shortestTargetAngle(
                currentTargetDeg: targetAngle,
                nextUiRotationMod360: nextMod360
            )
        }

        // 2. Low-pass filtered spirit bubble level reading
        guard bubbleLevelEnabled else { return }
        if !filterInitialized {
            filteredX = gx
            filteredY = gy
            filteredZ = gz
            filterInitialized = true
        } else {
            filteredX += lowPassAlpha * (gx - filteredX)
            filteredY += lowPassAlpha * (gy - filteredY)
            filteredZ += lowPassAlpha * (gz - filteredZ)
        }

        let nextReading = RulerMath.computeBubbleLevelReading(
            gx: filteredX,
            gy: filteredY,
            gz: filteredZ
        )
        if abs(nextReading.tiltDegrees - bubbleLevelReading.tiltDegrees) > 0.02 ||
            nextReading.isLevel != bubbleLevelReading.isLevel ||
            nextReading.isVerticalPlumb != bubbleLevelReading.isVerticalPlumb {
            bubbleLevelReading = nextReading
        }
    }
}

/// Custom iOS 16 SwiftUI Layout that smoothly interpolates layout bounds between `(w, h)`
/// at 0°/180° and `(h, w)` at 90°/270° while rotating its child around center.
struct RotatedBoundsLayout: Layout, Animatable {
    var degrees: Double

    var animatableData: Double {
        get { degrees }
        set { degrees = newValue }
    }

    func sizeThatFits(
        proposal: ProposedViewSize,
        subviews: Subviews,
        cache: inout ()
    ) -> CGSize {
        guard let child = subviews.first else { return .zero }
        let rad = degrees * .pi / 180.0
        let s = sin(rad)
        let sideways = CGFloat(s * s)

        let childProposal: ProposedViewSize
        if let pw = proposal.width, let ph = proposal.height {
            childProposal = ProposedViewSize(
                width: max(1.0, pw * (1.0 - sideways) + ph * sideways),
                height: max(1.0, ph * (1.0 - sideways) + pw * sideways)
            )
        } else {
            childProposal = .unspecified
        }

        let childSize = child.sizeThatFits(childProposal)
        return RulerMath.interpolatedRotatedLayoutSize(
            width: childSize.width,
            height: childSize.height,
            degrees: degrees
        )
    }

    func placeSubviews(
        in bounds: CGRect,
        proposal: ProposedViewSize,
        subviews: Subviews,
        cache: inout ()
    ) {
        guard let child = subviews.first else { return }
        let rad = degrees * .pi / 180.0
        let s = sin(rad)
        let sideways = CGFloat(s * s)
        let childW = max(1.0, bounds.width * (1.0 - sideways) + bounds.height * sideways)
        let childH = max(1.0, bounds.height * (1.0 - sideways) + bounds.width * sideways)
        let childSize = child.sizeThatFits(ProposedViewSize(width: childW, height: childH))
        child.place(
            at: CGPoint(x: bounds.midX, y: bounds.midY),
            anchor: .center,
            proposal: ProposedViewSize(childSize)
        )
    }
}
