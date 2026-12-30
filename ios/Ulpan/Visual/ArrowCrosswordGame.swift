import SwiftUI
import UIKit

struct ArrowCrosswordBook: Decodable {
    let boards: [ArrowCrossword]

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "arrow_crossword", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let book = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing arrow crosswords")
        }
        return book
    }()

    func deal(_ level: Level) -> [ArrowCrossword] {
        Array(boards.filter { $0.size == (level == .teen ? 7 : 6) }.shuffled().prefix(3))
    }
}

struct ArrowCrossword: Decodable {
    struct Entry: Decodable {
        let at: Int
        let down: Bool
        let word, clue, art: String
    }

    let size: Int
    let entries: [Entry]
    let paths: [[Int]]
    let clues: [Int: Int]
    let letters: [Int: Character]
    let owners: [Int: [Int]]
    var signature: String { entries.map { "\($0.at)-\($0.word)" }.joined(separator: ",") }

    private enum Keys: String, CodingKey { case size, entries }

    init(from decoder: Decoder) throws {
        let data = try decoder.container(keyedBy: Keys.self)
        let n = try data.decode(Int.self, forKey: .size)
        let entries = try data.decode([Entry].self, forKey: .entries)
        func invalid() -> DecodingError {
            .dataCorruptedError(forKey: .entries, in: data, debugDescription: "Invalid clue or crossing")
        }
        guard (n == 6 && entries.count == 4) || (n == 7 && entries.count == 6) else { throw invalid() }
        var clues = [Int: Int]()
        for (i, entry) in entries.enumerated() {
            guard (0..<(n * n)).contains(entry.at), clues[entry.at] == nil, !entry.clue.isEmpty,
                  !entry.word.isEmpty, !entry.art.isEmpty else { throw invalid() }
            clues[entry.at] = i
        }
        var paths = [[Int]]()
        var letters = [Int: Character]()
        var owners = [Int: [Int]]()
        for (i, entry) in entries.enumerated() {
            var x = entry.at % n, y = entry.at / n
            var path = [Int]()
            for letter in entry.word {
                if entry.down { y += 1 } else { x -= 1 }
                let slot = y * n + x
                guard (0..<n).contains(x), (0..<n).contains(y), clues[slot] == nil else { throw invalid() }
                if let existing = letters[slot] {
                    guard existing == letter,
                          owners[slot]?.allSatisfy({ entries[$0].down != entry.down }) == true else { throw invalid() }
                }
                path.append(slot)
                letters[slot] = letter
                owners[slot, default: []].append(i)
            }
            paths.append(path)
        }
        size = n
        self.entries = entries
        self.paths = paths
        self.clues = clues
        self.letters = letters
        self.owners = owners
    }
}

struct ArrowCrosswordRound {
    static let question = "השלימו את התשחץ"
    static let keys = Array("אבגדהוזחטיכלמנסעפצקרשתךםןףץ")
    private static let finals = Dictionary(uniqueKeysWithValues: zip("כמנפצ", "ךםןףץ"))

    let puzzle: ArrowCrossword
    private(set) var ink = [Int: Character]()
    private(set) var selected = 0
    private(set) var offset = 0

    init(_ puzzle: ArrowCrossword) { self.puzzle = puzzle }

    var entry: ArrowCrossword.Entry { puzzle.entries[selected] }
    var path: [Int] { puzzle.paths[selected] }
    var cursor: Int { path[offset] }
    var complete: Bool { ink == puzzle.letters }

    func correct(_ slot: Int) -> Bool { ink[slot] != nil && ink[slot] == puzzle.letters[slot] }
    func solved(_ index: Int) -> Bool { puzzle.paths[index].allSatisfy(correct) }

    var hint: Int? {
        if !correct(cursor) { return cursor }
        for i in puzzle.paths.indices {
            let cells = puzzle.paths[(selected + i) % puzzle.paths.count]
            if let slot = cells.first(where: { !correct($0) }) { return slot }
        }
        return nil
    }

    mutating func selectClue(_ index: Int) {
        guard puzzle.entries.indices.contains(index) else { return }
        selected = index
        offset = path.firstIndex { !correct($0) } ?? 0
    }

    mutating func selectCell(_ slot: Int) {
        if let clue = puzzle.clues[slot] {
            selectClue(clue)
        } else if let owners = puzzle.owners[slot], let first = owners.first {
            // A first tap preserves the current direction when possible. Tap again to cross.
            if cursor == slot, let other = owners.first(where: { $0 != selected }) {
                selected = other
            } else if !owners.contains(selected) {
                selected = first
            }
            offset = path.firstIndex(of: slot)!
        }
    }

    /// A pasted answer includes any crossing letters the child has already filled.
    @discardableResult
    mutating func insert(_ text: String) -> String {
        let input = text.unicodeScalars.filter { (0x05D0...0x05EA).contains($0.value) }
        guard !complete, !input.isEmpty else { return "" }
        var inserted = ""
        let start = input.count == path.count ? 0 : offset
        for (i, scalar) in input.enumerated() {
            guard start + i < path.count else { break }
            offset = start + i
            let cell = cursor
            let typed = Character(String(scalar))
            let letter = Self.finals[typed].flatMap { $0 == puzzle.letters[cell] ? $0 : nil } ?? typed
            if ink[cell] != letter { inserted.append(letter) }
            ink[cell] = letter
        }
        guard correct(cursor) else { return inserted }
        for step in 1..<path.count {
            let next = (offset + step) % path.count
            if !correct(path[next]) { offset = next; break }
        }
        return inserted
    }

    mutating func erase() {
        guard !complete else { return }
        let index = ink[cursor] == nil && offset > 0 ? offset - 1 : offset
        let cell = path[index]
        guard ink[cell] != nil else { return }
        offset = index
        ink[cell] = nil
    }
}

struct ArrowCrosswordLayout {
    let edge, keyWidth, keyHeight, heading: CGFloat
    let wide: Bool
    var contentHeight: CGFloat {
        if keyHeight == 0 { return edge }
        let keyboard = 4 * keyHeight + 12
        return wide ? max(edge, keyboard) : edge + 8 + keyboard
    }

    init(_ size: CGSize, native: Bool) {
        heading = size.height < 390 ? 42 : 52
        let height = max(1, size.height - heading - 6)
        let width = max(1, size.width)
        wide = !native && width >= 510 && width > height * 1.16
        let keys = wide ? min(420, max(266, width * 0.42)) : min(532, width)
        keyWidth = max(1, (keys - 24) / 7)
        keyHeight = native ? 0 : min(64, max(35, wide ? (height - 12) / 4 : (height * 0.37 - 12) / 4))
        let boardHeight = native || wide ? height : height - 4 * keyHeight - 20
        edge = min(wide ? width - keys - 10 : width, max(216, boardHeight), 720)
    }
}

struct ArrowCrosswordGame: View {
    @ObservedObject var s: GameSession
    @State private var boards = [ArrowCrossword]()

    var body: some View {
        ZStack {
            if boards.indices.contains(s.stage) {
                ArrowBoard(s: s, round: ArrowCrosswordRound(boards[s.stage]), total: boards.count)
                    .id(s.stage)
            }
        }
        .onAppear {
            guard boards.isEmpty else { return }
            boards = DealHistory.dealRounds(key: "ARROW_CROSSWORD:\(s.level.rawValue)", signature: \.signature) {
                ArrowCrosswordBook.shared.deal(s.level)
            }
        }
    }
}

private struct ArrowBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ArrowCrosswordRound
    let total: Int
    @State private var native = false

    private var puzzle: ArrowCrossword { round.puzzle }
    private var hint: Int? { s.hint ? round.hint : nil }

    var body: some View {
        GeometryReader { area in
            let layout = ArrowCrosswordLayout(area.size, native: native)
            VStack(spacing: 6) {
                heading(layout.heading)
                ScrollViewReader { proxy in
                    ScrollView(.vertical, showsIndicators: false) {
                        content(layout)
                            .frame(maxWidth: .infinity, minHeight: max(layout.contentHeight, area.size.height - layout.heading - 6))
                    }
                    .scrollBounceBehavior(.basedOnSize)
                    .onChange(of: round.cursor) { _, cell in
                        if native { proxy.scrollTo(cell, anchor: .center) }
                    }
                    .onChange(of: area.size) { _, _ in
                        if native { proxy.scrollTo(round.cursor, anchor: .center) }
                    }
                    .onChange(of: hint) { _, cell in
                        if let cell { proxy.scrollTo(cell, anchor: .center) }
                    }
                }
            }
        }
        .background {
            if native && !s.solved {
                ArrowKeyboard(input: insert, erase: erase, done: { native = false })
                    .allowsHitTesting(false).accessibilityHidden(true)
            }
        }
        .onAppear {
            s.begin(total: total, question: ArrowCrosswordRound.question,
                    source: "בחרו הגדרה ומלאו את האותיות לפי החץ", hint: true, hintDuration: 3.5)
            s.onLetter = { index in
                guard !native, (0..<22).contains(index) else { return }
                insert(String(ArrowCrosswordRound.keys[index]))
            }
        }
        .onDisappear { s.onLetter = nil }
    }

    @ViewBuilder private func content(_ layout: ArrowCrosswordLayout) -> some View {
        if layout.wide {
            HStack(spacing: 10) {
                board(layout.edge)
                keyboard(layout)
            }
        } else {
            VStack(spacing: 8) {
                board(layout.edge)
                if !native { keyboard(layout) }
            }
        }
    }

    private func heading(_ height: CGFloat) -> some View {
        HStack(spacing: 6) {
            Button { s.reader.preview(round.entry.clue) } label: {
                HStack(spacing: 8) {
                    if puzzle.size == 6 { Art(round.entry.art).frame(width: height - 4, height: height - 4) }
                    Image(systemName: round.entry.down ? "arrow.down" : "arrow.left")
                        .environment(\.layoutDirection, .leftToRight)
                    Text(round.entry.clue).font(.perek(.title3, .bold))
                        .minimumScaleFactor(0.72).lineLimit(2)
                    Image(systemName: "speaker.wave.2.fill").font(.caption)
                }
                .padding(.horizontal, 6)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(hex: "FFF0BD"), in: RoundedRectangle(cornerRadius: 12))
            }
            .accessibilityLabel(round.entry.clue)
            Button { native.toggle() } label: {
                Image(systemName: native ? "keyboard.chevron.compact.down" : "keyboard")
                    .font(.title2).frame(width: 52, height: height)
                    .background(Color.tealGame.opacity(0.14), in: RoundedRectangle(cornerRadius: 12))
            }
            .accessibilityLabel(native ? "מקלדת עברית" : "מקלדת המכשיר")
            .disabled(s.solved)
        }
        .buttonStyle(.plain)
        .foregroundStyle(Color.ink)
        .frame(maxWidth: 680).frame(height: height)
    }

    private func board(_ edge: CGFloat) -> some View {
        let unit = edge / CGFloat(puzzle.size)
        return ZStack(alignment: .topLeading) {
            ForEach(0..<(puzzle.size * puzzle.size), id: \.self) { slot in
                tile(slot, unit)
                    .frame(width: max(1, unit - 2), height: max(1, unit - 2))
                    .position(x: (CGFloat(slot % puzzle.size) + 0.5) * unit,
                              y: (CGFloat(slot / puzzle.size) + 0.5) * unit)
                    .id(slot)
            }
        }
        .frame(width: edge, height: edge)
        .environment(\.layoutDirection, .leftToRight)
        .disabled(s.solved)
    }

    @ViewBuilder private func tile(_ slot: Int, _ unit: CGFloat) -> some View {
        if let i = puzzle.clues[slot] {
            Button { select(slot) } label: {
                clue(i, unit)
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(puzzle.entries[i].clue) }))
            .accessibilityLabel(puzzle.entries[i].clue + (puzzle.entries[i].down ? " למטה" : " שמאלה"))
            .accessibilityValue(round.solved(i) ? "הושלם" : "")
            .accessibilityIdentifier("crossword-clue-\(i)")
        } else if puzzle.letters[slot] != nil {
            Button { select(slot) } label: {
                letter(slot, unit)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("שורה \(slot / puzzle.size + 1), עמודה \(slot % puzzle.size + 1)")
            .accessibilityValue(display(slot))
            .accessibilityAddTraits(round.cursor == slot ? .isSelected : [])
            .accessibilityIdentifier("crossword-cell-\(slot)")
        } else {
            RoundedRectangle(cornerRadius: unit * 0.1)
                .fill(Color(hex: "CCE1D9")).accessibilityHidden(true)
        }
    }

    private func clue(_ index: Int, _ unit: CGFloat) -> some View {
        let entry = puzzle.entries[index]
        let selected = index == round.selected
        let fill = selected ? Color(hex: "FFDA72") : round.solved(index) ? Color(hex: "B5EACB") : Color(hex: "FCEDCC")
        let marker = min(18, unit * 0.25)
        return ZStack(alignment: entry.down ? .bottom : .leading) {
            Group {
                if puzzle.size == 6 {
                    Art(entry.art)
                } else {
                    Text(entry.clue)
                        .font(.perek(fixed: min(18, unit * 0.24), .bold))
                        .multilineTextAlignment(.center)
                        .lineLimit(4).minimumScaleFactor(0.7)
                        .environment(\.layoutDirection, .rightToLeft)
                }
            }
            .padding(.leading, entry.down ? 0 : marker)
            .padding(.bottom, entry.down ? marker : 0)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            Image(systemName: entry.down ? "arrow.down" : "arrow.left")
                .font(.system(size: marker, weight: .bold))
        }
        .padding(2).foregroundStyle(Color.ink)
        .background(fill, in: RoundedRectangle(cornerRadius: unit * 0.1))
        .overlay(RoundedRectangle(cornerRadius: unit * 0.1)
            .strokeBorder(selected ? Color(hex: "A8630D") : Color(hex: "D4B986"), lineWidth: selected ? 2 : 1))
        .contentShape(Rectangle())
    }

    private func display(_ slot: Int) -> String {
        let letter = hint == slot ? puzzle.letters[slot] : round.ink[slot]
        return letter.map { String($0) } ?? ""
    }

    private func letter(_ slot: Int, _ unit: CGFloat) -> some View {
        let focused = round.cursor == slot && !s.solved
        let hinted = hint == slot
        let wrong = !hinted && round.ink[slot] != nil && !round.correct(slot)
        let active = round.path.contains(slot) && !s.solved
        let fill = hinted || focused ? Color(hex: "FFF3B7") : active ? Color(hex: "D8F3F5") : .white
        let border = focused || hinted ? Color(hex: "C07406") : active ? Color.tealGame : Color(hex: "99BDB7")
        return Text(display(slot))
            .font(.perek(fixed: min(58, unit * 0.68), .bold))
            .foregroundStyle(wrong ? Color(hex: "BD293B") : hinted ? Color(hex: "A86208") : Color.tealGame)
            .underline(wrong)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(fill, in: RoundedRectangle(cornerRadius: unit * 0.1))
            .overlay(RoundedRectangle(cornerRadius: unit * 0.1).strokeBorder(border, lineWidth: focused || hinted ? 3 : 1))
            .contentShape(Rectangle())
    }

    private func keyboard(_ layout: ArrowCrosswordLayout) -> some View {
        VStack(spacing: 4) {
            ForEach(0..<4, id: \.self) { row in
                HStack(spacing: 4) {
                    ForEach(0..<7, id: \.self) { column in
                        key(row * 7 + column, layout)
                    }
                }
            }
        }
        .environment(\.layoutDirection, .rightToLeft)
        .disabled(s.solved)
    }

    @ViewBuilder private func key(_ index: Int, _ layout: ArrowCrosswordLayout) -> some View {
        let size = min(layout.keyHeight, layout.keyWidth)
        if index == ArrowCrosswordRound.keys.count {
            Button(action: erase) {
                Image(systemName: "delete.backward")
                    .font(.system(size: size * 0.47, weight: .semibold))
                    .frame(width: layout.keyWidth, height: layout.keyHeight)
                    .foregroundStyle(Color.white)
                    .background(Color.tealGame, in: RoundedRectangle(cornerRadius: 9))
            }
            .buttonStyle(.plain).accessibilityLabel("מחיקה")
        } else {
            let key = String(ArrowCrosswordRound.keys[index])
            Button { insert(key) } label: {
                Text(key)
                    .font(.perek(fixed: size * 0.69, .bold))
                    .frame(width: layout.keyWidth, height: layout.keyHeight)
                    .foregroundStyle(Color.ink)
                    .background(Color.white, in: RoundedRectangle(cornerRadius: 9))
                    .overlay(RoundedRectangle(cornerRadius: 9).strokeBorder(Color(hex: "B7CFC6")))
            }
            .buttonStyle(AnswerStyle(preview: {
                if let name = HebrewLessons.shared.letters[key]?.reading { s.reader.preview(name) }
            }))
            .accessibilityIdentifier("crossword-key-\(key)")
        }
    }

    private func select(_ slot: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        round.selectCell(slot)
    }

    private func insert(_ text: String) {
        guard !s.solved else { return }
        s.dismissHint()
        let inserted = round.insert(text)
        s.reader.spell(inserted, in: .hebrew)
        if round.complete {
            native = false
            s.answer(true)
        }
    }

    private func erase() {
        guard !s.solved else { return }
        s.dismissHint()
        round.erase()
    }
}

/// The visible letter cells are the text input. There is no duplicate text field or selection.
private final class ArrowKeyInput: UIView, UIKeyInput {
    var input: ((String) -> Void)?
    var erase: (() -> Void)?
    var done: (() -> Void)?
    var autocorrectionType: UITextAutocorrectionType = .no
    var returnKeyType: UIReturnKeyType = .done
    var hasText: Bool { true }
    override var canBecomeFirstResponder: Bool { true }
    private var requestHebrew = true

    override var textInputContextIdentifier: String? { "com.doradsoft.ulpan.arrowCrossword" }
    override var textInputMode: UITextInputMode? {
        if requestHebrew,
           let hebrew = UITextInputMode.activeInputModes.first(where: { $0.primaryLanguage?.hasPrefix("he") == true }) {
            return hebrew
        }
        return super.textInputMode
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil else { return }
        DispatchQueue.main.async { [weak self] in
            guard let self, self.window != nil else { return }
            self.becomeFirstResponder()
            self.requestHebrew = false
        }
    }

    func insertText(_ text: String) {
        if text == "\n" { done?() } else { input?(text) }
    }
    func deleteBackward() { erase?() }
}

private struct ArrowKeyboard: UIViewRepresentable {
    let input: (String) -> Void
    let erase: () -> Void
    let done: () -> Void

    func makeUIView(context: Context) -> ArrowKeyInput { ArrowKeyInput() }
    func updateUIView(_ view: ArrowKeyInput, context: Context) {
        view.input = input
        view.erase = erase
        view.done = done
    }

    static func dismantleUIView(_ view: ArrowKeyInput, coordinator: ()) {
        view.resignFirstResponder()
        view.input = nil
        view.erase = nil
        view.done = nil
    }
}
