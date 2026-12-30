import SwiftUI

struct SumPyramid {
    struct Step: Equatable {
        let target, a, b: Int
        let subtract: Bool
    }

    struct Triangle {
        let top, left, right: Int

        func deduction(_ known: Set<Int>) -> Step? {
            switch (known.contains(top), known.contains(left), known.contains(right)) {
            case (false, true, true): return Step(target: top, a: left, b: right, subtract: false)
            case (true, false, true): return Step(target: left, a: top, b: right, subtract: true)
            case (true, true, false): return Step(target: right, a: top, b: left, subtract: true)
            default: return nil
            }
        }
    }

    static func offset(_ row: Int) -> Int { row * (row + 1) / 2 }

    let rows: Int
    let values: [Int]
    let given: Set<Int>
    let triangles: [Triangle]
    var signature: String { values.suffix(rows).map { String($0) }.joined(separator: ",") }

    /// Derive a move from the visible bricks alone, preferring the child's selected brick.
    func deduction(_ known: Set<Int>, preferred: Int? = nil) -> Step? {
        var first: Step?
        for triangle in triangles {
            guard let step = triangle.deduction(known) else { continue }
            if preferred == nil || preferred == step.target { return step }
            if first == nil { first = step }
        }
        return first
    }

    static func deal<R: RandomNumberGenerator>(_ level: Level, using random: inout R) -> [Self] {
        let rows = level == .teen ? 5 : level == .big ? 4 : 3
        let maximum = rows == 5 ? 15 : rows == 4 ? 9 : 4
        let base = offset(rows - 1), count = offset(rows)
        var triangles = [Triangle]()
        for row in (0..<(rows - 1)).reversed() {
            for col in 0...row {
                let left = offset(row + 1) + col
                triangles.append(Triangle(top: offset(row) + col, left: left, right: left + 1))
            }
        }

        // Draw from the remaining base codes directly without building a table of 15⁵ bases.
        let possible = (0..<rows).reduce(1) { total, _ in total * maximum }
        var used = [Int]()
        return (0..<4).map { _ in
            var code = Int.random(in: 0..<(possible - used.count), using: &random)
            for past in used.sorted() where code >= past { code += 1 }
            used.append(code)
            var values = Array(repeating: 0, count: count)
            for i in base..<count {
                values[i] = 1 + code % maximum
                code /= maximum
            }
            for t in triangles { values[t.top] = values[t.left] + values[t.right] }
            let given = givens(rows: rows, triangles: triangles, using: &random)
            return Self(rows: rows, values: values, given: given, triangles: triangles)
        }
    }

    private static func givens<R: RandomNumberGenerator>(rows: Int, triangles: [Triangle],
                                                        using random: inout R) -> Set<Int> {
        let base = offset(rows - 1), count = offset(rows)
        if rows == 3 { return Set(base..<count) }
        // A missing bottom brick forces subtraction. Also leave work above the first sums.
        let missing = Int.random(in: base..<count, using: &random)
        let upper = Int.random(in: 1..<offset(rows - 2), using: &random)
        let eligible = (0..<count).filter { $0 != missing && $0 != upper }
        for _ in 0..<20 {
            let given = Set(eligible.shuffled(using: &random).prefix(rows))
            var known = given
            while let step = triangles.lazy.compactMap({ $0.deduction(known) }).first {
                known.insert(step.target)
            }
            if known.count == count { return given }
        }
        // A parent of the missing brick plus its sibling recovers the whole base.
        let parent = offset(rows - 2) + min(missing - base, rows - 2)
        var given = Set(base..<count)
        given.remove(missing)
        given.insert(parent)
        return given
    }
}

struct SumPyramidRound {
    static let question = "השלימו את הפירמידה"
    static let rule = "כל לבנה היא סכום שתי הלבנים שמתחתיה"

    enum Check: Equatable { case empty, wrong, correct, finished }

    let puzzle: SumPyramid
    private(set) var known: Set<Int>
    private(set) var selected: Int?
    private(set) var drafts: [String]
    private(set) var errors = Set<Int>()

    init(_ puzzle: SumPyramid) {
        self.puzzle = puzzle
        known = puzzle.given
        selected = puzzle.deduction(puzzle.given)?.target
        drafts = Array(repeating: "", count: puzzle.values.count)
    }

    var complete: Bool { known.count == puzzle.values.count }
    var entryCorrect: Bool {
        guard let selected else { return false }
        return Int(drafts[selected]) == puzzle.values[selected]
    }
    var hint: SumPyramid.Step? { puzzle.deduction(known, preferred: selected) }

    func display(_ cell: Int) -> String {
        known.contains(cell) ? String(puzzle.values[cell]) : drafts[cell]
    }

    mutating func select(_ cell: Int) {
        guard puzzle.values.indices.contains(cell), !known.contains(cell) else { return }
        selected = cell
    }

    mutating func type(_ digit: Int) {
        guard let cell = selected, (0...9).contains(digit) else { return }
        if errors.remove(cell) != nil || drafts[cell] == "0" { drafts[cell] = "" }
        if drafts[cell].count < 3 { drafts[cell] += String(digit) }
    }

    mutating func erase() {
        guard let cell = selected, !drafts[cell].isEmpty else { return }
        drafts[cell].removeLast()
        errors.remove(cell)
    }

    mutating func check() -> Check {
        guard let cell = selected, !drafts[cell].isEmpty else { return .empty }
        guard entryCorrect else {
            errors.insert(cell)
            return .wrong
        }
        known.insert(cell)
        selected = puzzle.deduction(known)?.target
        return complete ? .finished : .correct
    }
}

struct SumPyramidLayout {
    let wide: Bool
    let brick, key: CGSize

    init(_ area: CGSize, rows: Int) {
        let count = CGFloat(rows)
        wide = area.width >= 490 && area.width > area.height * 1.2
        let pad = wide ? min(340, area.width * 0.38) : min(360, area.width)
        let keyHeight = min(68, max(35, ((wide ? area.height : area.height * 0.43) - 50) / 4))
        key = CGSize(width: max(1, (pad - 12) / 3), height: keyHeight)
        let width = wide ? area.width - pad - 12 : area.width
        let height = wide ? area.height : area.height - keyHeight * 4 - 62
        let w = max(1, min(148, (width - 4 * (count - 1)) / count))
        let h = max(33, min(w * 0.8, (height - 32 - 3 * (count - 1)) / count))
        brick = CGSize(width: min(w, h * 1.94), height: h)
    }
}

struct SumPyramidGame: View {
    @ObservedObject var s: GameSession
    @State private var boards = [SumPyramid]()

    var body: some View {
        ZStack {
            if boards.indices.contains(s.stage) {
                PyramidBoard(s: s, round: SumPyramidRound(boards[s.stage]), total: boards.count)
                    .id(s.stage)
            }
        }
        .onAppear {
            guard boards.isEmpty else { return }
            boards = DealHistory.dealRounds(key: "SUM_PYRAMID:\(s.level.rawValue)", signature: \.signature) {
                var random = SystemRandomNumberGenerator()
                return SumPyramid.deal(s.level, using: &random)
            }
        }
    }
}

private struct PyramidBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SumPyramidRound
    let total: Int

    private var hint: SumPyramid.Step? { s.hint ? round.hint : nil }
    private var active: Int? { hint?.target ?? round.selected }
    private var canCheck: Bool { active.map { !round.drafts[$0].isEmpty } ?? false }

    var body: some View {
        GeometryReader { area in
            let layout = SumPyramidLayout(area.size, rows: round.puzzle.rows)
            ScrollView(.vertical, showsIndicators: false) {
                Group {
                    if layout.wide {
                        HStack(spacing: 12) {
                            pyramid(layout.brick)
                            pad(layout.key)
                        }
                    } else {
                        VStack(spacing: 12) {
                            pyramid(layout.brick)
                            pad(layout.key)
                        }
                    }
                }
                .frame(maxWidth: .infinity, minHeight: area.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .onAppear {
            s.begin(total: total, question: SumPyramidRound.question,
                    source: SumPyramidRound.rule, hint: true, hintDuration: 4.4)
            s.onEnter = check
        }
        .onDisappear { s.onEnter = nil }
    }

    private func pyramid(_ size: CGSize) -> some View {
        let count = CGFloat(round.puzzle.rows)
        return VStack(spacing: 0) {
            Button { s.reader.preview(SumPyramidRound.rule) } label: {
                Text(SumPyramidRound.rule)
                    .font(.perek(.headline, .bold)).lineLimit(1).minimumScaleFactor(0.6)
                    .foregroundStyle(Color.ink)
                    .frame(width: size.width * count + 4 * (count - 1), height: 32)
            }
            .buttonStyle(.plain)
            VStack(spacing: 3) {
                ForEach(0..<round.puzzle.rows, id: \.self) { row in
                    HStack(spacing: 4) {
                        ForEach(0...row, id: \.self) { column in
                            brick(row, column, size)
                        }
                    }
                }
            }
            .environment(\.layoutDirection, .leftToRight)
        }
    }

    private func brick(_ row: Int, _ column: Int, _ size: CGSize) -> some View {
        let cell = SumPyramid.offset(row) + column
        let known = round.known.contains(cell)
        let entered = round.display(cell)
        let correct = known && !round.puzzle.given.contains(cell)
        let wrong = round.errors.contains(cell)
        let support = hint?.a == cell || hint?.b == cell
        let say: () -> Void = {
            if let n = Int(entered) { s.reader.preview(spokenNumber(n)) }
        }
        return Button {
            if known { say() }
            else {
                s.dismissHint()
                round.select(cell)
            }
        } label: {
            PyramidBrick(size: size, text: entered, given: round.puzzle.given.contains(cell),
                         correct: correct, wrong: wrong, support: support, selected: active == cell)
        }
        .buttonStyle(AnswerStyle(preview: say))
        .accessibilityLabel("שורה \(row + 1), לבנה \(column + 1)")
        .accessibilityValue((entered.isEmpty ? "ריקה" : entered) + (wrong ? ", נסו שוב" : correct ? ", נכון" : ""))
        .accessibilityAddTraits(active == cell ? .isSelected : [])
        .accessibilityIdentifier("pyramid-cell-\(cell)")
    }

    private func pad(_ key: CGSize) -> some View {
        VStack(spacing: 6) {
            message.frame(width: key.width * 3 + 12, height: 26)
            ForEach(0..<3, id: \.self) { row in
                HStack(spacing: 6) {
                    ForEach(1...3, id: \.self) { column in
                        digit(row * 3 + column, key)
                    }
                }
            }
            HStack(spacing: 6) {
                Button { edit { $0.erase() } } label: {
                    Image(systemName: "delete.backward")
                        .font(.system(size: key.height * 0.5))
                        .frame(width: key.width, height: key.height)
                        .foregroundStyle(Color.ink)
                        .background(Color(hex: "E4EFEA"), in: RoundedRectangle(cornerRadius: 11))
                }
                .buttonStyle(.plain).keyboardShortcut(.delete, modifiers: [])
                .disabled(!canCheck)
                .accessibilityLabel("מחיקה")
                digit(0, key)
                Button(action: check) {
                    Text("בדיקה")
                        .font(.perek(fixed: min(25, key.height * 0.58), .bold))
                        .lineLimit(1).minimumScaleFactor(0.65)
                        .frame(width: key.width, height: key.height)
                        .foregroundStyle(Color.white)
                        .background(Color.tealGame, in: RoundedRectangle(cornerRadius: 11))
                }
                .buttonStyle(.plain)
                .disabled(!canCheck)
                .opacity(canCheck ? 1 : 0.45)
                .accessibilityIdentifier("pyramid-check")
            }
        }
        .environment(\.layoutDirection, .leftToRight)
        .disabled(s.solved)
    }

    private var message: some View {
        Group {
            if let hint {
                let values = round.puzzle.values
                Text(verbatim: "\u{2066}\(values[hint.a]) \(hint.subtract ? "−" : "+") \(values[hint.b]) = ?\u{2069}")
                    .foregroundStyle(Color(hex: "8C4707"))
            } else if s.solved {
                Text("הפירמידה הושלמה!")
            } else if let cell = active, round.errors.contains(cell) {
                Text("נסו שוב").foregroundStyle(Color(hex: "BA2D31"))
            } else {
                Text("הקלידו מספר")
            }
        }
        .font(.perek(.headline, .bold))
        .lineLimit(1).minimumScaleFactor(0.64)
        .foregroundStyle(Color.ink)
    }

    private func digit(_ n: Int, _ key: CGSize) -> some View {
        Button { edit { $0.type(n) } } label: {
            Text(String(n))
                .font(.perek(fixed: min(34, key.height * 0.66), .bold))
                .foregroundStyle(Color.ink)
                .frame(width: key.width, height: key.height)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 11))
                .overlay(RoundedRectangle(cornerRadius: 11).strokeBorder(Color(hex: "ABCCC3")))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(spokenNumber(n)) }))
        .keyboardShortcut(KeyEquivalent(Character(String(n))), modifiers: [])
        .accessibilityIdentifier("pyramid-key-\(n)")
    }

    private func edit(_ action: (inout SumPyramidRound) -> Void) {
        guard !s.solved, let active else { return }
        s.dismissHint()
        round.select(active)
        action(&round)
        if round.entryCorrect { check() }
    }

    private func check() {
        guard !s.solved, canCheck, let active else { return }
        s.dismissHint()
        round.select(active)
        switch round.check() {
        case .empty: break
        case .wrong: s.answer(false)
        case .correct: s.reader.preview(spokenNumber(round.puzzle.values[active]))
        case .finished: s.answer(true)
        }
    }
}

private struct PyramidBrick: View {
    let size: CGSize
    let text: String
    let given, correct, wrong, support, selected: Bool

    var body: some View {
        let face = RoundedRectangle(cornerRadius: min(11, size.height * 0.16))
        let edge = Color(hex: wrong ? "B82F28" : correct ? "267B68" : given ? "B57835" : "BF9B68")
        let top = Color(hex: wrong ? "FFE9DD" : correct ? "CCF4E3" : given ? "FFE1A1" : "FFFCF5")
        let base = Color(hex: wrong ? "FFC4AF" : correct ? "96DFC8" : given ? "F3BB69" : "F4E5CD")
        let accent = support ? Color(hex: "047065") : selected ? Color(hex: "D5680C") : edge
        return ZStack {
            face.fill(edge)
            face.fill(LinearGradient(colors: [top, base], startPoint: .top, endPoint: .bottom))
                .overlay(alignment: .topLeading) {
                    Capsule().fill(Color.white.opacity(0.7))
                        .frame(width: size.width * 0.29, height: 2).padding(5)
                }
                .overlay(alignment: .bottomTrailing) {
                    HStack(spacing: 2) {
                        Circle().frame(width: 3, height: 3)
                        Circle().frame(width: 5, height: 5)
                    }
                    .foregroundStyle(edge.opacity(0.45)).padding(5)
                }
                .padding(.bottom, 4)
            Text(text.isEmpty ? "?" : text)
                .font(.perek(fixed: min(48, size.height * 0.66), .bold))
                .minimumScaleFactor(0.65).lineLimit(1)
                .foregroundStyle(text.isEmpty && !selected ? edge : Color.ink)
                .padding(.horizontal, size.width * 0.13).padding(.bottom, 4)
            face.strokeBorder(accent, lineWidth: support || selected ? 3.5 : 1)
        }
        .frame(width: size.width, height: size.height)
        .overlay(alignment: .topTrailing) {
            if correct || wrong {
                Image(systemName: correct ? "checkmark.circle.fill" : "xmark.circle.fill")
                    .font(.system(size: min(20, size.width * 0.19), weight: .bold))
                    .foregroundStyle(edge, Color.white).padding(2)
            }
        }
        .contentShape(Rectangle())
    }
}
