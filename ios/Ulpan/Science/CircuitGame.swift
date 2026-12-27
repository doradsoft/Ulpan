import SwiftUI

struct CircuitGame: View {
    @ObservedObject var s: GameSession
    @State private var boards: [Circuit] = []

    var body: some View {
        VStack(spacing: 0) {
            if boards.indices.contains(s.stage) {
                CircuitPlay(s: s, board: boards[s.stage]).id(s.stage)
            }
        }
        .frame(maxWidth: 820, maxHeight: .infinity)
        .task(id: s.stage) {
            if boards.isEmpty {
                boards = DealHistory.dealFresh(key: "CIRCUIT:\(s.level.rawValue)", signature: { deal in
                    let b = deal[0]
                    return "\(b.parts.map(\.rawValue).joined(separator: ",")):\(b.positiveLeft):\(b.vertical):\(b.flipLayout)"
                }) {
                    Circuit.deal(s.level)
                }
            }
            s.begin(total: boards.count, question: boards[s.stage].question,
                    source: "הדמיה במתח נמוך · הנורה מאירה כשיש מסלול סגור", hint: true)
        }
    }
}

private let night = Color(hex: "113345")
private let brass = Color(hex: "FFD171")
private let suggestion = Color(hex: "96FBB4")
private let insulation = [
    Color(hex: "FF706B"), Color(hex: "72D8FF"), Color(hex: "CC9CFF"),
    brass, Color(hex: "7CE69B"), Color(hex: "FFA45B")
]

private struct CircuitLayout {
    let width, height, pad, half: CGFloat
    let vertical: Bool
    let centers, pins: [CGPoint]
    var artWidth: CGFloat { vertical ? width * 0.25 : 2 * half - pad }
    var artHeight: CGFloat { vertical ? 2 * half - pad : height * 0.283 }
    var unit: CGFloat {
        vertical ? min(artHeight / 192, artWidth / 150) : min(artWidth / 192, artHeight / 150)
    }

    init(size: CGSize, board: Circuit) {
        let count = board.parts.count
        let w = size.width, h = size.height
        let vert = board.vertical
        let flip = board.flipLayout
        vertical = vert
        width = w
        height = h
        pad = min(60, w * 0.16, h * 0.26)
        let radius = vert
            ? h * (count == 2 ? 0.27 : 0.175)
            : w * (count == 2 ? 0.28 : 0.16)
        half = radius
        let points: [CGPoint] = (0..<count).map { i in
            if vert {
                if count == 2 {
                    let x: CGFloat = (i == 0) != flip ? 0.27 : 0.73
                    return CGPoint(x: x * w, y: 0.50 * h)
                }
                if count == 3 {
                    let solo = i == 0
                    let x: CGFloat = solo ? (flip ? 0.74 : 0.26) : (flip ? 0.28 : 0.72)
                    let y: CGFloat = solo ? 0.50 : (i == 1 ? 0.28 : 0.72)
                    return CGPoint(x: x * w, y: y * h)
                }
                let leftCol = (i < 2) != flip
                let topRow = i % 2 == 0
                return CGPoint(x: (leftCol ? 0.27 : 0.73) * w, y: (topRow ? 0.28 : 0.72) * h)
            } else {
                if count == 2 {
                    return CGPoint(x: 0.5 * w, y: h * ((i == 0) != flip ? 0.29 : 0.71))
                }
                if count == 3 {
                    let solo = i == 0
                    let top = solo != flip
                    let x: CGFloat = solo ? 0.5 : (i == 1 ? 0.25 : 0.75)
                    return CGPoint(x: x * w, y: h * (top ? 0.29 : 0.71))
                }
                let top = i < 2
                let leftCol = ((count - i).isMultiple(of: 2)) != flip
                return CGPoint(x: (leftCol ? 0.25 : 0.75) * w, y: h * (top ? 0.29 : 0.71))
            }
        }
        centers = points
        pins = points.flatMap { p in
            if vert {
                return [CGPoint(x: p.x, y: p.y - radius), CGPoint(x: p.x, y: p.y + radius)]
            }
            return [CGPoint(x: p.x - radius, y: p.y), CGPoint(x: p.x + radius, y: p.y)]
        }
    }

    func hit(_ point: CGPoint) -> Int? {
        func distance(_ i: Int) -> CGFloat { hypot(pins[i].x - point.x, pins[i].y - point.y) }
        guard let i = pins.indices.min(by: { distance($0) < distance($1) }),
              distance(i) < pad * 0.66 else { return nil }
        return i
    }
}

private struct CircuitPlay: View {
    @ObservedObject var s: GameSession
    let board: Circuit
    @State private var state: Wiring
    @State private var chosen: Int?
    @GestureState private var drag: DragGesture.Value? = nil

    init(s: GameSession, board: Circuit) {
        self.s = s
        self.board = board
        _state = State(initialValue: board.start)
    }

    private var complete: Bool { state.leads.count == board.parts.count }
    private var instruction: String {
        if s.solved { return "המעגל סגור!" }
        if complete { return "לחצו על המתג כדי לסגור את המעגל" }
        if chosen != nil || drag != nil { return "בחרו את הקצה השני של החוט" }
        return "גררו חוט בין שתי נקודות או לחצו עליהן"
    }

    private func update(_ next: Wiring?) {
        guard !s.solved else { return }
        chosen = nil
        s.dismissHint()
        guard let next else { s.answer(false); return }
        state = next
        if board.lit(next) { s.answer(true) }
    }

    private func tap(_ pin: Int) {
        if chosen == pin { chosen = nil }
        else if let chosen { update(board.connect(state, chosen, pin)) }
        else if state.at(pin) != nil { update(state.unplug(pin)) }
        else { chosen = pin }
    }

    var body: some View {
        VStack(spacing: 0) {
            GeometryReader { proxy in
                let layout = CircuitLayout(size: proxy.size, board: board)
                let dragging = drag.flatMap { layout.hit($0.startLocation) }
                let active = dragging ?? chosen
                let hint = s.hint ? board.suggest(state, selected: active) : nil
                ZStack(alignment: .topLeading) {
                    CircuitSurface(layout: layout, board: board, state: state, chosen: active, hint: hint,
                                   switchHint: s.hint && complete && !state.closed, finger: drag?.location)
                    ForEach(board.parts.indices, id: \.self) { i in component(i, layout) }
                    ForEach(board.terminals, id: \.self) { i in terminal(i, layout) }
                }
                .frame(width: proxy.size.width, height: proxy.size.height)
                .coordinateSpace(name: "circuit")
                .background(LinearGradient(colors: [Color(hex: "22626D"), night], startPoint: .top, endPoint: .bottom))
                .clipShape(RoundedRectangle(cornerRadius: 24))
                .overlay(RoundedRectangle(cornerRadius: 24).stroke(night, lineWidth: 2))
                .disabled(s.solved)
            }.environment(\.layoutDirection, .leftToRight)
            HStack(spacing: 5) {
                Text("\(state.leads.count) מתוך \(board.parts.count)")
                    .foregroundStyle(Color.tealGame).padding(6)
                    .background(Color(hex: "D9F1E8"), in: Capsule())
                    .accessibilityIdentifier("circuit-count")
                Text(instruction).frame(maxWidth: .infinity)
            }
            .font(.perek(.headline)).foregroundStyle(Color.ink).lineLimit(1).minimumScaleFactor(0.55)
            .frame(height: 39)
        }
    }

    @ViewBuilder private func component(_ i: Int, _ layout: CircuitLayout) -> some View {
        let part = board.parts[i]
        let at = layout.centers[i]
        let label = part == .lever ? (state.closed ? "מתג סגור" : "מתג פתוח") : part.rawValue
        let asset = switch part {
        case .cell: "circuit_cell"
        case .bulb: s.solved ? "circuit_lit" : "circuit_lamp"
        case .lever: state.closed ? "circuit_closed" : "circuit_open"
        }
        let labelX = layout.vertical
            ? (at.x < layout.width / 2 ? at.x - layout.artWidth * 0.62 : at.x + layout.artWidth * 0.62)
            : at.x
        let labelY = layout.vertical ? at.y : layout.height * (at.y < layout.height / 2 ? 0.087 : 0.913)
        Text(label).font(.perek(.headline)).foregroundStyle(part == .lever ? brass : Color.white)
            .minimumScaleFactor(0.5).lineLimit(1)
            .frame(width: layout.vertical ? layout.width * 0.20 : layout.width * 0.42, height: layout.height * 0.13)
            .position(x: min(max(labelX, layout.width * 0.11), layout.width * 0.89), y: labelY)
            .accessibilityHidden(true)
        let mirrorX: CGFloat = (part == .cell && !board.positiveLeft) || (part == .lever && board.flipSwitch) ? -1 : 1
        Button {
            if part == .lever {
                var next = state
                next.closed.toggle()
                update(next)
            } else { s.say(part.rawValue) }
        } label: {
            Art(asset)
                .scaleEffect(x: mirrorX, y: 1)
                .frame(width: layout.vertical ? layout.artHeight : layout.artWidth,
                       height: layout.vertical ? layout.artWidth : layout.artHeight)
                .rotationEffect(.degrees(layout.vertical ? 90 : 0))
                .frame(width: layout.artWidth, height: layout.artHeight)
                .contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle { s.reader.preview(label) }).accessibilityLabel(label)
        .accessibilityIdentifier(part == .lever ? "circuit-switch" : "circuit-part-\(i)")
        .position(at)
    }

    private func terminal(_ i: Int, _ layout: CircuitLayout) -> some View {
        let used = state.at(i) != nil
        return Button { tap(i) } label: {
            Color.clear.frame(width: layout.pad, height: layout.pad).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(DragGesture(minimumDistance: 8, coordinateSpace: .named("circuit"))
            .updating($drag) { value, movement, _ in if !used { movement = value } }
            .onEnded { value in
                guard !used else { return }
                chosen = nil
                if let b = layout.hit(value.location), b != i { update(board.connect(state, i, b)) }
            })))
        .accessibilityIdentifier("circuit-pin-\(i)")
        .accessibilityLabel(board.name(i)).accessibilityValue(used ? "מחובר" : "פנוי")
        .accessibilityAddTraits(chosen == i ? .isSelected : [])
        .position(layout.pins[i])
    }
}

private struct CircuitSurface: View {
    let layout: CircuitLayout
    let board: Circuit
    let state: Wiring
    let chosen: Int?
    let hint: CircuitLead?
    let switchHint: Bool
    let finger: CGPoint?

    var body: some View {
        Canvas { context, size in
            func disc(_ at: CGPoint, _ r: CGFloat, _ color: Color) {
                let rect = CGRect(x: at.x - r, y: at.y - r, width: 2 * r, height: 2 * r)
                context.fill(Path(ellipseIn: rect), with: .color(color))
            }
            func wire(_ from: CGPoint, _ to: CGPoint, _ color: Color, dashed: Bool = false) {
                var path = Path()
                path.move(to: from)
                if layout.vertical {
                    let x = size.width / 2
                    path.addCurve(to: to, control1: CGPoint(x: x, y: from.y), control2: CGPoint(x: x, y: to.y))
                } else {
                    let y = size.height / 2
                    path.addCurve(to: to, control1: CGPoint(x: from.x, y: y), control2: CGPoint(x: to.x, y: y))
                }
                let pattern: [CGFloat] = dashed ? [12, 17] : []
                context.stroke(path, with: .color(night), style: StrokeStyle(lineWidth: 11, lineCap: .round, dash: pattern))
                context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: 7, lineCap: .round, dash: pattern))
            }
            for x in stride(from: CGFloat(22), to: size.width, by: 22) {
                for y in stride(from: CGFloat(22), to: size.height, by: 22) {
                    disc(CGPoint(x: x, y: y), 1.5, Color.white.opacity(0.14))
                }
            }
            for (i, center) in layout.centers.enumerated() {
                let part = board.parts[i]
                if (board.lit(state) && part == .bulb) || (switchHint && part == .lever) {
                    let radius = min(layout.half * 1.35, min(size.width, size.height) * 0.27)
                    let gradient = Gradient(colors: [brass, .clear])
                    context.fill(Path(CGRect(origin: .zero, size: size)), with:
                        .radialGradient(gradient, center: center, startRadius: 0, endRadius: radius))
                }
                for index in [i * 2, i * 2 + 1] {
                    let sign: CGFloat = index.isMultiple(of: 2) ? -1 : 1
                    var path = Path()
                    path.move(to: layout.pins[index])
                    if layout.vertical {
                        let dy = sign * layout.unit
                        if part == .bulb {
                            let x = center.x - 46 * layout.unit
                            path.addLine(to: CGPoint(x: x, y: center.y + 66 * dy))
                            path.addLine(to: CGPoint(x: x, y: center.y + 21 * dy))
                        } else {
                            let offset: CGFloat = part == .cell ? 72 : 52
                            path.addLine(to: CGPoint(x: center.x, y: center.y + offset * dy))
                        }
                    } else {
                        let dx = sign * layout.unit
                        if part == .bulb {
                            let y = center.y + 46 * layout.unit
                            path.addLine(to: CGPoint(x: center.x + 66 * dx, y: y))
                            path.addLine(to: CGPoint(x: center.x + 21 * dx, y: y))
                        } else {
                            let offset: CGFloat = part == .cell ? 72 : 52
                            path.addLine(to: CGPoint(x: center.x + offset * dx, y: center.y))
                        }
                    }
                    context.stroke(path, with: .color(brass), style: StrokeStyle(lineWidth: 4, lineJoin: .round))
                }
            }
            for (i, link) in state.leads.enumerated() {
                let color = insulation[board.wireColors[i % board.wireColors.count] % insulation.count]
                wire(layout.pins[link.a], layout.pins[link.b], color)
            }
            if let hint { wire(layout.pins[hint.a], layout.pins[hint.b], suggestion, dashed: true) }
            if let finger, let chosen { wire(layout.pins[chosen], finger, .white) }
            for (i, pin) in layout.pins.enumerated() {
                let r = layout.pad * 0.30
                if i == chosen || hint?.other(i) != nil {
                    disc(pin, r * 1.45, i == chosen ? .white : suggestion)
                }
                disc(pin, r * 1.16, night)
                disc(pin, r, brass)
                disc(pin, r * 0.66, night)
                if let index = state.leads.firstIndex(where: { $0.other(i) != nil }) {
                    let color = insulation[board.wireColors[index % board.wireColors.count] % insulation.count]
                    disc(pin, r * 0.52, color)
                }
                disc(CGPoint(x: pin.x - r * 0.3, y: pin.y - r * 0.74), r * 0.11, .white)
            }
        }.accessibilityHidden(true)
    }
}
