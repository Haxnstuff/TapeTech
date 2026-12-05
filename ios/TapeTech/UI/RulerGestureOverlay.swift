import SwiftUI
import UIKit

struct RulerGestureOverlay: UIViewRepresentable {
    let measureMode: MeasureMode
    let zoomLevel: Double
    let line1Pt: CGFloat
    let line2Pt: CGFloat
    let canvasHeightPt: CGFloat
    let calibration: DisplayCalibration
    let unitSystem: UnitSystem
    let originMode: OriginMode
    let hapticsEnabled: Bool

    let onZoomLevelChange: (Double) -> Void
    let onLine1PtChange: (CGFloat) -> Void
    let onLine2PtChange: (CGFloat) -> Void
    let onActiveLineIndexChange: (Int) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(parent: self)
    }

    func makeUIView(context: Context) -> UIView {
        let view = UIView(frame: .zero)
        view.backgroundColor = .clear
        view.isMultipleTouchEnabled = true

        let pan = UIPanGestureRecognizer(
            target: context.coordinator,
            action: #selector(Coordinator.handlePan(_:))
        )
        pan.minimumNumberOfTouches = 1
        pan.maximumNumberOfTouches = 2
        pan.delegate = context.coordinator

        let pinch = UIPinchGestureRecognizer(
            target: context.coordinator,
            action: #selector(Coordinator.handlePinch(_:))
        )
        pinch.delegate = context.coordinator

        let tap = UITapGestureRecognizer(
            target: context.coordinator,
            action: #selector(Coordinator.handleTap(_:))
        )
        tap.cancelsTouchesInView = false
        tap.delegate = context.coordinator

        view.addGestureRecognizer(pan)
        view.addGestureRecognizer(pinch)
        view.addGestureRecognizer(tap)

        context.coordinator.panRecognizer = pan
        context.coordinator.pinchRecognizer = pinch
        return view
    }

    func updateUIView(_ uiView: UIView, context: Context) {
        context.coordinator.parent = self
        context.coordinator.syncFromParentIfIdle()
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var parent: RulerGestureOverlay
        weak var panRecognizer: UIPanGestureRecognizer?
        weak var pinchRecognizer: UIPinchGestureRecognizer?

        private var panActive = false
        private var pinchActive = false
        private var wasMultiTouch = false
        private var draggingIndex: Int = 1

        private var localLine1: CGFloat = 0.0
        private var localLine2: CGFloat = 0.0
        private var localZoom: Double = 1.0
        private var prevPanTranslationY: CGFloat = 0.0

        private var twoFingerMode: TwoFingerGestureMode = .undecided
        private var hasPairStart = false
        private var pairStartP1: CGPoint = .zero
        private var pairStartP2: CGPoint = .zero
        private var lastP1: CGPoint = .zero
        private var lastP2: CGPoint = .zero
        private var pairStartSpan: CGFloat = 0.0
        private var pairStartMidY: CGFloat = 0.0
        private var prevPairMidY: CGFloat = 0.0

        private let disambiguationSlopPt: CGFloat = 10.0

        init(parent: RulerGestureOverlay) {
            self.parent = parent
            self.localLine1 = parent.line1Pt
            self.localLine2 = parent.line2Pt
            self.localZoom = parent.zoomLevel
        }

        func syncFromParentIfIdle() {
            if !panActive && !pinchActive {
                localLine1 = parent.line1Pt
                localLine2 = parent.line2Pt
                localZoom = parent.zoomLevel
            }
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldRecognizeSimultaneouslyWith otherGestureRecognizer: UIGestureRecognizer
        ) -> Bool {
            let isOwnFirst = (gestureRecognizer === panRecognizer || gestureRecognizer === pinchRecognizer)
            let isOwnSecond = (otherGestureRecognizer === panRecognizer || otherGestureRecognizer === pinchRecognizer)
            return isOwnFirst && isOwnSecond
        }

        @objc func handleTap(_ recognizer: UITapGestureRecognizer) {
            guard recognizer.state == .ended,
                  parent.measureMode == .twoPoint,
                  let view = recognizer.view else {
                return
            }
            let y = recognizer.location(in: view).y
            let nearest = abs(y - parent.line1Pt) <= abs(y - parent.line2Pt) ? 1 : 2
            parent.onActiveLineIndexChange(nearest)
        }

        @objc func handlePan(_ recognizer: UIPanGestureRecognizer) {
            guard let view = recognizer.view else { return }

            switch recognizer.state {
            case .began:
                panActive = true
                if !pinchActive {
                    localLine1 = parent.line1Pt
                    localLine2 = parent.line2Pt
                    localZoom = parent.zoomLevel
                    wasMultiTouch = false
                    twoFingerMode = .undecided
                    hasPairStart = false
                }
                prevPanTranslationY = 0.0

                let translation = recognizer.translation(in: view)
                let downY = recognizer.location(in: view).y - translation.y
                if parent.measureMode == .singleZero {
                    draggingIndex = 1
                } else {
                    draggingIndex = abs(downY - localLine1) <= abs(downY - localLine2) ? 1 : 2
                }
                parent.onActiveLineIndexChange(draggingIndex)

                if recognizer.numberOfTouches >= 2 {
                    wasMultiTouch = true
                    let t0 = recognizer.location(ofTouch: 0, in: view)
                    let t1 = recognizer.location(ofTouch: 1, in: view)
                    processTwoFingerFrame(t0: t0, t1: t1, pinch: nil)
                } else if !wasMultiTouch {
                    applySingleFingerPan(translationY: translation.y)
                }

            case .changed:
                if recognizer.numberOfTouches >= 2 {
                    wasMultiTouch = true
                    let t0 = recognizer.location(ofTouch: 0, in: view)
                    let t1 = recognizer.location(ofTouch: 1, in: view)
                    processTwoFingerFrame(t0: t0, t1: t1, pinch: nil)
                } else if !wasMultiTouch && recognizer.numberOfTouches == 1 {
                    let translation = recognizer.translation(in: view)
                    applySingleFingerPan(translationY: translation.y)
                }

            case .ended, .cancelled, .failed:
                panActive = false
                if !pinchActive {
                    resetMultiTouchState()
                }

            default:
                break
            }
        }

        @objc func handlePinch(_ recognizer: UIPinchGestureRecognizer) {
            guard let view = recognizer.view else { return }

            switch recognizer.state {
            case .began:
                pinchActive = true
                wasMultiTouch = true
                if !panActive {
                    localLine1 = parent.line1Pt
                    localLine2 = parent.line2Pt
                    localZoom = parent.zoomLevel
                    twoFingerMode = .undecided
                    hasPairStart = false
                }
                if recognizer.numberOfTouches >= 2 {
                    let t0 = recognizer.location(ofTouch: 0, in: view)
                    let t1 = recognizer.location(ofTouch: 1, in: view)
                    processTwoFingerFrame(t0: t0, t1: t1, pinch: recognizer)
                } else {
                    recognizer.scale = 1.0
                }

            case .changed:
                wasMultiTouch = true
                if recognizer.numberOfTouches >= 2 {
                    let t0 = recognizer.location(ofTouch: 0, in: view)
                    let t1 = recognizer.location(ofTouch: 1, in: view)
                    processTwoFingerFrame(t0: t0, t1: t1, pinch: recognizer)
                } else {
                    recognizer.scale = 1.0
                }

            case .ended, .cancelled, .failed:
                pinchActive = false
                if !panActive {
                    resetMultiTouchState()
                }

            default:
                break
            }
        }

        private func resetMultiTouchState() {
            wasMultiTouch = false
            twoFingerMode = .undecided
            hasPairStart = false
            prevPanTranslationY = 0.0
        }

        private func applySingleFingerPan(translationY: CGFloat) {
            let deltaY = translationY - prevPanTranslationY
            prevPanTranslationY = translationY
            let maxH = parent.canvasHeightPt
            guard maxH > 0.0, abs(deltaY) > 0.05 else { return }

            let prevPt = (draggingIndex == 1) ? localLine1 : localLine2
            let updatedY = min(max(prevPt + deltaY, 0.0), maxH)
            if draggingIndex == 1 {
                localLine1 = updatedY
                parent.onLine1PtChange(updatedY)
            } else {
                localLine2 = updatedY
                parent.onLine2PtChange(updatedY)
            }

            RulerHaptics.shared.emitCrossingStepHaptic(
                prevPt: prevPt,
                nextPt: updatedY,
                canvasHeightPt: maxH,
                calibration: parent.calibration,
                unitSystem: parent.unitSystem,
                originMode: parent.originMode,
                enabled: parent.hapticsEnabled
            )
        }

        private func applyPinchScale(_ pinch: UIPinchGestureRecognizer?) {
            guard let pinch = pinch else { return }
            let scaleDelta = Double(pinch.scale)
            pinch.scale = 1.0
            guard abs(scaleDelta - 1.0) > 0.002 else { return }
            let nextZoom = min(max(localZoom * scaleDelta, RulerMath.minZoom), RulerMath.maxZoom)
            localZoom = nextZoom
            parent.onZoomLevelChange(nextZoom)
        }

        private func applyBothLinesShift(deltaY: CGFloat) {
            let maxH = parent.canvasHeightPt
            guard maxH > 0.0, abs(deltaY) > 0.05 else { return }
            let prevL1 = localLine1
            let (nextL1, nextL2) = RulerMath.shiftTwoPointSpan(
                line1Pt: localLine1,
                line2Pt: localLine2,
                deltaY: deltaY,
                maxHeightPt: maxH
            )
            localLine1 = nextL1
            localLine2 = nextL2
            parent.onLine1PtChange(nextL1)
            parent.onLine2PtChange(nextL2)

            RulerHaptics.shared.emitCrossingStepHaptic(
                prevPt: prevL1,
                nextPt: nextL1,
                canvasHeightPt: maxH,
                calibration: parent.calibration,
                unitSystem: parent.unitSystem,
                originMode: parent.originMode,
                enabled: parent.hapticsEnabled
            )
        }

        private func processTwoFingerFrame(
            t0: CGPoint,
            t1: CGPoint,
            pinch: UIPinchGestureRecognizer?
        ) {
            if parent.measureMode == .singleZero {
                applyPinchScale(pinch)
                return
            }

            if !hasPairStart {
                hasPairStart = true
                pairStartP1 = t0
                pairStartP2 = t1
                lastP1 = t0
                lastP2 = t1
                pairStartSpan = hypot(t0.x - t1.x, t0.y - t1.y)
                pairStartMidY = (t0.y + t1.y) / 2.0
                prevPairMidY = pairStartMidY
                pinch?.scale = 1.0
                return
            }

            // Match touches to prior finger identities so order never flips mid-gesture
            let directDist = hypot(t0.x - lastP1.x, t0.y - lastP1.y) + hypot(t1.x - lastP2.x, t1.y - lastP2.y)
            let swappedDist = hypot(t0.x - lastP2.x, t0.y - lastP2.y) + hypot(t1.x - lastP1.x, t1.y - lastP1.y)
            let p1 = (directDist <= swappedDist) ? t0 : t1
            let p2 = (directDist <= swappedDist) ? t1 : t0
            lastP1 = p1
            lastP2 = p2

            let currMidY = (p1.y + p2.y) / 2.0
            let currSpan = hypot(p1.x - p2.x, p1.y - p2.y)

            if twoFingerMode == .undecided {
                let cumDy1 = p1.y - pairStartP1.y
                let cumDy2 = p2.y - pairStartP2.y
                let totalPanY = abs(currMidY - pairStartMidY)
                let totalSpanDelta = abs(currSpan - pairStartSpan)
                twoFingerMode = RulerMath.classifyTwoFingerGesture(
                    cumDy1: cumDy1,
                    cumDy2: cumDy2,
                    totalPanY: totalPanY,
                    totalSpanDelta: totalSpanDelta,
                    thresholdPt: disambiguationSlopPt
                )

                if twoFingerMode == .panBothLines {
                    let initialDeltaY = currMidY - pairStartMidY
                    applyBothLinesShift(deltaY: initialDeltaY)
                    prevPairMidY = currMidY
                    pinch?.scale = 1.0
                } else if twoFingerMode == .zoom {
                    applyPinchScale(pinch)
                } else {
                    pinch?.scale = 1.0
                }
            } else if twoFingerMode == .panBothLines {
                let deltaY = currMidY - prevPairMidY
                prevPairMidY = currMidY
                applyBothLinesShift(deltaY: deltaY)
                pinch?.scale = 1.0
            } else {
                applyPinchScale(pinch)
            }
        }
    }
}
