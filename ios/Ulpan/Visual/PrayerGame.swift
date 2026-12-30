import SwiftUI

/// A part of the day at `at`, from 0 at sunrise to 1 in the middle of the night. Keep in sync with Compose.
enum DayPart: String, CaseIterable {
    case morning = "בוקר", afternoon = "אחר הצהריים", night = "לילה"

    var at: CGFloat {
        switch self {
        case .morning: 0.16
        case .afternoon: 0.55
        case .night: 0.86
        }
    }
}

/// What a Jew says and does through the day.
enum Deed: String, CaseIterable {
    case modeh = "מודה אני", washing = "נטילת ידיים", dawn = "ברכות השחר", shacharit = "שחרית", mincha = "מנחה", arvit = "ערבית", shema = "קריאת שמע על המיטה"

    var picture: String {
        switch self {
        case .modeh: "wake_up"
        case .washing: "hand_washing"
        case .dawn: "siddur"
        case .shema: "bed_prayer"
        default: "synagogue"
        }
    }

    var time: DayPart {
        switch self {
        case .mincha: .afternoon
        case .arvit, .shema: .night
        default: .morning
        }
    }
}

/// A page that is added to the siddur.
enum PrayerExtra: String, CaseIterable {
    case hallel = "הלל", musaf = "מוסף", torah = "קריאת התורה", havdalah = "הבדלה", megillah = "מגילת אסתר", neilah = "נעילה"
}

/// A day with the parts that it adds to the prayer.
enum SpecialDay: String, CaseIterable {
    case newMonth = "ראש חודש", passover = "יום ראשון של פסח", shabbat = "שבת בבוקר", shabbatEnds = "מוצאי שבת", purim = "פורים בבוקר"
    case hanukkah = "חנוכה בבוקר", kippur = "יום הכיפורים", monday = "יום שני בבוקר"

    var picture: String {
        switch self {
        case .newMonth: "moon"
        case .passover: "wine"
        case .shabbat: "synagogue"
        case .shabbatEnds, .hanukkah: "candle"
        case .purim: "crown"
        case .kippur: "book"
        case .monday: "sun"
        }
    }

    var extras: [PrayerExtra] {
        switch self {
        case .newMonth, .passover: [.hallel, .torah, .musaf]
        case .shabbat: [.torah, .musaf]
        case .shabbatEnds: [.havdalah]
        case .purim: [.torah, .megillah]
        case .hanukkah: [.hallel, .torah]
        case .kippur: [.torah, .musaf, .neilah]
        case .monday: [.torah]
        }
    }
}

/// An addition inside the Amidah, and the number of its blessing. The leader says עננו as a blessing of its own, after גאולה and before רפואה.
enum AmidahSlip: String, CaseIterable {
    case rain = "משיב הרוח ומוריד הגשם", dew = "ותן טל ומטר", shabbatEnds = "אתה חוננתנו", come = "יעלה ויבוא", miracles = "על הניסים"
    case fast = "עננו: יחיד במנחה", leader = "עננו: שליח ציבור"

    var blessings: [Int] {
        switch self {
        case .rain: [2]
        case .dew: [9]
        case .shabbatEnds: [4]
        case .come: [17]
        case .miracles: [18]
        case .fast: [16]
        case .leader: [7, 8]
        }
    }
}

/// A weekday prayer in the Land of Israel, and what it adds.
enum AmidahDay: String, CaseIterable {
    case tevet = "חנוכה וראש חודש טבת", shevat = "מוצאי שבת בשבט", sukkot = "חול המועד סוכות", purim = "פורים", elul = "ראש חודש אלול", tenth = "עשרה בטבת, מנחה"

    var slips: [AmidahSlip] {
        switch self {
        case .tevet: [.rain, .dew, .come, .miracles]
        case .shevat: [.rain, .dew, .shabbatEnds]
        case .sukkot, .elul: [.come]
        case .purim: [.rain, .dew, .miracles]
        case .tenth: [.rain, .dew, .fast]
        }
    }
}

/// The player moves the sun and the moon over the house, and stops them when it is the time of the `deeds`.
struct SkyTimes {
    static let question = "הזיזו את השמש", done = "עברנו יום שלם!"

    let deeds: [Deed]
    let times: [DayPart]
    private(set) var at = 0
    private(set) var hour: CGFloat = 0.36

    init(_ deeds: [Deed], _ times: [DayPart]) {
        self.deeds = deeds
        self.times = times
    }

    mutating func move(to hour: CGFloat) { self.hour = min(0.98, max(0.02, hour)) }
    /// The sun rests at the nearest part of the day.
    var nearest: DayPart { times.min { abs($0.at - hour) < abs($1.at - hour) } ?? .morning }

    mutating func choose(_ time: DayPart) -> Bool? {
        guard at < deeds.count else { return nil }
        hour = time.at
        guard deeds[at].time == time else { return false }
        at += 1
        return at == deeds.count ? true : nil
    }
}

/// One thing in an order, with a picture or with `words` that it is known by.
struct PrayerStep {
    let name: String
    var picture: String?
    var words: String?
}

/// The player puts the steps in their order: the day under a sky that goes on, or the parts of the prayer on the page of a siddur.
struct PrayerOrder {
    static let question = "סדרו לפי הסדר", whatFirst = "מה בא קודם?", done = "הכול במקום!"
    static let morning = [Deed.modeh, .washing, .dawn, .shacharit].map { PrayerStep(name: $0.rawValue, picture: $0.picture) }
    static let day = [Deed.modeh, .shacharit, .mincha, .arvit, .shema].map { PrayerStep(name: $0.rawValue, picture: $0.picture) }
    /// The parts that all the customs share, in the order that they share.
    static let shacharit = [
        PrayerStep(name: "ברכות השחר", words: "הנותן לשכוי בינה"), PrayerStep(name: "פסוקי דזמרה", words: "אשרי יושבי ביתך"),
        PrayerStep(name: "קריאת שמע וברכותיה", words: "שמע ישראל"), PrayerStep(name: "תפילת העמידה", words: "מגן אברהם"), PrayerStep(name: "עלינו לשבח"),
    ]

    let steps: [PrayerStep]
    let book: Bool
    let cards: [Int]
    private(set) var placed = Set<Int>()

    init(_ steps: [PrayerStep], book: Bool) {
        self.steps = steps
        self.book = book
        cards = steps.indices.shuffled()
    }

    mutating func put(_ step: Int, at place: Int) -> Bool? {
        guard !placed.contains(step), !placed.contains(place) else { return nil }
        guard step == place else { return false }
        placed.insert(step)
        return placed.count == steps.count ? true : nil
    }
}

/// The player packs the siddur of one day with every part that the day adds.
struct SiddurPack {
    static let question = "הכינו את הסידור", notToday = "לא היום", done = "הסידור מוכן!"

    let day: SpecialDay
    let cards = PrayerExtra.allCases.shuffled()
    private(set) var packed = [PrayerExtra]()

    init(_ day: SpecialDay) { self.day = day }

    mutating func pack(_ extra: PrayerExtra) -> Bool? {
        guard !packed.contains(extra) else { return nil }
        guard day.extras.contains(extra) else { return false }
        packed.append(extra)
        return packed.count == day.extras.count ? true : nil
    }
}

/// The nineteen blessings of a weekday Amidah on two pages. The player puts every slip on its blessing. Without a day all the slips have a place,
/// and with a day only its own.
struct AmidahPages {
    static let whereQuestion = "באיזו ברכה?", whatQuestion = "מה מוסיפים?", done = "התפילה מוכנה!"
    static let blessings = [
        "אבות", "גבורות", "קדושת השם", "דעת", "תשובה", "סליחה", "גאולה", "רפואה", "ברכת השנים", "קיבוץ גלויות", "דין", "ברכת המינים", "צדיקים", "בניין ירושלים",
        "צמח דוד", "שומע תפילה", "עבודה: רצה", "הודאה: מודים", "שלום",
    ]

    let day: AmidahDay?
    let slips: [AmidahSlip]
    var page = 0
    private(set) var placed = [AmidahSlip: Int]()

    static let pages = [1...10, 11...19]
    static func compact(_ width: CGFloat) -> Bool { width < 600 }

    mutating func reveal(_ slip: AmidahSlip) {
        if let number = slip.blessings.first, let index = Self.pages.firstIndex(where: { $0.contains(number) }) {
            page = index
        }
    }

    init(_ day: AmidahDay?, _ slips: [AmidahSlip]) {
        self.day = day
        self.slips = slips
    }

    var needed: [AmidahSlip] { slips.filter { day?.slips.contains($0) ?? true } }
    var source: String {
        slips.contains(.leader) ? "שליח הציבור אומר עננו כברכה לעצמה בין גאולה לרפואה"
            : day == nil ? "הניחו כל תוספת על הברכה שלה" : "תפילה של יום חול בארץ ישראל"
    }

    /// `blessing` counts from 1.
    mutating func put(_ slip: AmidahSlip, on blessing: Int) -> Bool? {
        guard placed[slip] == nil else { return nil }
        guard needed.contains(slip), slip.blessings.contains(blessing) else { return false }
        placed[slip] = blessing
        return placed.count == needed.count ? true : nil
    }

    func reason(_ slip: AmidahSlip, _ blessing: Int) -> String { needed.contains(slip) ? Self.blessings[blessing - 1] : SiddurPack.notToday }
}

enum PrayerTask {
    case sky(SkyTimes), order(PrayerOrder), pack(SiddurPack), amidah(AmidahPages)

    var key: String {
        switch self {
        case .sky(let round): round.deeds.map(\.rawValue).joined(separator: ",")
        case .order(let round): "\(round.steps.count)\(round.book)\(round.cards)"
        case .pack(let round): round.day.rawValue
        case .amidah(let round): "\(round.day?.rawValue ?? "")\(round.day == nil ? round.slips.map(\.rawValue).sorted() : [])"
        }
    }

    static func deal(level: Level) -> [PrayerTask] {
        func deeds(_ time: DayPart) -> [Deed] { Deed.allCases.filter { $0.time == time }.shuffled() }
        switch level {
        case .baby:
            let mornings = deeds(.morning), nights = deeds(.night)
            return (0..<4).map { i in
                let pair = [mornings[i], nights[i % 2]]
                return .sky(SkyTimes(Bool.random() ? pair : pair.reversed(), [.morning, .night]))
            }
        case .little:
            func sky(_ deeds: [Deed]) -> PrayerTask { .sky(SkyTimes(deeds.shuffled(), DayPart.allCases)) }
            return [sky([.shacharit, .mincha, .arvit]), .order(PrayerOrder(PrayerOrder.morning, book: false)), sky([.shema, .mincha, .washing]),
                    .order(PrayerOrder(PrayerOrder.day, book: false))]
        case .big:
            let groups: [[SpecialDay]] = [[.newMonth, .passover], [.shabbat, .shabbatEnds], [.purim, .hanukkah, .kippur, .monday]]
            return [.order(PrayerOrder(PrayerOrder.shacharit, book: true))] + groups.compactMap { $0.randomElement() }.shuffled().map { .pack(SiddurPack($0)) }
        case .teen:
            let fast = [AmidahSlip.fast, .leader].shuffled()
            let rest = AmidahSlip.allCases.filter { !fast.contains($0) }.shuffled()
            func slips() -> [AmidahSlip] { AmidahSlip.allCases.filter { $0 != .leader }.shuffled() }
            let winter: AmidahDay = [.tevet, .shevat, .purim].randomElement()!, dry: AmidahDay = Bool.random() ? .sukkot : .elul
            return [
                .amidah(AmidahPages(nil, (Array(rest[0..<2]) + [fast[0]]).shuffled())), .amidah(AmidahPages(winter, slips())),
                .amidah(AmidahPages(nil, (Array(rest[2..<4]) + [fast[1]]).shuffled())), .amidah(AmidahPages(dry, slips())), .amidah(AmidahPages(.tenth, slips())),
            ]
        }
    }
}

struct PrayerGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [PrayerTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "PRAYER_ORDER:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    PrayerTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: PrayerTask) -> some View {
        switch task {
        case .sky(let round): SkyBoard(s: s, round: round, total: rounds.count)
        case .order(let round): PrayerOrderBoard(s: s, round: round, total: rounds.count)
        case .pack(let round): SiddurPackBoard(s: s, round: round, total: rounds.count)
        case .amidah(let round): AmidahBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.perek(size, .heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }

// MARK: - The sky

/// The colors of the sky, from the top and from the horizon, at every hour of the picture.
private struct SkyColors {
    private static let hours: [(CGFloat, Int, Int)] = [
        (0, 0x6C7FC4, 0xFFB27A), (0.14, 0x7EC8F2, 0xFDE3B5), (0.38, 0x4FB3F0, 0xC9ECFB), (0.6, 0x5FA8DE, 0xFFE6B5), (0.74, 0x6A5AA0, 0xFF8A5C),
        (0.84, 0x1B2350, 0x4B4788), (1, 0x0C1233, 0x1F2A5C),
    ]
    let top, low: Color

    init(_ t: CGFloat) {
        let next = max(1, Self.hours.firstIndex { $0.0 >= t } ?? Self.hours.count - 1), a = Self.hours[next - 1], b = Self.hours[next]
        let part = Double(min(1, max(0, (t - a.0) / (b.0 - a.0))))
        top = Self.mix(a.1, b.1, part)
        low = Self.mix(a.2, b.2, part)
    }

    static func mix(_ a: Int, _ b: Int, _ part: Double) -> Color {
        func channel(_ shift: Int) -> Double { (Double(a >> shift & 255) * (1 - part) + Double(b >> shift & 255) * part) / 255 }
        return Color(red: channel(16), green: channel(8), blue: channel(0))
    }
}

/// The sun, the moon and the hills at the hour `t`. The day goes from right to left.
private struct SkyArt: View, Animatable {
    var t: CGFloat
    let goal: CGFloat?
    private static let dusk: CGFloat = 0.75

    var animatableData: CGFloat {
        get { t }
        set { t = newValue }
    }

    var body: some View {
        let night = min(1, max(0, (t - 0.7) / 0.16))
        GeometryReader { area in
            ZStack(alignment: .bottom) {
                Canvas { ctx, size in draw(size, in: &ctx) }
                art("house").frame(width: min(area.size.width * 0.42, area.size.height * 0.36), height: min(area.size.width * 0.42, area.size.height * 0.36))
                    .colorMultiply(SkyColors.mix(0xFFFFFF, 0x6F7CA8, Double(night))).padding(.bottom, area.size.height * 0.1)
            }
        }
    }

    private func light(_ t: CGFloat, _ size: CGSize) -> CGPoint {
        let high = t < Self.dusk ? sin(t / Self.dusk * .pi) * 0.5 : min(1, (t - Self.dusk) / 0.1) * 0.44
        return CGPoint(x: size.width * (1 - t), y: size.height * (0.62 - high))
    }

    private func draw(_ size: CGSize, in ctx: inout GraphicsContext) {
        func dot(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(color))
        }
        let sky = SkyColors(t), night = min(1, max(0, (t - 0.76) / 0.1)), r = min(size.width, size.height) * 0.085
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [sky.top, sky.low]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height * 0.72)))
        if night > 0 {
            for i in 0..<44 {
                let n = CGFloat(i), x = (n * 0.754878).truncatingRemainder(dividingBy: 1), y = (n * 0.56984 + 0.07).truncatingRemainder(dividingBy: 1) * 0.52
                dot(size.width * x, size.height * y, 1.1 + CGFloat(i % 3) * 0.7, .white.opacity(Double(night) * (0.55 + 0.4 * sin(Double(i)))))
            }
        }
        if let goal {
            let point = light(goal, size)
            dot(point.x, point.y, r * 1.8, Color(hex: "FFE08A").opacity(0.67))
        }
        let here = light(t, size)
        if t < Self.dusk {
            dot(here.x, here.y, r * 1.7, Color(hex: "FFF3B0").opacity(0.33))
            dot(here.x, here.y, r, Color(hex: "FFCB2E"))
            dot(here.x - r * 0.12, here.y - r * 0.12, r * 0.72, Color(hex: "FFE27A"))
        } else {
            dot(here.x, here.y, r * 1.55, .white.opacity(0.2))
            dot(here.x, here.y, r, Color(hex: "F6F0D2"))
            for (x, y, s) in [(-0.35, -0.2, 0.2), (0.25, 0.3, 0.26), (0.3, -0.4, 0.13)] as [(CGFloat, CGFloat, CGFloat)] { dot(here.x + r * x, here.y + r * y, r * s, Color(hex: "DDD3AC")) }
        }
        let dark = Double(night) * 0.62
        ctx.fill(Path(ellipseIn: CGRect(x: -size.width * 0.3, y: size.height * 0.6, width: size.width * 1.1, height: size.height * 0.8)), with: .color(SkyColors.mix(0x9CCB6B, 0x14233A, dark)))
        ctx.fill(Path(ellipseIn: CGRect(x: size.width * 0.2, y: size.height * 0.64, width: size.width * 1.2, height: size.height * 0.8)), with: .color(SkyColors.mix(0x7DB954, 0x10203A, dark)))
    }
}

private struct SkyBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SkyTimes
    let total: Int

    private var deed: Deed? { s.solved || round.at >= round.deeds.count ? nil : round.deeds[round.at] }

    var body: some View {
        let done = s.solved ? round.deeds.count : round.at, hour = s.solved ? round.deeds[round.deeds.count - 1].time.at : round.hour
        VStack(spacing: 10) {
            GeometryReader { area in
                ZStack(alignment: .bottomLeading) {
                    SkyArt(t: hour, goal: s.hint ? deed?.time.at : nil)
                    ForEach(round.times, id: \.self) { time in
                        column(time, done).position(x: min(area.size.width - 66, max(66, area.size.width * (1 - time.at))), y: area.size.height - 68)
                    }
                }
                .contentShape(Rectangle())
                .teaches("sky", !s.solved) { size in
                    let x = 1 - CGFloat(hour), y = size.height * 0.35
                    return [CGPoint(x: size.width * x, y: y), CGPoint(x: size.width * (x > 0.5 ? x - 0.35 : x + 0.35), y: y)]
                }
                .gesture(DragGesture(minimumDistance: 4).onChanged { value in
                    guard !s.solved else { return }
                    s.dismissHint()
                    round.move(to: 1 - value.location.x / max(1, area.size.width))
                }.onEnded { _ in choose(round.nearest) })
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).accessibilityElement(children: .contain).accessibilityIdentifier("sky")
            if let deed {
                Button { s.reader.preview(deed.rawValue) } label: {
                    HStack(spacing: 18) {
                        label(deed.rawValue, 25).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                        art(deed.picture).aspectRatio(1, contentMode: .fit)
                    }
                    .padding(10).frame(maxWidth: .infinity).frame(height: 124).background(.white, in: RoundedRectangle(cornerRadius: 22))
                    .overlay(RoundedRectangle(cornerRadius: 22).strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(deed.rawValue) })).accessibilityIdentifier("deed")
            }
        }
        .onAppear {
            s.begin(total: total, question: SkyTimes.question, source: "גררו את השמש לשעה הנכונה", hint: true, narration: [say(round.deeds[0].rawValue)])
            s.onNumber = { if round.times.indices.contains($0) { choose(round.times[$0]) } }
        }
    }

    private func choose(_ time: DayPart) {
        guard !s.solved else { return }
        s.dismissHint()
        var next = round
        let result = next.choose(time)
        withAnimation(.easeInOut(duration: 0.7)) { round = next }
        if let result {
            s.answer(result, completionName: result ? SkyTimes.done : nil, missName: time.rawValue)
        } else if let deed {
            s.reader.preview(deed.rawValue)
        }
    }

    /// Everything that was already done stays under its hour.
    private func column(_ time: DayPart, _ done: Int) -> some View {
        VStack(spacing: 4) {
            Spacer(minLength: 0)
            ForEach(round.deeds.prefix(done).filter { $0.time == time }, id: \.self) { deed in
                art(deed.picture).padding(5).frame(width: 76, height: 76).background(.white.opacity(0.9), in: RoundedRectangle(cornerRadius: 14)).allowsHitTesting(false)
            }
            Button { choose(time) } label: {
                label(time.rawValue, 17).fixedSize().padding(.horizontal, 10).padding(.vertical, 5).background(.white.opacity(0.9), in: RoundedRectangle(cornerRadius: 12))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(time.rawValue) })).disabled(s.solved).accessibilityIdentifier("time-\(time)")
        }
        .frame(width: 124, height: 120)
    }
}

// MARK: - Cards that are dragged

/// The cards that wait below a board. A used card leaves its place empty. Only the face of a card is dragged, and a card of `words` moves whole. `drop` gets the place under the finger.
struct PrayerHand<Card: Hashable, Face: View>: View {
    @ObservedObject var s: GameSession
    let cards: [Card]
    let height: CGFloat
    var narrow = 2
    var words = false
    /// The cards stay after they were used.
    var endless = false
    var paper: (Card) -> Color = { _ in .white }
    let space: String
    let name: (Card) -> String
    let shown: (Card) -> Bool
    let lit: (Card) -> Bool
    let shake: (Card) -> CGFloat
    let hover: (CGPoint?) -> Void
    let drop: (Card, CGPoint) -> Void
    let tap: (Card) -> Void
    @ViewBuilder let face: (Card) -> Face
    @State private var held: Card?
    @State private var drag = CGSize.zero
    @State private var width: CGFloat = 0

    var body: some View {
        let columns = width > 620 ? min(cards.count, 6) : narrow, rows = stride(from: 0, to: cards.count, by: columns).map { Array(cards[$0..<min($0 + columns, cards.count)]) }
        let wide = max(1, min((width - 8 * CGFloat(columns - 1)) / CGFloat(columns), 220))
        VStack(spacing: 8) {
            ForEach(rows, id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(row.reversed(), id: \.self) { item in
                        Group {
                            // A hidden card can stay in the accessibility tree, so a used card is removed. A held card stays until its drag ends.
                            if shown(item) || held == item { card(item) } else { Color.clear.allowsHitTesting(false) }
                        }
                        .frame(width: wide, height: height)
                    }
                }
                .zIndex(row.contains { $0 == held } ? 1 : 0)
            }
        }
        .frame(maxWidth: .infinity)
        .background(GeometryReader { area in Color.clear.onAppear { width = area.size.width }.onChange(of: area.size.width) { _, new in width = new } })
        .modifier(HasCards(single: cards.count == 1) { cards.flatMap { [shown($0), lit($0)] } })
    }

    private func card(_ card: Card) -> some View {
        let shape = RoundedRectangle(cornerRadius: 18), visible = shown(card), bright = lit(card), moves = held == card
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named(space)).onChanged { move in
            if held != card {
                s.pairs.lift()
                s.reader.preview(name(card))
            }
            held = card
            drag = move.translation
            hover(move.location)
            s.pairs.over(space, move.location)
        }.onEnded { move in
            held = nil
            drag = .zero
            hover(nil)
            s.pairs.drop(space, move.location) { drop(card, move.location) }
        }
        return Button {
            s.pairs.tap(space, endless: endless, read: { s.reader.preview(name(card)) }, drop: { drop(card, $0) }, otherwise: { tap(card) })
        } label: {
            face(card).environment(\.carry, moves && !words ? drag : .zero).padding(4).frame(maxWidth: .infinity, maxHeight: .infinity)
                .carried(moves && !words, drag).background(paper(card), in: shape)
                .overlay(shape.strokeBorder(Color(hex: bright ? "E79D13" : "DFD5BF"), lineWidth: bright ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(name(card)) }))
        .teaches("card", visible && !s.solved && card == cards.first(where: shown)) { size in
            let middle = CGPoint(x: size.width / 2, y: size.height * 0.4)
            return [middle, CGPoint(x: middle.x, y: middle.y - 150)]
        }
        .modifier(Shake(amount: shake(card))).carried(moves && words, drag).zIndex(moves ? 1 : 0)
        .opacity(visible ? 1 : 0).allowsHitTesting(visible).accessibilityHidden(!visible)
        .accessibilityLabel(name(card)).accessibilityIdentifier("card-\(card)")
    }
}

// MARK: - The order

private struct PrayerOrderBoard: View {
    @ObservedObject var s: GameSession
    @State var round: PrayerOrder
    let total: Int
    @State private var picked: Int?
    @State private var missed: Int?
    @State private var over: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var next: Int? { s.hint && !s.solved ? round.steps.indices.first { !round.placed.contains($0) } : nil }

    var body: some View {
        VStack(spacing: 10) {
            VStack(spacing: 0) { ForEach(round.steps.indices, id: \.self) { place($0) } }
                .padding(round.book ? 8 : 0).background(Color(hex: round.book ? "2F4F8A" : "FFFFFF")).clipShape(RoundedRectangle(cornerRadius: 22))
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: round.book ? 62 : 104, narrow: round.book ? 2 : 3, words: round.steps[0].picture == nil, space: "order", name: { round.steps[$0].name }, shown: { !round.placed.contains($0) },
                           lit: { picked == $0 || next == $0 }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap(under) },
                           drop: { card, point in if let place = under(point) { give(card, place) } }, tap: pick) { step in
                    VStack(spacing: 0) {
                        if let picture = round.steps[step].picture { art(picture) }
                        label(round.steps[step].name, 16).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).staysOnCard()
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "order")
        .onAppear {
            s.begin(total: total, question: PrayerOrder.question, source: round.book ? "הסדר המשותף לכל העדות" : "מתחילים מהבוקר", hint: true)
            s.onNumber = { if round.cards.indices.contains($0), !round.placed.contains(round.cards[$0]) { pick(round.cards[$0]) } }
        }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func pick(_ step: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == step ? nil : step
        s.reader.preview(round.steps[step].name)
    }

    private func give(_ step: Int, _ place: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(step, at: place)
        if result == false {
            missed = step
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? PrayerOrder.done : nil, missName: PrayerOrder.whatFirst)
        } else if round.placed.contains(step) {
            s.reader.preview(round.steps[step].name)
        }
    }

    private func place(_ i: Int) -> some View {
        let step = round.steps[i], done = s.solved || round.placed.contains(i), lit = over == i || next == i || (picked != nil && !done)
        let hours: CGFloat = round.steps.last?.picture == "bed_prayer" ? 0.95 : 0.38, sky = SkyColors(CGFloat(i) / CGFloat(round.steps.count - 1) * hours)
        return Button { if let picked { give(picked, i) } else { s.reader.preview(done ? step.name : Pairs.placeNames[i]) } } label: {
            HStack(spacing: 12) {
                if done {
                    VStack(spacing: 0) {
                        label(step.name, 20).lineLimit(1).minimumScaleFactor(0.7).padding(.horizontal, round.book ? 0 : 10).padding(.vertical, 3)
                            .background(.white.opacity(round.book ? 0 : 0.9), in: RoundedRectangle(cornerRadius: 10))
                        if let words = step.words { label("\(words)…", 16, Color(hex: "7A5A2E")).lineLimit(1) }
                    }
                    if let picture = step.picture { art(picture).padding(3).frame(maxWidth: 110).background(.white.opacity(0.9), in: RoundedRectangle(cornerRadius: 12)) }
                }
                label("\(i + 1)", 22).padding(.horizontal, 11).padding(.vertical, 2).background(Color(hex: "FFE36B"), in: Capsule())
            }
            .padding(.horizontal, 12).padding(.vertical, 4).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
            .background(LinearGradient(colors: round.book ? [Color(hex: "F3E6C6"), Color(hex: "FFFAEB")] : [sky.low, sky.top], startPoint: .leading, endPoint: .trailing))
            .overlay(Rectangle().strokeBorder(lit ? Color(hex: "E79D13") : Color.black.opacity(0.13), lineWidth: lit ? 4 : 1))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(done ? step.name : Pairs.placeNames[i]) })).modifier(Placed(space: "order") { frames[i] = $0 })
        .accessibilityLabel(done ? step.name : "\(i + 1)").accessibilityIdentifier("place-\(i)")
    }
}

// MARK: - The siddur

/// An open siddur.
private struct OpenBook: View {
    var body: some View {
        GeometryReader { area in
            let wide = max(1, area.size.width / 2 - 7), high = max(1, area.size.height - 14), paper = Color(hex: "FFFAEB"), fold = Color(hex: "E9D9B2")
            RoundedRectangle(cornerRadius: 18).fill(Color(hex: "2F4F8A"))
            ForEach([true, false], id: \.self) { left in
                RoundedRectangle(cornerRadius: 10).fill(LinearGradient(colors: left ? [paper, paper, fold] : [fold, paper, paper], startPoint: .leading, endPoint: .trailing))
                    .frame(width: wide, height: high).offset(x: left ? 7 : area.size.width / 2, y: 7)
            }
        }
    }
}

private struct SiddurPackBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SiddurPack
    let total: Int
    @State private var missed: PrayerExtra?
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    var body: some View {
        let inside = s.solved ? round.day.extras : round.packed
        VStack(spacing: 10) {
            ZStack {
                OpenBook()
                HStack(spacing: 14) {
                    VStack(spacing: 12) {
                        ForEach(round.day.extras.indices, id: \.self) { i in
                            let extra = inside.indices.contains(i) ? inside[i] : nil, shape = RoundedRectangle(cornerRadius: 12)
                            ZStack { if let extra { label(extra.rawValue, 19, .white).lineLimit(2).minimumScaleFactor(0.7) } }
                                .frame(maxWidth: .infinity, maxHeight: 84).background(extra == nil ? Color.black.opacity(0.08) : Color(hex: "3FA35B"), in: shape)
                                .overlay(shape.strokeBorder(Color(hex: extra == nil ? "CBB684" : "2E8B45"), lineWidth: 2)).accessibilityIdentifier("pocket-\(i)")
                        }
                    }
                    .frame(maxWidth: .infinity)
                    Button { s.reader.preview(round.day.rawValue) } label: {
                        VStack(spacing: 14) {
                            art(round.day.picture).frame(maxWidth: 130, maxHeight: 130)
                            label(round.day.rawValue, 25).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Rectangle())
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.day.rawValue) })).accessibilityIdentifier("day")
                }
                .padding(20)
                if over { RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: "E79D13"), lineWidth: 5).allowsHitTesting(false) }
            }
            .modifier(Placed(space: "pack") { frame = $0 }).accessibilityElement(children: .contain).accessibilityIdentifier("siddur")
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 66, words: true, space: "pack", name: \.rawValue, shown: { !round.packed.contains($0) },
                           lit: { s.hint && round.day.extras.contains($0) }, shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.map { frame.contains($0) } ?? false },
                           drop: { extra, point in if frame.contains(point) { give(extra) } }, tap: give) { extra in
                    label(extra.rawValue, 19).lineLimit(2).minimumScaleFactor(0.7)
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "pack")
        .onAppear {
            s.begin(total: total, question: SiddurPack.question, source: "מה מוסיפים היום? אין היום מועד נוסף", hint: true, narration: [say(round.day.rawValue)])
            s.onNumber = { if round.cards.indices.contains($0) { give(round.cards[$0]) } }
        }
    }

    private func give(_ extra: PrayerExtra) {
        guard !s.solved, !round.packed.contains(extra) else { return }
        s.dismissHint()
        let result = round.pack(extra)
        if result == false {
            missed = extra
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? SiddurPack.done : nil, missName: SiddurPack.notToday) } else { s.reader.preview(extra.rawValue) }
    }
}

private struct AmidahBoard: View {
    @Environment(\.gameViewportWidth) private var viewportWidth
    @Environment(\.pageWideBook) private var pageWideBook
    @ObservedObject var s: GameSession
    @State var round: AmidahPages
    let total: Int
    @State private var picked: AmidahSlip?
    @State private var missed: AmidahSlip?
    @State private var over: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var next: AmidahSlip? {
        guard s.hint, !s.solved else { return nil }
        if let picked, round.needed.contains(picked) { return picked }
        return round.needed.first { round.placed[$0] == nil }
    }

    var body: some View {
        GeometryReader { area in
            let paged = AmidahPages.compact(viewportWidth ?? area.size.width) || pageWideBook
            content(compact: paged, height: area.size.height)
                .onChange(of: paged && s.hint) { _, showHint in
                    if showHint, let next { round.reveal(next) }
                }
        }
        .coordinateSpace(name: "amidah")
        .onAppear {
            s.begin(total: total, question: round.day == nil ? AmidahPages.whereQuestion : AmidahPages.whatQuestion, source: round.source, hint: true,
                    narration: round.day.map { [say($0.rawValue)] } ?? [])
            s.onNumber = { if round.slips.indices.contains($0), round.placed[round.slips[$0]] == nil { pick(round.slips[$0]) } }
        }
    }

    private func content(compact: Bool, height: CGFloat) -> some View {
        // Pass a fresh snapshot to FlipBook so already-realized pages also redraw.
        let state = round, highlight = over ?? next?.blessings.first
        return VStack(spacing: 6) {
            if let day = round.day {
                Button { s.reader.preview(day.rawValue) } label: {
                    label(day.rawValue, 21).lineLimit(1).minimumScaleFactor(0.7).padding(.vertical, 5).frame(maxWidth: .infinity).background(Color(hex: "FFE36B"), in: RoundedRectangle(cornerRadius: 12))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(day.rawValue) })).accessibilityIdentifier("day")
            }
            if compact {
                LessonBook(count: AmidahPages.pages.count, page: $round.page, unlocked: !s.solved,
                           hintPage: next?.blessings.first.map { $0 <= 10 ? 0 : 1 },
                           title: { $0 == 0 ? "ברכות א׳–י׳" : "ברכות י״א–י״ט" },
                           destinations: { index in
                    // Each hosted page is a separate SwiftUI tree. Only register the
                    // visible page's destinations in the coordinate space of PrayerHand.
                    sheet(index, state, highlight, compact: true, targets: true)
                        .id(index).allowsHitTesting(false).accessibilityHidden(true)
                }) { index in
                    sheet(index, state, highlight, compact: true)
                        .background(Color(hex: "FFFAEB"), in: RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(hex: "2F4F8A"), lineWidth: 5)
                            .allowsHitTesting(false))
                }
            } else {
                ZStack {
                    OpenBook()
                    HStack(spacing: 16) {
                        sheet(1, state, highlight, compact: false)
                        sheet(0, state, highlight, compact: false)
                    }
                    .padding(12)
                }
            }
            if !s.solved {
                PrayerHand(s: s, cards: round.slips, height: min(52, max(36, height * 0.09)), narrow: 3, words: true,
                           space: "amidah", name: \.rawValue, shown: { round.placed[$0] == nil }, lit: { picked == $0 || next == $0 },
                           shake: { missed == $0 ? shake : 0 }, hover: { point in over = point.flatMap { under($0, compact) } },
                           drop: { slip, point in if let blessing = under(point, compact) { give(slip, blessing) } }, tap: pick) { slip in
                    label(slip.rawValue, 16).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center)
                }
                .zIndex(1)
            }
        }
    }

    private func under(_ point: CGPoint, _ compact: Bool) -> Int? {
        frames.first { (!compact || AmidahPages.pages[round.page].contains($0.key)) && $0.value.contains(point) }?.key
    }

    private func pick(_ slip: AmidahSlip) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = picked == slip ? nil : slip
        s.reader.preview(slip.rawValue)
    }

    private func give(_ slip: AmidahSlip, _ blessing: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(slip, on: blessing)
        if result == false {
            missed = slip
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result {
            s.answer(result, completionName: result ? AmidahPages.done : nil, missName: result ? nil : round.reason(slip, blessing))
        } else if round.placed[slip] != nil {
            s.reader.preview(slip.rawValue)
        }
    }

    private func sheet(_ index: Int, _ state: AmidahPages, _ highlight: Int?, compact: Bool, targets: Bool = false) -> some View {
        GeometryReader { area in
            let height = max(1, (area.size.height - 18) / 10)
            VStack(spacing: 2) {
                ForEach(Array(AmidahPages.pages[index]), id: \.self) { n in
                    Group {
                        if targets {
                            let card = Pairs.Card(key: n, read: { s.reader.preview(AmidahPages.blessings[n - 1]) })
                            Color.clear.modifier(Placed(space: "amidah", card: card) { frames[n] = $0 })
                        } else if compact {
                            row(n, state, highlight, compact: true)
                        } else {
                            row(n, state, highlight, compact: false).modifier(Placed(space: "amidah") { frames[n] = $0 })
                        }
                    }
                    .frame(height: height)
                }
            }
        }
        .padding(compact ? 8 : 0)
        .environment(\.layoutDirection, .leftToRight)
    }

    private func row(_ n: Int, _ state: AmidahPages, _ highlight: Int?, compact: Bool) -> some View {
        let slip = state.placed.first(where: { $0.value == n })?.key
        let lit = highlight == n, shape = RoundedRectangle(cornerRadius: 7), name = AmidahPages.blessings[n - 1]
        return Button {
            if compact && !s.solved {
                guard AmidahPages.pages[round.page].contains(n), let frame = frames[n] else { return }
                let point = CGPoint(x: frame.midX, y: frame.midY)
                s.pairs.tapped("amidah", at: point, read: { s.reader.preview(name) }) {
                    if let picked { give(picked, n) }
                }
            } else if let picked { give(picked, n) } else { s.reader.preview(name) }
        } label: {
            HStack(spacing: 5) {
                if let slip { label(slip.rawValue, 12, Color(hex: "1E6B36")).lineLimit(1).minimumScaleFactor(0.6) }
                label(name, 14).lineLimit(1).minimumScaleFactor(0.7)
                label("\(n)", 12, Color(hex: "9A7B3C")).frame(minWidth: 15)
            }
            .padding(.horizontal, 5).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .trailing)
            .background(slip != nil ? Color(hex: "CDEBCF") : lit ? Color(hex: "FFE9A8") : Color.clear, in: shape)
            .overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color(hex: "A98B4A").opacity(0.2), lineWidth: lit ? 3 : 1)).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(name) }))
        .accessibilityLabel(name).accessibilityValue(slip?.rawValue ?? "")
        .accessibilityIdentifier("blessing-\(n)")
    }
}
