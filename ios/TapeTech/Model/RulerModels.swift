import CoreGraphics
import Foundation

enum UnitSystem: String, Codable, Equatable, CaseIterable {
    case metric
    case imperial
}

enum ThemeMode: String, Codable, Equatable, CaseIterable {
    case dark
    case amoled
    case light
    case custom
}

enum RulerEdge: String, Codable, Equatable, CaseIterable {
    case left
    case right
    case both
}

enum OriginMode: String, Codable, Equatable, CaseIterable {
    case topMargin
    case topFlush
    case bottomTabletop
}

enum CalibrationSource: String, Codable, Equatable, CaseIterable {
    case hardwarePpi
    case iosPointsFallback
}

enum MeasureMode: String, Codable, Equatable, CaseIterable {
    case singleZero
    case twoPoint
}

enum ZoomDetailTier: String, Codable, Equatable {
    case coarse
    case standard
    case fine
}

enum TickLevel: String, Codable, Equatable {
    case major
    case half
    case quarter
    case minor
    case ultraFine
    case micro
}

enum TwoFingerGestureMode: Equatable {
    case undecided
    case panBothLines
    case zoom
}

enum MarkingHaptic: Equatable {
    case none
    case half
    case full
}

struct BubbleLevelReading: Equatable {
    var tiltDegrees: Double = 0.0
    var bubbleNormalized: Double = 0.0
    var isLevel: Bool = true
    var isVerticalPlumb: Bool = false
}

enum PanelCorner: String, Codable, Equatable, CaseIterable, Identifiable {
    case topLeft
    case topRight
    case bottomLeft
    case bottomRight

    var id: String { rawValue }
}

struct PanelPosition: Codable, Equatable {
    var snappedCorner: PanelCorner?
    var xFraction: Double
    var yFraction: Double

    init(
        snappedCorner: PanelCorner? = .bottomRight,
        xFraction: Double = 1.0,
        yFraction: Double = 1.0
    ) {
        self.snappedCorner = snappedCorner
        self.xFraction = xFraction
        self.yFraction = yFraction
    }

    static func fromCorner(_ corner: PanelCorner) -> PanelPosition {
        switch corner {
        case .topLeft:
            return PanelPosition(snappedCorner: corner, xFraction: 0.0, yFraction: 0.0)
        case .topRight:
            return PanelPosition(snappedCorner: corner, xFraction: 1.0, yFraction: 0.0)
        case .bottomLeft:
            return PanelPosition(snappedCorner: corner, xFraction: 0.0, yFraction: 1.0)
        case .bottomRight:
            return PanelPosition(snappedCorner: corner, xFraction: 1.0, yFraction: 1.0)
        }
    }
}

enum CustomSizeUnit: String, Codable, Equatable, CaseIterable {
    case mm
    case inches
}

enum PhonePreset: String, Codable, Equatable, CaseIterable, Identifiable {
    case apple
    case pixel
    case redmagic
    case galaxy
    case custom

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .apple: return "Apple"
        case .pixel: return "Pixel"
        case .redmagic: return "Redmagic"
        case .galaxy: return "Galaxy"
        case .custom: return "Custom"
        }
    }

    var modelSummary: String {
        switch self {
        case .apple: return "iPhone · Auto Hardware PPI"
        case .pixel: return "Pixel 11 Pro XL · 6.8\""
        case .redmagic: return "Redmagic 12 / 11 Pro · 6.85\""
        case .galaxy: return "Galaxy S26 Ultra · 6.9\""
        case .custom: return "Custom screen size"
        }
    }

    var diagonalInches: Double {
        switch self {
        case .apple: return 6.86
        case .pixel: return 6.80
        case .redmagic: return 6.85
        case .galaxy: return 6.90
        case .custom: return 6.85
        }
    }

    var nativeWidthPx: Int {
        switch self {
        case .apple: return 1320
        case .pixel: return 1344
        case .redmagic: return 1216
        case .galaxy: return 1440
        case .custom: return 1320
        }
    }

    var nativeHeightPx: Int {
        switch self {
        case .apple: return 2868
        case .pixel: return 2992
        case .redmagic: return 2688
        case .galaxy: return 3120
        case .custom: return 2868
        }
    }
}

struct ParsedPhoneSize: Equatable {
    let shortSide: Double
    let longSide: Double
}

struct RulerSettings: Codable, Equatable {
    var unitSystem: UnitSystem = .metric
    var themeMode: ThemeMode = .dark
    var rulerEdge: RulerEdge = .left
    var originMode: OriginMode = .topMargin
    var calibrationSource: CalibrationSource = .hardwarePpi
    var calibrationScaleFactor: Double = 1.0
    var hapticsEnabled: Bool = true
    var showSecondaryUnits: Bool = false
    var showZoomDetails: Bool = false
    var showScaleBadge: Bool = false
    var showZoomControls: Bool = false
    var showGridLines: Bool = false
    var showBubbleLevel: Bool = false
    var holdForDetailsEnabled: Bool = true
    var distancePanelPosition: PanelPosition = .fromCorner(.bottomRight)
    var zoomPanelPosition: PanelPosition = .fromCorner(.bottomLeft)
    var phonePreset: PhonePreset = .apple
    var customPhoneSizeInput: String = ""
    var customPhoneWidthMm: Double = 71.71
    var customPhoneHeightMm: Double = 158.52
    var customPhoneSizeUnit: CustomSizeUnit = .mm
    var customThemeBgArgb: UInt64 = 0xFF000000
    var customThemeAccentArgb: UInt64 = 0xFF00E5FF
    var customThemeTickArgb: UInt64 = 0xFFF4F6FA
}

struct DisplayCalibration: Equatable {
    let source: CalibrationSource
    let widthPx: Int
    let heightPx: Int
    let widthPt: CGFloat
    let heightPt: CGFloat
    let screenScale: CGFloat
    let basePpi: Double
    let effectivePpi: Double
    let pxPerInch: Double
    let pxPerMm: Double
    let ptPerMm: Double
    let activeWidthMm: Double
    let activeHeightMm: Double
    let scaleFactor: Double
    let deviceIdentifier: String
}

struct TickMark: Equatable {
    let positionPt: CGFloat
    let valueMm: Double
    let level: TickLevel
    let label: String?
}

struct LoupeTick: Equatable {
    let offsetPt: CGFloat
    let valueInUnit: Double
    let level: TickLevel
    let label: String?
}
