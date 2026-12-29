import SwiftUI

enum WarehouseDirection: Character, CaseIterable, Sendable {
    case right = "R", down = "D", left = "L", up = "U"

    var dx: Int { self == .right ? 1 : self == .left ? -1 : 0 }
    var dy: Int { self == .down ? 1 : self == .up ? -1 : 0 }

    var name: String {
        switch self {
        case .right: "ימינה"
        case .down: "למטה"
        case .left: "שמאלה"
        case .up: "למעלה"
        }
    }

    static func swipe(_ translation: CGSize) -> Self? {
        let dx = translation.width, dy = translation.height
        guard max(abs(dx), abs(dy)) >= 12, abs(dx) != abs(dy) else { return nil }
        if abs(dx) > abs(dy) { return dx > 0 ? .right : .left }
        return dy > 0 ? .down : .up
    }
}

struct WarehouseBook: Decodable {
    struct Map: Decodable, Sendable {
        let rows: [String]
        let boxes, targets: [Int]
        let player: Int
        let path: String

        var width: Int { rows[0].count }
        var signature: String { "\(rows):\(player):\(boxes):\(targets)" }
        var floor: Set<Int> {
            Set(rows.joined().enumerated().compactMap { $0.element == "." ? $0.offset : nil })
        }
    }

    struct Verse: Decodable, Sendable {
        let source: String
        let words: [String]
        let holes: [Int]
    }

    let boards: [Map]
    let verses: [Verse]

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "warehouse", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let pack = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing warehouse puzzles")
        }
        return pack
    }()

    func deal(_ level: Level, equipment: [ServicePack.Equipment] = []) -> [WarehousePuzzle] {
        let maps = boards.filter { $0.boxes.count == level.rawValue }
            .shuffled().prefix(4).sorted { $0.path.count < $1.path.count }
        if !equipment.isEmpty {
            var shelves = Set<String>()
            let pool = equipment.shuffled().filter { shelves.insert($0.shelf).inserted }
            precondition(pool.count >= level.rawValue)
            return maps.enumerated().map { offset, map in
                // The stored path pushes box i to target i. Rotate the equipment, never the destinations.
                let cargo = map.boxes.indices.map { pool[(offset + $0) % pool.count] }
                return WarehousePuzzle(map, equipment: cargo)
            }
        }
        return zip(maps, verses.shuffled()).map { WarehousePuzzle($0, $1) }
    }
}

struct WarehousePosition: Hashable, Sendable {
    var player: Int
    var boxes: [Int]
}

enum WarehouseAdvice: Equatable, Sendable {
    case step(WarehouseDirection), undo
}

struct WarehousePuzzle: Sendable {
    static let question = "דחפו את הארגזים למקום"
    static let depotQuestion = "דחפו כל ארגז למדף המתאים"

    let map: WarehouseBook.Map
    let verse: WarehouseBook.Verse?
    let equipment: [ServicePack.Equipment]
    var depot: Bool { !equipment.isEmpty }
    let holes: [Int]
    let labels: [String]
    let floor: Set<Int>

    init(_ map: WarehouseBook.Map, _ verse: WarehouseBook.Verse) {
        self.map = map
        self.verse = verse
        equipment = []
        holes = verse.holes.prefix(map.boxes.count).sorted()
        labels = holes.map { verse.words[$0] }
        floor = map.floor
    }

    init(_ map: WarehouseBook.Map, equipment: [ServicePack.Equipment]) {
        precondition(equipment.count == map.boxes.count && Set(equipment.map(\.shelf)).count == equipment.count)
        self.map = map
        self.equipment = equipment
        verse = nil
        holes = []
        labels = equipment.map(\.shelf)
        floor = map.floor
    }

    var initial: WarehousePosition { WarehousePosition(player: map.player, boxes: map.boxes) }

    func neighbor(_ slot: Int, _ direction: WarehouseDirection) -> Int? {
        let x = slot % map.width + direction.dx
        let y = slot / map.width + direction.dy
        guard (0..<map.width).contains(x), map.rows.indices.contains(y) else { return nil }
        return y * map.width + x
    }

    func direction(from player: Int, to slot: Int) -> WarehouseDirection? {
        WarehouseDirection.allCases.first { neighbor(player, $0) == slot }
    }

    func step(_ state: WarehousePosition, _ direction: WarehouseDirection) -> WarehousePosition? {
        guard let next = neighbor(state.player, direction), floor.contains(next) else { return nil }
        var result = state
        if let index = state.boxes.firstIndex(of: next) {
            guard let beyond = neighbor(next, direction), floor.contains(beyond), !state.boxes.contains(beyond) else {
                return nil
            }
            result.boxes[index] = beyond
        }
        result.player = next
        return result
    }

    func filling(_ target: Int, in state: WarehousePosition) -> String? {
        guard let box = state.boxes.firstIndex(of: map.targets[target]) else { return nil }
        return labels[box]
    }

    func matches(_ box: Int, at target: Int, words: Bool) -> Bool {
        (!words && !depot) || labels[box] == labels[target]
    }

    func complete(_ state: WarehousePosition, words: Bool) -> Bool {
        state.boxes.indices.allSatisfy { i in
            guard let destination = map.targets.firstIndex(of: state.boxes[i]) else { return false }
            return matches(i, at: destination, words: words)
        }
    }

    /// Trace a box backwards from each suitable target. A predecessor is possible only if
    /// both the box and its pusher could have stood on floor before that push.
    private func possibleCells(_ box: Int, words: Bool) -> Set<Int> {
        var queue = map.targets.indices.filter { matches(box, at: $0, words: words) }.map { map.targets[$0] }
        var seen = Set(queue)
        var head = 0
        while head < queue.count {
            let current = queue[head]
            head += 1
            for direction in WarehouseDirection.allCases {
                guard let before = neighbor(current, direction), floor.contains(before),
                      let behind = neighbor(before, direction), floor.contains(behind),
                      seen.insert(before).inserted else { continue }
                queue.append(before)
            }
        }
        return seen
    }

    /// Search legal walks, including pushes. A hint may undo a dead end but can never pull a box.
    func advise(_ state: WarehousePosition, words: Bool) -> WarehouseAdvice? {
        guard !complete(state, words: words) else { return nil }
        let cells = labels.indices.map { possibleCells($0, words: words) }
        func viable(_ position: WarehousePosition) -> Bool {
            position.boxes.indices.allSatisfy { cells[$0].contains(position.boxes[$0]) }
        }
        guard viable(state) else { return .undo }
        var queue: [(position: WarehousePosition, first: WarehouseDirection?)] = [(state, nil)]
        var seen: Set<WarehousePosition> = [state]
        var head = 0
        while head < queue.count {
            if Task.isCancelled { return nil }
            let current = queue[head]
            head += 1
            for direction in WarehouseDirection.allCases {
                guard let next = step(current.position, direction), viable(next), seen.insert(next).inserted else { continue }
                let first = current.first ?? direction
                if complete(next, words: words) { return .step(first) }
                queue.append((next, first))
            }
        }
        return .undo
    }
}

struct WarehouseRound {
    let puzzle: WarehousePuzzle
    private(set) var words: Bool
    private(set) var state: WarehousePosition
    private(set) var history = [WarehousePosition]()

    init(_ puzzle: WarehousePuzzle, words: Bool = false) {
        self.puzzle = puzzle
        self.words = words
        state = puzzle.initial
    }

    var complete: Bool { puzzle.complete(state, words: words) }

    @discardableResult
    mutating func step(_ direction: WarehouseDirection) -> Bool {
        guard !complete, let next = puzzle.step(state, direction) else { return false }
        history.append(state)
        state = next
        return true
    }

    mutating func undo() {
        if let previous = history.popLast() { state = previous }
    }

    mutating func reset() {
        state = puzzle.initial
        history.removeAll()
    }

    mutating func useWords(_ enabled: Bool) {
        guard !puzzle.depot, enabled != words else { return }
        words = enabled
        reset()
    }
}

private struct WarehouseFloor: View {
    let puzzle: WarehousePuzzle

    var body: some View {
        Canvas { context, size in
            let columns = puzzle.map.width
            let unit = size.width / CGFloat(columns)
            context.scaleBy(x: unit, y: unit)
            for slot in 0..<(columns * puzzle.map.rows.count) {
                let x = CGFloat(slot % columns), y = CGFloat(slot / columns)
                let rect = CGRect(x: x, y: y, width: 1, height: 1)
                if puzzle.floor.contains(slot) {
                    let color = (slot % columns + slot / columns).isMultiple(of: 2) ? "FFF1CE" : "F8E4B9"
                    context.fill(Path(rect), with: .color(Color(hex: color)))
                    context.stroke(Path(rect), with: .color(Color(hex: "DEC798")), lineWidth: 0.025)
                    var grain = Path()
                    for dy in [CGFloat(0.33), 0.66] {
                        grain.move(to: CGPoint(x: x + 0.04, y: y + dy))
                        grain.addLine(to: CGPoint(x: x + 0.96, y: y + dy))
                    }
                    context.stroke(grain, with: .color(Color(hex: "CDAE77").opacity(0.36)), lineWidth: 0.014)
                } else {
                    context.fill(Path(rect), with: .color(Color(hex: "324955")))
                    let stone = rect.insetBy(dx: 0.032, dy: 0.032)
                    context.fill(Path(roundedRect: stone, cornerRadius: 0.085), with: .color(Color(hex: "536E78")))
                    let face = CGRect(x: x + 0.038, y: y + 0.032, width: 0.924, height: 0.79)
                    let bevel = Path(roundedRect: face, cornerRadius: 0.084)
                    context.fill(bevel, with: .linearGradient(Gradient(colors: [Color(hex: "96B4B9"), Color(hex: "738F99")]),
                                                             startPoint: face.origin, endPoint: CGPoint(x: x + 0.8, y: y + 0.8)))
                    var highlight = Path()
                    highlight.move(to: CGPoint(x: x + 0.13, y: y + 0.1))
                    highlight.addLine(to: CGPoint(x: x + 0.87, y: y + 0.1))
                    context.stroke(highlight, with: .color(.white.opacity(0.56)), style: StrokeStyle(lineWidth: 0.044, lineCap: .round))
                }
            }
        }
        .accessibilityHidden(true)
    }
}

private struct WarehouseCrate: View {
    let word: String?
    let icon: String?
    let matched: Bool?

    var body: some View {
        GeometryReader { area in
            let edge = area.size.width
            let outline: Color = matched.map { $0 ? .tealGame : .red } ?? Color(hex: "874820")
            ZStack {
                Canvas { context, _ in
                    context.scaleBy(x: edge, y: edge)
                    let shadow = CGRect(x: 0.074, y: 0.12, width: 0.86, height: 0.83)
                    let face = CGRect(x: 0.07, y: 0.06, width: 0.86, height: 0.82)
                    let plank = Path(roundedRect: face, cornerRadius: 0.092)
                    context.fill(Path(roundedRect: shadow, cornerRadius: 0.08), with: .color(Color(hex: "81411C")))
                    context.fill(plank, with: .linearGradient(Gradient(colors: [Color(hex: "FFC668"), Color(hex: "D57C31")]),
                                                             startPoint: face.origin, endPoint: CGPoint(x: 0.7, y: 0.85)))
                    let inside = Path(roundedRect: face.insetBy(dx: 0.12, dy: 0.12), cornerRadius: 0.015)
                    context.fill(inside, with: .color(Color(hex: "BC6C2B")))
                    context.stroke(inside, with: .color(Color(hex: "914E23")), lineWidth: 0.03)
                    var braces = Path()
                    braces.move(to: CGPoint(x: 0.18, y: 0.18))
                    braces.addLine(to: CGPoint(x: 0.82, y: 0.76))
                    braces.move(to: CGPoint(x: 0.18, y: 0.76))
                    braces.addLine(to: CGPoint(x: 0.82, y: 0.18))
                    context.stroke(braces, with: .color(Color(hex: "835129")), lineWidth: 0.155)
                    context.stroke(braces, with: .color(Color(hex: "FFCB74")), lineWidth: 0.104)
                    for x in [CGFloat(0.11), 0.83] {
                        for y in [CGFloat(0.102), 0.78] {
                            let pin = CGRect(x: x, y: y, width: 0.056, height: 0.056)
                            context.fill(Path(ellipseIn: pin), with: .color(.ink))
                        }
                    }
                    context.stroke(plank, with: .color(outline), lineWidth: matched == nil ? 0.032 : 0.083)
                }
                if let icon {
                    Text(icon).font(.system(size: edge * 0.54))
                        .frame(width: edge * 0.7, height: edge * 0.67)
                        .background(Color.paper, in: RoundedRectangle(cornerRadius: edge * 0.09))
                } else if let word {
                    Text(word).font(.perek(fixed: edge * 0.34, .bold))
                        .lineLimit(1).minimumScaleFactor(0.53).foregroundStyle(Color.ink)
                        .frame(width: edge * 0.86, height: edge * 0.43)
                        .background(Color.paper, in: RoundedRectangle(cornerRadius: edge * 0.065))
                        .environment(\.layoutDirection, .rightToLeft)
                } else if matched == true {
                    Image(systemName: "checkmark.circle.fill").font(.system(size: edge * 0.49))
                        .foregroundStyle(Color.tealGame, Color.white)
                }
            }
        }
    }
}

private struct WarehouseHelper: View {
    var body: some View {
        Canvas { context, size in
            context.scaleBy(x: size.width, y: size.height)
            func oval(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> Path {
                Path(ellipseIn: CGRect(x: x, y: y, width: w, height: h))
            }
            context.fill(oval(0.09, 0.65, 0.82, 0.32), with: .color(.black.opacity(0.16)))
            let skin = Color(hex: "F7BA7C")
            for x in [CGFloat(0.28), 0.54] {
                context.fill(oval(x, 0.72, 0.18, 0.22), with: .color(.ink))
            }
            context.fill(oval(0.095, 0.46, 0.81, 0.41), with: .color(.tealGame))
            for x in [CGFloat(0.066), 0.764] {
                context.fill(oval(x, 0.56, 0.17, 0.18), with: .color(skin))
            }
            context.fill(oval(0.169, 0.128, 0.662, 0.602), with: .color(Color(hex: "633D2C")))
            context.fill(oval(0.205, 0.158, 0.59, 0.568), with: .color(skin))
            for x in [CGFloat(0.343), 0.592] {
                context.fill(oval(x, 0.431, 0.065, 0.077), with: .color(.ink))
            }
            var smile = Path()
            smile.move(to: CGPoint(x: 0.418, y: 0.574))
            smile.addQuadCurve(to: CGPoint(x: 0.582, y: 0.574), control: CGPoint(x: 0.5, y: 0.652))
            context.stroke(smile, with: .color(Color(hex: "88402D")), style: StrokeStyle(lineWidth: 0.03, lineCap: .round))
            let cap = Path(roundedRect: CGRect(x: 0.146, y: 0.042, width: 0.708, height: 0.356), cornerRadius: 0.179)
            context.fill(cap, with: .linearGradient(Gradient(colors: [Color(hex: "FFEC79"), Color(hex: "FFAC19")]),
                                                    startPoint: CGPoint(x: 0.24, y: 0.03), endPoint: CGPoint(x: 0.63, y: 0.43)))
            let ridge = Path(roundedRect: CGRect(x: 0.436, y: 0.023, width: 0.128, height: 0.32), cornerRadius: 0.048)
            context.fill(ridge, with: .color(.white.opacity(0.47)))
            let brim = Path(roundedRect: CGRect(x: 0.09, y: 0.29, width: 0.82, height: 0.097), cornerRadius: 0.045)
            context.fill(brim, with: .color(Color(hex: "F8B320")))
            context.stroke(brim, with: .color(Color(hex: "B6700A")), lineWidth: 0.021)
        }
    }
}

struct WarehouseGame: View {
    @ObservedObject var s: GameSession
    var equipment: [ServicePack.Equipment] = []
    @State private var puzzles = [WarehousePuzzle]()
    @State private var words = false

    var body: some View {
        ZStack {
            if puzzles.indices.contains(s.stage) {
                WarehouseBoard(s: s, round: WarehouseRound(puzzles[s.stage], words: words),
                               words: $words, total: puzzles.count).id(s.stage)
            }
        }
        .onAppear {
            guard puzzles.isEmpty else { return }
            puzzles = DealHistory.dealRounds(key: "\(s.id):\(s.level.rawValue)",
                                               signature: { $0.map.signature },
                                               detail: { ($0.verse?.words ?? $0.labels).joined(separator: " ") }) {
                WarehouseBook.shared.deal(s.level, equipment: equipment)
            }
        }
    }
}

private struct WarehouseBoard: View {
    @ObservedObject var s: GameSession
    @State var round: WarehouseRound
    @Binding var words: Bool
    let total: Int
    @State private var advice: WarehouseAdvice?
    @State private var bump: Int?
    @State private var attempts = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var puzzle: WarehousePuzzle { round.puzzle }
    private var hint: WarehouseAdvice? { s.hint ? advice : nil }
    private var animation: Animation? { reduceMotion ? nil : .easeOut(duration: 0.14) }

    private var instruction: String {
        if puzzle.depot { return "הזיזו את המחסנאי ודחפו כל ארגז למספר המדף שלו" }
        return words ? "דחפו כל מילה למספר המתאים בקטע" : "הזיזו את המחסנאי ודחפו את הארגזים לסימנים"
    }

    private var status: String {
        if hint == .undo { return "הדרך חסומה. בטלו מהלך ונסו דרך אחרת" }
        if case let .step(direction) = hint { return "התקדמו צעד אחד \(direction.name)" }
        if (words || puzzle.depot) && puzzle.labels.indices.contains(where: { i in
            guard let word = puzzle.filling(i, in: round.state) else { return false }
            return word != puzzle.labels[i]
        }) { return puzzle.depot ? "הארגז שבאדום שייך למדף אחר" : "המילה שבאדום שייכת למקום אחר" }
        return "מספר הצעדים \(round.history.count)"
    }

    var body: some View {
        GeometryReader { area in
            let size = area.size
            if size.width > 500 && size.width > size.height * 1.4 {
                let side = min(356, size.width * 0.50)
                HStack(spacing: 10) {
                    VStack(spacing: 3) {
                        if words { source }
                        board
                    }
                    VStack(spacing: 6) {
                        if puzzle.depot { shelfKey } else { mode }
                        if words { excerpt }
                        controls
                    }.frame(width: side)
                }.frame(width: size.width, height: size.height)
            } else {
                VStack(spacing: 5) {
                    if puzzle.depot {
                        shelfKey
                    } else {
                        HStack(spacing: 6) {
                            mode
                            if words { source }
                        }
                    }
                    if words { excerpt }
                    board
                    controls.frame(maxWidth: 500)
                }
                .frame(width: size.width, height: size.height)
            }
        }
        .frame(maxWidth: 1080, maxHeight: 880)
        .onAppear {
            let question = puzzle.depot ? WarehousePuzzle.depotQuestion : WarehousePuzzle.question
            s.begin(total: total, question: question, source: instruction, hint: true, hintDuration: 5.5)
            // The app shell maps letters to their zero-based keyboard position.
            s.onLetter = { key in
                let wasd: [Int: WarehouseDirection] = [22: .up, 0: .left, 18: .down, 3: .right]
                if let direction = wasd[key] { move(direction) }
            }
        }
        .task(id: s.hint) {
            advice = nil
            guard s.hint, !s.solved else { return }
            let puzzle = round.puzzle, state = round.state, useWords = round.words
            let task = Task.detached(priority: .userInitiated) { puzzle.advise(state, words: useWords) }
            let result = await withTaskCancellationHandler {
                await task.value
            } onCancel: {
                task.cancel()
            }
            guard !Task.isCancelled, s.hint, state == round.state, useWords == round.words else { return }
            advice = result
        }
        .task(id: attempts) {
            guard bump != nil else { return }
            do { try await Task.sleep(for: .milliseconds(350)) } catch { return }
            bump = nil
        }
    }

    private var mode: some View {
        Toggle(isOn: Binding(get: { words }, set: { next in
            guard !s.solved, next != words else { return }
            clearFeedback()
            round.useWords(next)
            words = next
            s.ask(WarehousePuzzle.question, source: instruction)
        })) {
            Text("השלמת מילים").lineLimit(1).minimumScaleFactor(0.7)
        }
        .font(.perek(.headline, .bold)).tint(Color.tealGame)
        .frame(maxWidth: 180, minHeight: 34)
        .disabled(s.solved).accessibilityIdentifier("warehouse-words")
    }

    private var shelfKey: some View {
        HStack(spacing: 6) {
            ForEach(puzzle.equipment.indices, id: \.self) { i in
                let item = puzzle.equipment[i]
                let correct = puzzle.filling(i, in: round.state).map { $0 == item.shelf }
                let color: Color = correct.map { $0 ? .tealGame : .red } ?? .ink
                let name = "\(item.name), מדף \(i + 1), \(item.shelf)"
                let read = { s.reader.read(spokenNumber(i + 1), followedBy: [item.name, item.shelf].compactMap(s.reader.reading)) }
                Button(action: read) {
                    VStack(spacing: 0) {
                        HStack(spacing: 4) {
                            Text("\(i + 1)").font(.perek(.body, .bold)).foregroundStyle(.white)
                                .frame(width: 24, height: 24).background(color, in: Circle())
                            Text(item.icon).font(.system(size: 22))
                            if let correct {
                                Image(systemName: correct ? "checkmark" : "xmark").font(.caption.bold())
                            }
                        }
                        Text(item.name).font(.perek(.body, .bold))
                        Text(item.shelf).font(.perek(.subheadline))
                    }
                    .lineLimit(1).minimumScaleFactor(0.65).foregroundStyle(color)
                    .padding(4).frame(maxWidth: .infinity)
                    .background(.white, in: RoundedRectangle(cornerRadius: 12))
                    .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(color.opacity(0.6), lineWidth: 2))
                }
                .buttonStyle(AnswerStyle(preview: read))
                .accessibilityLabel(name).accessibilityIdentifier("depot-shelf-\(i)")
            }
        }.frame(maxWidth: 520)
    }

    private var source: some View {
        Text(puzzle.verse?.source ?? "").font(.perek(.subheadline, .bold))
            .lineLimit(1).minimumScaleFactor(0.65)
            .foregroundStyle(Color.tealGame).accessibilityIdentifier("warehouse-source")
    }

    /// An explicit RTL row keeps blank numbers attached to their words on both sides of a Hebrew phrase.
    private var excerpt: some View {
        let passage = puzzle.verse?.words ?? []
        return HStack(spacing: 4) {
            ForEach(passage.indices, id: \.self) { i in
                if let target = puzzle.holes.firstIndex(of: i) {
                    let word = puzzle.filling(target, in: round.state)
                    let correct = word == puzzle.labels[target]
                    let ink: Color = word == nil ? .ink : correct ? .tealGame : .red
                    VStack(spacing: 0) {
                        Text("\(target + 1)").font(.perek(fixed: 12, .bold))
                        Text(word ?? "___").font(.perek(.headline, .bold))
                    }
                    .foregroundStyle(ink).padding(.horizontal, 3).frame(minWidth: 26, minHeight: 34)
                    .background(ink.opacity(0.09), in: RoundedRectangle(cornerRadius: 6))
                    .overlay(RoundedRectangle(cornerRadius: 6).strokeBorder(ink.opacity(0.65)))
                    .accessibilityElement(children: .ignore)
                    .accessibilityLabel("מקום \(target + 1), \(word ?? "ריק")")
                    .accessibilityValue(word == nil ? "" : correct ? "מתאים" : "לא מתאים")
                    .accessibilityIdentifier("warehouse-blank-\(target)")
                } else {
                    Text(passage[i]).font(.perek(.headline)).foregroundStyle(Color.ink)
                }
            }
        }
        .environment(\.layoutDirection, .rightToLeft)
        .lineLimit(1).minimumScaleFactor(0.6)
    }

    private var controls: some View {
        let canReturn = !s.solved && !round.history.isEmpty
        return VStack(spacing: 3) {
            Text(status).font(.perek(.subheadline, .bold)).foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.65)
            HStack(spacing: 4) {
                arrow(.left, "arrow.left", .leftArrow)
                arrow(.up, "arrow.up", .upArrow)
                arrow(.down, "arrow.down", .downArrow)
                arrow(.right, "arrow.right", .rightArrow)
                command("arrow.uturn.left", PuzzleCommand.back, id: "undo", enabled: canReturn, lit: hint == .undo) {
                    round.undo()
                }
                command("arrow.counterclockwise", PuzzleCommand.restart, id: "reset", enabled: canReturn) {
                    round.reset()
                }
            }
            .environment(\.layoutDirection, .leftToRight)
        }
    }

    private func arrow(_ direction: WarehouseDirection, _ icon: String, _ key: KeyEquivalent) -> some View {
        command(icon, direction.name, id: String(direction.rawValue), enabled: !s.solved, lit: hint == .step(direction)) {
            move(direction)
        }
        .keyboardShortcut(key, modifiers: [])
    }

    private func command(_ icon: String, _ name: String, id: String, enabled: Bool, lit: Bool = false,
                         action: @escaping () -> Void) -> some View {
        let movement = id.count == 1
        return Button {
            guard enabled, !s.showingDetail else { return }
            if !movement { clearFeedback() }
            action()
        } label: {
            Image(systemName: icon).font(.headline.bold())
                .frame(maxWidth: .infinity, minHeight: 44, maxHeight: 44)
                .foregroundStyle(movement ? Color.white : Color.ink)
                .background(movement ? Color.tealGame : Color(hex: "E8E0FA"), in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(lit ? Color.orange : .clear, lineWidth: 4))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) }))
        .opacity(enabled ? 1 : 0.48).disabled(!enabled).allowsHitTesting(enabled)
        .accessibilityLabel(name).accessibilityIdentifier("warehouse-\(id)")
    }

    private var board: some View {
        GeometryReader { area in
            let size = area.size
            let width = puzzle.map.width, height = puzzle.map.rows.count
            let unit = max(1, min(size.width / CGFloat(width), size.height / CGFloat(height)))
            let swipe = DragGesture(minimumDistance: 10).onEnded { value in
                if let direction = WarehouseDirection.swipe(value.translation) { move(direction) }
            }
            let tap = SpatialTapGesture().onEnded { value in
                let x = Int(value.location.x / unit), y = Int(value.location.y / unit)
                guard (0..<width).contains(x), (0..<height).contains(y) else { return }
                if let direction = puzzle.direction(from: round.state.player, to: y * width + x) { move(direction) }
            }
            ZStack(alignment: .topLeading) {
                WarehouseFloor(puzzle: puzzle)
                ForEach(puzzle.map.targets.indices, id: \.self) { i in
                    goal(i, unit)
                }
                ForEach(round.state.boxes.indices, id: \.self) { box in
                    crate(box, unit)
                }
                WarehouseHelper().frame(width: unit, height: unit)
                    .position(point(round.state.player, unit))
                if words || puzzle.depot {
                    ForEach(puzzle.map.targets.indices, id: \.self) { i in
                        let mark = puzzle.map.targets[i]
                        if round.state.boxes.contains(mark) || round.state.player == mark {
                            Text("\(i + 1)").font(.perek(fixed: max(10, unit * 0.24), .bold))
                                .foregroundStyle(.white).frame(width: unit * 0.32, height: unit * 0.32)
                                .background(Color.ink, in: Circle())
                                .position(point(mark, unit)).offset(x: unit * 0.33, y: -unit * 0.34)
                        }
                    }
                }
                if let bump {
                    RoundedRectangle(cornerRadius: unit * 0.13).strokeBorder(.red, lineWidth: 3)
                        .frame(width: unit, height: unit).position(point(bump, unit))
                }
                if case let .step(direction) = hint {
                    cue(direction, unit)
                }
            }
            .frame(width: unit * CGFloat(width), height: unit * CGFloat(height))
            .clipShape(RoundedRectangle(cornerRadius: unit * 0.14))
            .contentShape(Rectangle())
            .gesture(swipe.exclusively(before: tap))
            .accessibilityElement(children: .ignore).accessibilityLabel(description)
            .accessibilityIdentifier("warehouse-grid")
            .frame(width: size.width, height: size.height)
        }
        .environment(\.layoutDirection, .leftToRight)
    }

    private func point(_ slot: Int, _ unit: CGFloat) -> CGPoint {
        CGPoint(x: (CGFloat(slot % puzzle.map.width) + 0.5) * unit,
                y: (CGFloat(slot / puzzle.map.width) + 0.5) * unit)
    }

    private func goal(_ i: Int, _ unit: CGFloat) -> some View {
        ZStack {
            Circle().fill(Color(hex: "C5EFD6"))
            Circle().strokeBorder(Color.tealGame, style: StrokeStyle(lineWidth: unit * 0.057, dash: [unit * 0.12, unit * 0.055]))
            if words || puzzle.depot {
                Text("\(i + 1)").font(.perek(fixed: unit * 0.47, .bold)).foregroundStyle(Color.ink)
            } else {
                Circle().fill(Color.tealGame).frame(width: unit * 0.23, height: unit * 0.23)
            }
        }
        .frame(width: unit * 0.78, height: unit * 0.78)
        .position(point(puzzle.map.targets[i], unit))
    }

    private func crate(_ i: Int, _ unit: CGFloat) -> some View {
        let slot = round.state.boxes[i]
        let matched = puzzle.map.targets.firstIndex(of: slot).map { puzzle.matches(i, at: $0, words: words) }
        return WarehouseCrate(word: words ? puzzle.labels[i] : nil,
                              icon: puzzle.depot ? puzzle.equipment[i].icon : nil, matched: matched)
            .frame(width: unit, height: unit).position(point(slot, unit))
    }

    private func cue(_ direction: WarehouseDirection, _ unit: CGFloat) -> some View {
        Canvas { context, _ in
            let start = point(round.state.player, unit)
            let dx = CGFloat(direction.dx), dy = CGFloat(direction.dy)
            let end = CGPoint(x: start.x + dx * unit, y: start.y + dy * unit)
            var path = Path()
            path.move(to: start)
            path.addLine(to: end)
            for sign in [CGFloat(-1), 1] {
                path.move(to: end)
                path.addLine(to: CGPoint(x: end.x - unit * (dx * 0.31 + dy * sign * 0.21),
                                         y: end.y - unit * (dy * 0.31 + dx * sign * 0.21)))
            }
            context.stroke(path, with: .color(.ink), style: StrokeStyle(lineWidth: unit * 0.2, lineCap: .round))
            context.stroke(path, with: .color(.yellow), style: StrokeStyle(lineWidth: unit * 0.1, lineCap: .round))
        }
        .allowsHitTesting(false)
    }

    private var description: String {
        func location(_ slot: Int) -> String {
            "שורה \(slot / puzzle.map.width + 1), עמודה \(slot % puzzle.map.width + 1) משמאל"
        }
        var labels = ["המחסנאי \(location(round.state.player))"]
        for (i, slot) in round.state.boxes.enumerated() {
            let name = puzzle.depot ? puzzle.equipment[i].name : words ? puzzle.labels[i] : "ארגז"
            labels.append("\(name) \(location(slot))")
        }
        for (i, slot) in puzzle.map.targets.enumerated() { labels.append("יעד \(i + 1) \(location(slot))") }
        return labels.joined(separator: ". ")
    }

    private func clearFeedback() {
        bump = nil
        s.dismissHint()
    }

    private func move(_ direction: WarehouseDirection) {
        guard !s.solved, !s.showingDetail else { return }
        if withAnimation(animation, { round.step(direction) }) {
            clearFeedback()
            if round.complete { s.answer(true) }
        } else {
            bump = puzzle.neighbor(round.state.player, direction)
            attempts += 1
        }
    }
}
