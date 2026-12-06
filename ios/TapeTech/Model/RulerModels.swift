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

enum PanelDockSide: String, Codable, Equatable {
    case left
    case right
}

struct PanelDockCandidate: Equatable {
    let side: PanelDockSide
    let x: CGFloat
    let y: CGFloat
}

struct PanelPosition: Codable, Equatable {
    var snappedCorner: PanelCorner?
    var xFraction: Double
    var yFraction: Double
    var dockedSide: PanelDockSide?

    init(
        snappedCorner: PanelCorner? = .bottomRight,
        xFraction: Double = 1.0,
        yFraction: Double = 1.0,
        dockedSide: PanelDockSide? = nil
    ) {
        self.snappedCorner = snappedCorner
        self.xFraction = xFraction
        self.yFraction = yFraction
        self.dockedSide = dockedSide
    }

    private enum CodingKeys: String, CodingKey {
        case snappedCorner
        case xFraction
        case yFraction
        case dockedSide
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        snappedCorner = try container.decodeIfPresent(PanelCorner.self, forKey: .snappedCorner)
        xFraction = try container.decodeIfPresent(Double.self, forKey: .xFraction) ?? 1.0
        yFraction = try container.decodeIfPresent(Double.self, forKey: .yFraction) ?? 1.0
        dockedSide = try container.decodeIfPresent(PanelDockSide.self, forKey: .dockedSide)
    }

    static func fromCorner(_ corner: PanelCorner) -> PanelPosition {
        switch corner {
        case .topLeft:
            return PanelPosition(snappedCorner: corner, xFraction: 0.0, yFraction: 0.0, dockedSide: nil)
        case .topRight:
            return PanelPosition(snappedCorner: corner, xFraction: 1.0, yFraction: 0.0, dockedSide: nil)
        case .bottomLeft:
            return PanelPosition(snappedCorner: corner, xFraction: 0.0, yFraction: 1.0, dockedSide: nil)
        case .bottomRight:
            return PanelPosition(snappedCorner: corner, xFraction: 1.0, yFraction: 1.0, dockedSide: nil)
        }
    }

    static func docked(
        _ side: PanelDockSide,
        fallbackCorner: PanelCorner? = nil,
        xFraction: Double? = nil,
        yFraction: Double = 1.0
    ) -> PanelPosition {
        PanelPosition(
            snappedCorner: fallbackCorner,
            xFraction: xFraction ?? (side == .left ? 0.0 : 1.0),
            yFraction: yFraction,
            dockedSide: side
        )
    }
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
        case .custom: return 6.86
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

struct ParsedPixelSize: Equatable {
    let widthPx: Int
    let heightPx: Int
}

enum ScreenDetectionSource: Equatable {
    case deviceSpec
    case hardwareDpi
    case densityFallback
}

struct DetectedScreenSize: Equatable {
    let widthPx: Int
    let heightPx: Int
    let diagonalInches: Double
    let source: ScreenDetectionSource
    let deviceLabel: String?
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
    var zoomPanelPosition: PanelPosition = .docked(.left, fallbackCorner: .bottomLeft)
    var phonePreset: PhonePreset = .apple
    var customPhonePxInput: String = ""
    var customPhoneDiagonalInput: String = ""
    var customPhoneWidthPx: Int = 1320
    var customPhoneHeightPx: Int = 2868
    var customPhoneDiagonalInches: Double = 6.86
    var customThemeBgArgb: UInt64 = 0xFF000000
    var customThemeAccentArgb: UInt64 = 0xFF00E5FF
    var customThemeTickArgb: UInt64 = 0xFFF4F6FA

    init() {}

    private enum CodingKeys: String, CodingKey {
        case unitSystem
        case themeMode
        case rulerEdge
        case originMode
        case calibrationSource
        case calibrationScaleFactor
        case hapticsEnabled
        case showSecondaryUnits
        case showZoomDetails
        case showScaleBadge
        case showZoomControls
        case showGridLines
        case showBubbleLevel
        case holdForDetailsEnabled
        case distancePanelPosition
        case zoomPanelPosition
        case phonePreset
        case customPhonePxInput
        case customPhoneDiagonalInput
        case customPhoneWidthPx
        case customPhoneHeightPx
        case customPhoneDiagonalInches
        case customThemeBgArgb
        case customThemeAccentArgb
        case customThemeTickArgb
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        unitSystem = try container.decodeIfPresent(UnitSystem.self, forKey: .unitSystem) ?? .metric
        themeMode = try container.decodeIfPresent(ThemeMode.self, forKey: .themeMode) ?? .dark
        rulerEdge = try container.decodeIfPresent(RulerEdge.self, forKey: .rulerEdge) ?? .left
        originMode = try container.decodeIfPresent(OriginMode.self, forKey: .originMode) ?? .topMargin
        calibrationSource = try container.decodeIfPresent(CalibrationSource.self, forKey: .calibrationSource) ?? .hardwarePpi
        calibrationScaleFactor = try container.decodeIfPresent(Double.self, forKey: .calibrationScaleFactor) ?? 1.0
        hapticsEnabled = try container.decodeIfPresent(Bool.self, forKey: .hapticsEnabled) ?? true
        showSecondaryUnits = try container.decodeIfPresent(Bool.self, forKey: .showSecondaryUnits) ?? false
        showZoomDetails = try container.decodeIfPresent(Bool.self, forKey: .showZoomDetails) ?? false
        showScaleBadge = try container.decodeIfPresent(Bool.self, forKey: .showScaleBadge) ?? false
        showZoomControls = try container.decodeIfPresent(Bool.self, forKey: .showZoomControls) ?? false
        showGridLines = try container.decodeIfPresent(Bool.self, forKey: .showGridLines) ?? false
        showBubbleLevel = try container.decodeIfPresent(Bool.self, forKey: .showBubbleLevel) ?? false
        holdForDetailsEnabled = try container.decodeIfPresent(Bool.self, forKey: .holdForDetailsEnabled) ?? true
        distancePanelPosition = try container.decodeIfPresent(PanelPosition.self, forKey: .distancePanelPosition) ?? .fromCorner(.bottomRight)
        zoomPanelPosition = try container.decodeIfPresent(PanelPosition.self, forKey: .zoomPanelPosition) ?? .docked(.left, fallbackCorner: .bottomLeft)
        phonePreset = try container.decodeIfPresent(PhonePreset.self, forKey: .phonePreset) ?? .apple
        customPhonePxInput = try container.decodeIfPresent(String.self, forKey: .customPhonePxInput) ?? ""
        customPhoneDiagonalInput = try container.decodeIfPresent(String.self, forKey: .customPhoneDiagonalInput) ?? ""
        customPhoneWidthPx = try container.decodeIfPresent(Int.self, forKey: .customPhoneWidthPx) ?? 1320
        customPhoneHeightPx = try container.decodeIfPresent(Int.self, forKey: .customPhoneHeightPx) ?? 2868
        customPhoneDiagonalInches = try container.decodeIfPresent(Double.self, forKey: .customPhoneDiagonalInches) ?? 6.86
        customThemeBgArgb = try container.decodeIfPresent(UInt64.self, forKey: .customThemeBgArgb) ?? 0xFF000000
        customThemeAccentArgb = try container.decodeIfPresent(UInt64.self, forKey: .customThemeAccentArgb) ?? 0xFF00E5FF
        customThemeTickArgb = try container.decodeIfPresent(UInt64.self, forKey: .customThemeTickArgb) ?? 0xFFF4F6FA
    }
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
