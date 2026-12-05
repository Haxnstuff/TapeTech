import CoreGraphics
import Foundation
import UIKit

struct ScreenMetrics: Equatable {
    let widthPt: CGFloat
    let heightPt: CGFloat
    let nativeWidthPx: Int
    let nativeHeightPx: Int
    let screenScale: CGFloat
    let machineIdentifier: String
    let isPad: Bool
}

enum DisplayCalibrationEngine {
    static let bottomBezelMm: Double = 2.65
    static let topMarginMm: Double = 6.0
    static let mmPerInch: Double = 25.4
    static let isoCardShortEdgeMm: Double = 53.98
    static let isoCardLongEdgeMm: Double = 85.60
    static let minScaleFactor: Double = 0.95
    static let maxScaleFactor: Double = 1.05
    static let minCustomWidthPx: Int = 200
    static let maxCustomWidthPx: Int = 6000
    static let minCustomHeightPx: Int = 300
    static let maxCustomHeightPx: Int = 10000
    static let minCustomDiagonalInches: Double = 2.0
    static let maxCustomDiagonalInches: Double = 20.0

    static func readScreenMetrics(overrideSizePt: CGSize? = nil) -> ScreenMetrics {
        let screen = UIScreen.main
        let bounds = screen.bounds
        let nativeBounds = screen.nativeBounds
        let scale = max(screen.scale, 1.0)

        let rawW = overrideSizePt?.width ?? min(bounds.width, bounds.height)
        let rawH = overrideSizePt?.height ?? max(bounds.width, bounds.height)
        let widthPt = max(rawW, 1.0)
        let heightPt = max(rawH, 1.0)

        let nativeMin = Int(round(min(nativeBounds.width, nativeBounds.height)))
        let nativeMax = Int(round(max(nativeBounds.width, nativeBounds.height)))
        let fallbackW = Int(round(widthPt * scale))
        let fallbackH = Int(round(heightPt * scale))

        return ScreenMetrics(
            widthPt: widthPt,
            heightPt: heightPt,
            nativeWidthPx: max(nativeMin > 0 ? nativeMin : fallbackW, 1),
            nativeHeightPx: max(nativeMax > 0 ? nativeMax : fallbackH, 1),
            screenScale: scale,
            machineIdentifier: currentMachineIdentifier(),
            isPad: UIDevice.current.userInterfaceIdiom == .pad
        )
    }

    static func currentMachineIdentifier() -> String {
        var systemInfo = utsname()
        uname(&systemInfo)
        let mirror = Mirror(reflecting: systemInfo.machine)
        let identifier = mirror.children.reduce(into: "") { result, element in
            guard let value = element.value as? Int8, value != 0 else { return }
            result.append(Character(UnicodeScalar(UInt8(value))))
        }
        if identifier == "i386" || identifier == "x86_64" || identifier == "arm64" {
            if let simId = ProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"],
               !simId.isEmpty {
                return simId
            }
        }
        return identifier
    }

    static func hardwarePpi(
        for machineIdentifier: String,
        screenScale: CGFloat,
        isPad: Bool
    ) -> Double {
        if let exact = knownHardwarePpi[machineIdentifier] {
            return exact
        }
        if machineIdentifier.hasPrefix("iPad") {
            return 264.0
        }
        if machineIdentifier.hasPrefix("iPhone") {
            return screenScale >= 3.0 ? 460.0 : 326.0
        }
        if isPad {
            return 264.0
        }
        return screenScale >= 3.0 ? 460.0 : 326.0
    }

    private static let knownHardwarePpi: [String: Double] = [
        // iPhone 6 / 6s / 7 / 8 / SE
        "iPhone7,1": 401.0, "iPhone7,2": 326.0,
        "iPhone8,1": 326.0, "iPhone8,2": 401.0, "iPhone8,4": 326.0,
        "iPhone9,1": 326.0, "iPhone9,3": 326.0, "iPhone9,2": 401.0, "iPhone9,4": 401.0,
        "iPhone10,1": 326.0, "iPhone10,4": 326.0, "iPhone10,2": 401.0, "iPhone10,5": 401.0,
        // iPhone X / XS / XR / 11 / SE 2
        "iPhone10,3": 458.0, "iPhone10,6": 458.0,
        "iPhone11,2": 458.0, "iPhone11,4": 458.0, "iPhone11,6": 458.0,
        "iPhone11,8": 326.0,
        "iPhone12,1": 326.0, "iPhone12,3": 458.0, "iPhone12,5": 458.0, "iPhone12,8": 326.0,
        // iPhone 12 series
        "iPhone13,1": 476.0, // 12 mini
        "iPhone13,2": 460.0, // 12
        "iPhone13,3": 460.0, // 12 Pro
        "iPhone13,4": 458.0, // 12 Pro Max
        // iPhone 13 series + SE 3
        "iPhone14,4": 476.0, // 13 mini
        "iPhone14,5": 460.0, // 13
        "iPhone14,2": 460.0, // 13 Pro
        "iPhone14,3": 458.0, // 13 Pro Max
        "iPhone14,6": 326.0, // SE 3
        // iPhone 14 series
        "iPhone14,7": 460.0, // 14
        "iPhone14,8": 458.0, // 14 Plus
        "iPhone15,2": 460.0, // 14 Pro
        "iPhone15,3": 460.0, // 14 Pro Max
        // iPhone 15 series
        "iPhone15,4": 460.0, // 15
        "iPhone15,5": 460.0, // 15 Plus
        "iPhone16,1": 460.0, // 15 Pro
        "iPhone16,2": 460.0, // 15 Pro Max
        // iPhone 16 series
        "iPhone17,1": 460.0, // 16 Pro
        "iPhone17,2": 460.0, // 16 Pro Max
        "iPhone17,3": 460.0, // 16
        "iPhone17,4": 460.0, // 16 Plus
        "iPhone17,5": 460.0, // 16e
        // iPhone 17 & 18 series
        "iPhone18,1": 460.0, "iPhone18,2": 460.0, "iPhone18,3": 460.0, "iPhone18,4": 460.0,
        "iPhone19,1": 460.0, "iPhone19,2": 460.0, "iPhone19,3": 460.0, "iPhone19,4": 460.0,
        // iPad mini Retina (326 PPI)
        "iPad11,1": 326.0, "iPad11,2": 326.0,
        "iPad14,1": 326.0, "iPad14,2": 326.0,
        "iPad16,1": 326.0, "iPad16,2": 326.0,
        // Modern iPad / iPad Air / iPad Pro (264 PPI)
        "iPad13,1": 264.0, "iPad13,2": 264.0, "iPad13,4": 264.0, "iPad13,5": 264.0,
        "iPad13,6": 264.0, "iPad13,7": 264.0, "iPad13,8": 264.0, "iPad13,9": 264.0,
        "iPad13,10": 264.0, "iPad13,11": 264.0, "iPad13,16": 264.0, "iPad13,17": 264.0,
        "iPad13,18": 264.0, "iPad13,19": 264.0,
        "iPad14,3": 264.0, "iPad14,4": 264.0, "iPad14,5": 264.0, "iPad14,6": 264.0,
        "iPad14,8": 264.0, "iPad14,9": 264.0, "iPad14,10": 264.0, "iPad14,11": 264.0,
        "iPad15,3": 264.0, "iPad15,4": 264.0, "iPad15,5": 264.0, "iPad15,6": 264.0,
        "iPad15,7": 264.0, "iPad15,8": 264.0,
        "iPad16,3": 264.0, "iPad16,4": 264.0, "iPad16,5": 264.0, "iPad16,6": 264.0
    ]

    private static let friendlyDeviceNames: [String: String] = [
        "iPhone14,4": "iPhone 13 mini",
        "iPhone14,5": "iPhone 13",
        "iPhone14,2": "iPhone 13 Pro",
        "iPhone14,3": "iPhone 13 Pro Max",
        "iPhone14,6": "iPhone SE (3rd gen)",
        "iPhone14,7": "iPhone 14",
        "iPhone14,8": "iPhone 14 Plus",
        "iPhone15,2": "iPhone 14 Pro",
        "iPhone15,3": "iPhone 14 Pro Max",
        "iPhone15,4": "iPhone 15",
        "iPhone15,5": "iPhone 15 Plus",
        "iPhone16,1": "iPhone 15 Pro",
        "iPhone16,2": "iPhone 15 Pro Max",
        "iPhone17,1": "iPhone 16 Pro",
        "iPhone17,2": "iPhone 16 Pro Max",
        "iPhone17,3": "iPhone 16",
        "iPhone17,4": "iPhone 16 Plus",
        "iPhone17,5": "iPhone 16e",
        "iPad16,1": "iPad mini (7th gen)",
        "iPad16,2": "iPad mini (7th gen)",
        "iPad16,3": "iPad Pro 11-inch (M4)",
        "iPad16,4": "iPad Pro 11-inch (M4)",
        "iPad16,5": "iPad Pro 13-inch (M4)",
        "iPad16,6": "iPad Pro 13-inch (M4)"
    ]

    static func detectScreenSize(metrics: ScreenMetrics) -> DetectedScreenSize {
        let widthPx = min(
            max(min(metrics.nativeWidthPx, metrics.nativeHeightPx), minCustomWidthPx),
            maxCustomWidthPx
        )
        let heightPx = min(
            max(max(metrics.nativeWidthPx, metrics.nativeHeightPx), minCustomHeightPx),
            maxCustomHeightPx
        )
        let knownPpi = knownHardwarePpi[metrics.machineIdentifier]
        let ppi = knownPpi ?? hardwarePpi(
            for: metrics.machineIdentifier,
            screenScale: metrics.screenScale,
            isPad: metrics.isPad
        )
        let source: ScreenDetectionSource = (knownPpi != nil) ? .deviceSpec : .hardwareDpi
        let label: String? = (knownPpi != nil)
            ? (friendlyDeviceNames[metrics.machineIdentifier] ?? metrics.machineIdentifier)
            : nil

        let rawDiag = hypot(Double(widthPx), Double(heightPx)) / ppi
        let roundedDiag = (rawDiag * 100.0).rounded() / 100.0
        let clampedDiag = min(max(roundedDiag, minCustomDiagonalInches), maxCustomDiagonalInches)

        return DetectedScreenSize(
            widthPx: widthPx,
            heightPx: heightPx,
            diagonalInches: clampedDiag,
            source: source,
            deviceLabel: label
        )
    }

    static func ppiFor(widthPx: Int, heightPx: Int, diagonalInches: Double) -> Double {
        return hypot(Double(widthPx), Double(heightPx)) / diagonalInches
    }

    static func activeSizeMm(widthPx: Int, heightPx: Int, diagonalInches: Double) -> (widthMm: Double, heightMm: Double) {
        let shortPx = Double(min(widthPx, heightPx))
        let longPx = Double(max(widthPx, heightPx))
        let ppi = hypot(shortPx, longPx) / diagonalInches
        let pxPerMm = ppi / mmPerInch
        return (shortPx / pxPerMm, longPx / pxPerMm)
    }

    static func formatDiagonalInches(_ diagonalInches: Double) -> String {
        var formatted = String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), diagonalInches)
        while formatted.contains(".") && (formatted.hasSuffix("0") || formatted.hasSuffix(".")) {
            formatted.removeLast()
        }
        return formatted
    }

    static func presetActiveSizeMm(_ preset: PhonePreset) -> (widthMm: Double, heightMm: Double) {
        return activeSizeMm(
            widthPx: preset.nativeWidthPx,
            heightPx: preset.nativeHeightPx,
            diagonalInches: preset.diagonalInches
        )
    }

    private static let customPixelSizeRegex: NSRegularExpression? = try? NSRegularExpression(
        pattern: #"^(\d+)\s*(?:px)?\s*(?:[*xX×/,_.-]|\s)\s*(\d+)\s*(?:px)?$"#,
        options: [.caseInsensitive]
    )

    private static let customDiagonalRegex: NSRegularExpression? = try? NSRegularExpression(
        pattern: #"^(\d+(?:\.\d+)?)\s*(?:"|″|''|in|inch|inches)?$"#,
        options: [.caseInsensitive]
    )

    static func parseCustomPixelSize(_ raw: String) -> ParsedPixelSize? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, let regex = customPixelSizeRegex else { return nil }
        let nsString = trimmed as NSString
        let fullRange = NSRange(location: 0, length: nsString.length)
        guard let match = regex.firstMatch(in: trimmed, options: [], range: fullRange),
              match.numberOfRanges >= 3 else {
            return nil
        }
        let firstStr = nsString.substring(with: match.range(at: 1))
        let secondStr = nsString.substring(with: match.range(at: 2))
        guard let first = Int(firstStr), let second = Int(secondStr) else {
            return nil
        }
        let shortPx = min(first, second)
        let longPx = max(first, second)
        guard (minCustomWidthPx...maxCustomWidthPx).contains(shortPx),
              (minCustomHeightPx...maxCustomHeightPx).contains(longPx) else {
            return nil
        }
        return ParsedPixelSize(widthPx: shortPx, heightPx: longPx)
    }

    static func parseCustomDiagonalInches(_ raw: String) -> Double? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, let regex = customDiagonalRegex else { return nil }
        let nsString = trimmed as NSString
        let fullRange = NSRange(location: 0, length: nsString.length)
        guard let match = regex.firstMatch(in: trimmed, options: [], range: fullRange),
              match.numberOfRanges >= 2 else {
            return nil
        }
        let valueStr = nsString.substring(with: match.range(at: 1))
        guard let value = Double(valueStr),
              (minCustomDiagonalInches...maxCustomDiagonalInches).contains(value) else {
            return nil
        }
        return value
    }

    static func computeCalibration(
        metrics: ScreenMetrics,
        source: CalibrationSource = .hardwarePpi,
        scaleFactor: Double = 1.0,
        phonePreset: PhonePreset = .apple,
        customWidthPx: Int? = nil,
        customHeightPx: Int? = nil,
        customDiagonalInches: Double? = nil
    ) -> DisplayCalibration {
        let safeWidthPt = max(metrics.widthPt, 1.0)
        let safeHeightPt = max(metrics.heightPt, 1.0)
        let safeScale = max(metrics.screenScale, 1.0)
        let safeWidthPx = max(metrics.nativeWidthPx, 1)
        let safeHeightPx = max(metrics.nativeHeightPx, 1)

        // Accounts for iOS Display Zoom when nativeBounds differs from bounds * scale
        let effectivePointScale: Double = {
            let ratio = Double(safeHeightPx) / Double(safeHeightPt)
            if ratio >= 0.9 && ratio <= 5.0 {
                return ratio
            }
            return Double(safeScale)
        }()

        let basePtPerMm: Double
        let basePpi: Double

        if phonePreset == .custom,
           let cw = customWidthPx, cw > 0,
           let ch = customHeightPx, ch > 0,
           let diag = customDiagonalInches, diag > 0.0 {
            let targetHeightMm = activeSizeMm(widthPx: cw, heightPx: ch, diagonalInches: diag).heightMm
            basePtPerMm = Double(safeHeightPt) / targetHeightMm
            basePpi = basePtPerMm * effectivePointScale * mmPerInch
        } else if phonePreset != .apple {
            let effectivePreset = (phonePreset == .custom) ? .apple : phonePreset
            let targetHeightMm = presetActiveSizeMm(effectivePreset).heightMm
            basePtPerMm = Double(safeHeightPt) / targetHeightMm
            basePpi = basePtPerMm * effectivePointScale * mmPerInch
        } else {
            switch source {
            case .hardwarePpi:
                let hwPpi = hardwarePpi(
                    for: metrics.machineIdentifier,
                    screenScale: safeScale,
                    isPad: metrics.isPad
                )
                basePpi = hwPpi
                basePtPerMm = (hwPpi / mmPerInch) / effectivePointScale
            case .iosPointsFallback:
                let pointsPerInch: Double = metrics.isPad ? 132.0 : 163.0
                basePtPerMm = pointsPerInch / mmPerInch
                basePpi = basePtPerMm * effectivePointScale * mmPerInch
            }
        }

        let clampedScale = min(max(scaleFactor, minScaleFactor), maxScaleFactor)
        let effectivePpi = basePpi * clampedScale
        let pxPerInch = effectivePpi
        let pxPerMm = effectivePpi / mmPerInch
        let ptPerMm = basePtPerMm * clampedScale

        return DisplayCalibration(
            source: source,
            widthPx: safeWidthPx,
            heightPx: safeHeightPx,
            widthPt: safeWidthPt,
            heightPt: safeHeightPt,
            screenScale: safeScale,
            basePpi: basePpi,
            effectivePpi: effectivePpi,
            pxPerInch: pxPerInch,
            pxPerMm: pxPerMm,
            ptPerMm: ptPerMm,
            activeWidthMm: Double(safeWidthPt) / ptPerMm,
            activeHeightMm: Double(safeHeightPt) / ptPerMm,
            scaleFactor: clampedScale,
            deviceIdentifier: metrics.machineIdentifier
        )
    }
}
