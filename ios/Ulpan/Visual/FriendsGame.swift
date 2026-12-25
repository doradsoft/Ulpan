import SwiftUI

/// Somebody or something in a comic. `x` is its middle and `foot` its bottom, as parts of the frame, and `height` is a part of the frame's size. Keep everything here in sync with Compose.
struct FriendsActor: Hashable {
    let picture: String, x: CGFloat, foot: CGFloat, height: CGFloat

    init(_ picture: String, _ x: CGFloat, _ foot: CGFloat, _ height: CGFloat) {
        self.picture = picture
        self.x = x
        self.foot = foot
        self.height = height
    }
}

/// Something that the player may carry, with its name.
struct FriendsMover: Hashable {
    let name: String, actor: FriendsActor
}

enum FriendsBackdrop { case bus, home, street }

/// A comic of three frames. In the middle one the first of the movers has to go to the first of the targets.
struct FriendsStory {
    static let done = "תודה רבה!"

    let backdrop: FriendsBackdrop, question: String, source: String, miss: String
    let before: [FriendsActor], thought: String, still: [FriendsActor], movers: [FriendsMover], targets: [FriendsActor], after: [FriendsActor], end: [FriendsActor]

    static let all = [teddy, bags, guest, charity, bus, chair]
    static let teddy = FriendsStory(
        backdrop: .street, question: "של מי הדובי?", source: "השבת אבידה, דברים כ״ב", miss: "לא שלו",
        before: [FriendsActor("kid_girl_sad", 0.4, 0.95, 0.72), FriendsActor("teddy", 0.82, 0.96, 0.2)], thought: "teddy",
        still: [FriendsActor("kid_girl_sad", 0.2, 0.95, 0.66), FriendsActor("kid_friend", 0.8, 0.95, 0.68)], movers: [FriendsMover(name: "דובי", actor: FriendsActor("teddy", 0.5, 0.97, 0.24))],
        targets: [FriendsActor("kid_girl_sad", 0.2, 0.95, 0.66), FriendsActor("kid_friend", 0.8, 0.95, 0.68)],
        after: [FriendsActor("kid_girl", 0.2, 0.95, 0.66), FriendsActor("kid_friend", 0.8, 0.95, 0.68), FriendsActor("teddy", 0.35, 0.72, 0.24)],
        end: [FriendsActor("kid_girl", 0.42, 0.95, 0.72), FriendsActor("teddy", 0.66, 0.72, 0.26)]
    )
    static let bags = FriendsStory(
        backdrop: .home, question: "איך עוזרים לאימא?", source: "כיבוד הורים", miss: "לא זה",
        before: [FriendsActor("mom", 0.4, 0.96, 0.76), FriendsActor("basket", 0.68, 0.97, 0.26)], thought: "basket",
        still: [FriendsActor("mom", 0.2, 0.96, 0.74), FriendsActor("kid_boy_wave", 0.8, 0.96, 0.66)], movers: [FriendsMover(name: "סל", actor: FriendsActor("basket", 0.38, 0.97, 0.26)), FriendsMover(name: "כדור", actor: FriendsActor("ball", 0.58, 0.97, 0.18))],
        targets: [FriendsActor("kid_boy_wave", 0.8, 0.96, 0.66), FriendsActor("mom", 0.2, 0.96, 0.74)],
        after: [FriendsActor("mom", 0.2, 0.96, 0.74), FriendsActor("kid_boy", 0.78, 0.96, 0.66), FriendsActor("basket", 0.9, 0.88, 0.26), FriendsActor("ball", 0.55, 0.97, 0.18)],
        end: [FriendsActor("mom", 0.3, 0.96, 0.76), FriendsActor("kid_boy", 0.68, 0.96, 0.66), FriendsActor("basket", 0.88, 0.84, 0.26)]
    )
    static let guest = FriendsStory(
        backdrop: .home, question: "מה נותנים לאורח?", source: "הכנסת אורחים", miss: "לא זה",
        before: [FriendsActor("guest", 0.4, 0.96, 0.78), FriendsActor("suitcase", 0.74, 0.97, 0.28)], thought: "sun",
        still: [FriendsActor("guest", 0.8, 0.96, 0.78)], movers: [FriendsMover(name: "מיץ", actor: FriendsActor("juice", 0.14, 0.95, 0.26)), FriendsMover(name: "מגף", actor: FriendsActor("item_boots", 0.33, 0.95, 0.22)), FriendsMover(name: "כדור", actor: FriendsActor("ball", 0.52, 0.95, 0.18))],
        targets: [FriendsActor("guest", 0.8, 0.96, 0.78)],
        after: [FriendsActor("guest", 0.7, 0.96, 0.78), FriendsActor("juice", 0.9, 0.68, 0.26), FriendsActor("item_boots", 0.33, 0.95, 0.22), FriendsActor("ball", 0.52, 0.95, 0.18)],
        end: [FriendsActor("guest", 0.38, 0.96, 0.78), FriendsActor("juice", 0.62, 0.7, 0.24)]
    )
    static let charity = FriendsStory(
        backdrop: .home, question: "מה נותנים לצדקה?", source: "פתוח תפתח את ידך, דברים ט״ו", miss: "לא זה",
        before: [FriendsActor("kid_boy", 0.32, 0.96, 0.68), FriendsActor("tzedaka_box", 0.74, 0.96, 0.36)], thought: "coin",
        still: [FriendsActor("kid_boy", 0.16, 0.96, 0.66), FriendsActor("tzedaka_box", 0.8, 0.96, 0.42)], movers: [FriendsMover(name: "מטבע", actor: FriendsActor("coin", 0.36, 0.95, 0.17)), FriendsMover(name: "אבן", actor: FriendsActor("stone", 0.52, 0.96, 0.17))],
        targets: [FriendsActor("tzedaka_box", 0.8, 0.96, 0.42)],
        after: [FriendsActor("kid_boy_wave", 0.16, 0.96, 0.66), FriendsActor("coin", 0.8, 0.63, 0.15), FriendsActor("tzedaka_box", 0.8, 0.96, 0.42), FriendsActor("stone", 0.52, 0.96, 0.17)],
        end: [FriendsActor("kid_boy_wave", 0.36, 0.96, 0.68), FriendsActor("tzedaka_box", 0.76, 0.96, 0.36)]
    )
    static let bus = FriendsStory(
        backdrop: .bus, question: "מי יקום?", source: "מפני שיבה תקום, ויקרא י״ט", miss: "לסבא קשה לעמוד",
        before: [FriendsActor("bus_seat", 0.28, 0.95, 0.5), FriendsActor("kid_boy_sit", 0.28, 0.92, 0.6), FriendsActor("grandpa", 0.7, 0.96, 0.76)], thought: "leg",
        still: [FriendsActor("bus_seat", 0.2, 0.95, 0.56)], movers: [FriendsMover(name: "הילד", actor: FriendsActor("kid_boy_sit", 0.2, 0.92, 0.62)), FriendsMover(name: "סבא", actor: FriendsActor("grandpa", 0.8, 0.96, 0.78))],
        targets: [FriendsActor("kid_boy", 0.5, 0.96, 0.66)],
        after: [FriendsActor("bus_seat", 0.2, 0.95, 0.56), FriendsActor("grandpa_sit", 0.2, 0.93, 0.66), FriendsActor("kid_boy", 0.55, 0.96, 0.66)],
        end: [FriendsActor("bus_seat", 0.3, 0.95, 0.5), FriendsActor("grandpa_sit", 0.3, 0.93, 0.6), FriendsActor("kid_boy_wave", 0.72, 0.96, 0.64)]
    )
    static let chair = FriendsStory(
        backdrop: .home, question: "איפה הילד יושב?", source: "לא יושבים במקום של אבא, יורה דעה ר״מ", miss: "זה המקום של אבא",
        before: [FriendsActor("chair_dad", 0.36, 0.96, 0.6), FriendsActor("dad", 0.36, 0.98, 0.74)], thought: "crown",
        still: [FriendsActor("chair_dad", 0.18, 0.95, 0.66), FriendsActor("chair_kid", 0.5, 0.95, 0.5)], movers: [FriendsMover(name: "הילד", actor: FriendsActor("kid_boy", 0.84, 0.96, 0.68))],
        targets: [FriendsActor("chair_kid", 0.5, 0.95, 0.5), FriendsActor("chair_dad", 0.18, 0.95, 0.66)],
        after: [FriendsActor("chair_dad", 0.18, 0.95, 0.66), FriendsActor("chair_kid", 0.5, 0.95, 0.5), FriendsActor("kid_boy_sit", 0.5, 0.93, 0.6)],
        end: [FriendsActor("dad", 0.3, 0.98, 0.76), FriendsActor("chair_kid", 0.7, 0.95, 0.5), FriendsActor("kid_boy_sit", 0.7, 0.93, 0.6)]
    )
}

/// Words fly between two friends. The harmful ones are burst, and the good ones stay.
struct FriendsTalk {
    static let question = "מה לא אומרים?", done = "שומרים על הלשון!", kindWords = "מילים טובות"
    /// Two of every kind: about somebody, what somebody did against him, and to his face.
    static let harm = ["הוא תמיד מאחר", "הוא נכשל במבחן", "רון צחק עליך", "יוסי כועס עליך", "איזה אף מצחיק", "אתה לא יודע כלום"]
    static let kind = ["בוא לשחק", "כל הכבוד", "אני מצטער", "תודה שעזרת", "אפשר לעזור?"]

    let sayings: [String]
    private(set) var gone = Set<Int>()

    init(_ sayings: [String]) { self.sayings = sayings.shuffled() }

    func good(_ index: Int) -> Bool { Self.kind.contains(sayings[index]) }

    mutating func burst(_ index: Int) -> Bool? {
        guard !gone.contains(index) else { return nil }
        guard !good(index) else { return false }
        gone.insert(index)
        return gone.count == sayings.indices.filter { !good($0) }.count ? true : nil
    }
}

/// The eight steps of צדקה by the Rambam. The missing ones are put in their places, and the boy climbs over every step that is there.
struct FriendsLadder {
    static let question = "בנו סולם צדקה", done = "הגענו לראש!", other = "מדרגה אחרת"
    /// From the highest to the lowest.
    static let steps = ["עוזר לו להתפרנס", "אף אחד לא יודע מי", "רק הנותן יודע", "רק העני יודע", "נותן לפני שביקש", "נותן אחרי שביקש", "נותן פחות, בחייוך", "נותן בעצב"]

    let missing = Array(Array(0..<8).shuffled().prefix(4))
    private(set) var placed = Set<Int>()

    func there(_ step: Int) -> Bool { !missing.contains(step) || placed.contains(step) }

    /// How many steps from the bottom the boy can climb.
    var climbed: Int { (0..<8).reversed().prefix { there($0) }.count }

    mutating func put(_ step: Int, at place: Int) -> Bool? {
        guard !there(step) else { return nil }
        guard step == place else { return false }
        placed.insert(step)
        return placed.count == missing.count ? true : nil
    }
}

/// The rounds in which cards are sorted.
enum FriendsSort {
    private static let inPlace = "הכול במקום!", notThere = "לא לשם"
    private static let wallet = MelachotThing("ארנק עם שם", "wallet"), book = MelachotThing("ספר עם שם", "book"), key = MelachotThing("מפתח עם סרט", "key")
    private static let coin = MelachotThing("מטבע ברחוב", "coin"), candy = MelachotThing("סוכרייה ברחוב", "candy")

    private static func sort(_ sorting: MelachotSorting, _ places: [MelachotThing], _ cards: [[MelachotThing]]) -> MelachotSort {
        MelachotSort(sorting, places, cards.indices.flatMap { i in cards[i].map { MelachotCard(thing: $0, place: i) } })
    }

    static func lost() -> MelachotSort {
        sort(MelachotSorting(question: "מצאנו! מה עושים?", source: "מה שיש בו סימן מכריזים עליו, בבא מציעא כ״א", done: inPlace, miss: notThere),
             [MelachotThing("מכריזים", "megaphone"), MelachotThing("מותר לקחת", "hand")], [[wallet, book, key], [coin, candy]])
    }

    static func duty() -> MelachotSort {
        sort(MelachotSorting(question: "מי חייב להחזיר?", source: "בבא מציעא כ״א ול׳, חושן משפט רס״א–רס״ג", done: inPlace, miss: notThere),
             [MelachotThing("חייבים", "megaphone"), MelachotThing("פטורים", "hand")], [[wallet, key], [coin, MelachotThing("נזרק בכוונה", "bin_green"), MelachotThing("זקן, לא לפי כבודו", "grandpa")]])
    }

    static func honor() -> MelachotSort {
        sort(MelachotSorting(question: "כיבוד או מורא?", source: "קידושין ל״א: איזהו מורא ואיזהו כיבוד", done: inPlace, miss: notThere),
             [MelachotThing("כיבוד", "mom"), MelachotThing("מורא", "chair_dad")],
             [["מגישים אוכל", "עוזרים ללבוש מעיל", "מלווים אותם"].map { MelachotThing($0) }, ["לא יושבים במקומם", "לא סותרים אותם", "לא עומדים במקומם"].map { MelachotThing($0) }])
    }

    static func speech() -> MelachotSort {
        sort(MelachotSorting(question: "איזה דיבור זה?", source: "רמב״ם דעות ז׳, בבא מציעא נ״ח", done: FriendsTalk.done, miss: notThere),
             [MelachotThing("לשון הרע"), MelachotThing("רכילות"), MelachotThing("אונאת דברים")], (0..<3).map { i in FriendsTalk.harm[i * 2..<i * 2 + 2].map { MelachotThing($0) } })
    }

    /// What may be cut, torn or thrown away, and what is wasted for nothing.
    static func waste() -> MelachotSort {
        sort(MelachotSorting(question: "בל תשחית: מה אסור?", source: "רמב״ם מלכים ו׳ ח׳–י׳: אסור להשחית לחינם", done: inPlace, miss: notThere),
             [MelachotThing("אסור", "sign_bad"), MelachotThing("מותר", "sign_ok")],
             [[MelachotThing("לזרוק אוכל טוב", "bread"), MelachotThing("לקרוע בגד", "pants"), MelachotThing("לשבור כלים בכעס", "shards")],
              [MelachotThing("לגזום ענפים", "branches"), MelachotThing("לכרות עץ סרק", "tree_bare")]])
    }

    static func telling() -> MelachotSort {
        sort(MelachotSorting(question: "לספר למורה?", source: "חפץ חיים: רק כדי למנוע נזק", done: inPlace, miss: notThere),
             [MelachotThing("מספרים", "megaphone"), MelachotThing("לא מספרים", "hush")],
             [["מציקים לילד", "ילד בסכנה", "מישהו רוצה להזיק"].map { MelachotThing($0) }, ["הוא קיבל ציון נמוך", "היא בכתה אתמול", "החדר שלו מבולגן"].map { MelachotThing($0) }])
    }
}

enum FriendsTask {
    case story(FriendsStory), talk(FriendsTalk), ladder(FriendsLadder), sort(MelachotSort)

    var key: String {
        switch self {
        case .story(let story): story.question
        case .talk(let round): round.sayings.joined(separator: ",")
        case .ladder(let round): "\(round.missing.sorted())"
        case .sort(let round): round.cards.map(\.thing.name).joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [FriendsTask] {
        let easy = [FriendsStory.teddy, .bags, .guest, .charity].shuffled()
        switch level {
        case .baby: return easy.prefix(3).map { .story($0) }
        case .little: return ([FriendsStory.bus, .chair] + easy.prefix(2)).shuffled().map { .story($0) }
        case .big:
            let bad = FriendsTalk.harm.shuffled(), good = FriendsTalk.kind.shuffled()
            return [.sort(FriendsSort.lost()), .talk(FriendsTalk(Array(bad[0..<3] + good[0..<3]))), .sort(FriendsSort.honor()), .talk(FriendsTalk(Array(bad[3..<6] + good[2..<5])))]
        case .teen: return [.ladder(FriendsLadder()), .sort(FriendsSort.speech()), .sort(FriendsSort.waste()), .sort(FriendsSort.duty()), .sort(FriendsSort.telling())]
        }
    }
}

struct FriendsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [FriendsTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "BEIN_ADAM:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    FriendsTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: FriendsTask) -> some View {
        switch task {
        case .story(let story): FriendsStoryBoard(s: s, story: story, total: rounds.count)
        case .talk(let round): FriendsTalkBoard(s: s, round: round, total: rounds.count)
        case .ladder(let round): FriendsLadderBoard(s: s, round: round, total: rounds.count)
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

private let night = Color(hex: "2B2F3A"), glow = Color(hex: "FFC23C")

// MARK: - The frames

/// A frame of a comic: what is behind, the people, and anything on top of them.
private struct FriendsFrame<Cover: View>: View {
    let place: FriendsBackdrop
    let actors: [FriendsActor]
    @ViewBuilder let cover: (CGSize) -> Cover

    var body: some View {
        GeometryReader { area in
            ZStack(alignment: .topLeading) {
                Canvas { ctx, size in FriendsScenery.draw(place, size, in: &ctx) }.clipShape(RoundedRectangle(cornerRadius: 10))
                ForEach(actors, id: \.self) { actor in
                    let frame = FriendsScenery.standing(actor, area.size)
                    art(actor.picture).frame(width: frame.width, height: frame.height).position(x: frame.midX, y: frame.midY)
                }
                .allowsHitTesting(false).accessibilityHidden(true)
                cover(area.size)
            }
        }
        .padding(4).background(.white, in: RoundedRectangle(cornerRadius: 14)).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(night, lineWidth: 4).allowsHitTesting(false))
    }
}

private enum FriendsScenery {
    /// The size that heights of actors are parts of, so that people fit narrow frames and wide ones.
    static func unit(_ size: CGSize) -> CGFloat { max(1, min(size.height, size.width * 0.95)) }

    static func standing(_ actor: FriendsActor, _ size: CGSize) -> CGRect {
        let picture = Art.load("object_\(actor.picture)")?.size ?? CGSize(width: 1, height: 1), high = unit(size) * actor.height, wide = high * picture.width / max(1, picture.height)
        return CGRect(x: size.width * actor.x - wide / 2, y: size.height * actor.foot - high, width: wide, height: high)
    }

    static func draw(_ place: FriendsBackdrop, _ size: CGSize, in ctx: inout GraphicsContext) {
        let floor = size.height * 0.8, w = size.width, h = size.height
        func rect(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, _ color: Color, _ corner: CGFloat = 0) {
            ctx.fill(Path(roundedRect: CGRect(x: x, y: y, width: max(0, width), height: max(0, height)), cornerRadius: corner), with: .color(color))
        }
        switch place {
        case .bus:
            rect(0, 0, w, h, Color(hex: "E9EDF2"))
            for i in 0..<3 {
                let x = w * (0.04 + CGFloat(i) * 0.33)
                rect(x, h * 0.1, w * 0.28, h * 0.36, Color(hex: "5B6070"), 12)
                rect(x + 4, h * 0.1 + 4, w * 0.28 - 8, h * 0.36 - 8, Color(hex: "9FD8F6"), 9)
            }
            rect(0, h * 0.05 - 3, w, 6, Color(hex: "F2B632"))
            rect(0, floor, w, h - floor, Color(hex: "8D97A3"))
        case .home:
            rect(0, 0, w, h, Color(hex: "FDEFD3"))
            for i in 0..<8 { rect(w * CGFloat(i) / 8, 0, w / 16, floor, Color(hex: "E0A54B").opacity(0.13)) }
            rect(w * 0.42, h * 0.1, w * 0.2, h * 0.24, Color(hex: "8A5A34"), 6)
            rect(w * 0.42 + 5, h * 0.1 + 5, w * 0.2 - 10, h * 0.24 - 10, Color(hex: "9FD8F6"))
            rect(0, floor, w, h - floor, Color(hex: "C98B5A"))
            rect(0, floor, w, 5, Color(hex: "8A5A34"))
        case .street:
            ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "8FD3F4"), Color(hex: "E3F6FD")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
            for (i, hex) in ["F3C98B", "E7A08F", "BFD7A8", "D8C3E6"].enumerated() {
                let left = w * (CGFloat(i) * 0.26 - 0.02), top = h * (i % 2 == 0 ? 0.2 : 0.3)
                rect(left, top, w * 0.24, floor - top, Color(hex: hex))
                for row in 0..<2 { for column in 0..<2 { rect(left + w * (0.04 + CGFloat(column) * 0.1), top + h * (0.07 + CGFloat(row) * 0.16), w * 0.055, h * 0.08, .white.opacity(0.8)) } }
            }
            rect(0, floor, w, h - floor, Color(hex: "C9CED6"))
            rect(0, floor, w, 5, Color(hex: "9AA0A8"))
        }
    }

    static func hearts(_ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        let r = min(size.width, size.height) * 0.05
        for i in 0..<5 {
            let up = CGFloat((clock * 0.12 + Double(i) * 0.21).truncatingRemainder(dividingBy: 0.3)), x = size.width * (0.14 + 0.18 * CGFloat(i)), y = size.height * (0.32 - up)
            ctx.fill(Path { path in
                path.move(to: CGPoint(x: x, y: y + r))
                path.addCurve(to: CGPoint(x: x, y: y - r * 0.4), control1: CGPoint(x: x - r * 2, y: y - r * 0.3), control2: CGPoint(x: x - r * 0.9, y: y - r * 1.5))
                path.addCurve(to: CGPoint(x: x, y: y + r), control1: CGPoint(x: x + r * 0.9, y: y - r * 1.5), control2: CGPoint(x: x + r * 2, y: y - r * 0.3))
            }, with: .color(Color(hex: "E4574C")))
        }
    }
}

private struct FriendsStoryBoard: View {
    @ObservedObject var s: GameSession
    let story: FriendsStory
    let total: Int
    @State private var picked: Int?
    @State private var held: Int?
    @State private var drag = CGSize.zero
    @State private var over: Int?
    @State private var shake: CGFloat = 0
    @State private var places = [Int: CGRect]()

    var body: some View {
        GeometryReader { area in
            // The comic is read from the right.
            if area.size.width > 620 {
                let part = max(1, (area.size.width - 16) / 4)
                HStack(spacing: 8) {
                    last.frame(width: part)
                    middle.frame(width: part * 2)
                    first.frame(width: part)
                }
            } else {
                let part = max(1, (area.size.height - 16) / 4)
                VStack(spacing: 8) {
                    first.frame(height: part)
                    middle.frame(height: part * 2)
                    last.frame(height: part)
                }
            }
        }
        .coordinateSpace(name: "story")
        .onAppear { s.begin(total: total, question: story.question, source: story.source, hint: true) }
    }

    private var first: some View {
        FriendsFrame(place: story.backdrop, actors: story.before) { size in
            let side = FriendsScenery.unit(size) * 0.3
            art(story.thought).frame(width: side * 0.66, height: side * 0.66).frame(width: side, height: side).background(.white, in: Circle()).overlay(Circle().strokeBorder(night, lineWidth: 2))
                .position(x: size.width - side / 2 - 6, y: side / 2 + 6).accessibilityHidden(true)
        }
    }

    private var last: some View {
        ZStack {
            if s.solved {
                FriendsFrame(place: story.backdrop, actors: story.end) { _ in
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in FriendsScenery.hearts(size, moment(time.date), in: &ctx) } }.allowsHitTesting(false)
                }
                .transition(.scale(scale: 0.8).combined(with: .opacity)).accessibilityIdentifier("last")
            } else {
                RoundedRectangle(cornerRadius: 14).fill(Color(hex: "E6DFCF")).overlay(RoundedRectangle(cornerRadius: 14).strokeBorder(Color(hex: "B9B1A0"), lineWidth: 4))
                label("?", 44, Color(hex: "B9B1A0"))
            }
        }
        .animation(.spring(response: 0.5, dampingFraction: 0.6), value: s.solved)
    }

    private var middle: some View {
        FriendsFrame(place: story.backdrop, actors: s.solved ? story.after : story.still) { size in
            if !s.solved {
                ForEach(story.targets.indices, id: \.self) { i in
                    let frame = FriendsScenery.standing(story.targets[i], size)
                    Button { if let picked { give(picked, i) } } label: { RoundedRectangle(cornerRadius: 20).fill(over == i || (s.hint && i == 0) ? glow.opacity(0.53) : Color.white.opacity(0.001)) }
                        .buttonStyle(AnswerStyle(preview: {})).frame(width: frame.width, height: frame.height).modifier(Placed(space: "story") { places[i] = $0 }).position(x: frame.midX, y: frame.midY)
                        .accessibilityLabel("\(i + 1)").accessibilityIdentifier("target-\(i)")
                }
                ForEach(story.movers.indices, id: \.self) { mover($0, size) }
            }
        }
        .zIndex(1)
    }

    private func mover(_ i: Int, _ size: CGSize) -> some View {
        let mover = story.movers[i], frame = FriendsScenery.standing(mover.actor, size), bright = held == nil && (picked == i || (s.hint && i == 0))
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("story")).onChanged { move in
            if held != i { s.reader.preview(mover.name) }
            held = i
            drag = move.translation
            over = under(move.location)
        }.onEnded { move in
            held = nil
            drag = .zero
            over = nil
            if let target = under(move.location) { give(i, target) }
        }
        return Button {
            picked = i
            s.reader.preview(mover.name)
        } label: {
            art(mover.actor.picture).background(bright ? glow.opacity(0.4) : Color.white.opacity(0.001), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(mover.name) })).frame(width: frame.width, height: frame.height).teaches("card", !s.solved, (0.5, 0.5), (0.5 + (size.width * 0.5 - frame.midX) / max(1, frame.width), 0.3)).scaleEffect(held == i ? 1.1 : 1).modifier(Shake(amount: i == 0 ? shake : 0))
        .offset(held == i ? drag : .zero).position(x: frame.midX, y: frame.midY).zIndex(held == i ? 2 : 1).accessibilityLabel(mover.name).accessibilityIdentifier("mover-\(i)")
    }

    private func under(_ point: CGPoint) -> Int? { story.targets.indices.first { places[$0]?.contains(point) == true } }

    private func give(_ mover: Int, _ target: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let right = mover == 0 && target == 0
        if !right {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(right, completionName: right ? FriendsStory.done : nil, missName: story.miss)
    }
}

// MARK: - The words

private struct FriendsTalkBoard: View {
    @ObservedObject var s: GameSession
    @State var round: FriendsTalk
    let total: Int
    @State private var missed: Int?
    @State private var shake: CGFloat = 0

    var body: some View {
        FriendsFrame(place: .street, actors: [FriendsActor("kid_friend", 0.2, 0.98, 0.42), FriendsActor("kid_boy_wave", 0.8, 0.98, 0.42)]) { size in
            let columns = size.width > 620 ? 3 : 2
            TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                VStack(spacing: 10) {
                    ForEach(Array(stride(from: 0, to: round.sayings.count, by: columns)), id: \.self) { first in
                        HStack(spacing: 10) { ForEach(Array((first..<min(first + columns, round.sayings.count)).reversed()), id: \.self) { i in saying(i).offset(y: CGFloat(sin(moment(time.date) * 1.8 + Double(i) * 1.3)) * 5) } }
                    }
                }
            }
            .padding(10).frame(width: size.width, height: size.height * (columns == 3 ? 0.58 : 0.68))
        }
        .onAppear {
            s.begin(total: total, question: FriendsTalk.question, source: "מפוצצים מילים שפוגעות", hint: true)
            s.onNumber = { if round.sayings.indices.contains($0) { burst($0) } }
        }
    }

    private func saying(_ i: Int) -> some View {
        let gone = round.gone.contains(i), text = round.sayings[i]
        return Button { burst(i) } label: {
            label(text, 20).lineLimit(2).padding(8).frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(s.solved ? Color(hex: "DDF0D3") : s.hint && !round.good(i) ? Color(hex: "FFD98A") : .white, in: RoundedRectangle(cornerRadius: 18))
                .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: "DFD5BF"), lineWidth: 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(text) })).modifier(Shake(amount: missed == i ? shake : 0)).scaleEffect(gone ? 1.35 : 1).opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .accessibilityHidden(gone).accessibilityLabel(text).accessibilityIdentifier("saying-\(i)")
    }

    private func burst(_ i: Int) {
        guard !s.solved else { return s.reader.preview(round.sayings[i]) }
        s.dismissHint()
        var next = round
        let result = next.burst(i)
        withAnimation(.easeOut(duration: 0.4)) { round = next }
        if result == false {
            missed = i
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? FriendsTalk.done : nil, missName: FriendsTalk.kindWords) } else { s.reader.preview(round.sayings[i]) }
    }
}

// MARK: - The ladder

private struct FriendsLadderBoard: View {
    @ObservedObject var s: GameSession
    @State var round: FriendsLadder
    let total: Int
    @State private var over: Int?
    @State private var picked: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    var body: some View {
        VStack(spacing: 8) {
            GeometryReader { area in
                let rung = area.size.height / 8.6, boy = max(1, min(rung * 2.1, 130)), room = boy * 0.62, height = CGFloat(s.solved ? 8 : round.climbed)
                ZStack(alignment: .topLeading) {
                    ForEach([room + 14, area.size.width - 14], id: \.self) { x in Capsule().fill(Color(hex: "8A5A34")).frame(width: 10, height: area.size.height).position(x: x, y: area.size.height / 2) }
                    VStack(spacing: 6) { ForEach(0..<8, id: \.self) { step($0) } }.padding(.leading, room + 6).padding(.trailing, 6).padding(.vertical, rung * 0.3)
                    // His feet are on the highest step that he can reach.
                    art(s.solved ? "kid_boy_wave" : "kid_boy").frame(width: room * 1.1, height: boy).offset(y: max(0, area.size.height - boy - rung * height * 0.93)).animation(.easeInOut(duration: 0.9), value: height).accessibilityHidden(true)
                }
            }
            .background(LinearGradient(colors: [Color(hex: "8FD3F4"), Color(hex: "E3F6FD")], startPoint: .top, endPoint: .bottom)).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.missing, height: 58, words: true, space: "ladder", name: { FriendsLadder.steps[$0] }, shown: { !round.placed.contains($0) }, lit: { picked == $0 }, shake: { missed == $0 ? shake : 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { card, point in if let place = under(point) { put(card, place) } }, tap: { card in
                    picked = card
                    s.reader.preview(FriendsLadder.steps[card])
                }) { card in label(FriendsLadder.steps[card], 16).lineLimit(2) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "ladder")
        .onAppear { s.begin(total: total, question: FriendsLadder.question, source: "רמב״ם מתנות עניים י׳: המעלה הגבוהה למעלה", hint: true) }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func put(_ card: Int, _ place: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.put(card, at: place)
        if result == false {
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? FriendsLadder.done : nil, missName: FriendsLadder.other) }
    }

    private func step(_ i: Int) -> some View {
        let here = round.there(i), name = FriendsLadder.steps[i], lit = !here && (over == i || (s.hint && picked == i))
        let color = here ? Color(hex: round.missing.contains(i) ? "F2C94C" : "E0A54B") : lit ? glow : .white.opacity(0.4)
        return Button {
            if here { s.reader.preview(name) } else if let picked { put(picked, i) }
        } label: {
            label(here ? name : "", 17).lineLimit(1).frame(maxWidth: .infinity, maxHeight: .infinity).background(color, in: RoundedRectangle(cornerRadius: 10))
        }
        .buttonStyle(AnswerStyle(preview: { if here { s.reader.preview(name) } })).modifier(Placed(space: "ladder") { frames[i] = $0 }).accessibilityLabel(here ? name : "\(i + 1)").accessibilityIdentifier("rung-\(i)")
    }
}
