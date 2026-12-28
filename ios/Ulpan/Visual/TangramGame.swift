import SwiftUI

/// Points in the shared file are in physical, y-down lattice coordinates.
struct TangramPoint: Hashable, Decodable {
    let x, y: Int

    init(_ x: Int, _ y: Int) { self.x = x; self.y = y }

    init(from decoder: Decoder) throws {
        var row = try decoder.unkeyedContainer()
        x = try row.decode(Int.self)
        y = try row.decode(Int.self)
    }

    func shifted(_ dx: Int, _ dy: Int) -> Self { Self(x + dx, y + dy) }
}

struct TangramPose: Equatable, Decodable {
    let x, y, k: Int

    init(_ x: Int, _ y: Int, _ k: Int) { self.x = x; self.y = y; self.k = k }

    init(from decoder: Decoder) throws {
        var row = try decoder.unkeyedContainer()
        x = try row.decode(Int.self)
        y = try row.decode(Int.self)
        k = try row.decode(Int.self)
    }
}

struct TangramPack: Decodable {
    struct Target: Decodable {
        let name: String
        let outline: [TangramPoint]
        let solution: [TangramPose]

        var reading: Reading {
            if name == "ריבוע נטוי" { return Reading("רי|בו|ע נ|טוי", "ʁi|bˈu|a na|tˈuj") }
            return Reading.lookup(name) ?? Reading(name, "")
        }
    }

    let shapes: [[TangramPoint]]
    let targets: [Target]

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "tangram", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let pack = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing tangram lessons")
        }
        return pack
    }()

    func deal(_ level: Level) -> [Target] {
        Array(targets.shuffled().prefix(level == .teen ? 4 : 3))
    }
}

extension Array where Element == TangramPoint {
    func oriented(_ k: Int) -> Self {
        let turned = map { point in
            var p = k >= 4 ? TangramPoint(-point.x, point.y) : point
            for _ in 0..<(k % 4) { p = TangramPoint(-p.y, p.x) }
            return p
        }
        let left = turned.map(\.x).min()!, top = turned.map(\.y).min()!
        return turned.map { $0.shifted(-left, -top) }
    }

    /// Scale by four and use integer ray crossings. No sample lies on an allowed edge.
    private func covers(_ sample: TangramPoint) -> Bool {
        var inside = false
        var a = last!
        for b in self {
            if (4 * a.y > sample.y) != (4 * b.y > sample.y) {
                let cross = (b.x - a.x) * (sample.y - 4 * a.y) - (b.y - a.y) * (sample.x - 4 * a.x)
                if (cross > 0) == (b.y > a.y) { inside.toggle() }
            }
            a = b
        }
        return inside
    }

    var quarterRegions: Set<TangramPoint> {
        let offsets = [TangramPoint(2, 1), TangramPoint(3, 2), TangramPoint(2, 3), TangramPoint(1, 2)]
        var result = Set<TangramPoint>()
        for y in 0..<map(\.y).max()! {
            for x in 0..<map(\.x).max()! {
                for offset in offsets {
                    let sample = offset.shifted(4 * x, 4 * y)
                    if covers(sample) { result.insert(sample) }
                }
            }
        }
        return result
    }

    var center: CGPoint {
        let sum = reduce(TangramPoint(0, 0)) { $0.shifted($1.x, $1.y) }
        return CGPoint(x: CGFloat(sum.x) / CGFloat(count), y: CGFloat(sum.y) / CGFloat(count))
    }

    func path(at origin: CGPoint = .zero, unit: CGFloat = 1) -> Path {
        var path = Path()
        for (i, p) in enumerated() {
            let point = CGPoint(x: origin.x + CGFloat(p.x) * unit, y: origin.y + CGFloat(p.y) * unit)
            if i == 0 { path.move(to: point) } else { path.addLine(to: point) }
        }
        path.closeSubpath()
        return path
    }
}

struct TangramRound {
    static let question = "הרכיבו את הצללית"
    static let colors = ["FCD462", "E66C4A", "71D3B1", "9483CC", "F090AF", "47A9CA", "FFB33B"]
    static let parallelogram = 6

    static func reading(_ index: Int) -> Reading {
        if index == parallelogram { return Reading("מק|בי|לית", "mak|bi|lˈit") }
        let name = index == 5 ? "ריבוע" : "משולש"
        return Reading.lookup(name) ?? Reading(name, "")
    }

    /// Cache the masks for each local orientation once. A drag only translates a small set.
    private static let shapes = TangramPack.shared.shapes.map { shape in
        (0..<8).map { k in shape.oriented(k) }
    }
    private static let masks = shapes.map { $0.map(\.quarterRegions) }

    struct State: Equatable {
        var angles: [Int]
        var placements = [TangramPose?](repeating: nil, count: 7)
        var selected: Int?
    }

    let target: TangramPack.Target
    let tray: [Int]
    let goal: Set<TangramPoint>
    let width, height: Int
    private let initial: State
    private var history = [State]()
    private(set) var state: State

    init(_ target: TangramPack.Target, level: Level) {
        self.target = target
        tray = target.solution.indices.shuffled()
        width = target.outline.map(\.x).max()!
        height = target.outline.map(\.y).max()!
        goal = target.outline.quarterRegions
        var angles = target.solution.map(\.k)
        if level == .teen {
            for i in angles.indices {
                let mirror = i == Self.parallelogram ? (angles[i] ^ 4) & 4 : 0
                let turn = i == 0 ? Int.random(in: 1...3) : Int.random(in: 0..<4)
                angles[i] = mirror + (angles[i] + turn) % 4
            }
        }
        initial = State(angles: angles)
        state = initial
    }

    var count: Int { state.placements.compactMap { $0 }.count }
    var canUndo: Bool { !history.isEmpty }
    var selected: Int? { state.selected }
    var complete: Bool { count == 7 && occupied(except: nil) == goal }

    func shape(_ index: Int) -> [TangramPoint] { Self.shapes[index][state.angles[index]] }

    static func polygon(_ index: Int, _ pose: TangramPose) -> [TangramPoint] {
        shapes[index][pose.k].map { $0.shifted(pose.x, pose.y) }
    }

    static func region(_ index: Int, _ pose: TangramPose) -> Set<TangramPoint> {
        Set(masks[index][pose.k].map { $0.shifted(4 * pose.x, 4 * pose.y) })
    }

    private func occupied(except moving: Int?) -> Set<TangramPoint> {
        var occupied = Set<TangramPoint>()
        for (i, pose) in state.placements.enumerated() where i != moving {
            if let pose { occupied.formUnion(Self.region(i, pose)) }
        }
        return occupied
    }

    func fits(_ index: Int, _ pose: TangramPose) -> Bool {
        guard pose.k == state.angles[index] else { return false }
        let area = Self.region(index, pose)
        return area.isSubset(of: goal) && area.isDisjoint(with: occupied(except: index))
    }

    func hit(_ point: CGPoint) -> Int? {
        state.placements.indices.first { i in
            guard let pose = state.placements[i] else { return false }
            return Self.polygon(i, pose).path().contains(point)
        }
    }

    /// Tap at the center of a piece or drag it by any interior point.
    func snap(_ index: Int, to point: CGPoint, handle: CGPoint? = nil) -> TangramPose {
        let anchor = handle ?? shape(index).center
        let x = Int((point.x - anchor.x).rounded()), y = Int((point.y - anchor.y).rounded())
        return TangramPose(x, y, state.angles[index])
    }

    private mutating func save() {
        if history.count >= 64 { history.removeFirst() }
        history.append(state)
    }

    mutating func select(_ index: Int) {
        if selected == index && state.placements[index] != nil {
            save()
            state.placements[index] = nil
        } else {
            state.selected = selected == index ? nil : index
        }
    }

    mutating func turn() {
        guard let selected else { return }
        let k = state.angles[selected]
        save()
        state.placements[selected] = nil
        state.angles[selected] = (k & 4) + (k + 1) % 4
    }

    mutating func flip() {
        guard selected == Self.parallelogram else { return }
        save()
        state.placements[Self.parallelogram] = nil
        state.angles[Self.parallelogram] ^= 4
    }

    /// Moving a placed tile is atomic. A missed drop leaves the old geometry untouched.
    mutating func place(_ index: Int, _ pose: TangramPose) -> Bool {
        guard fits(index, pose) else { state.selected = index; return false }
        if state.placements[index] != pose {
            save()
            state.placements[index] = pose
        }
        state.selected = nil
        return true
    }

    mutating func undo() {
        if let previous = history.popLast() { state = previous }
        state.selected = nil
    }

    mutating func reset() {
        state = initial
        history.removeAll()
    }
}

struct TangramLayout {
    let board: CGRect
    let unit: CGFloat
    let slots: [CGRect]

    init(_ size: CGSize, round: TangramRound) {
        let w = max(1, size.width - 12), h = max(1, size.height - 12)
        let wide = w > h * 1.42 && w >= 470
        let columns = wide && h > w * 0.47 ? 3 : !wide && w >= 470 ? 7 : 4
        let rows = (7 + columns - 1) / columns
        let rack: CGRect
        let surface: CGRect
        if wide {
            let width = min(w * 0.41, h * CGFloat(columns) / CGFloat(rows))
            rack = CGRect(x: 6, y: 6, width: width, height: h)
            surface = CGRect(x: rack.maxX + 6, y: 6, width: max(1, w - width - 6), height: h)
        } else {
            let height = min(h * 0.4, w * CGFloat(rows) / CGFloat(columns))
            rack = CGRect(x: 6, y: 6 + h - height, width: w, height: height)
            surface = CGRect(x: 6, y: 6, width: w, height: max(1, h - height - 6))
        }
        let nx = CGFloat(round.width), ny = CGFloat(round.height)
        unit = min(surface.width / (nx + 0.6), surface.height / (ny + 0.6))
        board = CGRect(x: surface.midX - nx * unit / 2, y: surface.midY - ny * unit / 2,
                       width: nx * unit, height: ny * unit)
        let pitch = min(126, rack.width / CGFloat(columns), rack.height / CGFloat(rows))
        let edge = max(1, pitch - 5)
        slots = (0..<7).map { i in
            let row = i / columns, col = i % columns
            let length = min(7 - row * columns, columns)
            let x = rack.midX + (CGFloat(length - 1) / 2 - CGFloat(col)) * pitch
            let y = rack.midY + (CGFloat(row) - CGFloat(rows - 1) / 2) * pitch
            return CGRect(x: x - edge / 2, y: y - edge / 2, width: edge, height: edge)
        }
    }

    func lattice(_ point: CGPoint) -> CGPoint {
        CGPoint(x: (point.x - board.minX) / unit, y: (point.y - board.minY) / unit)
    }

    func tile(_ index: Int, shape: [TangramPoint]) -> (origin: CGPoint, unit: CGFloat) {
        let box = slots[index]
        let width = CGFloat(shape.map(\.x).max()!), height = CGFloat(shape.map(\.y).max()!)
        let scale = box.width * 0.71 / 4
        let origin = CGPoint(x: box.midX - width * scale / 2, y: box.midY - height * scale / 2)
        return (origin, scale)
    }

    func handle(_ index: Int, shape: [TangramPoint], from point: CGPoint) -> CGPoint {
        let (origin, scale) = tile(index, shape: shape)
        let hit = CGPoint(x: (point.x - origin.x) / scale, y: (point.y - origin.y) / scale)
        return shape.path().contains(hit) ? hit : shape.center
    }
}

private struct TangramDrag {
    let index: Int
    let handle, point: CGPoint
}

private func drawTangram(_ path: Path, index: Int, context: inout GraphicsContext, line: Color = .ink,
                         weight: CGFloat = 1.6, opacity: Double = 1) {
    let color = Color(hex: TangramRound.colors[index])
    let box = path.boundingRect
    let bottom = CGPoint(x: box.maxX, y: box.maxY)
    context.drawLayer { layer in
        layer.opacity = opacity
        layer.fill(path, with: .color(color))
        layer.fill(path, with: .linearGradient(Gradient(colors: [.white.opacity(0.36), .clear, .black.opacity(0.12)]),
                                               startPoint: box.origin, endPoint: bottom))
        layer.stroke(path, with: .color(line), style: StrokeStyle(lineWidth: weight, lineJoin: .round))
    }
}

struct TangramGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [TangramRound]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                TangramBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty else { return }
            let targets = DealHistory.dealRounds(key: "TANGRAM:\(s.level.rawValue)", signature: \.name) {
                TangramPack.shared.deal(s.level)
            }
            rounds = targets.map { TangramRound($0, level: s.level) }
        }
    }
}

private struct TangramBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TangramRound
    let total: Int
    @GestureState private var drag: TangramDrag? = nil
    @State private var miss: (Int, TangramPose)?
    @State private var attempts = 0

    var body: some View {
        VStack(spacing: 4) {
            HStack(spacing: 5) {
                Button { s.reader.preview(round.target.reading) } label: {
                    VStack(spacing: 0) {
                        Text(round.target.name).font(.perek(.headline, .bold))
                        Text(s.hint ? "דוגמה" : "\(round.count) מתוך 7").font(.perek(.subheadline))
                    }
                    .frame(maxWidth: .infinity, minHeight: 44)
                }
                .buttonStyle(.plain)
                tool("rotate.right", Reading("סי|בוב", "si|vˈuv"), round.selected != nil) { round.turn() }
                tool("arrow.left.and.right",
                     Reading("הי|פוך", "hi|pˈuχ"), round.selected == TangramRound.parallelogram) { round.flip() }
                tool("arrow.uturn.backward", Reading.lookup(PuzzleCommand.back) ?? Reading(PuzzleCommand.back, ""),
                     round.canUndo) { round.undo() }
                tool("arrow.counterclockwise", Reading.lookup(PuzzleCommand.restart) ?? Reading(PuzzleCommand.restart, ""),
                     round.canUndo) {
                    round.reset()
                    s.dismissHint()
                }
            }
            .lineLimit(1).minimumScaleFactor(0.61).foregroundStyle(Color.ink)
            GeometryReader { space in
                let layout = TangramLayout(space.size, round: round)
                ZStack(alignment: .topLeading) {
                    surface(layout)
                    ForEach(0..<7, id: \.self) { index in
                        card(index, layout)
                    }
                    if let drag { preview(drag, layout) }
                }
                .frame(width: space.size.width, height: space.size.height, alignment: .topLeading)
                .coordinateSpace(name: "tangram")
            }
            .environment(\.layoutDirection, .leftToRight)
        }
        .frame(maxWidth: 1080, maxHeight: 880)
        .onAppear {
            s.begin(total: total, question: TangramRound.question,
                    source: "גררו חלק או בחרו חלק וגעו במרכז מקומו. להחזרה געו בחלק פעמיים במגש",
                    hint: true, hintDuration: 5.5, narration: [round.target.reading])
            s.onNumber = { slot in
                if round.tray.indices.contains(slot) { select(round.tray[slot]) }
            }
            s.onEnter = { if !s.solved { round.turn() } }
        }
        .task(id: attempts) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(600)) } catch { return }
            miss = nil
        }
    }

    private func tool(_ icon: String, _ reading: Reading, _ ready: Bool, _ run: @escaping () -> Void) -> some View {
        Button {
            miss = nil
            run()
        } label: {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 4) {
                    Image(systemName: icon)
                    Text(reading.text).font(.perek(.subheadline, .bold))
                }.fixedSize()
                Image(systemName: icon)
            }
            .frame(minWidth: 44, maxWidth: .infinity, minHeight: 44)
            .background(ready ? Color(hex: "D7F1E8") : Color(hex: "EDEBE1"), in: RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(reading) }))
        .disabled(!ready || drag != nil || s.solved).allowsHitTesting(ready && drag == nil && !s.solved)
        .opacity(ready ? 1 : 0.52)
        .accessibilityLabel(reading.text)
        .accessibilityIdentifier("tangram-\(icon)")
    }

    private func surface(_ layout: TangramLayout) -> some View {
        let box = layout.board
        let unit = layout.unit
        let move = DragGesture(minimumDistance: 6, coordinateSpace: .named("tangram"))
            .updating($drag) { value, held, _ in
                held = boardDrag(value, layout)
            }
            .onEnded { value in
                if let held = boardDrag(value, layout) { drop(held, layout) }
            }
        let tap = SpatialTapGesture(coordinateSpace: .named("tangram")).onEnded { value in
            let point = layout.lattice(value.location)
            if let index = round.selected {
                place(index, round.snap(index, to: point))
            } else if !s.hint, let index = round.hit(point) {
                select(index)
            }
        }
        return Canvas { context, _ in
            let outline = round.target.outline.path(unit: unit)
            context.fill(outline, with: .color(Color(hex: "284D52")))
            context.stroke(outline, with: .color(.ink), style: StrokeStyle(lineWidth: 3, lineJoin: .round))
            for y in 1..<round.height {
                for x in 1..<round.width {
                    let point = CGPoint(x: CGFloat(x) * unit, y: CGFloat(y) * unit)
                    if outline.contains(point) {
                        let dot = CGRect(x: point.x - 1.65, y: point.y - 1.65, width: 3.3, height: 3.3)
                        context.fill(Path(ellipseIn: dot), with: .color(.white.opacity(0.44)))
                    }
                }
            }
            // A valid partial solution may cross a seam of the example.
            for (index, pose) in round.state.placements.enumerated() where !s.hint {
                guard let pose else { continue }
                let path = TangramRound.polygon(index, pose).path(unit: unit)
                let chosen = round.selected == index
                drawTangram(path, index: index, context: &context, line: chosen ? .white : .ink,
                            weight: chosen ? 3 : 1.6, opacity: drag?.index == index ? 0.19 : 1)
            }
            if s.hint {
                for (index, pose) in round.target.solution.enumerated() {
                    let path = TangramRound.polygon(index, pose).path(unit: unit)
                    context.fill(path, with: .color(Color(hex: TangramRound.colors[index]).opacity(0.4)))
                    context.stroke(path, with: .color(.white), style: StrokeStyle(lineWidth: 3, lineJoin: .round))
                    context.stroke(path, with: .color(.ink), style: StrokeStyle(lineWidth: 1, dash: [4, 4]))
                }
            }
            if let (index, pose) = miss, drag == nil, !s.hint {
                let path = TangramRound.polygon(index, pose).path(unit: unit)
                drawTangram(path, index: index, context: &context, line: .red, weight: 4, opacity: 0.75)
            }
        }
        .frame(width: box.width, height: box.height)
        .contentShape(Rectangle())
        .gesture(move.exclusively(before: tap))
        .accessibilityRepresentation {
            if let index = round.selected {
                ForEach(0..<(round.width * round.height), id: \.self) { slot in
                    let x = slot % round.width, y = slot / round.width
                    Button("שורה \(y + 1), עמודה \(x + 1) משמאל") {
                        place(index, TangramPose(x, y, round.state.angles[index]))
                    }
                }
            } else {
                Text("צללית \(round.target.name)")
            }
        }
        .accessibilityIdentifier("tangram-board")
        .position(x: box.midX, y: box.midY)
    }

    private func boardDrag(_ value: DragGesture.Value, _ layout: TangramLayout) -> TangramDrag? {
        let hit = layout.lattice(value.startLocation)
        guard !s.solved, !s.hint, let index = round.hit(hit), let pose = round.state.placements[index] else { return nil }
        let handle = CGPoint(x: hit.x - CGFloat(pose.x), y: hit.y - CGFloat(pose.y))
        return TangramDrag(index: index, handle: handle, point: value.location)
    }

    private func card(_ slot: Int, _ layout: TangramLayout) -> some View {
        let index = round.tray[slot]
        let box = layout.slots[slot]
        let shape = round.shape(index)
        let active = (drag?.index ?? round.selected) == index
        let placed = round.state.placements[index] != nil
        let reading = TangramRound.reading(index)
        let (origin, scale) = layout.tile(slot, shape: shape)
        let move = DragGesture(minimumDistance: 6, coordinateSpace: .named("tangram"))
            .updating($drag) { value, held, _ in
                let handle = layout.handle(slot, shape: shape, from: value.startLocation)
                held = TangramDrag(index: index, handle: handle, point: value.location)
            }
            .onEnded { value in
                let handle = layout.handle(slot, shape: shape, from: value.startLocation)
                drop(TangramDrag(index: index, handle: handle, point: value.location), layout)
            }
        return Button { select(index) } label: {
            ZStack(alignment: .topTrailing) {
                RoundedRectangle(cornerRadius: 14).fill(active ? Color(hex: "FFF1D2") : .white)
                Canvas { context, _ in
                    let local = CGPoint(x: origin.x - box.minX, y: origin.y - box.minY)
                    let path = shape.path(at: local, unit: scale)
                    drawTangram(path, index: index, context: &context, opacity: placed || drag?.index == index ? 0.3 : 1)
                }
                if placed {
                    Image(systemName: "checkmark.circle.fill").foregroundStyle(Color.tealGame).padding(3)
                } else {
                    Text("\(slot + 1)").font(.perek(fixed: min(16, box.width * 0.23), .bold))
                        .foregroundStyle(Color.ink).padding(4)
                }
            }
            .frame(width: box.width, height: box.height)
            .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(
                active ? Color.tealGame : Color(hex: "DECDB0"), lineWidth: active ? 3 : 1))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(move), preview: { s.reader.preview(reading) }))
        .accessibilityLabel("חלק \(slot + 1), \(reading.text)")
        .accessibilityValue(placed ? "על הלוח" : "")
        .accessibilityAddTraits(active ? .isSelected : [])
        .accessibilityIdentifier("tangram-piece-\(slot)")
        .position(x: box.midX, y: box.midY)
    }

    private func preview(_ held: TangramDrag, _ layout: TangramLayout) -> some View {
        Canvas { context, _ in
            let index = held.index
            if layout.board.contains(held.point) {
                let pose = round.snap(index, to: layout.lattice(held.point), handle: held.handle)
                let path = TangramRound.polygon(index, pose).path(at: layout.board.origin, unit: layout.unit)
                drawTangram(path, index: index, context: &context, line: round.fits(index, pose) ? .tealGame : .red,
                            weight: 3.5, opacity: 0.85)
            } else {
                let origin = CGPoint(x: held.point.x - held.handle.x * layout.unit, y: held.point.y - held.handle.y * layout.unit)
                let path = round.shape(index).path(at: origin, unit: layout.unit)
                drawTangram(path, index: index, context: &context)
            }
        }
        .accessibilityHidden(true).allowsHitTesting(false)
    }

    private func drop(_ held: TangramDrag, _ layout: TangramLayout) {
        guard layout.board.contains(held.point) else { return }
        place(held.index, round.snap(held.index, to: layout.lattice(held.point), handle: held.handle))
    }

    private func select(_ index: Int) {
        guard !s.solved, round.state.angles.indices.contains(index) else { return }
        miss = nil
        round.select(index)
        s.reader.preview(TangramRound.reading(index))
    }

    private func place(_ index: Int, _ pose: TangramPose) {
        guard !s.solved else { return }
        if round.place(index, pose) {
            miss = nil
            s.dismissHint()
            if round.complete { s.answer(true) }
        } else {
            miss = (index, pose)
            attempts += 1
            s.answer(false)
        }
    }
}
