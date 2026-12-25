import SwiftUI

/// The blessings before the lighting in their order, known by their last words. The last is said on the first night only. Keep in sync with Compose.
enum HanukkahBlessing: String, CaseIterable {
    case light = "להדליק נר", miracles = "שעשה ניסים", time = "שהחיינו"

    var place: Int { Self.allCases.firstIndex(of: self)! }
}

/// The night's candles are put in, in any order, in the cups of one side. The shamash is taken, and it lights them from the new one on, which is
/// the innermost: או״ח תרע״ו ה׳ puts them in on the right and lights to the right, and the לבוש and the ט״ז there put them in on the left and light to the left.
/// The player chooses by the side. Without `ordered` a candle goes to its place by itself.
struct HanukkahLighting {
    static let nights = ["לילה ראשון", "לילה שני", "לילה שלישי", "לילה רביעי", "לילה חמישי", "לילה שישי", "לילה שביעי", "לילה שמיני"]
    static let question = "מדליקים נרות!", tooMany = "יותר מדיי", missing = "חסר נר", fromSide = "מתחילים מהצד", fromNew = "מתחילים מהנר החדש", withShamash = "מדליקים עם השמש"
    static let shamash = "שמש", candle = "נר", done = "חנוכה שמח!", whichWords = "איזו ברכה עכשיו?", firstNight = "רק בלילה הראשון"

    let night: Int
    var ordered = true, bless = false
    /// The cups that have a candle and the ones that burn, where 0 is the rightmost cup.
    private(set) var cups = [Int](), burning = [Int]()
    private(set) var said = 0
    private(set) var held = false
    private(set) var miss: String?

    init(night: Int, ordered: Bool = true, bless: Bool = false) {
        self.night = night
        self.ordered = ordered
        self.bless = bless
    }

    var name: String { Self.nights[night - 1] }
    var placed: Int { cups.count }
    var lit: Int { burning.count }
    /// The two customs, each as the order of lighting. On the eighth night both have the same cups.
    private var customs: [[Int]] { [Array((0..<night).reversed()), Array(8 - night..<8)] }
    /// What the player did fits these.
    private var open: [[Int]] { customs.filter { Set(cups).isSubset(of: $0) && Array($0.prefix(lit)) == burning } }
    /// All the cups of the night, for the side that the player chose.
    var row: [Int] { open.first ?? customs[0] }
    var blessing: Bool { held && bless && said < (night == 1 ? 3 : 2) }
    /// The place that a hint shows.
    var next: Int? { !held && placed < night ? row.reversed().first { !cups.contains($0) } : held && !blessing && lit < night ? row[lit] : nil }

    private mutating func wrong(_ why: String) -> Bool {
        miss = why
        return false
    }

    /// Puts a candle in a cup, where 0 is the rightmost.
    mutating func place(_ at: Int) -> Bool? {
        guard !held, !(ordered && cups.contains(at)) else { return nil }
        if placed == night { return wrong(Self.tooMany) }
        if ordered, !customs.contains(where: { Set(cups + [at]).isSubset(of: $0) }) { return wrong(Self.fromSide) }
        cups.append(ordered ? at : placed)
        return nil
    }

    mutating func take() -> Bool? {
        guard !held else { return nil }
        if placed < night { return wrong(Self.missing) }
        held = true
        return nil
    }

    mutating func say(_ words: HanukkahBlessing) -> Bool? {
        guard blessing, words.place >= said else { return nil }
        if words == .time, night > 1 { return wrong(Self.firstNight) }
        if words.place != said { return wrong(HanukkahBlessing.allCases[said].rawValue) }
        said += 1
        return nil
    }

    /// Lights the candle in a cup, from the newest one on.
    mutating func light(_ at: Int) -> Bool? {
        guard !blessing, cups.contains(at), !burning.contains(at) else { return nil }
        guard held else { return placed < night ? nil : wrong(Self.withShamash) }
        if ordered, !open.contains(where: { $0[lit] == at }) { return wrong(Self.fromNew) }
        burning.append(at)
        return lit == night ? true : nil
    }
}

/// A hanukkiah whose arms are pulled up and down until its eight cups are in one line, and the shamash is above them.
struct HanukkahForge {
    static let question = "תקנו את החנוכייה", done = "שמונה בשורה אחת!"
    static let top = 5, line = 2

    /// The heights of the nine cups from the left, with the shamash in the middle.
    private(set) var heights: [Int]

    /// Bends `off` of the eight arms. When almost all are bent, the shamash hides in the row too.
    init(off: Int) {
        let bent = [0, 1, 2, 3, 5, 6, 7, 8].shuffled().prefix(off)
        heights = (0..<9).map { slot in
            if slot == 4 { return off > 4 ? Self.line : Self.line + 2 }
            return bent.contains(slot) ? [0, 1, 3, 4].randomElement()! : Self.line
        }
    }

    var arms: [Int] { heights.enumerated().filter { $0.offset != 4 }.map(\.element) }
    /// The height that most of the arms have.
    var common: Int { (0...Self.top).max { a, b in arms.filter { $0 == a }.count < arms.filter { $0 == b }.count }! }

    mutating func move(_ slot: Int, to height: Int) { heights[slot] = min(Self.top, max(0, height)) }

    /// Looks at the row when the finger is lifted.
    func rest() -> Bool? { Set(arms).count == 1 && heights[4] > arms[0] ? true : nil }
}

/// A height beside the door in טפחים: above ten, over three, and under three.
enum HanukkahHeight: CaseIterable {
    case high, low, floor

    var name: String { self == .high ? "מעל עשרה טפחים" : self == .low ? "בין שלושה לעשרה טפחים" : "למטה משלושה טפחים" }

    var part: CGFloat { self == .high ? 0.45 : self == .low ? 0.36 : 0.19 }
}

/// A place beside the door, as whoever comes in sees it.
struct HanukkahSpot: Hashable {
    let right: Bool
    let height: HanukkahHeight
}

/// The door of a house to the street. The hanukkiah goes opposite the mezuzah, over three טפחים and under ten.
struct HanukkahDoor {
    static let question = "איפה מדליקים?", done = "כל הרחוב רואה!", opposite = "מול המזוזה", higher = "גבוה יותר", lower = "נמוך יותר"
    static let goal = HanukkahSpot(right: false, height: .low)

    func reason(_ spot: HanukkahSpot) -> String { spot.right ? Self.opposite : spot.height == .floor ? Self.higher : Self.lower }
}

enum HanukkahFlame: String, CaseIterable {
    case hanukkiah = "חנוכייה", shabbat = "נרות שבת", kiddush = "קידוש", havdalah = "הבדלה"

    var picture: String {
        switch self {
        case .hanukkiah: "hanukkiah"
        case .shabbat: "candles_lit"
        case .kiddush: "kiddush_cup"
        case .havdalah: "havdalah_candle_lit"
        }
    }
}

/// An evening when Hanukkah meets Shabbat, with what is done in its order.
enum HanukkahEvening: String, CaseIterable {
    case friday = "ערב שבת", synagogue = "מוצאי שבת בבית הכנסת", home = "מוצאי שבת בבית: מנהג ספרד"

    var order: [HanukkahFlame] {
        switch self {
        case .friday: [.hanukkiah, .shabbat, .kiddush]
        case .synagogue: [.hanukkiah, .havdalah]
        case .home: [.havdalah, .hanukkiah]
        }
    }

    var source: String {
        switch self {
        case .friday: "בנרות השבת מקבלים את השבת, ואחר כך לא מדליקים"
        case .synagogue: "בבית הכנסת מפרסמים את הנס קודם"
        case .home: "תדיר קודם. באשכנז יש שני מנהגים"
        }
    }
}

/// Hanukkah and Shabbat on one table. The match goes from one thing to the next in their order.
struct HanukkahMeeting {
    static let question = "מה עושים קודם?", match = "גפרור"

    let evening: HanukkahEvening
    let things: [HanukkahFlame]
    private(set) var done = 0

    init(_ evening: HanukkahEvening) {
        self.evening = evening
        things = Bool.random() ? evening.order.reversed() : Array(evening.order.dropFirst()) + [evening.order[0]]
    }

    mutating func act(_ thing: HanukkahFlame) -> Bool? {
        guard let at = evening.order.firstIndex(of: thing), at >= done else { return nil }
        guard at == done else { return false }
        done += 1
        return done == evening.order.count ? true : nil
    }
}

/// Olive oil for the cups of tonight. It has to burn half an hour after the stars come out, and before Shabbat the lighting is an hour before them.
struct HanukkahOil {
    static let question = "כמה שמן צריך?", done = "יש מספיק שמן!", spilled = "לא נשאר שמן", olive = "שמן זית", friday = "ערב שבת", weekday = "יום חול"
    static let most: CGFloat = 2.3, speed: CGFloat = 0.42

    let eve: Bool
    /// The hours of oil in every cup, and what is still in the jug.
    private(set) var levels: [CGFloat]
    private(set) var jug: CGFloat

    init(eve: Bool, cups: Int) {
        self.eve = eve
        levels = Array(repeating: 0, count: cups)
        jug = CGFloat(cups) * (eve ? 1.5 : 0.5) + (eve ? 0.8 : 0.4)
    }

    /// The hours that the oil must burn.
    var need: CGFloat { eve ? 1.5 : 0.5 }
    /// The jug has a little more than all the cups need.
    var full: CGFloat { CGFloat(levels.count) * need + (eve ? 0.8 : 0.4) }

    mutating func pour(_ cup: Int, _ hours: CGFloat) -> Bool? {
        guard levels.contains(where: { $0 < need }) else { return nil }
        let some = min(hours, jug, Self.most - levels[cup])
        levels[cup] += some
        jug -= some
        if levels.allSatisfy({ $0 >= need }) { return true }
        if levels.reduce(0, { $0 + max(0, need - $1) }) <= jug + 0.001 { return nil }
        // The rest cannot be filled any more, so the jug starts again.
        self = HanukkahOil(eve: eve, cups: levels.count)
        return false
    }
}

enum HanukkahTask {
    case light(HanukkahLighting), forge(HanukkahForge), door(HanukkahDoor), meeting(HanukkahMeeting), oil(HanukkahOil)

    var key: String {
        switch self {
        case .light(let round): "\(round.night)"
        case .forge(let round): "\(round.heights)"
        case .door: "door"
        case .meeting(let round): "\(round.evening)\(round.things)"
        case .oil(let round): "\(round.eve)\(round.levels.count)"
        }
    }

    static func deal(level: Level) -> [HanukkahTask] {
        func light(_ nights: ClosedRange<Int>, ordered: Bool = true, bless: Bool = false) -> HanukkahTask {
            .light(HanukkahLighting(night: Int.random(in: nights), ordered: ordered, bless: bless))
        }
        switch level {
        case .baby: return [light(1...2, ordered: false), light(3...4, ordered: false), light(5...8, ordered: false)]
        case .little: return [light(2...4), .forge(HanukkahForge(off: 3)), light(5...8)]
        case .big: return [.forge(HanukkahForge(off: 7)), light(1...1, bless: true), .door(HanukkahDoor()), light(4...8, bless: true)]
        case .teen:
            let oil = [HanukkahOil(eve: true, cups: Int.random(in: 2...3)), HanukkahOil(eve: false, cups: Int.random(in: 3...4))].shuffled()
            return [.meeting(HanukkahMeeting(.friday)), .oil(oil[0]), .meeting(HanukkahMeeting(Bool.random() ? .synagogue : .home)), .oil(oil[1])]
        }
    }
}

struct HanukkahGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [HanukkahTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "HANUKKIAH:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    HanukkahTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: HanukkahTask) -> some View {
        switch task {
        case .light(let round): HanukkahLightBoard(s: s, round: round, total: rounds.count)
        case .forge(let round): HanukkahForgeBoard(s: s, round: round, total: rounds.count)
        case .door(let round): HanukkahDoorBoard(s: s, round: round, total: rounds.count)
        case .meeting(let round): HanukkahMeetingBoard(s: s, round: round, total: rounds.count)
        case .oil(let round): HanukkahOilBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

private let waxes = ["E5432F", "2F78C8", "F7F3E6", "5E9F46"]

private struct HanukkahTitle: View {
    @ObservedObject var s: GameSession
    let title: String
    var number: Int?

    var body: some View {
        Button { s.reader.preview(title) } label: {
            HStack(spacing: 12) {
                if let number { label("\(number)", 24).frame(width: 38, height: 38).background(Color(hex: "FFD35A"), in: Circle()) }
                label(title, 21, .white).lineLimit(2).minimumScaleFactor(0.7)
            }
            .padding(.vertical, 5).padding(.horizontal, 12).frame(maxWidth: .infinity, minHeight: 40).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(title) })).accessibilityIdentifier("title")
    }
}

/// Where the parts of a hanukkiah are in a space: nine cups, one line, and the shamash above it. The slots go from the left.
private struct HanukkahShape {
    let area: CGSize

    var slot: CGFloat { max(1, min(area.width * 0.96 / 9, area.height * 0.115, 74)) }
    var top: CGFloat { area.height * 0.5 }
    var rise: CGFloat { slot * 0.8 }
    var tall: CGFloat { slot * 1.05 }
    var home: CGPoint { CGPoint(x: x(4), y: top - rise) }

    func x(_ index: Int) -> CGFloat { area.width / 2 + CGFloat(index - 4) * slot }

    /// The slot of a candle, when the first candle is the rightmost and the shamash is in the middle.
    static func slot(of candle: Int) -> Int { candle < 4 ? 8 - candle : 7 - candle }

    func flame(_ at: CGPoint, _ size: CGFloat, _ clock: Double, in ctx: inout GraphicsContext) {
        guard size > 0 else { return }
        let sway = CGFloat(sin(clock * 5 + Double(at.x))) * size * 0.06, middle = CGPoint(x: at.x, y: at.y - size * 0.5)
        ctx.fill(Path(ellipseIn: CGRect(x: middle.x - size * 1.5, y: middle.y - size * 1.5, width: size * 3, height: size * 3)),
                 with: .radialGradient(Gradient(colors: [Color(hex: "FFD36B").opacity(0.53), Color(hex: "FFD36B").opacity(0)]), center: middle, startRadius: 0, endRadius: size * 1.5))
        for (part, hex) in [(CGFloat(1), "FFA726"), (0.58, "FFF3B0")] {
            let h = size * part, tip = CGPoint(x: at.x + sway, y: at.y - h)
            ctx.fill(Path { path in
                path.move(to: tip)
                path.addQuadCurve(to: at, control: CGPoint(x: at.x + h * 0.42, y: at.y - h * 0.32))
                path.addQuadCurve(to: tip, control: CGPoint(x: at.x - h * 0.42, y: at.y - h * 0.32))
            }, with: .color(Color(hex: hex)))
        }
    }

    func wax(_ at: CGPoint, _ color: Color, in ctx: inout GraphicsContext) {
        ctx.fill(Path(roundedRect: CGRect(x: at.x - slot * 0.17, y: at.y - tall, width: slot * 0.34, height: tall), cornerRadius: slot * 0.06), with: .color(color))
    }

    /// The gold body. `lift` is how much higher than the line the cup of every slot is.
    func body(in ctx: inout GraphicsContext, lift: (Int) -> CGFloat) {
        let gold = Color(hex: "E0A62E"), dark = Color(hex: "A9700F"), middle = area.width / 2, foot = min(area.height * 0.97, top + slot * 5)
        for (width, color) in [(CGFloat(0.3), dark), (0.18, gold)] {
            for arm in 1...4 {
                for side in [-1, 1] {
                    let x = middle + CGFloat(side * arm) * slot, low = top + slot * (0.5 + CGFloat(arm) * 0.85)
                    let tip = CGPoint(x: x, y: top + slot * 0.2 - lift(4 + side * arm))
                    ctx.stroke(Path { path in
                        path.move(to: tip)
                        path.addLine(to: CGPoint(x: x, y: top + slot * 0.3))
                        path.addQuadCurve(to: CGPoint(x: middle, y: low), control: CGPoint(x: x, y: low))
                    }, with: .color(color), lineWidth: slot * width)
                }
            }
            let stem = CGPoint(x: middle, y: top + slot * 0.2 - lift(4))
            ctx.stroke(Path { $0.addLines([stem, CGPoint(x: middle, y: foot)]) }, with: .color(color), lineWidth: slot * (width + 0.08))
        }
        ctx.fill(Path { path in
            path.move(to: CGPoint(x: middle - slot * 1.7, y: foot))
            path.addQuadCurve(to: CGPoint(x: middle + slot * 1.7, y: foot), control: CGPoint(x: middle, y: foot - slot * 1.2))
        }, with: .color(gold))
        ctx.fill(Path(roundedRect: CGRect(x: middle - slot * 1.9, y: foot - slot * 0.08, width: slot * 3.8, height: slot * 0.22), cornerRadius: slot * 0.1), with: .color(dark))
        for index in 0..<9 {
            let at = CGPoint(x: x(index), y: top - lift(index))
            var cup = Path()
            cup.addLines([CGPoint(x: at.x - slot * 0.32, y: at.y), CGPoint(x: at.x + slot * 0.32, y: at.y), CGPoint(x: at.x + slot * 0.2, y: at.y + slot * 0.34), CGPoint(x: at.x - slot * 0.2, y: at.y + slot * 0.34)])
            ctx.fill(cup, with: .color(index == 4 ? Color(hex: "C98A1C") : gold))
        }
    }
}

// MARK: - The lighting

/// A window to the street at night. Its houses light up, and people stop to look as `light` grows.
private struct HanukkahStreet: View {
    let light: Double

    var body: some View {
        GeometryReader { area in
            let w = area.size.width, h = area.size.height, high = h * 0.3
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in street(size, in: &ctx) }
                art("family").frame(width: high * 380 / 420, height: high).offset(x: light > 0 ? w * 0.02 : -high * 1.1, y: h * 0.58)
                ZStack {
                    art("child")
                    art("child_happy")
                }
                .frame(width: high * 300 / 420, height: high).offset(x: light > 0.5 ? w * 0.98 - high * 0.75 : w * 1.05, y: h * 0.58)
            }
            .frame(width: w, height: h).clipped()
        }
        .animation(.easeInOut(duration: 1.1), value: light).allowsHitTesting(false).accessibilityHidden(true)
    }

    private func street(_ size: CGSize, in ctx: inout GraphicsContext) {
        func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ hex: String) { ctx.fill(Path(CGRect(x: x, y: y, width: w, height: h)), with: .color(Color(hex: hex))) }
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "0E1538"), Color(hex: "35407E")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
        for i in 0..<17 {
            let r = 1.3 + CGFloat(i % 3) * 0.6
            ctx.fill(Path(ellipseIn: CGRect(x: size.width * CGFloat(i * 37 % 100) / 100, y: size.height * CGFloat(4 + i * 23 % 30) / 100, width: r * 2, height: r * 2)), with: .color(.white.opacity(0.7)))
        }
        // The moon of the end of Kislev is a thin crescent.
        let moon = CGPoint(x: size.width * 0.86, y: size.height * 0.1), r = size.height * 0.035
        ctx.fill(Path { path in
            path.addArc(center: moon, radius: r, startAngle: .degrees(-105), endAngle: .degrees(105), clockwise: false)
            path.addQuadCurve(to: CGPoint(x: moon.x + r * cos(105 * .pi / 180), y: moon.y - r * sin(105 * .pi / 180)), control: CGPoint(x: moon.x + r * 1.15, y: moon.y))
        }, with: .color(Color(hex: "FFF3C4")))
        let ground = size.height * 0.8, house = size.width / 5
        for i in 0..<5 {
            let x = CGFloat(i) * house, top = ground - size.height * (0.3 + CGFloat(i * 3 % 4) * 0.055)
            box(x, top, house * 0.94, ground - top, "1D2550")
            for row in 0..<3 {
                for column in 0..<2 {
                    let on = light * 8 > Double((i * 5 + row * 3 + column) % 9)
                    box(x + house * (0.16 + CGFloat(column) * 0.4), top + size.height * (0.035 + CGFloat(row) * 0.075), house * 0.22, size.height * 0.042, on ? "FFCB62" : "10173A")
                }
            }
        }
        box(0, ground, size.width, size.height - ground, "6E6A86")
    }
}

private struct HanukkahLightBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HanukkahLighting
    let total: Int
    @State private var over: Int?
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero
    @State private var finger: CGPoint?
    @State private var carrying: Bool?
    @State private var last: Int?

    var body: some View {
        VStack(spacing: 10) {
            HanukkahTitle(s: s, title: round.name, number: round.night)
            GeometryReader { area in
                let shape = HanukkahShape(area: area.size)
                ZStack {
                    HanukkahStreet(light: Double(s.solved ? round.night : round.lit) / 8)
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                        Canvas { ctx, _ in lights(shape, time.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000), in: &ctx) }
                    }
                    .modifier(Shake(amount: shake))
                    ForEach(0..<8, id: \.self) { i in
                        Color.clear.contentShape(Rectangle()).frame(width: shape.slot, height: shape.slot * 3).accessibilityElement().accessibilityLabel("נר \(i + 1)").accessibilityIdentifier("cup-\(i)")
                            .position(x: shape.x(HanukkahShape.slot(of: i)), y: shape.top - shape.slot * 0.5).allowsHitTesting(false)
                    }
                }
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .local).onChanged { move(shape, $0) }.onEnded { end(shape, $0) })
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(Color(hex: "8A5B36"), lineWidth: 8))
            .modifier(Placed(space: "light") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("window")
            if !s.solved { hand }
        }
        .coordinateSpace(name: "light")
        .onAppear {
            begin()
            s.onNumber = { index in
                guard round.blessing, HanukkahBlessing.allCases.indices.contains(index) else { return }
                act { $0.say(HanukkahBlessing.allCases[index]) }
            }
        }
    }

    @ViewBuilder private var hand: some View {
        if round.blessing {
            HStack(spacing: 8) {
                ForEach(HanukkahBlessing.allCases.filter { $0.place >= round.said }.reversed(), id: \.self) { words in
                    let lit = s.hint && words.place == round.said
                    Button { act { $0.say(words) } } label: {
                        label(words.rawValue, 19).lineLimit(2).minimumScaleFactor(0.7).padding(6).frame(maxWidth: 220, minHeight: 72).background(.white, in: RoundedRectangle(cornerRadius: 16))
                            .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(words.rawValue) })).accessibilityIdentifier("words-\(words)")
                }
            }
        } else if !round.held {
            PrayerHand(s: s, cards: [0], height: 100, narrow: 3, space: "light", name: { _ in HanukkahLighting.candle }, shown: { _ in true }, lit: { _ in false }, shake: { _ in 0 },
                       hover: { point in over = point.flatMap(under) }, drop: { _, point in if let at = under(point) { put(at) } },
                       tap: { _ in if round.ordered { s.reader.preview(HanukkahLighting.candle) } else { put(round.placed) } }) { _ in
                HStack(spacing: 6) { ForEach(0..<4, id: \.self) { i in RoundedRectangle(cornerRadius: 4).fill(Color(hex: waxes[(round.placed + i) % 4])).frame(width: 14) } }.padding(10)
            }
            .zIndex(1)
        } else {
            Color.clear.frame(height: 20)
        }
    }

    private func begin() {
        s.begin(total: total, question: round.blessing ? HanukkahLighting.whichWords : HanukkahLighting.question,
                source: round.ordered ? "מתחילים להדליק מהנר החדש. מניחים מימין, ויש שמניחים משמאל" : "בכל לילה מוסיפים נר", hint: true, narration: round.held ? [] : [say(round.name)])
    }

    /// Does something in the round, and answers when it is over or wrong.
    private func act(_ step: (inout HanukkahLighting) -> Bool?) {
        guard !s.solved else { return }
        s.dismissHint()
        let blessed = round.blessing, result = step(&round)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? HanukkahLighting.done : nil, missName: round.miss) } else if blessed != round.blessing { begin() }
    }

    private func put(_ at: Int) { act { $0.place(at) } }

    private func near(_ shape: HanukkahShape, _ point: CGPoint) -> Int? {
        (0..<8).first { abs(shape.x(HanukkahShape.slot(of: $0)) - point.x) < shape.slot * 0.5 && point.y > shape.top - shape.tall * 2.4 && point.y < shape.top + shape.slot }
    }

    private func under(_ point: CGPoint) -> Int? { near(HanukkahShape(area: frame.size), CGPoint(x: point.x - frame.minX, y: point.y - frame.minY)) }

    private func move(_ shape: HanukkahShape, _ drag: DragGesture.Value) {
        guard !s.solved, hypot(drag.translation.width, drag.translation.height) > 8 else { return }
        if carrying == nil {
            let start = drag.startLocation
            if !round.held, abs(start.x - shape.home.x) < shape.slot * 0.6, start.y < shape.top { act { $0.take() } }
            carrying = round.held && !round.blessing
            last = nil
        }
        guard carrying == true else { return }
        finger = drag.location
        let now = near(shape, drag.location)
        if let now, now != last {
            let lit = round.lit
            act { $0.light(now) }
            // One mistake is enough until the finger is lifted.
            if round.lit == lit, round.cups.contains(now), !round.burning.contains(now) {
                carrying = false
                finger = nil
            }
        }
        last = now
    }

    private func end(_ shape: HanukkahShape, _ drag: DragGesture.Value) {
        let dragged = carrying != nil
        carrying = nil
        finger = nil
        guard !dragged, !s.solved else { return }
        let at = drag.location
        if abs(at.x - shape.home.x) < shape.slot * 0.5, at.y < shape.top {
            if round.held { s.reader.preview(HanukkahLighting.shamash) } else { act { $0.take() } }
        } else if let place = near(shape, at) {
            if round.held || round.cups.contains(place) { act { $0.light(place) } } else { put(place) }
        }
    }

    private func lights(_ shape: HanukkahShape, _ clock: Double, in ctx: inout GraphicsContext) {
        func glow(_ at: CGPoint, _ r: CGFloat) { ctx.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "FFC23C").opacity(0.67))) }
        shape.body(in: &ctx) { $0 == 4 ? shape.rise : 0 }
        for at in [s.hint && !s.solved ? round.next : nil, over].compactMap({ $0 }) { glow(CGPoint(x: shape.x(HanukkahShape.slot(of: at)), y: shape.top - shape.slot * 0.3), shape.slot * 0.5) }
        // A solved board that is opened again shows the whole row.
        let cups = s.solved && round.lit < round.night ? round.row : round.cups, burning = s.solved ? cups : round.burning
        for i in cups {
            let at = CGPoint(x: shape.x(HanukkahShape.slot(of: i)), y: shape.top)
            shape.wax(at, Color(hex: waxes[i % 4]), in: &ctx)
            if burning.contains(i) { shape.flame(CGPoint(x: at.x, y: at.y - shape.tall), shape.slot * 0.85, clock, in: &ctx) }
        }
        // The shamash burns in its place, floats when it is taken, and follows the finger.
        var at = shape.home
        if let finger { at = CGPoint(x: finger.x, y: finger.y + shape.tall * 0.4) } else if round.held, !s.solved { at.y -= shape.slot * (0.35 + 0.08 * CGFloat(sin(clock * 3))) }
        if s.hint, !s.solved, !round.held, round.placed == round.night { glow(CGPoint(x: at.x, y: at.y - shape.tall * 0.6), shape.slot * 0.8) }
        shape.wax(at, .white, in: &ctx)
        shape.flame(CGPoint(x: at.x, y: at.y - shape.tall), shape.slot * 0.95, clock, in: &ctx)
    }
}

// MARK: - The forge

private struct HanukkahForgeBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HanukkahForge
    let total: Int
    @State private var from: Int?

    var body: some View {
        GeometryReader { area in
            let shape = HanukkahShape(area: area.size), unit = shape.slot * 0.55
            ZStack(alignment: .topLeading) {
                TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
                    Canvas { ctx, size in draw(shape, unit, size, time.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000), in: &ctx) }
                }
                ForEach(0..<9, id: \.self) { slot in
                    Color.clear.contentShape(Rectangle()).frame(width: shape.slot, height: max(1, shape.top + shape.slot))
                        .teaches("arm", slot == 1 && !s.solved, (0.5, 0.8), (0.5, 0.5), (0.5, 0.8))
                        .gesture(DragGesture(minimumDistance: 0).onChanged { drag in
                            guard !s.solved else { return }
                            let start = from ?? round.heights[slot]
                            from = start
                            pull(slot, start + Int((-drag.translation.height / unit).rounded()))
                        }.onEnded { drag in
                            from = nil
                            guard !s.solved else { return }
                            if hypot(drag.translation.width, drag.translation.height) < 6 { pull(slot, (round.heights[slot] + 1) % (HanukkahForge.top + 1)) }
                            if round.rest() == true { s.answer(true, completionName: HanukkahForge.done) }
                        })
                        .accessibilityElement().accessibilityLabel(slot == 4 ? "שמש, גובה \(round.heights[4])" : "קנה \(slot + 1), גובה \(round.heights[slot])").accessibilityIdentifier("arm-\(slot)")
                        .offset(x: shape.x(slot) - shape.slot / 2)
                }
            }
        }
        .background(LinearGradient(colors: [Color(hex: "4A3A5E"), Color(hex: "8C5A4A")], startPoint: .top, endPoint: .bottom))
        .clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityElement(children: .contain).accessibilityIdentifier("forge")
        .onAppear { s.begin(total: total, question: HanukkahForge.question, source: "שמונה נרות בשורה ישרה ובגובה שווה, והשמש ניכר", hint: true) }
    }

    private func pull(_ slot: Int, _ height: Int) {
        s.dismissHint()
        round.move(slot, to: height)
    }

    private func draw(_ shape: HanukkahShape, _ unit: CGFloat, _ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.93, width: size.width, height: size.height * 0.07)), with: .color(Color(hex: "5A3A22")))
        // A stretched string shows the line of the smith.
        if s.hint, !s.solved {
            let y = shape.top - unit * CGFloat(round.common)
            ctx.stroke(Path { $0.addLines([CGPoint(x: 0, y: y), CGPoint(x: size.width, y: y)]) }, with: .color(Color(hex: "FFC23C")), style: StrokeStyle(lineWidth: 4, dash: [9, 6]))
        }
        shape.body(in: &ctx) { CGFloat(round.heights[$0]) * unit }
        for slot in 0..<9 {
            let at = CGPoint(x: shape.x(slot), y: shape.top - CGFloat(round.heights[slot]) * unit)
            shape.wax(at, slot == 4 ? .white : Color(hex: waxes[slot % 4]), in: &ctx)
            if s.solved { shape.flame(CGPoint(x: at.x, y: at.y - shape.tall), shape.slot * 0.85, clock, in: &ctx) }
        }
    }
}

// MARK: - The door

private struct HanukkahDoorBoard: View {
    @ObservedObject var s: GameSession
    let round: HanukkahDoor
    let total: Int
    @State private var over: HanukkahSpot?
    @State private var shake: CGFloat = 0
    @State private var frames = [HanukkahSpot: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let high = area.size.height * 0.85, wide = min(area.size.width, high), h = area.size.height
                ZStack(alignment: .bottom) {
                    Canvas { ctx, size in wall(size, in: &ctx) }
                    HStack(spacing: 0) {
                        side(false, high).frame(width: wide * 0.29)
                        ZStack(alignment: .topTrailing) {
                            Canvas { ctx, size in door(size, in: &ctx) }
                            art("mezuzah").frame(width: 26, height: high * 0.14).offset(x: 6, y: high * 0.18)
                        }
                        .frame(width: wide * 0.42, height: high)
                        side(true, high).frame(width: wide * 0.29)
                    }
                    .padding(.bottom, h * 0.03)
                    art("family").frame(height: h * 0.4).frame(maxWidth: .infinity, alignment: .trailing).offset(x: s.solved ? 0 : h * 0.6).animation(.easeOut(duration: 1.2), value: s.solved).allowsHitTesting(false)
                }
                .frame(width: area.size.width, height: h)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityElement(children: .contain).accessibilityIdentifier("house")
            if !s.solved {
                PrayerHand(s: s, cards: [0], height: 108, narrow: 3, space: "house", name: { _ in HanukkahFlame.hanukkiah.rawValue }, shown: { _ in true }, lit: { _ in false }, shake: { _ in shake },
                           hover: { point in over = point.flatMap(under) }, drop: { _, point in if let spot = under(point) { give(spot) } },
                           tap: { _ in s.reader.preview(HanukkahFlame.hanukkiah.rawValue) }) { _ in art("hanukkiah").padding(8) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "house")
        .onAppear { s.begin(total: total, question: HanukkahDoor.question, source: "בפתח לרחוב, המקום המהודר. המספרים הם טפחים", hint: true) }
    }

    private func under(_ point: CGPoint) -> HanukkahSpot? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ spot: HanukkahSpot) {
        guard !s.solved else { return }
        s.dismissHint()
        let right = spot == HanukkahDoor.goal
        if !right {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(right, completionName: right ? HanukkahDoor.done : nil, missName: round.reason(spot))
    }

    private func side(_ right: Bool, _ high: CGFloat) -> some View {
        ZStack(alignment: right ? .topLeading : .topTrailing) {
            VStack(spacing: 0) {
                ForEach(HanukkahHeight.allCases, id: \.self) { height in
                    let spot = HanukkahSpot(right: right, height: height), lit = over == spot || (s.hint && !s.solved && spot == HanukkahDoor.goal)
                    Button { give(spot) } label: {
                        (lit ? Color(hex: "FFC23C").opacity(0.6) : Color.white.opacity(0.13)).border(.white.opacity(0.4), width: 1).frame(height: high * height.part).contentShape(Rectangle())
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(height.name) })).modifier(Placed(space: "house") { frames[spot] = $0 }).accessibilityLabel(height.name).accessibilityIdentifier("spot-\(right)-\(height)")
                }
            }
            // The ruler of the wall is beside the door.
            ForEach([10, 3], id: \.self) { number in
                label("\(number)", 18).frame(width: 34, height: 28).background(Color(hex: "FFF6DC"), in: RoundedRectangle(cornerRadius: 8))
                    .offset(y: high * (number == 10 ? HanukkahHeight.high.part : 1 - HanukkahHeight.floor.part) - 14).allowsHitTesting(false)
            }
            if s.solved, !right { art("hanukkiah").frame(maxWidth: .infinity).frame(height: high * (HanukkahHeight.low.part - 0.03)).offset(y: high * (HanukkahHeight.high.part + 0.02)) }
        }
    }

    private func wall(_ size: CGSize, in ctx: inout GraphicsContext) {
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: "8B7FA8")))
        let row = max(1, size.height / 13)
        for y in 0..<13 {
            for x in -1...Int(size.width / row / 2) {
                let stone = CGRect(x: CGFloat(x * 2 + y % 2) * row + 1, y: CGFloat(y) * row + 1, width: row * 2 - 2, height: row - 2)
                ctx.fill(Path(roundedRect: stone, cornerRadius: 5), with: .color(Color(hex: (x * 7 + y * 3) % 4 == 0 ? "A497BE" : "9A8DB6")))
            }
        }
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.96, width: size.width, height: size.height * 0.04)), with: .color(Color(hex: "6E6A86")))
    }

    private func door(_ size: CGSize, in ctx: inout GraphicsContext) {
        let frame = size.width * 0.1
        ctx.fill(Path(roundedRect: CGRect(origin: .zero, size: size), cornerRadius: 10), with: .color(Color(hex: "6B4225")))
        ctx.fill(Path(CGRect(x: frame, y: frame, width: size.width - frame * 2, height: size.height - frame)),
                 with: .linearGradient(Gradient(colors: [Color(hex: "FFE9B8"), Color(hex: "FFCE7A")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
        // The door stands open.
        var leaf = Path()
        leaf.addLines([CGPoint(x: frame, y: frame), CGPoint(x: size.width * 0.34, y: size.height * 0.09), CGPoint(x: size.width * 0.34, y: size.height * 0.95), CGPoint(x: frame, y: size.height)])
        ctx.fill(leaf, with: .color(Color(hex: "9C6236")))
    }
}

// MARK: - Hanukkah and Shabbat

private struct HanukkahMeetingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HanukkahMeeting
    let total: Int
    @State private var over: HanukkahFlame?
    @State private var shake: CGFloat = 0
    @State private var frames = [HanukkahFlame: CGRect]()

    var body: some View {
        let glow = s.solved ? 1 : Double(round.done) / Double(round.evening.order.count)
        VStack(spacing: 10) {
            HanukkahTitle(s: s, title: round.evening.rawValue)
            GeometryReader { area in
                let w = area.size.width, h = area.size.height
                ZStack(alignment: .bottom) {
                    Color(hex: "7A6C98")
                    Color(hex: "FFE0A0").opacity(0.15 + 0.7 * glow).animation(.easeInOut(duration: 0.9), value: glow)
                    Canvas { ctx, size in room(size, in: &ctx) }
                    HStack(spacing: 8) { ForEach(round.things, id: \.self) { thing($0) } }
                        .frame(maxWidth: 700).frame(height: min(h * 0.52, w * 0.48)).padding(.horizontal, 10).padding(.bottom, h * 0.1)
                }
                .frame(width: w, height: h)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: [0], height: 96, narrow: 3, space: "meeting", name: { _ in HanukkahMeeting.match }, shown: { _ in true }, lit: { _ in false }, shake: { _ in shake },
                           hover: { point in over = point.flatMap(under) }, drop: { _, point in if let thing = under(point) { give(thing) } },
                           tap: { _ in s.reader.preview(HanukkahMeeting.match) }) { _ in art("match").padding(8) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "meeting")
        .onAppear {
            s.begin(total: total, question: HanukkahMeeting.question, source: round.evening.source, hint: true, narration: [say(round.evening.rawValue)])
            s.onNumber = { if round.things.indices.contains($0) { give(round.things[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> HanukkahFlame? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ thing: HanukkahFlame) {
        guard !s.solved else { return }
        s.dismissHint()
        let next = round.evening.order[min(round.done, round.evening.order.count - 1)], result = round.act(thing)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? HanukkahLighting.done : nil, missName: next.rawValue) } else { s.reader.preview(thing.rawValue) }
    }

    private func thing(_ thing: HanukkahFlame) -> some View {
        let order = round.evening.order, lit = s.solved || order.firstIndex(of: thing)! < round.done, near = over == thing || (s.hint && !s.solved && order.indices.contains(round.done) && order[round.done] == thing)
        return Button { give(thing) } label: {
            Group {
                if lit { art(thing.picture) } else if let image = Art.load("object_\(thing.picture)") {
                    Image(uiImage: image).renderingMode(.template).resizable().scaledToFit().foregroundStyle(Color(hex: "5C5470")).scaleEffect(0.94, anchor: .bottom)
                }
            }
            .padding(4).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom).background(near ? Color(hex: "FFC23C").opacity(0.6) : Color.clear, in: RoundedRectangle(cornerRadius: 18)).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(thing.rawValue) })).modifier(Placed(space: "meeting") { frames[thing] = $0 })
        .accessibilityLabel(thing.rawValue).accessibilityIdentifier("thing-\(thing)")
    }

    private func room(_ size: CGSize, in ctx: inout GraphicsContext) {
        let wide = min(size.width * 0.44, size.height * 0.6), window = CGRect(x: (size.width - wide) / 2, y: size.height * 0.05, width: wide, height: size.height * 0.36), stars = round.evening != .friday
        ctx.fill(Path(roundedRect: window.insetBy(dx: -8, dy: -8), cornerRadius: 10), with: .color(Color(hex: "8A5B36")))
        ctx.fill(Path(window), with: .linearGradient(Gradient(colors: stars ? [Color(hex: "101739"), Color(hex: "3B4380")] : [Color(hex: "7D8CC8"), Color(hex: "FFB066")]),
                                                     startPoint: window.origin, endPoint: CGPoint(x: window.minX, y: window.maxY)))
        func dot(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat, _ hex: String) {
            ctx.fill(Path(ellipseIn: CGRect(x: window.minX + window.width * x - r, y: window.minY + window.height * y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: hex)))
        }
        if stars { for (x, y) in [(CGFloat(0.2), CGFloat(0.3)), (0.6, 0.2), (0.8, 0.6)] { dot(x, y, window.height * 0.035, "FFF3B8") } } else { dot(0.7, 0.74, window.height * 0.15, "FFD35A") }
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.72, width: size.width, height: size.height * 0.28)), with: .color(Color(hex: "FDFBF4")))
        for i in 0..<25 {
            let r = size.width / 46
            ctx.fill(Path(ellipseIn: CGRect(x: size.width * CGFloat(i) / 24 - r, y: size.height * 0.98 - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "E8E1D0")))
        }
    }
}

// MARK: - The oil

private struct HanukkahOilBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HanukkahOil
    let total: Int
    @State private var pouring: Int?
    @State private var at = 0
    @State private var shake: CGFloat = 0
    private let tick = Timer.publish(every: 1 / 30, on: .main, in: .common).autoconnect()

    var body: some View {
        VStack(spacing: 10) {
            times
            GeometryReader { area in
                let cups = round.levels.count, slot = min((area.size.width - 20) / CGFloat(cups), 190), left = (area.size.width - slot * CGFloat(cups)) / 2, high = area.size.height
                ZStack(alignment: .topLeading) {
                    Color(hex: s.solved ? "2C3568" : "BFD9E8").animation(.easeInOut(duration: 1.5), value: s.solved)
                    Color(hex: "9C6B3F").frame(height: high * 0.1).offset(y: high * 0.9)
                    ForEach(0..<cups, id: \.self) { cup in
                        TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
                            Canvas { ctx, size in glass(cup, size, time.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000), in: &ctx) }
                        }
                        .frame(width: slot, height: high * 0.62).contentShape(Rectangle())
                        .gesture(DragGesture(minimumDistance: 0).onChanged { _ in
                            guard !s.solved, pouring == nil else { return }
                            pouring = cup
                            withAnimation(.easeOut(duration: 0.16)) { at = cup }
                        }.onEnded { _ in pouring = nil })
                        .accessibilityElement().accessibilityLabel("כוס \(cup + 1)").accessibilityIdentifier("cup-\(cup)")
                        .offset(x: left + slot * CGFloat(cup), y: high * 0.29)
                    }
                    if !s.solved {
                        Button { s.reader.preview(HanukkahOil.olive) } label: { Canvas { ctx, size in jug(size, in: &ctx) }.frame(width: slot, height: high * 0.24).contentShape(Rectangle()) }
                            .buttonStyle(AnswerStyle(preview: { s.reader.preview(HanukkahOil.olive) })).accessibilityLabel(HanukkahOil.olive).modifier(Shake(amount: shake))
                            // The jug hangs over the cup that it fills.
                            .offset(x: left + slot * CGFloat(at), y: high * 0.02)
                    }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
        }
        .onReceive(tick) { _ in
            guard let cup = pouring, !s.solved else { return }
            s.dismissHint()
            guard let result = round.pour(cup, HanukkahOil.speed / 30) else { return }
            pouring = nil
            if !result {
                shake = 1
                withAnimation(.linear(duration: 0.9)) { shake = 0 }
            }
            s.answer(result, completionName: result ? HanukkahOil.done : nil, missName: HanukkahOil.spilled)
        }
        .onAppear { s.begin(total: total, question: HanukkahOil.question, source: "צריך לדלוק עד חצי שעה אחרי צאת הכוכבים", hint: true, narration: [say(round.eve ? HanukkahOil.friday : HanukkahOil.weekday)]) }
    }

    /// The evening from left to right: when the lights are lit, and when the stars come out.
    private var times: some View {
        HStack(spacing: 0) {
            ForEach(round.eve ? ["16:15", "17:15"] : ["17:15"], id: \.self) { time in
                VStack(spacing: 2) {
                    label(time, 25, .white)
                    label(round.eve ? (time == "16:15" ? "מדליקים" : "צאת הכוכבים") : "צאת הכוכבים, מדליקים", 16, .white)
                }
                .frame(maxWidth: .infinity)
            }
        }
        .frame(height: 76).background(LinearGradient(colors: [Color(hex: "FFB066"), Color(hex: "5B5A9E"), Color(hex: "141B44")], startPoint: .leading, endPoint: .trailing), in: RoundedRectangle(cornerRadius: 18))
        .accessibilityElement(children: .combine).accessibilityIdentifier("times")
    }

    private func glass(_ cup: Int, _ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        let wide = min(size.width * 0.62, size.height * 0.5), tall = size.height * 0.86, x = (size.width - wide) / 2, bottom = size.height * 0.98
        func y(_ hours: CGFloat) -> CGFloat { bottom - tall * hours / HanukkahOil.most }
        let level = s.solved ? max(round.need, round.levels[cup]) : round.levels[cup], body = Path(roundedRect: CGRect(x: x, y: bottom - tall, width: wide, height: tall), cornerRadius: 12)
        ctx.fill(body, with: .color(.white.opacity(0.33)))
        if level > 0 {
            ctx.fill(Path(roundedRect: CGRect(x: x, y: y(level), width: wide, height: bottom - y(level)), cornerRadius: min(12, (bottom - y(level)) / 2)), with: .color(Color(hex: "D9B21E")))
            ctx.fill(Path(ellipseIn: CGRect(x: x, y: y(level) - 5, width: wide, height: 10)), with: .color(Color(hex: "F2D65A")))
        }
        for half in 1...4 {
            let at = y(CGFloat(half) / 2)
            ctx.stroke(Path { $0.addLines([CGPoint(x: x, y: at), CGPoint(x: x + wide * (half % 2 == 0 ? 0.4 : 0.24), y: at)]) }, with: .color(Color(hex: "3A4250")), lineWidth: 3)
            if cup == 0 { ctx.draw(Text(["½", "שעה", "1½", "שעתיים"][half - 1]).font(.custom("Assistant-ExtraLight", size: 15).weight(.heavy)).foregroundStyle(Color.ink), at: CGPoint(x: x + wide - 4, y: at), anchor: .trailing) }
        }
        if s.hint, !s.solved { ctx.stroke(Path { $0.addLines([CGPoint(x: x - 8, y: y(round.need)), CGPoint(x: x + wide + 8, y: y(round.need))]) }, with: .color(Color(hex: "E5432F")), lineWidth: 4) }
        ctx.stroke(body, with: .color(.white), lineWidth: 4)
        if pouring == cup { ctx.stroke(Path { $0.addLines([CGPoint(x: size.width / 2, y: 0), CGPoint(x: size.width / 2, y: y(level))]) }, with: .color(Color(hex: "E8C63A")), style: StrokeStyle(lineWidth: 6, lineCap: .round)) }
        if s.solved { HanukkahShape(area: size).flame(CGPoint(x: size.width / 2, y: y(level)), wide * 0.6, clock, in: &ctx) }
    }

    private func jug(_ size: CGSize, in ctx: inout GraphicsContext) {
        let h = size.height * 0.92, w = h * 0.8, x = (size.width - w) / 2, clay = Color(hex: "B8673F"), left = round.jug / round.full
        ctx.fill(Path(ellipseIn: CGRect(x: x, y: h * 0.2, width: w, height: h * 0.76)), with: .color(clay))
        ctx.fill(Path(CGRect(x: x + w * 0.34, y: 0, width: w * 0.32, height: h * 0.34)), with: .color(clay))
        ctx.fill(Path(ellipseIn: CGRect(x: x + w * 0.28, y: 0, width: w * 0.44, height: h * 0.12)), with: .color(Color(hex: "8E4A28")))
        ctx.stroke(Path { path in
            path.move(to: CGPoint(x: x + w * 0.66, y: h * 0.12))
            path.addQuadCurve(to: CGPoint(x: x + w * 0.9, y: h * 0.5), control: CGPoint(x: x + w * 1.14, y: h * 0.12))
        }, with: .color(clay), lineWidth: w * 0.08)
        // A strip of glass shows what is left.
        let top = h * 0.36, tall = h * 0.5
        ctx.fill(Path(roundedRect: CGRect(x: x + w * 0.4, y: top, width: w * 0.2, height: tall), cornerRadius: w * 0.08), with: .color(Color(hex: "5A2F1A")))
        ctx.fill(Path(roundedRect: CGRect(x: x + w * 0.4, y: top + tall * (1 - left), width: w * 0.2, height: tall * left), cornerRadius: min(w * 0.08, tall * left / 2)), with: .color(Color(hex: "F2D65A")))
    }
}
