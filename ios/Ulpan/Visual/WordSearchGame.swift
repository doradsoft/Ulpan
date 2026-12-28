import SwiftUI

struct WordSearchBook: Decodable {
    struct Entry: Decodable, Equatable {
        let word, art, spelling, ipa: String
        var reading: Reading { Reading(spelling, ipa) }
    }

    struct Topic: Decodable {
        let theme: String
        let words: [Entry]
    }

    let themes: [Topic]

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "word_search", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let book = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing word search topics")
        }
        return book
    }()

    func deal(_ level: Level) -> [WordSearchPuzzle] {
        var random = SystemRandomNumberGenerator()
        return themes.shuffled().prefix(3).map { WordSearchPuzzle.make($0, level: level, using: &random) }
    }
}

/// The grid's physical origin stays at the upper left even in an RTL view.
struct WordSearchGrid {
    enum Axis: CaseIterable, Equatable {
        case left, down, downLeft
        var dx: Int { self == .down ? 0 : -1 }
        var dy: Int { self == .left ? 0 : 1 }
    }

    let side: Int
    var slots: Range<Int> { 0..<(side * side) }
    var axes: [Axis] { side == 9 ? Axis.allCases : [.left, .down] }

    func run(from start: Int, axis: Axis, length: Int) -> [Int]? {
        guard slots.contains(start), length > 1, axes.contains(axis) else { return nil }
        let x = start % side + (length - 1) * axis.dx
        let y = start / side + (length - 1) * axis.dy
        guard (0..<side).contains(x), (0..<side).contains(y) else { return nil }
        let stride = axis.dx + axis.dy * side
        return (0..<length).map { start + $0 * stride }
    }

    func run(from start: Int, to end: Int) -> [Int]? {
        guard slots.contains(start), slots.contains(end), start != end else { return nil }
        let dx = end % side - start % side
        let dy = end / side - start / side
        let length = max(abs(dx), abs(dy)) + 1
        guard let axis = axes.first(where: { $0.dx * (length - 1) == dx && $0.dy * (length - 1) == dy }) else {
            return nil
        }
        return run(from: start, axis: axis, length: length)
    }

    func center(_ slot: Int, unit: CGFloat) -> CGPoint {
        CGPoint(x: (CGFloat(slot % side) + 0.5) * unit, y: (CGFloat(slot / side) + 0.5) * unit)
    }

    func hit(_ point: CGPoint, unit: CGFloat) -> Int? {
        let edge = unit * CGFloat(side)
        guard point.x >= 0, point.x < edge, point.y >= 0, point.y < edge else { return nil }
        return min(side - 1, Int(point.y / unit)) * side + min(side - 1, Int(point.x / unit))
    }
}

struct WordSearchPuzzle {
    let theme: String
    let grid: WordSearchGrid
    let words: [WordSearchBook.Entry]
    let letters: [Character]
    let examples: [[Int]]

    private struct Candidate {
        let axis: WordSearchGrid.Axis
        let slots: [Int]
    }

    static func make<R: RandomNumberGenerator>(_ topic: WordSearchBook.Topic, level: Level,
                                               using random: inout R) -> Self {
        let rank = max(level.rawValue, 1)
        let grid = WordSearchGrid(side: rank * 2 + 3)
        var distinct = Set<String>()
        let pool = topic.words.filter { (2...grid.side).contains($0.word.count) && distinct.insert($0.word).inserted }
        let words = Array(pool.shuffled(using: &random).prefix(rank + 2))
        precondition(words.count == rank + 2)
        let spelling = words.map { Array($0.word) }
        let order = words.indices.sorted { spelling[$0].count > spelling[$1].count }
        let candidates: [[Candidate]] = spelling.map { word in
            var placements = [Candidate]()
            for axis in grid.axes {
                for start in grid.slots {
                    if let run = grid.run(from: start, axis: axis, length: word.count) {
                        placements.append(Candidate(axis: axis, slots: run))
                    }
                }
            }
            return placements.shuffled(using: &random)
        }
        var cells = [Character?](repeating: nil, count: grid.slots.count)
        var runs = Array(repeating: [Int](), count: words.count)
        var directions = [WordSearchGrid.Axis]()
        // Place longer words first. Prefer a new direction and a crossing, keeping the shuffled
        // order inside each priority. Backtrack if the remaining words no longer fit.
        func place(_ step: Int) -> Bool {
            guard step < order.count else { return true }
            let index = order[step]
            let word = spelling[index]
            var buckets = Array(repeating: [Candidate](), count: 4)
            for option in candidates[index] {
                if grid.side == 9 && step == 0 && option.axis != .downLeft { continue }
                guard option.slots.indices.allSatisfy({ offset in
                    let cell = cells[option.slots[offset]]
                    return cell == nil || cell == word[offset]
                }) else { continue }
                // Two words can share a letter but cannot cover each other along the same axis.
                if directions.indices.contains(where: { previous in
                    directions[previous] == option.axis && option.slots.contains(where: runs[order[previous]].contains)
                }) { continue }
                let novel = !directions.contains(option.axis)
                let crosses = option.slots.contains { cells[$0] != nil }
                buckets[(novel ? 2 : 0) + (crosses ? 1 : 0)].append(option)
            }
            for bucket in buckets.reversed() {
                for option in bucket {
                    let before = cells
                    for (slot, letter) in zip(option.slots, word) { cells[slot] = letter }
                    runs[index] = option.slots
                    directions.append(option.axis)
                    if place(step + 1) { return true }
                    directions.removeLast()
                    cells = before
                }
            }
            return false
        }
        guard place(0) else { preconditionFailure("Inconsistent word search lesson") }
        let alphabet = Array("אבגדהוזחטיכלמנסעפצקרשתךםןףץ")
        let letters = cells.map { $0 ?? alphabet.randomElement(using: &random)! }
        return Self(theme: topic.theme, grid: grid, words: words, letters: letters, examples: runs)
    }

    func text(_ cells: [Int]) -> String { String(cells.map { letters[$0] }) }
}

struct WordSearchRound {
    static let question = "מצאו את המילים"

    enum Result: Equatable {
        case pending, wrong, known, found(Int)
    }

    let puzzle: WordSearchPuzzle
    private(set) var marks: [Int: [Int]] = [:]
    private(set) var first: Int?

    init(puzzle: WordSearchPuzzle) { self.puzzle = puzzle }

    var complete: Bool { marks.count == puzzle.words.count }
    var clue: Int? { puzzle.words.indices.first { marks[$0] == nil } }

    func owners(_ slot: Int) -> [Int] { puzzle.words.indices.filter { marks[$0]?.contains(slot) == true } }

    mutating func tap(_ slot: Int) -> Result {
        guard !complete, puzzle.grid.slots.contains(slot) else { return .pending }
        guard let first else {
            self.first = slot
            return .pending
        }
        if first == slot { self.first = nil; return .pending }
        return submit(from: first, to: slot)
    }

    /// The stored examples are for hints only. Mark the actual matching occurrence the child chose.
    mutating func submit(from start: Int, to end: Int) -> Result {
        first = nil
        guard !complete, start != end else { return .pending }
        guard let run = puzzle.grid.run(from: start, to: end) else { return .wrong }
        let value = puzzle.text(run)
        guard let index = puzzle.words.firstIndex(where: { $0.word == value }) else { return .wrong }
        guard marks[index] == nil else { return .known }
        marks[index] = run
        return .found(index)
    }
}

struct WordSearchLayout {
    let wide: Bool
    let columns, rows: Int
    let edge: CGFloat
    let card: CGSize

    init(_ size: CGSize, count: Int) {
        wide = size.width > 445 && size.width > size.height * 1.25
        if wide {
            columns = size.height < CGFloat(count * 53) ? 2 : 1
        } else {
            columns = count == 4 ? 2 : 3
        }
        rows = (count + columns - 1) / columns
        let listWidth = wide ? min(340, size.width * 0.43) : min(670, size.width)
        let width = max(1, (listWidth - 6 * CGFloat(columns - 1)) / CGFloat(columns))
        let listHeight = wide ? size.height : size.height * (count == 3 ? 0.24 : 0.39)
        let height = min(92, max(1, (listHeight - 6 * CGFloat(rows - 1)) / CGFloat(rows)))
        card = CGSize(width: width, height: height)
        let h = wide ? size.height : size.height - height * CGFloat(rows) - 6 * CGFloat(rows - 1) - 10
        let w = wide ? size.width - listWidth - 10 : size.width
        edge = max(1, min(w, h) - 12)
    }
}

private let searchColors = ["21BB96", "669AF2", "EF8A47", "B58AF2", "E782A7"]

struct WordSearchGame: View {
    @ObservedObject var s: GameSession
    @State private var boards = [WordSearchPuzzle]()

    var body: some View {
        ZStack {
            if boards.indices.contains(s.stage) {
                WordSearchBoard(s: s, round: WordSearchRound(puzzle: boards[s.stage]), total: boards.count)
                    .id(s.stage)
            }
        }
        .onAppear {
            guard boards.isEmpty else { return }
            boards = DealHistory.dealRounds(key: "WORD_SEARCH:\(s.level.rawValue)",
                                             signature: \.theme, detail: { String($0.letters) }) {
                WordSearchBook.shared.deal(s.level)
            }
        }
    }
}

private struct WordSearchCard: View {
    @ObservedObject var reader: BoardReader
    let entry: WordSearchBook.Entry
    let size: CGSize
    let tint: Color
    let found, hint: Bool

    var body: some View {
        let reading = entry.reading
        let horizontal = size.width >= 130 && size.width > size.height * 1.72
        let imageSide = horizontal ? min(size.width * 0.34, size.height - 6) : size.height * 0.54
        let fontSize = max(13, min(22, size.height * (horizontal ? 0.44 : 0.30)))
        let title = SpokenText(text: entry.word, active: reader.emphasis(for: reading),
                               emphasis: .perek(fixed: fontSize + 2, .bold), color: Color(hex: "953900"))
            .font(.perek(fixed: fontSize, .bold)).foregroundStyle(Color.ink)
            .lineLimit(1).minimumScaleFactor(0.57)
        let art = Art(entry.art).frame(width: max(1, imageSide), height: max(1, imageSide))
        return Button { reader.preview(reading) } label: {
            Group {
                if horizontal {
                    HStack(spacing: 5) {
                        art
                        title
                    }
                } else {
                    VStack(spacing: 1) {
                        art
                        title
                    }
                }
            }
            .padding(.horizontal, 6)
            .frame(width: size.width, height: size.height)
            .background(hint ? Color(hex: "FFF0BC") : found ? tint.opacity(0.16) : Color.white,
                        in: RoundedRectangle(cornerRadius: 13))
            .overlay(RoundedRectangle(cornerRadius: 13).strokeBorder(
                hint ? Color.orange : found ? tint : Color(hex: "DCCBAF"), lineWidth: hint || found ? 2.5 : 1))
            .overlay(alignment: .topTrailing) {
                if found {
                    Image(systemName: "checkmark.circle.fill").font(.system(size: min(18, size.height * 0.3)))
                        .foregroundStyle(tint, Color.white).padding(2)
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { reader.preview(reading) }))
        .accessibilityLabel(entry.word)
        .accessibilityValue(found ? "נמצאה" : hint ? "רמז" : "")
        .accessibilityIdentifier("word-search-\(entry.art)")
    }
}

private struct WordSearchBoard: View {
    @ObservedObject var s: GameSession
    @State var round: WordSearchRound
    let total: Int
    @GestureState private var drag: (first: Int, last: Int)? = nil
    @State private var miss: [Int]?
    @State private var attempts = 0

    private var puzzle: WordSearchPuzzle { round.puzzle }
    private var grid: WordSearchGrid { puzzle.grid }
    private var hint: Int? { s.hint ? round.clue : nil }

    var body: some View {
        VStack(spacing: 5) {
            HStack(spacing: 10) {
                Text(puzzle.theme).font(.perek(.headline, .bold))
                Text("\(round.marks.count) מתוך \(puzzle.words.count)").font(.perek(.subheadline))
            }
            .foregroundStyle(Color.ink).lineLimit(1).minimumScaleFactor(0.76)
            .accessibilityElement(children: .combine).accessibilityIdentifier("words-count")
            GeometryReader { area in
                let layout = WordSearchLayout(area.size, count: puzzle.words.count)
                Group {
                    if layout.wide {
                        HStack(spacing: 10) {
                            board(layout.edge)
                            list(layout)
                        }
                    } else {
                        VStack(spacing: 10) {
                            board(layout.edge)
                            list(layout)
                        }
                    }
                }.frame(width: area.size.width, height: area.size.height)
            }
        }
        .frame(maxWidth: 1080, maxHeight: 880)
        .onAppear {
            let source = grid.side == 9 ? "מימין לשמאל, מלמעלה למטה או באלכסון שמאלה ולמטה" : "מימין לשמאל או מלמעלה למטה"
            s.begin(total: total, question: WordSearchRound.question, source: source, hint: true, hintDuration: 4.6)
            if s.reader.soundOn { s.reader.prepare(puzzle.words.map(\.reading)) }
        }
        .task(id: attempts) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(470)) } catch { return }
            miss = nil
        }
    }

    private func list(_ layout: WordSearchLayout) -> some View {
        VStack(spacing: 6) {
            ForEach(0..<layout.rows, id: \.self) { row in
                HStack(spacing: 6) {
                    let start = row * layout.columns
                    let end = min(start + layout.columns, puzzle.words.count)
                    ForEach(start..<end, id: \.self) { index in
                        WordSearchCard(reader: s.reader, entry: puzzle.words[index], size: layout.card,
                                       tint: Color(hex: searchColors[index]), found: round.marks[index] != nil,
                                       hint: hint == index)
                    }
                }
            }
        }
    }

    private func board(_ edge: CGFloat) -> some View {
        let unit = edge / CGFloat(grid.side)
        let trace = DragGesture(minimumDistance: 5)
            .updating($drag) { value, held, _ in
                guard let first = grid.hit(value.startLocation, unit: unit),
                      let last = grid.hit(value.location, unit: unit) else { held = nil; return }
                held = (first, last)
            }
            .onEnded { value in
                guard let first = grid.hit(value.startLocation, unit: unit),
                      let last = grid.hit(value.location, unit: unit) else { return }
                if first == last { choose(last) } else { choose(last, start: first) }
            }
        let tap = SpatialTapGesture().onEnded { value in
            if let cell = grid.hit(value.location, unit: unit) { choose(cell) }
        }
        return ZStack(alignment: .topLeading) {
            Canvas { context, _ in
                drawGrid(in: &context, unit: unit)
            }
            ForEach(grid.slots, id: \.self) { slot in
                Text(String(puzzle.letters[slot])).font(.perek(fixed: unit * 0.57, .bold))
                    .foregroundStyle(Color.ink).position(grid.center(slot, unit: unit))
            }
        }
        .frame(width: edge, height: edge)
        .background(.white)
        .contentShape(Rectangle())
        .gesture(trace.exclusively(before: tap))
        .accessibilityRepresentation {
            ForEach(grid.slots, id: \.self) { slot in
                let address = "שורה \(slot / grid.side + 1), עמודה \(slot % grid.side + 1) משמאל"
                Button("\(String(puzzle.letters[slot])), \(address)") { choose(slot) }
                    .accessibilityAddTraits(round.first == slot ? .isSelected : [])
                    .accessibilityIdentifier("word-search-slot-\(slot)")
            }
        }
        .accessibilityIdentifier("word-search-grid")
        .clipShape(RoundedRectangle(cornerRadius: unit * 0.2))
        .padding(5)
        .background(Color(hex: "CCB991"), in: RoundedRectangle(cornerRadius: unit * 0.2 + 5))
        .environment(\.layoutDirection, .leftToRight)
    }

    private func drawGrid(in context: inout GraphicsContext, unit: CGFloat) {
        for slot in grid.slots {
            let point = grid.center(slot, unit: unit)
            let size = unit * 0.96
            let rect = CGRect(x: point.x - size / 2, y: point.y - size / 2, width: size, height: size)
            let even = (slot / grid.side + slot % grid.side).isMultiple(of: 2)
            context.fill(Path(roundedRect: rect, cornerRadius: unit * 0.12),
                         with: .color(Color(hex: even ? "FFF8E9" : "FBF2DE")))
        }
        for i in puzzle.words.indices {
            if let path = round.marks[i] {
                paint(path, color: Color(hex: searchColors[i]), unit: unit, in: &context)
            }
        }
        if let hint {
            paint(puzzle.examples[hint], color: Color(hex: "FFC03F"), unit: unit, in: &context)
        }
        if let drag {
            let path = grid.run(from: drag.first, to: drag.last)
            let color: Color = path != nil || drag.first == drag.last ? .tealGame : .red
            paint(path ?? [drag.first, drag.last], color: color, unit: unit, in: &context)
        } else if let anchor = round.first {
            paint([anchor], color: .tealGame, unit: unit, in: &context)
        } else if let miss {
            paint(miss, color: .red, unit: unit, in: &context)
        }
        // A separate arc for each word keeps both marks legible on a shared letter.
        for slot in grid.slots {
            let owners = round.owners(slot)
            guard owners.count > 1 else { continue }
            let delta = 360 / Double(owners.count)
            for (i, owner) in owners.enumerated() {
                var arc = Path()
                arc.addArc(center: grid.center(slot, unit: unit), radius: unit * 0.41,
                           startAngle: .degrees(Double(i) * delta + 4),
                           endAngle: .degrees(Double(i + 1) * delta - 4), clockwise: false)
                context.stroke(arc, with: .color(Color(hex: searchColors[owner])), lineWidth: unit * 0.063)
            }
        }
    }

    private func paint(_ slots: [Int], color: Color, unit: CGFloat, in context: inout GraphicsContext) {
        guard let first = slots.first, let last = slots.last else { return }
        let start = grid.center(first, unit: unit), end = grid.center(last, unit: unit)
        let width = unit * 0.8
        if first == last {
            let rect = CGRect(x: start.x - width / 2, y: start.y - width / 2, width: width, height: width)
            context.fill(Path(ellipseIn: rect), with: .color(color.opacity(0.28)))
            context.stroke(Path(ellipseIn: rect), with: .color(color), lineWidth: unit * 0.055)
        } else {
            var path = Path()
            path.move(to: start)
            path.addLine(to: end)
            let band = path.strokedPath(StrokeStyle(lineWidth: width, lineCap: .round))
            context.fill(band, with: .color(color.opacity(0.25)))
            context.stroke(band, with: .color(color.opacity(0.84)), lineWidth: unit * 0.049)
        }
    }

    private func choose(_ end: Int, start: Int? = nil) {
        guard !s.solved else { return }
        let from = start ?? round.first
        miss = nil
        let result: WordSearchRound.Result
        if let start { result = round.submit(from: start, to: end) }
        else { result = round.tap(end) }
        switch result {
        case .pending, .known: break
        case .wrong:
            if let from { miss = grid.run(from: from, to: end) ?? [from, end] }
            attempts += 1
            s.answer(false)
        case let .found(index):
            s.dismissHint()
            s.reader.politely { s.reader.preview(puzzle.words[index].reading) }
            if round.complete { s.answer(true) }
        }
    }
}
