import SwiftUI

/// Pure state & angle math for the reusable RTL/LTR FlipBook page-turn component (#116).
struct FlipBookModel {
    let pageCount: Int
    let currentPage: Int
    let rtl: Bool

    init(pageCount: Int, currentPage: Int = 0, rtl: Bool = true) {
        self.pageCount = max(1, pageCount)
        self.currentPage = min(max(0, currentPage), max(0, pageCount - 1))
        self.rtl = rtl
    }

    var canGoNext: Bool { currentPage < pageCount - 1 }
    var canGoPrev: Bool { currentPage > 0 }

    func next() -> FlipBookModel {
        canGoNext ? FlipBookModel(pageCount: pageCount, currentPage: currentPage + 1, rtl: rtl) : self
    }

    func prev() -> FlipBookModel {
        canGoPrev ? FlipBookModel(pageCount: pageCount, currentPage: currentPage - 1, rtl: rtl) : self
    }

    func turnAngle(progress: Double, forward: Bool) -> Double {
        let p = min(1, max(0, progress))
        let sign: Double = rtl ? 1 : -1
        return forward ? sign * p * 180 : sign * (1 - p) * 180
    }

    func foldShadowAlpha(progress: Double) -> Double {
        sin(min(1, max(0, progress)) * .pi) * 0.34
    }
}

/// Reusable 3D page-turning book/calendar component for iOS SwiftUI (#116).
struct FlipBook<PageContent: View>: View {
    let pageCount: Int
    @Binding var currentPage: Int
    var rtl: Bool = true
    var canFlip: Bool = true
    var pageLabel: (Int) -> String
    @ViewBuilder let pageContent: (Int) -> PageContent

    @State private var turningTo: Int?
    @State private var turningForward = true
    @State private var progress: Double = 0

    var body: some View {
        let model = FlipBookModel(pageCount: pageCount, currentPage: currentPage, rtl: rtl)
        VStack(spacing: 8) {
            GeometryReader { geo in
                let underPage = turningTo ?? model.currentPage
                let activeFlip = turningTo != nil
                let angle = model.turnAngle(progress: progress, forward: turningForward)
                let showBack = abs(angle) > 90
                ZStack {
                    pageContent(activeFlip && turningForward ? underPage : model.currentPage)
                    // Subtle spine gradient
                    HStack {
                        if rtl { Spacer() }
                        LinearGradient(colors: rtl ? [.clear, Color(hex: "5B4636").opacity(0.16)]
                                                   : [Color(hex: "5B4636").opacity(0.16), .clear],
                                       startPoint: .leading, endPoint: .trailing)
                            .frame(width: 12)
                        if !rtl { Spacer() }
                    }.allowsHitTesting(false)

                    if activeFlip {
                        let leafPage = turningForward ? model.currentPage : underPage
                        ZStack {
                            if showBack {
                                Color(hex: "F6EFE0")
                            } else {
                                pageContent(leafPage)
                            }
                            Color.black.opacity(model.foldShadowAlpha(progress: progress))
                        }
                        .rotation3DEffect(.degrees(angle), axis: (x: 0, y: 1, z: 0),
                                          anchor: rtl ? .trailing : .leading, perspective: 0.45)
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 20))
                .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "CBB894"), lineWidth: 1.5))
                .gesture(DragGesture(minimumDistance: 12)
                    .onChanged { value in
                        guard canFlip && pageCount > 1 else { return }
                        let dx = value.translation.width
                        let forward = rtl ? dx > 0 : dx < 0
                        let candidate = forward ? model.currentPage + 1 : model.currentPage - 1
                        guard (0..<pageCount).contains(candidate) else { return }
                        turningTo = candidate
                        turningForward = forward
                        progress = min(1, abs(dx) / max(1, geo.size.width * 0.65))
                    }
                    .onEnded { _ in
                        guard let target = turningTo else { return }
                        if progress >= 0.28 {
                            withAnimation(.easeInOut(duration: 0.22)) { progress = 1 }
                            DispatchQueue.main.asyncAfter(deadline: .now() + 0.22) {
                                currentPage = target
                                turningTo = nil
                                progress = 0
                            }
                        } else {
                            withAnimation(.easeOut(duration: 0.18)) { progress = 0 }
                            DispatchQueue.main.asyncAfter(deadline: .now() + 0.18) {
                                turningTo = nil
                            }
                        }
                    })
            }
            if canFlip && pageCount > 1 {
                HStack(spacing: 10) {
                    flipButton("הקודם ◀", enabled: model.canGoPrev && turningTo == nil, id: "flip-prev") {
                        animateFlip(to: model.currentPage - 1, forward: false)
                    }
                    Text(pageLabel(model.currentPage))
                        .font(.perek(.headline, .bold)).foregroundStyle(Color.ink)
                        .accessibilityIdentifier("flip-page-label")
                    flipButton("▶ הבא", enabled: model.canGoNext && turningTo == nil, id: "flip-next") {
                        animateFlip(to: model.currentPage + 1, forward: true)
                    }
                }
            }
        }
        .accessibilityIdentifier("flip-book")
    }

    private func animateFlip(to target: Int, forward: Bool) {
        guard canFlip, (0..<pageCount).contains(target), target != currentPage else { return }
        turningTo = target
        turningForward = forward
        progress = 0
        withAnimation(.easeInOut(duration: 0.34)) { progress = 1 }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.34) {
            currentPage = target
            turningTo = nil
            progress = 0
        }
    }

    private func flipButton(_ title: String, enabled: Bool, id: String, action: @escaping () -> Void) -> some View {
        let shape = RoundedRectangle(cornerRadius: 12)
        return Button(action: action) {
            ZStack {
                shape.fill(enabled ? Color.tealGame : Color(hex: "B5B0A6")).offset(y: 2)
                shape.fill(enabled ? .white : Color(hex: "EDE8DF"))
                shape.stroke(enabled ? Color.tealGame : Color(hex: "B5B0A6"))
                Text(title).font(.perek(.subheadline, .bold))
                    .foregroundStyle(enabled ? Color.ink : Color(hex: "8C867B"))
            }
        }
        .frame(width: 102, height: 38)
        .buttonStyle(.plain).disabled(!enabled)
        .accessibilityIdentifier(id)
    }
}
