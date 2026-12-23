import SwiftUI

enum DirectionIcon: String, CaseIterable {
    case rocket, airplane, fish, arrow, boat, car, pencil, key, umbrella, leaf

    var label: String {
        switch self {
        case .rocket: "טיל"
        case .airplane: "מטוס"
        case .fish: "דג"
        case .arrow: "חץ"
        case .boat: "סירה"
        case .car: "מכונית"
        case .pencil: "עיפרון"
        case .key: "מפתח"
        case .umbrella: "מטרייה"
        case .leaf: "עלה"
        }
    }

    var asymmetric: Bool {
        switch self {
        case .fish, .boat, .car, .key, .umbrella: true
        case .rocket, .airplane, .arrow, .pencil, .leaf: false
        }
    }
}

struct DirectionPose: Equatable {
    let degrees: Double
    let mirrorX: Bool
}

struct DirectionPuzzle {
    let icon: DirectionIcon
    let color: Color
    let poses: [DirectionPose]
    let oddIndex: Int

    func matches(_ index: Int) -> Bool? {
        poses.indices.contains(index) ? index == oddIndex : nil
    }

    static func deal(level: Level) -> [DirectionPuzzle] {
        let colors = [
            Color(hex: "2B7A78"), Color(hex: "D95D39"), Color(hex: "3E6CB8"),
            Color(hex: "8E54B5"), Color(hex: "3B8C4F"), Color(hex: "C27B1A"),
        ].shuffled()
        let count: Int = switch level {
        case .baby: 3
        case .little: 4
        case .big: 5
        case .teen: 6
        }
        return Array(DirectionIcon.allCases.shuffled().prefix(5)).enumerated().map { idx, icon in
            let baseAngle: Double = switch level {
            case .baby: [0, 180, -45, 135].randomElement()!
            case .little: [-45, 45, 0, 90, 180, 270].randomElement()!
            case .big: [0, 45, 90, 135, 180, 225, 270, 315].randomElement()!
            case .teen: Double(Int.random(in: 0..<8) * 45)
            }
            let basePose = DirectionPose(degrees: baseAngle, mirrorX: false)
            let oddPose: DirectionPose = switch level {
            case .baby:
                DirectionPose(degrees: (baseAngle + 180).truncatingRemainder(dividingBy: 360), mirrorX: false)
            case .little:
                DirectionPose(degrees: (baseAngle + [180.0, 90.0, 270.0].randomElement()!).truncatingRemainder(dividingBy: 360), mirrorX: false)
            case .big:
                if icon.asymmetric && Int.random(in: 0..<3) == 0 {
                    DirectionPose(degrees: baseAngle, mirrorX: true)
                } else {
                    DirectionPose(degrees: (baseAngle + (Bool.random() ? 90 : 270)).truncatingRemainder(dividingBy: 360), mirrorX: false)
                }
            case .teen:
                if icon.asymmetric && Int.random(in: 0..<3) == 0 {
                    DirectionPose(degrees: baseAngle, mirrorX: true)
                } else {
                    DirectionPose(degrees: (baseAngle + (Bool.random() ? 45 : 315)).truncatingRemainder(dividingBy: 360), mirrorX: false)
                }
            }
            let oddIndex = Int.random(in: 0..<count)
            let poses = (0..<count).map { $0 == oddIndex ? oddPose : basePose }
            return DirectionPuzzle(icon: icon, color: colors[idx % colors.count], poses: poses, oddIndex: oddIndex)
        }
    }
}

struct DirectionOddGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [DirectionPuzzle]()

    var body: some View {
        ZStack {
            if puzzles.indices.contains(s.stage) {
                DirectionOddBoard(s: s, puzzle: puzzles[s.stage], total: puzzles.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if puzzles.isEmpty {
                puzzles = DealHistory.dealFresh(key: "DIRECTION_ODD:\(s.level.rawValue)",
                                                signature: { "\($0[0].icon.rawValue):\($0[0].oddIndex)" }) {
                    DirectionPuzzle.deal(level: s.level)
                }
            }
        }
    }
}

private struct DirectionOddBoard: View {
    @ObservedObject var s: GameSession
    let puzzle: DirectionPuzzle
    let total: Int
    @State private var miss: Int?
    @State private var attempt = 0

    var body: some View {
        GeometryReader { geo in
            let count = puzzle.poses.count
            let perRow: Int = switch count {
            case ...3: count
            case 4: geo.size.width >= 560 ? 4 : 2
            case 5: geo.size.width >= 680 ? 5 : 3
            default: geo.size.width >= 780 ? 6 : 3
            }
            let rows = (count + perRow - 1) / perRow
            let tileW = min(175, (geo.size.width - 10 * CGFloat(perRow - 1)) / CGFloat(perRow))
            let tileH = min(tileW + 20, max(76, (geo.size.height - 56 - 10 * CGFloat(rows - 1)) / CGFloat(rows)))
            VStack(spacing: 12) {
                Text(s.solved ? "מצאתם את ה\(puzzle.icon.label) שפונה לכיוון השונה!"
                     : (s.hint ? "עקבו אחרי חץ הכיוון שמתחת לכל \(puzzle.icon.label)"
                        : "הצבע והגודל זהים — חפשו את הפריט שפונה לכיוון שונה"))
                    .font(.headline).foregroundStyle(Color.tealGame)
                    .multilineTextAlignment(.center)
                VStack(spacing: 10) {
                    ForEach(0..<rows, id: \.self) { r in
                        HStack(spacing: 10) {
                            ForEach(0..<perRow, id: \.self) { c in
                                let i = r * perRow + c
                                if i < count {
                                    itemTile(i, width: tileW, height: tileH)
                                }
                            }
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .onAppear {
            s.begin(total: total, question: "איזה פריט פונה לכיוון שונה?",
                    source: "הצבע והגודל זהים — חפשו את הפריט שפונה לכיוון שונה", hint: true)
            s.onNumber = { choose($0) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func choose(_ index: Int) {
        guard !s.solved, let ok = puzzle.matches(index) else { return }
        miss = ok ? nil : index
        attempt += 1
        s.answer(ok)
    }

    private func itemTile(_ i: Int, width: CGFloat, height: CGFloat) -> some View {
        let right = s.solved && i == puzzle.oddIndex
        let wrong = miss == i
        let fill: Color = right ? Color(hex: "CCF1DF") : wrong ? Color(hex: "FFD7CD") : .white
        let edge: Color = wrong ? Color(hex: "B52F1E") : Color.tealGame
        let shape = RoundedRectangle(cornerRadius: 18)
        let pose = puzzle.poses[i]
        return Button { choose(i) } label: {
            ZStack {
                shape.fill(edge).offset(y: 3)
                shape.fill(fill)
                shape.stroke(edge)
                Canvas { ctx, size in
                    let iconScale = min(size.width, size.height) * 0.78
                    let cx = size.width / 2
                    let cy = size.height / 2 + (s.hint && !s.solved ? -size.height * 0.06 : 0)
                    ctx.drawLayer { layer in
                        layer.translateBy(x: cx, y: cy)
                        layer.rotate(by: .degrees(pose.degrees))
                        if pose.mirrorX { layer.scaleBy(x: -1, y: 1) }
                        drawDirectionIcon(in: &layer, icon: puzzle.icon, color: puzzle.color, s: iconScale)
                    }
                    if s.hint && !s.solved {
                        ctx.drawLayer { layer in
                            layer.translateBy(x: cx, y: size.height - 12)
                            layer.rotate(by: .degrees(pose.degrees))
                            if pose.mirrorX { layer.scaleBy(x: -1, y: 1) }
                            var arrow = Path()
                            arrow.move(to: CGPoint(x: -10, y: 0))
                            arrow.addLine(to: CGPoint(x: 10, y: 0))
                            arrow.move(to: CGPoint(x: 4, y: -5))
                            arrow.addLine(to: CGPoint(x: 10, y: 0))
                            arrow.addLine(to: CGPoint(x: 4, y: 5))
                            layer.stroke(arrow, with: .color(Color(hex: "D99A1E")),
                                         style: StrokeStyle(lineWidth: 2.8, lineCap: .round, lineJoin: .round))
                        }
                    }
                }
                .padding(10)
            }
            .overlay(alignment: .topLeading) {
                Text(right ? "✓" : wrong ? "×" : String(i + 1))
                    .font(.caption.bold()).foregroundStyle(Color.ink)
                    .frame(width: 20, height: 20)
                    .background(Color.paper, in: Circle()).padding(4)
            }
        }
        .frame(width: width, height: height)
        .buttonStyle(AnswerStyle()).disabled(s.solved)
        .accessibilityLabel("פריט \(i + 1)")
        .accessibilityIdentifier("direction-item-\(i)")
    }
}

private func drawDirectionIcon(in ctx: inout GraphicsContext, icon: DirectionIcon, color: Color, s: CGFloat) {
    let r = s / 2
    let outline = Color(hex: "1E2D2F")
    let accent = Color(hex: "FFD166")
    let stroke = StrokeStyle(lineWidth: s * 0.038, lineCap: .round, lineJoin: .round)

    switch icon {
    case .rocket:
        var topFin = Path()
        topFin.move(to: CGPoint(x: -r * 0.65, y: -r * 0.28))
        topFin.addLine(to: CGPoint(x: -r * 0.88, y: -r * 0.62))
        topFin.addLine(to: CGPoint(x: -r * 0.25, y: -r * 0.32))
        topFin.closeSubpath()
        var botFin = Path()
        botFin.move(to: CGPoint(x: -r * 0.65, y: r * 0.28))
        botFin.addLine(to: CGPoint(x: -r * 0.88, y: r * 0.62))
        botFin.addLine(to: CGPoint(x: -r * 0.25, y: r * 0.32))
        botFin.closeSubpath()
        ctx.fill(topFin, with: .color(accent))
        ctx.fill(botFin, with: .color(accent))
        var flame = Path()
        flame.move(to: CGPoint(x: -r * 0.68, y: -r * 0.18))
        flame.addLine(to: CGPoint(x: -r * 0.98, y: 0))
        flame.addLine(to: CGPoint(x: -r * 0.68, y: r * 0.18))
        flame.closeSubpath()
        ctx.fill(flame, with: .color(Color(hex: "E76F51")))
        var body = Path()
        body.move(to: CGPoint(x: -r * 0.68, y: -r * 0.30))
        body.addLine(to: CGPoint(x: r * 0.30, y: -r * 0.30))
        body.addQuadCurve(to: CGPoint(x: r * 0.96, y: 0), control: CGPoint(x: r * 0.72, y: -r * 0.22))
        body.addQuadCurve(to: CGPoint(x: r * 0.30, y: r * 0.30), control: CGPoint(x: r * 0.72, y: r * 0.22))
        body.addLine(to: CGPoint(x: -r * 0.68, y: r * 0.30))
        body.closeSubpath()
        ctx.fill(body, with: .color(color))
        ctx.stroke(body, with: .color(outline), style: stroke)
        let win = Path(ellipseIn: CGRect(x: r * 0.02, y: -r * 0.16, width: r * 0.32, height: r * 0.32))
        ctx.fill(win, with: .color(.white))
        ctx.stroke(win, with: .color(outline), style: stroke)
    case .airplane:
        var p = Path()
        p.move(to: CGPoint(x: r * 0.92, y: 0))
        p.addLine(to: CGPoint(x: r * 0.35, y: -r * 0.15))
        p.addLine(to: CGPoint(x: -r * 0.08, y: -r * 0.82))
        p.addLine(to: CGPoint(x: -r * 0.30, y: -r * 0.82))
        p.addLine(to: CGPoint(x: -r * 0.12, y: -r * 0.15))
        p.addLine(to: CGPoint(x: -r * 0.62, y: -r * 0.12))
        p.addLine(to: CGPoint(x: -r * 0.84, y: -r * 0.42))
        p.addLine(to: CGPoint(x: -r * 0.95, y: -r * 0.42))
        p.addLine(to: CGPoint(x: -r * 0.82, y: 0))
        p.addLine(to: CGPoint(x: -r * 0.95, y: r * 0.42))
        p.addLine(to: CGPoint(x: -r * 0.84, y: r * 0.42))
        p.addLine(to: CGPoint(x: -r * 0.62, y: r * 0.12))
        p.addLine(to: CGPoint(x: -r * 0.12, y: r * 0.15))
        p.addLine(to: CGPoint(x: -r * 0.30, y: r * 0.82))
        p.addLine(to: CGPoint(x: -r * 0.08, y: r * 0.82))
        p.addLine(to: CGPoint(x: r * 0.35, y: r * 0.15))
        p.closeSubpath()
        ctx.fill(p, with: .color(color))
        ctx.stroke(p, with: .color(outline), style: stroke)
    case .fish:
        var tail = Path()
        tail.move(to: CGPoint(x: -r * 0.42, y: 0))
        tail.addLine(to: CGPoint(x: -r * 0.92, y: -r * 0.48))
        tail.addLine(to: CGPoint(x: -r * 0.78, y: 0))
        tail.addLine(to: CGPoint(x: -r * 0.92, y: r * 0.48))
        tail.closeSubpath()
        ctx.fill(tail, with: .color(accent))
        ctx.stroke(tail, with: .color(outline), style: stroke)
        var dorsal = Path()
        dorsal.move(to: CGPoint(x: -r * 0.18, y: -r * 0.35))
        dorsal.addLine(to: CGPoint(x: r * 0.15, y: -r * 0.72))
        dorsal.addLine(to: CGPoint(x: r * 0.30, y: -r * 0.34))
        dorsal.closeSubpath()
        ctx.fill(dorsal, with: .color(accent))
        ctx.stroke(dorsal, with: .color(outline), style: stroke)
        let body = Path(ellipseIn: CGRect(x: -r * 0.52, y: -r * 0.42, width: r * 1.44, height: r * 0.84))
        ctx.fill(body, with: .color(color))
        ctx.stroke(body, with: .color(outline), style: stroke)
        ctx.fill(Path(ellipseIn: CGRect(x: r * 0.36, y: -r * 0.22, width: r * 0.24, height: r * 0.24)), with: .color(.white))
        ctx.fill(Path(ellipseIn: CGRect(x: r * 0.45, y: -r * 0.16, width: r * 0.12, height: r * 0.12)), with: .color(outline))
    case .arrow:
        var p = Path()
        p.move(to: CGPoint(x: -r * 0.88, y: -r * 0.24))
        p.addLine(to: CGPoint(x: r * 0.12, y: -r * 0.24))
        p.addLine(to: CGPoint(x: r * 0.12, y: -r * 0.62))
        p.addLine(to: CGPoint(x: r * 0.92, y: 0))
        p.addLine(to: CGPoint(x: r * 0.12, y: r * 0.62))
        p.addLine(to: CGPoint(x: r * 0.12, y: r * 0.24))
        p.addLine(to: CGPoint(x: -r * 0.88, y: r * 0.24))
        p.closeSubpath()
        ctx.fill(p, with: .color(color))
        ctx.stroke(p, with: .color(outline), style: stroke)
    case .boat:
        var mast = Path()
        mast.move(to: CGPoint(x: -r * 0.08, y: r * 0.18))
        mast.addLine(to: CGPoint(x: -r * 0.08, y: -r * 0.78))
        ctx.stroke(mast, with: .color(outline), style: StrokeStyle(lineWidth: s * 0.05, lineCap: .round))
        var sail = Path()
        sail.move(to: CGPoint(x: -r * 0.04, y: -r * 0.74))
        sail.addLine(to: CGPoint(x: r * 0.70, y: r * 0.08))
        sail.addLine(to: CGPoint(x: -r * 0.04, y: r * 0.08))
        sail.closeSubpath()
        ctx.fill(sail, with: .color(accent))
        ctx.stroke(sail, with: .color(outline), style: stroke)
        var hull = Path()
        hull.move(to: CGPoint(x: -r * 0.84, y: r * 0.18))
        hull.addLine(to: CGPoint(x: r * 0.86, y: r * 0.18))
        hull.addLine(to: CGPoint(x: r * 0.58, y: r * 0.64))
        hull.addLine(to: CGPoint(x: -r * 0.64, y: r * 0.64))
        hull.closeSubpath()
        ctx.fill(hull, with: .color(color))
        ctx.stroke(hull, with: .color(outline), style: stroke)
    case .car:
        var cabin = Path()
        cabin.move(to: CGPoint(x: -r * 0.64, y: 0))
        cabin.addLine(to: CGPoint(x: -r * 0.44, y: -r * 0.46))
        cabin.addLine(to: CGPoint(x: r * 0.18, y: -r * 0.46))
        cabin.addLine(to: CGPoint(x: r * 0.44, y: 0))
        cabin.closeSubpath()
        ctx.fill(cabin, with: .color(color))
        ctx.stroke(cabin, with: .color(outline), style: stroke)
        let lower = Path(roundedRect: CGRect(x: -r * 0.86, y: -r * 0.04, width: r * 1.72, height: r * 0.46), cornerRadius: r * 0.16)
        ctx.fill(lower, with: .color(color))
        ctx.stroke(lower, with: .color(outline), style: stroke)
        ctx.fill(Path(ellipseIn: CGRect(x: r * 0.65, y: r * 0.03, width: r * 0.22, height: r * 0.22)), with: .color(accent))
        for wx in [-r * 0.46, r * 0.46] {
            ctx.fill(Path(ellipseIn: CGRect(x: wx - r * 0.22, y: r * 0.22, width: r * 0.44, height: r * 0.44)), with: .color(outline))
            ctx.fill(Path(ellipseIn: CGRect(x: wx - r * 0.09, y: r * 0.35, width: r * 0.18, height: r * 0.18)), with: .color(.white))
        }
    case .pencil:
        let eraser = Path(roundedRect: CGRect(x: -r * 0.88, y: -r * 0.24, width: r * 0.28, height: r * 0.48), cornerRadius: r * 0.08)
        ctx.fill(eraser, with: .color(Color(hex: "F28482")))
        let shaft = Path(CGRect(x: -r * 0.62, y: -r * 0.24, width: r * 1.06, height: r * 0.48))
        ctx.fill(shaft, with: .color(color))
        ctx.stroke(shaft, with: .color(outline), style: stroke)
        var tip = Path()
        tip.move(to: CGPoint(x: r * 0.44, y: -r * 0.24))
        tip.addLine(to: CGPoint(x: r * 0.94, y: 0))
        tip.addLine(to: CGPoint(x: r * 0.44, y: r * 0.24))
        tip.closeSubpath()
        ctx.fill(tip, with: .color(Color(hex: "F6D5A7")))
        ctx.stroke(tip, with: .color(outline), style: stroke)
        var lead = Path()
        lead.move(to: CGPoint(x: r * 0.72, y: -r * 0.10))
        lead.addLine(to: CGPoint(x: r * 0.94, y: 0))
        lead.addLine(to: CGPoint(x: r * 0.72, y: r * 0.10))
        lead.closeSubpath()
        ctx.fill(lead, with: .color(outline))
    case .key:
        let bow = Path(ellipseIn: CGRect(x: -r * 0.86, y: -r * 0.36, width: r * 0.72, height: r * 0.72))
        ctx.fill(bow, with: .color(color))
        ctx.stroke(bow, with: .color(outline), style: stroke)
        let hole = Path(ellipseIn: CGRect(x: -r * 0.64, y: -r * 0.14, width: r * 0.28, height: r * 0.28))
        ctx.fill(hole, with: .color(.white))
        ctx.stroke(hole, with: .color(outline), style: stroke)
        var shaft = Path()
        shaft.move(to: CGPoint(x: -r * 0.14, y: -r * 0.11))
        shaft.addLine(to: CGPoint(x: r * 0.88, y: -r * 0.11))
        shaft.addLine(to: CGPoint(x: r * 0.88, y: r * 0.11))
        shaft.addLine(to: CGPoint(x: r * 0.72, y: r * 0.11))
        shaft.addLine(to: CGPoint(x: r * 0.72, y: r * 0.42))
        shaft.addLine(to: CGPoint(x: r * 0.52, y: r * 0.42))
        shaft.addLine(to: CGPoint(x: r * 0.52, y: r * 0.11))
        shaft.addLine(to: CGPoint(x: r * 0.34, y: r * 0.11))
        shaft.addLine(to: CGPoint(x: r * 0.34, y: r * 0.34))
        shaft.addLine(to: CGPoint(x: r * 0.16, y: r * 0.34))
        shaft.addLine(to: CGPoint(x: r * 0.16, y: r * 0.11))
        shaft.addLine(to: CGPoint(x: -r * 0.14, y: r * 0.11))
        shaft.closeSubpath()
        ctx.fill(shaft, with: .color(color))
        ctx.stroke(shaft, with: .color(outline), style: stroke)
    case .umbrella:
        var canopy = Path()
        canopy.move(to: CGPoint(x: r * 0.12, y: -r * 0.76))
        canopy.addQuadCurve(to: CGPoint(x: r * 0.92, y: 0), control: CGPoint(x: r * 0.92, y: -r * 0.56))
        canopy.addQuadCurve(to: CGPoint(x: r * 0.12, y: r * 0.76), control: CGPoint(x: r * 0.92, y: r * 0.56))
        canopy.closeSubpath()
        ctx.fill(canopy, with: .color(color))
        ctx.stroke(canopy, with: .color(outline), style: stroke)
        var handle = Path()
        handle.move(to: CGPoint(x: r * 0.12, y: 0))
        handle.addLine(to: CGPoint(x: -r * 0.68, y: 0))
        handle.addArc(center: CGPoint(x: -r * 0.72, y: r * 0.19), radius: r * 0.18,
                      startAngle: .degrees(270), endAngle: .degrees(90), clockwise: true)
        ctx.stroke(handle, with: .color(outline), style: StrokeStyle(lineWidth: s * 0.06, lineCap: .round))
    case .leaf:
        var leaf = Path()
        leaf.move(to: CGPoint(x: -r * 0.68, y: 0))
        leaf.addQuadCurve(to: CGPoint(x: r * 0.90, y: 0), control: CGPoint(x: -r * 0.10, y: -r * 0.72))
        leaf.addQuadCurve(to: CGPoint(x: -r * 0.68, y: 0), control: CGPoint(x: -r * 0.10, y: r * 0.72))
        leaf.closeSubpath()
        ctx.fill(leaf, with: .color(color))
        ctx.stroke(leaf, with: .color(outline), style: stroke)
        var veins = Path()
        veins.move(to: CGPoint(x: -r * 0.92, y: 0))
        veins.addLine(to: CGPoint(x: r * 0.64, y: 0))
        veins.move(to: CGPoint(x: -r * 0.15, y: 0))
        veins.addLine(to: CGPoint(x: r * 0.15, y: -r * 0.26))
        veins.move(to: CGPoint(x: -r * 0.15, y: 0))
        veins.addLine(to: CGPoint(x: r * 0.15, y: r * 0.26))
        ctx.stroke(veins, with: .color(outline), style: StrokeStyle(lineWidth: s * 0.04, lineCap: .round))
    }
}
