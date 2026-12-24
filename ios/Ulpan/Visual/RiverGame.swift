import SwiftUI

enum RiverKind: String, CaseIterable {
    case farmer, shepherd, wolf, sheep, goat, cabbage, fox, hen, corn, rabbit, carrot, dog, cat, mouse, cheese, man, boy, girl, grandpa, carton

    var name: String {
        switch self {
        case .farmer: "איכר"
        case .shepherd: "רועה"
        case .wolf: "זאב"
        case .sheep: "כבשה"
        case .goat: "עז"
        case .cabbage: "כרוב"
        case .fox: "שועל"
        case .hen: "תרנגולת"
        case .corn: "תירס"
        case .rabbit: "ארנבון"
        case .carrot: "גזר"
        case .dog: "כלב"
        case .cat: "חתול"
        case .mouse: "עכבר"
        case .cheese: "גבינה"
        case .man: "איש"
        case .boy: "ילד"
        case .girl: "ילדה"
        case .grandpa: "סבא"
        case .carton: "ארגז"
        }
    }

    var picture: String {
        switch self {
        case .shepherd: "farmer"
        case .fox: "face_fox"
        case .man: "dad"
        case .boy: "kid_boy"
        case .girl: "kid_girl"
        default: rawValue
        }
    }
}

/// What makes a crossing hard.
enum RiverRule: String, CaseIterable {
    /// Only the farmer rows, and some passengers eat others when the farmer is away.
    case eaten
    /// The boat carries only so much.
    case weight
    /// Wolves may never outnumber the shepherds that are with them.
    case wolves
    /// A bridge at night. Two may cross with the lantern, at the pace of the slower one, until it goes out.
    case lantern

    var question: String {
        switch self {
        case .eaten: "מעבירים את כולם ואף אחד לא נאכל!"
        case .weight: "מעבירים את כולם והסירה לא שוקעת!"
        case .wolves: "מעבירים את כולם בלי רוב לזאבים!"
        case .lantern: "מעבירים את כולם לפני שיגמר הזמן!"
        }
    }

    var miss: String {
        switch self {
        case .eaten: "אי אפשר להשאיר אותם לבד!"
        case .weight: "כבד מדי!"
        case .wolves: "יש כאן רוב לזאבים!"
        case .lantern: "נגמר הזמן!"
        }
    }
}

/// `value` is a weight or a time.
struct RiverPassenger: Hashable {
    let kind: RiverKind, value: Int

    init(_ kind: RiverKind, _ value: Int = 0) {
        self.kind = kind
        self.value = value
    }
}

/// A crossing that is known to have a way over. Equal passengers stand next to each other. Keep everything here in sync with Compose.
struct RiverCrossing {
    /// Where everyone stands.
    static let near = 0, island = 1, far = 2
    static let never = Int.max

    let rule: RiverRule, who: [RiverPassenger], seats: Int, places: [Int]
    /// Who eats whom, as places in `who`.
    let eats: [(Int, Int)]
    /// The most that the boat carries, or how many minutes the lantern shines: exactly as many as are needed.
    private(set) var limit: Int
    /// The fewest crossings, or minutes, to bring everyone over from any place.
    private var table = [Int]()
    /// Every group that may cross together, as a set of bits, and what it costs.
    private var crews = [(bits: Int, cost: Int)]()

    init(_ rule: RiverRule, _ who: [RiverPassenger], seats: Int, limit: Int = 0, island: Bool = false, eats: [(RiverKind, RiverKind)] = []) {
        self.rule = rule
        self.who = who
        self.seats = seats
        self.limit = limit
        places = island ? [Self.near, Self.island, Self.far] : [Self.near, Self.far]
        self.eats = eats.map { pair in (who.firstIndex { $0.kind == pair.0 }!, who.firstIndex { $0.kind == pair.1 }!) }
        for bits in 1..<(1 << who.count) where bits.nonzeroBitCount <= seats {
            let crew = members(bits)
            if fits(crew) { crews.append((bits, cost(crew))) }
        }
        table = distances()
        if rule == .lantern { self.limit = best }
    }

    var hasIsland: Bool { places.count == 3 }
    var best: Int { left([Int](repeating: Self.near, count: who.count), Self.near) }
    var solvable: Bool { best != Self.never }

    private func members(_ bits: Int) -> [Int] { who.indices.filter { bits >> $0 & 1 == 1 } }

    private func fits(_ crew: [Int]) -> Bool {
        switch rule {
        case .eaten: crew.contains(0)
        case .weight: crew.contains { who[$0].kind != .carton } && crew.reduce(0) { $0 + who[$1].value } <= limit
        case .wolves: !many(crew)
        case .lantern: true
        }
    }

    func mayCross(_ crew: [Int]) -> Bool { !crew.isEmpty && crew.count <= seats && fits(crew) }
    func cost(_ crew: [Int]) -> Int { rule == .lantern ? crew.map { who[$0].value }.max() ?? 0 : 1 }

    private func many(_ group: [Int]) -> Bool {
        let shepherds = group.filter { who[$0].kind == .shepherd }.count
        return shepherds > 0 && group.count > shepherds * 2
    }

    /// Those who are in trouble while the boat is at `boat`: the one who eats, and the one who is eaten.
    func trouble(_ at: [Int], _ boat: Int) -> (Int, Int)? {
        switch rule {
        case .eaten: return eats.first { at[$0.0] == at[$0.1] && at[$0.0] != boat }
        case .wolves:
            for place in places {
                let group = who.indices.filter { at[$0] == place }
                if many(group) { return (group[group.count - 1], group[0]) }
            }
            return nil
        default: return nil
        }
    }

    /// A number for the places of everyone. Equal passengers can change places.
    private func code(_ at: [Int], _ boat: Int) -> Int {
        var sorted = at, from = 0
        for i in 1...who.count where i == who.count || who[i] != who[from] {
            if i - from > 1 { sorted[from..<i].sort() }
            from = i
        }
        return sorted.reduce(boat) { $0 * 3 + $1 }
    }

    /// Every crossing can be made back, so the way is counted from the end.
    private func distances() -> [Int] {
        var found = [Int](repeating: Self.never, count: who.reduce(3) { size, _ in size * 3 })
        let end = [Int](repeating: Self.far, count: who.count)
        var queue = [[(at: end, boat: Self.far)]], cost = 0
        found[code(end, Self.far)] = 0
        while cost < queue.count {
            var next = 0
            while next < queue[cost].count {
                let (at, boat) = queue[cost][next]
                next += 1
                if found[code(at, boat)] < cost { continue }
                forEachCrossing(at, boat) { crew, to, after in
                    let sum = cost + crew.cost, place = code(after, to)
                    if sum < found[place] {
                        found[place] = sum
                        while queue.count <= sum { queue.append([]) }
                        queue[sum].append((after, to))
                    }
                }
            }
            cost += 1
        }
        return found
    }

    private func forEachCrossing(_ at: [Int], _ boat: Int, _ use: ((bits: Int, cost: Int), Int, [Int]) -> Void) {
        let here = at.indices.reduce(0) { at[$1] == boat ? $0 | 1 << $1 : $0 }
        for crew in crews where crew.bits & here == crew.bits {
            for to in places where to != boat {
                let after = at.indices.map { crew.bits >> $0 & 1 == 1 ? to : at[$0] }
                if trouble(after, to) == nil { use(crew, to, after) }
            }
        }
    }

    func left(_ at: [Int], _ boat: Int) -> Int { table[code(at, boat)] }

    /// The group that should cross now, and where to.
    func next(_ at: [Int], _ boat: Int) -> (crew: [Int], to: Int)? {
        var best: (crew: [Int], to: Int)?, least = Self.never
        forEachCrossing(at, boat) { crew, to, after in
            let rest = left(after, to)
            if rest != Self.never, rest + crew.cost < least {
                least = rest + crew.cost
                best = (members(crew.bits), to)
            }
        }
        return best
    }
}

/// Everyone has to cross. A crossing that goes wrong is shown, and then it is as if it was not made.
struct RiverTrip {
    static let done = "כולם עברו!"

    let crossing: RiverCrossing
    private var steps: [(at: [Int], boat: Int, used: Int)]
    /// Those who are in the boat before it leaves. The farmer never leaves it.
    private(set) var aboard: [Int]
    /// The one who eats and the one who is eaten, after a crossing that went wrong.
    private(set) var trouble: (Int, Int)?

    init(_ crossing: RiverCrossing) {
        self.crossing = crossing
        steps = [([Int](repeating: RiverCrossing.near, count: crossing.who.count), RiverCrossing.near, 0)]
        aboard = crossing.rule == .eaten ? [0] : []
    }

    var crew: [Int] { crossing.rule == .eaten ? [0] : [] }
    var at: [Int] { steps[steps.count - 1].at }
    var boat: Int { steps[steps.count - 1].boat }
    var used: Int { steps[steps.count - 1].used }
    var made: Int { steps.count - 1 }
    var load: Int { aboard.reduce(0) { $0 + crossing.who[$1].value } }
    /// Whether someone in the boat can row it.
    var rowed: Bool { aboard.contains { crossing.who[$0].kind != .carton } }
    var over: Bool { at.allSatisfy { $0 == RiverCrossing.far } }

    var source: String {
        switch crossing.rule {
        case .eaten: "רק האיכר משיט. מי שנשאר לבד עם הטרף שלו, אוכל אותו"
        case .weight: "הסירה נושאת עד \(crossing.limit) ק״ג, ומישהו צריך להשיט אותה"
        case .wolves: "בכל מקום שיש בו רועים, אסור שיהיו יותר זאבים מרועים"
        case .lantern: "חוצים עד שניים יחד, עם הפנס, בקצב של האיטי"
        }
    }

    /// Goes in or out of the boat. When it is full, the one who came first gives up the place.
    @discardableResult mutating func board(_ i: Int) -> Bool {
        guard at[i] == boat, !crew.contains(i) else { return false }
        if let seat = aboard.firstIndex(of: i) { aboard.remove(at: seat) } else {
            if aboard.count >= crossing.seats, let first = aboard.firstIndex(where: { !crew.contains($0) }) { aboard.remove(at: first) }
            aboard.append(i)
        }
        return true
    }

    mutating func sail(_ to: Int) -> Bool? {
        guard to != boat, rowed else { return nil }
        let after = at.indices.map { aboard.contains($0) ? to : at[$0] }, time = used + crossing.cost(aboard)
        trouble = crossing.trouble(after, to)
        if trouble != nil || !crossing.mayCross(aboard) || crossing.rule == .lantern && time > crossing.limit {
            if crossing.rule == .lantern { restart() }
            return false
        }
        steps.append((after, to, time))
        aboard = crew
        return over ? true : nil
    }

    mutating func undo() {
        if steps.count > 1 { steps.removeLast() }
        aboard = crew
    }

    mutating func restart() {
        steps = [steps[0]]
        aboard = crew
    }

    /// The next step, or nil when the lantern will go out before everyone is over.
    var next: (crew: [Int], to: Int)? {
        let left = crossing.left(at, boat)
        guard left != RiverCrossing.never, crossing.rule != .lantern || used + left <= crossing.limit else { return nil }
        return crossing.next(at, boat)
    }
}

enum RiverDeal {
    typealias Meal = [(RiverKind, RiverKind)]

    static let threes: [Meal] = [
        [(.wolf, .sheep), (.sheep, .cabbage)], [(.fox, .hen), (.hen, .corn)],
        [(.cat, .mouse), (.mouse, .cheese)], [(.fox, .rabbit), (.rabbit, .carrot)],
    ]
    static let fours: [Meal] = [
        [(.dog, .cat), (.cat, .mouse), (.mouse, .cheese)],
        [(.wolf, .sheep), (.wolf, .goat), (.sheep, .cabbage), (.goat, .cabbage)],
        [(.fox, .hen), (.fox, .rabbit), (.hen, .corn), (.rabbit, .carrot)],
    ]
    /// One who eats all the others. With a single place in the boat, only an island helps.
    static let islands: [Meal] = [
        [(.goat, .cabbage), (.goat, .carrot), (.goat, .corn)],
        [(.mouse, .cheese), (.mouse, .corn), (.mouse, .carrot)],
    ]

    static func meal(_ eats: Meal, seats: Int, island: Bool = false) -> RiverCrossing {
        let others = Set(eats.flatMap { [$0.0, $0.1] }).shuffled().map { RiverPassenger($0) }
        return RiverCrossing(.eaten, [RiverPassenger(.farmer)] + others, seats: seats, island: island, eats: eats)
    }

    static func wolves(_ each: Int, seats: Int, island: Bool = false) -> RiverCrossing {
        let shepherds = [RiverPassenger](repeating: RiverPassenger(.shepherd), count: each), wolves = [RiverPassenger](repeating: RiverPassenger(.wolf), count: each)
        return RiverCrossing(.wolves, shepherds + wolves, seats: seats, island: island)
    }

    static func lantern(_ minutes: [Int]) -> RiverCrossing {
        let kinds: [RiverKind] = [.boy, .girl, .man, .grandpa]
        return RiverCrossing(.lantern, zip(kinds, minutes).map { RiverPassenger($0, $1) }, seats: 2)
    }

    /// Weights are drawn until the way is neither too short nor too long.
    private static func weights(_ way: ClosedRange<Int>, _ draw: () -> RiverCrossing) -> RiverCrossing {
        while true {
            let crossing = draw()
            if way.contains(crossing.best) { return crossing }
        }
    }

    static func deal(level: Level) -> [RiverTrip] {
        func ten(_ from: Int, _ to: Int) -> Int { Int.random(in: from...to) * 10 }
        func people(_ from: Int) -> [RiverPassenger] { [RiverPassenger(.man, ten(from, 9)), RiverPassenger(.boy, ten(3, 5)), RiverPassenger(.girl, ten(3, 5))] }
        func night() -> RiverCrossing {
            let slow = Int.random(in: 5...7)
            return lantern([1, Int.random(in: 2...3), slow, slow + Int.random(in: 2...5)])
        }
        let crossings: [RiverCrossing]
        switch level {
        case .teen:
            crossings = [wolves(3, seats: 2), night(), Bool.random() ? wolves(4, seats: 3) : wolves(3, seats: 2, island: true), night()]
        case .big:
            let goods = weights(7...11) {
                let boxes = (0..<Int.random(in: 1...2)).map { _ in RiverPassenger(.carton, ten(2, 6)) }.sorted { $0.value < $1.value }
                return RiverCrossing(.weight, people(6) + boxes, seats: 3, limit: [90, 100, 110].randomElement()!)
            }
            crossings = [meal(fours.randomElement()!, seats: 3), goods, meal(islands.randomElement()!, seats: 2, island: true)]
        default:
            let meals = threes.shuffled(), family = weights(5...5) { RiverCrossing(.weight, people(7), seats: 2, limit: 100) }
            crossings = [meal(meals[0], seats: 3), family, meal(meals[1], seats: 2)]
        }
        return crossings.map(RiverTrip.init)
    }
}

struct RiverGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [RiverTrip]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { RiverBoard(s: s, trip: rounds[s.stage], total: rounds.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "RIVER_CROSSING:\(s.level.rawValue)", signature: { $0.map { "\($0.crossing.rule)\($0.crossing.who.map { "\($0.kind)\($0.value)" })" }.joined(separator: ";") }) {
                    RiverDeal.deal(level: s.level)
                }
            }
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

/// Where everything stands: the far bank is above, and the near one below.
private struct RiverScene {
    let crossing: RiverCrossing, wide: CGFloat, tall: CGFloat

    private var count: Int { crossing.who.count }
    private var columns: Int { wide / CGFloat(count) >= 62 ? count : (count + 1) / 2 }
    private var rows: Int { (count + columns - 1) / columns }
    var bank: CGFloat { tall * 0.25 }
    var seat: CGFloat { max(1, min(62, tall * 0.13)) }

    func size(_ place: Int) -> CGSize { place == RiverCrossing.island ? CGSize(width: wide * 0.46, height: tall * 0.24) : CGSize(width: wide, height: bank) }

    func middle(_ place: Int) -> CGPoint {
        switch place {
        case RiverCrossing.near: CGPoint(x: wide / 2, y: tall - bank / 2)
        case RiverCrossing.far: CGPoint(x: wide / 2, y: bank / 2)
        default: CGPoint(x: wide * 0.26, y: tall / 2)
        }
    }

    private func cell(_ place: Int) -> CGFloat { min(size(place).width * (place == RiverCrossing.island ? 0.8 : 0.98) / CGFloat(columns), 104) }
    func side(_ place: Int) -> CGFloat { max(1, min(cell(place), size(place).height * 0.94 / CGFloat(rows), 88)) }

    /// Everyone has a place of their own on every bank, from the right.
    func spot(_ i: Int, _ place: Int) -> CGPoint {
        let row = i / columns, inRow = min(columns, count - row * columns), middle = middle(place)
        let x = CGFloat(inRow - 1) / 2 - CGFloat(i % columns), y = CGFloat(row) - CGFloat(rows - 1) / 2
        return CGPoint(x: middle.x + cell(place) * x, y: middle.y + side(place) * y)
    }

    func boat(_ place: Int) -> CGPoint {
        let x = crossing.hasIsland ? wide * 0.74 : wide / 2
        switch place {
        case RiverCrossing.near: return CGPoint(x: x, y: tall - bank - seat * 0.75)
        case RiverCrossing.far: return CGPoint(x: x, y: bank + seat * (crossing.rule == .lantern ? 0.75 : 1.05))
        default: return CGPoint(x: x, y: tall / 2)
        }
    }

    func seated(_ i: Int, _ dock: Int) -> CGPoint {
        let boat = boat(dock)
        return CGPoint(x: boat.x + seat * (CGFloat(i) - CGFloat(crossing.seats - 1) / 2), y: boat.y - (crossing.rule == .lantern ? 0 : seat * 0.42))
    }
}

/// The river flows to the left between its banks, by day or by night.
private struct RiverWater: View {
    let scene: RiverScene
    private var night: Bool { scene.crossing.rule == .lantern }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            Canvas { ctx, size in
                let bank = scene.bank, clock = CGFloat(moment(time.date))
                ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: night ? "1D3A66" : "58B7DF")))
                for row in 0..<7 {
                    let y = bank + (size.height - bank * 2) * (CGFloat(row) + 0.7) / 7, flow = (clock * 0.12 + CGFloat(row) * 0.37).truncatingRemainder(dividingBy: 1)
                    for i in -1...6 {
                        let x = (CGFloat(i) + 1 - flow) * size.width / 6
                        var wave = Path()
                        wave.move(to: CGPoint(x: x, y: y + 5))
                        wave.addQuadCurve(to: CGPoint(x: x + 32, y: y + 5), control: CGPoint(x: x + 16, y: y - 5))
                        ctx.stroke(wave, with: .color(.white.opacity(night ? 0.14 : 0.4)), lineWidth: 2.5)
                    }
                }
                land(ctx, CGRect(x: 0, y: 0, width: size.width, height: bank), 8)
                land(ctx, CGRect(x: 0, y: size.height - bank, width: size.width, height: bank), -8)
                for i in 0...13 {
                    let x = size.width * CGFloat(i * 41 % 100) / 100, deep = bank * (0.12 + CGFloat(i % 5) * 0.17), y = i % 2 == 0 ? deep : size.height - deep
                    var grass = Path()
                    grass.move(to: CGPoint(x: x, y: y))
                    grass.addLine(to: CGPoint(x: x + 3, y: y - 9))
                    ctx.stroke(grass, with: .color(Color(hex: night ? "3E7050" : "6FAE52")), lineWidth: 3)
                }
                if scene.crossing.hasIsland {
                    let middle = scene.middle(RiverCrossing.island), area = scene.size(RiverCrossing.island)
                    let shore = CGRect(x: middle.x - area.width / 2, y: middle.y - area.height / 2, width: area.width, height: area.height)
                    ctx.fill(Path(ellipseIn: shore), with: .color(Color(hex: "E5C98F")))
                    ctx.fill(Path(ellipseIn: CGRect(x: shore.minX + 9, y: shore.minY + 5, width: max(1, shore.width - 18), height: max(1, shore.height - 16))), with: .color(Color(hex: "8CC66B")))
                }
                if night { bridge(ctx, size) }
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    private func land(_ ctx: GraphicsContext, _ rect: CGRect, _ edge: CGFloat) {
        ctx.fill(Path(rect.offsetBy(dx: 0, dy: edge)), with: .color(Color(hex: night ? "6E5A45" : "E5C98F")))
        ctx.fill(Path(rect), with: .color(Color(hex: night ? "2F5A3F" : "8CC66B")))
    }

    private func bridge(_ ctx: GraphicsContext, _ size: CGSize) {
        let half = scene.seat * 1.15, from = scene.bank - 6, to = size.height - scene.bank + 6
        for y in stride(from: from, to: to, by: 19) {
            ctx.fill(Path(roundedRect: CGRect(x: size.width / 2 - half, y: y, width: half * 2, height: 15), cornerRadius: 4), with: .color(Color(hex: "9A6B3F")))
        }
        for side in [-half, half] {
            ctx.fill(Path(CGRect(x: size.width / 2 + side - 3.5, y: from, width: 7, height: max(1, to - from))), with: .color(Color(hex: "6E4727")))
        }
    }
}

/// A wooden boat with as many places as may sail.
private struct RiverHull: View {
    let seats: Int, taken: Int, seat: CGFloat

    var body: some View {
        Canvas { ctx, size in
            let w = size.width, h = size.height
            var hull = Path()
            hull.move(to: .zero)
            hull.addQuadCurve(to: CGPoint(x: w, y: 0), control: CGPoint(x: w / 2, y: h * 0.4))
            hull.addQuadCurve(to: CGPoint(x: w * 0.76, y: h), control: CGPoint(x: w * 0.93, y: h))
            hull.addLine(to: CGPoint(x: w * 0.24, y: h))
            hull.addQuadCurve(to: .zero, control: CGPoint(x: w * 0.07, y: h))
            ctx.fill(hull, with: .color(Color(hex: "B4763F")))
            ctx.stroke(hull, with: .color(Color(hex: "7A4A24")), lineWidth: 4)
            for i in 1...2 {
                let y = h * (0.2 + CGFloat(i) * 0.24), x = w * (0.07 + CGFloat(i) * 0.04)
                var plank = Path()
                plank.move(to: CGPoint(x: x, y: y))
                plank.addLine(to: CGPoint(x: w - x, y: y))
                ctx.stroke(plank, with: .color(Color(hex: "8F5A2E")), lineWidth: 2.5)
            }
            // Empty places wait for passengers.
            for i in 0..<seats where i >= taken {
                let x = w / 2 + (CGFloat(i) - CGFloat(seats - 1) / 2) * seat
                ctx.fill(Path(ellipseIn: CGRect(x: x - 7, y: h * 0.42 - 7, width: 14, height: 14)), with: .color(.white.opacity(0.4)))
            }
        }
        .frame(width: seat * CGFloat(seats) + 44, height: seat * 0.62)
    }
}

private struct RiverBoard: View {
    @ObservedObject var s: GameSession
    @State var trip: RiverTrip
    let total: Int
    /// While they are on the way, they stay in the boat.
    @State private var riding = [Int]()
    @State private var trips = 0
    @State private var misses = 0
    @State private var bite: (Int, Int)?
    @State private var shake: CGFloat = 0

    private var crossing: RiverCrossing { trip.crossing }
    private var rule: RiverRule { crossing.rule }
    private var who: [RiverPassenger] { crossing.who }
    private var help: (crew: [Int], to: Int)? { s.hint && !s.solved ? trip.next : nil }
    private var lost: Bool { s.hint && !s.solved && trip.next == nil }

    var body: some View {
        VStack(spacing: 8) {
            rules
            GeometryReader { area in scene(RiverScene(crossing: crossing, wide: area.size.width, tall: area.size.height)) }.clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved { commands }
        }
        .onAppear { s.begin(total: total, question: rule.question, source: trip.source, hint: true) }
        .task(id: trips) {
            guard !riding.isEmpty else { return }
            do { try await Task.sleep(for: .seconds(1)) } catch { return }
            withAnimation(.easeInOut(duration: 0.35)) { riding = [] }
            if trip.over, !s.solved { s.answer(true, completionName: RiverTrip.done) }
        }
        .task(id: misses) {
            guard misses > 0 else { return }
            bite = trip.trouble
            do { try await Task.sleep(for: .seconds(1.6)) } catch { return }
            bite = nil
        }
    }

    private func go(_ to: Int) {
        guard !s.solved, riding.isEmpty else { return }
        guard trip.rowed else { return s.reader.preview("מי משיט?") }
        s.dismissHint()
        let crew = trip.aboard
        var after = trip
        if after.sail(to) == false {
            trip = after
            misses += 1
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
            s.answer(false, completionName: nil, missName: rule.miss)
        } else {
            riding = crew
            withAnimation(.easeInOut(duration: 1)) { trip = after }
            trips += 1
        }
    }

    private func tap(_ i: Int) {
        if !s.solved, riding.isEmpty {
            s.dismissHint()
            withAnimation(.easeInOut(duration: 0.35)) { _ = trip.board(i) }
        }
        s.reader.preview(who[i].kind.name)
    }

    // MARK: The board

    private func scene(_ scene: RiverScene) -> some View {
        let dock = s.solved ? RiverCrossing.far : trip.boat, boat = scene.boat(dock), crew = !riding.isEmpty ? riding : s.solved ? trip.crew : trip.aboard
        let heavy = rule == .weight ? CGFloat(trip.load) / CGFloat(max(1, crossing.limit)) : 0
        return ZStack {
            RiverWater(scene: scene)
            // The banks can also be tapped, to sail there.
            ForEach(crossing.places, id: \.self) { place in
                Color.clear.contentShape(Rectangle()).frame(width: scene.size(place).width, height: scene.size(place).height)
                    .onTapGesture { if place != trip.boat, trip.aboard.count > trip.crew.count { go(place) } }
                    .position(scene.middle(place)).accessibilityHidden(true)
            }
            if rule != .lantern {
                RiverBob(heavy: heavy) { RiverHull(seats: crossing.seats, taken: trip.aboard.count, seat: scene.seat) }.position(x: boat.x, y: boat.y + scene.seat * 0.31).allowsHitTesting(false).accessibilityHidden(true)
            }
            ForEach(who.indices, id: \.self) { i in
                let seat = crew.firstIndex(of: i), home = s.solved ? RiverCrossing.far : trip.at[i]
                rider(i, seat != nil, seat == nil ? scene.side(home) : scene.seat, heavy).position(seat.map { scene.seated($0, dock) } ?? scene.spot(i, home))
            }
            if rule == .lantern {
                let left = 1 - CGFloat(trip.used) / CGFloat(max(1, crossing.limit)), reach = min(scene.wide, scene.tall) * (0.4 + 0.35 * left)
                // The light goes with those who cross, and the rest is dark.
                RadialGradient(stops: [.init(color: Color(hex: "FFE08A").opacity(0.33), location: 0), .init(color: Color(hex: "FFE08A").opacity(0.13), location: 0.5), .init(color: Color(hex: "050A1E").opacity(0.3), location: 1)], center: .center, startRadius: 0, endRadius: reach)
                    .frame(width: scene.wide * 2, height: scene.tall * 2).position(boat).allowsHitTesting(false).accessibilityHidden(true)
                art("flashlight").frame(width: 40, height: 40).position(x: boat.x + scene.seat * 1.25 + 20, y: boat.y).allowsHitTesting(false).accessibilityHidden(true)
            }
        }
        .frame(width: scene.wide, height: scene.tall)
    }

    private func rider(_ i: Int, _ sits: Bool, _ side: CGFloat, _ heavy: CGFloat) -> some View {
        let passenger = who[i], eats = bite?.0 == i, eaten = bite?.1 == i, lit = help.map { $0.crew.contains(i) && !trip.aboard.contains(i) } ?? false
        let unit: String? = rule == .weight ? "\(passenger.value) ק״ג" : rule == .lantern ? "\(passenger.value) דק׳" : nil
        return Button { tap(i) } label: {
            RiverBob(heavy: heavy, still: !sits || rule == .lantern) {
                RiverQuarrel(eats: eats, eaten: eaten) { art(passenger.kind.picture).frame(width: side * 0.88, height: side * 0.88) }
                    .frame(width: side, height: side)
                    .background(Color(hex: "FFC23C").opacity(lit ? 0.8 : 0), in: Circle())
                    .overlay(alignment: .bottom) {
                        if let unit { label(unit, 13).lineLimit(1).fixedSize().padding(.horizontal, 5).background(Color(hex: "FFF6DC"), in: RoundedRectangle(cornerRadius: 8)) }
                    }
                    .overlay(alignment: .top) {
                        if eats { label("ביס!", 17).lineLimit(1).fixedSize().padding(.horizontal, 8).padding(.vertical, 2).background(.white, in: RoundedRectangle(cornerRadius: 12)) }
                    }
            }
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(passenger.kind.name) }))
        .accessibilityLabel([passenger.kind.name, unit].compactMap { $0 }.joined(separator: ", ")).accessibilityIdentifier("rider-\(i)")
    }

    // MARK: Rules and buttons

    /// What is not allowed, in pictures, and how many crossings were made.
    private var rules: some View {
        let groups: [[RiverKind]] = rule == .eaten ? crossing.eats.map { [who[$0.0].kind, who[$0.1].kind] } : rule == .wolves ? [[.shepherd, .wolf, .wolf]] : []
        return HStack(spacing: 6) {
            if rule == .lantern { chip { label("הפנס ידלוק עוד \(crossing.limit - trip.used) דקות", 18).lineLimit(1) } } else {
                chip {
                    label("\(trip.made) מתוך \(crossing.best)", 15).lineLimit(1)
                    art("boat").frame(width: 20, height: 20)
                }
            }
            ForEach(groups.indices, id: \.self) { g in
                chip {
                    ForEach(groups[g].indices, id: \.self) { i in
                        if i == 1 { label("✕", 14, Color(hex: "D23B3B")) }
                        art(groups[g][i].picture).frame(width: 22, height: 22)
                    }
                }
            }
            if rule == .weight { chip { label("בסירה \(trip.load) מתוך \(crossing.limit) ק״ג", 18, trip.load > crossing.limit ? Color(hex: "D23B3B") : .ink).lineLimit(1) } }
        }
        .frame(height: 40)
    }

    private func chip<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        HStack(spacing: 1, content: content).padding(.horizontal, 5).frame(height: 38).background(Color(hex: "FFE3DC"), in: RoundedRectangle(cornerRadius: 12))
    }

    private var commands: some View {
        let targets = crossing.places.filter { $0 != trip.boat }
        return HStack(spacing: 8) {
            // Far is up, so its button shows an arrow up.
            ForEach(targets, id: \.self) { to in
                let name = rule == .lantern ? "קדימה!" : !crossing.hasIsland ? "שוט!" : to == RiverCrossing.island ? "לאי!" : "לגדה!"
                let ready = help.map { $0.to == to && Set($0.crew) == Set(trip.aboard) } ?? false
                command(name, to > trip.boat ? "▲" : "▼", ready ? "FFC23C" : "9FDCC0", trip.rowed, "sail-\(to)") { go(to) }.modifier(Shake(amount: shake))
            }
            command(PuzzleCommand.back, "", "E6E0F5", trip.made > 0, "undo") { trip.undo() }
            command(PuzzleCommand.restart, "", lost ? "FFC23C" : "E6E0F5", trip.made > 0, "restart") { trip.restart() }
        }
        .frame(height: 60)
    }

    private func command(_ name: String, _ sign: String, _ color: String, _ ready: Bool, _ id: String, act: @escaping () -> Void) -> some View {
        PuzzleCommand(s: s, name: name, sign: sign, color: color, ready: ready, id: id) {
            guard riding.isEmpty else { return }
            withAnimation(.easeInOut(duration: 0.35)) { act() }
        }
    }
}

/// A large button under a puzzle. A `sign` shows which way it goes, and makes the button the main one.
struct PuzzleCommand: View {
    static let back = "צעד אחורה", restart = "מהתחלה"

    @ObservedObject var s: GameSession
    let name: String
    var sign = "", color = "E6E0F5"
    let ready: Bool, id: String, act: () -> Void

    var body: some View {
        Button(action: act) {
            HStack(spacing: 6) {
                if !sign.isEmpty { label(sign, 18).lineLimit(1) }
                label(name, sign.isEmpty ? 15 : 22).lineLimit(2)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity).background(Color(hex: color), in: RoundedRectangle(cornerRadius: 18)).opacity(ready ? 1 : 0.5)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).accessibilityLabel(name).accessibilityIdentifier(id)
    }
}

/// Moves with the water, and lies deeper when it is heavy.
private struct RiverBob<Content: View>: View {
    let heavy: CGFloat
    var still = false
    @ViewBuilder let content: () -> Content

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30, paused: still)) { time in
            content().offset(y: still ? 0 : CGFloat(sin(moment(time.date) * 1.8)) * 2.5 + heavy * 9)
        }
    }
}

/// The one who eats goes to and fro, and the one who is eaten trembles.
private struct RiverQuarrel<Content: View>: View {
    let eats: Bool, eaten: Bool
    @ViewBuilder let content: () -> Content

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30, paused: !eats && !eaten)) { time in
            let clock = moment(time.date)
            content().offset(x: eats ? CGFloat(sin(clock * 18)) * 7 : 0).rotationEffect(.degrees(eaten ? sin(clock * 24) * 12 : 0))
        }
    }
}
