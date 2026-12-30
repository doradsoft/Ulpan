import SwiftUI

struct MagicTrianglePuzzle {
    let tray, witness: [Int]
    let sides: [[Int]]
    var signature: String { tray.sorted().map { String($0) }.joined(separator: ",") }

    /// The first place is the apex. Every corner ends one side and starts the next.
    init(tray: [Int], witness: [Int]) {
        let n = tray.count, step = n / 3
        let lines: [[Int]] = (0..<3).map { side in
            (0...step).map { (side * step + $0) % n }
        }
        precondition(n == 6 || n == 9)
        precondition(Set(tray).count == n && tray.sorted() == witness.sorted())
        precondition(Set(lines.map { side in side.reduce(0) { $0 + witness[$1] } }).count == 1)
        self.tray = tray
        self.witness = witness
        sides = lines
    }

    static func deal<R: RandomNumberGenerator>(_ level: Level, using random: inout R) -> [Self] {
        let base = level == .teen ? [1, 4, 9, 3, 5, 7, 2, 6, 8] : [1, 5, 3, 4, 2, 6]
        var transforms = [(Int, Int)]()
        for scale in 1...3 {
            for shift in 0...5 where scale > 1 || shift > 0 { transforms.append((scale, shift)) }
        }
        transforms.shuffle(using: &random)
        transforms.insert((1, 0), at: 0)
        return transforms.prefix(4).map { scale, shift in
            let solution = base.map { $0 * scale + shift }
            return Self(tray: solution.shuffled(using: &random), witness: solution)
        }
    }

    /// Only used to give hints. Try the example's numbers first but keep every number
    /// the player has already placed. Prune as soon as finished sides disagree.
    func completion(_ cells: [Int?]) -> [Int]? {
        var result = cells.map { $0 ?? 0 }
        let remaining = witness.filter { !cells.contains($0) }
        guard cells.count == tray.count, remaining.count == cells.filter({ $0 == nil }).count else { return nil }
        func search(_ index: Int, _ available: [Int]) -> Bool {
            if index == tray.count {
                let sums = sides.map { side in side.reduce(0) { $0 + result[$1] } }
                return sums[0] == sums[1] && sums[1] == sums[2]
            }
            if index == sides[1].last! + 1 {
                let a = sides[0].reduce(0) { $0 + result[$1] }
                let b = sides[1].reduce(0) { $0 + result[$1] }
                if a != b { return false }
            }
            if cells[index] != nil { return search(index + 1, available) }
            for value in available {
                result[index] = value
                if search(index + 1, available.filter { $0 != value }) { return true }
            }
            return false
        }
        return search(0, remaining) ? result : nil
    }
}

struct MagicTriangleRound {
    static let question = "השוו את סכומי הצלעות"

    struct Hint: Equatable {
        let number, slot: Int
        let example: Bool
    }

    let puzzle: MagicTrianglePuzzle
    private(set) var cells: [Int?]
    private(set) var selected: Int?
    private(set) var verdict: Bool?
    private var history = [[Int?]]()

    init(_ puzzle: MagicTrianglePuzzle) {
        self.puzzle = puzzle
        cells = Array(repeating: nil, count: puzzle.tray.count)
    }

    var totals: [Int] { puzzle.sides.map { side in side.reduce(0) { $0 + (cells[$1] ?? 0) } } }
    var full: Bool { !cells.contains(nil) }
    var equalSides: Bool { full && Set(totals).count == 1 }
    var canUndo: Bool { !history.isEmpty && verdict != true }
    var inTray: [Int] { puzzle.tray.filter { !cells.contains($0) } }

    var hint: Hint? {
        let compatible = puzzle.completion(cells)
        let answer = compatible ?? puzzle.witness
        let choices = cells.indices.filter { cells[$0] != answer[$0] }
        let preferred = choices.first { answer[$0] == selected }
        guard let slot = preferred ?? choices.first(where: { cells[$0] == nil }) ?? choices.first else { return nil }
        return Hint(number: answer[slot], slot: slot, example: compatible == nil)
    }

    mutating func tapNumber(_ value: Int) {
        guard puzzle.tray.contains(value), verdict != true else { return }
        if let slot = cells.firstIndex(of: value), let held = selected {
            move(held, to: held == value ? nil : slot)
        } else {
            selected = selected == value ? nil : value
        }
    }

    mutating func tapSlot(_ slot: Int) {
        guard cells.indices.contains(slot) else { return }
        if let value = cells[slot] { tapNumber(value) }
        else if let held = selected { move(held, to: slot) }
    }

    /// A displaced piece swaps with a board piece, or returns to its own tray socket.
    mutating func move(_ value: Int, to slot: Int?) {
        guard verdict != true, puzzle.tray.contains(value) else { return }
        let origin = cells.firstIndex(of: value)
        guard origin != slot else { return }
        if let slot, !cells.indices.contains(slot) { return }
        history.append(cells)
        let displaced = slot.flatMap { cells[$0] }
        if let origin { cells[origin] = displaced }
        if let slot { cells[slot] = value }
        selected = nil
        verdict = nil
    }

    mutating func undo() {
        guard canUndo, let previous = history.popLast() else { return }
        cells = previous
        selected = nil
        verdict = nil
    }

    mutating func reset() {
        guard verdict != true else { return }
        self = Self(puzzle)
    }

    mutating func check() -> Bool? {
        guard full, verdict != true else { return nil }
        selected = nil
        verdict = equalSides
        return verdict
    }
}

struct MagicTriangleLayout {
    let wide: Bool
    let board, tray, controls: CGRect
    let positions, sockets, totals: [CGPoint]
    let diameter, piece: CGFloat

    init(_ size: CGSize, count: Int) {
        let w = max(1, size.width), h = max(1, size.height)
        let landscape = w >= 455 && w > h * 1.18
        let columns = landscape ? 3 : (count + 1) / 2
        let rows = (count + columns - 1) / columns
        let strip = landscape ? min(330, w * 0.39) : min(480, w)
        let controlHeight = min(56, max(38, h * 0.1))
        let available = landscape ? (h - controlHeight) : (h - controlHeight) * 0.36
        let unit = max(1, min(82, (strip - 8) / CGFloat(columns), (available - 16) / CGFloat(rows)))
        let railHeight = CGFloat(rows) * unit + 8
        let controlsHeight = railHeight + controlHeight + 6
        let edge = max(1, min(690, landscape ? w - strip - 12 : w, landscape ? h : h - controlsHeight - 6))
        let left = landscape ? (w - edge - strip - 12) * 0.5 : (w - edge) * 0.5
        let top = landscape ? (h - edge) * 0.5 : (h - edge - controlsHeight - 6) * 0.5
        let rail = CGRect(x: landscape ? left + edge + 12 : (w - strip) * 0.5,
                          y: landscape ? (h - controlsHeight) * 0.5 : top + edge + 6,
                          width: strip, height: railHeight)

        wide = landscape
        board = CGRect(x: left, y: top, width: edge, height: edge)
        tray = rail
        controls = CGRect(x: rail.minX, y: rail.maxY + 6, width: strip, height: controlHeight)
        diameter = edge * (count == 6 ? 0.202 : 0.177)
        piece = unit * 0.91
        func point(_ x: CGFloat, _ y: CGFloat) -> CGPoint {
            CGPoint(x: left + edge * x, y: top + edge * y)
        }
        let corners = [point(0.5, 0.112), point(0.88, 0.767), point(0.12, 0.767)]
        let step = count / 3
        positions = (0..<count).map { i in
            let p = corners[i / step], q = corners[(i / step + 1) % 3]
            let t = CGFloat(i % step) / CGFloat(step)
            return CGPoint(x: p.x + t * (q.x - p.x), y: p.y + t * (q.y - p.y))
        }
        totals = [point(0.85, 0.325), point(0.5, 0.916), point(0.15, 0.325)]
        sockets = (0..<count).map { i in
            let row = i / columns
            let n = min(columns, count - row * columns)
            let x = rail.midX + (CGFloat(i % columns) - CGFloat(n - 1) / 2) * unit
            return CGPoint(x: x, y: rail.minY + 4 + (CGFloat(row) + 0.5) * unit)
        }
    }

    func target(at point: CGPoint) -> Int? {
        var nearest: Int?
        var distance = diameter * 0.78
        for (i, center) in positions.enumerated() {
            let d = hypot(point.x - center.x, point.y - center.y)
            if d < distance { nearest = i; distance = d }
        }
        return nearest
    }
}

struct MagicTriangleGame: View {
    @ObservedObject var s: GameSession
    @State private var boards = [MagicTrianglePuzzle]()

    var body: some View {
        ZStack {
            if boards.indices.contains(s.stage) {
                MagicTriangleBoard(s: s, round: MagicTriangleRound(boards[s.stage]), total: boards.count)
                    .id(s.stage)
            }
        }
        .onAppear {
            guard boards.isEmpty else { return }
            boards = DealHistory.dealRounds(key: "MAGIC_TRIANGLE:\(s.level.rawValue)",
                                             signature: { String(describing: $0.tray) }) {
                var random = SystemRandomNumberGenerator()
                return MagicTrianglePuzzle.deal(s.level, using: &random)
            }
        }
    }
}

private let trianglePaint = ["248672", "487FB3", "A75738"].map { Color(hex: $0) }

private struct MagicTriangleBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MagicTriangleRound
    let total: Int
    @GestureState private var drag: TrayDrag<Int>? = nil
    @State private var guide: MagicTriangleRound.Hint?

    var body: some View {
        GeometryReader { area in
            let layout = MagicTriangleLayout(area.size, count: round.cells.count)
            ZStack(alignment: .topLeading) {
                diagram(layout)
                ForEach(0..<3, id: \.self) { side in
                    medal(side, layout)
                }
                tray(layout)
                ForEach(round.cells.indices, id: \.self) { slot in
                    socket(slot, layout)
                }
                ForEach(round.puzzle.tray, id: \.self) { n in
                    token(n, layout)
                }
                controls(layout.controls)
                if let drag {
                    TriangleToken(n: drag.id, size: layout.diameter, lit: true)
                        .position(drag.point)
                        .allowsHitTesting(false).accessibilityHidden(true)
                }
            }
            .frame(width: area.size.width, height: area.size.height, alignment: .topLeading)
            .coordinateSpace(name: "magic-triangle")
            .environment(\.layoutDirection, .leftToRight)
        }
        .onAppear {
            s.begin(total: total, question: MagicTriangleRound.question,
                    source: "גררו את המספרים למקומות. כל קודקוד נספר בשתי צלעות.",
                    hint: true, hintDuration: 4.4)
            s.onNumber = { index in
                guard round.puzzle.tray.indices.contains(index) else { return }
                tapNumber(round.puzzle.tray[index])
            }
            s.onEnter = check
        }
        .onChange(of: s.hint) { _, visible in guide = visible ? round.hint : nil }
        .onChange(of: round.cells) { _, _ in
            if round.equalSides { check() }
        }
        .onDisappear { s.onNumber = nil; s.onEnter = nil }
    }

    private func diagram(_ layout: MagicTriangleLayout) -> some View {
        let edge = layout.board.width
        let points = layout.positions
        let sides = round.puzzle.sides
        return ZStack(alignment: .topLeading) {
            Canvas { context, _ in
                var inside = Path()
                for (i, side) in sides.enumerated() {
                    let p = points[side[0]]
                    if i == 0 { inside.move(to: p) } else { inside.addLine(to: p) }
                }
                inside.closeSubpath()
                context.fill(inside, with: .color(Color(hex: "F9EDD4")))
                for (i, side) in sides.enumerated() {
                    var line = Path()
                    line.move(to: points[side[0]])
                    line.addLine(to: points[side.last!])
                    context.stroke(line, with: .color(trianglePaint[i]), lineWidth: edge * 0.048)
                    let style = StrokeStyle(lineWidth: edge * 0.007, lineCap: .round, dash: [edge * 0.015, edge * 0.02])
                    context.stroke(line, with: .color(.white.opacity(0.65)), style: style)
                }
            }
            if let guide {
                VStack(spacing: 0) {
                    Text(guide.example ? "לדוגמה" : "רמז").font(.perek(fixed: edge * 0.052, .bold))
                    Text(String(guide.number)).font(.perek(fixed: edge * 0.09, .bold))
                }
                .foregroundStyle(Color(hex: "934418"))
                .position(x: layout.board.midX, y: layout.board.minY + edge * 0.565)
            } else {
                let sign = s.solved ? "checkmark" : round.verdict == false ? "≠" : "="
                Group {
                    if s.solved { Image(systemName: sign) }
                    else { Text(verbatim: sign) }
                }
                .font(.system(size: edge * 0.109, weight: .heavy, design: .rounded))
                .foregroundStyle(round.verdict == false ? Color(hex: "AC302A") : Color.tealGame)
                .position(x: layout.board.midX, y: layout.board.minY + edge * 0.55)
            }
        }
        .allowsHitTesting(false)
    }

    private func medal(_ side: Int, _ layout: MagicTriangleLayout) -> some View {
        let n = round.totals[side]
        let edge = layout.board.width
        let name = ["ימין", "למטה", "שמאל"][side]
        return Button { s.reader.preview(spokenNumber(n)) } label: {
            Text(String(n))
                .font(.perek(fixed: min(44, edge * 0.076), .bold))
                .minimumScaleFactor(0.72).lineLimit(1)
                .frame(width: edge * 0.228, height: edge * 0.118)
                .foregroundStyle(Color.white)
                .background(trianglePaint[side], in: Capsule())
                .overlay(Capsule().strokeBorder(.white.opacity(0.62), lineWidth: 1.5).padding(3))
        }
        .buttonStyle(.plain)
        .accessibilityLabel("סכום הצלע, \(name)")
        .accessibilityValue(String(n))
        .accessibilityIdentifier("magic-sum-\(side)")
        .position(layout.totals[side])
    }

    private func tray(_ layout: MagicTriangleLayout) -> some View {
        let rect = layout.tray
        let returning = drag.map { rect.contains($0.point) && round.cells.contains($0.id) } ?? false
        return ZStack(alignment: .topLeading) {
            Button {
                if let held = round.selected { move(held, to: nil) }
            } label: {
                RoundedRectangle(cornerRadius: 22)
                    .fill(Color(hex: returning ? "C5F0D6" : "E1EDE8"))
                    .overlay(RoundedRectangle(cornerRadius: 22).strokeBorder(Color(hex: "ADC8BE"), lineWidth: 2))
                    .frame(width: rect.width, height: rect.height)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("החזרה למגש")
            .accessibilityIdentifier("magic-tray")
            .position(x: rect.midX, y: rect.midY)
            ForEach(layout.sockets.indices, id: \.self) { i in
                let slot = layout.sockets[i]
                let sent = round.selected == round.puzzle.tray[i]
                Circle()
                    .fill(Color.white.opacity(0.66))
                    .overlay {
                        if sent {
                            Image(systemName: "arrow.uturn.backward")
                                .font(.system(size: layout.piece * 0.41, weight: .bold))
                                .foregroundStyle(Color.tealGame)
                        }
                    }
                    .frame(width: layout.piece * 0.91, height: layout.piece * 0.91)
                    .position(slot)
                    .allowsHitTesting(false).accessibilityHidden(true)
            }
        }
    }

    private func socket(_ slot: Int, _ layout: MagicTriangleLayout) -> some View {
        let size = layout.diameter
        let lit = guide?.slot == slot || drag.flatMap { layout.target(at: $0.point) } == slot
        return Button {
            guard !s.solved else { return }
            s.dismissHint()
            round.tapSlot(slot)
        } label: {
            Circle().fill(Color.white)
                .overlay(Circle().strokeBorder(Color(hex: "B49662"),
                                               style: StrokeStyle(lineWidth: 2, dash: [6, 4])))
                .overlay { if lit { Circle().stroke(Color(hex: "E0721A"), lineWidth: 5) } }
                .frame(width: size, height: size)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("מקום \(slot + 1)")
        .accessibilityValue(guide?.slot == slot ? "רמז" : "")
        .accessibilityIdentifier("magic-slot-\(slot)")
        .accessibilityHidden(round.cells[slot] != nil)
        .position(layout.positions[slot])
    }

    private func token(_ n: Int, _ layout: MagicTriangleLayout) -> some View {
        let slot = round.cells.firstIndex(of: n)
        let index = round.puzzle.tray.firstIndex(of: n)!
        let p = slot.map { layout.positions[$0] } ?? layout.sockets[index]
        let size = slot == nil ? layout.piece : layout.diameter * 0.94
        let slide = DragGesture(minimumDistance: 5, coordinateSpace: .named("magic-triangle"))
            .updating($drag) { value, state, _ in
                if !s.solved { state = (n, value.location) }
            }
            .onEnded { value in
                if layout.tray.contains(value.location) {
                    move(n, to: nil)
                } else if let target = layout.target(at: value.location) {
                    move(n, to: target)
                }
            }
        return Button { tapNumber(n) } label: {
            TriangleToken(n: n, size: size, lit: round.selected == n || guide?.number == n)
                .opacity(drag?.id == n ? 0.23 : 1)
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(slide), preview: { s.reader.preview(spokenNumber(n)) }))
        .accessibilityLabel(String(n))
        .accessibilityValue(slot.map { "מקום \($0 + 1)" } ?? "במגש")
        .accessibilityAddTraits(round.selected == n ? .isSelected : [])
        .accessibilityIdentifier("magic-piece-\(n)")
        .position(p)
    }

    private func controls(_ rect: CGRect) -> some View {
        HStack(spacing: 6) {
            tool("arrow.uturn.backward", PuzzleCommand.back, ready: round.canUndo) { round.undo() }
            tool("arrow.counterclockwise", PuzzleCommand.restart, ready: round.canUndo) { round.reset() }
            Button(action: check) {
                Text("בדיקה").font(.perek(.headline, .bold)).foregroundStyle(Color.white)
                    .lineLimit(1).minimumScaleFactor(0.65)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(Color.tealGame, in: RoundedRectangle(cornerRadius: 13))
            }
            .buttonStyle(.plain)
            .disabled(!round.full || s.solved)
            .opacity(round.full && !s.solved ? 1 : 0.45)
            .accessibilityIdentifier("magic-check")
        }
        .frame(width: rect.width, height: rect.height)
        .position(x: rect.midX, y: rect.midY)
    }

    private func tool(_ icon: String, _ name: String, ready: Bool, action: @escaping () -> Void) -> some View {
        Button {
            s.dismissHint()
            action()
        } label: {
            Image(systemName: icon).font(.title3.bold())
                .foregroundStyle(Color.ink)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(hex: "E3EDE8"), in: RoundedRectangle(cornerRadius: 13))
        }
        .buttonStyle(.plain).disabled(!ready || s.solved).opacity(ready && !s.solved ? 1 : 0.45)
        .accessibilityLabel(name)
        .accessibilityIdentifier("magic-\(icon)")
    }

    private func tapNumber(_ n: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        round.tapNumber(n)
        s.reader.preview(spokenNumber(n))
    }

    private func move(_ n: Int, to slot: Int?) {
        guard !s.solved else { return }
        s.dismissHint()
        round.move(n, to: slot)
    }

    private func check() {
        guard !s.solved, let right = round.check() else { return }
        s.answer(right)
    }
}

private struct TriangleToken: View {
    let n: Int
    let size: CGFloat
    let lit: Bool

    var body: some View {
        ZStack {
            Circle().fill(Color(hex: "AE6D2D"))
            Circle().fill(LinearGradient(colors: [Color(hex: "FFF3BD"), Color(hex: "F6BF56")],
                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                .overlay(Circle().strokeBorder(Color(hex: "DE9C34"), lineWidth: 1.4).padding(size * 0.07))
                .padding(.bottom, 3)
            Text(String(n)).font(.perek(fixed: min(50, size * 0.57), .bold))
                .foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.62)
                .padding(.horizontal, size * 0.1).padding(.bottom, 3)
            if lit { Circle().strokeBorder(Color.tealGame, lineWidth: 4) }
        }
        .frame(width: size, height: size)
        .contentShape(Circle())
    }
}
