import SwiftUI

/// A word whose letters lead to the root. Every character of `pattern` is the place of that letter in the root, or a dash.
struct RootOpening {
    let word: String, pattern: String

    var letters: [String] { word.map { String($0) } }
    func place(_ letter: Int) -> Int? { Int(String(Array(pattern)[letter])) }
}

/// A root with words of its family, and strays that look like them but come from other roots. A `deep` root loses a letter in some of
/// its words, or has four letters. When a letter is missing in the first of the `openings`, the second one shows it. Keep in sync with Compose.
struct RootFamily {
    static let names = ["כ": "כ״ף", "ת": "תי״ו", "ב": "בי״ת", "ש": "שי״ן", "מ": "מ״ם", "ר": "רי״ש", "ל": "למ״ד", "ד": "דל״ת", "ק": "קו״ף", "ס": "סמ״ך", "פ": "פ״א", "ח": "חי״ת", "ז": "זי״ן", "נ": "נו״ן", "י": "יו״ד", "ו": "וי״ו", "ג": "גימ״ל", "ע": "עי״ן"]

    let letters: [String], deep: Bool, openings: [RootOpening], family: [String], strays: [String]

    init(_ letters: String, deep: Bool, _ openings: [RootOpening], family: [String], strays: [String]) {
        self.letters = letters.map { String($0) }
        self.deep = deep
        self.openings = openings
        self.family = family
        self.strays = strays
    }

    var names: [String] { letters.compactMap { Self.names[$0] } }
    var reading: Reading? {
        let all = names.compactMap { Reading.lookup($0) }
        return all.dropFirst().reduce(all.first) { said, next in said.map { $0 + next } }
    }
    /// How a letter looks in its place. The last one gets its final form.
    func shape(_ place: Int) -> String {
        let letter = letters[place]
        return place == letters.count - 1 ? ["נ": "ן", "מ": "ם"][letter] ?? letter : letter
    }

    static let all = [
        RootFamily("כתב", deep: false, [RootOpening(word: "מכתב", pattern: "-012")], family: ["כתיבה", "כתובת", "מכתבה"], strays: ["כובע", "כתף"]),
        RootFamily("שמר", deep: false, [RootOpening(word: "משמרת", pattern: "-012-")], family: ["שומר", "שמירה", "שמורה"], strays: ["שמש", "מראה"]),
        RootFamily("למד", deep: false, [RootOpening(word: "תלמיד", pattern: "-01-2")], family: ["לימוד", "למידה", "תלמוד"], strays: ["מלך", "לחם"]),
        RootFamily("קדש", deep: false, [RootOpening(word: "מקדש", pattern: "-012")], family: ["קדוש", "קידוש", "קדושה"], strays: ["קשת", "דשא"]),
        RootFamily("ספר", deep: false, [RootOpening(word: "ספרייה", pattern: "012---")], family: ["סיפור", "סופר", "ספרן"], strays: ["רופא", "פרס"]),
        RootFamily("שחק", deep: false, [RootOpening(word: "משחק", pattern: "-012")], family: ["שחקן", "לשחק", "משחקים"], strays: ["שוק", "חושך"]),
        RootFamily("חשב", deep: false, [RootOpening(word: "מחשב", pattern: "-012")], family: ["חשבון", "מחשבה", "חשוב"], strays: ["שבת", "חבל"]),
        RootFamily("זכר", deep: false, [RootOpening(word: "זיכרון", pattern: "0-12--")], family: ["מזכרת", "אזכרה", "תזכורת"], strays: ["זכוכית", "כרית"]),
        RootFamily("גדל", deep: false, [RootOpening(word: "מגדל", pattern: "-012")], family: ["גדול", "גדילה", "הגדלה"], strays: ["דגל", "גלידה"]),
        RootFamily("חבר", deep: false, [RootOpening(word: "מחברת", pattern: "-012-")], family: ["חבר", "חיבור", "חברה"], strays: ["בחור", "חרב"]),
        RootFamily("פתח", deep: false, [RootOpening(word: "מפתח", pattern: "-012")], family: ["פתיחה", "פתוח", "לפתוח"], strays: ["תפוח", "פחות"]),
        RootFamily("בשל", deep: false, [RootOpening(word: "תבשיל", pattern: "-01-2")], family: ["בישול", "לבשל", "מבשלת"], strays: ["שביל", "לבוש"]),
        RootFamily("סדר", deep: false, [RootOpening(word: "סידור", pattern: "0-1-2")], family: ["סדר", "מסודר", "לסדר"], strays: ["סרט", "דרך"]),
        RootFamily("רקד", deep: false, [RootOpening(word: "ריקוד", pattern: "0-1-2")], family: ["רקדן", "לרקוד", "רוקדים"], strays: ["קרוב", "ירוק"]),
        RootFamily("עבד", deep: false, [RootOpening(word: "מעבדה", pattern: "-012-")], family: ["עבודה", "עובד", "עיבוד"], strays: ["בגד", "ערב"]),
        RootFamily("נתנ", deep: true, [RootOpening(word: "מתנה", pattern: "-12-"), RootOpening(word: "נתינה", pattern: "01-2-")], family: ["נותן", "מתן", "נתון"], strays: ["תנור", "ניתוח"]),
        RootFamily("ישב", deep: true, [RootOpening(word: "מושב", pattern: "--12"), RootOpening(word: "ישיבה", pattern: "01-2-")], family: ["יושב", "תושב", "מושבה"], strays: ["שבת", "חשוב"]),
        RootFamily("נפל", deep: true, [RootOpening(word: "מפל", pattern: "-12"), RootOpening(word: "נפילה", pattern: "01-2-")], family: ["נופל", "מפולת", "הפיל"], strays: ["תפילה", "פלא"]),
        RootFamily("נסע", deep: true, [RootOpening(word: "מסע", pattern: "-12"), RootOpening(word: "נסיעה", pattern: "01-2-")], family: ["נוסע", "הסעה", "להסיע"], strays: ["מסעדה", "עסק"]),
        RootFamily("שוב", deep: true, [RootOpening(word: "תשובה", pattern: "-012-")], family: ["לשוב", "שיבה", "השבה"], strays: ["חשוב", "שבט"]),
        RootFamily("בני", deep: true, [RootOpening(word: "בניין", pattern: "0122-")], family: ["מבנה", "בנאי", "בנייה"], strays: ["הבנה", "בננה"]),
        RootFamily("תרגמ", deep: true, [RootOpening(word: "תרגום", pattern: "012-3")], family: ["מתרגם", "מתורגם", "תרגומון"], strays: ["תרגיל", "גרם"]),
        RootFamily("פרסמ", deep: true, [RootOpening(word: "פרסום", pattern: "012-3")], family: ["מפרסם", "מפורסם", "פרסומת"], strays: ["פרוסה", "סיפור"]),
        RootFamily("כלכל", deep: true, [RootOpening(word: "כלכלה", pattern: "0123-")], family: ["כלכלן", "כלכלי", "לכלכל"], strays: ["כלי", "אוכל"]),
    ]
}

/// A tree of a root. Letters that are tapped in a word fall to the root stones, and then words of the family become its leaves.
struct RootTree {
    static let findRoot = "מה השורש?", findFamily = "מי מהמשפחה?", notInRoot = "האות לא בשורש", otherRoot = "שורש אחר", blooms = "העץ פורח!"

    let root: RootFamily, cards: [String]
    /// Which of the opening words shows.
    private(set) var opened = 0
    /// The letters of the root that fell to their stones, with where each came from: from the right, between 0 and 1.
    private(set) var fallen = [Int: CGFloat]()
    /// The words that became leaves.
    private(set) var placed = [Int]()

    init(_ root: RootFamily) {
        self.root = root
        cards = (root.family + root.strays).shuffled()
    }

    var opening: RootOpening { root.openings[opened] }
    var grown: Bool { fallen.count == root.letters.count }
    var question: String { grown ? Self.findFamily : Self.findRoot }
    var source: String { grown ? "גוררים אל העץ מילים מאותו שורש" : opened > 0 ? "האות שנעלמה חוזרת במילה הזאת" : "נוגעים באותיות השורש שבמילה" }

    mutating func tap(_ letter: Int) -> Bool? {
        guard !grown else { return nil }
        guard let place = opening.place(letter) else { return false }
        guard fallen[place] == nil else { return nil }
        fallen[place] = (CGFloat(letter) + 0.5) / CGFloat(opening.pattern.count)
        let left = opening.pattern.indices.contains { Int(String(opening.pattern[$0])).map { fallen[$0] == nil } == true }
        if !grown && !left { opened += 1 }
        return nil
    }

    mutating func hang(_ card: Int) -> Bool? {
        guard !placed.contains(card) else { return nil }
        guard root.family.contains(cards[card]) else { return false }
        placed.append(card)
        return placed.count == root.family.count ? true : nil
    }
}

/// The seven patterns of verbs. Their name, בניינים, also means buildings.
enum RootBinyan: String, CaseIterable {
    case paal = "פעל", nifal = "נפעל", piel = "פיעל", pual = "פועל", hifil = "הפעיל", hufal = "הופעל", hitpael = "התפעל"

    var verbs: [String] {
        switch self {
        case .paal: ["שמר", "כתב", "למד"]
        case .nifal: ["נשמר", "נכתב", "נכנס"]
        case .piel: ["לימד", "סיפר", "דיבר"]
        case .pual: ["בושל", "שופץ", "צולם"]
        case .hifil: ["הכתיב", "הזכיר", "הדליק"]
        case .hufal: ["הוכתב", "הוזכר", "הודלק"]
        case .hitpael: ["התכתב", "התלבש", "התקדש"]
        }
    }
}

struct RootVerb {
    let binyan: RootBinyan, word: String
}

/// A street with the seven buildings of the verb. Every verb that comes home turns on the light.
struct RootStreet {
    static let question = "באיזה בניין?", otherBuilding = "בניין אחר", everyoneHome = "כולם בבית!"

    let verbs = RootBinyan.allCases.map { RootVerb(binyan: $0, word: $0.verbs.shuffled()[0]) }.shuffled()
    /// The verbs that are in their buildings.
    private(set) var home = Set<Int>()

    mutating func enter(_ verb: Int, _ building: RootBinyan) -> Bool? {
        guard !home.contains(verb) else { return nil }
        guard verbs[verb].binyan == building else { return false }
        home.insert(verb)
        return home.count == verbs.count ? true : nil
    }
}

enum RootTask {
    case tree(RootTree), street(RootStreet)

    var key: String {
        switch self {
        case .tree(let round): round.root.letters.joined()
        case .street(let round): round.verbs.map(\.word).joined(separator: ",")
        }
    }

    static func deal(level: Level) -> [RootTask] {
        let some = RootFamily.all.filter { $0.deep == (level == .teen) }.shuffled()
        guard level == .teen else { return some.prefix(4).map { .tree(RootTree($0)) } }
        // A root that loses a letter opens, and one of four letters comes in every game.
        let long = some.filter { $0.letters.count == 4 }, short = some.filter { $0.letters.count == 3 }
        return [.tree(RootTree(short[0])), .street(RootStreet()), .tree(RootTree(long[0])), .tree(RootTree(short[1])), .street(RootStreet())]
    }
}

struct RootsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [RootTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "WORD_ROOTS:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    RootTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: RootTask) -> some View {
        switch task {
        case .tree(let round): RootTreeBoard(s: s, round: round, total: rounds.count)
        case .street(let round): RootStreetBoard(s: s, round: round, total: rounds.count)
        }
    }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

/// The trunk, the roots and the leaves. It is animatable, so the leaves come out slowly.
private struct RootPainting: View, Animatable {
    let stones: [CGPoint], golden: Set<Int>, blossom: Bool
    var green: CGFloat

    nonisolated var animatableData: CGFloat {
        get { green }
        set { green = newValue }
    }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(size, moment(time.date), in: ctx) } }
    }

    private func draw(_ size: CGSize, _ clock: Double, in ctx: GraphicsContext) {
        let w = size.width, h = size.height, mid = w / 2, half = min(w, h) * 0.05, bark = Color(hex: "8A5A34")
        func rect(_ y: CGFloat, _ height: CGFloat, _ color: String) { ctx.fill(Path(CGRect(x: 0, y: y, width: w, height: height)), with: .color(Color(hex: color))) }
        func curve(_ from: CGPoint, _ to: CGPoint, _ control: CGPoint, _ width: CGFloat, _ color: Color) {
            ctx.stroke(Path { path in
                path.move(to: from)
                path.addQuadCurve(to: to, control: control)
            }, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "9FDCF7"), Color(hex: "EAF8FD")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
        rect(h * 0.72, h * 0.28, "7A5230")
        rect(h * 0.7, h * 0.04, "7DBB5E")
        for (i, stone) in stones.enumerated() {
            curve(CGPoint(x: mid, y: h * 0.68), stone, CGPoint(x: mid + (stone.x - mid) * 0.2, y: h * 0.8), half * 0.7, Color(hex: golden.contains(i) ? "E9B949" : "B98A5E"))
        }
        ctx.fill(Path { path in
            path.move(to: CGPoint(x: mid - half * 1.7, y: h * 0.73))
            path.addQuadCurve(to: CGPoint(x: mid - half * 0.7, y: h * 0.36), control: CGPoint(x: mid - half * 0.6, y: h * 0.62))
            path.addLine(to: CGPoint(x: mid + half * 0.7, y: h * 0.36))
            path.addQuadCurve(to: CGPoint(x: mid + half * 1.7, y: h * 0.73), control: CGPoint(x: mid + half * 0.6, y: h * 0.62))
            path.closeSubpath()
        }, with: .color(bark))
        for side in [CGFloat(-1), 1] {
            for branch in [CGPoint(x: 0.3, y: 0.16), CGPoint(x: 0.34, y: 0.36)] {
                let out = side * w * branch.x, high = h * branch.y
                curve(CGPoint(x: mid, y: h * 0.52), CGPoint(x: mid + out, y: high), CGPoint(x: mid + out * 0.4, y: high * 1.15), half * 0.6, bark)
            }
        }
        // The leaves come out as the root is found, and grow with the family.
        let colors = [Color(hex: "6DB656"), Color(hex: "86C96B"), Color(hex: "57A347")]
        for i in 0..<60 {
            let out = min(1, max(0, (green - CGFloat(i) / 60) * 6))
            guard out > 0 else { continue }
            let turn = CGFloat(i) * 2.4, far = ((CGFloat(i) + 0.5) / 60).squareRoot(), sway = CGFloat(sin(clock * 1.2 + Double(i))) * 3
            let at = CGPoint(x: mid + cos(turn) * far * w * 0.41 + sway, y: h * 0.27 + sin(turn) * far * h * 0.21)
            func dot(_ r: CGFloat, _ color: Color) { ctx.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(color)) }
            dot(h * 0.075 * out, colors[i % 3].opacity(0.92))
            if blossom && i % 6 == 0 { dot(h * 0.022, Color(hex: "FFB7D5")) }
        }
    }
}

/// A letter that falls from its word to its stone.
private struct RootFalling: View {
    let text: String, from: CGPoint, to: CGPoint
    @State private var down = false

    var body: some View {
        label(text, 30).position(down ? to : from).onAppear { withAnimation(.easeInOut(duration: 0.8)) { down = true } }
    }
}

private struct RootTreeBoard: View {
    @ObservedObject var s: GameSession
    @State var round: RootTree
    let total: Int
    @State private var picked: Int?
    @State private var over = false
    @State private var wrong: Int?
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    private var root: RootFamily { round.root }
    private var whole: Bool { s.solved || round.grown }
    private var green: CGFloat {
        if s.solved { return 1 }
        return round.grown ? 0.55 + 0.45 * CGFloat(round.placed.count) / CGFloat(root.family.count) : 0.12 + 0.3 * CGFloat(round.fallen.count) / CGFloat(root.letters.count)
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let size = area.size, count = root.letters.count, stone = min(56, size.width / CGFloat(count + 2))
                let stones = root.letters.indices.map { CGPoint(x: size.width / 2 + stone * 1.35 * (CGFloat(count - 1) / 2 - CGFloat($0)), y: size.height * 0.89) }
                ZStack {
                    Button {
                        if let picked, whole, !s.solved { hang(picked) } else { sayRoot() }
                    } label: {
                        RootPainting(stones: stones, golden: s.solved ? Set(root.letters.indices) : Set(round.fallen.keys), blossom: s.solved, green: green).animation(.easeInOut(duration: 0.9), value: green)
                    }
                    .buttonStyle(AnswerStyle(preview: { sayRoot() })).accessibilityLabel(whole ? root.letters.joined(separator: " ") : "").accessibilityIdentifier("tree")
                    ForEach(root.letters.indices, id: \.self) { i in stoneView(i, stones[i], stone, size) }
                    if whole { leaves(size) } else { tiles(size) }
                    if over { RoundedRectangle(cornerRadius: 24).strokeBorder(Color(hex: "E79D13"), lineWidth: 5).allowsHitTesting(false) }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24)).modifier(Placed(space: "tree") { frame = $0 })
            if whole && !s.solved {
                PrayerHand(s: s, cards: Array(round.cards.indices), height: 58, narrow: 3, words: true, space: "tree", name: { round.cards[$0] }, shown: { !round.placed.contains($0) }, lit: { picked == $0 || (s.hint && root.family.contains(round.cards[$0])) }, shake: { wrong == $0 ? shake : 0 },
                           hover: { point in over = point.map { frame.contains($0) } == true }, drop: { card, point in if frame.contains(point) { hang(card) } }, tap: { card in
                    picked = card
                    s.reader.preview(round.cards[card])
                }) { card in label(round.cards[card], 21).lineLimit(1) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "tree")
        .onAppear { s.begin(total: total, question: round.question, source: round.source, hint: true, narration: [Reading.lookup(round.opening.word)].compactMap { $0 }) }
    }

    private func stoneView(_ i: Int, _ at: CGPoint, _ side: CGFloat, _ size: CGSize) -> some View {
        let there = s.solved || round.fallen[i] != nil, shape = RoundedRectangle(cornerRadius: side * 0.4)
        let width = min(size.width * 0.94, 64 * CGFloat(round.opening.pattern.count)), from = CGPoint(x: size.width / 2 + width * (0.5 - (round.fallen[i] ?? 0.5)), y: size.height * 0.27)
        return ZStack {
            shape.fill(Color(hex: there ? "FFDF80" : "D9D4CB")).overlay(shape.strokeBorder(Color(hex: "9B9387"), lineWidth: 3)).overlay { if !there { label("?", 20, Color(hex: "9B9387")) } }
                .frame(width: side, height: side).position(at).animation(.easeIn(duration: 0.2).delay(0.7), value: there)
            if there { RootFalling(text: root.shape(i), from: from, to: at) }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    /// The letters of the word, from the right.
    private func tiles(_ size: CGSize) -> some View {
        let letters = round.opening.letters, tile = min(size.width * 0.94 / CGFloat(letters.count), 64)
        return HStack(spacing: 4) {
            ForEach(Array(letters.indices.reversed()), id: \.self) { i in
                let place = round.opening.place(i), found = place.map { round.fallen[$0] != nil } == true, shape = RoundedRectangle(cornerRadius: 12)
                Button { tap(i) } label: {
                    label(letters[i], 34).frame(width: max(1, tile - 4), height: 64).background(Color(hex: found ? "FFDF80" : s.hint && place != nil ? "FFC23C" : "FFFFFF"), in: shape).overlay(shape.strokeBorder(Color(hex: found ? "E79D13" : "B9C8D0"), lineWidth: 2))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.opening.word) })).modifier(Shake(amount: wrong == i ? shake : 0)).accessibilityLabel(letters[i]).accessibilityIdentifier("letter-\(i)")
            }
        }
        .id(round.opened).position(x: size.width / 2, y: size.height * 0.27)
    }

    private func leaves(_ size: CGSize) -> some View {
        let words = [root.openings[0].word] + (s.solved ? root.family : round.placed.map { round.cards[$0] })
        let spots = [CGPoint(x: 0.5, y: 0.09), CGPoint(x: 0.24, y: 0.22), CGPoint(x: 0.76, y: 0.22), CGPoint(x: 0.5, y: 0.36)]
        return ForEach(words.indices, id: \.self) { i in
            Button { s.reader.preview(words[i]) } label: {
                label(words[i], 20).lineLimit(1).frame(width: max(1, min(size.width * 0.36, 150)), height: 42).background(Color(hex: "F4FCEB"), in: UnevenRoundedRectangle(topLeadingRadius: 4, bottomLeadingRadius: 22, bottomTrailingRadius: 4, topTrailingRadius: 22))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(words[i]) })).position(x: size.width * spots[i].x, y: size.height * spots[i].y)
        }
    }

    private func sayRoot() { if whole, let said = root.reading { s.reader.preview(said) } }

    private func miss(_ at: Int) {
        wrong = at
        shake = 1
        withAnimation(.linear(duration: 0.9)) { shake = 0 }
    }

    private func tap(_ i: Int) {
        guard !whole else { return }
        s.dismissHint()
        let name = round.opening.place(i).flatMap { RootFamily.names[root.letters[$0]] }, before = round.opened
        if round.tap(i) == false {
            miss(i)
            return s.answer(false, completionName: nil, missName: RootTree.notInRoot)
        }
        wrong = nil
        guard let name else { return }
        if round.grown { s.ask(round.question, source: round.source, after: name) } else if round.opened != before { s.ask(round.question, source: round.source, after: round.opening.word) } else { s.reader.preview(name) }
    }

    private func hang(_ card: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.hang(card)
        if result == false { miss(card) }
        if let result { s.answer(result, completionName: result ? RootTree.blooms : nil, missName: RootTree.otherRoot) } else { s.reader.preview(round.cards[card]) }
    }
}

private struct RootStreetBoard: View {
    @ObservedObject var s: GameSession
    @State var round: RootStreet
    let total: Int
    @State private var picked: Int?
    @State private var over: Int?
    @State private var wrong: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private let walls = ["F1C27D", "9CC7E8", "F3DA8A", "E8A48A", "B9DDA0", "D3B8E8", "F6B8CB"]
    private let high: [CGFloat] = [0.82, 0.96, 0.74, 0.9, 0.8, 0.98, 0.86]
    private var hinted: Int? {
        guard s.hint else { return nil }
        if let picked, !round.home.contains(picked) { return picked }
        return round.verbs.indices.first { !round.home.contains($0) }
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                // Seven in a row need a wide street, and else there are two streets.
                let rows = area.size.width > 620 ? [[0, 1, 2, 3, 4, 5, 6]] : [[0, 1, 2, 3], [4, 5, 6]], tall = max(1, area.size.height / CGFloat(rows.count) - 12)
                VStack(spacing: 0) {
                    ForEach(rows, id: \.self) { row in
                        HStack(alignment: .bottom, spacing: 8) { ForEach(Array(row.reversed()), id: \.self) { building($0, tall * high[$0]) } }.padding(.horizontal, 8).frame(maxWidth: .infinity, alignment: .center).frame(height: tall, alignment: .bottom)
                        Color(hex: "59636E").frame(height: 12)
                    }
                }
            }
            .background(LinearGradient(colors: [Color(hex: "39406F"), Color(hex: "E79A7C")], startPoint: .top, endPoint: .bottom)).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: Array(round.verbs.indices), height: 54, narrow: 4, words: true, space: "street", name: { round.verbs[$0].word }, shown: { !round.home.contains($0) }, lit: { picked == $0 || hinted == $0 }, shake: { wrong == $0 ? shake : 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { card, point in if let building = under(point) { enter(card, building) } }, tap: { card in
                    picked = card
                    s.reader.preview(round.verbs[card].word)
                }) { card in label(round.verbs[card].word, 19).lineLimit(1) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "street")
        .onAppear { s.begin(total: total, question: RootStreet.question, source: "כל פועל נכנס לבניין שלו", hint: true) }
    }

    private func building(_ i: Int, _ height: CGFloat) -> some View {
        let binyan = RootBinyan.allCases[i], verb = round.verbs.firstIndex { $0.binyan == binyan } ?? 0, word = round.verbs[verb].word
        let lit = s.solved || round.home.contains(verb), marked = over == i || hinted == verb, top = UnevenRoundedRectangle(topLeadingRadius: 14, topTrailingRadius: 14)
        return Button {
            if let picked, !round.home.contains(picked), !s.solved { enter(picked, i) } else { s.reader.preview(lit ? word : binyan.rawValue) }
        } label: {
            VStack(spacing: 6) {
                label(binyan.rawValue, 17).lineLimit(1).padding(.vertical, 3).frame(maxWidth: .infinity).background(.white, in: RoundedRectangle(cornerRadius: 8))
                HStack(spacing: 6) { ForEach(0..<2, id: \.self) { _ in RoundedRectangle(cornerRadius: 5).fill(Color(hex: lit ? "FFE680" : "4A5578")) } }
                ZStack {
                    UnevenRoundedRectangle(topLeadingRadius: 10, topTrailingRadius: 10).fill(Color(hex: lit ? "FFF6D0" : "7A5230"))
                    if lit { label(word, 17).lineLimit(1) }
                }
                .frame(height: 38)
            }
            .padding(6).frame(maxWidth: 130).frame(height: max(1, height)).background(Color(hex: marked ? "FFC23C" : walls[i]), in: top)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(binyan.rawValue) })).modifier(Placed(space: "street") { frames[i] = $0 }).animation(.easeInOut(duration: 0.6), value: lit)
        .accessibilityLabel(binyan.rawValue).accessibilityValue(lit ? word : "").accessibilityIdentifier("building-\(i)")
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func enter(_ verb: Int, _ building: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.enter(verb, RootBinyan.allCases[building])
        if result == false {
            wrong = verb
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? RootStreet.everyoneHome : nil, missName: RootStreet.otherBuilding) } else { s.reader.preview(round.verbs[verb].word) }
    }
}
