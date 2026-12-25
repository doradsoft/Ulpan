import SwiftUI

/// A magic square with `blanks`. The `tray` has numbers for them, and when it is empty they are typed. The sum may be `told`.
/// Keep everything here in sync with Compose.
struct SquareBoard {
    static let question = "כל שורה, טור ואלכסון שווים!", done = "ריבוע קסם!", miss = "עוד לא שווה!", magicSum = "סכום הקסם", erase = "מוחקים"
    static let three = [2, 7, 6, 9, 5, 1, 4, 3, 8]
    static let four = [[16, 3, 2, 13, 5, 10, 11, 8, 9, 6, 7, 12, 4, 15, 14, 1], [7, 12, 1, 14, 2, 13, 8, 11, 16, 3, 10, 5, 9, 6, 15, 4]]

    let size: Int, solution: [Int], blanks: [Int], tray: [Int], told: Bool
    /// The sum of every line.
    let magic: Int
    /// Rows, columns, and the two diagonals.
    let lines: [[Int]]
    /// What stands on every blank: a place in the tray, or the number that was typed.
    private(set) var put = [Int: Int]()
    var chosen: Int?

    init(_ solution: [Int], blanks: [Int], tray: [Int], told: Bool = false) {
        size = solution.count == 9 ? 3 : 4
        self.solution = solution
        self.blanks = blanks
        self.tray = tray
        self.told = told
        magic = solution.prefix(size).reduce(0, +)
        lines = Self.lines(size)
        chosen = tray.isEmpty ? blanks.first : nil
    }

    static func lines(_ size: Int) -> [[Int]] {
        let all = Array(0..<size)
        let rows = all.map { row in all.map { row * size + $0 } }, columns = all.map { column in all.map { $0 * size + column } }
        return rows + columns + [all.map { $0 * size + $0 }, all.map { $0 * size + size - 1 - $0 }]
    }

    var typed: Bool { tray.isEmpty }
    var source: String {
        if told { return "סכום הקסם הוא \(magic), בכל שורה, בכל טור ובשני האלכסונים" }
        return typed ? "מוצאים את סכום הקסם בשורה מלאה, ומקלידים את המספרים" : "מוצאים את סכום הקסם בשורה מלאה, ומשלימים את כל השאר"
    }

    func value(_ cell: Int) -> Int? {
        guard blanks.contains(cell) else { return solution[cell] }
        return put[cell].map { typed ? $0 : tray[$0] }
    }

    func sum(_ line: [Int]) -> Int { line.reduce(0) { $0 + (value($1) ?? 0) } }
    func full(_ line: [Int]) -> Bool { line.allSatisfy { value($0) != nil } }
    func right(_ line: [Int]) -> Bool { full(line) && sum(line) == magic }

    private var result: Bool? {
        guard put.count == blanks.count else { return nil }
        let right = lines.allSatisfy { right($0) }
        return right || !typed ? right : nil
    }

    /// Puts a stone of the tray on a blank. What was there goes back to the tray.
    mutating func place(_ stone: Int, on cell: Int) -> Bool? {
        guard blanks.contains(cell), put[cell] != stone else { return nil }
        put = put.filter { $0.value != stone }
        put[cell] = stone
        return result
    }

    mutating func lift(_ cell: Int) { put[cell] = nil }

    /// Adds a digit to the chosen blank, or takes one off when it is nil.
    mutating func type(_ digit: Int?) -> Bool? {
        guard let cell = chosen else { return nil }
        let now = put[cell] ?? 0
        var next = now / 10
        if let digit { next = now * 10 + digit > 99 ? digit : now * 10 + digit }
        put[cell] = next == 0 ? nil : next
        return result
    }

    /// The blank that should be looked at now: a wrong one, or else one whose line has everything but it.
    var next: Int? {
        let left = blanks.filter { value($0) == nil }
        if let wrong = blanks.first(where: { !left.contains($0) && value($0) != solution[$0] }) { return wrong }
        for line in lines {
            let missing = line.filter { left.contains($0) }
            if missing.count == 1 { return missing[0] }
        }
        return left.first
    }

    // MARK: Dealing

    /// Turned and mirrored in one of eight ways, every number becomes `times * n + plus`.
    private static func changed(_ base: [Int], _ size: Int, _ times: Int, _ plus: Int) -> [Int] {
        var cells = base
        for _ in 0..<Int.random(in: 0..<4) {
            let old = cells
            cells = old.indices.map { old[(size - 1 - $0 % size) * size + $0 / size] }
        }
        if Bool.random() {
            let old = cells
            cells = old.indices.map { old[$0 / size * size + size - 1 - $0 % size] }
        }
        return cells.map { $0 * times + plus }
    }

    /// Whether the blanks can be found one after the other, each from a line in which only it is missing.
    /// The whole sum is known, because it is told or because some line is full.
    static func findable(_ size: Int, _ blanks: [Int], told: Bool) -> Bool {
        let lines = lines(size)
        var left = Set(blanks)
        if !told, !lines.contains(where: { left.isDisjoint(with: $0) }) { return false }
        while !left.isEmpty {
            var found: Int?
            for line in lines where found == nil {
                let missing = line.filter { left.contains($0) }
                if missing.count == 1 { found = missing[0] }
            }
            guard let one = found else { return false }
            left.remove(one)
        }
        return true
    }

    private static func square(_ solution: [Int], _ missing: Int, told: Bool = false, extra: Int = 0, tray: Bool = true) -> SquareBoard {
        let size = solution.count == 9 ? 3 : 4, low = solution.min() ?? 0, high = solution.max() ?? 0
        var blanks = [Int]()
        repeat { blanks = Array(solution.indices.shuffled().prefix(missing)).sorted() } while !findable(size, blanks, told: told)
        // Numbers that do not belong, next to those that do.
        let others = ((low - 2)...(high + 2)).filter { !solution.contains($0) && ($0 > 0 || low < 0) }.shuffled().prefix(extra)
        return SquareBoard(solution, blanks: blanks, tray: tray ? (blanks.map { solution[$0] } + others).shuffled() : [], told: told)
    }

    static func deal(level: Level) -> [SquareBoard] {
        func small(_ times: Int, _ plus: Int) -> [Int] { changed(three, 3, times, plus) }
        func large() -> [Int] { changed(four.randomElement()!, 4, 1, Int.random(in: 0...5)) }
        switch level {
        case .big:
            return [square(small(1, Int.random(in: 1...9)), 4), square(small(2, Int.random(in: -1...3)), 5), square(small(Int.random(in: 1...3), Int.random(in: 0...5)), 5, extra: 2)]
        case .teen:
            let signed = small(Int.random(in: 1...2), 0), middle = signed[4]
            return [square(large(), 5), square(signed.map { $0 - middle }, 5, extra: 1), square(small(Int.random(in: 1...3), Int.random(in: 0...9)), 5, tray: false), square(large(), 8, told: true)]
        default:
            return [square(small(1, 0), 2, told: true, extra: 1), square(small(1, Int.random(in: 0...2)), 3, told: true), square(small(1, Int.random(in: 1...5)), 3, told: true, extra: 1)]
        }
    }
}

struct SquaresGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [SquareBoard]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { SquareView(s: s, board: rounds[s.stage], total: rounds.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "MAGIC_SQUARES:\(s.level.rawValue)", signature: { $0.map { "\($0.solution)\($0.blanks)" }.joined(separator: ";") }) {
                    SquareBoard.deal(level: s.level)
                }
            }
        }
    }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

/// With a real minus, which stays on the left.
private func written(_ number: Int) -> String { number < 0 ? "\u{2066}−\(-number)\u{2069}" : "\(number)" }

private let gold = Color(hex: "F2B632")

/// Small tiles on the wall behind the board.
private struct SquareMosaic: View {
    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 12)) { time in
            Canvas { ctx, size in
                let clock = moment(time.date), step: CGFloat = 34, colors = ["2F86A6", "3BA99C", "F2B632", "2B6C99"].map { Color(hex: $0) }
                for row in 0...Int(size.height / step) {
                    for column in 0...Int(size.width / step) {
                        let kind = (row * 7 + column * 13 + row * column) % 11
                        guard kind < 4 else { continue }
                        let rect = CGRect(x: CGFloat(column) * step + 1, y: CGFloat(row) * step + 1, width: step - 2, height: step - 2)
                        ctx.fill(Path(roundedRect: rect, cornerRadius: 6), with: .color(colors[kind].opacity(0.16 + 0.06 * sin(clock + Double(row + column * 2)))))
                    }
                }
            }
        }
        .background(LinearGradient(colors: [Color(hex: "17476B"), Color(hex: "0F2F4C")], startPoint: .top, endPoint: .bottom))
        .allowsHitTesting(false).accessibilityHidden(true)
    }
}

private struct SquareStone: View {
    let number: Int?, blank: Bool, shines: Bool, lit: Bool, side: CGFloat

    var body: some View {
        let round = RoundedRectangle(cornerRadius: side * 0.17), color = shines ? ("FFF1C0", "FFE08A", "B39D61") : blank ? ("C1EEE6", "8FE0D2", "649D93") : ("F7EFE0", "F1E3C8", "A99F8C")
        ZStack {
            if let number {
                round.fill(Color(hex: color.2))
                round.fill(LinearGradient(colors: [Color(hex: color.0), Color(hex: color.1)], startPoint: .top, endPoint: .bottom)).padding(.bottom, 6)
                if lit { round.stroke(Color(hex: "FF9F1C"), lineWidth: 5) }
                label(written(number), side * 0.36).lineLimit(1)
            } else {
                round.fill(Color(hex: "061A2B").opacity(0.33))
                round.stroke(lit ? Color(hex: "FFC23C") : Color(hex: "BFE3F5").opacity(0.6), style: StrokeStyle(lineWidth: lit ? 5 : 3, dash: [9, 7]))
            }
        }
        .padding(4).frame(width: side, height: side)
    }
}

/// The sum of a line up to now. It is gold when the line is right, and red when it is full and is not.
private struct SquareMedal: View {
    let now: Int, right: Bool, full: Bool, side: CGFloat
    /// Which way a diagonal goes from here, down or up.
    let down: Bool?

    var body: some View {
        let color = right ? gold : Color(hex: full ? "E77B66" : "3E7196")
        ZStack {
            if let down { Capsule().fill(right ? gold : Color(hex: "3E7196")).frame(width: side * 0.3, height: side * 0.15).offset(x: side * 0.55).rotationEffect(.degrees(down ? 45 : -45)) }
            Circle().fill(color).padding(side * 0.03)
            Circle().stroke(.white.opacity(right ? 0.9 : 0.35), lineWidth: 2).padding(side * 0.1)
            label(written(now), side * 0.3, right ? .ink : .white).lineLimit(1)
        }
        .frame(width: side, height: side)
    }
}

/// Stones in a mosaic. Every line has a medal with its sum, and a line that is right shines.
private struct SquareView: View {
    @ObservedObject var s: GameSession
    @State var board: SquareBoard
    let total: Int
    @State private var frames = [Int: CGRect]()
    @State private var picked: Int?
    @State private var over: Int?

    private var size: Int { board.size }
    private var help: Int? { s.hint && !s.solved ? board.next : nil }
    private var needed: Int? { help.flatMap { board.value($0) == nil ? board.solution[$0] : nil } }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in scene(area.size) }.clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved { if board.typed { keys } else { stones } }
        }
        .coordinateSpace(name: "squares")
        .onAppear { s.begin(total: total, question: SquareBoard.question, source: board.source, hint: true) }
    }

    private func finish(_ result: Bool?) {
        if let result { s.answer(result, completionName: SquareBoard.done, missName: SquareBoard.miss) }
    }

    private func drop(_ stone: Int, _ cell: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        if let result = board.place(stone, on: cell) { finish(result) } else { s.reader.preview(spokenNumber(board.tray[stone])) }
    }

    private func tap(_ cell: Int) {
        if !s.solved, board.blanks.contains(cell) {
            if board.typed { board.chosen = cell } else if let picked { return drop(picked, cell) } else { board.lift(cell) }
        }
        say(cell)
    }

    private func say(_ cell: Int) { if let number = board.value(cell) { s.reader.preview(spokenNumber(number)) } }

    // MARK: The tray and the keys

    private var stones: some View {
        PrayerHand(s: s, cards: Array(board.tray.indices), height: 60, narrow: board.tray.count > 6 ? 4 : min(board.tray.count, 5), words: true, space: "squares", name: { "\(board.tray[$0])" }, shown: { stone in !board.put.values.contains(stone) },
                   lit: { picked == $0 || needed == board.tray[$0] }, shake: { _ in 0 }, hover: { point in over = point.flatMap(under) },
                   drop: { stone, point in if let cell = under(point) { drop(stone, cell) } }, tap: { stone in
            guard !s.solved else { return }
            picked = picked == stone ? nil : stone
            s.reader.preview(spokenNumber(board.tray[stone]))
        }) { stone in label(written(board.tray[stone]), 28).lineLimit(1) }
            .zIndex(1)
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private var keys: some View {
        VStack(spacing: 8) {
            HStack(spacing: 8) { ForEach(1...6, id: \.self) { key($0) } }
            HStack(spacing: 8) {
                ForEach([7, 8, 9, 0], id: \.self) { key($0) }
                key(nil)
            }
        }
    }

    private func key(_ digit: Int?) -> some View {
        let say: () -> Void = { if let digit { s.reader.preview(spokenNumber(digit)) } else { s.reader.preview(SquareBoard.erase) } }
        return Button {
            guard !s.solved else { return }
            s.dismissHint()
            finish(board.type(digit))
        } label: {
            label(digit.map { "\($0)" } ?? SquareBoard.erase, digit == nil ? 19 : 26).lineLimit(1).frame(maxWidth: .infinity).frame(height: 54).background(Color(hex: digit == nil ? "FFD9CF" : "E6E0F5"), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(preview: say)).accessibilityIdentifier("key-\(digit.map { "\($0)" } ?? "erase")")
    }

    // MARK: The board

    private func scene(_ area: CGSize) -> some View {
        let count = CGFloat(size), side = max(1, min(area.width / (count + 1.15), area.height / (count + 1.75), 132))
        let left = (area.width - side * (count + 0.95)) / 2 + side * 0.92, top = (area.height - side * (count + 1.55)) / 2
        let origin = CGPoint(x: left, y: top + side * 0.8)
        return ZStack {
            SquareMosaic()
            title.position(x: area.width / 2, y: top + side * 0.35)
            beams(origin, side)
            ForEach(board.lines.indices, id: \.self) { medal($0, side).position(place($0, origin, side)) }
            ForEach(board.solution.indices, id: \.self) { cell in stone(cell, side).position(middle(cell, origin, side)) }
        }
        .frame(width: area.width, height: area.height)
    }

    private func middle(_ cell: Int, _ origin: CGPoint, _ side: CGFloat) -> CGPoint {
        CGPoint(x: origin.x + side * (CGFloat(cell % size) + 0.5), y: origin.y + side * (CGFloat(cell / size) + 0.5))
    }

    /// The sum of magic is written above the board.
    private var title: some View {
        let known = board.told || s.solved
        return Button { if known { s.say([SquareBoard.magicSum, "\(board.magic)"]) } else { s.reader.preview(SquareBoard.magicSum) } } label: {
            HStack(spacing: 10) {
                label(known ? "\(board.magic)" : "?", 28).lineLimit(1)
                label(SquareBoard.magicSum, 19).lineLimit(1)
            }
            .fixedSize().padding(.horizontal, 18).padding(.vertical, 4).background(gold, in: Capsule())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(SquareBoard.magicSum) }))
    }

    private func beams(_ origin: CGPoint, _ side: CGFloat) -> some View {
        let lines = board.lines.filter { board.right($0) }.map { (middle($0[0], origin, side), middle($0[$0.count - 1], origin, side)) }
        return Canvas { ctx, _ in
            for line in lines {
                var beam = Path()
                beam.move(to: line.0)
                beam.addLine(to: line.1)
                ctx.stroke(beam, with: .color(gold.opacity(0.5)), style: StrokeStyle(lineWidth: side * 0.3, lineCap: .round))
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    /// Medals of rows are on the left, those of columns below, and those of diagonals in the corners.
    private func place(_ i: Int, _ origin: CGPoint, _ side: CGFloat) -> CGPoint {
        let half = side * 0.37, aside = origin.x - side * 0.92 + half, below = origin.y + side * (CGFloat(size) - 0.08) + half
        if i < size { return CGPoint(x: aside, y: origin.y + side * (CGFloat(i) + 0.5)) }
        if i < size * 2 { return CGPoint(x: origin.x + side * (CGFloat(i - size) + 0.5), y: below) }
        return CGPoint(x: aside, y: i == size * 2 ? origin.y - side * 0.82 + half : below)
    }

    private func medal(_ i: Int, _ side: CGFloat) -> some View {
        let line = board.lines[i], now = board.sum(line), slanted: Bool? = i < size * 2 ? nil : i == size * 2
        return Button { s.reader.preview(spokenNumber(now)) } label: { SquareMedal(now: now, right: board.right(line), full: board.full(line), side: side * 0.74, down: slanted) }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(spokenNumber(now)) })).accessibilityLabel("\(now)")
    }

    private func stone(_ cell: Int, _ side: CGFloat) -> some View {
        let blank = board.blanks.contains(cell), number = board.value(cell) ?? (s.solved ? board.solution[cell] : nil)
        let shines = s.solved || board.lines.contains { $0.contains(cell) && board.right($0) }
        let lit = over == cell || help == cell || board.typed && !s.solved && board.chosen == cell
        return Button { tap(cell) } label: {
            TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
                SquareStone(number: number, blank: blank, shines: shines, lit: lit, side: side)
                    .scaleEffect(s.solved ? 1 + 0.05 * sin(moment(time.date) * 4 - Double(cell % size + cell / size) * 0.7) : 1)
            }
        }
        .buttonStyle(AnswerStyle(preview: { say(cell) })).modifier(Placed(space: "squares") { if blank { frames[cell] = $0 } })
        .accessibilityLabel(number.map { "\($0)" } ?? "ריק").accessibilityIdentifier("cell-\(cell)")
    }
}
