import SwiftUI

/// Rows, columns and boxes of `wide` by `high` cells have every number from 1 to `size` once. An empty cell is 0. Keep in sync with Compose.
struct SudokuGrid {
    let wide: Int, high: Int, size: Int
    /// The cells of every row, column and box.
    let groups: [[Int]]
    private let around: [[Int]]

    init(_ wide: Int, _ high: Int) {
        let size = wide * high
        self.wide = wide
        self.high = high
        self.size = size
        var groups = [[Int]]()
        for i in 0..<size {
            groups.append((0..<size).map { i * size + $0 })
            groups.append((0..<size).map { $0 * size + i })
            let top = i / high * high, left = i % high * wide
            groups.append((0..<size).map { (top + $0 / wide) * size + left + $0 % wide })
        }
        self.groups = groups
        around = (0..<size * size).map { cell in Array(Set(groups.filter { $0.contains(cell) }.flatMap { $0 })).filter { $0 != cell }.sorted() }
    }

    var cells: Range<Int> { 0..<size * size }
    func near(_ cell: Int) -> [Int] { around[cell] }

    /// The numbers that can still stand in a cell, a bit for each.
    func open(_ values: [Int], _ cell: Int) -> Int {
        var bits = (2 << size) - 2
        for other in around[cell] { bits &= ~(1 << values[other]) }
        return bits
    }

    /// How many ways there are to fill the board, up to `most`.
    func ways(_ values: [Int], most: Int = 2) -> Int {
        var board = values
        return count(&board, most)
    }

    private func count(_ board: inout [Int], _ left: Int) -> Int {
        var best = -1, bits = 0
        for cell in cells where board[cell] == 0 {
            let now = open(board, cell)
            if best < 0 || now.nonzeroBitCount < bits.nonzeroBitCount {
                best = cell
                bits = now
            }
            if now.nonzeroBitCount < 2 { break }
        }
        if best < 0 { return 1 }
        var sum = 0
        for number in 1...size where bits >> number & 1 == 1 && sum < left {
            board[best] = number
            sum += count(&board, left - sum)
        }
        board[best] = 0
        return sum
    }

    /// A full board, mixed in every way that keeps it right.
    func full() -> [Int] {
        let numbers = Array(1...size).shuffled()
        func order(_ groups: Int, _ inside: Int) -> [Int] { (0..<groups).shuffled().flatMap { group in (0..<inside).shuffled().map { group * inside + $0 } } }
        let rows = order(wide, high), columns = order(high, wide)
        return cells.map { cell in
            let y = rows[cell / size], shift = y % high * wide + y / high
            return numbers[(shift + columns[cell % size]) % size]
        }
    }

    /// Takes numbers out as long as there is only one way to fill the board, until `blanks` are empty.
    func clues(_ full: [Int], blanks: Int) -> [Int] {
        var board = full, empty = 0
        for cell in cells.shuffled() where empty < blanks {
            var next = board
            next[cell] = 0
            if ways(next) == 1 {
                board = next
                empty += 1
            }
        }
        return board
    }
}

/// A sudoku that is filled in any order. A pencil writes small numbers as notes.
struct SudokuTask {
    static let numbers = "כל מספר פעם אחת!", animals = "כל חיה פעם אחת!", miss = "עוד לא!", done = "הסודוקו מלא!", erase = "מוחקים", pencil = "עיפרון"
    static let friends: [(picture: String, name: String)] = [("face_bear", "דוב"), ("face_lion", "אריה"), ("face_rabbit", "ארנב"), ("frog", "צפרדע")]

    private struct Sheet { let values: [Int], small: [Int: Set<Int>] }

    let grid: SudokuGrid, full: [Int], clues: [Int], pictured: Bool
    private var sheets: [Sheet]
    var chosen: Int, writing = false
    /// Cells that are wrong on a full board.
    private(set) var wrong = Set<Int>()

    init(_ wide: Int, _ high: Int, blanks: Int, pictured: Bool = false) {
        grid = SudokuGrid(wide, high)
        full = grid.full()
        clues = grid.clues(full, blanks: blanks)
        self.pictured = pictured
        sheets = [Sheet(values: clues, small: [:])]
        chosen = clues.firstIndex(of: 0) ?? 0
    }

    var notes: Bool { grid.size > 4 }
    var question: String { pictured ? Self.animals : Self.numbers }
    var source: String {
        if pictured || !notes { return "בכל שורה, בכל טור ובכל ריבוע עבה" }
        return "בכל שורה, טור ומלבן עבה. העיפרון רושם אפשרויות קטנות"
    }
    var values: [Int] { sheets[sheets.count - 1].values }
    var small: [Int: Set<Int>] { sheets[sheets.count - 1].small }
    var made: Int { sheets.count - 1 }

    /// Cells that have the same number as another one in their line or box.
    var clashing: Set<Int> {
        let now = values
        return Set(grid.cells.filter { cell in now[cell] != 0 && grid.near(cell).contains { now[$0] == now[cell] } })
    }

    /// Writes a number in the chosen cell, or cleans it with 0. The same number again cleans it too.
    mutating func write(_ number: Int) -> Bool? {
        let cell = chosen
        guard grid.cells.contains(cell), clues[cell] == 0 else { return nil }
        wrong = []
        var next = values, notes = small
        if writing, number != 0 {
            if next[cell] == 0 {
                notes[cell] = (notes[cell] ?? []).symmetricDifference([number])
                sheets.append(Sheet(values: next, small: notes))
            }
            return nil
        }
        next[cell] = next[cell] == number ? 0 : number
        // The number leaves the notes around it.
        notes[cell] = nil
        for other in grid.near(cell) { notes[other]?.remove(number) }
        sheets.append(Sheet(values: next, small: notes))
        if next.contains(0) { return nil }
        if next == full { return true }
        wrong = Set(grid.cells.filter { next[$0] != full[$0] })
        return false
    }

    mutating func undo() {
        wrong = []
        if sheets.count > 1 { sheets.removeLast() }
    }

    /// What can be found now: a cell to be corrected, or one in which only one number can stand, or the only place for a number in a line.
    var next: Int {
        let now = values
        if let cell = grid.cells.first(where: { now[$0] != 0 && now[$0] != full[$0] }) { return cell }
        let empty = grid.cells.filter { now[$0] == 0 }
        if let cell = empty.first(where: { grid.open(now, $0).nonzeroBitCount == 1 }) { return cell }
        let only = empty.first { cell in
            grid.groups.contains { group in group.contains(cell) && !group.contains { $0 != cell && now[$0] == 0 && grid.open(now, $0) >> full[cell] & 1 == 1 } }
        }
        return only ?? empty.first ?? 0
    }

    static func deal(level: Level) -> [SudokuTask] {
        switch level {
        case .big: [SudokuTask(2, 2, blanks: 10), SudokuTask(3, 2, blanks: 20)]
        case .teen: [SudokuTask(3, 2, blanks: 24), SudokuTask(3, 3, blanks: 48)]
        default: [SudokuTask(2, 2, blanks: 6, pictured: true), SudokuTask(2, 2, blanks: 8, pictured: true), SudokuTask(2, 2, blanks: 8)]
        }
    }
}

struct SudokuGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [SudokuTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { SudokuTable(s: s, task: rounds[s.stage], total: rounds.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "SUDOKU:\(s.level.rawValue)", signature: { $0.map { "\($0.clues)" }.joined(separator: ";") }) { SudokuTask.deal(level: s.level) }
            }
        }
    }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).lineLimit(1).minimumScaleFactor(0.6)
}

private struct SudokuTable: View {
    @ObservedObject var s: GameSession
    @State var task: SudokuTask
    let total: Int

    private var help: Int? { s.hint && !s.solved ? task.next : nil }
    private func say(_ number: Int) {
        guard number > 0 else { return }
        if task.pictured { s.reader.preview(SudokuTask.friends[number - 1].name) } else { s.reader.preview(spokenNumber(number)) }
    }

    var body: some View {
        let n = task.grid.size
        VStack(spacing: 10) {
            GeometryReader { area in
                let side = min(area.size.width, area.size.height, 600)
                board(side).frame(width: side, height: side).position(x: area.size.width / 2, y: area.size.height / 2)
            }
            if !s.solved {
                if n == 9 {
                    HStack(spacing: 6) { ForEach(1...5, id: \.self) { key($0) } }.frame(height: 52)
                    HStack(spacing: 6) {
                        ForEach(6...9, id: \.self) { key($0) }
                        pencil
                    }
                    .frame(height: 52)
                } else { HStack(spacing: 6) { ForEach(1...n, id: \.self) { key($0) } }.frame(height: 62) }
                HStack(spacing: 8) {
                    if task.notes, n != 9 { pencil }
                    PuzzleCommand(s: s, name: SudokuTask.erase, color: "FFD9CF", ready: task.clues[task.chosen] == 0 && task.values[task.chosen] != 0, id: "erase") { write(0) }
                    PuzzleCommand(s: s, name: PuzzleCommand.back, ready: task.made > 0, id: "undo") { task.undo() }
                }
                .frame(height: 48)
            }
        }
        .frame(maxWidth: 600)
        .onAppear {
            s.begin(total: total, question: task.question, source: task.source, hint: true)
            s.onNumber = { if $0 < task.grid.size { write($0 + 1) } }
        }
    }

    private var pencil: some View {
        PuzzleCommand(s: s, name: SudokuTask.pencil, color: task.writing ? "FFD86B" : "E6E0F5", ready: true, id: "pencil") { task.writing.toggle() }
    }

    private func write(_ number: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        if let answer = task.write(number) { s.answer(answer, completionName: SudokuTask.done, missName: SudokuTask.miss) } else { say(number) }
    }

    private func picture(_ number: Int) -> some View {
        ZStack { if let image = Art.load("object_\(SudokuTask.friends[number - 1].picture)") { Image(uiImage: image).resizable().scaledToFit() } }
    }

    private func key(_ number: Int) -> some View {
        let left = task.grid.size - task.values.filter { $0 == number }.count
        let lit = help.map { task.full[$0] == number } ?? false
        return Button { write(number) } label: {
            ZStack(alignment: .topTrailing) {
                ZStack { if task.pictured { picture(number).padding(6) } else { label("\(number)", task.writing ? 18 : 26) } }.frame(maxWidth: .infinity, maxHeight: .infinity)
                // How many are still missing.
                label("\(left)", 12, Color(hex: "5D7480")).padding(.horizontal, 6).padding(.vertical, 2)
            }
            .background(Color(hex: lit ? "FFC23C" : task.writing ? "E9E9EE" : "DCEBFB"), in: RoundedRectangle(cornerRadius: 14)).opacity(left > 0 ? 1 : 0.35)
        }
        .buttonStyle(AnswerStyle(preview: { say(number) })).accessibilityIdentifier("key-\(number)")
    }

    // MARK: The board

    private func board(_ side: CGFloat) -> some View {
        let n = task.grid.size, cell = (side - 8) / CGFloat(n), help = help, focus = help ?? task.chosen
        let near = Set(task.grid.near(focus)), red = task.clashing.union(task.wrong), values = task.values
        return ZStack(alignment: .topLeading) {
            RoundedRectangle(cornerRadius: 14).fill(Color(hex: "2C5D73"))
            ForEach(Array(task.grid.cells), id: \.self) { i in
                square(i, cell, tint(i, values, focus: focus, help: help, near: near, red: red)).offset(x: 4 + CGFloat(i % n) * cell, y: 4 + CGFloat(i / n) * cell)
            }
            // Thick lines around the boxes.
            Path { path in
                let long = cell * CGFloat(n)
                for x in stride(from: task.grid.wide, to: n, by: task.grid.wide) {
                    path.move(to: CGPoint(x: 4 + CGFloat(x) * cell, y: 4))
                    path.addLine(to: CGPoint(x: 4 + CGFloat(x) * cell, y: 4 + long))
                }
                for y in stride(from: task.grid.high, to: n, by: task.grid.high) {
                    path.move(to: CGPoint(x: 4, y: 4 + CGFloat(y) * cell))
                    path.addLine(to: CGPoint(x: 4 + long, y: 4 + CGFloat(y) * cell))
                }
            }
            .stroke(Color(hex: "2C5D73"), lineWidth: 4).allowsHitTesting(false)
        }
    }

    private func tint(_ i: Int, _ values: [Int], focus: Int, help: Int?, near: Set<Int>, red: Set<Int>) -> String {
        if s.solved { return "FFF0B8" }
        if i == help { return "FFC23C" }
        if red.contains(i) { return "FFC9BD" }
        if i == task.chosen { return "FFE27A" }
        if values[focus] != 0, values[i] == values[focus] { return "BDE7DA" }
        return near.contains(i) ? "E6F2F7" : "FFFFFF"
    }

    private func square(_ i: Int, _ cell: CGFloat, _ color: String) -> some View {
        let value = task.values[i], known = task.clues[i] != 0
        return Button {
            if !s.solved {
                task.chosen = i
                s.dismissHint()
            }
            say(value)
        } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 5).fill(Color(hex: color)).padding(1)
                if value != 0 {
                    if task.pictured { picture(value).frame(width: cell * 0.8, height: cell * 0.8) } else { label("\(value)", cell * 0.5, known ? .ink : Color(hex: "2477C9")) }
                } else if let notes = task.small[i], !notes.isEmpty { small(notes, cell) }
            }
            .frame(width: cell, height: cell)
        }
        .buttonStyle(AnswerStyle(preview: { say(value) })).accessibilityIdentifier("cell-\(i)")
    }

    private func small(_ notes: Set<Int>, _ cell: CGFloat) -> some View {
        VStack(spacing: 0) {
            ForEach(0..<(task.grid.size + 2) / 3, id: \.self) { row in
                HStack(spacing: 0) {
                    ForEach(1...3, id: \.self) { place in
                        let number = row * 3 + place
                        label(notes.contains(number) ? "\(number)" : " ", cell * 0.25, Color(hex: "5D7480")).frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                }
            }
        }
        .padding(2)
    }
}
