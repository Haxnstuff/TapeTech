import SwiftUI

struct BubbleLevelView: View {
    let reading: BubbleLevelReading
    let panelRotation: Double
    let colors: RulerColors

    private let levelGreen = swiftUIColor(argb: 0xFF22C55E)
    private let vialWidth: CGFloat = 24.0
    private let vialHeight: CGFloat = 176.0
    private let bubbleWidth: CGFloat = 14.0
    private let bubbleHeight: CGFloat = 26.0
    private let endPad: CGFloat = 6.0

    private var vialAccent: Color {
        reading.isLevel ? levelGreen : colors.accent
    }

    private var maxTravel: CGFloat {
        max(vialHeight / 2.0 - bubbleHeight / 2.0 - endPad, 0.0)
    }

    var body: some View {
        VStack(spacing: 6.0) {
            ZStack {
                // Static vial backdrop + side ticks
                Canvas { context, size in
                    let vw = size.width
                    let vh = size.height

                    let bgRect = CGRect(origin: .zero, size: size)
                    let bgPath = Path(roundedRect: bgRect, cornerRadius: vw / 2.0)
                    context.fill(
                        bgPath,
                        with: .color(vialAccent.opacity(reading.isLevel ? 0.14 : 0.05))
                    )

                    let sideTickW: CGFloat = 4.0
                    let tickColor = colors.textMuted.opacity(0.55)
                    for frac in [0.25, 0.5, 0.75] as [CGFloat] {
                        let ty = vh * frac
                        var leftTick = Path()
                        leftTick.move(to: CGPoint(x: 0.0, y: ty))
                        leftTick.addLine(to: CGPoint(x: sideTickW, y: ty))
                        context.stroke(leftTick, with: .color(tickColor), lineWidth: 1.0)

                        var rightTick = Path()
                        rightTick.move(to: CGPoint(x: vw - sideTickW, y: ty))
                        rightTick.addLine(to: CGPoint(x: vw, y: ty))
                        context.stroke(rightTick, with: .color(tickColor), lineWidth: 1.0)
                    }
                }

                // Floating outlined spirit bubble oval matching From-0 / app logo motif
                Canvas { context, size in
                    let cx = size.width / 2.0
                    let cy = size.height / 2.0
                    let ovalRect = CGRect(
                        x: cx - bubbleWidth / 2.0,
                        y: cy - bubbleHeight / 2.0,
                        width: bubbleWidth,
                        height: bubbleHeight
                    )
                    let ovalPath = Path(ellipseIn: ovalRect)

                    context.fill(ovalPath, with: .color(colors.background))

                    var centerLine = Path()
                    centerLine.move(to: CGPoint(x: cx, y: ovalRect.minY))
                    centerLine.addLine(to: CGPoint(x: cx, y: ovalRect.maxY))
                    context.stroke(
                        centerLine,
                        with: .color(vialAccent),
                        style: StrokeStyle(lineWidth: 2.4, lineCap: .butt)
                    )

                    context.stroke(
                        ovalPath,
                        with: .color(vialAccent),
                        style: StrokeStyle(lineWidth: 2.2)
                    )

                    var whiteDash = Path()
                    whiteDash.move(to: CGPoint(x: cx, y: cy - 5.5))
                    whiteDash.addLine(to: CGPoint(x: cx, y: cy + 5.5))
                    context.stroke(
                        whiteDash,
                        with: .color(swiftUIColor(argb: 0xFFF4F6FA)),
                        style: StrokeStyle(lineWidth: 1.4, lineCap: .butt)
                    )
                }
                .frame(width: vialWidth, height: bubbleHeight + 6.0)
                .offset(y: CGFloat(reading.bubbleNormalized) * maxTravel)
                .animation(.spring(response: 0.26, dampingFraction: 0.8), value: reading.bubbleNormalized)

                // Precision center target brackets (30 pt span around 26 pt bubble)
                Canvas { context, size in
                    let vw = size.width
                    let cy = size.height / 2.0
                    let bracketHalfSpan: CGFloat = 15.0
                    let bracketColor = colors.textPrimary.opacity(0.8)

                    var topBracket = Path()
                    topBracket.move(to: CGPoint(x: 2.0, y: cy - bracketHalfSpan))
                    topBracket.addLine(to: CGPoint(x: vw - 2.0, y: cy - bracketHalfSpan))
                    context.stroke(topBracket, with: .color(bracketColor), lineWidth: 1.25)

                    var bottomBracket = Path()
                    bottomBracket.move(to: CGPoint(x: 2.0, y: cy + bracketHalfSpan))
                    bottomBracket.addLine(to: CGPoint(x: vw - 2.0, y: cy + bracketHalfSpan))
                    context.stroke(bottomBracket, with: .color(bracketColor), lineWidth: 1.25)
                }
            }
            .frame(width: vialWidth, height: vialHeight)
            .background(
                RoundedRectangle(cornerRadius: 12.0, style: .continuous)
                    .fill(colors.badgeBg)
            )
            .clipShape(RoundedRectangle(cornerRadius: 12.0, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 12.0, style: .continuous)
                    .strokeBorder(vialAccent.opacity(0.8), lineWidth: 1.2)
            )
            .shadow(color: Color.black.opacity(0.28), radius: 4.0, x: 0.0, y: 2.0)

            RotatedBoundsLayout(degrees: panelRotation) {
                Text(String(format: "%.1f°", locale: Locale(identifier: "en_US_POSIX"), abs(reading.tiltDegrees)))
                    .font(.system(size: 9.5, weight: .bold, design: .monospaced).monospacedDigit())
                    .foregroundColor(reading.isLevel ? vialAccent : colors.textPrimary)
                    .lineLimit(1)
                    .padding(.horizontal, 6.0)
                    .padding(.vertical, 3.0)
                    .background(
                        RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                            .fill(colors.badgeBg)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                            .strokeBorder(reading.isLevel ? vialAccent : colors.surfaceBorder, lineWidth: 1.0)
                    )
                    .shadow(color: Color.black.opacity(0.22), radius: 3.0, x: 0.0, y: 1.0)
                    .rotationEffect(.degrees(panelRotation))
            }
        }
        .animation(.easeInOut(duration: 0.2), value: reading.isLevel)
        .allowsHitTesting(false)
    }
}
