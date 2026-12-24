import SwiftUI

/// What else is seen when a wish comes true. `lap` is a whole turn from molad to molad.
enum MoonSight { case plain, solar, lunar, lap }

/// Where the moon should be: `days` after the molad, give or take `slack`. The `note` shows when it is there. Keep in sync with Compose.
struct MoonWish {
    /// The days from one molad to the next: 29 days, 12 hours and 793 parts of an hour.
    static let month: CGFloat = 29.53

    let name: String, days: [CGFloat], slack: CGFloat, note: String, sight: MoonSight

    init(_ name: String, _ days: [CGFloat], _ slack: CGFloat, _ note: String = "", _ sight: MoonSight = .plain) {
        self.name = name
        self.days = days
        self.slack = slack
        self.note = note
        self.sight = sight
    }

    /// A date is the night on which it begins, for an observer in Israel.
    static func date(_ name: String, _ day: Int, _ note: String) -> MoonWish { MoonWish(name, [CGFloat(day) - 0.5], 0.9, note) }

    /// How far an age is from a day of the month, forward or back.
    static func way(from age: CGFloat, to day: CGFloat) -> CGFloat { wrap(day - age + month * 1.5) - month / 2 }
    static func wrap(_ age: CGFloat) -> CGFloat { age - (age / month).rounded(.down) * month }

    func fits(_ age: CGFloat) -> Bool { days.contains { abs(Self.way(from: age, to: $0)) <= slack } }

    static let shapes: [MoonWish] = [
        MoonWish("ירח מלא", [14.75], 1.3),
        MoonWish("חצי ירח", [7.4, 22.1], 1.2),
        MoonWish("חרמש דק", [3, 26.5], 1.5),
        MoonWish("שמים בלי ירח", [0], 1),
    ]
    static let thin: [MoonWish] = [
        .date("ראש חודש", 1, "א׳ בחודש: חרמש דק מאוד"),
        .date("ראש השנה", 1, "א׳ בתשרי: בכסה ליום חגנו"),
    ]
    static let full: [MoonWish] = [
        .date("ליל הסדר", 15, "ט״ו בניסן: ירח מלא"),
        .date("סוכות", 15, "ט״ו בתשרי: ירח מלא"),
        .date("ט״ו בשבט", 15, "ט״ו בשבט: ירח מלא"),
        .date("ט״ו באב", 15, "ט״ו באב: ירח מלא"),
    ]
    static let quarters: [MoonWish] = [
        MoonWish("מולד", [0], 0.9, "הירח בין השמש לארץ, ולא רואים אותו"),
        MoonWish("רבע ראשון", [7.4], 0.9, "הצד הימני מואר"),
        MoonWish("ירח מלא", [14.75], 0.9, "הארץ בין השמש לירח"),
        MoonWish("רבע אחרון", [22.1], 0.9, "הצד השמאלי מואר"),
    ]
    static let dates: [MoonWish] = [
        .date("ראש השנה", 1, "א׳ בתשרי"),
        .date("יום הכיפורים", 10, "י׳ בתשרי"),
        .date("ליל הסדר", 15, "ט״ו בניסן"),
        .date("ל״ג בעומר", 18, "י״ח באייר"),
        .date("נר ראשון של חנוכה", 25, "כ״ה בכסלו"),
        .date("שבועות", 6, "ו׳ בסיוון"),
    ]
    static let eclipses: [MoonWish] = [
        MoonWish("ליקוי חמה", [0], 0.7, "רק במולד, כשהירח בדיוק בין השמש לארץ", .solar),
        MoonWish("ליקוי לבנה", [14.75], 0.7, "רק בירח מלא, כשהארץ בדיוק בין השמש לירח", .lunar),
    ]
    /// The first time to bless on the new moon, by custom.
    static let blessings: [MoonWish] = [
        MoonWish("תחילת קידוש לבנה: הרמב״ם", [1.6], 0.7, "מיד כשרואים אותה"),
        MoonWish("תחילת קידוש לבנה: אשכנזים", [3.6], 0.6, "אחרי 3 ימים מלאים, מעת לעת. כך גם מנהג תימנים"),
        MoonWish("תחילת קידוש לבנה: ספרדים", [7.5], 0.7, "אחרי 7 ימים מלאים, מעת לעת. כך גם חסידים ורבים מהתימנים"),
    ]
    /// A time that is right by all the customs.
    static let everyone = MoonWish("קידוש לבנה לכל המנהגים", [10.85], 3.8, "אחרי 7 ימים ועד אמצע החודש אפשר לברך לכל המנהגים")

    /// The place of `everyone` is wide, so the next wish must not be right there as well.
    static func blessed(_ wishes: [MoonWish]) -> [MoonWish] {
        let far: (MoonWish) -> Bool = { wish in wish.days.allSatisfy { abs($0 - everyone.days[0]) > wish.slack + everyone.slack } }
        var mixed = wishes.shuffled()
        if let next = mixed.firstIndex(where: far) { mixed.swapAt(0, next) }
        return [everyone] + mixed
    }
    static let lap = MoonWish("סיבוב שלם", [], 0, "כ״ט י״ב תשצ״ג: לכן בחודש 29 או 30 יום", .lap)
}

/// A moon that is moved through its month. In the window it is turned like a dial, and in `orbit` it is taken around the earth.
struct MoonSky {
    static let lovely = "ירח יפה!"

    let wishes: [MoonWish], orbit: Bool, shown: Bool
    private(set) var at = 0
    /// Days since a molad. It keeps growing over the months, so that whole turns can be counted.
    private(set) var age: CGFloat
    /// Whether the moon came to its place.
    private(set) var there = false
    private(set) var since: CGFloat

    init(_ wishes: [MoonWish], orbit: Bool, shown: Bool = false) {
        self.wishes = wishes
        self.orbit = orbit
        self.shown = shown
        let start: CGFloat = [10.7, 4.8, 18.3].first { !wishes[0].fits($0) } ?? 10.7
        age = start
        since = start
    }

    var wish: MoonWish { wishes[at] }
    var source: String { orbit ? "גוררים את הירח סביב הארץ ורואים איך הוא נראה מישראל" : "מחליקים על השמיים, והימים עוברים" }

    mutating func move(_ by: CGFloat) { if !there { age += by } }

    /// The moon was let go. A place that is not right yet is not a mistake.
    mutating func rest() -> Bool? {
        guard !there, wish.sight == .lap ? abs(age - since) >= MoonWish.month - 0.5 : wish.fits(age) else { return nil }
        there = true
        return at == wishes.count - 1 ? true : nil
    }

    mutating func next() -> Bool {
        guard there, at < wishes.count - 1 else { return false }
        there = false
        at += 1
        since = age
        return true
    }

    /// How many days are left to the closest right place, forward or back.
    var way: CGFloat {
        if wish.sight == .lap { return since + MoonWish.month - age }
        return wish.days.map { MoonWish.way(from: age, to: $0) }.min { abs($0) < abs($1) } ?? 0
    }
}

/// Moons that are hung on their days, over the arc of a month that goes from the right to the left.
struct MoonOrder {
    static let question = "מתי הירח כזה?", otherDay = "ביום אחר", done = "חודש שלם!"
    static let labels = [3: "ג׳", 7: "ז׳", 11: "י״א", 15: "ט״ו", 18: "י״ח", 22: "כ״ב", 27: "כ״ז"]
    static let month = labels.keys.sorted()

    let days: [Int], cards: [Int]
    private(set) var placed = Set<Int>()

    init(_ days: [Int]) {
        self.days = days
        cards = days.shuffled()
    }

    static func picture(_ day: Int) -> String { day == 15 ? "moon_full" : "moon_\(day)" }
    static func name(_ day: Int) -> String {
        switch day {
        case 3, 27: "חרמש דק"
        case 7, 22: "חצי ירח"
        case 15: "ירח מלא"
        default: "כמעט מלא"
        }
    }

    /// Puts the moon of `card` on `day`.
    mutating func put(_ card: Int, on day: Int) -> Bool? {
        guard !placed.contains(card), !placed.contains(day) else { return nil }
        guard card == day else { return false }
        placed.insert(day)
        return placed.count == days.count ? true : nil
    }
}

enum MoonTask {
    case sky(MoonSky), order(MoonOrder), sort(MelachotSort)

    static let growing = MelachotSorting(question: "מתמלא או מתמעט?", source: "בארץ ישראל: צד ימין מואר כשהירח מתמלא", done: "כל הכבוד!", miss: "בצד השני")

    var key: String {
        switch self {
        case .sky(let round): "\(round.orbit)\(round.wishes.map(\.name))"
        case .order(let round): "\(round.cards)"
        case .sort(let round): round.cards.compactMap(\.thing.picture).joined(separator: ",")
        }
    }

    static var grows: MoonTask {
        let cards = MoonOrder.month.filter { $0 != 15 }.map { MelachotCard(thing: MelachotThing(MoonOrder.name($0), MoonOrder.picture($0)), place: $0 < 15 ? 0 : 1) }
        return .sort(MelachotSort(growing, [MelachotThing("מתמלא"), MelachotThing("מתמעט")], cards.shuffled()))
    }

    static func deal(level: Level) -> [MoonTask] {
        func window(_ wishes: [MoonWish], shown: Bool = false) -> MoonTask { .sky(MoonSky(wishes, orbit: false, shown: shown)) }
        func orbit(_ wishes: [MoonWish]) -> MoonTask { .sky(MoonSky(wishes, orbit: true)) }
        let dates = Array(MoonWish.dates.shuffled().prefix(4))
        switch level {
        case .baby: return [window(Array(MoonWish.shapes.shuffled().prefix(3)), shown: true), window(MoonWish.shapes.shuffled(), shown: true), window(MoonWish.shapes.shuffled(), shown: true)]
        case .little:
            let nights = MoonWish.full.shuffled(), starts = MoonWish.thin.shuffled()
            return [window(MoonWish.shapes.shuffled()), .order(MoonOrder([3, 7, 15, 22, 27])), window([nights[0], starts[0], nights[1], starts[1]]), .order(MoonOrder(MoonOrder.month))]
        case .big: return [orbit(MoonWish.quarters.shuffled()), grows, orbit(MoonWish.blessed(Array(dates.prefix(3)))), .order(MoonOrder(MoonOrder.month))]
        case .teen: return [orbit(MoonWish.eclipses.shuffled() + [MoonWish.lap]), orbit(MoonWish.blessed(MoonWish.blessings)), grows, orbit(dates)]
        }
    }
}

struct MoonGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [MoonTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "MOON_PHASES:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    MoonTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: MoonTask) -> some View {
        switch task {
        case .sky(let round): MoonSkyBoard(s: s, round: round, total: rounds.count)
        case .order(let round): MoonOrderBoard(s: s, round: round, total: rounds.count)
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

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

private let night = Color(hex: "1B2248")

/// The part of the moon that is dark, as it is seen from Israel. The right side is lit while it fills.
private struct MoonShade: Shape {
    let age: CGFloat

    func path(in rect: CGRect) -> Path {
        let part = MoonWish.wrap(age) / MoonWish.month, r = min(rect.width, rect.height) / 2, side: CGFloat = part < 0.5 ? 1 : -1, edge = cos(2 * .pi * part) * r * side
        return Path { path in
            // Down the dark side, and then up along the edge of the light.
            for i in 0...40 {
                let turn = CGFloat(i) / 40 * .pi, at = CGPoint(x: rect.midX - side * r * sin(turn), y: rect.midY - r * cos(turn))
                if i == 0 { path.move(to: at) } else { path.addLine(to: at) }
            }
            for i in 0...40 {
                let turn = CGFloat(i) / 40 * .pi
                path.addLine(to: CGPoint(x: rect.midX + edge * sin(turn), y: rect.midY + r * cos(turn)))
            }
            path.closeSubpath()
        }
    }
}

private struct MoonFace: View {
    let age: CGFloat, side: CGFloat

    var body: some View { art("moon_full").overlay(MoonShade(age: age).fill(night.opacity(0.9))).frame(width: max(1, side), height: max(1, side)) }
}

private struct MoonStars: View {
    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 20)) { time in
            Canvas { ctx, size in
                let clock = moment(time.date)
                for i in 0...40 {
                    let r = 1 + CGFloat(i % 3) * 0.6, at = CGPoint(x: size.width * CGFloat(i * 37 % 100) / 100, y: size.height * CGFloat(i * 53 % 100) / 100)
                    ctx.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(0.4 + 0.3 * sin(clock * 1.6 + Double(i)))))
                }
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }
}

private struct MoonSkyBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MoonSky
    let total: Int
    @State private var last: CGFloat = 0

    private static let days = ["א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ז׳", "ח׳", "ט׳", "י׳", "י״א", "י״ב", "י״ג", "י״ד", "ט״ו", "ט״ז", "י״ז", "י״ח", "י״ט", "כ׳", "כ״א", "כ״ב", "כ״ג", "כ״ד", "כ״ה", "כ״ו", "כ״ז", "כ״ח", "כ״ט", "ל׳"]
    private var wish: MoonWish { round.wish }
    private var done: Bool { s.solved || round.there }
    /// A long note needs more time to be read, also before the round ends.
    private var long: Bool { wish.note.count > 40 }
    private var day: Int { min(29, max(0, Int(MoonWish.wrap(round.age)))) }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                ZStack {
                    LinearGradient(colors: [Color(hex: "0E1433"), Color(hex: "2C3873")], startPoint: .top, endPoint: .bottom)
                    MoonStars()
                    if round.orbit { space(area.size) } else { window(area.size) }
                }
                .frame(width: area.size.width, height: area.size.height)
                .overlay(alignment: .topTrailing) {
                    if round.shown && !done, let day = wish.days.first {
                        MoonFace(age: day, side: 54).padding(5).background(night, in: Circle()).padding(8).background(Color(hex: "FFF6DC"), in: RoundedRectangle(cornerRadius: 16)).padding(12).allowsHitTesting(false).accessibilityHidden(true)
                    }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            HStack(spacing: 10) {
                if done { if !wish.note.isEmpty { label(wish.note, 19).lineLimit(2) } } else {
                    // Time goes from right to left.
                    let way = round.way
                    arrow("◀", 1, "later", s.hint && way > 0)
                    label(wish.sight == .lap ? "\(Int(abs(round.age - round.since))) ימים" : Self.days[day], 26).lineLimit(1).frame(width: 110)
                    arrow("▶", -1, "earlier", s.hint && way < 0)
                }
            }
            .frame(height: 58)
        }
        .onAppear { s.begin(total: total, question: wish.name, source: round.source, hint: true) }
        // The next wish comes after this one was seen.
        .task(id: round.at * 2 + (round.there ? 1 : 0)) {
            guard round.there, !s.solved else { return }
            do { try await Task.sleep(for: .seconds(long ? (round.at == round.wishes.count - 1 ? 2.5 : 4.5) : 2.2)) } catch { return }
            if round.next() { s.ask(wish.name, source: round.source, after: MoonSky.lovely) } else if long { s.answer(true, completionName: MoonSky.lovely) }
        }
    }

    private func arrow(_ sign: String, _ by: CGFloat, _ id: String, _ lit: Bool) -> some View {
        Button {
            round.move(by)
            rest()
        } label: { label(sign, 22).frame(width: 84, height: 52).background(Color(hex: lit ? "FFC23C" : "D9DEF7"), in: RoundedRectangle(cornerRadius: 16)) }
            .buttonStyle(AnswerStyle(preview: {})).accessibilityIdentifier(id)
    }

    private func rest() {
        guard !s.solved else { return }
        s.dismissHint()
        if let result = round.rest(), !long { s.answer(result, completionName: MoonSky.lovely) }
    }

    private func window(_ size: CGSize) -> some View {
        let r = min(size.width * 0.32, size.height * 0.27), light = Double(0.5 - 0.5 * cos(2 * .pi * round.age / MoonWish.month)), high = size.height * 0.13
        return ZStack {
            Circle().fill(RadialGradient(colors: [Color(hex: "FFF1B8").opacity(0.55 * light), .clear], center: .center, startRadius: 0, endRadius: max(1, r * 1.7))).frame(width: r * 3.4, height: r * 3.4).position(x: size.width / 2, y: size.height * 0.4)
            MoonFace(age: round.age, side: r * 2).overlay { if done { Circle().stroke(Color(hex: "FFD35A"), lineWidth: 5).padding(-r * 0.12) } }.position(x: size.width / 2, y: size.height * 0.4)
            Ellipse().fill(Color(hex: "2F5A4A")).frame(width: size.width * 1.4, height: size.height * 0.5).position(x: size.width / 2, y: size.height * 1.09)
            art("house").frame(width: high, height: high).position(x: 24 + high / 2, y: size.height * 0.855)
            art("tree_green").frame(width: high, height: high).position(x: size.width - 24 - high / 2, y: size.height * 0.855)
            // The month as a string of thirty lights, from the right.
            ForEach(0..<30, id: \.self) { i in
                Circle().fill(i == day ? Color(hex: "FFD35A") : .white.opacity(0.53)).frame(width: i == day ? 14 : 6, height: i == day ? 14 : 6).position(x: size.width * (0.95 - 0.9 * CGFloat(i) / 29), y: size.height * 0.95)
            }
        }
        .contentShape(Rectangle())
        .gesture(DragGesture(minimumDistance: 4).onChanged { move in
            guard !done else { return }
            round.move(-(move.translation.width - last) / max(1, size.width) * MoonWish.month * 0.7)
            last = move.translation.width
        }.onEnded { _ in
            last = 0
            rest()
        })
        .accessibilityElement().accessibilityLabel(Self.days[day]).accessibilityIdentifier("sky")
    }

    @ViewBuilder private func space(_ size: CGSize) -> some View {
        let aside = size.width > size.height * 1.3, seen = aside ? min(size.width * 0.36, size.height) : size.height * 0.36
        if aside {
            HStack(spacing: 0) {
                fromEarth.frame(width: seen, height: size.height)
                orbit(CGSize(width: size.width - seen, height: size.height)).frame(width: size.width - seen, height: size.height)
            }
        } else {
            VStack(spacing: 0) {
                fromEarth.frame(width: size.width, height: seen)
                orbit(CGSize(width: size.width, height: size.height - seen)).frame(width: size.width, height: size.height - seen)
            }
        }
    }

    private var fromEarth: some View {
        GeometryReader { area in
            let r = min(area.size.width, area.size.height) * 0.33, at = CGPoint(x: area.size.width / 2, y: area.size.height * 0.54)
            ZStack {
                if done && wish.sight == .solar {
                    Circle().fill(RadialGradient(colors: [Color(hex: "FFE08A"), .clear], center: .center, startRadius: 0, endRadius: max(1, r * 1.6))).frame(width: r * 3.2, height: r * 3.2).position(at)
                    art("sun").frame(width: r * 2.8, height: r * 2.8).position(at)
                    Circle().fill(Color(hex: "0B0F26")).frame(width: r * 1.84, height: r * 1.84).position(at)
                } else {
                    MoonFace(age: round.age, side: r * 2).overlay { if done && wish.sight == .lunar { Circle().fill(Color(hex: "A3341F").opacity(0.69)) } }.position(at)
                }
                label("מבט מהארץ", 15, .white).lineLimit(1).position(x: at.x, y: 16)
            }
        }
        .background(night, in: RoundedRectangle(cornerRadius: 20)).overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(Color(hex: "8E9BD8"), lineWidth: 3)).padding(12).allowsHitTesting(false)
    }

    /// From above the north: the sun is on the right, and the moon goes against the clock.
    private func orbit(_ size: CGSize) -> some View {
        let mid = CGPoint(x: size.width * 0.44, y: size.height / 2), ring = max(1, min(size.width * 0.34, size.height * 0.4)), r = ring * 0.19
        func spot(_ age: CGFloat) -> CGPoint {
            let turn = 2 * CGFloat.pi * age / MoonWish.month
            return CGPoint(x: mid.x + cos(turn) * ring, y: mid.y - sin(turn) * ring)
        }
        let at = spot(round.age)
        return ZStack {
            Canvas { ctx, size in
                for i in -3...3 {
                    let y = mid.y + ring * 0.38 * CGFloat(i)
                    ctx.stroke(Path { path in
                        path.move(to: CGPoint(x: size.width * 0.05, y: y))
                        path.addLine(to: CGPoint(x: size.width, y: y))
                    }, with: .linearGradient(Gradient(colors: [.clear, Color(hex: "FFE08A").opacity(0.6)]), startPoint: .zero, endPoint: CGPoint(x: size.width, y: 0)), lineWidth: 2)
                }
                ctx.fill(Path(ellipseIn: CGRect(x: size.width - ring, y: mid.y - ring, width: ring * 2, height: ring * 2)), with: .radialGradient(Gradient(colors: [Color(hex: "FFD35A").opacity(0.8), .clear]), center: CGPoint(x: size.width, y: mid.y), startRadius: 0, endRadius: ring))
                ctx.stroke(Path(ellipseIn: CGRect(x: mid.x - ring, y: mid.y - ring, width: ring * 2, height: ring * 2)), with: .color(Color(hex: "C6CFF5").opacity(0.53)), lineWidth: 3)
                // The shadow of an eclipse falls away from the sun.
                let solar = [CGPoint(x: at.x, y: at.y - r), CGPoint(x: mid.x, y: mid.y - r * 0.4), CGPoint(x: mid.x, y: mid.y + r * 0.4), CGPoint(x: at.x, y: at.y + r)]
                let lunar = [CGPoint(x: mid.x, y: mid.y - r * 1.4), CGPoint(x: at.x - r * 1.4, y: at.y - r), CGPoint(x: at.x - r * 1.4, y: at.y + r), CGPoint(x: mid.x, y: mid.y + r * 1.4)]
                if done && (wish.sight == .solar || wish.sight == .lunar) {
                    ctx.fill(Path { path in
                        path.addLines(wish.sight == .solar ? solar : lunar)
                        path.closeSubpath()
                    }, with: .color(Color(hex: "05081C").opacity(0.8)))
                }
            }
            art("sun").frame(width: ring * 1.24, height: ring * 1.24).position(x: size.width, y: mid.y)
            art("earth").frame(width: r * 3.4, height: r * 3.4).overlay(dark.fill(Color(hex: "060A22").opacity(0.6)).padding(r * 0.1)).position(mid)
            if s.hint { ForEach(wish.days, id: \.self) { Circle().stroke(Color(hex: "FFC23C"), lineWidth: 5).frame(width: r * 2.6, height: r * 2.6).position(spot($0)) } }
            // The side of the moon that faces the sun is always lit.
            art("moon_full").overlay(dark.fill(Color(hex: "0E1433").opacity(0.87))).frame(width: r * 2, height: r * 2).overlay(Circle().stroke(done ? Color(hex: "FFD35A") : .white, lineWidth: 3).padding(-r * 0.15)).position(at)
        }
        .contentShape(Rectangle())
        .gesture(DragGesture(minimumDistance: 0).onChanged { move in
            guard !done else { return }
            let turn = -atan2(move.location.y - mid.y, move.location.x - mid.x) / (2 * .pi) * MoonWish.month
            round.move(MoonWish.way(from: round.age, to: turn))
        }.onEnded { _ in rest() })
        .accessibilityElement().accessibilityLabel(Self.days[day]).accessibilityIdentifier("orbit")
    }

    private var dark: some Shape { Circle().trim(from: 0.25, to: 0.75) }
}

private struct MoonOrderBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MoonOrder
    let total: Int
    @State private var picked: Int?
    @State private var over: Int?
    @State private var wrong: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let size = area.size, count = CGFloat(round.days.count), side = max(1, min(size.width / count * (size.width > size.height ? 0.86 : 1.25), size.height * 0.24, 120))
                ZStack {
                    LinearGradient(colors: [Color(hex: "0E1433"), Color(hex: "3A4890")], startPoint: .top, endPoint: .bottom)
                    MoonStars()
                    Ellipse().fill(Color(hex: "2F5A4A")).frame(width: size.width * 1.4, height: size.height * 0.5).position(x: size.width / 2, y: size.height * 1.17)
                    ForEach(round.days.indices, id: \.self) { i in
                        let part = CGFloat(i) / (count - 1), x = side / 2 + 8 + (size.width - side - 16) * (1 - part), y = size.height * 0.76 - (size.height * 0.76 - side * 0.7) * sin(.pi * part)
                        place(round.days[i], side).position(x: x, y: y)
                        label(MoonOrder.labels[round.days[i]] ?? "", 20, .white).lineLimit(1).position(x: x, y: y + side / 2 + 13)
                    }
                }
                .frame(width: size.width, height: size.height)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.cards, height: 78, narrow: 4, space: "moon", name: { MoonOrder.name($0) }, shown: { !round.placed.contains($0) }, lit: { picked == $0 }, shake: { wrong == $0 ? shake : 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { card, point in if let day = under(point) { put(card, day) } }, tap: { card in
                    picked = card
                    s.reader.preview(MoonOrder.name(card))
                }) { card in art(MoonOrder.picture(card)).padding(5).frame(width: 68, height: 68).background(night, in: RoundedRectangle(cornerRadius: 14)) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "moon")
        .onAppear { s.begin(total: total, question: MoonOrder.question, source: "הירח מתמלא עד ט״ו בחודש, ואז מתמעט", hint: true) }
    }

    private func place(_ day: Int, _ side: CGFloat) -> some View {
        let there = s.solved || round.placed.contains(day), lit = over == day || (s.hint && picked == day)
        return Button { if let picked, !there { put(picked, day) } else if there { s.reader.preview(MoonOrder.name(day)) } } label: {
            ZStack {
                Circle().fill(lit ? Color(hex: "FFC23C") : .white.opacity(0.2))
                if there { art(MoonOrder.picture(day)).padding(3).transition(.scale) }
                Circle().strokeBorder(Color(hex: "AEB9EC"), lineWidth: 3)
            }
            .frame(width: side, height: side)
        }
        .buttonStyle(AnswerStyle(preview: { if there { s.reader.preview(MoonOrder.name(day)) } })).modifier(Placed(space: "moon") { frames[day] = $0 }).animation(.spring(response: 0.4, dampingFraction: 0.5), value: there)
        .accessibilityLabel(MoonOrder.labels[day] ?? "").accessibilityValue(there ? MoonOrder.name(day) : "").accessibilityIdentifier("day-\(day)")
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func put(_ card: Int, _ day: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.put(card, on: day)
        if result == false {
            wrong = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? MoonOrder.done : nil, missName: MoonOrder.otherDay) } else { s.reader.preview(MoonOrder.name(card)) }
    }
}
