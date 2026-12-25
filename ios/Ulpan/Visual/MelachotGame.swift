import SwiftUI

/// Something to do at home. Only what has to be early is done before Shabbat. Keep everything here in sync with Compose.
enum MelachotDeed: String, CaseIterable {
    case soup = "מבשלים מרק", paper = "גוזרים נייר", write = "כותבים", flower = "קוטפים פרח", light = "מדליקים אור", car = "נוסעים ברכב", sow = "זורעים זרעים"
    case book = "קוראים ספר", kiddush = "עושים קידוש", challah = "אוכלים חלה", walk = "מטיילים בגינה", teddy = "משחקים בדובי", pray = "מתפללים", rest = "נחים"

    var picture: String {
        switch self {
        case .soup: "pot_fire"
        case .paper: "scissors"
        case .write: "pencil"
        case .light: "bulb"
        case .sow: "sprout"
        case .kiddush: "kiddush_cup"
        case .walk: "tree_green"
        case .pray: "siddur"
        case .rest: "bed"
        default: "\(self)"
        }
    }
    var early: Bool { [.soup, .paper, .write, .flower, .light, .car, .sow].contains(self) }
}

/// Friday at home. When no work is left the candles are lit, and the rest waits for Shabbat.
struct MelachotEve {
    static let question = "מה עושים לפני שבת?", done = "שבת שלום!", waits = "זה מתאים לשבת"

    let deeds: [MelachotDeed]
    private(set) var finished = Set<MelachotDeed>()

    init(_ deeds: [MelachotDeed]) { self.deeds = deeds.shuffled() }

    var works: Int { deeds.filter(\.early).count }

    mutating func finish(_ deed: MelachotDeed) -> Bool? {
        guard !finished.contains(deed) else { return nil }
        guard deed.early else { return false }
        finished.insert(deed)
        return finished.count == works ? true : nil
    }
}

/// A card or a place, with an optional picture.
struct MelachotThing: Hashable {
    let name: String
    var picture: String?
    /// These words show when the card is in its place.
    var said: String?

    init(_ name: String, _ picture: String? = nil, said: String? = nil) {
        self.name = name
        self.picture = picture
        self.said = said
    }
}

struct MelachotCard: Hashable {
    let thing: MelachotThing
    let place: Int
}

/// The words of one kind of sorting.
struct MelachotSorting {
    let question: String, source: String, done: String, miss: String

    static let names = MelachotSorting(question: "איזו מלאכה זו?", source: "משנה שבת ז׳ ב׳", done: "כל הכבוד!", miss: "מלאכה אחרת")
    static let moving = MelachotSorting(question: "מה מותר להזיז?", source: "בשבת לא מזיזים מוקצה", done: "הכול במקום!", miss: "לא לשם")
    static let kinds = MelachotSorting(question: "איזה מוקצה?", source: "שולחן ערוך אורח חיים ש״ח", done: "הכול במקום!", miss: "מוקצה אחר")
    static let vessels = MelachotSorting(question: "מה הולך לאן?", source: "משנה שבת ג׳ ה׳: תבלינים רק לקערה", done: "הכול במקום!", miss: "לא לשם")
    static let families = MelachotSorting(question: "מה הולך לאן?", source: "11, 13, 9 ו־6 מלאכות. יחד ל״ט", done: "כמו במשכן!", miss: "קבוצה אחרת")
}

/// Every card goes to its place, and a place may hold many cards.
struct MelachotSort {
    let sorting: MelachotSorting, places: [MelachotThing], cards: [MelachotCard]
    private(set) var placed = [Int]()

    init(_ sorting: MelachotSorting, _ places: [MelachotThing], _ cards: [MelachotCard]) {
        self.sorting = sorting
        self.places = places
        self.cards = cards.shuffled()
    }

    mutating func put(_ card: Int, in place: Int) -> Bool? {
        guard !placed.contains(card) else { return nil }
        // Cards with the same words are one and the same for the player.
        guard let chosen = cards.indices.first(where: { !placed.contains($0) && cards[$0].thing == cards[card].thing && cards[$0].place == place }) else { return false }
        placed.append(chosen)
        return placed.count == cards.count ? true : nil
    }

    /// A deed of today and the melacha it belongs to.
    static let allNames: [(MelachotThing, String)] = [
        (MelachotThing("קוטפים פרח", "flower"), "קוצר"), (MelachotThing("זורעים זרעים", "sprout"), "זורע"), (MelachotThing("מדביקים דפים", "glue_pages"), "תופר"), (MelachotThing("כותבים", "pencil"), "כותב"),
        (MelachotThing("סוחטים מטלית", "wet_cloth"), "מלבן"), (MelachotThing("מבשלים מרק", "pot_fire"), "מבשל"), (MelachotThing("לשים בצק", "dough"), "לש"), (MelachotThing("מדליקים נר", "candle"), "מבעיר"),
    ]
    static let movable = [MelachotThing("ספר", "book"), MelachotThing("צלחת", "plate_dairy"), MelachotThing("דובי", "teddy"), MelachotThing("חלה", "challah"), MelachotThing("כף", "spoon")]
    static let still = [MelachotThing("אבן", "stone"), MelachotThing("ענף", "branches"), MelachotThing("מטבע", "coin"), MelachotThing("טלפון", "phone")]

    /// A thing for a forbidden use, a thing that is no vessel, and a dear thing that is kept from any other use.
    static let allKinds = [
        [MelachotThing("פטיש", "hammer"), MelachotThing("מספריים", "scissors"), MelachotThing("עיפרון", "pencil")], Array(still.prefix(3)),
        [MelachotThing("סכין שחיטה", "kitchen_knife"), MelachotThing("סחורה יקרה", "package"), MelachotThing("מצלמה יקרה", "camera")],
    ]

    /// The 39 melachot in the order of the Mishnah, in the four groups of the work.
    static let allFamilies = [
        ["זורע", "חורש", "קוצר", "מעמר", "דש", "זורה", "בורר", "טוחן", "מרקד", "לש", "אופה"],
        ["גוזז", "מלבן", "מנפץ", "צובע", "טווה", "מיסך", "עושה בתי נירין", "אורג", "פוצע", "קושר", "מתיר", "תופר", "קורע"],
        ["צד", "שוחט", "מפשיט", "מולח", "מעבד", "ממחק", "מחתך", "כותב", "מוחק"],
        ["בונה", "סותר", "מכבה", "מבעיר", "מכה בפטיש", "מוציא"],
    ]

    static func names(from: Int) -> MelachotSort {
        let some = Array(allNames[from..<from + 4])
        return MelachotSort(.names, some.map { $0.0 }, some.indices.map { MelachotCard(thing: MelachotThing(some[$0].1), place: $0) })
    }

    static func moving() -> MelachotSort {
        MelachotSort(.moving, [MelachotThing("מותר", "clean_boy"), MelachotThing("מוקצה", "sign_no_entry")],
                     movable.shuffled().prefix(3).map { MelachotCard(thing: $0, place: 0) } + still.shuffled().prefix(3).map { MelachotCard(thing: $0, place: 1) })
    }

    static func kinds() -> MelachotSort {
        MelachotSort(.kinds, [MelachotThing("מלאכתו לאיסור", "sign_yield"), MelachotThing("מחמת גופו", "tree_bare"), MelachotThing("חסרון כיס", "ring")],
                     allKinds.indices.flatMap { i in allKinds[i].shuffled().prefix(2).map { MelachotCard(thing: $0, place: i) } })
    }

    static func vessels() -> MelachotSort {
        let first = MelachotThing("כלי ראשון")
        return MelachotSort(.vessels, [MelachotThing("על האש", "pot_fire"), MelachotThing("ירד מהאש", "pot_off"), MelachotThing("קערה", "bowl_soup")],
                            [MelachotCard(thing: first, place: 0), MelachotCard(thing: first, place: 1), MelachotCard(thing: MelachotThing("כלי שני"), place: 2), MelachotCard(thing: MelachotThing("תבלינים", "spice_mix"), place: 2)])
    }

    /// Two melachot of every group. The dealt ones are already used in this game.
    static func families(dealt: Set<String> = []) -> MelachotSort {
        MelachotSort(.families, [MelachotThing("לחם", "bread"), MelachotThing("בגד", "garment_shirt"), MelachotThing("עור וכתיבה", "scroll_rolled"), MelachotThing("בניין, אש והוצאה", "house")],
                     allFamilies.indices.flatMap { i in allFamilies[i].filter { !dealt.contains($0) }.shuffled().prefix(2).map { MelachotCard(thing: MelachotThing($0), place: i) } })
    }
}

/// Strawberries between leaves, on Shabbat. They are taken out near the meal, by hand, and the leaves stay.
struct MelachotBorer {
    static let questions = ["מתי בוררים?", "במה בוררים?", "מה לוקחים?"], misses = ["סמוך לסעודה", "רק ביד", "רק האוכל"], done = "בתיאבון!"
    static let beforeMeal = "לפני הסעודה", forLater = "בבוקר, לערב", byHand = "ביד", bySieve = "במסננת", strawberry = "תות", leaf = "עלה"

    /// The things in the bowl, true for a strawberry.
    let bowl = (Array(repeating: true, count: 4) + Array(repeating: false, count: 4)).shuffled()
    let options = [true, false].shuffled()
    /// 0 is when, 1 is with what, and 2 is the picking itself.
    private(set) var step = 0
    private(set) var taken = [Int]()

    mutating func choose(_ right: Bool) -> Bool? {
        guard step < 2 else { return nil }
        guard right else { return false }
        step += 1
        return nil
    }

    mutating func take(_ index: Int) -> Bool? {
        guard step == 2, !taken.contains(index) else { return nil }
        guard bowl[index] else { return false }
        taken.append(index)
        return taken.count == 4 ? true : nil
    }
}

enum MelachotTask {
    case eve(MelachotEve), sort(MelachotSort), borer(MelachotBorer)

    var key: String {
        switch self {
        case .eve(let round): "\(round.deeds)"
        case .sort(let round): round.cards.map(\.thing.name).joined(separator: ",")
        case .borer(let round): "\(round.bowl)"
        }
    }

    static func deal(level: Level) -> [MelachotTask] {
        switch level {
        case .baby, .little:
            let early = MelachotDeed.allCases.filter(\.early).shuffled(), late = MelachotDeed.allCases.filter { !$0.early }.shuffled()
            return [.eve(MelachotEve(Array(early[0..<2] + late[0..<2]))), .eve(MelachotEve(Array(early[2..<4] + late[2..<5]))), .eve(MelachotEve(Array(early[4...] + late[4...])))]
        case .big:
            let from = Bool.random() ? 0 : 4
            return [.sort(.names(from: from)), .borer(MelachotBorer()), .sort(.moving()), .sort(.names(from: 4 - from))]
        case .teen:
            let before = MelachotSort.families()
            return [.sort(before), .sort(.kinds()), .sort(.vessels()), .sort(.families(dealt: Set(before.cards.map(\.thing.name))))]
        }
    }
}

struct MelachotGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [MelachotTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "SHABBAT_MELACHOT:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    MelachotTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: MelachotTask) -> some View {
        switch task {
        case .eve(let round): MelachotEveBoard(s: s, round: round, total: rounds.count)
        case .sort(let round): MelachotSortBoard(s: s, round: round, total: rounds.count)
        case .borer(let round): MelachotBorerBoard(s: s, round: round, total: rounds.count)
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

private func mix(_ a: Int, _ b: Int, _ part: Double) -> Color {
    let t = min(1, max(0, part))
    func channel(_ shift: Int) -> Double { (Double((a >> shift) & 255) * (1 - t) + Double((b >> shift) & 255) * t) / 255 }
    return Color(red: channel(16), green: channel(8), blue: channel(0))
}

// MARK: - Friday

/// The room with its window. It is animatable, so the sun goes down slowly.
private struct MelachotEvening: View, Animatable {
    var sunset: Double
    let lit: Bool

    nonisolated var animatableData: Double {
        get { sunset }
        set { sunset = newValue }
    }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            Canvas { ctx, size in draw(size, moment(time.date), in: &ctx) }
        }
    }

    private func draw(_ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        func rect(_ frame: CGRect, _ color: Color, _ corner: CGFloat = 0) { ctx.fill(Path(roundedRect: frame, cornerRadius: corner), with: .color(color)) }
        func glow(_ at: CGPoint, _ r: CGFloat, _ strength: Double, _ target: inout GraphicsContext) {
            target.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .radialGradient(Gradient(colors: [Color(hex: "FFD36B").opacity(strength), Color(hex: "FFD36B").opacity(0)]), center: at, startRadius: 0, endRadius: r))
        }
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [mix(0xFBE6C4, 0x6B4A3A, sunset * 0.8), mix(0xF3D3A2, 0x4C342B, sunset * 0.8)]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
        let frame = CGRect(x: size.width * 0.06, y: size.height * 0.08, width: min(size.width * 0.5, size.height * 0.95), height: size.height * 0.62), wood = Color(hex: "8A5A34")
        rect(frame.insetBy(dx: -8, dy: -8), wood, 8)
        var view = ctx
        view.clip(to: Path(frame))
        let warm = min(1, max(0, 1 - abs(sunset - 0.6) * 1.8))
        view.fill(Path(frame), with: .linearGradient(Gradient(colors: [mix(0x8FD3F4, 0x17224D, sunset), mix(0xDDF3FD, 0x2A3768, sunset)]), startPoint: frame.origin, endPoint: CGPoint(x: frame.minX, y: frame.maxY)))
        view.fill(Path(frame), with: .linearGradient(Gradient(colors: [Color(hex: "FF9A52").opacity(0), Color(hex: "FF9A52").opacity(warm)]), startPoint: frame.origin, endPoint: CGPoint(x: frame.minX, y: frame.maxY)))
        let r = frame.height * 0.13, sun = CGPoint(x: frame.minX + frame.width * (0.28 + 0.3 * CGFloat(sunset)), y: frame.minY + frame.height * (0.2 + 0.85 * CGFloat(sunset)))
        glow(sun, r * 2.6, 0.67, &view)
        view.fill(Path(ellipseIn: CGRect(x: sun.x - r, y: sun.y - r, width: r * 2, height: r * 2)), with: .color(mix(0xFFD35A, 0xFF7A3C, sunset)))
        if sunset > 0.85 {
            for i in 0..<9 {
                let star = CGPoint(x: frame.minX + frame.width * CGFloat(i * 37 % 100) / 100, y: frame.minY + frame.height * CGFloat(6 + i * 23 % 55) / 100)
                view.fill(Path(ellipseIn: CGRect(x: star.x - 2, y: star.y - 2, width: 4, height: 4)), with: .color(.white.opacity((sunset - 0.85) * 6)))
            }
        }
        view.fill(Path(ellipseIn: CGRect(x: frame.minX - frame.width * 0.2, y: frame.maxY - frame.height * 0.2, width: frame.width * 1.4, height: frame.height * 0.6)), with: .color(mix(0x8CC56A, 0x26402E, sunset)))
        rect(CGRect(x: frame.midX - 3, y: frame.minY, width: 6, height: frame.height), wood)
        rect(CGRect(x: frame.minX, y: frame.midY - 3, width: frame.width, height: 6), wood)
        // The table with its white cloth, and two candles.
        rect(CGRect(x: 0, y: size.height * 0.82, width: size.width, height: size.height * 0.18), Color(hex: "FFFDF6"))
        rect(CGRect(x: 0, y: size.height * 0.95, width: size.width, height: size.height * 0.02), Color(hex: "D9C48A"))
        let unit = size.height * 0.05, table = size.height * 0.88, silver = Color(hex: "AEB6C1")
        for i in 0..<2 {
            let x = size.width * 0.74 + (CGFloat(i) - 0.5) * unit * 4.4, beat = CGFloat(sin(clock * 5 + Double(i)))
            if lit { glow(CGPoint(x: x, y: table - unit * 9), unit * (6.5 + beat * 0.4), 0.53, &ctx) }
            ctx.fill(Path(ellipseIn: CGRect(x: x - unit * 1.5, y: table - unit * 0.6, width: unit * 3, height: unit * 1.2)), with: .color(silver))
            rect(CGRect(x: x - unit * 0.3, y: table - unit * 3, width: unit * 0.6, height: unit * 3), Color(hex: "C6CDD6"))
            rect(CGRect(x: x - unit * 0.9, y: table - unit * 3.6, width: unit * 1.8, height: unit * 0.9), silver, unit * 0.3)
            rect(CGRect(x: x - unit * 0.5, y: table - unit * 7.6, width: unit, height: unit * 4.2), Color(hex: "FFF8E6"), unit * 0.2)
            rect(CGRect(x: x - 1, y: table - unit * 8.2, width: 2, height: unit * 0.6), Color(hex: "4A3B2A"))
            guard lit else { continue }
            for (part, hex) in [(CGFloat(1), "F2792B"), (0.55, "FFD35A")] {
                let high = unit * 2 * part * (1 + beat * 0.08), wide = unit * 0.55 * part, low = table - unit * 7.9
                ctx.fill(Path { path in
                    path.move(to: CGPoint(x: x, y: low))
                    path.addQuadCurve(to: CGPoint(x: x + beat, y: low - high), control: CGPoint(x: x + wide * 2, y: low - high * 0.25))
                    path.addQuadCurve(to: CGPoint(x: x, y: low), control: CGPoint(x: x - wide * 2, y: low - high * 0.25))
                }, with: .color(Color(hex: hex)))
            }
        }
    }
}

private struct MelachotEveBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MelachotEve
    let total: Int
    @State private var missed: MelachotDeed?
    @State private var shake: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            let columns = area.size.width > 620 ? round.deeds.count : 2, rows = stride(from: 0, to: round.deeds.count, by: columns).map { Array(round.deeds[$0..<min($0 + columns, round.deeds.count)]) }
            VStack(spacing: 10) {
                MelachotEvening(sunset: s.solved ? 1 : Double(round.finished.count) / (Double(round.works) + 0.6), lit: s.solved)
                    .frame(height: max(1, area.size.height * (columns == 2 ? 0.4 : 0.5))).clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityHidden(true)
                ForEach(rows, id: \.self) { row in HStack(spacing: 10) { ForEach(row.reversed(), id: \.self) { card($0) } } }
            }
        }
        .onAppear {
            s.begin(total: total, question: MelachotEve.question, source: "מה שאסור לעשות בשבת מסיימים קודם", hint: true)
            s.onNumber = { if round.deeds.indices.contains($0) { finish(round.deeds[$0]) } }
        }
    }

    private func card(_ deed: MelachotDeed) -> some View {
        let done = round.finished.contains(deed), fill = done ? "DDE8D5" : s.solved ? "FFE9A8" : s.hint && deed.early ? "FFD98A" : "FFFFFF"
        return Button { finish(deed) } label: {
            VStack(spacing: 2) {
                art(deed.picture).frame(maxHeight: 120)
                label(deed.rawValue, 19).lineLimit(1)
            }
            .opacity(done ? 0.45 : 1).padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(Color(hex: fill), in: RoundedRectangle(cornerRadius: 18))
            .overlay(alignment: .topLeading) { if done { label("✓", 34, Color(hex: "3E8E41")).padding(.leading, 10) } }
            .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(deed.rawValue) })).modifier(Shake(amount: missed == deed ? shake : 0)).accessibilityLabel(deed.rawValue).accessibilityIdentifier("deed-\(deed)")
    }

    private func finish(_ deed: MelachotDeed) {
        guard !s.solved else { return s.reader.preview(deed.rawValue) }
        s.dismissHint()
        var next = round
        let result = next.finish(deed)
        withAnimation(.easeInOut(duration: 1.2)) { round = next }
        if result == false {
            missed = deed
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MelachotEve.done : nil, missName: MelachotEve.waits) } else { s.reader.preview(deed.rawValue) }
    }
}

// MARK: - Sorting

struct MelachotSortBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MelachotSort
    let total: Int
    @State private var over: Int?
    @State private var picked: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    var body: some View {
        // Whole sentences take two lines.
        let pictured = round.cards.contains { $0.thing.picture != nil }, long = round.cards.contains { $0.thing.name.count > 13 }
        VStack(spacing: 10) {
            GeometryReader { area in
                let count = round.places.count, columns = area.size.width > 620 || count < 4 ? count : 2
                VStack(spacing: 10) {
                    ForEach(Array(stride(from: 0, to: count, by: columns)), id: \.self) { first in
                        HStack(spacing: 10) { ForEach(Array((first..<min(first + columns, count)).reversed()), id: \.self) { place($0) } }
                    }
                }
            }
            if !s.solved {
                PrayerHand(s: s, cards: Array(round.cards.indices), height: pictured ? 92 : long ? 72 : 58, narrow: round.cards.count > 4 ? 3 : 2, words: !pictured, space: "sort", name: { round.cards[$0].thing.name }, shown: { !round.placed.contains($0) }, lit: { picked == $0 },
                           shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) }, drop: { card, point in if let place = under(point) { put(card, place) } }, tap: { card in
                    picked = card
                    s.reader.preview(round.cards[card].thing.name)
                }) { card in
                    let thing = round.cards[card].thing
                    VStack(spacing: 0) {
                        if let picture = thing.picture { art(picture).frame(height: 52) }
                        label(thing.name, long || thing.picture != nil ? 16 : 19).lineLimit(long && !pictured ? 2 : 1).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "sort")
        .onAppear { s.begin(total: total, question: round.sorting.question, source: round.sorting.source, hint: true) }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func put(_ card: Int, _ place: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.put(card, in: place)
        if result == false {
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? round.sorting.done : nil, missName: round.sorting.miss) } else if round.placed.contains(card), let said = round.cards[card].thing.said { s.reader.preview(said) }
    }

    private func place(_ place: Int) -> some View {
        let thing = round.places[place], here = round.placed.filter { round.cards[$0].place == place }
        let right = picked.map { !round.placed.contains($0) && round.cards[$0].place == place } == true, lit = !s.solved && (over == place || (s.hint && right))
        // Whole phrases need a row of their own.
        let wide = round.cards.contains { $0.thing.said != nil } ? 1 : 2
        return Button {
            if let picked, !round.placed.contains(picked), !s.solved { put(picked, place) } else { s.reader.preview(thing.name) }
        } label: {
            VStack(spacing: 6) {
                if let picture = thing.picture { art(picture).frame(maxHeight: 130) }
                label(thing.name, 18).lineLimit(2)
                ForEach(Array(stride(from: 0, to: here.count, by: wide)), id: \.self) { first in
                    HStack(spacing: 5) { ForEach(Array(here[first..<min(first + wide, here.count)].reversed()), id: \.self) { chip(round.cards[$0].thing) } }
                }
            }
            .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(Color(hex: lit ? "FFC23C" : ["FFF0C2", "D9ECFB", "F9D9DF", "DDF0D3"][place]), in: RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(thing.name) })).modifier(Placed(space: "sort") { frames[place] = $0 })
        .accessibilityLabel(thing.name).accessibilityValue(here.map { round.cards[$0].thing.name }.joined(separator: ", ")).accessibilityIdentifier("place-\(place)")
    }

    @ViewBuilder private func chip(_ thing: MelachotThing) -> some View {
        if let picture = thing.picture, let said = thing.said {
            Button { s.reader.preview(said) } label: {
                HStack(spacing: 5) {
                    label(said, 15).lineLimit(2)
                    art(picture).frame(width: 32, height: 32)
                }
                .padding(.horizontal, 6).padding(.vertical, 3).background(.white, in: RoundedRectangle(cornerRadius: 12))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(said) }))
        } else if let picture = thing.picture { art(picture).padding(5).frame(width: 52, height: 52).background(.white, in: RoundedRectangle(cornerRadius: 12)) } else {
            label(thing.name, 17).lineLimit(2).padding(.horizontal, 9).padding(.vertical, 5).background(.white, in: RoundedRectangle(cornerRadius: 12))
        }
    }
}

// MARK: - The strawberries

private struct MelachotBorerBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MelachotBorer
    let total: Int
    @State private var held: Int?
    @State private var drag = CGSize.zero
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var plate = CGRect.zero

    private let source = "אוכל מתוך פסולת, ביד, סמוך לסעודה"

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let side = max(1, min(area.size.width, area.size.height * 1.5, 560)), cell = side * 0.18
                ZStack {
                    ZStack(alignment: .top) {
                        Ellipse().fill(Color(hex: "9C5A32")).padding(.top, side * 0.04)
                        Ellipse().fill(Color(hex: "D97F43")).padding(.bottom, side * 0.04)
                        Ellipse().fill(Color(hex: "FFF3D0")).padding(.top, side * 0.04).padding(.bottom, side * 0.093).padding(.horizontal, side * 0.05)
                    }
                    VStack(spacing: 6) {
                        ForEach(0..<2, id: \.self) { row in
                            HStack(spacing: 6) { ForEach(0..<4, id: \.self) { thing(row * 4 + $0).frame(width: cell, height: cell) } }.zIndex(held.map { $0 / 4 == row } == true ? 1 : 0)
                        }
                    }
                }
                .frame(width: side, height: side / 1.5).frame(width: area.size.width, height: area.size.height)
            }
            .modifier(Shake(amount: shake)).zIndex(1)
            if round.step < 2 && !s.solved {
                HStack(spacing: 12) { ForEach(round.options, id: \.self) { option($0) } }.frame(height: 150)
            } else {
                ZStack {
                    RoundedRectangle(cornerRadius: 75).fill(Color(hex: over ? "FFD35A" : "D9ECFB"))
                    art("plate_dairy")
                    HStack(spacing: 0) { ForEach(round.taken, id: \.self) { _ in art("strawberry").frame(width: 58, height: 58) } }
                }
                .frame(width: 300, height: 150).modifier(Placed(space: "borer") { plate = $0 }).accessibilityElement().accessibilityValue("\(round.taken.count)").accessibilityIdentifier("plate")
            }
        }
        .coordinateSpace(name: "borer")
        .onAppear { s.begin(total: total, question: MelachotBorer.questions[0], source: source, hint: true) }
    }

    private func option(_ right: Bool) -> some View {
        let first = round.step == 0
        let name = first ? (right ? MelachotBorer.beforeMeal : MelachotBorer.forLater) : right ? MelachotBorer.byHand : MelachotBorer.bySieve
        let picture = first ? (right ? "challah" : "moon") : right ? "hand" : "sieve"
        return Button {
            guard round.step < 2, !s.solved else { return }
            act({ $0.choose(right) }, MelachotBorer.misses[round.step])
            if right { s.ask(MelachotBorer.questions[round.step], source: source, after: name) }
        } label: {
            VStack(spacing: 2) {
                art(picture)
                label(name, 20).lineLimit(1)
            }
            .padding(8).frame(maxWidth: 280, maxHeight: .infinity).background(s.hint && right ? Color(hex: "FFD98A") : .white, in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).accessibilityLabel(name).accessibilityIdentifier("choose-\(right)")
    }

    @ViewBuilder private func thing(_ index: Int) -> some View {
        let fruit = round.bowl[index], name = fruit ? MelachotBorer.strawberry : MelachotBorer.leaf
        if round.taken.contains(index) { Color.clear } else {
            let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("borer")).onChanged { move in
                guard round.step == 2, !s.solved else { return }
                held = index
                drag = move.translation
                over = plate.contains(move.location)
            }.onEnded { move in
                guard held == index else { return }
                held = nil
                drag = .zero
                over = false
                if plate.contains(move.location) { take(index) }
            }
            Button { take(index) } label: {
                art(fruit ? "strawberry" : "leaves").padding(5).frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(RoundedRectangle(cornerRadius: 16).fill(s.hint && fruit && round.step == 2 ? Color(hex: "FFC23C") : Color.white.opacity(0.001)))
            }
            .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(name) })).teaches("card", !s.solved && round.step == 2 && fruit, (0.5, 0.5), (0.5, -1.2)).offset(held == index ? drag : .zero).zIndex(held == index ? 1 : 0)
            .accessibilityLabel(name).accessibilityIdentifier("bowl-\(index)")
        }
    }

    private func take(_ index: Int) {
        guard round.step == 2 else { return }
        act({ $0.take(index) }, MelachotBorer.misses[2])
    }

    private func act(_ change: (inout MelachotBorer) -> Bool?, _ miss: String) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = change(&round)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MelachotBorer.done : nil, missName: miss) }
    }
}
