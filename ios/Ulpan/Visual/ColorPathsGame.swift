import SwiftUI

struct ColorPathBook: Decodable {
    let boards: [ColorPathPuzzle]

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "color_paths", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let book = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing color path boards")
        }
        return book
    }()

    func deal(_ level: Level) -> [ColorPathRound] {
        boards.filter { $0.size == level.rawValue + 3 }.shuffled().prefix(4).map { ColorPathRound($0) }
    }
}

struct ColorPathPuzzle: Decodable, Equatable {
    let size: Int
    let paths: [[Int]]

    var slots: Range<Int> { 0..<(size * size) }
    var signature: String { paths.map { "\($0.first!)-\($0.last!)" }.joined(separator: ",") }

    func dot(_ cell: Int) -> Int? {
        paths.indices.first { paths[$0].first == cell || paths[$0].last == cell }
    }

    func adjacent(_ a: Int, _ b: Int) -> Bool {
        slots.contains(a) && slots.contains(b) && abs(a % size - b % size) + abs(a / size - b / size) == 1
    }

    func links(_ path: [Int], _ pair: Int) -> Bool {
        guard path.count >= 2, let start = path.first, let end = path.last else { return false }
        return start != end && dot(start) == pair && dot(end) == pair
    }

    /// The interiors of the supplied examples never take part in scoring.
    func accepts(_ lines: [[Int]]) -> Bool {
        guard lines.count == paths.count else { return false }
        var occupied = Set<Int>()
        for (pair, path) in lines.enumerated() {
            guard links(path, pair) else { return false }
            for (i, cell) in path.enumerated() {
                guard slots.contains(cell), occupied.insert(cell).inserted else { return false }
                if i > 0 && !adjacent(path[i - 1], cell) { return false }
                if i > 0 && i < path.count - 1 && dot(cell) != nil { return false }
            }
        }
        return occupied.count == slots.count
    }
}

struct ColorPathDrawing: Equatable {
    let puzzle: ColorPathPuzzle
    private(set) var lines: [[Int]]
    private(set) var active: Int?

    init(_ puzzle: ColorPathPuzzle) {
        self.puzzle = puzzle
        lines = Array(repeating: [], count: puzzle.paths.count)
    }

    func owner(_ cell: Int) -> Int? {
        puzzle.dot(cell) ?? lines.indices.first { lines[$0].contains(cell) }
    }

    var connected: Int { lines.indices.filter { puzzle.links(lines[$0], $0) }.count }
    var gaps: [Int] { connected == lines.count ? puzzle.slots.filter { owner($0) == nil } : [] }
    var complete: Bool { puzzle.accepts(lines) }

    var hintPair: Int? {
        if let active { return active }
        if let pair = lines.indices.first(where: { !puzzle.links(lines[$0], $0) }) { return pair }
        guard !complete else { return nil }
        return lines.indices.first { i in
            lines[i] != puzzle.paths[i] && !lines[i].elementsEqual(puzzle.paths[i].reversed())
        }
    }

    /// Pick up an unfinished tip, reopen a line in its middle, or draw anew from either dot.
    @discardableResult
    mutating func begin(_ cell: Int) -> Bool {
        guard let pair = owner(cell) else { return false }
        if puzzle.dot(cell) != nil {
            lines[pair] = [cell]
        } else if let at = lines[pair].firstIndex(of: cell) {
            let end = lines[pair].count
            lines[pair].removeSubrange((at + 1)..<end)
        }
        active = pair
        return true
    }

    private mutating func step(_ cell: Int) -> Bool {
        guard let active, let tip = lines[active].last, puzzle.adjacent(tip, cell) else { return false }
        if lines[active].dropLast().last == cell {
            lines[active].removeLast()
            return true
        }
        guard !puzzle.links(lines[active], active) else { return false }
        if let pair = puzzle.dot(cell) {
            guard pair == active, lines[active].first != cell else { return false }
            lines[active].append(cell)
        } else {
            guard owner(cell) == nil else { return false }
            lines[active].append(cell)
        }
        return true
    }

    /// Pointer events can skip several squares. Fill only straight runs, stopping at the first obstruction.
    @discardableResult
    mutating func trace(to cell: Int) -> Bool {
        guard puzzle.slots.contains(cell), let active, let tip = lines[active].last, tip != cell else { return false }
        let width = puzzle.size
        let sign = cell > tip ? 1 : -1
        let stride: Int
        if cell / width == tip / width { stride = sign }
        else if cell % width == tip % width { stride = sign * width }
        else { return false }
        var current = tip
        while current != cell && step(current + stride) { current += stride }
        return current != tip
    }

    /// Taps advance by exactly one square. They never interpolate a shortcut.
    @discardableResult
    mutating func tap(_ cell: Int) -> Bool {
        if step(cell) { release(); return true }
        return begin(cell)
    }

    mutating func release() {
        if let active, puzzle.links(lines[active], active) { self.active = nil }
    }
}

struct ColorPathRound {
    static let question = "חברו זוגות ומלאו את הלוח"

    struct Ink {
        let hex, symbol, name: String
    }

    static let colors = [
        Ink(hex: "F08021", symbol: "star.fill", name: "כוכב כתום"),
        Ink(hex: "2085D5", symbol: "diamond.fill", name: "מעוין כחול"),
        Ink(hex: "119770", symbol: "plus", name: "פלוס ירוק"),
        Ink(hex: "9052DC", symbol: "triangle.fill", name: "משולש סגול"),
        Ink(hex: "DB3B70", symbol: "square.fill", name: "ריבוע ורוד"),
    ]

    let inks: [Ink]
    private(set) var state: ColorPathDrawing
    private(set) var history = [ColorPathDrawing]()

    init(_ puzzle: ColorPathPuzzle) {
        inks = Array(Self.colors.shuffled().prefix(puzzle.paths.count))
        state = ColorPathDrawing(puzzle)
    }

    /// A whole stroke is one undo action, regardless of the number of pointer samples.
    mutating func commit(_ draft: ColorPathDrawing) {
        var drawing = draft
        drawing.release()
        guard !state.complete, state.puzzle == drawing.puzzle, drawing != state else { return }
        if history.count >= 128 { history.removeFirst() }
        history.append(state)
        state = drawing
    }

    mutating func undo() {
        if let previous = history.popLast() { state = previous }
    }

    mutating func reset() {
        state = ColorPathDrawing(state.puzzle)
        history.removeAll()
    }
}

struct ColorPathGrid {
    let size: Int
    let edge: CGFloat
    var unit: CGFloat { edge / CGFloat(size) }

    func center(_ cell: Int) -> CGPoint {
        CGPoint(x: (CGFloat(cell % size) + 0.5) * unit, y: (CGFloat(cell / size) + 0.5) * unit)
    }

    func hit(_ point: CGPoint) -> Int? {
        guard point.x >= 0, point.x < edge, point.y >= 0, point.y < edge else { return nil }
        return min(size - 1, Int(point.y / unit)) * size + min(size - 1, Int(point.x / unit))
    }

    func path(_ cells: [Int]) -> Path {
        var result = Path()
        guard let first = cells.first else { return result }
        result.move(to: center(first))
        for i in cells.indices.dropFirst() {
            let corner = center(cells[i])
            guard i + 1 < cells.count else { result.addLine(to: corner); break }
            let before = center(cells[i - 1]), after = center(cells[i + 1])
            if before.x == after.x || before.y == after.y {
                result.addLine(to: corner)
            } else {
                func near(_ p: CGPoint) -> CGPoint {
                    CGPoint(x: corner.x + (p.x - corner.x) * 0.23, y: corner.y + (p.y - corner.y) * 0.23)
                }
                result.addLine(to: near(before))
                result.addQuadCurve(to: near(after), control: corner)
            }
        }
        return result
    }
}

private struct ColorPipes: View {
    let ink: [ColorPathRound.Ink]
    let grid: ColorPathGrid
    let drawing: ColorPathDrawing
    let example: Int?

    private var unit: CGFloat { grid.unit }

    var body: some View {
        ZStack(alignment: .topLeading) {
            Canvas { context, _ in
                let holes = Set(drawing.gaps)
                for cell in drawing.puzzle.slots {
                    let point = grid.center(cell)
                    let r = unit * 0.479
                    let rect = CGRect(x: point.x - r, y: point.y - r, width: r * 2, height: r * 2)
                    let tile = Path(roundedRect: rect, cornerRadius: unit * 0.129)
                    let even = (cell % grid.size + cell / grid.size).isMultiple(of: 2)
                    context.fill(tile, with: .color(Color(hex: even ? "285064" : "21465C")))
                    if let pair = drawing.owner(cell) {
                        context.fill(tile, with: .color(Color(hex: ink[pair].hex).opacity(0.12)))
                    } else if holes.contains(cell) {
                        context.fill(tile, with: .color(Color(hex: "67522E")))
                        let inset = rect.insetBy(dx: unit * 0.055, dy: unit * 0.055)
                        let warning = Path(roundedRect: inset, cornerRadius: unit * 0.1)
                        context.stroke(warning, with: .color(Color(hex: "FFD161")),
                                       style: StrokeStyle(lineWidth: unit * 0.038, dash: [unit * 0.10, unit * 0.08]))
                        context.stroke(circle(point, radius: unit * 0.114), with: .color(Color(hex: "FFD161")),
                                       lineWidth: unit * 0.039)
                    } else {
                        let dot = circle(point, radius: unit * 0.042)
                        context.fill(dot, with: .color(Color(hex: "487081")))
                    }
                }
                for (pair, cells) in drawing.lines.enumerated() where cells.count >= 2 {
                    let path = grid.path(cells)
                    let color = Color(hex: ink[pair].hex)
                    let width = unit * 0.35
                    context.drawLayer { layer in
                        layer.opacity = example == nil ? 1 : 0.28
                        layer.stroke(path.offsetBy(dx: 0, dy: 0.042 * unit), with: .color(.ink.opacity(0.22)),
                                     style: StrokeStyle(lineWidth: width + 1, lineCap: .round, lineJoin: .round))
                        layer.stroke(path, with: .color(color),
                                     style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round))
                        layer.stroke(path.offsetBy(dx: -0.03 * unit, dy: -0.028 * unit), with: .color(.white.opacity(0.24)),
                                     style: StrokeStyle(lineWidth: width * 0.48, lineCap: .round, lineJoin: .round))
                    }
                }
                if let example {
                    let path = grid.path(drawing.puzzle.paths[example])
                    context.stroke(path, with: .color(Color(hex: ink[example].hex)),
                                   style: StrokeStyle(lineWidth: unit * 0.32, lineCap: .round))
                    context.stroke(path, with: .color(.white),
                                   style: StrokeStyle(lineWidth: unit * 0.075, lineCap: .round, dash: [unit * 0.1, unit * 0.21]))
                }
                if let highlighted = example ?? drawing.active {
                    let pair = drawing.puzzle.paths[highlighted]
                    for cell in [pair.first!, pair.last!] {
                        let indicator = circle(grid.center(cell), radius: unit * 0.43)
                        context.stroke(indicator, with: .color(Color(hex: "FFD161")), lineWidth: unit * 0.04)
                    }
                }
                for line in drawing.lines where line.count > 1 {
                    if let tip = line.last, drawing.puzzle.dot(tip) == nil {
                        context.fill(circle(grid.center(tip), radius: unit * 0.10), with: .color(.white))
                    }
                }
            }
            ForEach(ink.indices, id: \.self) { pair in
                let path = drawing.puzzle.paths[pair]
                endpoint(pair, cell: path.first!)
                endpoint(pair, cell: path.last!)
            }
        }
        .frame(width: grid.edge, height: grid.edge)
        .background(Color(hex: "061E31"))
    }

    private func circle(_ center: CGPoint, radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
    }

    private func endpoint(_ pair: Int, cell: Int) -> some View {
        let marker = ink[pair], color = Color(hex: marker.hex)
        return ZStack {
            Circle().fill(color)
            Circle().fill(LinearGradient(colors: [.white.opacity(0.23), .clear, .black.opacity(0.12)],
                                         startPoint: .topLeading, endPoint: .bottomTrailing))
            Circle().strokeBorder(.white.opacity(0.9), lineWidth: unit * 0.032)
            Image(systemName: marker.symbol).font(.system(size: unit * 0.32, weight: .heavy))
                .foregroundStyle(.white).shadow(color: .black.opacity(0.18), radius: 1, y: 1)
        }
        .frame(width: unit * 0.67, height: unit * 0.67)
        .shadow(color: color.opacity(0.27), radius: 1.7, y: unit * 0.034)
        .opacity(example == nil || example == pair ? 1 : 0.57)
        .position(grid.center(cell))
    }
}

struct ColorPathsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [ColorPathRound]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                ColorPathsBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty else { return }
            rounds = DealHistory.dealRounds(key: "COLOR_PATHS:\(s.level.rawValue)", signature: { $0.state.puzzle.signature }) {
                ColorPathBook.shared.deal(s.level)
            }
        }
    }
}

private struct ColorPathsBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ColorPathRound
    let total: Int
    @State private var draft: ColorPathDrawing?
    @GestureState private var tracing = false

    private var drawing: ColorPathDrawing { draft ?? round.state }
    private var example: Int? { s.hint ? drawing.hintPair : nil }
    private var ready: Bool { !round.history.isEmpty && !s.solved && draft == nil }

    var body: some View {
        GeometryReader { area in
            let size = area.size
            if size.width > 450 && size.width > size.height * 1.35 {
                let side = min(295, size.width * 0.38)
                HStack(spacing: 12) {
                    board(min(size.width - side - 12, size.height))
                    panel.frame(width: side)
                }
                .frame(width: size.width, height: size.height)
            } else {
                VStack(spacing: 7) {
                    GeometryReader { space in
                        board(min(space.size.width, space.size.height))
                            .frame(width: space.size.width, height: space.size.height)
                    }
                    panel.frame(maxWidth: 440)
                }
            }
        }
        .frame(maxWidth: 1080, maxHeight: 850)
        .onAppear {
            s.begin(total: total, question: ColorPathRound.question,
                    source: "גררו בין הנקודות או געו במשבצות סמוכות. אפשר לחזור לאחור ולתקן",
                    hint: true, hintDuration: 4.7)
        }
        .onChange(of: tracing) { _, held in
            if !held { draft = nil }
        }
    }

    private var status: String {
        if example != nil { return "דוגמה לשביל אחד. אפשר גם בדרך אחרת" }
        if !drawing.gaps.isEmpty { return "חברתם את כל הזוגות. מלאו גם את המשבצות המסומנות" }
        return "זוגות מחוברים \(drawing.connected) מתוך \(drawing.lines.count)"
    }

    private var panel: some View {
        VStack(spacing: 7) {
            Text(status).font(.perek(.headline, .bold))
                .foregroundStyle(drawing.gaps.isEmpty ? Color.ink : Color(hex: "93420E"))
                .lineLimit(2).minimumScaleFactor(0.72).multilineTextAlignment(.center)
                .accessibilityIdentifier("paths-status")
            HStack(spacing: 8) {
                PuzzleCommand(s: s, name: PuzzleCommand.back, ready: ready, id: "paths-undo") {
                    guard ready else { return }
                    s.dismissHint()
                    round.undo()
                }
                PuzzleCommand(s: s, name: PuzzleCommand.restart, color: "FDE9BF", ready: ready, id: "paths-reset") {
                    guard ready else { return }
                    s.dismissHint()
                    round.reset()
                }
            }
            .frame(height: 44).disabled(!ready).allowsHitTesting(ready)
        }
    }

    private func board(_ edge: CGFloat) -> some View {
        let grid = ColorPathGrid(size: drawing.puzzle.size, edge: max(1, edge - 14))
        let drag = DragGesture(minimumDistance: 5)
            .updating($tracing) { _, held, _ in held = true }
            .onChanged { value in
                draft = stroke(value, grid)
            }
            .onEnded { value in
                let result = stroke(value, grid)
                draft = nil
                if let result { commit(result) }
            }
        let tap = SpatialTapGesture().onEnded { value in
            if let cell = grid.hit(value.location) { choose(cell) }
        }
        return ColorPipes(ink: round.inks, grid: grid, drawing: drawing, example: example)
            .contentShape(Rectangle())
            .gesture(drag.exclusively(before: tap))
            .accessibilityRepresentation {
                ForEach(drawing.puzzle.slots, id: \.self) { cell in
                    Button(label(cell)) { choose(cell) }
                        .accessibilityIdentifier("paths-cell-\(cell)")
                }
            }
            .accessibilityIdentifier("paths-grid")
            .clipShape(RoundedRectangle(cornerRadius: grid.unit * 0.13))
            .padding(5)
            .background(Color(hex: "061E31"), in: RoundedRectangle(cornerRadius: grid.unit * 0.13 + 5))
            .environment(\.layoutDirection, .leftToRight)
    }

    private func stroke(_ value: DragGesture.Value, _ grid: ColorPathGrid) -> ColorPathDrawing? {
        guard !s.solved, let start = grid.hit(value.startLocation) else { return nil }
        var next = draft ?? round.state
        if draft == nil {
            guard next.begin(start) else { return nil }
            s.dismissHint()
        }
        if let cell = grid.hit(value.location) { next.trace(to: cell) }
        return next
    }

    private func choose(_ cell: Int) {
        guard !s.solved else { return }
        var next = round.state
        if next.tap(cell) { commit(next) }
    }

    private func commit(_ next: ColorPathDrawing) {
        guard !s.solved else { return }
        s.dismissHint()
        round.commit(next)
        if round.state.complete { s.answer(true) }
    }

    private func label(_ cell: Int) -> String {
        let size = drawing.puzzle.size
        let address = "שורה \(cell / size + 1), עמודה \(cell % size + 1) משמאל"
        guard let pair = drawing.owner(cell) else { return "\(address), משבצת ריקה" }
        let shape = drawing.puzzle.dot(cell) != nil ? "נקודה" : "שביל"
        return "\(address), \(shape), \(round.inks[pair].name)"
    }
}
