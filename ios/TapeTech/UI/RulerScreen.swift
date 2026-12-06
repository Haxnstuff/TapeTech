import SwiftUI

private enum DraggablePanel: Equatable {
    case distance
    case zoom
}

private struct DistSizePreferenceKey: PreferenceKey {
    static var defaultValue: CGSize = .zero
    static func reduce(value: inout CGSize, nextValue: () -> CGSize) {
        let next = nextValue()
        if next.width > 0 && next.height > 0 {
            value = next
        }
    }
}

private struct ZoomSizePreferenceKey: PreferenceKey {
    static var defaultValue: CGSize = .zero
    static func reduce(value: inout CGSize, nextValue: () -> CGSize) {
        let next = nextValue()
        if next.width > 0 && next.height > 0 {
            value = next
        }
    }
}

private struct ZoomFramePreferenceKey: PreferenceKey {
    static var defaultValue: CGRect = .zero
    static func reduce(value: inout CGRect, nextValue: () -> CGRect) {
        let next = nextValue()
        if next.width > 0 && next.height > 0 {
            value = next
        }
    }
}

private struct PanelLayoutSnapshot {
    var areaSize: CGSize = .zero
    var distPos: CGPoint = .zero
    var distSize: CGSize = .zero
    var zoomPos: CGPoint = .zero
    var zoomSize: CGSize = .zero
}

struct RulerScreen: View {
    let settings: RulerSettings
    let calibration: DisplayCalibration
    let colors: RulerColors
    let measureMode: MeasureMode
    let onMeasureModeChange: (MeasureMode) -> Void
    let zoomLevel: Double
    let onZoomLevelChange: (Double) -> Void
    let line1Pt: CGFloat
    let onLine1PtChange: (CGFloat) -> Void
    let line2Pt: CGFloat
    let onLine2PtChange: (CGFloat) -> Void
    let activeLineIndex: Int
    let onActiveLineIndexChange: (Int) -> Void
    let onCanvasSizeChange: (CGSize) -> Void
    let onUpdateSettings: ((inout RulerSettings) -> Void) -> Void
    let onOpenSettings: () -> Void
    let onOpenDetailedView: () -> Void

    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var motionManager = RulerMotionManager()

    @State private var animatedPanelRotation: Double = 0.0
    @State private var canvasSizePt: CGSize = .zero
    @State private var zoomPanelFrame: CGRect = .zero

    @State private var distMeasuredSize: CGSize = CGSize(width: 140.0, height: 92.0)
    @State private var zoomMeasuredSize: CGSize = CGSize(width: 132.0, height: 142.0)

    @State private var movingPanel: DraggablePanel? = nil
    @State private var dragOffset: CGSize = .zero
    @State private var hoveredCorner: PanelCorner? = nil
    @State private var hoveredDockCandidate: PanelDockCandidate? = nil
    @State private var detailHoldProgress: Double = 0.0
    @State private var anchorPanel: DraggablePanel = .distance
    @State private var zoomDragRawPt: CGFloat? = nil
    @State private var lastHoldEndUptime: TimeInterval = 0.0

    private let snapThresholdPt: CGFloat = 22.0

    private var line1Mm: Double {
        guard canvasSizePt.height > 0.0 else { return 0.0 }
        return RulerMath.ptYToMm(
            line1Pt,
            canvasHeightPt: canvasSizePt.height,
            ptPerMm: calibration.ptPerMm,
            originMode: settings.originMode
        )
    }

    private var line2Mm: Double {
        guard canvasSizePt.height > 0.0 else { return 0.0 }
        return RulerMath.ptYToMm(
            line2Pt,
            canvasHeightPt: canvasSizePt.height,
            ptPerMm: calibration.ptPerMm,
            originMode: settings.originMode
        )
    }

    private var measuredMm: Double {
        switch measureMode {
        case .singleZero: return line1Mm
        case .twoPoint: return abs(line2Mm - line1Mm)
        }
    }

    private var activeLinePt: CGFloat {
        (measureMode == .twoPoint && activeLineIndex == 2) ? line2Pt : line1Pt
    }

    private var activeLineMm: Double {
        (measureMode == .twoPoint && activeLineIndex == 2) ? line2Mm : line1Mm
    }

    private var detailTier: ZoomDetailTier {
        RulerMath.detailTierForZoom(zoomLevel)
    }

    private var highPrecision: Bool {
        zoomLevel > 1.05
    }

    private var primaryReadout: String {
        switch settings.unitSystem {
        case .metric:
            return RulerMath.formatMetricPrimary(measuredMm, highPrecision: highPrecision)
        case .imperial:
            let inches = measuredMm / DisplayCalibrationEngine.mmPerInch
            let denom: Int
            if zoomLevel >= 16.0 {
                denom = 256
            } else if zoomLevel >= 8.0 {
                denom = 128
            } else if zoomLevel >= 3.0 {
                denom = 64
            } else if zoomLevel >= 1.75 {
                denom = 32
            } else if zoomLevel < 0.85 {
                denom = 8
            } else {
                denom = 16
            }
            return RulerMath.formatImperialFraction(inches, denominator: denom)
        }
    }

    private var secondaryReadout: String {
        switch settings.unitSystem {
        case .metric:
            return RulerMath.formatMetricSecondary(measuredMm, highPrecision: highPrecision)
        case .imperial:
            let inches = measuredMm / DisplayCalibrationEngine.mmPerInch
            return RulerMath.formatImperialDecimal(inches)
        }
    }

    var body: some View {
        GeometryReader { safeProxy in
            let safeTop = safeProxy.safeAreaInsets.top
            let safeBottom = safeProxy.safeAreaInsets.bottom

            GeometryReader { fullProxy in
                let fullSize = fullProxy.size
                let watermarkTop: CGFloat = safeTop > 30.0 ? safeTop - 4.0 : 8.0
                let topBarTop: CGFloat = safeTop > 30.0 ? safeTop + 12.0 : 24.0
                let rulerClearance: CGFloat = (settings.unitSystem == .metric) ? 58.0 : 68.0
                let bubbleLevelPad: CGFloat = settings.showBubbleLevel ? 30.0 : 0.0
                let startEdgePad: CGFloat = (settings.rulerEdge == .right) ? 12.0 : (rulerClearance + bubbleLevelPad)
                let endEdgePad: CGFloat = (settings.rulerEdge == .left)
                    ? 12.0
                    : (settings.rulerEdge == .right ? (rulerClearance + bubbleLevelPad) : rulerClearance)
                let topCornerPad: CGFloat = topBarTop + 50.0
                let bottomCornerPad: CGFloat = max(safeBottom + 10.0, 22.0)

                ZStack(alignment: .topLeading) {
                    colors.background

                    // 1. 1:1 True-Scale Physical Ruler Canvas (Animatable for smooth 120Hz label rotation)
                    RulerCanvasView(
                        canvasSize: fullSize,
                        settings: settings,
                        calibration: calibration,
                        colors: colors,
                        measureMode: measureMode,
                        zoomLevel: zoomLevel,
                        line1Pt: line1Pt,
                        line2Pt: line2Pt,
                        activeLineIndex: activeLineIndex,
                        zoomPanelFrame: zoomPanelFrame,
                        panelRotation: animatedPanelRotation
                    )

                    // 2. Native UIKit Multi-Touch Drag & Pinch Overlay
                    RulerGestureOverlay(
                        measureMode: measureMode,
                        zoomLevel: zoomLevel,
                        line1Pt: line1Pt,
                        line2Pt: line2Pt,
                        canvasHeightPt: fullSize.height,
                        calibration: calibration,
                        unitSystem: settings.unitSystem,
                        originMode: settings.originMode,
                        hapticsEnabled: settings.hapticsEnabled,
                        onZoomLevelChange: onZoomLevelChange,
                        onLine1PtChange: onLine1PtChange,
                        onLine2PtChange: onLine2PtChange,
                        onActiveLineIndexChange: onActiveLineIndexChange
                    )

                    // 3. Top-Center Brand Watermark
                    Text("HAXNSTUFF")
                        .font(.system(size: 10.0, weight: .bold, design: .monospaced))
                        .tracking(1.6)
                        .foregroundColor(swiftUIColor(argb: 0xFF7F0000).opacity(0.84))
                        .frame(maxWidth: .infinity, alignment: .top)
                        .padding(.top, watermarkTop)
                        .allowsHitTesting(false)

                    // 4. Top Bar: Optional Scale Badge + Optional Zoom Controls + Settings Gear
                    topControlsBar(topPadding: topBarTop)

                    // 5. Optional Live Spirit Bubble Level
                    if settings.showBubbleLevel {
                        let edgeOffset: CGFloat = (settings.unitSystem == .metric) ? 54.0 : 64.0
                        let isRight = settings.rulerEdge == .right
                        HStack {
                            if isRight { Spacer() }
                            BubbleLevelView(
                                reading: motionManager.bubbleLevelReading,
                                panelRotation: animatedPanelRotation,
                                colors: colors
                            )
                            .padding(.leading, isRight ? 0.0 : edgeOffset)
                            .padding(.trailing, isRight ? edgeOffset : 0.0)
                            if !isRight { Spacer() }
                        }
                        .frame(width: fullSize.width, height: fullSize.height, alignment: .center)
                        .allowsHitTesting(false)
                    }

                    // 6. Movable & Holdable Corner Panels Container
                    panelAreaOverlay(
                        startEdgePad: startEdgePad,
                        endEdgePad: endEdgePad,
                        topCornerPad: topCornerPad,
                        bottomCornerPad: bottomCornerPad
                    )
                }
                .coordinateSpace(name: "rulerRoot")
                .onAppear {
                    if canvasSizePt != fullSize {
                        canvasSizePt = fullSize
                        onCanvasSizeChange(fullSize)
                    }
                }
                .onChange(of: fullSize) { newSize in
                    if abs(newSize.width - canvasSizePt.width) > 0.5 ||
                        abs(newSize.height - canvasSizePt.height) > 0.5 {
                        canvasSizePt = newSize
                        onCanvasSizeChange(newSize)
                    }
                }
                .onPreferenceChange(ZoomFramePreferenceKey.self) { rect in
                    if abs(rect.origin.x - zoomPanelFrame.origin.x) > 0.5 ||
                        abs(rect.origin.y - zoomPanelFrame.origin.y) > 0.5 ||
                        abs(rect.width - zoomPanelFrame.width) > 0.5 ||
                        abs(rect.height - zoomPanelFrame.height) > 0.5 {
                        zoomPanelFrame = rect
                    }
                }
            }
            .ignoresSafeArea()
        }
        .statusBarHidden(true)
        .persistentSystemOverlays(.hidden)
        .onAppear {
            motionManager.start(bubbleLevelEnabled: settings.showBubbleLevel)
            animatedPanelRotation = motionManager.targetAngle
        }
        .onDisappear {
            motionManager.stop()
        }
        .onChange(of: scenePhase) { phase in
            switch phase {
            case .active:
                motionManager.start(bubbleLevelEnabled: settings.showBubbleLevel)
            case .inactive, .background:
                motionManager.stop()
            @unknown default:
                break
            }
        }
        .onChange(of: settings.showBubbleLevel) { enabled in
            motionManager.setBubbleLevelEnabled(enabled)
        }
        .onChange(of: motionManager.targetAngle) { newTarget in
            withAnimation(.spring(response: 0.42, dampingFraction: 0.92)) {
                animatedPanelRotation = newTarget
            }
        }
        .onChange(of: zoomLevel) { newZoom in
            if newZoom <= 1.05 {
                zoomPanelFrame = .zero
            }
        }
    }

    private var canTriggerPanelChipTap: Bool {
        movingPanel == nil && (ProcessInfo.processInfo.systemUptime - lastHoldEndUptime) > 0.25
    }

    @ViewBuilder
    private func topControlsBar(topPadding: CGFloat) -> some View {
        HStack(spacing: 8.0) {
            if settings.showScaleBadge {
                HStack(spacing: 5.0) {
                    Circle()
                        .fill(colors.accent)
                        .frame(width: 6.0, height: 6.0)
                    Text(String(format: "1:1 · %.0f PPI", locale: Locale(identifier: "en_US_POSIX"), calibration.effectivePpi))
                        .font(.system(size: 9.5, weight: .semibold, design: .monospaced).monospacedDigit())
                        .foregroundColor(colors.textSecondary)
                }
                .padding(.horizontal, 9.0)
                .padding(.vertical, 6.0)
                .background(
                    Capsule()
                        .fill(colors.badgeBg)
                )
                .overlay(
                    Capsule()
                        .strokeBorder(colors.surfaceBorder, lineWidth: 1.0)
                )
            }

            Spacer(minLength: 4.0)

            if settings.showZoomControls {
                zoomControlPill
            } else if abs(zoomLevel - 1.0) > 0.05 {
                Button(action: { onZoomLevelChange(1.0) }) {
                    Text("\(RulerMath.formatZoom(zoomLevel))× · Reset")
                        .font(.system(size: 11.0, weight: .bold, design: .monospaced).monospacedDigit())
                        .foregroundColor(colors.accent)
                        .padding(.horizontal, 10.0)
                        .frame(height: 34.0)
                        .background(Capsule().fill(colors.surface))
                        .overlay(Capsule().strokeBorder(colors.surfaceBorder, lineWidth: 1.0))
                        .shadow(color: Color.black.opacity(0.26), radius: 4.0, x: 0.0, y: 2.0)
                }
                .buttonStyle(.plain)
            }

            Button(action: onOpenSettings) {
                Image(systemName: "gearshape.fill")
                    .font(.system(size: 19.0, weight: .semibold))
                    .foregroundColor(colors.textPrimary)
                    .rotationEffect(.degrees(animatedPanelRotation))
                    .frame(width: 44.0, height: 44.0)
                    .background(Circle().fill(colors.surface))
                    .overlay(Circle().strokeBorder(colors.surfaceBorder, lineWidth: 1.0))
                    .shadow(color: Color.black.opacity(0.28), radius: 4.0, x: 0.0, y: 2.0)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Settings")
        }
        .padding(.top, topPadding)
        .padding(.leading, settings.rulerEdge == .right ? 16.0 : 72.0)
        .padding(.trailing, settings.rulerEdge == .left ? 16.0 : 44.0)
    }

    private var zoomControlPill: some View {
        HStack(spacing: 0.0) {
            Button(action: { onZoomLevelChange(RulerMath.nextZoomOut(zoomLevel)) }) {
                Image(systemName: "minus")
                    .font(.system(size: 13.0, weight: .bold))
                    .foregroundColor(zoomLevel > RulerMath.minZoom + 0.01 ? colors.textPrimary : colors.textMuted)
                    .frame(width: 28.0, height: 28.0)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(zoomLevel <= RulerMath.minZoom + 0.01)

            Button(action: { onZoomLevelChange(1.0) }) {
                Text("\(RulerMath.formatZoom(zoomLevel))×")
                    .font(.system(size: 10.5, weight: .bold, design: .monospaced).monospacedDigit())
                    .foregroundColor(abs(zoomLevel - 1.0) < 0.05 ? colors.textPrimary : colors.accent)
                    .padding(.horizontal, 4.0)
                    .padding(.vertical, 4.0)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            Button(action: { onZoomLevelChange(RulerMath.nextZoomIn(zoomLevel)) }) {
                Image(systemName: "plus")
                    .font(.system(size: 13.0, weight: .bold))
                    .foregroundColor(zoomLevel < RulerMath.maxZoom - 0.01 ? colors.textPrimary : colors.textMuted)
                    .frame(width: 28.0, height: 28.0)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(zoomLevel >= RulerMath.maxZoom - 0.01)
        }
        .padding(.horizontal, 4.0)
        .frame(height: 44.0)
        .background(Capsule().fill(colors.surface))
        .overlay(Capsule().strokeBorder(colors.surfaceBorder, lineWidth: 1.0))
        .shadow(color: Color.black.opacity(0.28), radius: 4.0, x: 0.0, y: 2.0)
    }

    @ViewBuilder
    private func panelAreaOverlay(
        startEdgePad: CGFloat,
        endEdgePad: CGFloat,
        topCornerPad: CGFloat,
        bottomCornerPad: CGFloat
    ) -> some View {
        GeometryReader { areaProxy in
            let areaSize = areaProxy.size
            let gapPt: CGFloat = 6.0
            let showZoom = zoomLevel > 1.05

            let rawZoomTargetWidth: CGFloat = motionManager.isSideways ? 176.0 : 132.0
            let availableSideBySideW = max(84.0, floor(areaSize.width - distMeasuredSize.width - gapPt))
            let clampedZoomWidth: CGFloat = motionManager.isSideways
                ? min(rawZoomTargetWidth, max(108.0, areaSize.height))
                : min(rawZoomTargetWidth, min(areaSize.width, availableSideBySideW))
            let clampedLoupeHeight: CGFloat = motionManager.isSideways
                ? min(112.0, max(56.0, availableSideBySideW - 32.0))
                : 112.0

            let snapshot = computePanelSnapshot(
                areaSize: areaSize,
                distSize: distMeasuredSize,
                zoomSize: zoomMeasuredSize,
                showZoom: showZoom,
                gapPt: gapPt
            )

            ZStack(alignment: .topLeading) {
                // Corner drop-zone highlights when moving a panel
                if movingPanel != nil {
                    ForEach(PanelCorner.allCases) { corner in
                        let isHighlighted = hoveredDockCandidate == nil && hoveredCorner == corner
                        let zoneW: CGFloat = 88.0
                        let zoneH: CGFloat = 52.0
                        let cornerOrigin = RulerMath.resolvePanelPosition(
                            pos: .fromCorner(corner),
                            panelW: zoneW,
                            panelH: zoneH,
                            areaW: areaSize.width,
                            areaH: areaSize.height
                        )
                        RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                            .fill(isHighlighted ? colors.accentSoft : Color.clear)
                            .overlay(
                                RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                                    .strokeBorder(
                                        isHighlighted ? colors.accent : colors.surfaceBorder.opacity(0.35),
                                        lineWidth: isHighlighted ? 2.0 : 1.0
                                    )
                            )
                            .frame(width: zoneW, height: zoneH)
                            .position(x: cornerOrigin.x + zoneW / 2.0, y: cornerOrigin.y + zoneH / 2.0)
                            .allowsHitTesting(false)
                    }

                    if showZoom, let activeMoving = movingPanel,
                       activeMoving == .zoom || settings.zoomPanelPosition.dockedSide == nil {
                        let movingSize = (activeMoving == .zoom) ? snapshot.zoomSize : snapshot.distSize
                        let otherPos = (activeMoving == .zoom) ? snapshot.distPos : snapshot.zoomPos
                        let otherSize = (activeMoving == .zoom) ? snapshot.distSize : snapshot.zoomSize
                        let dockZones = RulerMath.adjacentPanelDockCandidates(
                            panelW: movingSize.width,
                            panelH: movingSize.height,
                            fixedX: otherPos.x,
                            fixedY: otherPos.y,
                            fixedW: otherSize.width,
                            fixedH: otherSize.height,
                            areaW: areaSize.width,
                            areaH: areaSize.height,
                            gapPt: gapPt
                        )
                        ForEach(Array(dockZones.enumerated()), id: \.offset) { _, dock in
                            let isHighlighted = hoveredDockCandidate?.side == dock.side
                            RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                                .fill(isHighlighted ? colors.accentSoft : Color.clear)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                                        .strokeBorder(
                                            isHighlighted ? colors.accent : colors.accent.opacity(0.4),
                                            lineWidth: isHighlighted ? 2.0 : 1.0
                                        )
                                )
                                .frame(width: movingSize.width, height: movingSize.height)
                                .position(
                                    x: dock.x + movingSize.width / 2.0,
                                    y: dock.y + movingSize.height / 2.0
                                )
                                .allowsHitTesting(false)
                        }
                    }
                }

                // Distance Panel
                MovableHoldPanelWrapper(
                    panelId: .distance,
                    isMoving: movingPanel == .distance,
                    dragOffset: movingPanel == .distance ? dragOffset : .zero,
                    holdForDetailsEnabled: settings.holdForDetailsEnabled,
                    canDockToOtherPanel: showZoom && settings.zoomPanelPosition.dockedSide == nil,
                    restOrigin: snapshot.distPos,
                    panelSize: snapshot.distSize,
                    otherOrigin: snapshot.zoomPos,
                    otherSize: snapshot.zoomSize,
                    areaSize: areaSize,
                    gapPt: gapPt,
                    snapThresholdPt: snapThresholdPt,
                    onStartMove: {
                        movingPanel = .distance
                        dragOffset = .zero
                        hoveredCorner = nil
                        hoveredDockCandidate = nil
                        detailHoldProgress = 0.0
                    },
                    onUpdateDrag: { clampedDelta, targetCorner, targetDock in
                        dragOffset = clampedDelta
                        hoveredCorner = targetCorner
                        hoveredDockCandidate = targetDock
                    },
                    onDetailHoldProgress: { progress in
                        detailHoldProgress = progress
                    },
                    onOpenDetailedView: {
                        movingPanel = nil
                        dragOffset = .zero
                        hoveredCorner = nil
                        hoveredDockCandidate = nil
                        detailHoldProgress = 0.0
                        onOpenDetailedView()
                    },
                    onCommitPosition: { newPosition in
                        lastHoldEndUptime = ProcessInfo.processInfo.systemUptime
                        let zoomDockedToDistance = settings.zoomPanelPosition.dockedSide != nil
                        if zoomDockedToDistance {
                            anchorPanel = .distance
                            var cleanPos = newPosition
                            cleanPos.dockedSide = nil
                            onUpdateSettings { $0.distancePanelPosition = cleanPos }
                        } else if newPosition.dockedSide != nil {
                            anchorPanel = .zoom
                            onUpdateSettings {
                                $0.distancePanelPosition = newPosition
                                $0.zoomPanelPosition.dockedSide = nil
                            }
                        } else {
                            anchorPanel = (zoomLevel > 1.05) ? .zoom : .distance
                            onUpdateSettings { $0.distancePanelPosition = newPosition }
                        }
                        movingPanel = nil
                        dragOffset = .zero
                        hoveredCorner = nil
                        hoveredDockCandidate = nil
                        detailHoldProgress = 0.0
                    },
                    onCancelMove: {
                        lastHoldEndUptime = ProcessInfo.processInfo.systemUptime
                        movingPanel = nil
                        dragOffset = .zero
                        hoveredCorner = nil
                        hoveredDockCandidate = nil
                        detailHoldProgress = 0.0
                    }
                ) {
                    distancePanelCard(
                        isMoving: movingPanel == .distance,
                        holdProgress: movingPanel == .distance ? detailHoldProgress : 0.0
                    )
                    .background(
                        GeometryReader { geo in
                            Color.clear.preference(key: DistSizePreferenceKey.self, value: geo.size)
                        }
                    )
                }
                .onPreferenceChange(DistSizePreferenceKey.self) { measured in
                    if measured.width > 10.0 && measured.height > 10.0 &&
                        (abs(measured.width - distMeasuredSize.width) > 0.5 ||
                         abs(measured.height - distMeasuredSize.height) > 0.5) {
                        distMeasuredSize = measured
                    }
                }
                .offset(x: snapshot.distPos.x, y: snapshot.distPos.y)
                .zIndex(movingPanel == .distance ? 10.0 : 1.0)

                // Zoom Panel
                if showZoom {
                    MovableHoldPanelWrapper(
                        panelId: .zoom,
                        isMoving: movingPanel == .zoom,
                        dragOffset: movingPanel == .zoom ? dragOffset : .zero,
                        holdForDetailsEnabled: settings.holdForDetailsEnabled,
                        canDockToOtherPanel: true,
                        restOrigin: snapshot.zoomPos,
                        panelSize: snapshot.zoomSize,
                        otherOrigin: snapshot.distPos,
                        otherSize: snapshot.distSize,
                        areaSize: areaSize,
                        gapPt: gapPt,
                        snapThresholdPt: snapThresholdPt,
                        onStartMove: {
                            movingPanel = .zoom
                            dragOffset = .zero
                            hoveredCorner = nil
                            hoveredDockCandidate = nil
                            detailHoldProgress = 0.0
                        },
                        onUpdateDrag: { clampedDelta, targetCorner, targetDock in
                            dragOffset = clampedDelta
                            hoveredCorner = targetCorner
                            hoveredDockCandidate = targetDock
                        },
                        onDetailHoldProgress: { progress in
                            detailHoldProgress = progress
                        },
                        onOpenDetailedView: {
                            movingPanel = nil
                            dragOffset = .zero
                            hoveredCorner = nil
                            hoveredDockCandidate = nil
                            detailHoldProgress = 0.0
                            onOpenDetailedView()
                        },
                        onCommitPosition: { newPosition in
                            lastHoldEndUptime = ProcessInfo.processInfo.systemUptime
                            anchorPanel = .distance
                            onUpdateSettings {
                                if newPosition.dockedSide != nil && $0.distancePanelPosition.dockedSide != nil {
                                    $0.distancePanelPosition.dockedSide = nil
                                }
                                $0.zoomPanelPosition = newPosition
                            }
                            movingPanel = nil
                            dragOffset = .zero
                            hoveredCorner = nil
                            hoveredDockCandidate = nil
                            detailHoldProgress = 0.0
                        },
                        onCancelMove: {
                            lastHoldEndUptime = ProcessInfo.processInfo.systemUptime
                            movingPanel = nil
                            dragOffset = .zero
                            hoveredCorner = nil
                            hoveredDockCandidate = nil
                            detailHoldProgress = 0.0
                        }
                    ) {
                        ZoomPanelView(
                            zoomLevel: zoomLevel,
                            centerMm: activeLineMm,
                            calibration: calibration,
                            settings: settings,
                            colors: colors,
                            rotationDegrees: animatedPanelRotation,
                            preferredWidth: clampedZoomWidth,
                            loupeHeight: clampedLoupeHeight,
                            isSecondaryLine: measureMode == .twoPoint && activeLineIndex == 2,
                            isMoving: movingPanel == .zoom,
                            detailHoldProgress: movingPanel == .zoom ? detailHoldProgress : 0.0,
                            onFineDragStart: {
                                let isLine2 = (measureMode == .twoPoint && activeLineIndex == 2)
                                zoomDragRawPt = isLine2 ? line2Pt : line1Pt
                            },
                            onFineDragPt: { deltaZoomY in
                                handleZoomFineDrag(deltaZoomY: deltaZoomY)
                            },
                            onFineDragEnd: {
                                zoomDragRawPt = nil
                            },
                            onResetZoom: {
                                guard canTriggerPanelChipTap else { return }
                                onZoomLevelChange(1.0)
                            }
                        )
                        .animation(.spring(response: 0.35, dampingFraction: 0.9), value: clampedZoomWidth)
                        .background(
                            GeometryReader { geo in
                                Color.clear
                                    .preference(key: ZoomSizePreferenceKey.self, value: geo.size)
                                    .preference(key: ZoomFramePreferenceKey.self, value: geo.frame(in: .named("rulerRoot")))
                            }
                        )
                    }
                    .onPreferenceChange(ZoomSizePreferenceKey.self) { measured in
                        if measured.width > 10.0 && measured.height > 10.0 &&
                            (abs(measured.width - zoomMeasuredSize.width) > 0.5 ||
                             abs(measured.height - zoomMeasuredSize.height) > 0.5) {
                            zoomMeasuredSize = measured
                        }
                    }
                    .offset(x: snapshot.zoomPos.x, y: snapshot.zoomPos.y)
                    .zIndex(movingPanel == .zoom ? 10.0 : 2.0)
                }
            }
            .frame(width: areaSize.width, height: areaSize.height, alignment: .topLeading)
            .coordinateSpace(name: "panelArea")
        }
        .padding(.leading, startEdgePad)
        .padding(.trailing, endEdgePad)
        .padding(.top, topCornerPad)
        .padding(.bottom, bottomCornerPad)
    }

    private func computePanelSnapshot(
        areaSize: CGSize,
        distSize: CGSize,
        zoomSize: CGSize,
        showZoom: Bool,
        gapPt: CGFloat
    ) -> PanelLayoutSnapshot {
        let rawDist = RulerMath.resolvePanelPosition(
            pos: settings.distancePanelPosition,
            panelW: distSize.width,
            panelH: distSize.height,
            areaW: areaSize.width,
            areaH: areaSize.height
        )

        if !showZoom {
            return PanelLayoutSnapshot(
                areaSize: areaSize,
                distPos: rawDist,
                distSize: distSize,
                zoomPos: .zero,
                zoomSize: zoomSize
            )
        }

        let rawZoom = RulerMath.resolvePanelPosition(
            pos: settings.zoomPanelPosition,
            panelW: zoomSize.width,
            panelH: zoomSize.height,
            areaW: areaSize.width,
            areaH: areaSize.height
        )

        let finalDist: CGPoint
        let finalZoom: CGPoint
        if settings.zoomPanelPosition.dockedSide != nil {
            finalDist = rawDist
            finalZoom = RulerMath.resolveDockedPanelPosition(
                pos: settings.zoomPanelPosition,
                panelW: zoomSize.width,
                panelH: zoomSize.height,
                fixedX: finalDist.x,
                fixedY: finalDist.y,
                fixedW: distSize.width,
                fixedH: distSize.height,
                areaW: areaSize.width,
                areaH: areaSize.height,
                gapPt: gapPt
            )
        } else if settings.distancePanelPosition.dockedSide != nil {
            finalZoom = rawZoom
            finalDist = RulerMath.resolveDockedPanelPosition(
                pos: settings.distancePanelPosition,
                panelW: distSize.width,
                panelH: distSize.height,
                fixedX: finalZoom.x,
                fixedY: finalZoom.y,
                fixedW: zoomSize.width,
                fixedH: zoomSize.height,
                areaW: areaSize.width,
                areaH: areaSize.height,
                gapPt: gapPt
            )
        } else if anchorPanel == .distance {
            finalDist = rawDist
            finalZoom = RulerMath.resolveNonOverlappingPosition(
                desiredX: rawZoom.x,
                desiredY: rawZoom.y,
                panelW: zoomSize.width,
                panelH: zoomSize.height,
                fixedX: finalDist.x,
                fixedY: finalDist.y,
                fixedW: distSize.width,
                fixedH: distSize.height,
                areaW: areaSize.width,
                areaH: areaSize.height,
                gapPt: gapPt
            )
        } else {
            finalZoom = rawZoom
            finalDist = RulerMath.resolveNonOverlappingPosition(
                desiredX: rawDist.x,
                desiredY: rawDist.y,
                panelW: distSize.width,
                panelH: distSize.height,
                fixedX: finalZoom.x,
                fixedY: finalZoom.y,
                fixedW: zoomSize.width,
                fixedH: zoomSize.height,
                areaW: areaSize.width,
                areaH: areaSize.height,
                gapPt: gapPt
            )
        }

        return PanelLayoutSnapshot(
            areaSize: areaSize,
            distPos: finalDist,
            distSize: distSize,
            zoomPos: finalZoom,
            zoomSize: zoomSize
        )
    }

    private func handleZoomFineDrag(deltaZoomY: CGFloat) {
        let maxH = canvasSizePt.height
        guard movingPanel == nil,
              maxH > 0.0,
              zoomLevel > 0.1,
              calibration.ptPerMm > 0.0 else {
            return
        }
        let realDelta = deltaZoomY / CGFloat(zoomLevel)
        let isLine2 = (measureMode == .twoPoint && activeLineIndex == 2)
        let prevPt = isLine2 ? line2Pt : line1Pt
        let startRawPt = zoomDragRawPt ?? prevPt
        let (snappedPt, clampedRawPt) = RulerMath.snapZoomDragToLoupeTick(
            rawTargetPt: startRawPt + realDelta,
            canvasHeightPt: maxH,
            calibration: calibration,
            unitSystem: settings.unitSystem,
            originMode: settings.originMode,
            zoomLevel: zoomLevel
        )
        zoomDragRawPt = clampedRawPt

        if abs(snappedPt - prevPt) > 1e-3 {
            if isLine2 {
                onLine2PtChange(snappedPt)
            } else {
                onLine1PtChange(snappedPt)
            }
            RulerHaptics.shared.emitCrossingStepHaptic(
                prevPt: prevPt,
                nextPt: snappedPt,
                canvasHeightPt: maxH,
                calibration: calibration,
                unitSystem: settings.unitSystem,
                originMode: settings.originMode,
                enabled: settings.hapticsEnabled
            )
        }
    }

    @ViewBuilder
    private func distancePanelCard(isMoving: Bool, holdProgress: Double) -> some View {
        let headerTitle: String = {
            if measureMode == .twoPoint { return "BETWEEN A & B" }
            if settings.originMode == .bottomTabletop { return "HEIGHT" }
            return "DISTANCE"
        }()

        let stepLabel: String = {
            switch detailTier {
            case .coarse: return settings.unitSystem == .metric ? "5 mm" : "1/4\""
            case .standard: return settings.unitSystem == .metric ? "1 mm" : "1/16\""
            case .fine: return settings.unitSystem == .metric ? "0.5 mm" : "1/32\""
            }
        }()

        RotatedBoundsLayout(degrees: animatedPanelRotation) {
            VStack(spacing: 0.0) {
                Text(headerTitle)
                    .font(.system(size: 9.0, weight: .bold))
                    .tracking(0.8)
                    .foregroundColor(colors.textMuted)
                    .lineLimit(1)

                Spacer().frame(height: 2.0)

                Text(primaryReadout)
                    .font(.system(size: 20.0, weight: .bold, design: .monospaced).monospacedDigit())
                    .foregroundColor(colors.textPrimary)
                    .lineLimit(1)
                    .fixedSize(horizontal: true, vertical: false)

                if settings.showSecondaryUnits {
                    Text(secondaryReadout)
                        .font(.system(size: 12.0, weight: .semibold, design: .monospaced).monospacedDigit())
                        .foregroundColor(colors.accent)
                        .lineLimit(1)
                        .fixedSize(horizontal: true, vertical: false)
                }

                if settings.showZoomDetails {
                    Spacer().frame(height: 2.0)
                    Text("\(RulerMath.formatZoom(zoomLevel))× · \(stepLabel)")
                        .font(.system(size: 9.5, weight: .medium, design: .monospaced).monospacedDigit())
                        .foregroundColor(colors.textSecondary)
                        .lineLimit(1)
                }

                Spacer().frame(height: 6.0)

                // Mode switcher: From 0 vs A ↔ B
                HStack(spacing: 3.0) {
                    modeChip(
                        label: "From 0",
                        selected: measureMode == .singleZero
                    ) {
                        guard canTriggerPanelChipTap else { return }
                        onMeasureModeChange(.singleZero)
                        onActiveLineIndexChange(1)
                    }
                    modeChip(
                        label: "A ↔ B",
                        selected: measureMode == .twoPoint
                    ) {
                        guard canTriggerPanelChipTap else { return }
                        onMeasureModeChange(.twoPoint)
                    }
                }
                .padding(2.0)
                .background(
                    RoundedRectangle(cornerRadius: 8.0, style: .continuous)
                        .fill(colors.surfaceElevated)
                )
            }
            .padding(.horizontal, 10.0)
            .padding(.vertical, 8.0)
            .frame(minWidth: 126.0, maxWidth: 160.0)
            .background(colors.badgeBg)
            .overlay(alignment: .topLeading) {
                if isMoving && holdProgress > 0.0 {
                    GeometryReader { cardGeo in
                        Rectangle()
                            .fill(colors.accent)
                            .frame(
                                width: cardGeo.size.width * CGFloat(min(max(holdProgress, 0.0), 1.0)),
                                height: 3.0
                            )
                    }
                    .frame(height: 3.0)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 14.0, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 14.0, style: .continuous)
                    .strokeBorder(
                        isMoving ? colors.accent : colors.surfaceBorder,
                        lineWidth: 1.25
                    )
            )
            .shadow(
                color: Color.black.opacity(isMoving ? 0.45 : 0.3),
                radius: isMoving ? 12.0 : 6.0,
                x: 0.0,
                y: isMoving ? 6.0 : 3.0
            )
            .rotationEffect(.degrees(animatedPanelRotation))
        }
    }

    private func modeChip(label: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(.system(size: 10.0, weight: .semibold))
                .foregroundColor(selected ? colors.onAccent : colors.textSecondary)
                .lineLimit(1)
                .padding(.horizontal, 7.0)
                .padding(.vertical, 4.0)
                .frame(minWidth: 50.0)
                .background(
                    RoundedRectangle(cornerRadius: 6.0, style: .continuous)
                        .fill(selected ? colors.accent : Color.clear)
                )
        }
        .buttonStyle(.plain)
    }
}

private struct MovableHoldPanelWrapper<Content: View>: View {
    let panelId: DraggablePanel
    let isMoving: Bool
    let dragOffset: CGSize
    let holdForDetailsEnabled: Bool
    let canDockToOtherPanel: Bool
    let restOrigin: CGPoint
    let panelSize: CGSize
    let otherOrigin: CGPoint
    let otherSize: CGSize
    let areaSize: CGSize
    let gapPt: CGFloat
    let snapThresholdPt: CGFloat

    let onStartMove: () -> Void
    let onUpdateDrag: (CGSize, PanelCorner?, PanelDockCandidate?) -> Void
    let onDetailHoldProgress: (Double) -> Void
    let onOpenDetailedView: () -> Void
    let onCommitPosition: (PanelPosition) -> Void
    let onCancelMove: () -> Void
    @ViewBuilder let content: () -> Content

    @State private var isPressing: Bool = false
    @State private var unlockedMove: Bool = false
    @State private var hasDraggedAfterUnlock: Bool = false
    @State private var openedDetails: Bool = false
    @State private var pendingPosition: PanelPosition? = nil
    @State private var holdTask: Task<Void, Never>? = nil
    @State private var detailTask: Task<Void, Never>? = nil

    private let touchSlopPt: CGFloat = 12.0

    var body: some View {
        content()
            .scaleEffect(isMoving ? 1.04 : 1.0)
            .offset(
                x: isMoving ? dragOffset.width : 0.0,
                y: isMoving ? dragOffset.height : 0.0
            )
            .animation(.spring(response: 0.25, dampingFraction: 0.8), value: isMoving)
            .simultaneousGesture(
                DragGesture(minimumDistance: 0.0, coordinateSpace: .named("panelArea"))
                    .onChanged { value in
                        let dist = hypot(value.translation.width, value.translation.height)
                        if !isPressing {
                            isPressing = true
                            unlockedMove = false
                            hasDraggedAfterUnlock = false
                            openedDetails = false
                            pendingPosition = nil
                            startInitialHoldTimer()
                        }

                        if !unlockedMove {
                            if dist > touchSlopPt {
                                holdTask?.cancel()
                                holdTask = nil
                            }
                            return
                        }

                        if openedDetails { return }

                        if !hasDraggedAfterUnlock && dist > touchSlopPt {
                            hasDraggedAfterUnlock = true
                            detailTask?.cancel()
                            detailTask = nil
                            onDetailHoldProgress(0.0)
                        }

                        if hasDraggedAfterUnlock {
                            let maxX = max(areaSize.width - panelSize.width, 0.0)
                            let maxY = max(areaSize.height - panelSize.height, 0.0)
                            let targetX = min(max(restOrigin.x + value.translation.width, 0.0), maxX)
                            let targetY = min(max(restOrigin.y + value.translation.height, 0.0), maxY)
                            let clampedDelta = CGSize(
                                width: targetX - restOrigin.x,
                                height: targetY - restOrigin.y
                            )

                            let snapDock: PanelDockCandidate? = (canDockToOtherPanel && otherSize.width > 0.0 && otherSize.height > 0.0)
                                ? RulerMath.detectAdjacentPanelDock(
                                    x: targetX,
                                    y: targetY,
                                    panelW: panelSize.width,
                                    panelH: panelSize.height,
                                    fixedX: otherOrigin.x,
                                    fixedY: otherOrigin.y,
                                    fixedW: otherSize.width,
                                    fixedH: otherSize.height,
                                    areaW: areaSize.width,
                                    areaH: areaSize.height,
                                    gapPt: gapPt,
                                    snapThresholdPt: snapThresholdPt
                                )
                                : nil

                            let snapCorner: PanelCorner? = (snapDock == nil)
                                ? RulerMath.detectCornerSnap(
                                    x: targetX,
                                    y: targetY,
                                    maxX: maxX,
                                    maxY: maxY,
                                    snapThresholdPt: snapThresholdPt
                                )
                                : nil

                            if let dock = snapDock {
                                pendingPosition = .docked(
                                    dock.side,
                                    fallbackCorner: nil,
                                    xFraction: maxX > 0.0 ? Double(min(max(dock.x / maxX, 0.0), 1.0)) : 1.0,
                                    yFraction: maxY > 0.0 ? Double(min(max(dock.y / maxY, 0.0), 1.0)) : 1.0
                                )
                            } else if let corner = snapCorner {
                                pendingPosition = .fromCorner(corner)
                            } else {
                                pendingPosition = PanelPosition(
                                    snappedCorner: nil,
                                    xFraction: maxX > 0.0 ? Double(min(max(targetX / maxX, 0.0), 1.0)) : 1.0,
                                    yFraction: maxY > 0.0 ? Double(min(max(targetY / maxY, 0.0), 1.0)) : 1.0,
                                    dockedSide: nil
                                )
                            }
                            onUpdateDrag(clampedDelta, snapCorner, snapDock)
                        }
                    }
                    .onEnded { _ in
                        finishGesture()
                    }
            )
            .onDisappear {
                holdTask?.cancel()
                detailTask?.cancel()
            }
    }

    private func startInitialHoldTimer() {
        holdTask?.cancel()
        detailTask?.cancel()
        holdTask = Task { @MainActor in
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            guard !Task.isCancelled, isPressing else { return }
            unlockedMove = true
            onStartMove()

            if holdForDetailsEnabled {
                startDetailHoldTimer()
            }
        }
    }

    private func startDetailHoldTimer() {
        detailTask?.cancel()
        detailTask = Task { @MainActor in
            let totalSec: Double = 2.8
            let startTime = ProcessInfo.processInfo.systemUptime
            while !Task.isCancelled && isPressing && !hasDraggedAfterUnlock {
                let elapsed = ProcessInfo.processInfo.systemUptime - startTime
                let progress = min(max(elapsed / totalSec, 0.0), 1.0)
                onDetailHoldProgress(progress)
                if progress >= 1.0 {
                    openedDetails = true
                    onOpenDetailedView()
                    return
                }
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
        }
    }

    private func finishGesture() {
        holdTask?.cancel()
        holdTask = nil
        detailTask?.cancel()
        detailTask = nil

        let wasUnlocked = unlockedMove
        let didDrag = hasDraggedAfterUnlock
        let didOpenDetails = openedDetails
        let committed = pendingPosition

        isPressing = false
        unlockedMove = false
        hasDraggedAfterUnlock = false
        openedDetails = false
        pendingPosition = nil

        guard wasUnlocked, !didOpenDetails else { return }
        if didDrag, let finalPos = committed {
            onCommitPosition(finalPos)
        } else {
            onCancelMove()
        }
    }
}

private struct RulerCanvasView: View, Animatable {
    let canvasSize: CGSize
    let settings: RulerSettings
    let calibration: DisplayCalibration
    let colors: RulerColors
    let measureMode: MeasureMode
    let zoomLevel: Double
    let line1Pt: CGFloat
    let line2Pt: CGFloat
    let activeLineIndex: Int
    let zoomPanelFrame: CGRect
    var panelRotation: Double

    var animatableData: Double {
        get { panelRotation }
        set { panelRotation = newValue }
    }

    private var activeLinePt: CGFloat {
        (measureMode == .twoPoint && activeLineIndex == 2) ? line2Pt : line1Pt
    }

    var body: some View {
        let edgeTicks = RulerMath.generateEdgeTicks(
            canvasHeightPt: canvasSize.height,
            calibration: calibration,
            unitSystem: settings.unitSystem,
            originMode: settings.originMode,
            zoomLevel: zoomLevel
        )

        Canvas { context, size in
            let w = size.width
            let h = size.height
            guard w > 0.0, h > 0.0 else { return }

            let majorLen: CGFloat = (settings.rulerEdge == .both) ? 26.0 : 32.0
            let halfLen: CGFloat = (settings.rulerEdge == .both) ? 18.0 : 22.0
            let quarterLen: CGFloat = 16.0
            let minorLen: CGFloat = 12.0
            let ultraFineLen: CGFloat = 8.5
            let microLen: CGFloat = 6.0
            let labelGap: CGFloat = 6.0

            let majorStroke: CGFloat = 1.6
            let halfStroke: CGFloat = 1.25
            let minorStroke: CGFloat = 0.95
            let fineStroke: CGFloat = 0.7

            // 1. Subtle horizontal drafting lines at Major increments
            if settings.showGridLines {
                let gridWidth = max(1.0 / calibration.screenScale, 0.5)
                for tick in edgeTicks where tick.level == .major {
                    var line = Path()
                    line.move(to: CGPoint(x: 0.0, y: tick.positionPt))
                    line.addLine(to: CGPoint(x: w, y: tick.positionPt))
                    context.stroke(line, with: .color(colors.gridHairline), lineWidth: gridWidth)
                }
            }

            // 2. Zero datum guide line
            let originY = RulerMath.originYPt(
                canvasHeightPt: h,
                ptPerMm: calibration.ptPerMm,
                originMode: settings.originMode
            )
            if originY >= -2.0 && originY <= h + 2.0 {
                let clampedOriginY = min(max(originY, 1.0), h - 1.0)
                var originPath = Path()
                originPath.move(to: CGPoint(x: 0.0, y: clampedOriginY))
                originPath.addLine(to: CGPoint(x: w, y: clampedOriginY))
                context.stroke(
                    originPath,
                    with: .color(colors.accent.opacity(0.45)),
                    style: StrokeStyle(lineWidth: 1.2, dash: [6.0, 4.0])
                )
            }

            // 3. Draw 1:1 true-scale edge ticks and smoothly rotating labels
            for tick in edgeTicks {
                let len: CGFloat
                let stroke: CGFloat
                let color: Color
                switch tick.level {
                case .major:
                    len = majorLen
                    stroke = majorStroke
                    color = colors.tickMajor
                case .half:
                    len = halfLen
                    stroke = halfStroke
                    color = colors.tickHalf
                case .quarter:
                    len = quarterLen
                    stroke = minorStroke
                    color = colors.tickMinor
                case .minor:
                    len = minorLen
                    stroke = minorStroke
                    color = colors.tickMinor
                case .ultraFine:
                    len = ultraFineLen
                    stroke = fineStroke
                    color = colors.tickFine
                case .micro:
                    len = microLen
                    stroke = fineStroke
                    color = colors.tickFine
                }

                let y = tick.positionPt
                if settings.rulerEdge == .left || settings.rulerEdge == .both {
                    var leftLine = Path()
                    leftLine.move(to: CGPoint(x: 0.0, y: y))
                    leftLine.addLine(to: CGPoint(x: len, y: y))
                    context.stroke(
                        leftLine,
                        with: .color(color),
                        style: StrokeStyle(lineWidth: stroke, lineCap: .butt)
                    )
                }
                if settings.rulerEdge == .right || settings.rulerEdge == .both {
                    var rightLine = Path()
                    rightLine.move(to: CGPoint(x: w, y: y))
                    rightLine.addLine(to: CGPoint(x: w - len, y: y))
                    context.stroke(
                        rightLine,
                        with: .color(color),
                        style: StrokeStyle(lineWidth: stroke, lineCap: .butt)
                    )
                }

                if let labelText = tick.label {
                    let isMajor = tick.level == .major
                    let resolved = context.resolve(
                        Text(labelText)
                            .font(.system(
                                size: isMajor ? 11.0 : 9.5,
                                weight: isMajor ? .semibold : .medium,
                                design: .monospaced
                            ).monospacedDigit())
                            .foregroundColor(isMajor ? colors.tickMajor : colors.tickHalf)
                    )
                    let textSize = resolved.measure(in: CGSize(width: 80.0, height: 24.0))
                    let rotBounds = RulerMath.rotatedBoundsSize(
                        width: textSize.width,
                        height: textSize.height,
                        degrees: panelRotation
                    )
                    let minCy = 4.0 + rotBounds.height / 2.0
                    let maxCy = max(h - 4.0 - rotBounds.height / 2.0, minCy)
                    let centerY = min(max(y, minCy), maxCy)

                    if settings.rulerEdge == .left || settings.rulerEdge == .both {
                        let leftCenterX = majorLen + labelGap + rotBounds.width / 2.0
                        context.drawLayer { layerCtx in
                            layerCtx.translateBy(x: leftCenterX, y: centerY)
                            layerCtx.rotate(by: .degrees(panelRotation))
                            layerCtx.draw(resolved, at: .zero, anchor: .center)
                        }
                    }
                    if settings.rulerEdge == .right || settings.rulerEdge == .both {
                        let rightCenterX = w - majorLen - labelGap - rotBounds.width / 2.0
                        context.drawLayer { layerCtx in
                            layerCtx.translateBy(x: rightCenterX, y: centerY)
                            layerCtx.rotate(by: .degrees(panelRotation))
                            layerCtx.draw(resolved, at: .zero, anchor: .center)
                        }
                    }
                }
            }

            // 4. Two-point shaded measurement span
            if measureMode == .twoPoint {
                let topY = min(line1Pt, line2Pt)
                let bottomY = max(line1Pt, line2Pt)
                let spanRect = CGRect(x: 0.0, y: topY, width: w, height: max(bottomY - topY, 1.0))
                context.fill(Path(spanRect), with: .color(colors.accentSoft))
            }

            // 5. Measurement hairlines extending flush to the glass edge
            let lineStroke: CGFloat = 1.6
            var line1Path = Path()
            line1Path.move(to: CGPoint(x: 0.0, y: line1Pt))
            line1Path.addLine(to: CGPoint(x: w, y: line1Pt))
            context.stroke(line1Path, with: .color(colors.accent), lineWidth: lineStroke)

            if measureMode == .singleZero {
                let circleRadius: CGFloat = 12.0
                let ringStroke: CGFloat = 2.5
                let centerX: CGFloat
                switch settings.rulerEdge {
                case .left: centerX = w - circleRadius - 14.0
                case .right: centerX = circleRadius + 14.0
                case .both: centerX = w / 2.0
                }
                let minCy = circleRadius + 4.0
                let maxCy = max(h - circleRadius - 4.0, minCy)
                let centerY = min(max(line1Pt, minCy), maxCy)

                let circleRect = CGRect(
                    x: centerX - circleRadius,
                    y: centerY - circleRadius,
                    width: circleRadius * 2.0,
                    height: circleRadius * 2.0
                )
                let circlePath = Path(ellipseIn: circleRect)
                context.fill(circlePath, with: .color(colors.background))

                var diameterLine = Path()
                diameterLine.move(to: CGPoint(x: centerX - circleRadius, y: centerY))
                diameterLine.addLine(to: CGPoint(x: centerX + circleRadius, y: centerY))
                context.stroke(
                    diameterLine,
                    with: .color(colors.accent),
                    style: StrokeStyle(lineWidth: 2.6, lineCap: .butt)
                )

                context.stroke(circlePath, with: .color(colors.accent), lineWidth: ringStroke)

                var whiteDash = Path()
                whiteDash.move(to: CGPoint(x: centerX - 5.5, y: centerY))
                whiteDash.addLine(to: CGPoint(x: centerX + 5.5, y: centerY))
                context.stroke(
                    whiteDash,
                    with: .color(swiftUIColor(argb: 0xFFF4F6FA)),
                    style: StrokeStyle(lineWidth: 1.5, lineCap: .butt)
                )
            } else {
                drawHandleBadge(
                    context: &context,
                    text: "A",
                    lineY: line1Pt,
                    canvasWidth: w,
                    canvasHeight: h,
                    badgeColor: colors.accent
                )

                var line2Path = Path()
                line2Path.move(to: CGPoint(x: 0.0, y: line2Pt))
                line2Path.addLine(to: CGPoint(x: w, y: line2Pt))
                context.stroke(line2Path, with: .color(colors.caliperSecondary), lineWidth: lineStroke)

                drawHandleBadge(
                    context: &context,
                    text: "B",
                    lineY: line2Pt,
                    canvasWidth: w,
                    canvasHeight: h,
                    badgeColor: colors.caliperSecondary
                )
            }

            // 6. Dashed zoom panel leader line pointing to exact 1:1 edge position
            if zoomLevel > 1.05 && zoomPanelFrame.width > 0.0 && zoomPanelFrame.height > 0.0 {
                let activeColor = (measureMode == .twoPoint && activeLineIndex == 2)
                    ? colors.caliperSecondary
                    : colors.accent
                let edgeAnchorX: CGFloat = (settings.rulerEdge == .right) ? (w - 10.0) : 10.0
                let targetX = (edgeAnchorX < zoomPanelFrame.midX) ? zoomPanelFrame.minX : zoomPanelFrame.maxX
                let targetY = zoomPanelFrame.midY

                var leaderPath = Path()
                leaderPath.move(to: CGPoint(x: edgeAnchorX, y: activeLinePt))
                leaderPath.addLine(to: CGPoint(x: targetX, y: targetY))
                context.stroke(
                    leaderPath,
                    with: .color(activeColor.opacity(0.7)),
                    style: StrokeStyle(lineWidth: 1.25, dash: [5.0, 4.0])
                )

                let dotRect = CGRect(
                    x: edgeAnchorX - 4.0,
                    y: activeLinePt - 4.0,
                    width: 8.0,
                    height: 8.0
                )
                context.fill(Path(ellipseIn: dotRect), with: .color(activeColor))
            }
        }
        .allowsHitTesting(false)
    }

    private func drawHandleBadge(
        context: inout GraphicsContext,
        text: String,
        lineY: CGFloat,
        canvasWidth: CGFloat,
        canvasHeight: CGFloat,
        badgeColor: Color
    ) {
        let resolved = context.resolve(
            Text(text)
                .font(.system(size: 11.0, weight: .bold, design: .monospaced).monospacedDigit())
                .foregroundColor(.white)
        )
        let textSize = resolved.measure(in: CGSize(width: 40.0, height: 24.0))
        let tagPadX: CGFloat = 8.0
        let tagPadY: CGFloat = 4.0
        let tagW = textSize.width + tagPadX * 2.0
        let tagH = textSize.height + tagPadY * 2.0

        let tagX: CGFloat
        switch settings.rulerEdge {
        case .left: tagX = canvasWidth - tagW - 14.0
        case .right: tagX = 14.0
        case .both: tagX = (canvasWidth - tagW) / 2.0
        }
        let tagY = min(max(lineY - tagH / 2.0, 4.0), max(canvasHeight - tagH - 4.0, 4.0))

        let pillRect = CGRect(x: tagX, y: tagY, width: tagW, height: tagH)
        let pillPath = Path(roundedRect: pillRect, cornerRadius: tagH / 2.0)
        context.fill(pillPath, with: .color(badgeColor))

        context.drawLayer { layerCtx in
            layerCtx.translateBy(x: pillRect.midX, y: pillRect.midY)
            layerCtx.rotate(by: .degrees(panelRotation))
            layerCtx.draw(resolved, at: .zero, anchor: .center)
        }
    }
}
