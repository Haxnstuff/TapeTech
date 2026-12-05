import SwiftUI

struct ZoomPanelView: View {
    let zoomLevel: Double
    let centerMm: Double
    let calibration: DisplayCalibration
    let settings: RulerSettings
    let colors: RulerColors
    let rotationDegrees: Double
    let preferredWidth: CGFloat
    let isSecondaryLine: Bool
    let isMoving: Bool
    let detailHoldProgress: Double

    let onFineDragStart: () -> Void
    let onFineDragPt: (CGFloat) -> Void
    let onFineDragEnd: () -> Void
    let onResetZoom: () -> Void

    @State private var isFineDragging: Bool = false
    @State private var prevDragTranslationY: CGFloat = 0.0

    private let loupeHeight: CGFloat = 112.0

    private var accentColor: Color {
        isSecondaryLine ? colors.caliperSecondary : colors.accent
    }

    private var activeReadingText: String {
        switch settings.unitSystem {
        case .metric:
            return RulerMath.formatMetricPrimary(centerMm, highPrecision: true)
        case .imperial:
            let inches = centerMm / DisplayCalibrationEngine.mmPerInch
            let denom = zoomLevel < 0.85 ? 8 : RulerMath.imperialLoupeDenominator(zoomLevel)
            return RulerMath.formatImperialFraction(inches, denominator: denom)
        }
    }

    var body: some View {
        RotatedBoundsLayout(degrees: rotationDegrees) {
            VStack(spacing: 0.0) {
                // Header row: Zoom chip (tap to reset) + active reading
                HStack(spacing: 6.0) {
                    Button(action: {
                        guard !isMoving else { return }
                        onResetZoom()
                    }) {
                        HStack(spacing: 3.0) {
                            Image(systemName: "magnifyingglass")
                                .font(.system(size: 10.5, weight: .bold))
                                .foregroundColor(accentColor)
                            Text("\(RulerMath.formatZoom(zoomLevel))×")
                                .font(.system(size: 9.5, weight: .bold, design: .monospaced).monospacedDigit())
                                .foregroundColor(colors.textPrimary)
                        }
                        .padding(.horizontal, 3.0)
                        .padding(.vertical, 2.0)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)

                    Spacer(minLength: 2.0)

                    Text(activeReadingText)
                        .font(.system(size: 9.5, weight: .bold, design: .monospaced).monospacedDigit())
                        .foregroundColor(accentColor)
                        .lineLimit(1)
                        .truncationMode(.tail)
                }
                .padding(.horizontal, 8.0)
                .padding(.vertical, 6.0)
                .background(colors.surfaceElevated)

                // Optically magnified loupe viewport with vertical tick-snapping drag
                Canvas { context, size in
                    let lw = size.width
                    let lh = size.height
                    guard lw > 0.0, lh > 0.0 else { return }
                    let centerY = lh / 2.0
                    let isCompact = lw < 150.0

                    let majorLen: CGFloat = isCompact ? 24.0 : 34.0
                    let halfLen: CGFloat = isCompact ? 19.0 : 27.0
                    let quarterLen: CGFloat = isCompact ? 15.0 : 21.0
                    let minorLen: CGFloat = isCompact ? 11.0 : 15.0
                    let ultraLen: CGFloat = isCompact ? 8.0 : 11.0
                    let microLen: CGFloat = isCompact ? 6.0 : 8.0
                    let labelX: CGFloat = majorLen + (isCompact ? 6.0 : 8.0)

                    let zoomTicks = RulerMath.generateLoupeTicks(
                        centerMm: centerMm,
                        loupeHeightPt: lh,
                        calibration: calibration,
                        unitSystem: settings.unitSystem,
                        originMode: settings.originMode,
                        zoomLevel: zoomLevel
                    )

                    for tick in zoomTicks {
                        let y = centerY + tick.offsetPt
                        if y < 0.0 || y > lh { continue }

                        let len: CGFloat
                        let stroke: CGFloat
                        let color: Color
                        switch tick.level {
                        case .major:
                            len = majorLen
                            stroke = 2.0
                            color = colors.tickMajor
                        case .half:
                            len = halfLen
                            stroke = 1.5
                            color = colors.tickHalf
                        case .quarter:
                            len = quarterLen
                            stroke = 1.2
                            color = colors.tickMinor
                        case .minor:
                            len = minorLen
                            stroke = 1.0
                            color = colors.tickMinor
                        case .ultraFine:
                            len = ultraLen
                            stroke = 0.8
                            color = colors.tickFine
                        case .micro:
                            len = microLen
                            stroke = 0.7
                            color = colors.tickFine
                        }

                        var tickPath = Path()
                        tickPath.move(to: CGPoint(x: 0.0, y: y))
                        tickPath.addLine(to: CGPoint(x: len, y: y))
                        context.stroke(
                            tickPath,
                            with: .color(color),
                            style: StrokeStyle(lineWidth: stroke, lineCap: .butt)
                        )

                        if let label = tick.label {
                            let resolved = context.resolve(
                                Text(label)
                                    .font(.system(size: 9.5, weight: .semibold, design: .monospaced).monospacedDigit())
                                    .foregroundColor(colors.tickMajor)
                            )
                            let textSize = resolved.measure(in: CGSize(width: lw - labelX, height: 20.0))
                            let clampedY = min(max(y, 2.0 + textSize.height / 2.0), lh - 2.0 - textSize.height / 2.0)
                            context.draw(resolved, at: CGPoint(x: labelX, y: clampedY), anchor: .leading)
                        }
                    }

                    // Fixed optical center crosshair
                    var crosshair = Path()
                    crosshair.move(to: CGPoint(x: 0.0, y: centerY))
                    crosshair.addLine(to: CGPoint(x: lw, y: centerY))
                    context.stroke(crosshair, with: .color(accentColor), lineWidth: 1.5)

                    let dotCenter = CGPoint(x: lw - 14.0, y: centerY)
                    let dotRect = CGRect(
                        x: dotCenter.x - 3.5,
                        y: dotCenter.y - 3.5,
                        width: 7.0,
                        height: 7.0
                    )
                    context.fill(Path(ellipseIn: dotRect), with: .color(accentColor))
                }
                .frame(height: loupeHeight)
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 3.0)
                        .onChanged { value in
                            guard !isMoving else { return }
                            if !isFineDragging {
                                isFineDragging = true
                                prevDragTranslationY = 0.0
                                onFineDragStart()
                            }
                            let deltaY = value.translation.height - prevDragTranslationY
                            prevDragTranslationY = value.translation.height
                            onFineDragPt(deltaY)
                        }
                        .onEnded { _ in
                            if isFineDragging {
                                isFineDragging = false
                                prevDragTranslationY = 0.0
                                onFineDragEnd()
                            }
                        }
                )
            }
            .frame(width: preferredWidth)
            .background(colors.surface)
            .overlay(alignment: .topLeading) {
                if isMoving && detailHoldProgress > 0.0 {
                    Rectangle()
                        .fill(colors.accent)
                        .frame(
                            width: preferredWidth * CGFloat(min(max(detailHoldProgress, 0.0), 1.0)),
                            height: 3.0
                        )
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 14.0, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                    .strokeBorder(
                        isMoving ? colors.accent : accentColor.opacity(0.7),
                        lineWidth: 1.25
                    )
            )
            .shadow(
                color: Color.black.opacity(isMoving ? 0.45 : 0.3),
                radius: isMoving ? 12.0 : 6.0,
                x: 0.0,
                y: isMoving ? 6.0 : 3.0
            )
            .rotationEffect(.degrees(rotationDegrees))
        }
        .onChange(of: isMoving) { nowMoving in
            if nowMoving && isFineDragging {
                isFineDragging = false
                prevDragTranslationY = 0.0
                onFineDragEnd()
            }
        }
    }
}
