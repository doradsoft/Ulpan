import SwiftUI

/// Something to look for with the glass. Keep everything here in sync with Compose.
enum GlassSign: CaseIterable {
    case hoof, cud, fin, scale, prey, toe, crop, gizzard, tradition

    var name: String {
        switch self {
        case .hoof: "פרסה שסועה"
        case .cud: "מעלה גרה"
        case .fin: "סנפיר"
        case .scale: "קשקשת"
        case .prey: "לא דורס"
        case .toe: "אצבע יתרה"
        case .crop: "זפק"
        case .gizzard: "קורקבן נקלף"
        case .tradition: "מסורת"
        }
    }

    func said(_ present: Bool) -> String {
        switch self {
        case .hoof: present ? "פרסה שסועה" : "אין פרסה שסועה"
        case .cud: present ? "מעלה גרה" : "לא מעלה גרה"
        case .fin: present ? "יש סנפיר" : "אין סנפיר"
        case .scale: present ? "יש קשקשת" : "אין קשקשת"
        case .prey: present ? "לא דורס" : "עוף דורס"
        case .toe: present ? "יש אצבע יתרה" : "אין אצבע יתרה"
        case .crop: present ? "יש זפק" : "אין זפק"
        case .gizzard: present ? "קורקבן נקלף" : "קורקבן לא נקלף"
        case .tradition: present ? "יש מסורת" : "אין מסורת"
        }
    }
}

/// Where a sign is on the picture, in parts of it from its top left, and what the glass shows there.
struct GlassMark: Equatable {
    let sign: GlassSign, x: CGFloat, y: CGFloat, present: Bool, closeup: String
}

enum GlassHome {
    case land, sea, shop, yard

    var source: String {
        switch self {
        case .land: "ויקרא י״א: מפרסת פרסה, שוסעת שסע ומעלת גרה"
        case .sea: "ויקרא י״א: סנפיר וקשקשת"
        case .shop: "משנה נידה ו׳: כל שיש לו קשקשת יש לו סנפיר"
        case .yard: "חולין ג׳ ו׳, והרמ״א: אוכלים רק עוף שיש עליו מסורת"
        }
    }
}

enum GlassCreature: String, CaseIterable {
    case cow = "פרה", sheep = "כבשה", goat = "עז", deer = "צבי", horse = "סוס", dog = "כלב", elephant = "פיל", cat = "חתול"
    case pig = "חזיר", camel = "גמל", hyrax = "שפן", rabbit = "ארנבת"
    case carp = "קרפיון", salmon = "סלמון", tilapia = "אמנון", shark = "כריש", octopus = "תמנון", crab = "סרטן"
    /// The fin was cut off, and only the scales can tell.
    case slice = "נתח דג"
    case rooster = "תרנגול", stranger = "עוף לא מוכר", eagle = "עיט"

    var picture: String {
        switch self {
        case .slice: "fish_slice"
        case .stranger: "bird_unknown"
        default: "\(self)"
        }
    }
    var home: GlassHome {
        switch self {
        case .carp, .salmon, .tilapia, .shark, .octopus, .crab: .sea
        case .slice: .shop
        case .rooster, .stranger, .eagle: .yard
        default: .land
        }
    }
    var marks: [GlassMark] {
        switch self {
        case .cow: [Self.split(0.43, 0.94), Self.cud(0.05, 0.34, true)]
        case .sheep: [Self.split(0.43, 0.95), Self.cud(0.23, 0.5, true)]
        case .goat: [Self.split(0.62, 0.95), Self.cud(0.1, 0.44, true)]
        case .deer: [Self.split(0.4, 0.97), Self.cud(0.12, 0.37, true)]
        case .horse: [Self.foot(0.48, 0.9, "sign_hoof_whole"), Self.cud(0.06, 0.45, false)]
        case .dog: [Self.foot(0.5, 0.94, "sign_paw"), Self.cud(0.4, 0.48, false)]
        case .elephant: [Self.foot(0.34, 0.94, "sign_foot_elephant"), Self.cud(0.24, 0.5, false)]
        case .cat: [Self.foot(0.45, 0.95, "sign_paw"), Self.cud(0.12, 0.38, false)]
        case .pig: [Self.split(0.42, 0.94), Self.cud(0.2, 0.6, false)]
        case .camel: [Self.foot(0.55, 0.94, "sign_foot_camel"), Self.cud(0.06, 0.28, true)]
        case .hyrax: [Self.foot(0.45, 0.92, "sign_paw"), Self.cud(0.1, 0.58, true)]
        case .rabbit: [Self.foot(0.4, 0.95, "sign_paw"), Self.cud(0.17, 0.53, true)]
        case .carp, .salmon, .tilapia: [GlassMark(sign: .fin, x: 0.57, y: 0.15, present: true, closeup: "sign_fin_yes"), GlassMark(sign: .scale, x: 0.63, y: 0.55, present: true, closeup: "sign_scale_yes")]
        case .shark: [GlassMark(sign: .fin, x: 0.7, y: 0.14, present: true, closeup: "sign_fin_yes"), GlassMark(sign: .scale, x: 0.45, y: 0.24, present: false, closeup: "sign_scale_skin")]
        case .octopus: [GlassMark(sign: .fin, x: 0.12, y: 0.52, present: false, closeup: "sign_fin_arm"), GlassMark(sign: .scale, x: 0.52, y: 0.42, present: false, closeup: "sign_scale_soft")]
        case .crab: [GlassMark(sign: .fin, x: 0.28, y: 0.2, present: false, closeup: "sign_fin_claw"), GlassMark(sign: .scale, x: 0.5, y: 0.68, present: false, closeup: "sign_scale_shell")]
        case .slice: [GlassMark(sign: .scale, x: 0.5, y: 0.42, present: true, closeup: "sign_scale_yes")]
        case .rooster: Self.bird(beak: (0.16, 0.27), crop: (0.24, 0.52), gizzard: (0.5, 0.6), toe: (0.47, 0.92), known: true)
        case .stranger: Self.bird(beak: (0.9, 0.25), crop: (0.76, 0.5), gizzard: (0.52, 0.6), toe: (0.55, 0.94), known: false)
        case .eagle: [GlassMark(sign: .prey, x: 0.22, y: 0.92, present: false, closeup: "sign_prey_yes"), Self.scroll(false)]
        }
    }
    var good: Bool { marks.allSatisfy(\.present) }
    var isBird: Bool { home == .yard }

    private static func split(_ x: CGFloat, _ y: CGFloat) -> GlassMark { GlassMark(sign: .hoof, x: x, y: y, present: true, closeup: "sign_hoof_split") }
    private static func foot(_ x: CGFloat, _ y: CGFloat, _ closeup: String) -> GlassMark { GlassMark(sign: .hoof, x: x, y: y, present: false, closeup: closeup) }
    private static func cud(_ x: CGFloat, _ y: CGFloat, _ present: Bool) -> GlassMark { GlassMark(sign: .cud, x: x, y: y, present: present, closeup: present ? "sign_cud_yes" : "sign_cud_no") }
    private static func scroll(_ known: Bool) -> GlassMark { GlassMark(sign: .tradition, x: 1.18, y: 0.82, present: known, closeup: known ? "sign_tradition_yes" : "sign_tradition_no") }

    /// The four signs of a kosher bird, and the scroll for whether it is known as one.
    private static func bird(beak: (CGFloat, CGFloat), crop: (CGFloat, CGFloat), gizzard: (CGFloat, CGFloat), toe: (CGFloat, CGFloat), known: Bool) -> [GlassMark] {
        [GlassMark(sign: .prey, x: beak.0, y: beak.1, present: true, closeup: "sign_prey_no"), GlassMark(sign: .toe, x: toe.0, y: toe.1, present: true, closeup: "sign_toe_yes"),
         GlassMark(sign: .crop, x: crop.0, y: crop.1, present: true, closeup: "sign_crop_yes"), GlassMark(sign: .gizzard, x: gizzard.0, y: gizzard.1, present: true, closeup: "sign_gizzard_yes"), scroll(known)]
    }
}

/// The glass goes over the animal and finds its signs, and then the animal is stamped.
struct GlassInspect {
    static let more = "בודקים עוד", allHere = "כל הסימנים כאן", finToo = "יש גם סנפיר!", kosher = "כשר", notKosher = "לא כשר", eaten = "אוכלים", notEaten = "לא אוכלים"
    /// How near the glass has to come, as a part of the picture.
    static let reach: CGFloat = 0.13

    let creature: GlassCreature
    /// Small stars twinkle where a sign waits.
    let stars: Bool
    private(set) var found = Set<GlassSign>()

    init(_ creature: GlassCreature, stars: Bool = false) {
        self.creature = creature
        self.stars = stars
    }

    var question: String { creature == .slice ? "רק נתח. הדג כשר?" : "בודקים סימנים" }
    var done: String { creature == .slice ? Self.finToo : stamp(creature.good) }

    func stamp(_ good: Bool) -> String { creature.isBird ? good ? Self.eaten : Self.notEaten : good ? Self.kosher : Self.notKosher }

    /// One missing sign is enough to tell, and so are scales, because whatever has scales has a fin.
    var known: Bool { found.count == creature.marks.count || found.contains(.scale) || lacking != nil }
    private var lacking: GlassMark? { creature.marks.first { found.contains($0.sign) && !$0.present } }

    mutating func find(_ sign: GlassSign) { found.insert(sign) }

    /// What is wrong with the stamp, or nothing when it is right.
    func press(_ good: Bool) -> String? {
        guard known else { return Self.more }
        guard good != creature.good else { return nil }
        return lacking.map { $0.sign.said(false) } ?? Self.allHere
    }
}

/// An egg, how it looks and what it has inside.
enum GlassEgg: String, CaseIterable {
    case good, round, sharp, swapped

    var picture: String { "egg_\(rawValue)" }
    var fault: String? {
        switch self {
        case .good: nil
        case .round, .sharp: "הקצוות שווים"
        case .swapped: "החלמון בחוץ"
        }
    }
}

/// The glass shows the inside of eggs. The ones with both signs go to the basket.
struct GlassEggs {
    static let question = "לאילו ביצים יש סימנים?", done = "מצאנו!"

    let eggs: [GlassEgg]
    private(set) var taken = [Int]()

    init() {
        let good = Int.random(in: 2...3)
        eggs = (Array(repeating: .good, count: good) + [GlassEgg.round, .sharp, .swapped, .swapped].prefix(6 - good)).shuffled()
    }

    var needed: Int { eggs.filter { $0 == .good }.count }

    mutating func take(_ index: Int) -> Bool? {
        guard !taken.contains(index) else { return nil }
        guard eggs[index].fault == nil else { return false }
        taken.append(index)
        return taken.count == needed ? true : nil
    }
}

/// The rounds in which cards are sorted.
enum GlassSort {
    private static func sort(_ question: String, _ source: String, _ places: [MelachotThing], _ cards: [[MelachotThing]]) -> MelachotSort {
        MelachotSort(MelachotSorting(question: question, source: source, done: "הכול במקום!", miss: "לא לשם"), places, cards.indices.flatMap { i in cards[i].map { MelachotCard(thing: $0, place: i) } })
    }

    private static func thing(_ creature: GlassCreature) -> MelachotThing { MelachotThing(creature.rawValue, creature.picture) }

    /// The Torah names four animals with one sign only.
    static func oneSign() -> MelachotSort {
        sort("אילו סימנים יש?", "ויקרא י״א: ארבעה עם סימן אחד", [MelachotThing("שני הסימנים", "sign_ok"), MelachotThing("רק פרסה שסועה", "sign_hoof_split"), MelachotThing("רק מעלה גרה", "sign_cud_yes")],
             [[GlassCreature.cow, .sheep, .goat, .deer].shuffled().prefix(2).map(thing), [thing(.pig)], [GlassCreature.camel, .hyrax, .rabbit].map(thing)])
    }

    static func birds() -> MelachotSort {
        sort("איזה עוף כשר?", "העופות הטמאים כתובים בתורה, והכשרים ידועים במסורת", [MelachotThing("כשר במסורת", "sign_tradition_yes"), MelachotThing("עוף טמא", "sign_prey_yes")],
             [[thing(.rooster), MelachotThing("יונה", "dove"), MelachotThing("אווז", "goose")], [thing(.eagle), MelachotThing("עורב", "raven"), MelachotThing("ינשוף", "owl")]])
    }

    /// What comes from an animal is like the animal, and honey comes from the flowers.
    static func products() -> MelachotSort {
        sort("מה כשר?", "היוצא מן הטמא טמא. הדבש בא מהפרחים, בכורות ה׳–ז׳", [MelachotThing(GlassInspect.kosher, "sign_ok"), MelachotThing(GlassInspect.notKosher, "sign_bad")],
             [[MelachotThing("חלב עיזים", "goat"), MelachotThing("ביצת תרנגולת", "egg"), MelachotThing("דבש דבורים", "honey")], [MelachotThing("חלב גמלים", "camel"), MelachotThing("חלב סוסות", "horse"), MelachotThing("ביצת עיט", "eagle")]])
    }
}

enum GlassTask {
    case inspect(GlassInspect), eggs(GlassEggs), sort(MelachotSort)

    var key: String {
        switch self {
        case .inspect(let round): round.creature.rawValue
        case .eggs(let round): "\(round.eggs)"
        case .sort(let round): round.cards.map(\.thing.name).joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [GlassTask] {
        func inspect(_ creature: GlassCreature, stars: Bool = false) -> GlassTask { .inspect(GlassInspect(creature, stars: stars)) }
        switch level {
        case .baby, .little:
            let good = [GlassCreature.cow, .sheep, .goat, .deer].shuffled(), bad = [GlassCreature.horse, .dog, .elephant, .cat].shuffled()
            let land = [good[0], bad[0], Bool.random() ? good[1] : bad[1]].shuffled()
            let sea = [[GlassCreature.carp, .salmon, .tilapia].shuffled()[0], [GlassCreature.shark, .octopus, .crab].shuffled()[0]].shuffled()
            return [land[0], sea[0], land[1], sea[1], land[2]].map { inspect($0, stars: true) }
        case .big:
            let two = [GlassCreature.pig, [GlassCreature.camel, .hyrax, .rabbit].shuffled()[0]].shuffled()
            return [inspect(two[0], stars: true), .sort(GlassSort.birds()), inspect(.slice), inspect(two[1]), .sort(GlassSort.oneSign())]
        case .teen:
            let three = [GlassCreature.rooster, .stranger, .eagle].shuffled()
            return [inspect(three[0]), .eggs(GlassEggs()), inspect(three[1]), .sort(GlassSort.products()), inspect(three[2])]
        }
    }
}

struct SignsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [GlassTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "KOSHER_SIGNS:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    GlassTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: GlassTask) -> some View {
        switch task {
        case .inspect(let round): GlassInspectBoard(s: s, round: round, total: rounds.count)
        case .eggs(let round): GlassEggsBoard(s: s, round: round, total: rounds.count)
        case .sort(let round): MelachotSortBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

private let green = Color(hex: "5FAE4B"), red = Color(hex: "D9544A"), glow = Color(hex: "FFC23C")

// MARK: - Drawing

private enum GlassDrawing {
    static func put(_ name: String, _ frame: CGRect, in ctx: GraphicsContext) {
        if let image = Art.load("object_\(name)") { ctx.draw(Image(uiImage: image), in: frame) }
    }

    static func circle(_ middle: CGPoint, _ radius: CGFloat) -> Path { Path(ellipseIn: CGRect(x: middle.x - radius, y: middle.y - radius, width: radius * 2, height: radius * 2)) }

    /// A green V or a red X.
    static func verdict(_ middle: CGPoint, _ radius: CGFloat, _ good: Bool, in ctx: GraphicsContext) {
        ctx.fill(circle(middle, radius * 1.15), with: .color(.white))
        ctx.fill(circle(middle, radius), with: .color(good ? green : red))
        func line(_ points: [(CGFloat, CGFloat)]) {
            ctx.stroke(Path { path in path.addLines(points.map { CGPoint(x: middle.x + $0.0 * radius, y: middle.y + $0.1 * radius) }) }, with: .color(.white), style: StrokeStyle(lineWidth: radius * 0.26, lineCap: .round, lineJoin: .round))
        }
        if good {
            line([(-0.45, 0.05), (-0.12, 0.38), (0.48, -0.32)])
        } else {
            line([(-0.36, -0.36), (0.36, 0.36)])
            line([(0.36, -0.36), (-0.36, 0.36)])
        }
    }

    /// A small star that twinkles where a sign waits.
    static func star(_ middle: CGPoint, _ radius: CGFloat, _ alpha: Double, in context: GraphicsContext) {
        var ctx = context
        ctx.opacity = alpha
        let star = Path { path in
            path.addLines((0..<10).map { i in
                let angle = CGFloat(i * 36 - 90) * .pi / 180, far = radius * (i % 2 == 0 ? 1 : 0.48)
                return CGPoint(x: middle.x + cos(angle) * far, y: middle.y + sin(angle) * far)
            })
            path.closeSubpath()
        }
        ctx.stroke(star, with: .color(Color(hex: "B57A00")), style: StrokeStyle(lineWidth: radius * 0.35, lineJoin: .round))
        ctx.fill(star, with: .color(Color(hex: "FFE27A")))
    }

    /// The way of the glass when it shows that it moves, from its place and back to it.
    static func tour(_ glass: CGPoint, _ size: CGSize) -> [CGPoint] {
        let from = CGPoint(x: size.width * glass.x, y: size.height * glass.y), high = CGPoint(x: size.width * 0.5, y: size.height * 0.36)
        return [from, high, CGPoint(x: size.width * (0.5 + (0.5 - glass.x) * 0.6), y: size.height * 0.6), high, from]
    }

    /// The glass itself. `through` draws what is under it, inside its circle.
    static func glass(_ middle: CGPoint, _ size: CGSize, in ctx: GraphicsContext, through: (GraphicsContext, CGFloat) -> Void) {
        let radius = min(110, max(56, min(size.width, size.height) * 0.2))
        ctx.stroke(Path { path in
            path.move(to: CGPoint(x: middle.x + radius * 0.7, y: middle.y + radius * 0.7))
            path.addLine(to: CGPoint(x: middle.x + radius * 1.45, y: middle.y + radius * 1.45))
        }, with: .color(Color(hex: "8A5A34")), style: StrokeStyle(lineWidth: radius * 0.24, lineCap: .round))
        var inside = ctx
        inside.clip(to: circle(middle, radius))
        through(inside, radius)
        ctx.stroke(Path { $0.addArc(center: middle, radius: radius * 0.8, startAngle: .degrees(200), endAngle: .degrees(260), clockwise: false) }, with: .color(.white.opacity(0.53)), style: StrokeStyle(lineWidth: radius * 0.07, lineCap: .round))
        ctx.stroke(circle(middle, radius), with: .color(Color(hex: "3F4757")), lineWidth: radius * 0.12)
    }

    /// The same drawing, larger around `middle`.
    static func larger(_ ctx: GraphicsContext, _ middle: CGPoint, by scale: CGFloat) -> GraphicsContext {
        var big = ctx
        big.translateBy(x: middle.x, y: middle.y)
        big.scaleBy(x: scale, y: scale)
        big.translateBy(x: -middle.x, y: -middle.y)
        return big
    }

    static func backdrop(_ home: GlassHome, _ size: CGSize, _ clock: Double, in ctx: GraphicsContext) {
        let floor = size.height * 0.74, w = size.width, h = size.height, all = Path(CGRect(origin: .zero, size: size))
        func rect(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, _ hex: String, _ corner: CGFloat = 0) {
            ctx.fill(Path(roundedRect: CGRect(x: x, y: y, width: max(0, width), height: max(0, height)), cornerRadius: corner), with: .color(Color(hex: hex)))
        }
        func oval(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, _ hex: String) { ctx.fill(Path(ellipseIn: CGRect(x: x, y: y, width: width, height: height)), with: .color(Color(hex: hex))) }
        func sky(_ top: String, _ bottom: String) { ctx.fill(all, with: .linearGradient(Gradient(colors: [Color(hex: top), Color(hex: bottom)]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h))) }
        switch home {
        case .land, .yard:
            sky("9FDCF7", "E8F8FE")
            oval(-w * 0.2, floor - h * 0.14, w * 0.8, h * 0.5, "B4DB94")
            oval(w * 0.4, floor - h * 0.1, w * 0.9, h * 0.5, "A3D181")
            rect(0, floor, w, h - floor, "8CC66B")
            if home == .yard {
                for i in 0...14 { rect(w * CGFloat(i) / 14 - 5, floor - h * 0.16, 10, h * 0.2, "E8CFA6", 5) }
                rect(0, floor - h * 0.09, w, 8, "D8B984")
            }
        case .sea:
            sky("8AD4F0", "3E8FC4")
            oval(-w * 0.1, h * 0.88, w * 1.2, h * 0.4, "EBD9A8")
            for i in 0..<9 {
                let up = CGFloat((clock * 0.07 + Double(i) * 0.37).truncatingRemainder(dividingBy: 1)), x = CGFloat((Double(i) * 0.23 + 0.06).truncatingRemainder(dividingBy: 1))
                ctx.fill(circle(CGPoint(x: w * x, y: h * (1 - up)), CGFloat(4 + i % 3 * 3)), with: .color(.white.opacity(0.4)))
            }
        case .shop:
            rect(0, 0, w, h, "E3F1F6")
            for x in 0..<8 { for y in 0..<6 where (x + y) % 2 == 0 { rect(w * CGFloat(x) / 8, floor * CGFloat(y) / 6, w / 8, floor / 6, "D3E7EF") } }
            rect(0, floor, w, h - floor, "B98A5E")
            rect(0, floor, w, 8, "9C6F45")
        }
    }
}

// MARK: - The animal

private struct GlassInspectBoard: View {
    @ObservedObject var s: GameSession
    @State var round: GlassInspect
    let total: Int
    @Environment(\.teacher) private var teacher
    /// The middle of the glass, in parts of the scene.
    @State private var glass = CGPoint(x: 0.22, y: 0.2)
    @State private var near: GlassMark?
    @State private var since = Date.distantPast
    @State private var over = false
    @State private var scene = CGRect.zero
    @State private var shake: CGFloat = 0
    @State private var fallen = false

    private var creature: GlassCreature { round.creature }
    private var scrolled: Bool { creature.marks.contains { $0.sign == .tradition } }

    var body: some View {
        VStack(spacing: 8) {
            GeometryReader { area in
                TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(size, time.date, area.frame(in: .global).origin, in: ctx) } }
                    .contentShape(Rectangle())
                    // At first the glass moves by itself with a hand, and comes back.
                    .teaches("glass", !s.solved) { GlassDrawing.tour(glass, $0) }
                    .gesture(DragGesture(minimumDistance: 0).onChanged { move($0.location, area.size) })
                    .accessibilityElement().accessibilityLabel(creature.rawValue).accessibilityIdentifier("glass")
            }
            .overlay(alignment: .topTrailing) {
                Button { s.reader.preview(creature.rawValue) } label: { label(creature.rawValue, 20).padding(.horizontal, 12).padding(.vertical, 5).background(.white, in: RoundedRectangle(cornerRadius: 12)) }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(creature.rawValue) })).padding(10)
            }
            .overlay { if over && !s.solved { glow.opacity(0.33).allowsHitTesting(false) } }
            .overlay {
                if s.solved {
                    imprint(creature.good, 46).background(.white.opacity(0.8), in: RoundedRectangle(cornerRadius: 14)).rotationEffect(.degrees(-12)).scaleEffect(fallen ? 1 : 2.4).allowsHitTesting(false)
                        .onAppear { withAnimation(.spring(response: 0.35, dampingFraction: 0.55)) { fallen = true } }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).modifier(Placed(space: "signs") { scene = $0 })
            checks
            if !s.solved {
                PrayerHand(s: s, cards: [true, false], height: 84, endless: true, space: "signs", name: { round.stamp($0) }, shown: { _ in true }, lit: { s.hint && round.known && $0 == creature.good }, shake: { _ in shake },
                           hover: { point in over = point.map { scene.contains($0) } ?? false }, drop: { good, point in if scene.contains(point) { press(good) } }, tap: { press($0) }) { good in imprint(good, 26).rotationEffect(.degrees(-5)) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "signs")
        .onAppear { s.begin(total: total, question: round.question, source: creature.home.source, hint: true, narration: [say(creature.rawValue)]) }
    }

    /// What the rubber stamp leaves.
    private func imprint(_ good: Bool, _ size: CGFloat) -> some View {
        label(round.stamp(good), size, good ? green : red).lineLimit(1).padding(.horizontal, 16).padding(.vertical, 6).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(good ? green : red, lineWidth: 4))
    }

    private var checks: some View {
        let marks = creature.marks, columns = marks.count > 3 ? 3 : 2
        return VStack(spacing: 8) {
            ForEach(Array(stride(from: 0, to: marks.count, by: columns)), id: \.self) { first in
                HStack(spacing: 8) { ForEach(Array((first..<min(first + columns, marks.count)).reversed()), id: \.self) { check(marks[$0]) } }
            }
        }
    }

    private func check(_ mark: GlassMark) -> some View {
        let seen = round.found.contains(mark.sign), said = seen ? mark.sign.said(mark.present) : mark.sign.name
        return Button { s.reader.preview(said) } label: {
            HStack(spacing: 6) {
                label(mark.sign.name, 16).lineLimit(2)
                Canvas { ctx, size in
                    let middle = CGPoint(x: size.width / 2, y: size.height / 2)
                    if seen { GlassDrawing.verdict(middle, 13, mark.present, in: ctx) } else { ctx.stroke(GlassDrawing.circle(middle, 13), with: .color(Color(hex: "CFC6B2")), lineWidth: 3) }
                }
                .frame(width: 32, height: 32)
            }
            .padding(.horizontal, 8).frame(maxWidth: .infinity).frame(height: 50).background(.white, in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(said) })).accessibilityLabel(said).accessibilityIdentifier("sign-\(mark.sign)")
    }

    private func frame(_ size: CGSize) -> CGRect {
        let picture = Art.load("object_\(creature.picture)")?.size ?? CGSize(width: 1, height: 1), room: CGFloat = scrolled ? 1.4 : 1
        let part = min(size.width * 0.88 / (max(1, picture.width) * room), size.height * 0.82 / max(1, picture.height))
        let width = picture.width * part, height = picture.height * part
        return CGRect(x: (size.width - width * room) / 2, y: (size.height - height) / 2 + size.height * 0.04, width: width, height: height)
    }

    private func at(_ mark: GlassMark, _ frame: CGRect) -> CGPoint { CGPoint(x: frame.minX + frame.width * mark.x, y: frame.minY + frame.height * mark.y) }

    private func move(_ point: CGPoint, _ size: CGSize) {
        guard !s.solved, size.width > 0, size.height > 0 else { return }
        glass = CGPoint(x: min(1, max(0, point.x / size.width)), y: min(1, max(0, point.y / size.height)))
        let frame = frame(size)
        func away(_ mark: GlassMark) -> CGFloat {
            let here = at(mark, frame)
            return hypot(here.x - point.x, here.y - point.y)
        }
        let here = creature.marks.min { away($0) < away($1) }.flatMap { away($0) < max(frame.width, frame.height) * GlassInspect.reach ? $0 : nil }
        if let here, here != near {
            s.dismissHint()
            round.find(here.sign)
            since = Date()
            s.reader.preview(here.sign.said(here.present))
        }
        near = here
    }

    /// `corner` is where the scene is on the screen.
    private func draw(_ size: CGSize, _ date: Date, _ corner: CGPoint, in ctx: GraphicsContext) {
        draw(scene: size, date, in: ctx)
        guard !s.solved else { return }
        let shown = teacher?.finger("glass", date)
        let middle = shown.map { CGPoint(x: $0.x - corner.x, y: $0.y - corner.y) } ?? CGPoint(x: glass.x * size.width, y: glass.y * size.height)
        GlassDrawing.glass(middle, size, in: ctx) { inside, radius in
            if let near {
                let time = max(0, date.timeIntervalSince(since)), half = radius * CGFloat(1 - 0.6 * exp(-9 * time) * cos(14 * time))
                inside.fill(GlassDrawing.circle(middle, radius), with: .color(.white))
                GlassDrawing.put(near.closeup, CGRect(x: middle.x - half, y: middle.y - half, width: half * 2, height: half * 2), in: inside)
            } else { draw(scene: size, date, in: GlassDrawing.larger(inside, middle, by: 1.6)) }
        }
    }

    private func draw(scene size: CGSize, _ date: Date, in ctx: GraphicsContext) {
        let clock = moment(date), frame = frame(size)
        GlassDrawing.backdrop(creature.home, size, clock, in: ctx)
        GlassDrawing.put(creature.picture, frame, in: ctx)
        for mark in creature.marks {
            let middle = at(mark, frame)
            if mark.sign == .tradition {
                let side = frame.width * 0.32
                GlassDrawing.put("scroll_rolled", CGRect(x: middle.x - side / 2, y: middle.y - side / 2, width: side, height: side), in: ctx)
            }
            if round.found.contains(mark.sign) { GlassDrawing.verdict(middle, 13, mark.present, in: ctx) }
            else if s.hint && !s.solved { ctx.stroke(GlassDrawing.circle(middle, 22 + 5 * CGFloat(sin(clock * 5))), with: .color(glow), lineWidth: 5) }
            else if round.stars && !s.solved {
                let beat = CGFloat(sin(clock * 4 + Double(mark.x) * 9))
                GlassDrawing.star(middle, 11 + 3 * beat, 0.75 + 0.25 * Double(beat), in: ctx)
            }
        }
    }

    private func press(_ good: Bool) {
        guard !s.solved else { return }
        s.dismissHint()
        if let fault = round.press(good) {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
            s.answer(false, completionName: nil, missName: fault)
        } else { s.answer(true, completionName: round.done, missName: round.done) }
    }
}

// MARK: - The eggs

private struct GlassEggsBoard: View {
    @ObservedObject var s: GameSession
    @State var round: GlassEggs
    let total: Int
    @State private var glass = CGPoint(x: 0.8, y: 0.5)
    @Environment(\.teacher) private var teacher
    @State private var shake: CGFloat = 0

    private var moved: [Int] { s.solved ? round.eggs.indices.filter { round.eggs[$0] == .good } : round.taken }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                ZStack {
                    TimelineView(.animation(minimumInterval: 1 / 30, paused: s.solved)) { time in Canvas { ctx, size in
                        draw(size, open: false, in: ctx)
                        guard !s.solved else { return }
                        let corner = area.frame(in: .global).origin
                        let middle = teacher?.finger("glass", time.date).map { CGPoint(x: $0.x - corner.x, y: $0.y - corner.y) } ?? CGPoint(x: glass.x * size.width, y: glass.y * size.height)
                        GlassDrawing.glass(middle, size, in: ctx) { inside, _ in draw(size, open: true, in: GlassDrawing.larger(inside, middle, by: 1.15)) }
                    } }
                    .modifier(Shake(amount: shake)).accessibilityHidden(true)
                    // Under the finger there is an egg to tap, and a longer way moves the glass.
                    if !s.solved {
                        VStack(spacing: 0) {
                            ForEach([0, 3], id: \.self) { first in HStack(spacing: 0) { ForEach([2, 1, 0], id: \.self) { egg(first + $0, area.size) } } }
                        }
                    }
                }
                .contentShape(Rectangle())
                .teaches("glass", !s.solved) { GlassDrawing.tour(glass, $0) }
                .simultaneousGesture(DragGesture(minimumDistance: 6).onChanged { move in
                    guard area.size.width > 0, area.size.height > 0 else { return }
                    s.dismissHint()
                    glass = CGPoint(x: min(1, max(0, move.location.x / area.size.width)), y: min(1, max(0, move.location.y / area.size.height)))
                })
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            HStack(spacing: 6) {
                ForEach(0..<round.needed, id: \.self) { i in
                    ZStack {
                        Capsule().fill(Color(hex: "F1E6D0"))
                        if i < moved.count { art("egg_good").padding(4) }
                    }
                    .frame(width: 70, height: 84)
                }
            }
            .frame(maxWidth: .infinity).frame(height: 110).background(.white, in: RoundedRectangle(cornerRadius: 24)).accessibilityHidden(true)
        }
        .onAppear {
            s.begin(total: total, question: GlassEggs.question, source: "קצה חד וקצה עגול, וחלמון בפנים. צריך גם לדעת מאיזה עוף, יו״ד פ״ו", hint: true)
            s.onNumber = { if round.eggs.indices.contains($0) { take($0) } }
        }
    }

    private func egg(_ i: Int, _ size: CGSize) -> some View {
        Button { take(i) } label: { Color.white.opacity(0.001).frame(width: size.width / 3 * 0.62, height: size.height / 2 * 0.62) }
            .buttonStyle(AnswerStyle(preview: {})).allowsHitTesting(!round.taken.contains(i)).frame(maxWidth: .infinity, maxHeight: .infinity).accessibilityLabel("\(i + 1)").accessibilityIdentifier("egg-\(i)")
    }

    private func draw(_ size: CGSize, open: Bool, in ctx: GraphicsContext) {
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "FFE9C2"), Color(hex: "F6CE8E")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
        let wide = size.width / 3, tall = size.height / 2, high = min(tall * 0.78, wide * 0.9)
        for i in round.eggs.indices where !moved.contains(i) {
            let middle = CGPoint(x: wide * (2.5 - CGFloat(i % 3)), y: tall * (CGFloat(i / 3) + 0.5))
            ctx.fill(Path(ellipseIn: CGRect(x: middle.x - high * 0.32, y: middle.y + high * 0.4, width: high * 0.64, height: high * 0.14)), with: .color(.black.opacity(0.2)))
            if s.hint && !s.solved && round.eggs[i] == .good { ctx.fill(GlassDrawing.circle(middle, high * 0.6), with: .color(glow.opacity(0.6))) }
            GlassDrawing.put(round.eggs[i].picture + (open ? "_in" : ""), CGRect(x: middle.x - high * 5 / 12, y: middle.y - high / 2, width: high * 5 / 6, height: high), in: ctx)
        }
    }

    private func take(_ i: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.take(i)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? GlassEggs.done : nil, missName: round.eggs[i].fault ?? GlassEggs.done) }
    }
}
