import SwiftUI

/// A place for a stick, in units of one stick.
struct StickSeg {
    let x1: CGFloat, y1: CGFloat, x2: CGFloat, y2: CGFloat

    init(_ x1: CGFloat, _ y1: CGFloat, _ x2: CGFloat, _ y2: CGFloat) {
        self.x1 = x1
        self.y1 = y1
        self.x2 = x2
        self.y2 = y2
    }

    var middle: CGPoint { CGPoint(x: (x1 + x2) / 2, y: (y1 + y2) / 2) }
    func at(_ corner: CGPoint) -> StickSeg { StickSeg(x1 + corner.x, y1 + corner.y, x2 + corner.x, y2 + corner.y) }
}

/// The places on which sticks can lie, and what makes a set of sticks right. A set is a number with a bit for every place.
/// Keep everything here in sync with Compose.
protocol StickField {
    var places: Int { get }
    /// Where every place is. In a tall room a long exercise takes two lines.
    func shape(tall: Bool) -> [StickSeg]
    /// Sticks that are always there.
    func fixed(tall: Bool) -> [StickSeg]
    func right(_ sticks: Int) -> Bool
}

func stickBits(_ places: Int...) -> Int { places.reduce(0) { $0 | 1 << $1 } }

/// An exercise with `lengths` digits in its two numbers and its result. The sign of a sum can lose a stick or get one.
struct StickExercise: StickField {
    /// Places of a digit: top, upper right, lower right, bottom, lower left, upper left, middle.
    private static let digits = [stickBits(0, 1, 2, 3, 4, 5), stickBits(1, 2), stickBits(0, 1, 6, 4, 3), stickBits(0, 1, 6, 2, 3), stickBits(5, 6, 1, 2), stickBits(0, 5, 6, 2, 3), stickBits(0, 5, 6, 4, 3, 2), stickBits(0, 1, 2), stickBits(0, 1, 2, 3, 4, 5, 6), stickBits(0, 1, 2, 3, 5, 6)]
    /// Some write 6 without its top and 9 without its bottom.
    private static let others = [stickBits(5, 6, 4, 3, 2): 6, stickBits(0, 1, 2, 5, 6): 9]
    private static let segs = [StickSeg(0, 0, 1, 0), StickSeg(1, 0, 1, 1), StickSeg(1, 1, 1, 2), StickSeg(0, 2, 1, 2), StickSeg(0, 1, 0, 2), StickSeg(0, 0, 0, 1), StickSeg(0, 1, 1, 1)]
    private static let step: CGFloat = 1.5

    let lengths: [Int], times: Bool
    private var all: Int { lengths.reduce(0, +) }
    var places: Int { all * 7 + (times ? 0 : 2) }

    func write(_ numbers: [Int], minus: Bool) -> Int {
        var sticks = times ? 0 : stickBits(all * 7) | (minus ? 0 : stickBits(all * 7 + 1))
        for (i, digit) in numbers.map({ "\($0)" }).joined().enumerated() { sticks |= Self.digits[digit.wholeNumberValue ?? 0] << (i * 7) }
        return sticks
    }

    /// The numbers that are written, or nil when something else is there.
    func numbers(_ sticks: Int) -> [Int]? {
        var from = 0, found = [Int]()
        for length in lengths {
            var number = 0
            for i in 0..<length {
                let one = sticks >> ((from + i) * 7) & 127
                guard let digit = Self.digits.firstIndex(of: one) ?? Self.others[one] else { return nil }
                if i == 0, length > 1, digit == 0 { return nil }
                number = number * 10 + digit
            }
            from += length
            found.append(number)
        }
        return found
    }

    /// Whether it can be read as an exercise, true or not.
    func legible(_ sticks: Int) -> Bool { numbers(sticks) != nil && (times || sticks >> (all * 7) & 1 == 1) }

    func right(_ sticks: Int) -> Bool {
        guard legible(sticks), let n = numbers(sticks) else { return false }
        if times { return n[0] * n[1] == n[2] }
        return n[2] == (sticks >> (all * 7 + 1) & 1 == 1 ? n[0] + n[1] : n[0] - n[1])
    }

    /// Where every digit begins, and then the sign and the equals sign.
    private func corners(_ tall: Bool) -> [CGPoint] {
        var found = [CGPoint](), x: CGFloat = 0
        func number(_ length: Int, _ y: CGFloat) {
            for _ in 0..<length {
                found.append(CGPoint(x: x, y: y))
                x += Self.step
            }
        }
        number(lengths[0], 0)
        let sign = CGPoint(x: x, y: 0)
        x += Self.step
        number(lengths[1], 0)
        if tall { x = (x - CGFloat(lengths[2] + 1) * Self.step) / 2 }
        let line: CGFloat = tall ? 2.9 : 0, equals = CGPoint(x: x, y: line)
        x += Self.step
        number(lengths[2], line)
        return found + [sign, equals]
    }

    func shape(tall: Bool) -> [StickSeg] {
        let corners = corners(tall)
        let numbers = corners.prefix(all).flatMap { corner in Self.segs.map { $0.at(corner) } }
        return times ? numbers : numbers + [StickSeg(0, 1, 1, 1), StickSeg(0.5, 0.5, 0.5, 1.5)].map { $0.at(corners[all]) }
    }

    func fixed(tall: Bool) -> [StickSeg] {
        let corners = corners(tall)
        let equals = [StickSeg(0, 0.8, 1, 0.8), StickSeg(0, 1.25, 1, 1.25)].map { $0.at(corners[all + 1]) }
        return times ? equals + [StickSeg(0.12, 0.62, 0.88, 1.38), StickSeg(0.88, 0.62, 0.12, 1.38)].map { $0.at(corners[all]) } : equals
    }
}

/// A net of squares or of triangles. It is right when there are exactly `want` of them, large and small, and no stick is left over.
struct StickNet: StickField {
    let triangles: Bool
    var want = 0
    private var segs = [StickSeg]()
    private(set) var faces = [Int]()
    let outlines: [[CGPoint]]

    private init(triangles: Bool, ways: [[CGPoint]]) {
        self.triangles = triangles
        outlines = ways
        /// Points that are nearly the same are one.
        func key(_ a: CGPoint, _ b: CGPoint) -> Set<[Int]> { Set([a, b].map { [Int(($0.x * 100).rounded()), Int(($0.y * 100).rounded())] }) }
        var known = [Set<[Int]>: Int]()
        for way in ways {
            var face = 0
            for (i, a) in way.enumerated() {
                let b = way[(i + 1) % way.count], name = key(a, b)
                if known[name] == nil {
                    known[name] = segs.count
                    segs.append(StickSeg(a.x, a.y, b.x, b.y))
                }
                face |= 1 << known[name]!
            }
            faces.append(face)
        }
    }

    static func squares(_ wide: Int, _ high: Int) -> StickNet {
        var ways = [[CGPoint]]()
        for side in 1...min(wide, high) {
            for y in 0...(high - side) {
                for x in 0...(wide - side) {
                    func at(_ right: Int, _ down: Int) -> CGPoint { CGPoint(x: x + right, y: y + down) }
                    var way = [CGPoint]()
                    for i in 0..<side { way.append(at(i, 0)) }
                    for i in 0..<side { way.append(at(side, i)) }
                    for i in 0..<side { way.append(at(side - i, side)) }
                    for i in 0..<side { way.append(at(0, side - i)) }
                    ways.append(way)
                }
            }
        }
        return StickNet(triangles: false, ways: ways)
    }

    static func triangles(_ rows: Int) -> StickNet {
        func at(_ row: Int, _ place: Int) -> CGPoint { CGPoint(x: CGFloat(rows - row) / 2 + CGFloat(place), y: CGFloat(row) * 0.866) }
        var ways = [[CGPoint]]()
        for side in 1...rows {
            for row in 0...(rows - side) {
                for place in 0...row {
                    var way = [CGPoint]()
                    for i in 0..<side { way.append(at(row + i, place + i)) }
                    for i in 0..<side { way.append(at(row + side, place + side - i)) }
                    for i in 0..<side { way.append(at(row + side - i, place)) }
                    ways.append(way)
                }
            }
        }
        for row in 1..<rows { for place in 0..<row { ways.append([at(row, place), at(row, place + 1), at(row + 1, place + 1)]) } }
        return StickNet(triangles: true, ways: ways)
    }

    var places: Int { segs.count }
    func shape(tall: Bool) -> [StickSeg] { segs }
    func fixed(tall: Bool) -> [StickSeg] { [] }
    func right(_ sticks: Int) -> Bool { clean(sticks) == want }
    func whole(_ sticks: Int) -> [Int] { faces.filter { $0 & sticks == $0 } }

    /// How many there are, or zero when a stick belongs to none of them.
    func clean(_ sticks: Int) -> Int {
        let found = whole(sticks)
        return found.reduce(0, |) == sticks ? found.count : 0
    }

    func wanting(_ count: Int) -> StickNet {
        var net = self
        net.want = count
        return net
    }
}

/// A fish of eight sticks that swims to the left, on a net that stands on its corner. It is right when it swims to the right.
struct StickFish: StickField {
    private struct Point: Hashable { let x: Int, y: Int }

    private let edges: [[Point]]
    /// The sticks of every turned fish, and its nose.
    private let turned: [Int: Point]
    let start: Int, goal: Int

    init() {
        var edges = [[Point]]()
        for y in -1...2 {
            for x in -1...2 {
                if x < 2 { edges.append([Point(x: x, y: y), Point(x: x + 1, y: y)]) }
                if y < 2 { edges.append([Point(x: x, y: y), Point(x: x, y: y + 1)]) }
            }
        }
        self.edges = edges
        func sticks(_ fish: [[Point]]) -> Int? {
            var sum = 0
            for edge in fish {
                guard let place = edges.firstIndex(where: { Set($0) == Set(edge) }) else { return nil }
                sum |= 1 << place
            }
            return sum
        }
        let body = [[0, 0, 1, 0], [0, 0, 0, 1], [1, 0, 1, 1], [0, 1, 1, 1], [1, 1, 2, 1], [1, 1, 1, 2], [1, 0, 2, 0], [0, 1, 0, 2]].map { [Point(x: $0[0], y: $0[1]), Point(x: $0[2], y: $0[3])] }
        let start = sticks(body) ?? 0
        var turned = [Int: Point]()
        for x in -1...3 {
            for y in -1...3 {
                if let fish = sticks(body.map { edge in edge.map { Point(x: x - $0.x, y: y - $0.y) } }) { turned[fish] = Point(x: x, y: y) }
            }
        }
        self.start = start
        self.turned = turned
        goal = turned.keys.min { (start & ~$0).nonzeroBitCount < (start & ~$1).nonzeroBitCount } ?? 0
    }

    private func at(_ point: Point) -> CGPoint { CGPoint(x: CGFloat(point.x + point.y) * 0.7071, y: CGFloat(point.x - point.y) * 0.7071) }

    var places: Int { edges.count }
    func shape(tall: Bool) -> [StickSeg] {
        edges.map { edge in
            let from = at(edge[0]), to = at(edge[1])
            return StickSeg(from.x, from.y, to.x, to.y)
        }
    }
    func fixed(tall: Bool) -> [StickSeg] { [] }
    func right(_ sticks: Int) -> Bool { turned[sticks] != nil }

    /// The corners of its body, from the nose, for a fish that is ready.
    func scales(_ sticks: Int) -> [CGPoint]? {
        turned[sticks].map { nose in [(0, 0), (1, 0), (1, 1), (0, 1)].map { at(Point(x: nose.x - $0.0, y: nose.y - $0.1)) } }
    }
}

/// Every answer that is right is taken, and it ends by itself.
struct StickTask {
    static let away = -1, miss = "עוד לא!"
    static let fix = "מתקנים את התרגיל!", turn = "הופכים את הדג!"
    static let squareGoals = [2: "עושים שני ריבועים!", 3: "עושים שלושה ריבועים!", 4: "עושים ארבעה ריבועים!", 5: "עושים חמישה ריבועים!", 6: "עושים שישה ריבועים!"]
    static let triangleGoals = [3: "עושים שלושה משולשים!", 4: "עושים ארבעה משולשים!", 5: "עושים חמישה משולשים!", 6: "עושים שישה משולשים!"]
    static let orders = ["מזיזים מקל אחד", "מזיזים שני מקלות", "מזיזים שלושה מקלות"], removeTwo = "מסירים שני מקלות"
    static let trueNow = "התרגיל נכון!", exactly = "בדיוק!", swims = "הדג שוחה ימינה!"

    let field: any StickField, start: Int, goal: Int, moves: Int, removes: Bool, first: [Int]
    /// The place of every stick, or `away`, after every step.
    private var steps: [[Int]]
    private(set) var held: Int?

    init(_ field: any StickField, _ start: Int, _ goal: Int, _ moves: Int, removes: Bool = false) {
        self.field = field
        self.start = start
        self.goal = goal
        self.moves = moves
        self.removes = removes
        first = (0..<field.places).filter { start >> $0 & 1 == 1 }
        steps = [first]
    }

    var question: String {
        if let net = field as? StickNet { return (net.triangles ? Self.triangleGoals : Self.squareGoals)[net.want] ?? "" }
        return field is StickFish ? Self.turn : Self.fix
    }
    var source: String {
        if field is StickNet { return "סופרים גדולים וקטנים, ובלי מקלות מיותרים" }
        return field is StickFish ? "הדג שוחה שמאלה, ורוצה לשחות ימינה" : "מקל שהוזז לא נעלם: מחפשים לו מקום אחר"
    }
    var done: String { field is StickNet ? Self.exactly : field is StickFish ? Self.swims : Self.trueNow }
    var order: String { removes ? Self.removeTwo : Self.orders[moves - 1] }
    var at: [Int] { steps[steps.count - 1] }
    var made: Int { steps.count - 1 }
    var sticks: Int { at.reduce(0) { $1 == Self.away ? $0 : $0 | 1 << $1 } }
    var moved: Int { zip(at, first).filter { $0 != $1 }.count }

    /// Lifts a stick, if one more may be moved.
    mutating func lift(_ stick: Int) -> Bool {
        guard at[stick] != Self.away, at[stick] != first[stick] || moved < moves else { return false }
        held = stick
        return true
    }

    mutating func letGo() { held = nil }

    /// Lays the lifted stick on a free place, or takes it off the board.
    mutating func lay(_ place: Int) -> Bool? {
        guard let stick = held else { return nil }
        held = nil
        guard (place == Self.away) == removes, removes || sticks >> place & 1 == 0 else { return nil }
        var after = at
        after[stick] = place
        steps.append(after)
        return field.right(sticks) ? true : moved == moves ? false : nil
    }

    mutating func undo(all: Bool) {
        held = nil
        if all { steps = [steps[0]] } else if steps.count > 1 { steps.removeLast() }
    }

    /// A stick that is not a part of the answer, and a place that waits for one.
    var next: (stick: Int?, place: Int?) {
        let sticks = sticks
        return (at.indices.first { at[$0] != Self.away && goal >> at[$0] & 1 == 0 }, (0..<field.places).first { (goal & ~sticks) >> $0 & 1 == 1 })
    }

    // MARK: Dealing

    /// A true exercise from which sticks were moved, so that it can still be read and is not true any more.
    private static func exercise(_ moves: Int, times: Bool, signs: Bool, _ draw: () -> [Int]) -> StickTask {
        while true {
            let n = draw(), field = StickExercise(lengths: n.map { "\($0)".count }, times: times)
            let goal = field.write(n, minus: !times && n[0] + n[1] != n[2]), last = signs || times ? field.places : field.places - 2
            func next(_ sticks: Int) -> [Int] {
                let free = (0..<last).filter { sticks >> $0 & 1 == 0 }
                return (0..<last).filter { sticks >> $0 & 1 == 1 }.flatMap { from in free.map { sticks ^ (1 << from | 1 << $0) } }
            }
            let near = next(goal)
            let far = moves == 1 ? near : near.shuffled().prefix(12).flatMap { next($0) }.filter { (goal & ~$0).nonzeroBitCount == 2 }
            let start = far.shuffled().first { sticks in field.legible(sticks) && !field.right(sticks) && (moves == 1 || !next(sticks).contains { field.right($0) }) }
            if let start { return StickTask(field, start, goal, moves) }
        }
    }

    private static func sum(_ top: Int, minus: Bool) -> [Int] {
        while true {
            let b = Int.random(in: 1..<top), c = Int.random(in: (minus ? 0 : b)...top)
            if !minus { return [c - b, b, c] }
            if b + c <= top { return [b + c, b, c] }
        }
    }

    /// Two nets without spare sticks, one of which becomes the other.
    private static func nets(_ net: StickNet, _ moves: Int, removes: Bool, _ from: ClosedRange<Int>, _ to: ClosedRange<Int>) -> StickTask {
        let small = net.faces.filter { $0.nonzeroBitCount == (net.triangles ? 3 : 4) }
        while true {
            let drawn = Array(Set((0..<500).map { _ in small.shuffled().prefix(Int.random(in: 2...7)).reduce(0, |) })).map { (sticks: $0, count: net.clean($0)) }
            let goals = drawn.filter { to.contains($0.count) }
            for start in drawn where from.contains(start.count) {
                for goal in goals where goal.count != start.count && (start.sticks & ~goal.sticks).nonzeroBitCount == moves {
                    let same = goal.sticks.nonzeroBitCount == start.sticks.nonzeroBitCount
                    if removes ? goal.sticks & ~start.sticks == 0 : same { return StickTask(net.wanting(goal.count), start.sticks, goal.sticks, moves, removes: removes) }
                }
            }
        }
    }

    /// Whole squares, one stick of which went astray.
    private static func astray() -> StickTask {
        let net = StickNet.squares(3, 2), small = net.faces.filter { $0.nonzeroBitCount == 4 }
        while true {
            let goal = small.shuffled().prefix(2).reduce(0, |)
            guard net.clean(goal) == 2, let from = (0..<net.places).filter({ goal >> $0 & 1 == 1 }).randomElement(), let to = (0..<net.places).filter({ goal >> $0 & 1 == 0 }).randomElement() else { continue }
            let start = goal ^ (1 << from | 1 << to), field = net.wanting(2)
            if !field.right(start) { return StickTask(field, start, goal, 1) }
        }
    }

    static func deal(level: Level) -> [StickTask] {
        switch level {
        case .big:
            return [exercise(1, times: false, signs: true) { sum(9, minus: Bool.random()) }, nets(.squares(3, 3), 2, removes: true, 4...6, 2...5),
                    exercise(1, times: false, signs: true) { sum(29, minus: Bool.random()) }, nets(.triangles(3), 2, removes: false, 3...6, 3...6)]
        case .teen:
            let fish = StickFish()
            let product = exercise(2, times: true, signs: true) {
                let a = Int.random(in: 2...9), b = Int.random(in: 2...9)
                return [a, b, a * b]
            }
            return [exercise(2, times: false, signs: true) { sum(49, minus: Bool.random()) }, nets(.squares(3, 3), 3, removes: false, 3...6, 3...6), product, StickTask(fish, fish.start, fish.goal, 3)]
        default:
            return [exercise(1, times: false, signs: false) { sum(9, minus: false) }, astray(), exercise(1, times: false, signs: false) { sum(9, minus: true) }]
        }
    }
}

struct SticksGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [StickTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { StickBoard(s: s, task: rounds[s.stage], total: rounds.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "MATCHSTICKS:\(s.level.rawValue)", signature: { $0.map { "\($0.start)-\($0.goal)" }.joined(separator: ";") }) {
                    StickTask.deal(level: s.level)
                }
            }
        }
    }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

/// How the field lies in a room: the length of a stick, and where the corner is.
private struct StickSpread {
    let unit: CGFloat, corner: CGPoint, shape: [StickSeg], fixed: [StickSeg]

    init(_ field: any StickField, _ size: CGSize) {
        let two = field is StickExercise && size.width < size.height * 1.5
        shape = field.shape(tall: two)
        fixed = field.fixed(tall: two)
        let xs = (shape + fixed).flatMap { [$0.x1, $0.x2] }, ys = (shape + fixed).flatMap { [$0.y1, $0.y2] }
        let left = xs.min() ?? 0, right = xs.max() ?? 1, top = ys.min() ?? 0, bottom = ys.max() ?? 1
        unit = max(1, min(size.width * 0.88 / (right - left), size.height * 0.84 / (bottom - top), 120))
        corner = CGPoint(x: (size.width - unit * (right + left)) / 2, y: (size.height - unit * (bottom + top)) / 2)
    }

    func at(_ point: CGPoint) -> CGPoint { CGPoint(x: point.x * unit + corner.x, y: point.y * unit + corner.y) }

    /// How far a point is from a place.
    func far(_ point: CGPoint, _ seg: StickSeg) -> CGFloat {
        let a = at(CGPoint(x: seg.x1, y: seg.y1)), b = at(CGPoint(x: seg.x2, y: seg.y2)), dx = b.x - a.x, dy = b.y - a.y
        let part = min(1, max(0, ((point.x - a.x) * dx + (point.y - a.y) * dy) / max(1, dx * dx + dy * dy)))
        return hypot(point.x - a.x - dx * part, point.y - a.y - dy * part)
    }

    func path(_ way: [CGPoint]) -> Path {
        Path { path in
            path.addLines(way.map(at))
            path.closeSubpath()
        }
    }
}

/// A wooden stick that lies flat.
private struct StickWood: View {
    let color: Color, unit: CGFloat, high: Bool, lit: Bool

    var body: some View {
        let thick = unit * (high ? 0.18 : 0.15), long = unit * (high ? 0.88 : 0.82) + thick
        ZStack {
            if lit { Capsule().fill(Color(hex: "FFE08A")).frame(width: long + thick * 0.7, height: thick * 1.7) }
            Capsule().fill(color).overlay(Capsule().fill(.black.opacity(0.25)))
            Capsule().fill(color).padding(thick * 0.13)
            Capsule().fill(.white.opacity(0.45)).frame(width: long * 0.8, height: thick * 0.18)
        }
        .frame(width: long, height: thick)
    }
}

private struct StickBoard: View {
    @ObservedObject var s: GameSession
    @State var task: StickTask
    let total: Int
    @State private var finger: CGPoint?
    @State private var shake: CGFloat = 0

    private static let colors = ["E5533D", "F5B833", "55B56A", "3F8FD6", "9566C9"].map { Color(hex: $0) }
    private static let fills = ["FFD35A", "7FD1E8", "FF9E8A", "A9DE8B", "C9A6EC"].map { Color(hex: $0) }
    private var help: (stick: Int?, place: Int?) { s.hint && !s.solved ? task.next : (nil, nil) }

    var body: some View {
        VStack(spacing: 8) {
            HStack(spacing: 8) {
                if let net = task.field as? StickNet { chip("עכשיו: \(net.whole(task.sticks).count)", "E3F1FB") }
                Button { s.reader.preview(task.order) } label: { chip("\(task.order): \(task.moved)/\(task.moves)", task.moved == task.moves && !s.solved ? "FFD9CF" : "FFF0C2") }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(task.order) })).modifier(Shake(amount: shake))
            }
            .frame(height: 42)
            GeometryReader { area in board(area.size, StickSpread(task.field, area.size)) }.clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                HStack(spacing: 8) {
                    PuzzleCommand(s: s, name: PuzzleCommand.back, ready: task.made > 0, id: "undo") { undo(all: false) }
                    PuzzleCommand(s: s, name: PuzzleCommand.restart, ready: task.made > 0, id: "restart") { undo(all: true) }
                }
                .frame(height: 52)
            }
        }
        .onAppear { s.begin(total: total, question: task.question, source: task.source, hint: true, narration: [Reading.lookup(task.order)].compactMap { $0 }) }
    }

    private func chip(_ text: String, _ color: String) -> some View {
        label(text, 19).lineLimit(1).padding(.horizontal, 14).padding(.vertical, 6).background(Color(hex: color), in: RoundedRectangle(cornerRadius: 14))
    }

    private func undo(all: Bool) { withAnimation(.easeInOut(duration: 0.32)) { task.undo(all: all) } }

    // MARK: Moving

    @discardableResult private func lift(_ stick: Int) -> Bool {
        s.dismissHint()
        if task.lift(stick) { return true }
        shake = 1
        withAnimation(.linear(duration: 0.9)) { shake = 0 }
        return false
    }

    private func lay(_ place: Int) {
        var result: Bool?
        withAnimation(.easeInOut(duration: 0.32)) {
            finger = nil
            result = task.lay(place)
        }
        if let answer = result { s.answer(answer, completionName: task.done, missName: StickTask.miss) }
    }

    private func stick(_ point: CGPoint, _ spread: StickSpread) -> Int? {
        let near = task.at.indices.filter { task.at[$0] != StickTask.away }.map { ($0, spread.far(point, spread.shape[task.at[$0]])) }.min { $0.1 < $1.1 }
        return near.flatMap { $0.1 < spread.unit * 0.42 ? $0.0 : nil }
    }

    private func put(_ point: CGPoint, _ spread: StickSpread) {
        guard let held = task.held else { return }
        if task.removes { return lay(StickTask.away) }
        let sticks = task.sticks, own = task.at[held]
        let near = spread.shape.indices.filter { sticks >> $0 & 1 == 0 || $0 == own }.map { ($0, spread.far(point, spread.shape[$0])) }.min { $0.1 < $1.1 }
        if let near, near.0 != own, near.1 < spread.unit * 0.5 { return lay(near.0) }
        withAnimation(.easeInOut(duration: 0.32)) {
            finger = nil
            task.letGo()
        }
    }

    private func tap(_ point: CGPoint, _ spread: StickSpread) {
        guard !s.solved else { return }
        let touched = stick(point, spread)
        if task.removes {
            if let touched, lift(touched) { lay(StickTask.away) }
        } else if let touched, touched != task.held { lift(touched) } else { put(point, spread) }
    }

    // MARK: The board

    private func board(_ size: CGSize, _ spread: StickSpread) -> some View {
        ZStack {
            LinearGradient(colors: [Color(hex: "2F7F67"), Color(hex: "1F5F50")], startPoint: .top, endPoint: .bottom)
            ground(spread)
            ForEach(task.at.indices, id: \.self) { i in wood(i, size, spread) }
        }
        .frame(width: size.width, height: size.height)
        .contentShape(Rectangle())
        .teaches("stick", !s.solved) { _ in
            guard let place = task.at.first(where: { $0 != StickTask.away }) else { return [] }
            let seg = spread.shape[place], from = spread.at(CGPoint(x: (seg.x1 + seg.x2) / 2, y: (seg.y1 + seg.y2) / 2))
            return [from, CGPoint(x: from.x + spread.unit * 0.8, y: from.y - spread.unit * 0.8)]
        }
        .gesture(DragGesture(minimumDistance: 6).onChanged { move in
            guard !s.solved else { return }
            if finger == nil {
                guard let touched = stick(move.startLocation, spread), task.held == touched || lift(touched) else { return }
            }
            finger = move.location
        }.onEnded { move in
            if finger != nil { put(move.location, spread) }
        })
        .simultaneousGesture(SpatialTapGesture().onEnded { tap($0.location, spread) })
        .accessibilityElement().accessibilityLabel(task.question).accessibilityIdentifier("sticks")
    }

    private func ground(_ spread: StickSpread) -> some View {
        let sticks = task.sticks, net = task.field as? StickNet, fish = (task.field as? StickFish)?.scales(sticks), help = help, lifted = task.held != nil, solved = s.solved, removes = task.removes
        return TimelineView(.animation(minimumInterval: 1 / 30, paused: !solved)) { time in
            Canvas { ctx, size in
                let clock = moment(time.date), unit = spread.unit
                for i in 0...60 {
                    let r = CGFloat(6 + i % 5 * 5), x = size.width * CGFloat(i * 37 % 101) / 101, y = size.height * CGFloat(i * 53 % 97) / 97
                    ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(0.04)))
                }
                if let net {
                    for (i, face) in net.faces.enumerated() where face & sticks == face {
                        ctx.fill(spread.path(net.outlines[i]), with: .color(Self.fills[i % Self.fills.count].opacity(solved ? 0.6 + 0.2 * sin(clock * 4 + Double(i)) : 0.28)))
                    }
                }
                if solved, let fish { draw(fish, ctx, spread, clock) }
                for (i, seg) in spread.shape.enumerated() {
                    let lit = lifted && sticks >> i & 1 == 0, wanted = help.place == i && !removes
                    var rod = Path()
                    let dx = (seg.x2 - seg.x1) * 0.14, dy = (seg.y2 - seg.y1) * 0.14
                    rod.move(to: spread.at(CGPoint(x: seg.x1 + dx, y: seg.y1 + dy)))
                    rod.addLine(to: spread.at(CGPoint(x: seg.x2 - dx, y: seg.y2 - dy)))
                    ctx.stroke(rod, with: .color(wanted ? Color(hex: "FFC23C").opacity(0.8) : .white.opacity(lit ? 0.4 : 0.13)), style: StrokeStyle(lineWidth: unit * 0.13, lineCap: .round))
                }
                for seg in spread.fixed {
                    var stick = Path()
                    let dx = (seg.x2 - seg.x1) * 0.09, dy = (seg.y2 - seg.y1) * 0.09
                    stick.move(to: spread.at(CGPoint(x: seg.x1 + dx, y: seg.y1 + dy)))
                    stick.addLine(to: spread.at(CGPoint(x: seg.x2 - dx, y: seg.y2 - dy)))
                    ctx.stroke(stick, with: .color(Color(hex: "A3876A")), style: StrokeStyle(lineWidth: unit * 0.15, lineCap: .round))
                    ctx.stroke(stick, with: .color(Color(hex: "D9B48A")), style: StrokeStyle(lineWidth: unit * 0.11, lineCap: .round))
                }
            }
        }
        .allowsHitTesting(false)
    }

    /// A fish that is ready gets scales, an eye and bubbles.
    private func draw(_ body: [CGPoint], _ ctx: GraphicsContext, _ spread: StickSpread, _ clock: Double) {
        let unit = spread.unit, eye = spread.at(CGPoint(x: (body[0].x + body[2].x) / 2 + 0.25, y: body[0].y - 0.12))
        func circle(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)) }
        ctx.fill(spread.path(body), with: .color(Color(hex: "FF9F45")))
        ctx.fill(circle(eye.x, eye.y, unit * 0.13), with: .color(.white))
        ctx.fill(circle(eye.x + unit * 0.03, eye.y, unit * 0.07), with: .color(Color(hex: "17332C")))
        for i in 0...3 {
            let up = CGFloat((clock * 0.5 + Double(i) * 0.27).truncatingRemainder(dividingBy: 1)), step = CGFloat(i)
            let at = spread.at(CGPoint(x: body[0].x + 0.2 + 0.1 * step, y: body[0].y - up * 1.2))
            ctx.stroke(circle(at.x, at.y, unit * (0.05 + 0.02 * step)), with: .color(.white.opacity(0.7 * Double(1 - up))), lineWidth: 2)
        }
    }

    private func wood(_ i: Int, _ size: CGSize, _ spread: StickSpread) -> some View {
        let place = task.at[i], gone = place == StickTask.away, seg = spread.shape[gone ? task.first[i] : place], lifted = task.held == i
        // A stick has no front, so it never turns more than a quarter.
        let angle = Double(atan2(seg.y2 - seg.y1, seg.x2 - seg.x1)) * 180 / .pi
        let rest = gone ? CGPoint(x: size.width / 2, y: -spread.unit) : spread.at(seg.middle)
        return TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
            StickWood(color: Self.colors[i % Self.colors.count], unit: spread.unit, high: lifted, lit: help.stick == i).rotationEffect(.degrees(angle + (s.solved ? sin(moment(time.date) * 5 + Double(i)) * 3 : 0)))
        }
        .background(Capsule().fill(.black.opacity(0.33)).frame(width: spread.unit * 0.96, height: spread.unit * 0.15).rotationEffect(.degrees(angle)).offset(y: spread.unit * (lifted ? 0.13 : 0.03)))
        .position(lifted ? finger ?? rest : rest)
        .zIndex(lifted ? 1 : 0)
        .allowsHitTesting(false)
    }
}
