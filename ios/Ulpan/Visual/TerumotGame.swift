import SwiftUI

/// Who gets a gift, or where it is eaten. Keep in sync with Compose.
enum HarvestTaker: String, CaseIterable {
    case kohen = "כוהן", levi = "לוי", poor = "עני", jerusalem = "ירושלים"

    var picture: String {
        switch self {
        case .kohen: "kohen"
        case .levi: "levi"
        case .poor: "poor_man"
        case .jerusalem: "jerusalem"
        }
    }
}

/// The gifts from a harvest of the Land of Israel, in the order of their separation.
enum HarvestGift: String, CaseIterable {
    case terumah = "תרומה גדולה", first = "מעשר ראשון", ofFirst = "תרומת מעשר", second = "מעשר שני", poor = "מעשר עני"

    var taker: HarvestTaker {
        switch self {
        case .terumah, .ofFirst: .kohen
        case .first: .levi
        case .second: .jerusalem
        case .poor: .poor
        }
    }

    /// Its part of about a hundred fruits.
    var size: Int {
        switch self {
        case .terumah: 2
        case .first: 10
        case .ofFirst: 1
        case .second, .poor: 9
        }
    }
}

/// What a year of the seven asks for after the first tithe.
enum HarvestKind: String, CaseIterable {
    case second = "מעשר שני", poor = "מעשר עני", free = "שמיטה: הפקר"

    var picture: String { self == .second ? "jerusalem" : self == .poor ? "poor_man" : "sprout" }
    var hex: String { self == .second ? "E3B04B" : self == .poor ? "5AA469" : "8E7CC3" }
}

/// The seven years.
enum HarvestYear: String, CaseIterable {
    case one = "שנה ראשונה", two = "שנה שנייה", three = "שנה שלישית", four = "שנה רביעית", five = "שנה חמישית", six = "שנה שישית", seven = "שנה שביעית"

    var index: Int { Self.allCases.firstIndex(of: self)! }
    var letter: String { ["א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ז׳"][index] }
    var kind: HarvestKind {
        switch self {
        case .three, .six: .poor
        case .seven: .free
        default: .second
        }
    }
}

/// One pile of `total` fruits, of which `need` go to the `taker`.
struct HarvestShare {
    let total, need: Int
    let name, part: String
    let taker: HarvestTaker

    static func first(_ total: Int) -> HarvestShare { HarvestShare(total: total, need: total / 10, name: HarvestGift.first.rawValue, part: "אחד מעשרה", taker: .levi) }
    /// What the sages measured for a generous, a middling and a grudging eye.
    static let eyes = [
        HarvestShare(total: 120, need: 3, name: "עין יפה", part: "אחד מארבעים", taker: .kohen),
        HarvestShare(total: 100, need: 2, name: "עין בינונית", part: "אחד מחמישים", taker: .kohen),
        HarvestShare(total: 120, need: 2, name: "עין רעה", part: "אחד משישים", taker: .kohen),
    ]
}

/// What is done today in a kitchen.
enum KitchenDeed: String, CaseIterable {
    case cut = "חותכים יותר ממאית", bless = "ברכה", say = "נוסח ההפרשה", redeem = "פודים על מטבע", give = "נותנים לעני", wrap = "עוטפים בכבוד"

    var picture: String {
        switch self {
        case .cut: "kitchen_knife"
        case .bless: "siddur"
        case .say: "notebook"
        case .redeem: "coin"
        case .give: "poor_man"
        case .wrap: "wrapped"
        }
    }
}

/// A basket in the kitchen: the year, and whether anything was already separated.
enum KitchenBasket: String, CaseIterable {
    case sureSecond = "טבל ודאי, שנה ראשונה", surePoor = "טבל ודאי, שנה שלישית", doubt = "ספק טבל, שנה שנייה"

    var deeds: [KitchenDeed] {
        switch self {
        case .sureSecond: [.cut, .bless, .say, .redeem, .wrap]
        case .surePoor: [.cut, .bless, .say, .give, .wrap]
        case .doubt: [.cut, .say, .redeem, .wrap]
        }
    }

    /// A deed that does not belong to it, and why.
    var extra: KitchenDeed { self == .sureSecond ? .give : self == .surePoor ? .redeem : .bless }
    var reason: String { self == .sureSecond ? "השנה מעשר שני" : self == .surePoor ? "השנה מעשר עני" : "בספק בלי ברכה" }

    /// Whether `deed` may be done after `past`. The last deeds may change places.
    func fits(_ deed: KitchenDeed, _ past: [KitchenDeed]) -> Bool {
        guard let at = deeds.firstIndex(of: deed), let say = deeds.firstIndex(of: .say) else { return false }
        return deeds.prefix(min(at, say + 1)).allSatisfy(past.contains)
    }
}

enum HarvestDuty: String, CaseIterable {
    case blessed = "מפרישים בברכה", unsure = "מפרישים בלי ברכה", exempt = "פטור"

    var hex: String { self == .blessed ? "4BA35A" : self == .unsure ? "E0A02B" : "6D8FB3" }
}

enum Produce: String, CaseIterable {
    case oranges = "תפוזים מהשרון", tomatoes = "עגבניות מהגליל", pomegranates = "רימונים מיהודה", cucumbers = "ספק אם הופרש", pears = "לא ידוע אם הופרש"
    case apples = "תפוחים מצרפת", bananas = "בננות מאקוודור", grapes = "ענבים של שמיטה"

    var picture: String {
        switch self {
        case .oranges: "orange"
        case .tomatoes: "tomato"
        case .pomegranates: "pomegranate"
        case .cucumbers: "cucumber"
        case .pears: "pear"
        case .apples: "apple"
        case .bananas: "banana"
        case .grapes: "grapes"
        }
    }

    var duty: HarvestDuty {
        switch self {
        case .oranges, .tomatoes, .pomegranates: .blessed
        case .cucumbers, .pears: .unsure
        case .apples, .bananas, .grapes: .exempt
        }
    }

    var reason: String {
        switch duty {
        case .blessed: "גדל בארץ ישראל"
        case .unsure: "יש ספק"
        case .exempt: self == .grapes ? "שמיטה היא הפקר" : "גדל בחוץ לארץ"
        }
    }
}

/// Every gift goes to whoever gets it. An `ordered` round also keeps the order of the separation.
struct HarvestGiving {
    static let question = "למי נותנים?", notTheirs = "זה לא שלו", done = "הכול הגיע!"

    let ordered: Bool
    let gifts: [HarvestGift]
    let cards: [HarvestGift]
    private(set) var placed = [HarvestGift]()

    init(_ last: HarvestGift, ordered: Bool) {
        self.ordered = ordered
        gifts = [.terumah, .first, .ofFirst, last]
        cards = gifts.shuffled()
    }

    var takers: [HarvestTaker] { [.kohen, .levi, gifts[3].taker] }
    var next: HarvestGift? { gifts.first { !placed.contains($0) } }

    mutating func give(_ gift: HarvestGift, to taker: HarvestTaker) -> Bool? {
        guard !placed.contains(gift) else { return nil }
        guard !ordered || next == gift, gift.taker == taker else { return false }
        placed.append(gift)
        return placed.count == gifts.count ? true : nil
    }
}

/// The wheel of the seven years. Each kind of year is painted where it belongs.
struct HarvestWheel {
    static let question = "איזה מעשר בכל שנה?", otherYear = "לא בשנה הזאת", done = "הגלגל מלא!"

    let cards = HarvestKind.allCases.shuffled()
    private(set) var painted = Set<HarvestYear>()

    func left(_ kind: HarvestKind) -> Int { HarvestYear.allCases.filter { $0.kind == kind && !painted.contains($0) }.count }

    mutating func paint(_ year: HarvestYear, _ kind: HarvestKind) -> Bool? {
        guard !painted.contains(year) else { return nil }
        guard year.kind == kind else { return false }
        painted.insert(year)
        return painted.count == HarvestYear.allCases.count ? true : nil
    }
}

/// Fruits lie in a crate, and a finger that passes over them marks as many as belong to a gift.
struct HarvestCount {
    static let question = "כמה מפרישים?", tooMany = "יותר מדי"

    let shares: [HarvestShare]
    private(set) var at = 0
    private(set) var marked = Set<Int>()

    init(_ shares: [HarvestShare]) { self.shares = shares }

    var now: HarvestShare { shares[min(at, shares.count - 1)] }

    mutating func mark(_ fruit: Int) { if at < shares.count, (0..<now.total).contains(fruit) { marked.insert(fruit) } }
    mutating func unmark(_ fruit: Int) { marked.remove(fruit) }

    /// The finger was lifted. Too few fruits wait for more.
    mutating func rest() -> Bool? {
        guard at < shares.count, marked.count >= now.need else { return nil }
        let right = marked.count == now.need
        marked = []
        guard right else { return false }
        at += 1
        return at == shares.count ? true : nil
    }
}

/// What is done today with a basket in a kitchen, deed after deed.
struct KitchenSeparation {
    static let question = "מה עושים עכשיו?", ready = "מותר לאכול!"

    let basket: KitchenBasket
    let cards: [KitchenDeed]
    private(set) var done = [KitchenDeed]()

    init(_ basket: KitchenBasket) {
        self.basket = basket
        cards = (basket.deeds + [basket.extra]).shuffled()
    }

    var next: KitchenDeed? { basket.deeds.first { !done.contains($0) } }

    mutating func act(_ deed: KitchenDeed) -> Bool? {
        guard !done.contains(deed) else { return nil }
        guard basket.fits(deed, done) else { return false }
        done.append(deed)
        return done.count == basket.deeds.count ? true : nil
    }
}

/// Produce from the land, from abroad, from a year of שמיטה or from a doubt, and what each asks for.
struct ProduceField {
    static let question = "חייבים להפריש?"

    let produce: [Produce]
    private(set) var placed = [Produce]()

    init(_ produce: [Produce]) { self.produce = produce }

    mutating func put(_ one: Produce, _ duty: HarvestDuty) -> Bool? {
        guard !placed.contains(one) else { return nil }
        guard one.duty == duty else { return false }
        placed.append(one)
        return placed.count == produce.count ? true : nil
    }
}

enum HarvestTask {
    case give(HarvestGiving), wheel(HarvestWheel), count(HarvestCount), kitchen(KitchenSeparation), field(ProduceField)

    var key: String {
        switch self {
        case .give(let round): "\(round.ordered)\(round.cards)"
        case .wheel(let round): "\(round.cards)"
        case .count(let round): round.shares.map { "\($0.need)/\($0.total)" }.joined(separator: ",")
        case .kitchen(let round): "\(round.basket)\(round.cards)"
        case .field(let round): round.produce.map(\.rawValue).sorted().joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [HarvestTask] {
        switch level {
        case .baby, .little:
            let last = [HarvestGift.second, .poor].shuffled()
            return [.give(HarvestGiving(last[0], ordered: false)), .count(HarvestCount([10, 20, 30].map(HarvestShare.first))), .give(HarvestGiving(last[1], ordered: true))]
        case .big:
            let levi = HarvestShare(total: 10, need: 1, name: HarvestGift.ofFirst.rawValue, part: "אחד מעשרה", taker: .kohen)
            let poor = HarvestShare(total: 90, need: 9, name: HarvestGift.poor.rawValue, part: "אחד מעשרה", taker: .poor)
            return [.wheel(HarvestWheel()), .count(HarvestCount([HarvestShare.first(100), levi, poor])), .kitchen(KitchenSeparation(.sureSecond))]
        case .teen:
            let produce = HarvestDuty.allCases.flatMap { duty in Produce.allCases.filter { $0.duty == duty }.shuffled().prefix(2) }
            return [.field(ProduceField(produce.shuffled())), .kitchen(KitchenSeparation(.surePoor)), .count(HarvestCount(HarvestShare.eyes.shuffled())), .kitchen(KitchenSeparation(.doubt))]
        }
    }
}

struct TerumotGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [HarvestTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "TERUMOT:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    HarvestTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: HarvestTask) -> some View {
        switch task {
        case .give(let round): HarvestGivingBoard(s: s, round: round, total: rounds.count)
        case .wheel(let round): HarvestWheelBoard(s: s, round: round, total: rounds.count)
        case .count(let round): HarvestCountBoard(s: s, round: round, total: rounds.count)
        case .kitchen(let round): KitchenSeparationBoard(s: s, round: round, total: rounds.count)
        case .field(let round): ProduceFieldBoard(s: s, round: round, total: rounds.count)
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

/// Fruits in rows, for a gift of `count`.
private struct FruitHeap: View {
    let picture: String
    let count: Int

    var body: some View {
        GeometryReader { area in
            let columns = count > 6 ? 4 : count > 2 ? 3 : count, rows = (count + columns - 1) / columns
            let side = max(1, min(area.size.width / CGFloat(columns), area.size.height / CGFloat(rows), 54))
            VStack(spacing: 0) {
                ForEach(0..<rows, id: \.self) { row in
                    HStack(spacing: 0) { ForEach(0..<min(columns, count - row * columns), id: \.self) { _ in art(picture).padding(1).frame(width: side, height: side) } }
                }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
    }
}

// MARK: - To whom

private struct HarvestGivingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HarvestGiving
    let total: Int
    @State private var picked: HarvestGift?
    @State private var missed: HarvestGift?
    @State private var over: HarvestTaker?
    @State private var shake: CGFloat = 0
    @State private var frames = [HarvestTaker: CGRect]()

    private var next: HarvestGift? { s.hint && !s.solved ? picked ?? round.next : nil }

    var body: some View {
        VStack(spacing: 10) {
            HStack(spacing: 8) { ForEach(round.takers.reversed(), id: \.self) { column($0) } }
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 104, narrow: 2, space: "gifts", name: \.rawValue, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { gift, point in if let taker = under(point) { give(gift, taker) } }, tap: pick) { gift in
                    VStack(spacing: 0) {
                        FruitHeap(picture: "orange", count: gift.size)
                        label(gift.rawValue, 17).lineLimit(1).minimumScaleFactor(0.7).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "gifts")
        .onAppear {
            s.begin(total: total, question: HarvestGiving.question,
                    source: round.ordered ? "לפי סדר ההפרשה" : round.gifts.contains(.second) ? "מעשר שני אוכלים בירושלים" : "בשנה השלישית והשישית", hint: true)
            s.onNumber = { if round.cards.indices.contains($0), !round.placed.contains(round.cards[$0]) { pick(round.cards[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> HarvestTaker? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ gift: HarvestGift) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == gift ? nil : gift
        s.reader.preview(gift.rawValue)
    }

    private func give(_ gift: HarvestGift, _ taker: HarvestTaker) {
        guard !s.solved, !round.placed.contains(gift) else { return }
        s.dismissHint()
        picked = nil
        let early = round.ordered && round.next != gift, first = round.next, result = round.give(gift, to: taker)
        if result == false {
            missed = gift
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? HarvestGiving.done : nil, missName: early ? first?.rawValue : HarvestGiving.notTheirs)
        } else {
            s.reader.preview(gift.rawValue)
        }
    }

    private func column(_ taker: HarvestTaker) -> some View {
        let shape = RoundedRectangle(cornerRadius: 20), inside = (s.solved ? round.gifts : round.placed).filter { $0.taker == taker }
        let lit = over == taker || next?.taker == taker || (picked != nil && !s.solved)
        return Button { if let picked { give(picked, taker) } else { s.reader.preview(taker.rawValue) } } label: {
            VStack(spacing: 6) {
                art(taker.picture).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                label(taker.rawValue, 21).lineLimit(1).minimumScaleFactor(0.7)
                VStack(spacing: 5) {
                    ForEach(inside, id: \.self) { gift in
                        VStack(spacing: 0) {
                            FruitHeap(picture: "orange", count: gift.size)
                            label(gift.rawValue, 14).lineLimit(1).minimumScaleFactor(0.6)
                        }
                        .padding(4).frame(maxWidth: .infinity, maxHeight: 150).background(.white, in: RoundedRectangle(cornerRadius: 12))
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
            .padding(6).background(LinearGradient(colors: [Color(hex: "CBE8F6"), Color(hex: "E7F0C8")], startPoint: .top, endPoint: .bottom), in: shape)
            .overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color.clear, lineWidth: 5))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(taker.rawValue) })).modifier(Placed(space: "gifts") { frames[taker] = $0 })
        .accessibilityLabel(taker.rawValue).accessibilityIdentifier("taker-\(taker)")
    }
}

// MARK: - The seven years

private struct HarvestWheelBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HarvestWheel
    let total: Int
    @State private var brush: HarvestKind?
    @State private var missed: HarvestKind?
    @State private var over: HarvestYear?
    @State private var shake: CGFloat = 0
    @State private var frames = [HarvestYear: CGRect]()

    private var next: HarvestKind? { s.hint && !s.solved ? brush ?? round.cards.first { round.left($0) > 0 } : nil }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let side = max(1, min(area.size.width, area.size.height))
                ZStack {
                    Canvas { ctx, size in draw(size, in: &ctx) }
                    label("שמיטה", 15)
                    ForEach(HarvestYear.allCases, id: \.self) { year in
                        let a = (-90 + 360 / 7 * Double(year.index)) * .pi / 180
                        node(year, side).offset(x: side * 0.33 * cos(a), y: side * 0.33 * sin(a))
                    }
                }
                .frame(width: side, height: side).position(x: area.size.width / 2, y: area.size.height / 2)
            }
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 112, narrow: 3, paper: { Color(hex: $0.hex).opacity(0.45) }, space: "wheel", name: \.rawValue, shown: { round.left($0) > 0 },
                           lit: { brush == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { kind, point in if let year = under(point) { paint(year, kind) } }, tap: pick) { kind in
                    VStack(spacing: 0) {
                        art(kind.picture).frame(maxHeight: .infinity)
                        label(kind.rawValue, 16).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).staysOnCard()
                    }
                    .padding(4)
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "wheel")
        .onAppear {
            s.begin(total: total, question: HarvestWheel.question, source: "בחרו צבע וצבעו את שנות השמיטה", hint: true)
            s.onNumber = { if round.cards.indices.contains($0), round.left(round.cards[$0]) > 0 { pick(round.cards[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> HarvestYear? { frames.first { $0.value.contains(point) }?.key }
    private func full(_ year: HarvestYear) -> Bool { s.solved || round.painted.contains(year) }

    private func pick(_ kind: HarvestKind) {
        guard !s.solved else { return }
        s.dismissHint()
        brush = kind
        s.reader.preview(kind.rawValue)
    }

    private func paint(_ year: HarvestYear, _ kind: HarvestKind) {
        guard !s.solved, !round.painted.contains(year) else { return }
        s.dismissHint()
        brush = kind
        let result = round.paint(year, kind)
        if round.left(kind) == 0 { brush = nil }
        if result == false {
            missed = kind
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? HarvestWheel.done : nil, missName: HarvestWheel.otherYear) } else { s.reader.preview(year.rawValue) }
    }

    private func node(_ year: HarvestYear, _ side: CGFloat) -> some View {
        let lit = over == year || (next.map { $0 == year.kind } ?? false) && !round.painted.contains(year)
        return Button { if let brush { paint(year, brush) } else { s.reader.preview(year.rawValue) } } label: {
            VStack(spacing: 0) {
                label(year.letter, 25)
                if full(year) { art(year.kind.picture).frame(width: side * 0.12, height: side * 0.12) }
            }
            .frame(width: side * 0.25, height: side * 0.25).background(lit ? Color(hex: "FFC23C").opacity(0.53) : Color.clear, in: Circle()).contentShape(Circle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(year.rawValue) })).modifier(Placed(space: "wheel") { frames[year] = $0 })
        .accessibilityLabel(year.rawValue).accessibilityIdentifier("year-\(year)")
    }

    private func draw(_ size: CGSize, in ctx: inout GraphicsContext) {
        let r = size.width / 2, middle = CGPoint(x: r, y: r), wood = Color(hex: "6B4225"), turn = 360.0 / 7
        func dot(_ radius: CGFloat, _ color: Color) { ctx.fill(Path(ellipseIn: CGRect(x: r - radius, y: r - radius, width: radius * 2, height: radius * 2)), with: .color(color)) }
        dot(r, wood)
        for year in HarvestYear.allCases {
            let from = -90 - turn / 2 + turn * Double(year.index)
            var slice = Path()
            slice.move(to: middle)
            slice.addArc(center: middle, radius: r * 0.94, startAngle: .degrees(from), endAngle: .degrees(from + turn), clockwise: false)
            slice.closeSubpath()
            ctx.fill(slice, with: .color(Color(hex: full(year) ? year.kind.hex : "FFF6E0")))
            ctx.stroke(slice, with: .color(wood), lineWidth: r * 0.024)
        }
        dot(r * 0.26, wood)
        dot(r * 0.22, Color(hex: "E9C58E"))
    }
}

// MARK: - The crate

private struct HarvestCountBoard: View {
    @ObservedObject var s: GameSession
    @State var round: HarvestCount
    let total: Int
    /// The last place of the finger, and whether it began on a fruit that was marked.
    @State private var last: CGPoint?
    @State private var takesBack = false

    var body: some View {
        let share = s.solved ? round.shares[round.shares.count - 1] : round.now, words = say(share.name) + say(share.part)
        VStack(spacing: 10) {
            Button { s.reader.preview(words) } label: {
                HStack(spacing: 10) {
                    VStack(spacing: 0) {
                        label("\(s.solved ? share.need : round.marked.count)", 34)
                        label("מתוך \(share.total)", 15)
                    }
                    VStack(spacing: 0) {
                        label(share.name, 22).lineLimit(1).minimumScaleFactor(0.7)
                        label(share.part, 26, Color(hex: "B4631F")).lineLimit(1).minimumScaleFactor(0.7)
                    }
                    .frame(maxWidth: .infinity)
                    art(share.taker.picture)
                }
                .padding(8).frame(height: 112).background(.white, in: RoundedRectangle(cornerRadius: 20)).overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(words) })).accessibilityIdentifier("share")
            GeometryReader { area in
                let columns = share.total == 120 ? 12 : share.total == 10 ? 5 : 10, rows = share.total / columns
                let cell = max(1, min((area.size.width - 20) / CGFloat(columns), (area.size.height - 20) / CGFloat(rows), 90))
                crate(share, columns, rows, cell).padding(10).background(Color(hex: "8A5B36"), in: RoundedRectangle(cornerRadius: 18)).position(x: area.size.width / 2, y: area.size.height / 2)
            }
            HStack(spacing: 6) {
                ForEach(round.shares.indices.reversed(), id: \.self) { i in
                    let done = s.solved || i < round.at
                    label(done ? "\(round.shares[i].need) מתוך \(round.shares[i].total)" : "\(i + 1)", 16, done ? .white : Color(hex: "7A6A52")).frame(maxWidth: .infinity).frame(height: 38)
                        .background(done ? Color(hex: "3FA35B") : Color.black.opacity(0.09), in: RoundedRectangle(cornerRadius: 10))
                }
            }
        }
        .onAppear {
            s.begin(total: total, question: HarvestCount.question, source: "העבירו אצבע על הפירות", hint: true, narration: [say(round.shares[0].name), say(round.shares[0].part)])
        }
    }

    private func crate(_ share: HarvestShare, _ columns: Int, _ rows: Int, _ cell: CGFloat) -> some View {
        func fruit(_ p: CGPoint) -> Int {
            let x = Int((p.x / cell).rounded(.down)), y = Int((p.y / cell).rounded(.down))
            return (0..<columns).contains(x) && (0..<rows).contains(y) ? y * columns + x : -1
        }
        return Canvas { ctx, _ in
            guard let image = Art.load("object_orange") else { return }
            let orange = ctx.resolve(Image(uiImage: image)), ratio = orange.size.height / max(1, orange.size.width)
            for i in 0..<share.total {
                let on = s.solved ? i < share.need : round.marked.contains(i), box = CGRect(x: cell * CGFloat(i % columns), y: cell * CGFloat(i / columns), width: cell, height: cell)
                if on || (s.hint && i < share.need) { ctx.fill(Path(roundedRect: box, cornerRadius: cell * 0.2), with: .color(Color(hex: "FFE36B").opacity(on ? 1 : 0.4))) }
                let wide = cell * (on ? 0.92 : 0.82) / max(1, ratio), high = wide * ratio
                ctx.opacity = on || round.marked.isEmpty ? 1 : 0.75
                ctx.draw(orange, in: CGRect(x: box.midX - wide / 2, y: box.midY - high / 2, width: wide, height: high))
                ctx.opacity = 1
            }
        }
        .frame(width: cell * CGFloat(columns), height: cell * CGFloat(rows)).contentShape(Rectangle())
        .teaches("crate", !s.solved) { size in [0.5, 2.5].map { CGPoint(x: size.width * $0 / CGFloat(columns), y: size.height / CGFloat(rows) / 2) } }
        .gesture(DragGesture(minimumDistance: 0).onChanged { move in
            guard !s.solved else { return }
            s.dismissHint()
            guard let before = last else {
                let first = fruit(move.startLocation)
                takesBack = round.marked.contains(first)
                if takesBack { round.unmark(first) } else { round.mark(first) }
                last = move.startLocation
                return
            }
            guard !takesBack else { return }
            // A fast finger does not jump over fruits.
            let dx = move.location.x - before.x, dy = move.location.y - before.y, steps = 1 + Int(hypot(dx, dy) / (cell / 3))
            for step in 1...steps {
                let part = CGFloat(step) / CGFloat(steps)
                round.mark(fruit(CGPoint(x: before.x + dx * part, y: before.y + dy * part)))
            }
            last = move.location
        }.onEnded { _ in
            last = nil
            lifted()
        })
        .accessibilityElement().accessibilityLabel("\(share.total)").accessibilityIdentifier("crate")
    }

    private func lifted() {
        guard !s.solved else { return }
        let before = round.at, result = round.rest()
        if let result {
            s.answer(result, completionName: result ? HarvestGiving.done : nil, missName: HarvestCount.tooMany)
        } else if round.at != before {
            s.reader.preview(say(round.now.name) + say(round.now.part))
        }
    }
}

// MARK: - The kitchen

private struct KitchenSeparationBoard: View {
    @ObservedObject var s: GameSession
    @State var round: KitchenSeparation
    let total: Int
    @State private var missed: KitchenDeed?
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    private var past: [KitchenDeed] { s.solved ? round.basket.deeds : round.done }

    var body: some View {
        let title = round.basket.rawValue
        VStack(spacing: 10) {
            Button { s.reader.preview(title) } label: {
                label(title, 21, .white).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 6).frame(maxWidth: .infinity).background(Color(hex: "4B8B3B"), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(title) })).accessibilityIdentifier("title")
            GeometryReader { area in scene(area.size) }
                .clipShape(RoundedRectangle(cornerRadius: 24)).overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(over ? Color(hex: "E79D13") : Color.clear, lineWidth: 5))
                .modifier(Placed(space: "separation") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("kitchen")
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 100, narrow: 3, space: "separation", name: \.rawValue, shown: { !past.contains($0) },
                           lit: { s.hint && round.next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.map { frame.contains($0) } ?? false },
                           drop: { deed, point in if frame.contains(point) { give(deed) } }, tap: give) { SabbathFace(picture: $0.picture, name: $0.rawValue) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "separation")
        .onAppear {
            s.begin(total: total, question: KitchenSeparation.question, source: "לא כל הקלפים נחוצים. אומרים את הנוסח המלא מהסידור", hint: true, narration: [say(title)])
            s.onNumber = { if round.cards.indices.contains($0) { give(round.cards[$0]) } }
        }
    }

    private func give(_ deed: KitchenDeed) {
        guard !s.solved, !round.done.contains(deed) else { return }
        s.dismissHint()
        let first = round.next
        var after = round
        let result = after.act(deed)
        withAnimation(.easeInOut(duration: 0.8)) { round = after }
        if result == false {
            missed = deed
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? KitchenSeparation.ready : nil, missName: deed == round.basket.extra ? round.basket.reason : first?.rawValue)
        } else {
            s.reader.preview(deed.rawValue)
        }
    }

    /// The basket is on the right, and what is separated from it on a board on the left.
    private func scene(_ size: CGSize) -> some View {
        let w = size.width, h = size.height, pile = min(w * 0.52, h * 0.62), board = min(w * 0.36, h * 0.5), book = min(w * 0.2, h * 0.24), fruit = pile * 0.27
        let left = w * 0.96 - pile, top = h * 0.9 - pile * 0.8, cut = past.contains(.cut), poor = round.basket.deeds.contains(.give)
        return ZStack(alignment: .topLeading) {
            Canvas { ctx, size in wall(size, in: &ctx) }
            art("poor_man").frame(width: h * 0.34, height: h * 0.34).offset(x: past.contains(.give) ? w * 0.46 : w * 1.05, y: h * 0.28)
            ForEach(0..<9, id: \.self) { i in
                let row = i < 2 ? 0 : i < 5 ? 1 : 2, column = i - [0, 2, 5][row]
                art("tomato").frame(width: fruit, height: fruit).offset(x: left + pile * 0.5 + fruit * 0.82 * (CGFloat(column) - CGFloat(row + 1) / 2) - fruit / 2, y: top + fruit * 0.62 * CGFloat(row))
            }
            ZStack(alignment: .top) {
                RoundedRectangle(cornerRadius: pile * 0.09).fill(Color(hex: "B5772F"))
                HStack { ForEach(0..<9, id: \.self) { _ in Spacer(minLength: 0); Rectangle().fill(Color(hex: "8A5620")).frame(width: 2) }; Spacer(minLength: 0) }.padding(.vertical, 6)
                RoundedRectangle(cornerRadius: pile * 0.03).fill(Color(hex: "D49A52")).frame(height: pile * 0.066)
            }
            .frame(width: pile, height: pile * 0.3).offset(x: left, y: top + pile * 0.5)
            RoundedRectangle(cornerRadius: 10).fill(Color(hex: "F0D3A2")).overlay(RoundedRectangle(cornerRadius: 10).strokeBorder(Color(hex: "C79A5B"), lineWidth: 3))
                .frame(width: board, height: h * 0.15).offset(x: w * 0.04, y: h * 0.74)
            art(past.contains(.wrap) ? "wrapped" : "tomato").frame(width: board * 0.42, height: board * 0.42).opacity(cut ? 1 : 0)
                .offset(x: cut ? w * 0.04 + board * 0.28 : left, y: h * 0.82 - board * 0.42)
            if past.contains(.say) {
                sign("בצפון: \(HarvestGift.first.rawValue)", pile).offset(x: left + pile * 0.52, y: h * 0.9 - pile * 0.19)
                sign("בדרום: \((poor ? HarvestGift.poor : .second).rawValue)", pile).offset(x: left - 6, y: h * 0.9 - pile * 0.19)
            }
            ForEach([KitchenDeed.bless, .say], id: \.self) { deed in
                if past.contains(deed) { art(deed.picture).frame(width: book, height: book).offset(x: w * 0.05 + (deed == .say ? book * 1.1 : 0), y: h * 0.62 - book) }
            }
            if past.contains(.redeem) { art("coin").frame(width: h * 0.13, height: h * 0.13).offset(x: w * 0.42, y: h * 0.69).transition(.offset(y: -h * 0.24).combined(with: .opacity)) }
        }
        .frame(width: w, height: h, alignment: .topLeading)
    }

    private func sign(_ text: String, _ pile: CGFloat) -> some View {
        label(text, 13).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).padding(2).frame(width: pile * 0.5).background(Color(hex: "FFF3C4"), in: RoundedRectangle(cornerRadius: 7))
    }

    private func wall(_ size: CGSize, in ctx: inout GraphicsContext) {
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: "E4F2EF")))
        let tile = max(1, size.height / 9)
        for y in 0..<6 {
            for x in 0...Int(size.width / tile) { ctx.fill(Path(roundedRect: CGRect(x: CGFloat(x) * tile + 1, y: CGFloat(y) * tile + 1, width: tile - 2, height: tile - 2), cornerRadius: 3), with: .color(Color(hex: "F7FCFB"))) }
        }
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.62, width: size.width, height: size.height * 0.38)), with: .color(Color(hex: "B98A5A")))
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.62, width: size.width, height: size.height * 0.035)), with: .color(Color(hex: "D8AE7E")))
    }
}

// MARK: - Where it grew

private struct ProduceFieldBoard: View {
    @ObservedObject var s: GameSession
    @State var round: ProduceField
    let total: Int
    @State private var picked: Produce?
    @State private var missed: Produce?
    @State private var over: HarvestDuty?
    @State private var shake: CGFloat = 0
    @State private var frames = [HarvestDuty: CGRect]()

    private var next: Produce? { s.hint && !s.solved ? picked ?? round.produce.first { !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            ForEach(HarvestDuty.allCases, id: \.self) { row($0) }
            if !s.solved {
                PrayerHand(s: s, cards: round.produce, height: 96, narrow: 3, space: "field", name: \.rawValue, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { one, point in if let duty = under(point) { give(one, duty) } }, tap: pick) { one in
                    VStack(spacing: 0) {
                        art(one.picture).frame(maxHeight: .infinity)
                        label(one.rawValue, 15).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "field")
        .onAppear {
            s.begin(total: total, question: ProduceField.question, source: "קראו מאיפה הגיע כל ארגז", hint: true)
            s.onNumber = { if round.produce.indices.contains($0), !round.placed.contains(round.produce[$0]) { pick(round.produce[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> HarvestDuty? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ one: Produce) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == one ? nil : one
        s.reader.preview(one.rawValue)
    }

    private func give(_ one: Produce, _ duty: HarvestDuty) {
        guard !s.solved, !round.placed.contains(one) else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(one, duty)
        if result == false {
            missed = one
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? HarvestGiving.done : nil, missName: one.reason) } else { s.reader.preview(one.rawValue) }
    }

    private func row(_ duty: HarvestDuty) -> some View {
        let shape = RoundedRectangle(cornerRadius: 18), inside = (s.solved ? round.produce : round.placed).filter { $0.duty == duty }
        let lit = over == duty || next?.duty == duty || (picked != nil && !s.solved)
        return Button { if let picked { give(picked, duty) } else { s.reader.preview(duty.rawValue) } } label: {
            VStack(spacing: 0) {
                label(duty.rawValue, 20, .white).padding(.vertical, 5).frame(maxWidth: .infinity).background(Color(hex: duty.hex))
                HStack(spacing: 14) { ForEach(inside.reversed(), id: \.self) { FruitHeap(picture: $0.picture, count: 3).frame(width: 120) } }
                    .padding(6).frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            .background(Color(hex: duty.hex).opacity(0.3)).clipShape(shape).overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : duty.hex), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(duty.rawValue) })).modifier(Placed(space: "field") { frames[duty] = $0 })
        .accessibilityLabel(duty.rawValue).accessibilityIdentifier("duty-\(duty)")
    }
}
