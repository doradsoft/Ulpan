import SwiftUI

/// A place on the table, and how wide it is. Keep in sync with Compose.
enum SabbathSpot: CaseIterable {
    case candles, cup, challot, natla, spices, braid, book, lady, holidayCandles

    var wide: CGFloat {
        switch self {
        case .candles, .holidayCandles: 1.05
        case .cup, .spices: 0.75
        case .challot: 1.7
        case .natla: 0.95
        case .braid: 0.42
        case .book: 0.9
        case .lady: 1.2
        }
    }

    /// What lies there from the beginning.
    var idle: String? {
        switch self {
        case .candles: "candles"
        case .braid: "havdalah_candle"
        case .lady: nil
        default: done
        }
    }

    /// What it turns to.
    var done: String {
        switch self {
        case .candles, .holidayCandles: "candles_lit"
        case .cup: "kiddush_cup"
        case .challot: "challah"
        case .natla: "natla"
        case .spices: "spice_box"
        case .braid: "havdalah_candle_lit"
        case .book: "siddur"
        case .lady: "cover_eyes"
        }
    }
}

/// What a child puts on the table.
enum SabbathThing: String, CaseIterable {
    case candles = "נרות שבת", cup = "גביע", challot = "שתי חלות", cover = "כיסוי חלות", spices = "בשמים", braid = "נר הבדלה"

    var picture: String { self == .cover ? "challah_cover" : spot.idle ?? spot.done }
    var spot: SabbathSpot {
        switch self {
        case .candles: .candles
        case .cup: .cup
        case .challot, .cover: .challot
        case .spices: .spices
        case .braid: .braid
        }
    }
}

/// What is done at the table.
enum SabbathAct: CaseIterable {
    case candles, cover, kiddush, wash, bread, stars, wine, spices, fire, part, holidayWine, holidayKiddush, holidayFire, time, bless, light, eyes

    private var parts: (picture: String, name: String, spot: SabbathSpot?) {
        switch self {
        case .candles: ("match", "הדלקת נרות", .candles)
        case .cover: ("challah_cover", "כיסוי החלות", .challot)
        case .kiddush: ("kiddush_cup", "קידוש", .cup)
        case .wash: ("natla", "נטילת ידיים", .natla)
        case .bread: ("challah", "המוציא", .challot)
        case .stars: ("sparkles", "צאת הכוכבים", nil)
        case .wine: ("kiddush_cup", "יין", .cup)
        case .spices: ("spice_box", "בשמים", .spices)
        case .fire: ("match", "נר", .braid)
        case .part: ("siddur", "הבדלה", .book)
        case .holidayWine: ("wine", "יין", .cup)
        case .holidayKiddush: ("kiddush_cup", "קידוש", .book)
        case .holidayFire: ("candles_lit", "נר", .holidayCandles)
        case .time: ("clock", "זמן", .book)
        case .bless: ("siddur", "ברכה", .book)
        case .light: ("match", "הדלקה", .candles)
        case .eyes: ("cover_eyes", "כיסוי עיניים", .lady)
        }
    }

    var picture: String { parts.picture }
    var name: String { parts.name }
    /// An act without a place changes the sky.
    var spot: SabbathSpot? { parts.spot }
    /// How its blessing is known.
    var words: String {
        switch self {
        case .wine: "בורא פרי הגפן"
        case .spices: "בורא מיני בשמים"
        case .fire: "בורא מאורי האש"
        case .part: "המבדיל בין קודש לחול"
        default: name
        }
    }
}

/// An evening with its acts in their order.
enum SabbathEvening: String, CaseIterable {
    case friday, fridayCovered, havdalah, yavneh, yaknehaz, sepharad, ashkenaz
    static let noSpices = "ביום טוב בלי בשמים", noNeed = "כאן אין צורך"

    var title: String {
        switch self {
        case .friday, .fridayCovered: "ליל שבת"
        case .havdalah: "מוצאי שבת"
        case .yavneh: "סימן יבנ״ה"
        case .yaknehaz: "ליל יום טוב במוצאי שבת"
        case .sepharad: "הדלקת נרות, מנהג ספרד"
        case .ashkenaz: "הדלקת נרות, מנהג אשכנז"
        }
    }

    var spots: [SabbathSpot] {
        switch self {
        case .friday, .fridayCovered: [.candles, .cup, .challot, .natla]
        case .havdalah, .yavneh: [.cup, .spices, .braid, .book]
        case .yaknehaz: [.cup, .holidayCandles, .book]
        case .sepharad, .ashkenaz: [.candles, .book, .lady]
        }
    }

    var acts: [SabbathAct] {
        switch self {
        case .friday: [.candles, .kiddush, .wash, .bread]
        case .fridayCovered: [.candles, .cover, .kiddush, .wash, .bread]
        case .havdalah: [.stars, .wine, .spices, .fire, .part]
        case .yavneh: [.wine, .spices, .fire, .part]
        case .yaknehaz: [.holidayWine, .holidayKiddush, .holidayFire, .part, .time]
        case .sepharad: [.bless, .light]
        case .ashkenaz: [.light, .eyes, .bless]
        }
    }

    /// An act that does not belong to it, and why.
    var extra: SabbathAct? { self == .yaknehaz ? .spices : self == .sepharad ? .eyes : nil }
    var reason: String { self == .yaknehaz ? Self.noSpices : Self.noNeed }
    var night: Bool { self == .yavneh || self == .yaknehaz }

    var source: String {
        switch self {
        case .friday: "מהשקיעה ועד הסעודה"
        case .fridayCovered: "החלות מכוסות, כדי שלא יתביישו כשהיין קודם להן"
        case .havdalah: "מחכים לשלושה כוכבים"
        case .yavneh: "יבנ״ה: יין, בשמים, נר, הבדלה"
        case .yaknehaz: "סימן יקנה״ז. חמישה סימנים, וקלף אחד מיותר"
        case .sepharad: "לדעה שמברכים לפני עשיית המצווה. לא כל הקלפים נחוצים"
        case .ashkenaz: "מכסים את העיניים כדי לא ליהנות מהאור לפני הברכה"
        }
    }

    var greeting: String {
        switch self {
        case .yaknehaz: SabbathTable.goodHoliday
        case .havdalah, .yavneh: SabbathTable.goodWeek
        default: SabbathTable.peace
        }
    }
}

/// The three meals of Shabbat, each with its sky.
enum SabbathMeal: String, CaseIterable {
    case night = "ליל שבת", morning = "שבת בבוקר", third = "סעודה שלישית"

    var picture: String { self == .night ? "moon" : self == .morning ? "sun" : "house" }
    var sky: String { self == .night ? "2B3566" : self == .morning ? "8FD3F4" : "F2A65E" }
}

/// A smell and its blessing.
enum SabbathSpice: String, CaseIterable {
    case tree = "הדס", herb = "נענע", mixture = "תערובת"

    var picture: String { self == .tree ? "myrtle" : self == .herb ? "mint" : "spice_mix" }
    static let blessings = ["עצי בשמים", "עשבי בשמים", "מיני בשמים"]
}

/// A child sets the table. Shadows wait for the things, and the lights go on when everything is there.
struct SabbathTable {
    static let question = "ערכו את השולחן", notHere = "לזה מקום אחר"
    static let peace = "שבת שלום!", goodWeek = "שבוע טוב!", goodHoliday = "חג שמח!"

    let things: [SabbathThing]
    private(set) var placed = [SabbathThing]()

    init(_ things: [SabbathThing]) { self.things = things }

    var havdalah: Bool { things.contains(.spices) }
    var spots: [SabbathSpot] { SabbathSpot.allCases.filter { spot in things.contains { $0.spot == spot } } }

    mutating func put(_ thing: SabbathThing, on spot: SabbathSpot) -> Bool? {
        guard !placed.contains(thing) else { return nil }
        guard thing.spot == spot, thing != .cover || placed.contains(.challot) else { return false }
        placed.append(thing)
        return placed.count == things.count ? true : nil
    }
}

/// The acts of an evening are done one after the other. With `words` the cards are blessings.
struct SabbathActs {
    static let question = "מה עושים עכשיו?", wordsQuestion = "איזו ברכה עכשיו?"

    let evening: SabbathEvening
    let words: Bool
    let cards: [SabbathAct]
    private(set) var done = 0

    init(_ evening: SabbathEvening, words: Bool = false) {
        self.evening = evening
        self.words = words
        cards = (evening.acts + [evening.extra].compactMap { $0 }).shuffled()
    }

    func name(_ act: SabbathAct) -> String { words ? act.words : act.name }

    mutating func act(_ act: SabbathAct) -> Bool? {
        guard done < evening.acts.count, !evening.acts.prefix(done).contains(act) else { return nil }
        guard evening.acts[done] == act else { return false }
        done += 1
        return done == evening.acts.count ? true : nil
    }
}

/// Every meal of Shabbat gets two whole loaves. A loaf that was cut is not enough.
struct SabbathLoaves {
    static let question = "לחם משנה לכל סעודה", done = "שלוש סעודות!", whole = "חלה שלמה", broken = "חלה פרוסה", needWhole = "צריך חלה שלמה"

    /// Whether each loaf is whole.
    let loaves = (0..<8).map { $0 < 6 }.shuffled()
    /// The meal of each loaf that was served.
    private(set) var placed = [Int: SabbathMeal]()

    func count(_ meal: SabbathMeal) -> Int { placed.values.filter { $0 == meal }.count }
    var next: SabbathMeal { SabbathMeal.allCases.first { count($0) < 2 } ?? .third }

    mutating func serve(_ loaf: Int, _ meal: SabbathMeal) -> Bool? {
        guard placed[loaf] == nil else { return nil }
        guard loaves[loaf] else { return false }
        guard count(meal) < 2 else { return nil }
        placed[loaf] = meal
        return placed.count == 6 ? true : nil
    }
}

/// The smells of havdalah on the shelves of their blessings, by the custom of Sepharad, or all on one by the custom of Ashkenaz.
struct SabbathSmells {
    static let question = "מה מברכים?", done = "איזה ריח טוב!", sepharad = "מנהג ספרד", ofAshkenaz = "מנהג אשכנז"

    let ashkenaz: Bool
    let cards = SabbathSpice.allCases.shuffled()
    private(set) var placed = [SabbathSpice]()

    init(ashkenaz: Bool) { self.ashkenaz = ashkenaz }

    var custom: String { ashkenaz ? Self.ofAshkenaz : Self.sepharad }
    func shelf(_ spice: SabbathSpice) -> Int { ashkenaz ? 2 : SabbathSpice.allCases.firstIndex(of: spice)! }

    mutating func put(_ spice: SabbathSpice, on shelf: Int) -> Bool? {
        guard !placed.contains(spice) else { return nil }
        guard self.shelf(spice) == shelf else { return false }
        placed.append(spice)
        return placed.count == cards.count ? true : nil
    }
}

enum SabbathTask {
    case table(SabbathTable), acts(SabbathActs), loaves(SabbathLoaves), smells(SabbathSmells), place(SabbathPlace)

    var key: String {
        switch self {
        case .table(let round): "\(round.things)"
        case .acts(let round): "\(round.evening)\(round.cards)"
        case .loaves(let round): "\(round.loaves)"
        case .smells(let round): "\(round.ashkenaz)\(round.cards)"
        case .place(let round): "\(round.tables)"
        }
    }

    static func deal(level: Level) -> [SabbathTask] {
        func table(_ things: SabbathThing...) -> SabbathTask { .table(SabbathTable(things.shuffled())) }
        func acts(_ evening: SabbathEvening) -> SabbathTask { .acts(SabbathActs(evening)) }
        switch level {
        case .baby:
            return [table(.candles, .cup), table(.challot, .cover, .cup), table(.cup, .spices, .braid), table(.candles, .cup, .challot, .cover)]
        case .little:
            return [table(.candles, .cup, .challot, .cover), acts(.friday), table(.cup, .spices, .braid), acts(.havdalah)]
        case .big:
            return [acts(.fridayCovered), .loaves(SabbathLoaves()), .acts(SabbathActs(.yavneh, words: true))]
        case .teen:
            let first = Bool.random()
            func candles(_ ashkenaz: Bool) -> SabbathTask { acts(ashkenaz ? .ashkenaz : .sepharad) }
            return [candles(first), .smells(SabbathSmells(ashkenaz: !first)), .place(SabbathPlace()), acts(.yaknehaz), candles(!first), .smells(SabbathSmells(ashkenaz: first))]
        }
    }
}

struct SabbathGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [SabbathTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "SHABBAT_HAVDALAH:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    SabbathTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: SabbathTask) -> some View {
        switch task {
        case .table(let round): SabbathTableBoard(s: s, round: round, total: rounds.count)
        case .acts(let round): SabbathActsBoard(s: s, round: round, total: rounds.count)
        case .loaves(let round): SabbathLoavesBoard(s: s, round: round, total: rounds.count)
        case .smells(let round): SabbathSmellsBoard(s: s, round: round, total: rounds.count)
        case .place(let round): SabbathPlaceBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

/// The shape of a picture that is still missing.
@ViewBuilder private func outline(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).renderingMode(.template).resizable().scaledToFit().foregroundStyle(Color(hex: "6B5A44").opacity(0.3)) }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

struct SabbathFace: View {
    let picture: String?
    let name: String

    var body: some View {
        VStack(spacing: 0) {
            if let picture { art(picture).frame(maxHeight: .infinity) }
            label(name, picture == nil ? 20 : 16).lineLimit(picture == nil ? 3 : 1).minimumScaleFactor(0.7).multilineTextAlignment(.center).staysOnCard()
        }
    }
}

// MARK: - The room

/// The room of an evening: a window, a wall that glows when a light burns, and a table with a white cloth. `prop` gets a place and its size.
private struct SabbathRoom<Prop: View>: View {
    let night: Bool
    let stars: Bool
    let light: Bool
    let spots: [SabbathSpot]
    @ViewBuilder let prop: (SabbathSpot) -> Prop

    var body: some View {
        GeometryReader { area in
            let high = area.size.height * 0.42, all = spots.reduce(0) { $0 + $1.wide }, room = min(720, area.size.width - 16) - 5 * CGFloat(spots.count - 1)
            ZStack(alignment: .bottom) {
                Color(hex: light ? "FFE2A6" : "B3A2A6")
                VStack(spacing: 0) {
                    let wide = min(area.size.width * 0.5, area.size.height * 0.62)
                    window.frame(width: wide, height: area.size.height * 0.384).padding(9).background(Color(hex: "8A5B36"), in: RoundedRectangle(cornerRadius: 12)).padding(.top, 12)
                    Spacer(minLength: 0)
                }
                Canvas { ctx, size in cloth(size, in: &ctx) }
                HStack(alignment: .bottom, spacing: 5) {
                    ForEach(spots.reversed(), id: \.self) { spot in
                        prop(spot).frame(width: max(1, min(150 * spot.wide, room * spot.wide / all)), height: high, alignment: .bottom)
                    }
                }
                .padding(.bottom, area.size.height * 0.15)
            }
            .animation(.easeInOut(duration: 1), value: light).animation(.easeInOut(duration: 1.2), value: night)
        }
        .clipShape(RoundedRectangle(cornerRadius: 24))
    }

    private var window: some View {
        GeometryReader { area in
            let w = area.size.width, h = area.size.height, bar = Color(hex: "8A5B36")
            LinearGradient(colors: [Color(hex: "6C6BB4"), Color(hex: "FF9C5E")], startPoint: .top, endPoint: .bottom)
            Circle().fill(Color(hex: "FFD35A")).frame(width: h * 0.26, height: h * 0.26).position(x: w * 0.7, y: h * (night ? 0.84 : 0.74))
            LinearGradient(colors: [Color(hex: "101739"), Color(hex: "3B4380")], startPoint: .top, endPoint: .bottom).opacity(night ? 1 : 0)
            ForEach(0..<3, id: \.self) { i in
                let at = [CGPoint(x: 0.2, y: 0.3), CGPoint(x: 0.66, y: 0.2), CGPoint(x: 0.8, y: 0.58)][i]
                Image(systemName: "sparkle").resizable().scaledToFit().foregroundStyle(Color(hex: "FFF3B8")).frame(width: h * 0.17, height: h * 0.17)
                    .scaleEffect(stars ? 1 : 0.01).opacity(stars ? 1 : 0).animation(.easeOut(duration: 0.5).delay(Double(i) * 0.5), value: stars).position(x: w * at.x, y: h * at.y)
            }
            bar.frame(width: 6).position(x: w / 2, y: h / 2)
            bar.frame(height: 6).position(x: w / 2, y: h / 2)
        }
    }

    /// The cloth hangs over the edge of the table.
    private func cloth(_ size: CGSize, in ctx: inout GraphicsContext) {
        func dots(_ y: CGFloat, _ r: CGFloat, _ color: Color) {
            for i in 0..<25 { ctx.fill(Path(ellipseIn: CGRect(x: size.width * CGFloat(i) / 24 - r, y: size.height * y - r, width: r * 2, height: r * 2)), with: .color(color)) }
        }
        let white = Color(hex: "FDFBF4"), edge = Color(hex: "E8E1D0")
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.62, width: size.width, height: size.height * 0.38)), with: .color(white))
        ctx.fill(Path(CGRect(x: 0, y: size.height * 0.88, width: size.width, height: size.height * 0.12)), with: .color(edge))
        dots(0.88, size.width / 46, edge)
        dots(0.94, size.width / 90, white)
    }
}

/// One thing on the table. It moves for a moment whenever `used` grows.
private struct SabbathProp: View {
    let spot: SabbathSpot
    let picture: String
    let used: Int
    @State private var lift = false

    var body: some View {
        art(picture)
            .rotationEffect(.degrees(spot == .natla && lift ? -50 : 0), anchor: .bottom).offset(y: spot == .cup && lift ? -34 : 0).scaleEffect(spot != .cup && spot != .natla && lift ? 1.14 : 1, anchor: .bottom)
            .onAppear { if used > 0 { move() } }.onChange(of: used) { _, new in if new > 0 { move() } }
    }

    private func move() {
        withAnimation(.easeOut(duration: 0.45)) { lift = true }
        withAnimation(.easeIn(duration: 0.45).delay(0.45)) { lift = false }
    }
}

/// Two loaves, and their cover.
private struct SabbathLoavesPile: View {
    let loaves: Bool
    let cover: Bool
    var cut = false

    var body: some View {
        GeometryReader { area in
            let wide = min(area.size.width, area.size.height * 1.5)
            ZStack(alignment: .bottom) {
                ForEach([1, 0], id: \.self) { i in
                    ZStack {
                        if loaves { art(cut && i == 0 ? "challah_cut" : "challah") } else { outline("challah") }
                    }
                    .frame(width: wide * 0.88).offset(x: wide * (i == 0 ? 0.04 : -0.05), y: -wide * 0.17 * CGFloat(i))
                }
                if cover { art("challah_cover").frame(width: wide) }
            }
            .frame(width: area.size.width, height: area.size.height, alignment: .bottom)
        }
    }
}

// MARK: - Setting the table

private struct SabbathTableBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SabbathTable
    let total: Int
    @State private var picked: SabbathThing?
    @State private var missed: SabbathThing?
    @State private var over: SabbathSpot?
    @State private var shake: CGFloat = 0
    @State private var frames = [SabbathSpot: CGRect]()

    private var next: SabbathThing? { s.hint && !s.solved ? picked ?? SabbathThing.allCases.first { round.things.contains($0) && !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            SabbathRoom(night: round.havdalah, stars: round.havdalah, light: s.solved, spots: round.spots, prop: place)
            if !s.solved {
                PrayerHand(s: s, cards: round.things, height: 112, narrow: round.things.count == 4 ? 2 : 3, space: "sabbath", name: \.rawValue, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { thing, point in if let spot = under(point) { give(thing, spot) } }, tap: pick) { SabbathFace(picture: $0.picture, name: $0.rawValue) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "sabbath")
        .onAppear {
            s.begin(total: total, question: SabbathTable.question, source: round.havdalah ? "שולחן ההבדלה" : "שולחן השבת", hint: true)
            s.onNumber = { if round.things.indices.contains($0), !round.placed.contains(round.things[$0]) { pick(round.things[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> SabbathSpot? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ thing: SabbathThing) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == thing ? nil : thing
        s.reader.preview(thing.rawValue)
    }

    private func give(_ thing: SabbathThing, _ spot: SabbathSpot) {
        guard !s.solved, !round.placed.contains(thing) else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(thing, on: spot)
        if result == false {
            missed = thing
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            let early = thing == .cover && !round.placed.contains(.challot)
            s.answer(result, completionName: result ? (round.havdalah ? SabbathTable.goodWeek : SabbathTable.peace) : nil, missName: early ? SabbathThing.challot.rawValue : SabbathTable.notHere)
        } else {
            s.reader.preview(thing.rawValue)
        }
    }

    private func place(_ spot: SabbathSpot) -> some View {
        let inside = s.solved ? round.things : round.placed, lit = over == spot || next?.spot == spot
        let there = round.things.first { $0.spot == spot && $0 != .cover }.map { inside.contains($0) } ?? false
        let name = round.things.first { $0.spot == spot }?.rawValue ?? ""
        return Button { if let picked { give(picked, spot) } else { s.reader.preview(name) } } label: {
            ZStack(alignment: .bottom) {
                RoundedRectangle(cornerRadius: 14).fill(lit ? Color(hex: "FFC23C").opacity(0.4) : Color.clear)
                if spot == .challot {
                    SabbathLoavesPile(loaves: there, cover: inside.contains(.cover))
                } else if there {
                    SabbathProp(spot: spot, picture: s.solved ? spot.done : spot.idle ?? spot.done, used: 1)
                } else {
                    outline(spot.idle ?? spot.done)
                }
            }
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).modifier(Placed(space: "sabbath") { frames[spot] = $0 }).accessibilityLabel(name).accessibilityIdentifier("spot-\(spot)")
    }
}

// MARK: - The acts of an evening

private struct SabbathActsBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SabbathActs
    let total: Int
    @State private var missed: SabbathAct?
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    private var past: [SabbathAct] { s.solved ? round.evening.acts : Array(round.evening.acts.prefix(round.done)) }
    private var next: SabbathAct? { s.hint && round.done < round.evening.acts.count ? round.evening.acts[round.done] : nil }

    var body: some View {
        let evening = round.evening
        VStack(spacing: 10) {
            Button { s.reader.preview(evening.title) } label: {
                label(evening.title, 21, .white).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 6).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(evening.title) })).accessibilityIdentifier("title")
            SabbathRoom(night: evening.night || past.contains(.stars) || past.contains(.kiddush), stars: evening.night || past.contains(.stars),
                        light: evening == .yaknehaz || past.contains { [.candles, .light, .fire].contains($0) }, spots: evening.spots, prop: prop)
                .overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(over ? Color(hex: "E79D13") : Color.clear, lineWidth: 5))
                .modifier(Placed(space: "acts") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("room")
            if !s.solved {
                steps
                PrayerHand(s: s, cards: round.cards, height: round.words ? 84 : 100, narrow: round.words || round.cards.count == 4 ? 2 : 3, words: round.words, space: "acts", name: round.name, shown: { !past.contains($0) },
                           lit: { next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.map { frame.contains($0) } ?? false },
                           drop: { act, point in if frame.contains(point) { give(act) } }, tap: give) { SabbathFace(picture: round.words ? nil : $0.picture, name: round.name($0)) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "acts")
        .onAppear {
            s.begin(total: total, question: round.words ? SabbathActs.wordsQuestion : SabbathActs.question, source: evening.source, hint: true, narration: [say(evening.title)])
            s.onNumber = { if round.cards.indices.contains($0) { give(round.cards[$0]) } }
        }
    }

    /// What was already done stands in its order.
    private var steps: some View {
        HStack(spacing: 6) {
            ForEach(round.evening.acts.indices.reversed(), id: \.self) { i in
                let done = i < round.done
                label(done ? round.evening.acts[i].name : "\(i + 1)", 14, done ? .white : Color(hex: "7A6A52")).lineLimit(1).minimumScaleFactor(0.6).padding(.horizontal, 3)
                    .frame(maxWidth: 150).frame(height: 34).background(done ? Color(hex: "3FA35B") : Color.black.opacity(0.09), in: RoundedRectangle(cornerRadius: 10))
            }
        }
    }

    @ViewBuilder private func prop(_ spot: SabbathSpot) -> some View {
        let used = past.filter { $0.spot == spot }.count
        if spot == .challot {
            SabbathLoavesPile(loaves: true, cover: !past.contains(.bread) && (past.contains(.cover) || !round.evening.acts.contains(.cover)), cut: past.contains(.bread))
        } else if let picture = used > 0 ? spot.done : spot.idle {
            SabbathProp(spot: spot, picture: picture, used: used)
        } else {
            Color.clear
        }
    }

    private func give(_ act: SabbathAct) {
        guard !s.solved, !past.contains(act) else { return }
        s.dismissHint()
        let result = round.act(act)
        if result == false {
            missed = act
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            let evening = round.evening
            s.answer(result, completionName: result ? evening.greeting : nil, missName: result ? nil : act == evening.extra ? evening.reason : round.name(evening.acts[round.done]))
        } else {
            s.reader.preview(round.name(act))
        }
    }
}

// MARK: - The meals

private struct SabbathLoavesBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SabbathLoaves
    let total: Int
    @State private var missed: Int?
    @State private var over: SabbathMeal?
    @State private var shake: CGFloat = 0
    @State private var frames = [SabbathMeal: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            ForEach(SabbathMeal.allCases, id: \.self) { row($0) }
            if !s.solved {
                PrayerHand(s: s, cards: Array(round.loaves.indices), height: 70, narrow: 4, space: "loaves", name: { round.loaves[$0] ? SabbathLoaves.whole : SabbathLoaves.broken }, shown: { round.placed[$0] == nil },
                           lit: { s.hint && round.loaves[$0] }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { loaf, point in if let meal = under(point) { give(loaf, meal) } }, tap: { give($0, round.next) }) { loaf in
                    art(round.loaves[loaf] ? "challah" : "challah_cut").padding(6)
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "loaves")
        .onAppear {
            s.begin(total: total, question: SabbathLoaves.question, source: "שתי חלות שלמות, זכר למן הכפול שירד ביום שישי", hint: true)
            s.onNumber = { if round.loaves.indices.contains($0) { give($0, round.next) } }
        }
    }

    private func under(_ point: CGPoint) -> SabbathMeal? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ loaf: Int, _ meal: SabbathMeal) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.serve(loaf, meal)
        if result == false {
            missed = loaf
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? SabbathLoaves.done : nil, missName: SabbathLoaves.needWhole) }
    }

    private func row(_ meal: SabbathMeal) -> some View {
        let there = s.solved ? 2 : round.count(meal), lit = over == meal || (s.hint && there < 2), shape = RoundedRectangle(cornerRadius: 20)
        return Button { s.reader.preview(meal.rawValue) } label: {
            GeometryReader { area in
                HStack(spacing: 0) {
                    HStack(spacing: 8) {
                        ForEach([1, 0], id: \.self) { i in
                            ZStack { if i < there { art("challah") } }
                                .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(.black.opacity(0.08), in: RoundedRectangle(cornerRadius: 16))
                        }
                    }
                    .padding(.horizontal, 10).padding(.vertical, area.size.height * 0.12)
                    VStack(spacing: 2) {
                        art(meal.picture).frame(maxHeight: 70)
                        label(meal.rawValue, 18, meal == .night ? .white : Color(hex: "17403A")).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                    }
                    .padding(8).frame(width: area.size.width * 0.3).frame(maxHeight: .infinity).background(Color(hex: meal.sky))
                }
            }
            .background(Color(hex: "FDFBF4")).clipShape(shape).overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(meal.rawValue) })).modifier(Placed(space: "loaves") { frames[meal] = $0 })
        .accessibilityLabel(meal.rawValue).accessibilityIdentifier("meal-\(meal)")
    }
}

// MARK: - The smells

private struct SabbathSmellsBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SabbathSmells
    let total: Int
    @State private var picked: SabbathSpice?
    @State private var missed: SabbathSpice?
    @State private var over: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var next: SabbathSpice? { s.hint && !s.solved ? picked ?? round.cards.first { !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            Button { s.reader.preview(round.custom) } label: {
                HStack(spacing: 12) {
                    label(round.custom, 22, .white)
                    art("spice_box").frame(height: 44)
                }
                .padding(6).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.custom) })).accessibilityIdentifier("title")
            ForEach(0..<3, id: \.self) { shelf($0) }
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 116, narrow: 3, space: "smells", name: \.rawValue, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { spice, point in if let shelf = under(point) { give(spice, shelf) } }, tap: pick) { SabbathFace(picture: $0.picture, name: $0.rawValue) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "smells")
        .onAppear {
            s.begin(total: total, question: SabbathSmells.question, source: round.ashkenaz ? "רבים מברכים בהבדלה ברכה אחת, כדי שלא לטעות" : "לכל צמח הברכה שלו", hint: true, narration: [say(round.custom)])
            s.onNumber = { if round.cards.indices.contains($0), !round.placed.contains(round.cards[$0]) { pick(round.cards[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ spice: SabbathSpice) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == spice ? nil : spice
        s.reader.preview(spice.rawValue)
    }

    private func give(_ spice: SabbathSpice, _ shelf: Int) {
        guard !s.solved, !round.placed.contains(spice) else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(spice, on: shelf)
        if result == false {
            missed = spice
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? SabbathSmells.done : nil, missName: round.custom) } else { s.reader.preview(spice.rawValue) }
    }

    private func shelf(_ i: Int) -> some View {
        let name = SabbathSpice.blessings[i], inside = (s.solved ? round.cards : round.placed).filter { round.shelf($0) == i }, shape = RoundedRectangle(cornerRadius: 16)
        let lit = over == i || next.map { round.shelf($0) == i } == true || (picked != nil && !s.solved)
        return Button { if let picked { give(picked, i) } else { s.reader.preview(name) } } label: {
            VStack(spacing: 0) {
                HStack(alignment: .bottom, spacing: 14) { ForEach(inside.reversed(), id: \.self) { art($0.picture).frame(maxWidth: 110) } }
                    .padding(.top, 8).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                label(name, 20).padding(.vertical, 5).frame(maxWidth: .infinity).background(Color(hex: "E9C58E"))
            }
            .background(LinearGradient(colors: [Color(hex: "8A5B36"), Color(hex: "6B4225")], startPoint: .top, endPoint: .bottom)).clipShape(shape)
            .overlay(shape.strokeBorder(lit ? Color(hex: "FFC23C") : Color.clear, lineWidth: 5))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) })).modifier(Placed(space: "smells") { frames[i] = $0 })
        .accessibilityLabel(name).accessibilityIdentifier("shelf-\(i)")
    }
}
