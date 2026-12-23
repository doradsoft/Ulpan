import SwiftUI

/// Every picture has one clear front. Upright ones only face left or right, so a car never drives on its roof.
enum DirectionIcon: String, CaseIterable {
    case rocket, airplane, arrow, pencil, key, fish, boat, car

    var label: String {
        switch self {
        case .rocket: "טיל"
        case .airplane: "מטוס"
        case .arrow: "חץ"
        case .pencil: "עיפרון"
        case .key: "מפתח"
        case .fish: "דג"
        case .boat: "סירה"
        case .car: "מכונית"
        }
    }

    var upright: Bool {
        switch self {
        case .fish, .boat, .car: true
        case .rocket, .airplane, .arrow, .pencil, .key: false
        }
    }
}

/// One line of the worksheet. Headings are clockwise degrees from facing right.
struct DirectionRow {
    let icon: DirectionIcon
    let color: Color
    let headings: [Int]
    let oddIndex: Int
}

/// Rows on a sheet, pictures in a row, base headings and the turns that make one picture odd.
struct DirectionPlan {
    let rows, columns, step: Int
    let turns: [Int]
    let upright: Bool

    static func plan(for level: Level) -> DirectionPlan {
        switch level {
        case .baby: DirectionPlan(rows: 3, columns: 3, step: 90, turns: [180], upright: true)
        case .little: DirectionPlan(rows: 3, columns: 4, step: 45, turns: [90, 180, 270], upright: true)
        case .big: DirectionPlan(rows: 4, columns: 5, step: 45, turns: [45, 315], upright: false)
        case .teen: DirectionPlan(rows: 5, columns: 6, step: 15, turns: [30, 330], upright: false)
        }
    }
}

struct DirectionSheet {
    let rows: [DirectionRow]

    var signature: String { rows.map { "\($0.icon.rawValue):\($0.headings)" }.joined(separator: "|") }

    static func deal(level: Level) -> [DirectionSheet] {
        let plan = DirectionPlan.plan(for: level)
        return (0..<3).map { _ in
            let colors = ["2B7A78", "D95D39", "3E6CB8", "8E54B5", "3B8C4F", "C27B1A"].shuffled()
            let icons = DirectionIcon.allCases.filter { plan.upright || !$0.upright }.shuffled().prefix(plan.rows)
            return DirectionSheet(rows: icons.enumerated().map { row, icon in
                let base = icon.upright ? Int.random(in: 0..<2) * 180 : Int.random(in: 0..<(360 / plan.step)) * plan.step
                let turn = icon.upright ? 180 : plan.turns.randomElement()!
                let odd = Int.random(in: 0..<plan.columns)
                let headings = (0..<plan.columns).map { $0 == odd ? (base + turn) % 360 : base }
                return DirectionRow(icon: icon, color: Color(hex: colors[row]), headings: headings, oddIndex: odd)
            })
        }
    }
}

struct DirectionOddGame: View {
    @ObservedObject var s: GameSession
    @State private var sheets = [DirectionSheet]()

    var body: some View {
        ZStack {
            if sheets.indices.contains(s.stage) {
                DirectionOddBoard(s: s, sheet: sheets[s.stage], total: sheets.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if sheets.isEmpty {
                sheets = DealHistory.dealFresh(key: "DIRECTION_ODD:\(s.level.rawValue)",
                                               signature: { $0[0].signature }) {
                    DirectionSheet.deal(level: s.level)
                }
            }
        }
    }
}

private struct DirectionOddBoard: View {
    private struct Spot: Equatable { let row, index: Int }

    @ObservedObject var s: GameSession
    let sheet: DirectionSheet
    let total: Int
    @State private var found = Set<Int>()
    @State private var miss: Spot?
    @State private var attempt = 0

    /// The first line still to be marked. Number keys and the hint work on this line.
    private var activeRow: Int? { sheet.rows.indices.first { !found.contains($0) } }

    var body: some View {
        GeometryReader { geo in
            let columns = sheet.rows[0].headings.count
            let line = min(geo.size.height / CGFloat(sheet.rows.count), 132)
            let width = min(geo.size.width, line * 1.35 * CGFloat(columns))
            VStack(spacing: 0) {
                ForEach(sheet.rows.indices, id: \.self) { r in
                    HStack(spacing: 0) {
                        ForEach(sheet.rows[r].headings.indices, id: \.self) { i in
                            picture(r, i).frame(width: width / CGFloat(columns), height: line)
                        }
                    }
                    .overlay(alignment: .top) {
                        if r > 0 { Color(hex: "D6E4E1").frame(height: 1).padding(.horizontal, 14) }
                    }
                }
            }
            .background(.white, in: RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "B5D3CF"), lineWidth: 1.5))
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .onAppear {
            s.begin(total: total, question: "איזה פריט פונה לכיוון שונה?",
                    source: "הקיפו בעיגול פריט אחד בכל שורה", hint: true)
            s.onNumber = { index in
                if let row = activeRow { mark(row, index) }
            }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func mark(_ r: Int, _ i: Int) {
        guard !s.solved, !found.contains(r), sheet.rows[r].headings.indices.contains(i) else { return }
        s.dismissHint()
        attempt += 1
        guard i == sheet.rows[r].oddIndex else {
            miss = Spot(row: r, index: i)
            s.answer(false)
            return
        }
        miss = nil
        withAnimation(.easeOut(duration: 0.42)) { _ = found.insert(r) }
        if found.count == sheet.rows.count { s.answer(true) }
    }

    private func picture(_ r: Int, _ i: Int) -> some View {
        let row = sheet.rows[r]
        let done = s.solved || found.contains(r)
        let circled = done && i == row.oddIndex
        let pen = StrokeStyle(lineWidth: 3.5, lineCap: .round)
        return Button { mark(r, i) } label: {
            GeometryReader { geo in
                let room = min(geo.size.width, geo.size.height)
                ZStack {
                    Canvas { ctx, size in
                        ctx.translateBy(x: size.width / 2, y: size.height / 2)
                        // Turn an upright picture around instead of rolling it onto its back.
                        if row.icon.upright && row.headings[i] == 180 { ctx.scaleBy(x: -1, y: 1) }
                        else { ctx.rotate(by: .degrees(Double(row.headings[i]))) }
                        drawDirectionIcon(in: &ctx, icon: row.icon, color: row.color, s: room * 0.66)
                        if s.hint && !s.solved && r == activeRow {
                            let reach = room * 0.46, head = reach * 0.3
                            var arrow = Path()
                            arrow.move(to: CGPoint(x: -reach, y: 0))
                            arrow.addLine(to: CGPoint(x: reach, y: 0))
                            arrow.move(to: CGPoint(x: reach - head, y: -head))
                            arrow.addLine(to: CGPoint(x: reach, y: 0))
                            arrow.addLine(to: CGPoint(x: reach - head, y: head))
                            ctx.stroke(arrow, with: .color(Color(hex: "D99A1E")),
                                       style: StrokeStyle(lineWidth: 3, lineCap: .round, lineJoin: .round))
                        }
                    }
                    Ellipse().trim(from: 0, to: circled ? 1 : 0).stroke(Color(hex: "1E9E6A"), style: pen)
                        .frame(width: room * 0.94, height: room * 0.9).rotationEffect(.degrees(-84))
                    if miss == Spot(row: r, index: i) {
                        Path { p in
                            p.move(to: .zero)
                            p.addLine(to: CGPoint(x: room * 0.6, y: room * 0.6))
                            p.move(to: CGPoint(x: room * 0.6, y: 0))
                            p.addLine(to: CGPoint(x: 0, y: room * 0.6))
                        }
                        .stroke(Color(hex: "B52F1E"), style: pen).frame(width: room * 0.6, height: room * 0.6)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain).allowsHitTesting(!done)
        .accessibilityLabel("\(row.icon.label), שורה \(r + 1), פריט \(i + 1)")
        .accessibilityAddTraits(circled ? .isSelected : [])
        .accessibilityIdentifier("direction-item-\(r)-\(i)")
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
    }
}
