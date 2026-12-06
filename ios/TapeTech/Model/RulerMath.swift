import CoreGraphics
import Foundation

enum RulerMath {
    static let minZoom: Double = 0.5
    static let maxZoom: Double = 25.0
    static let zoomStops: [Double] = [0.5, 1.0, 2.0, 4.0, 8.0, 12.0, 16.0, 20.0, 25.0]

    static func detailTierForZoom(_ zoomLevel: Double) -> ZoomDetailTier {
        if zoomLevel < 0.85 {
            return .coarse
        } else if zoomLevel < 1.75 {
            return .standard
        } else {
            return .fine
        }
    }

    static func nextZoomIn(_ current: Double) -> Double {
        zoomStops.first { $0 > current + 0.05 } ?? maxZoom
    }

    static func nextZoomOut(_ current: Double) -> Double {
        zoomStops.last { $0 < current - 0.05 } ?? minZoom
    }

    static func originYPt(
        canvasHeightPt: CGFloat,
        ptPerMm: Double,
        originMode: OriginMode
    ) -> CGFloat {
        switch originMode {
        case .topMargin:
            return CGFloat(DisplayCalibrationEngine.topMarginMm * ptPerMm)
        case .topFlush:
            return 0.0
        case .bottomTabletop:
            return canvasHeightPt + CGFloat(DisplayCalibrationEngine.bottomBezelMm * ptPerMm)
        }
    }

    static func mmToPtY(
        _ mm: Double,
        canvasHeightPt: CGFloat,
        ptPerMm: Double,
        originMode: OriginMode
    ) -> CGFloat {
        let origin = Double(originYPt(canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode))
        switch originMode {
        case .topMargin, .topFlush:
            return CGFloat(origin + mm * ptPerMm)
        case .bottomTabletop:
            return CGFloat(origin - mm * ptPerMm)
        }
    }

    static func ptYToMm(
        _ yPt: CGFloat,
        canvasHeightPt: CGFloat,
        ptPerMm: Double,
        originMode: OriginMode
    ) -> Double {
        guard ptPerMm > 0.0 else { return 0.0 }
        let origin = Double(originYPt(canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode))
        switch originMode {
        case .topMargin, .topFlush:
            return (Double(yPt) - origin) / ptPerMm
        case .bottomTabletop:
            return (origin - Double(yPt)) / ptPerMm
        }
    }

    /// Generates edge ruler ticks strictly at 1:1 true real-world coordinates in SwiftUI points.
    /// `zoomLevel` only controls subdivision density (0.5mm / 1/32" visibility), never scale.
    static func generateEdgeTicks(
        canvasHeightPt: CGFloat,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        zoomLevel: Double
    ) -> [TickMark] {
        guard canvasHeightPt > 0.0, calibration.ptPerMm > 0.0 else { return [] }

        let tier = detailTierForZoom(zoomLevel)
        let ptPerMm = calibration.ptPerMm

        let topMm = ptYToMm(0.0, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
        let bottomMm = ptYToMm(canvasHeightPt, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
        let minVisibleMm = max(0.0, min(topMm, bottomMm))
        let maxVisibleMm = max(topMm, bottomMm)
        guard maxVisibleMm >= 0.0 else { return [] }

        switch unitSystem {
        case .metric:
            return generateMetricEdgeTicks(
                minVisibleMm: minVisibleMm,
                maxVisibleMm: maxVisibleMm,
                canvasHeightPt: canvasHeightPt,
                ptPerMm: ptPerMm,
                originMode: originMode,
                tier: tier
            )
        case .imperial:
            return generateImperialEdgeTicks(
                minVisibleMm: minVisibleMm,
                maxVisibleMm: maxVisibleMm,
                canvasHeightPt: canvasHeightPt,
                ptPerMm: ptPerMm,
                originMode: originMode,
                tier: tier
            )
        }
    }

    private static func generateMetricEdgeTicks(
        minVisibleMm: Double,
        maxVisibleMm: Double,
        canvasHeightPt: CGFloat,
        ptPerMm: Double,
        originMode: OriginMode,
        tier: ZoomDetailTier
    ) -> [TickMark] {
        let stepMm: Double
        let unitsPerCm: Int
        switch tier {
        case .coarse:
            stepMm = 5.0
            unitsPerCm = 2
        case .standard:
            stepMm = 1.0
            unitsPerCm = 10
        case .fine:
            stepMm = 0.5
            unitsPerCm = 20
        }

        let startIndex = max(0, Int(ceil((minVisibleMm - 1e-6) / stepMm)))
        let endIndex = Int(floor((maxVisibleMm + 1e-6) / stepMm))
        guard endIndex >= startIndex else { return [] }

        var ticks: [TickMark] = []
        ticks.reserveCapacity(endIndex - startIndex + 1)
        let halfCmUnits = unitsPerCm / 2
        let oneMmUnits = (tier == .fine) ? 2 : 1

        for index in startIndex...endIndex {
            let valueMm = Double(index) * stepMm
            let posPt = mmToPtY(valueMm, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
            if posPt < -2.0 || posPt > canvasHeightPt + 2.0 { continue }

            let level: TickLevel
            if index % unitsPerCm == 0 {
                level = .major
            } else if index % halfCmUnits == 0 {
                level = .half
            } else if tier == .fine && index % oneMmUnits != 0 {
                level = .ultraFine
            } else {
                level = .minor
            }
            let label: String? = (level == .major) ? "\(index / unitsPerCm)" : nil
            ticks.append(TickMark(positionPt: posPt, valueMm: valueMm, level: level, label: label))
        }
        return ticks
    }

    private static func generateImperialEdgeTicks(
        minVisibleMm: Double,
        maxVisibleMm: Double,
        canvasHeightPt: CGFloat,
        ptPerMm: Double,
        originMode: OriginMode,
        tier: ZoomDetailTier
    ) -> [TickMark] {
        let denom: Int
        switch tier {
        case .coarse: denom = 4
        case .standard: denom = 16
        case .fine: denom = 32
        }

        let minInches = minVisibleMm / DisplayCalibrationEngine.mmPerInch
        let maxInches = maxVisibleMm / DisplayCalibrationEngine.mmPerInch

        let startIndex = max(0, Int(ceil((minInches - 1e-6) * Double(denom))))
        let endIndex = Int(floor((maxInches + 1e-6) * Double(denom)))
        guard endIndex >= startIndex else { return [] }

        var ticks: [TickMark] = []
        ticks.reserveCapacity(endIndex - startIndex + 1)

        for index in startIndex...endIndex {
            let valueInches = Double(index) / Double(denom)
            let valueMm = valueInches * DisplayCalibrationEngine.mmPerInch
            let posPt = mmToPtY(valueMm, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
            if posPt < -2.0 || posPt > canvasHeightPt + 2.0 { continue }

            let level = imperialTickLevel(index: index, denom: denom)
            let label: String?
            switch level {
            case .major:
                label = "\(index / denom)"
            case .half:
                if tier != .coarse {
                    let whole = index / denom
                    label = (whole == 0) ? "1/2" : "\(whole) 1/2"
                } else {
                    label = nil
                }
            default:
                label = nil
            }
            ticks.append(TickMark(positionPt: posPt, valueMm: valueMm, level: level, label: label))
        }
        return ticks
    }

    private static func imperialTickLevel(index: Int, denom: Int) -> TickLevel {
        if index % denom == 0 { return .major }
        let halfStep = denom / 2
        if halfStep > 0 && index % halfStep == 0 { return .half }
        let quarterStep = denom / 4
        if quarterStep > 0 && index % quarterStep == 0 { return .quarter }
        let eighthStep = denom / 8
        if eighthStep > 0 && index % eighthStep == 0 { return .minor }
        let sixteenthStep = denom / 16
        if sixteenthStep > 0 && index % sixteenthStep == 0 { return .ultraFine }
        return .micro
    }

    static func imperialLoupeDenominator(_ zoomLevel: Double) -> Int {
        let effectiveZoom = min(max(zoomLevel, minZoom), maxZoom)
        if effectiveZoom >= 16.0 { return 256 }
        if effectiveZoom >= 8.0 { return 128 }
        if effectiveZoom >= 3.0 { return 64 }
        if effectiveZoom >= 1.75 { return 32 }
        return 16
    }

    static func loupeTickStepMm(unitSystem: UnitSystem, zoomLevel: Double) -> Double {
        let effectiveZoom = min(max(zoomLevel, minZoom), maxZoom)
        switch unitSystem {
        case .metric:
            if effectiveZoom >= 12.0 { return 0.05 }
            if effectiveZoom >= 2.5 { return 0.1 }
            return 0.5
        case .imperial:
            return DisplayCalibrationEngine.mmPerInch / Double(imperialLoupeDenominator(zoomLevel))
        }
    }

    /// Generates optically magnified ticks for the precision Loupe viewport centered on `centerMm`.
    static func generateLoupeTicks(
        centerMm: Double,
        loupeHeightPt: CGFloat,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        zoomLevel: Double
    ) -> [LoupeTick] {
        guard loupeHeightPt > 0.0, calibration.ptPerMm > 0.0 else { return [] }
        let effectiveZoom = min(max(zoomLevel, minZoom), maxZoom)
        let zoomedPtPerMm = calibration.ptPerMm * effectiveZoom
        let halfSpanMm = (Double(loupeHeightPt) / 2.0) / zoomedPtPerMm
        let minMm = max(0.0, centerMm - halfSpanMm)
        let maxMm = centerMm + halfSpanMm
        guard maxMm >= 0.0 else { return [] }

        let directionSign: Double = (originMode == .bottomTabletop) ? -1.0 : 1.0

        switch unitSystem {
        case .metric:
            let stepMm = loupeTickStepMm(unitSystem: .metric, zoomLevel: zoomLevel)
            let unitsPerCm = Int((10.0 / stepMm).rounded())
            let unitsPer5Mm = Int((5.0 / stepMm).rounded())
            let unitsPer1Mm = Int((1.0 / stepMm).rounded())
            let unitsPerHalfMm = max(1, Int((0.5 / stepMm).rounded()))
            let unitsPer02Mm = max(1, Int((0.2 / stepMm).rounded()))
            let unitsPer01Mm = max(1, Int((0.1 / stepMm).rounded()))

            let startIndex = max(0, Int(ceil((minMm - 1e-6) / stepMm)))
            let endIndex = Int(floor((maxMm + 1e-6) / stepMm))
            guard endIndex >= startIndex else { return [] }

            var result: [LoupeTick] = []
            for index in startIndex...endIndex {
                let valueMm = Double(index) * stepMm
                let offsetPt = CGFloat((valueMm - centerMm) * zoomedPtPerMm * directionSign)
                if abs(offsetPt) > loupeHeightPt / 2.0 + 2.0 { continue }

                let level: TickLevel
                if index % unitsPerCm == 0 {
                    level = .major
                } else if index % unitsPer5Mm == 0 {
                    level = .half
                } else if index % unitsPer1Mm == 0 {
                    level = .quarter
                } else if stepMm <= 0.1 && index % unitsPerHalfMm == 0 {
                    level = .minor
                } else if stepMm < 0.1 && index % unitsPer01Mm == 0 {
                    level = .ultraFine
                } else if stepMm < 0.5 {
                    level = .micro
                } else {
                    level = .minor
                }

                let label: String?
                if index % unitsPerCm == 0 {
                    label = "\(index / unitsPerCm) cm"
                } else if index % unitsPer1Mm == 0 && effectiveZoom >= 2.0 {
                    label = "\(index / unitsPer1Mm)"
                } else if stepMm <= 0.1 && index % unitsPerHalfMm == 0 && effectiveZoom >= 8.0 {
                    label = String(format: "%.1f", locale: usLocale, valueMm)
                } else if stepMm <= 0.1 && index % unitsPer02Mm == 0 && effectiveZoom >= 14.0 {
                    label = String(format: "%.1f", locale: usLocale, valueMm)
                } else if stepMm <= 0.1 && index % unitsPer01Mm == 0 && effectiveZoom >= 20.0 {
                    label = String(format: "%.1f", locale: usLocale, valueMm)
                } else {
                    label = nil
                }

                result.append(LoupeTick(offsetPt: offsetPt, valueInUnit: valueMm, level: level, label: label))
            }
            return result

        case .imperial:
            let denom = imperialLoupeDenominator(zoomLevel)
            let minIn = minMm / DisplayCalibrationEngine.mmPerInch
            let maxIn = maxMm / DisplayCalibrationEngine.mmPerInch
            let startIndex = max(0, Int(ceil((minIn - 1e-6) * Double(denom))))
            let endIndex = Int(floor((maxIn + 1e-6) * Double(denom)))
            guard endIndex >= startIndex else { return [] }

            var result: [LoupeTick] = []
            for index in startIndex...endIndex {
                let valueIn = Double(index) / Double(denom)
                let valueMm = valueIn * DisplayCalibrationEngine.mmPerInch
                let offsetPt = CGFloat((valueMm - centerMm) * zoomedPtPerMm * directionSign)
                if abs(offsetPt) > loupeHeightPt / 2.0 + 2.0 { continue }

                let level: TickLevel
                if index % denom == 0 {
                    level = .major
                } else if index % (denom / 2) == 0 {
                    level = .half
                } else if index % (denom / 4) == 0 {
                    level = .quarter
                } else if index % (denom / 8) == 0 {
                    level = .minor
                } else if denom >= 16 && index % (denom / 16) == 0 {
                    level = .minor
                } else if denom >= 32 && index % (denom / 32) == 0 {
                    level = .ultraFine
                } else {
                    level = .micro
                }

                let label: String?
                if index % denom == 0 {
                    label = "\(index / denom)\""
                } else if denom >= 8 && index % (denom / 4) == 0 {
                    label = formatImperialFraction(valueIn, denominator: 4)
                } else if denom >= 16 && index % (denom / 8) == 0 && effectiveZoom >= 3.0 {
                    label = formatImperialFraction(valueIn, denominator: 8)
                } else if denom >= 32 && index % (denom / 16) == 0 && effectiveZoom >= 6.0 {
                    label = formatImperialFraction(valueIn, denominator: 16)
                } else if denom >= 64 && index % (denom / 32) == 0 && effectiveZoom >= 12.0 {
                    label = formatImperialFraction(valueIn, denominator: 32)
                } else if denom >= 128 && index % (denom / 64) == 0 && effectiveZoom >= 16.0 {
                    label = formatImperialFraction(valueIn, denominator: 64)
                } else if denom >= 256 && index % (denom / 128) == 0 && effectiveZoom >= 20.0 {
                    label = formatImperialFraction(valueIn, denominator: 128)
                } else {
                    label = nil
                }

                result.append(LoupeTick(offsetPt: offsetPt, valueInUnit: valueIn, level: level, label: label))
            }
            return result
        }
    }

    /// Snaps an accumulated `rawTargetPt` position during zoom-panel scrolling onto the nearest
    /// visible loupe tick mark, returning `(snappedPt, clampedRawPt)`.
    static func snapZoomDragToLoupeTick(
        rawTargetPt: CGFloat,
        canvasHeightPt: CGFloat,
        calibration: DisplayCalibration,
        unitSystem: UnitSystem,
        originMode: OriginMode,
        zoomLevel: Double
    ) -> (snappedPt: CGFloat, clampedRawPt: CGFloat) {
        guard canvasHeightPt > 0.0, calibration.ptPerMm > 0.0 else {
            return (rawTargetPt, rawTargetPt)
        }
        let ptPerMm = calibration.ptPerMm
        let stepMm = loupeTickStepMm(unitSystem: unitSystem, zoomLevel: zoomLevel)
        let topMm = ptYToMm(0.0, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
        let bottomMm = ptYToMm(canvasHeightPt, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
        let minVisibleMm = max(0.0, min(topMm, bottomMm))
        let maxVisibleMm = max(topMm, bottomMm)
        let minIndex = max(0, Int(ceil((minVisibleMm - 1e-6) / stepMm)))
        let maxIndex = Int(floor((maxVisibleMm + 1e-6) / stepMm))
        if maxIndex < minIndex {
            let clamped = min(max(rawTargetPt, 0.0), canvasHeightPt)
            return (clamped, clamped)
        }

        let minTickPt = min(max(mmToPtY(Double(minIndex) * stepMm, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode), 0.0), canvasHeightPt)
        let maxTickPt = min(max(mmToPtY(Double(maxIndex) * stepMm, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode), 0.0), canvasHeightPt)
        let lowPt = min(minTickPt, maxTickPt)
        let highPt = max(minTickPt, maxTickPt)
        let clampedRawPt = min(max(rawTargetPt, lowPt), highPt)

        let rawMm = ptYToMm(clampedRawPt, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode)
        let snappedIndex = min(max(Int((rawMm / stepMm).rounded()), minIndex), maxIndex)
        let snappedPt = min(max(mmToPtY(Double(snappedIndex) * stepMm, canvasHeightPt: canvasHeightPt, ptPerMm: ptPerMm, originMode: originMode), 0.0), canvasHeightPt)
        return (snappedPt, clampedRawPt)
    }

    private static let usLocale = Locale(identifier: "en_US_POSIX")

    static func formatMetricPrimary(_ mm: Double, highPrecision: Bool) -> String {
        let cm = abs(mm) / 10.0
        let sign = mm < -0.005 ? "-" : ""
        if highPrecision {
            return String(format: "%@%.3f cm", locale: usLocale, sign, cm)
        } else {
            return String(format: "%@%.2f cm", locale: usLocale, sign, cm)
        }
    }

    static func formatMetricSecondary(_ mm: Double, highPrecision: Bool) -> String {
        let absMm = abs(mm)
        let sign = mm < -0.005 ? "-" : ""
        if highPrecision {
            return String(format: "%@%.2f mm", locale: usLocale, sign, absMm)
        } else {
            return String(format: "%@%.1f mm", locale: usLocale, sign, absMm)
        }
    }

    static func formatImperialFraction(_ inches: Double, denominator: Int = 16) -> String {
        let safeDenom = max(denominator, 1)
        let sign = inches < -1e-5 ? "-" : ""
        let absInches = abs(inches)
        let totalTicks = Int((absInches * Double(safeDenom)).rounded())
        let whole = totalTicks / safeDenom
        let remainder = totalTicks % safeDenom
        if remainder == 0 {
            return "\(sign)\(whole)\""
        }
        let divisor = gcd(remainder, safeDenom)
        let num = remainder / divisor
        let den = safeDenom / divisor
        if whole == 0 {
            return "\(sign)\(num)/\(den)\""
        } else {
            return "\(sign)\(whole) \(num)/\(den)\""
        }
    }

    static func formatImperialDecimal(_ inches: Double) -> String {
        String(format: "%.3f in", locale: usLocale, inches)
    }

    static func formatZoom(_ zoom: Double) -> String {
        String(format: "%.1f", locale: usLocale, zoom)
    }

    private static func gcd(_ a: Int, _ b: Int) -> Int {
        var x = abs(a)
        var y = abs(b)
        while y != 0 {
            let t = x % y
            x = y
            y = t
        }
        return x == 0 ? 1 : x
    }

    /// Maps orientation sensor degrees (0..359 CW, or -1 when flat) to a cardinal UI counter-rotation
    /// in {0, 90, 180, 270} with 58° hysteresis.
    static func snapOrientationToPanelRotation(sensorDegrees: Int, currentUiRotationMod360: Int) -> Int {
        let normCurrRaw = ((currentUiRotationMod360 % 360) + 360) % 360
        let normalizedCurrent = (((normCurrRaw + 45) / 90) % 4) * 90
        if sensorDegrees < 0 { return normalizedCurrent }

        let normalizedSensor = ((sensorDegrees % 360) + 360) % 360
        let currentSensorTarget = (360 - normalizedCurrent) % 360
        let rawDiff = abs(normalizedSensor - currentSensorTarget)
        let dist = min(rawDiff, 360 - rawDiff)
        if dist <= 58 { return normalizedCurrent }

        let snappedSensor = (((normalizedSensor + 45) / 90) % 4) * 90
        return (360 - snappedSensor) % 360
    }

    /// Adjusts `currentTargetDeg` by the shortest signed delta [-180, 180) to reach `nextUiRotationMod360`.
    static func shortestTargetAngle(currentTargetDeg: Double, nextUiRotationMod360: Int) -> Double {
        let currentMod = (currentTargetDeg.truncatingRemainder(dividingBy: 360.0) + 360.0)
            .truncatingRemainder(dividingBy: 360.0)
        let nextMod = Double(((nextUiRotationMod360 % 360) + 360) % 360)
        var delta = (nextMod - currentMod + 540.0).truncatingRemainder(dividingBy: 360.0) - 180.0
        if delta >= 180.0 {
            delta -= 360.0
        }
        return currentTargetDeg + delta
    }

    /// Axis-aligned bounding box size of a `width x height` rectangle rotated by `degrees`.
    static func rotatedBoundsSize(width: CGFloat, height: CGFloat, degrees: Double) -> CGSize {
        let rad = degrees * .pi / 180.0
        let absCos = CGFloat(abs(cos(rad)))
        let absSin = CGFloat(abs(sin(rad)))
        let rotW = width * absCos + height * absSin
        let rotH = width * absSin + height * absCos
        return CGSize(width: rotW, height: rotH)
    }

    /// Smoothly interpolates layout footprint between `(width, height)` at 0°/180° and
    /// `(height, width)` at 90°/270° without expanding mid-tilt bounding boxes.
    static func interpolatedRotatedLayoutSize(width: CGFloat, height: CGFloat, degrees: Double) -> CGSize {
        let rad = degrees * .pi / 180.0
        let s = sin(rad)
        let sidewaysFraction = CGFloat(s * s)
        let layoutW = width * (1.0 - sidewaysFraction) + height * sidewaysFraction
        let layoutH = height * (1.0 - sidewaysFraction) + width * sidewaysFraction
        return CGSize(width: layoutW, height: layoutH)
    }

    /// Translates both A and B lines together by `deltaY` while preserving exact spacing at edges.
    static func shiftTwoPointSpan(
        line1Pt: CGFloat,
        line2Pt: CGFloat,
        deltaY: CGFloat,
        maxHeightPt: CGFloat
    ) -> (CGFloat, CGFloat) {
        guard maxHeightPt > 0.0 else { return (line1Pt, line2Pt) }
        let minLine = min(line1Pt, line2Pt)
        let maxLine = max(line1Pt, line2Pt)
        let clampedDelta = min(max(deltaY, -minLine), maxHeightPt - maxLine)
        let next1 = min(max(line1Pt + clampedDelta, 0.0), maxHeightPt)
        let next2 = min(max(line2Pt + clampedDelta, 0.0), maxHeightPt)
        return (next1, next2)
    }

    /// Distinguishes a two-finger parallel vertical drag from a pinch-to-zoom gesture.
    static func classifyTwoFingerGesture(
        cumDy1: CGFloat,
        cumDy2: CGFloat,
        totalPanY: CGFloat,
        totalSpanDelta: CGFloat,
        thresholdPt: CGFloat
    ) -> TwoFingerGestureMode {
        if max(totalPanY, totalSpanDelta) < thresholdPt {
            return .undecided
        }
        let sameYDirection = (cumDy1 > 1.0 && cumDy2 > 1.0) || (cumDy1 < -1.0 && cumDy2 < -1.0)
        if sameYDirection && totalPanY >= totalSpanDelta * 0.85 {
            return .panBothLines
        } else {
            return .zoom
        }
    }

    static func nearestPanelCorner(
        centerX: CGFloat,
        centerY: CGFloat,
        screenWidth: CGFloat,
        screenHeight: CGFloat
    ) -> PanelCorner {
        let isRight = centerX >= screenWidth / 2.0
        let isBottom = centerY >= screenHeight / 2.0
        switch (isRight, isBottom) {
        case (false, false): return .topLeft
        case (true, false): return .topRight
        case (false, true): return .bottomLeft
        case (true, true): return .bottomRight
        }
    }

    static func resolvePanelPosition(
        pos: PanelPosition,
        panelW: CGFloat,
        panelH: CGFloat,
        areaW: CGFloat,
        areaH: CGFloat
    ) -> CGPoint {
        let maxX = max(areaW - panelW, 0.0)
        let maxY = max(areaH - panelH, 0.0)
        switch pos.snappedCorner {
        case .topLeft:
            return CGPoint(x: 0.0, y: 0.0)
        case .topRight:
            return CGPoint(x: maxX, y: 0.0)
        case .bottomLeft:
            return CGPoint(x: 0.0, y: maxY)
        case .bottomRight:
            return CGPoint(x: maxX, y: maxY)
        case .none:
            let xf = CGFloat(min(max(pos.xFraction, 0.0), 1.0))
            let yf = CGFloat(min(max(pos.yFraction, 0.0), 1.0))
            return CGPoint(x: xf * maxX, y: yf * maxY)
        }
    }

    static func detectCornerSnap(
        x: CGFloat,
        y: CGFloat,
        maxX: CGFloat,
        maxY: CGFloat,
        snapThresholdPt: CGFloat
    ) -> PanelCorner? {
        let snapX = maxX > 1.0 ? min(snapThresholdPt, maxX * 0.22) : snapThresholdPt
        let snapY = maxY > 1.0 ? min(snapThresholdPt, maxY * 0.22) : snapThresholdPt
        let corners: [(PanelCorner, CGPoint)] = [
            (.topLeft, CGPoint(x: 0.0, y: 0.0)),
            (.topRight, CGPoint(x: maxX, y: 0.0)),
            (.bottomLeft, CGPoint(x: 0.0, y: maxY)),
            (.bottomRight, CGPoint(x: maxX, y: maxY))
        ]
        var bestCorner: PanelCorner?
        var bestDist = CGFloat.greatestFiniteMagnitude
        for (corner, pt) in corners {
            if abs(x - pt.x) <= snapX && abs(y - pt.y) <= snapY {
                let d = hypot(x - pt.x, y - pt.y)
                if d < bestDist {
                    bestDist = d
                    bestCorner = corner
                }
            }
        }
        return bestCorner
    }

    static func adjacentPanelDockCandidates(
        panelW: CGFloat,
        panelH: CGFloat,
        fixedX: CGFloat,
        fixedY: CGFloat,
        fixedW: CGFloat,
        fixedH: CGFloat,
        areaW: CGFloat,
        areaH: CGFloat,
        gapPt: CGFloat
    ) -> [PanelDockCandidate] {
        let maxX = max(areaW - panelW, 0.0)
        let maxY = max(areaH - panelH, 0.0)
        let eps: CGFloat = 0.5

        let anchorInBottomHalf = (fixedY + fixedH / 2.0) >= areaH / 2.0
        let dockY: CGFloat = anchorInBottomHalf
            ? min(max(fixedY + fixedH - panelH, 0.0), maxY)
            : min(max(fixedY, 0.0), maxY)

        var candidates: [PanelDockCandidate] = []
        let leftX = fixedX - gapPt - panelW
        if leftX >= -eps {
            candidates.append(PanelDockCandidate(side: .left, x: min(max(leftX, 0.0), maxX), y: dockY))
        }
        let rightX = fixedX + fixedW + gapPt
        if rightX <= maxX + eps {
            candidates.append(PanelDockCandidate(side: .right, x: min(max(rightX, 0.0), maxX), y: dockY))
        }
        return candidates
    }

    static func detectAdjacentPanelDock(
        x: CGFloat,
        y: CGFloat,
        panelW: CGFloat,
        panelH: CGFloat,
        fixedX: CGFloat,
        fixedY: CGFloat,
        fixedW: CGFloat,
        fixedH: CGFloat,
        areaW: CGFloat,
        areaH: CGFloat,
        gapPt: CGFloat,
        snapThresholdPt: CGFloat
    ) -> PanelDockCandidate? {
        let candidates = adjacentPanelDockCandidates(
            panelW: panelW,
            panelH: panelH,
            fixedX: fixedX,
            fixedY: fixedY,
            fixedW: fixedW,
            fixedH: fixedH,
            areaW: areaW,
            areaH: areaH,
            gapPt: gapPt
        )
        guard !candidates.isEmpty else { return nil }

        let dockThresholdX = snapThresholdPt * 1.35
        let dockThresholdY = snapThresholdPt * 1.5
        let directMatches = candidates.filter {
            abs(x - $0.x) <= dockThresholdX && abs(y - $0.y) <= dockThresholdY
        }
        if let bestDirect = directMatches.min(by: {
            hypot(x - $0.x, y - $0.y) < hypot(x - $1.x, y - $1.y)
        }) {
            return bestDirect
        }

        let eps: CGFloat = 0.5
        let overlapsHorizontally = x < fixedX + fixedW + gapPt - eps &&
            x + panelW + gapPt - eps > fixedX
        let verticalOverlap = min(y + panelH, fixedY + fixedH) - max(y, fixedY)
        let minPanelH = max(min(panelH, fixedH), 1.0)
        let nearDockBand = candidates.contains { abs(y - $0.y) <= dockThresholdY }
        if overlapsHorizontally && (verticalOverlap >= minPanelH * 0.4 || nearDockBand) {
            return candidates.min(by: {
                hypot(x - $0.x, y - $0.y) < hypot(x - $1.x, y - $1.y)
            })
        }

        return nil
    }

    static func resolveDockedPanelPosition(
        pos: PanelPosition,
        panelW: CGFloat,
        panelH: CGFloat,
        fixedX: CGFloat,
        fixedY: CGFloat,
        fixedW: CGFloat,
        fixedH: CGFloat,
        areaW: CGFloat,
        areaH: CGFloat,
        gapPt: CGFloat
    ) -> CGPoint {
        if let preferredSide = pos.dockedSide {
            let candidates = adjacentPanelDockCandidates(
                panelW: panelW,
                panelH: panelH,
                fixedX: fixedX,
                fixedY: fixedY,
                fixedW: fixedW,
                fixedH: fixedH,
                areaW: areaW,
                areaH: areaH,
                gapPt: gapPt
            )
            if let exact = candidates.first(where: { $0.side == preferredSide }) {
                return CGPoint(x: exact.x, y: exact.y)
            }
            if let opposite = candidates.first {
                return CGPoint(x: opposite.x, y: opposite.y)
            }
        }

        let raw = resolvePanelPosition(
            pos: pos,
            panelW: panelW,
            panelH: panelH,
            areaW: areaW,
            areaH: areaH
        )
        return resolveNonOverlappingPosition(
            desiredX: raw.x,
            desiredY: raw.y,
            panelW: panelW,
            panelH: panelH,
            fixedX: fixedX,
            fixedY: fixedY,
            fixedW: fixedW,
            fixedH: fixedH,
            areaW: areaW,
            areaH: areaH,
            gapPt: gapPt
        )
    }

    static func resolveNonOverlappingPosition(
        desiredX: CGFloat,
        desiredY: CGFloat,
        panelW: CGFloat,
        panelH: CGFloat,
        fixedX: CGFloat,
        fixedY: CGFloat,
        fixedW: CGFloat,
        fixedH: CGFloat,
        areaW: CGFloat,
        areaH: CGFloat,
        gapPt: CGFloat
    ) -> CGPoint {
        let maxX = max(areaW - panelW, 0.0)
        let maxY = max(areaH - panelH, 0.0)
        let cx = min(max(desiredX, 0.0), maxX)
        let cy = min(max(desiredY, 0.0), maxY)

        let eps: CGFloat = 0.5
        let overlaps = cx < fixedX + fixedW + gapPt - eps &&
            cx + panelW + gapPt - eps > fixedX &&
            cy < fixedY + fixedH + gapPt - eps &&
            cy + panelH + gapPt - eps > fixedY

        if !overlaps {
            return CGPoint(x: cx, y: cy)
        }

        var horizontalCandidates: [CGPoint] = []
        let leftX = fixedX - gapPt - panelW
        if leftX >= -eps {
            horizontalCandidates.append(CGPoint(x: min(max(leftX, 0.0), maxX), y: cy))
        }
        let rightX = fixedX + fixedW + gapPt
        if rightX <= maxX + eps {
            horizontalCandidates.append(CGPoint(x: min(max(rightX, 0.0), maxX), y: cy))
        }

        var verticalCandidates: [CGPoint] = []
        let aboveY = fixedY - gapPt - panelH
        if aboveY >= -eps {
            verticalCandidates.append(CGPoint(x: cx, y: min(max(aboveY, 0.0), maxY)))
        }
        let belowY = fixedY + fixedH + gapPt
        if belowY <= maxY + eps {
            verticalCandidates.append(CGPoint(x: cx, y: min(max(belowY, 0.0), maxY)))
        }

        let verticalOverlap = min(cy + panelH, fixedY + fixedH) - max(cy, fixedY)
        let minPanelH = max(min(panelH, fixedH), 1.0)
        let topAligned = abs(cy - fixedY) <= max(panelH, fixedH) * 0.5
        let bottomAligned = abs((cy + panelH) - (fixedY + fixedH)) <= max(panelH, fixedH) * 0.5

        if !horizontalCandidates.isEmpty &&
            (verticalOverlap >= minPanelH * 0.35 || topAligned || bottomAligned) {
            return horizontalCandidates.min {
                hypot($0.x - cx, $0.y - cy) < hypot($1.x - cx, $1.y - cy)
            } ?? CGPoint(x: cx, y: cy)
        }

        let allCandidates = horizontalCandidates + verticalCandidates
        if let closest = allCandidates.min(by: {
            hypot($0.x - cx, $0.y - cy) < hypot($1.x - cx, $1.y - cy)
        }) {
            return closest
        }

        let fallbackY: CGFloat = (fixedY > areaH - (fixedY + fixedH)) ? 0.0 : maxY
        return CGPoint(x: cx, y: fallbackY)
    }

    /// Returns `.full` or `.half` strictly when moving from `prevMm` to `nextMm` crosses
    /// a full unit (1 cm / 1 in) or half unit (5 mm / 0.5 in) mark.
    static func detectFullOrHalfMarkingCrossing(
        prevMm: Double,
        nextMm: Double,
        unitSystem: UnitSystem
    ) -> MarkingHaptic {
        let halfStepMm: Double = (unitSystem == .metric) ? 5.0 : (DisplayCalibrationEngine.mmPerInch / 2.0)
        let prevIdx = Int(floor((prevMm + 1e-4) / halfStepMm))
        let nextIdx = Int(floor((nextMm + 1e-4) / halfStepMm))
        if prevIdx == nextIdx { return .none }
        let low = min(prevIdx, nextIdx) + 1
        let high = max(prevIdx, nextIdx)
        if low <= high {
            for idx in low...high {
                if idx % 2 == 0 {
                    return .full
                }
            }
        }
        return .half
    }

    /// Computes tilt degrees and normalized bubble position along the vertical edge ruler axis
    /// from Android-convention gravity/reaction vector `(gx, gy, gz)` (where upright portrait is `(0, +9.81, 0)`).
    static func computeBubbleLevelReading(gx: Double, gy: Double, gz: Double) -> BubbleLevelReading {
        let absGx = abs(gx)
        let absGy = abs(gy)
        let absGz = abs(gz)
        let isVerticalPlumb = absGy > max(absGx, absGz)
        let tiltDegrees: Double
        if isVerticalPlumb {
            let verticalSign: Double = gy >= 0.0 ? 1.0 : -1.0
            tiltDegrees = atan2(-gx * verticalSign, absGy) * 180.0 / .pi
        } else {
            let perp = max(hypot(gx, gz), 0.001)
            tiltDegrees = atan2(gy, perp) * 180.0 / .pi
        }
        let clampedTilt = min(max(tiltDegrees, -45.0), 45.0)
        let bubbleNormalized = min(max(-clampedTilt / 12.0, -1.0), 1.0)
        return BubbleLevelReading(
            tiltDegrees: clampedTilt,
            bubbleNormalized: bubbleNormalized,
            isLevel: abs(clampedTilt) <= 0.6,
            isVerticalPlumb: isVerticalPlumb
        )
    }
}
