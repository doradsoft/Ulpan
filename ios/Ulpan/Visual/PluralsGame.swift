import SwiftUI

/// The endings of the dual and the plural. Keep everything here in sync with Compose.
enum PluralEnding: String, CaseIterable {
    case im = "ים", ot = "ות", ayim = "יים"
}

/// A word that gets an ending.
struct PluralPart {
    let one: String, many: String, ending: PluralEnding

    init(_ one: String, _ many: String, _ ending: PluralEnding) {
        self.one = one
        self.many = many
        self.ending = ending
    }
}

/// A picture that is multiplied when all its words get their ending. It becomes two, or many.
struct PluralSpell {
    let picture: String, two: Bool, parts: [PluralPart]

    init(_ picture: String, two: Bool, _ parts: PluralPart...) {
        self.picture = picture
        self.two = two
        self.parts = parts
    }

    var one: [String] { parts.map(\.one) }
    var many: [String] { parts.map(\.many) }

    static let regularIm = [
        PluralSpell("book", two: false, PluralPart("ספר", "ספרים", .im)),
        PluralSpell("flower", two: false, PluralPart("פרח", "פרחים", .im)),
        PluralSpell("balloon", two: false, PluralPart("בלון", "בלונים", .im)),
        PluralSpell("apple", two: false, PluralPart("תפוח", "תפוחים", .im)),
    ]
    static let regularOt = [
        PluralSpell("notebook", two: false, PluralPart("מחברת", "מחברות", .ot)),
        PluralSpell("car", two: false, PluralPart("מכונית", "מכוניות", .ot)),
        PluralSpell("banana", two: false, PluralPart("בננה", "בננות", .ot)),
        PluralSpell("cake", two: false, PluralPart("עוגה", "עוגות", .ot)),
    ]
    static let body = [
        PluralSpell("hand", two: true, PluralPart("יד", "ידיים", .ayim)),
        PluralSpell("eye", two: true, PluralPart("עין", "עיניים", .ayim)),
        PluralSpell("ear", two: true, PluralPart("אוזן", "אוזניים", .ayim)),
        PluralSpell("shoe", two: true, PluralPart("נעל", "נעליים", .ayim)),
        PluralSpell("leg", two: true, PluralPart("רגל", "רגליים", .ayim)),
    ]
    static let masculineOt = [
        PluralSpell("table", two: false, PluralPart("שולחן", "שולחנות", .ot)),
        PluralSpell("window", two: false, PluralPart("חלון", "חלונות", .ot)),
        PluralSpell("chair_kid", two: false, PluralPart("כיסא", "כיסאות", .ot)),
        PluralSpell("closet", two: false, PluralPart("ארון", "ארונות", .ot)),
        PluralSpell("pencil", two: false, PluralPart("עיפרון", "עפרונות", .ot)),
        PluralSpell("street", two: false, PluralPart("רחוב", "רחובות", .ot)),
    ]
    static let feminineIm = [
        PluralSpell("stone", two: false, PluralPart("אבן", "אבנים", .im)),
        PluralSpell("word", two: false, PluralPart("מילה", "מילים", .im)),
        PluralSpell("ant", two: false, PluralPart("נמלה", "נמלים", .im)),
        PluralSpell("bee", two: false, PluralPart("דבורה", "דבורים", .im)),
        PluralSpell("egg", two: false, PluralPart("ביצה", "ביצים", .im)),
    ]
    static let timeTwo = [
        PluralSpell("day", two: true, PluralPart("יום", "יומיים", .ayim)),
        PluralSpell("week", two: true, PluralPart("שבוע", "שבועיים", .ayim)),
        PluralSpell("month", two: true, PluralPart("חודש", "חודשיים", .ayim)),
        PluralSpell("year", two: true, PluralPart("שנה", "שנתיים", .ayim)),
        PluralSpell("clock", two: true, PluralPart("שעה", "שעתיים", .ayim)),
    ]
    static let timeMany = [
        PluralSpell("day", two: false, PluralPart("יום", "ימים", .im)),
        PluralSpell("week", two: false, PluralPart("שבוע", "שבועות", .ot)),
        PluralSpell("month", two: false, PluralPart("חודש", "חדשים", .im)),
        PluralSpell("year", two: false, PluralPart("שנה", "שנים", .im)),
        PluralSpell("clock", two: false, PluralPart("שעה", "שעות", .ot)),
    ]
    static let special = [
        PluralSpell("dad", two: false, PluralPart("איש", "אנשים", .im)),
        PluralSpell("mom", two: false, PluralPart("אישה", "נשים", .im)),
        PluralSpell("house", two: false, PluralPart("בית", "בתים", .im)),
        PluralSpell("city", two: false, PluralPart("עיר", "ערים", .im)),
        PluralSpell("kid_girl", two: false, PluralPart("אחות", "אחיות", .ot)),
        PluralSpell("kid_girl", two: false, PluralPart("בת", "בנות", .ot)),
    ]
    /// The adjective follows the gender of the noun and not its ending.
    static let agreeing = [
        PluralSpell("table", two: false, PluralPart("שולחן", "שולחנות", .ot), PluralPart("עגול", "עגולים", .im)),
        PluralSpell("window", two: false, PluralPart("חלון", "חלונות", .ot), PluralPart("גדול", "גדולים", .im)),
        PluralSpell("chair_kid", two: false, PluralPart("כיסא", "כיסאות", .ot), PluralPart("חדש", "חדשים", .im)),
        PluralSpell("gem", two: false, PluralPart("אבן", "אבנים", .im), PluralPart("יקרה", "יקרות", .ot)),
        PluralSpell("egg", two: false, PluralPart("ביצה", "ביצים", .im), PluralPart("קטנה", "קטנות", .ot)),
        PluralSpell("ant", two: false, PluralPart("נמלה", "נמלים", .im), PluralPart("חרוצה", "חרוצות", .ot)),
    ]
    static var all: [PluralSpell] { [regularIm, regularOt, body, masculineOt, feminineIm, timeTwo, timeMany, special, agreeing].flatMap { $0 } }
}

/// Magic that multiplies: an ending that is put on its word turns one thing into two or into many.
struct PluralMagic {
    static let question = "מה הסיומת?", otherEnding = "סיומת אחרת", onlyTwo = "כאן יש שניים", moreThanTwo = "כאן יש הרבה", two = "שניים", many = "הרבה", done = "איזה קסם!"
    static let count = 6

    let spells: [PluralSpell]
    private(set) var at = 0
    private(set) var placed = Set<Int>()
    private(set) var miss = Self.otherEnding

    init(_ spells: [PluralSpell]) { self.spells = spells.shuffled() }

    var spell: PluralSpell { spells[at] }
    var multiplied: Bool { placed.count == spell.parts.count }

    mutating func put(_ ending: PluralEnding, on part: Int) -> Bool? {
        guard !placed.contains(part) else { return nil }
        guard spell.parts[part].ending == ending else {
            miss = spell.two ? Self.onlyTwo : ending == .ayim ? Self.moreThanTwo : Self.otherEnding
            return false
        }
        placed.insert(part)
        return multiplied && at == spells.count - 1 ? true : nil
    }

    /// The next thing comes after the last one was multiplied.
    mutating func next() -> Bool {
        guard multiplied, at < spells.count - 1 else { return false }
        placed = []
        at += 1
        return true
    }
}

/// A thing with the words for one and for many.
struct PluralThings {
    let picture: String, one: String, many: String

    static let all = [
        PluralThings(picture: "apple", one: "תפוח", many: "תפוחים"),
        PluralThings(picture: "ball", one: "כדור", many: "כדורים"),
        PluralThings(picture: "banana", one: "בננה", many: "בננות"),
        PluralThings(picture: "bird", one: "ציפור", many: "ציפורים"),
        PluralThings(picture: "flower", one: "פרח", many: "פרחים"),
        PluralThings(picture: "star", one: "כוכב", many: "כוכבים"),
        PluralThings(picture: "fish", one: "דג", many: "דגים"),
        PluralThings(picture: "tree_green", one: "עץ", many: "עצים"),
    ]
}

struct PluralBubble {
    let thing: PluralThings, many: Bool

    var word: String { many ? thing.many : thing.one }
}

/// Bubbles with one thing or with many things in them. The bubble of the word that is said pops, and its things fall to the grass.
struct PluralBubbles {
    static let done = "כל הבועות התפוצצו!", count = 5

    let bubbles: [PluralBubble], calls: [Int]
    /// How many bubbles popped.
    private(set) var popped = 0

    init(_ things: [PluralThings]) {
        bubbles = things.flatMap { [PluralBubble(thing: $0, many: false), PluralBubble(thing: $0, many: true)] }.shuffled()
        calls = Array(bubbles.indices).shuffled()
    }

    var call: Int { calls[min(popped, calls.count - 1)] }
    func gone(_ bubble: Int) -> Bool { calls.prefix(popped).contains(bubble) }

    mutating func pop(_ bubble: Int) -> Bool? {
        guard !gone(bubble) else { return nil }
        guard bubble == call else { return false }
        popped += 1
        return popped == calls.count ? true : nil
    }
}

enum PluralTask {
    case magic(PluralMagic), bubbles(PluralBubbles)

    var key: String {
        switch self {
        case .magic(let round): round.spells.map { $0.many.joined(separator: " ") }.joined(separator: ",")
        case .bubbles(let round): "\(round.bubbles.map(\.word))\(round.calls)"
        }
    }

    static func deal(level: Level) -> [PluralTask] {
        switch level {
        case .baby:
            let things = PluralThings.all.shuffled()
            return [things[0..<2], things[2..<4], things[4..<7]].map { .bubbles(PluralBubbles(Array($0))) }
        case .little:
            let im = PluralSpell.regularIm.shuffled(), ot = PluralSpell.regularOt.shuffled(), two = PluralSpell.body.shuffled()
            return (0..<3).map { i in .magic(PluralMagic([im[i], ot[i]] + two.indices.filter { $0 % 3 == i }.map { two[$0] })) }
        default:
            let ot = PluralSpell.masculineOt.shuffled(), im = PluralSpell.feminineIm.shuffled(), time = Array(PluralSpell.timeTwo.indices).shuffled()
            let rounds: [[PluralSpell]] = [
                Array(ot[0..<2] + im[0..<2]),
                time[0..<2].map { PluralSpell.timeTwo[$0] } + time[2..<4].map { PluralSpell.timeMany[$0] },
                Array(PluralSpell.special.shuffled().prefix(4)),
                Array(ot[2..<4] + im[2..<4]),
                Array(PluralSpell.agreeing.filter { $0.parts[0].ending == .ot }.shuffled().prefix(2)) + Array(PluralSpell.agreeing.filter { $0.parts[0].ending == .im }.shuffled().prefix(1)),
            ]
            return rounds.map { .magic(PluralMagic($0)) }
        }
    }
}

struct PluralsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [PluralTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "PLURALS:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    PluralTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: PluralTask) -> some View {
        switch task {
        case .magic(let round): PluralMagicBoard(s: s, round: round, total: rounds.count)
        case .bubbles(let round): PluralBubbleBoard(s: s, round: round, total: rounds.count)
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

private func mix(_ a: CGFloat, _ b: CGFloat, _ part: CGFloat) -> CGFloat { a + (b - a) * part }

/// The thing on its magic plate. It is animatable, so its copies fly out of it.
private struct PluralStage: View, Animatable {
    let picture: String, count: Int
    var grown: CGFloat

    nonisolated var animatableData: CGFloat {
        get { grown }
        set { grown = newValue }
    }

    var body: some View {
        GeometryReader { area in
            let size = area.size, columns = count < 3 ? count : size.width > size.height * 1.6 ? count : 3, rows = (count + columns - 1) / columns
            let big = max(1, min(size.width * 0.6, size.height * 0.62)), cell = count == 1 ? big : max(1, min(size.width * 0.94 / CGFloat(columns), size.height * 0.8 / CGFloat(rows)))
            let side = max(1, mix(big, cell * 0.92, count == 1 ? 0 : grown))
            ZStack {
                TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(size, moment(time.date), in: ctx) } }
                ForEach(0..<count, id: \.self) { i in
                    art(picture).frame(width: side, height: side)
                        .position(x: size.width / 2 + cell * away(i % columns, of: columns), y: size.height * 0.47 + cell * away(i / columns, of: rows))
                }
            }
        }
    }

    private func away(_ i: Int, of count: Int) -> CGFloat { (CGFloat(i) - CGFloat(count - 1) / 2) * grown }

    private func draw(_ size: CGSize, _ clock: Double, in ctx: GraphicsContext) {
        let w = size.width, h = size.height
        func oval(_ frame: CGRect, _ color: Color) { ctx.fill(Path(ellipseIn: frame), with: .color(color)) }
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "2B1F63"), Color(hex: "7B5BC7")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
        for i in 0..<27 {
            let r = 1.5 + CGFloat(i % 3), x = w * CGFloat(i * 37 % 100) / 100, y = h * CGFloat(i * 53 % 78) / 100
            oval(CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2), .white.opacity(0.35 + 0.3 * sin(clock * 2 + Double(i))))
        }
        oval(CGRect(x: w * 0.06, y: h * 0.8, width: w * 0.88, height: h * 0.18), Color(hex: "F2C14E"))
        oval(CGRect(x: w * 0.09, y: h * 0.8, width: w * 0.82, height: h * 0.14), Color(hex: "FFE08A"))
        // Sparks fly out of the thing while it is multiplied.
        guard grown > 0, grown < 0.98 else { return }
        for i in 0..<18 {
            let turn = CGFloat(i) * 2 * .pi / 18, far = min(w, h) * (0.15 + 0.45 * grown), r = CGFloat(7 - i % 3 * 2)
            oval(CGRect(x: w / 2 + cos(turn) * far - r, y: h * 0.5 + sin(turn) * far - r, width: r * 2, height: r * 2), Color(hex: i % 2 == 0 ? "FFE08A" : "FF9BD2").opacity(Double(1 - grown)))
        }
    }
}

private struct PluralMagicBoard: View {
    @ObservedObject var s: GameSession
    @State var round: PluralMagic
    let total: Int
    @State private var picked: PluralEnding?
    @State private var over: Int?
    @State private var wrong: PluralEnding?
    @State private var shake: CGFloat = 0
    @State private var grown: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var spell: PluralSpell { round.spell }
    private var all: Bool { s.solved || round.multiplied }
    private var waiting: Int? { spell.parts.indices.first { !round.placed.contains($0) } }

    var body: some View {
        VStack(spacing: 10) {
            Button { say(all ? spell.many : spell.one) } label: { PluralStage(picture: spell.picture, count: all ? (spell.two ? 2 : PluralMagic.count) : 1, grown: grown).id(round.at).clipShape(RoundedRectangle(cornerRadius: 24)) }
                .buttonStyle(AnswerStyle(preview: { say(all ? spell.many : spell.one) })).accessibilityLabel((all ? spell.many : spell.one).joined(separator: " "))
                .overlay(alignment: .topTrailing) {
                    let sign = spell.two ? PluralMagic.two : PluralMagic.many
                    Button { s.reader.preview(sign) } label: { label(spell.two ? "×2" : sign, 24).padding(.horizontal, 14).padding(.vertical, 6).background(Color(hex: "FFE08A"), in: RoundedRectangle(cornerRadius: 14)) }
                        .buttonStyle(AnswerStyle(preview: { s.reader.preview(sign) })).accessibilityLabel(sign).padding(12)
                }
            HStack(spacing: 10) { ForEach(Array(spell.parts.indices.reversed()), id: \.self) { word($0) } }.frame(height: 74)
            if !s.solved {
                let endings = PluralEnding.allCases
                PrayerHand(s: s, cards: Array(endings.indices), height: 62, narrow: 3, words: true, endless: true, space: "magic", name: { endings[$0].rawValue }, shown: { _ in true }, lit: { card in picked == endings[card] || (s.hint && waiting.map { spell.parts[$0].ending } == endings[card]) }, shake: { wrong == endings[$0] ? shake : 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { card, point in if let part = under(point) { put(endings[card], part) } }, tap: { card in
                    picked = endings[card]
                    s.reader.preview(endings[card].rawValue)
                }) { card in label("־" + endings[card].rawValue, 26).lineLimit(1) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "magic")
        .onAppear {
            if s.solved { grown = 1 }
            s.begin(total: total, question: PluralMagic.question, source: "גוררים סיומת אל המילה, והקסם מכפיל", hint: true, narration: [reading(spell.one)].compactMap { $0 })
        }
        // The next thing comes after its copies were seen.
        .task(id: round.at * 10 + round.placed.count) {
            guard round.multiplied, !s.solved else { return }
            do { try await Task.sleep(for: .seconds(1.9)) } catch { return }
            guard round.next() else { return }
            grown = 0
            say(spell.one)
        }
    }

    private func word(_ i: Int) -> some View {
        let part = spell.parts[i], there = s.solved || round.placed.contains(i), text = there ? part.many : part.one, lit = over == i || (s.hint && i == waiting)
        return Button {
            if let picked, !there { put(picked, i) } else { s.reader.preview(text) }
        } label: {
            HStack(spacing: 6) {
                if !there { label("?", 20).frame(width: 50, height: 46).overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(hex: "B79B5B"), lineWidth: 3)) }
                label(text, 27).lineLimit(1)
            }
            .padding(.horizontal, 8).frame(maxWidth: 300, maxHeight: .infinity).background(Color(hex: there ? "DDF0D3" : lit ? "FFC23C" : "FFF0C2"), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(text) })).modifier(Placed(space: "magic") { frames[i] = $0 })
        .accessibilityLabel(text).accessibilityIdentifier("word-\(i)")
    }

    private func reading(_ words: [String]) -> Reading? {
        let all = words.compactMap { Reading.lookup($0) }
        return all.dropFirst().reduce(all.first) { said, next in said.map { $0 + next } }
    }

    private func say(_ words: [String]) { if let said = reading(words) { s.reader.preview(said) } }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.key < spell.parts.count && $0.value.contains(point) }?.key }

    private func put(_ ending: PluralEnding, _ part: Int) {
        guard !s.solved, !round.multiplied else { return }
        s.dismissHint()
        let result = round.put(ending, on: part)
        if round.multiplied { withAnimation(.spring(response: 0.7, dampingFraction: 0.55)) { grown = 1 } }
        guard let result else {
            picked = nil
            return say(round.multiplied ? spell.many : [spell.parts[part].many])
        }
        if !result {
            wrong = ending
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? PluralMagic.done : nil, missName: round.miss)
    }
}

/// A bubble that floats with its things. When it pops, they fall to the grass.
private struct PluralFloating: View, Animatable {
    let bubble: PluralBubble, lit: Bool, center: CGPoint, side: CGFloat, pile: CGPoint, small: CGFloat
    var fall: CGFloat

    nonisolated var animatableData: CGFloat {
        get { fall }
        set { fall = newValue }
    }

    var body: some View {
        let count = bubble.many ? PluralBubbles.count : 1, part = min(1, max(0, fall * 4)), inside = side * (count == 1 ? 0.56 : 0.29), now = max(1, mix(inside, small, fall))
        ZStack {
            if part < 1 {
                Circle().fill(RadialGradient(colors: [.white.opacity(0.13), Color(hex: "B9E8FF").opacity(0.53)], center: .center, startRadius: 0, endRadius: max(1, side / 2))).overlay(Circle().strokeBorder(.white, lineWidth: lit ? 7 : 3))
                    .overlay(Circle().trim(from: 0.55, to: 0.69).stroke(.white, style: StrokeStyle(lineWidth: 6, lineCap: .round)).padding(side * 0.12))
                    .frame(width: side, height: side).scaleEffect(1 + part * 0.25).opacity(Double(1 - part)).position(center)
            }
            ForEach(0..<count, id: \.self) { k in
                let from = inner(k, count), to = down(k, count)
                art(bubble.thing.picture).frame(width: now, height: now).position(x: mix(from.x, to.x, fall), y: mix(from.y, to.y, fall))
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    private func inner(_ k: Int, _ count: Int) -> CGPoint {
        guard count > 1 else { return center }
        let turn = CGFloat(k) * 2 * .pi / CGFloat(count) - .pi / 2
        return CGPoint(x: center.x + side * 0.26 * cos(turn), y: center.y + side * 0.26 * sin(turn))
    }

    private func down(_ k: Int, _ count: Int) -> CGPoint {
        guard count > 1 else { return pile }
        return CGPoint(x: pile.x + small * CGFloat(k % 3 - 1) * 0.65, y: pile.y + small * (k < 3 ? 0.25 : -0.5))
    }
}

private struct PluralBubbleBoard: View {
    @ObservedObject var s: GameSession
    @State var round: PluralBubbles
    let total: Int
    @State private var wrong: Int?
    @State private var shake: CGFloat = 0

    private let source = "מפוצצים את הבועה של המילה"

    var body: some View {
        GeometryReader { area in
            let size = area.size, count = round.bubbles.count, columns = size.width > size.height ? (count + 1) / 2 : 2, rows = (count + columns - 1) / columns
            let high = size.height * 0.78, side = max(1, min(size.width / CGFloat(columns), high / CGFloat(rows)) * 0.9), floor = size.width / CGFloat(count), small = max(1, min(floor * 0.42, size.height * 0.1))
            ZStack {
                LinearGradient(colors: [Color(hex: "8AD4F7"), Color(hex: "E3F6FD")], startPoint: .top, endPoint: .bottom)
                Ellipse().fill(Color(hex: "8CC66B")).frame(width: size.width * 1.4, height: size.height * 0.6).position(x: size.width / 2, y: size.height * 1.06)
                TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                    let clock = moment(time.date)
                    ZStack {
                        ForEach(round.bubbles.indices, id: \.self) { i in
                            let gone = s.solved || round.gone(i), away = wrong == i ? sin(shake * 22) * 9 * shake : 0
                            let drift = CGFloat(sin(clock * 0.9 + Double(i) * 2)) * 5 + away, bob = CGFloat(sin(clock * 1.3 + Double(i))) * 6
                            let still = home(i, columns: columns, rows: rows, in: CGSize(width: size.width, height: high)), center = CGPoint(x: still.x + drift, y: still.y + bob)
                            PluralFloating(bubble: round.bubbles[i], lit: s.hint && i == round.call, center: center, side: side, pile: CGPoint(x: floor * (CGFloat(i) + 0.5), y: size.height * 0.9), small: small, fall: gone ? 1 : 0)
                                .animation(.spring(response: 0.8, dampingFraction: 0.6), value: gone)
                        }
                    }
                }
                ForEach(round.bubbles.indices, id: \.self) { i in
                    if !s.solved && !round.gone(i) {
                        let word = round.bubbles[i].word
                        Button { pop(i) } label: { Circle().fill(.white.opacity(0.001)).frame(width: side, height: side) }
                            .buttonStyle(AnswerStyle(preview: { s.reader.preview(word) })).accessibilityLabel(word).accessibilityIdentifier("bubble-\(i)")
                            .position(home(i, columns: columns, rows: rows, in: CGSize(width: size.width, height: high)))
                    }
                }
            }
            .frame(width: size.width, height: size.height)
        }
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .onAppear { s.begin(total: total, question: round.bubbles[round.call].word, source: source, hint: true) }
    }

    private func home(_ i: Int, columns: Int, rows: Int, in size: CGSize) -> CGPoint {
        CGPoint(x: size.width * (CGFloat(i % columns) + 0.5) / CGFloat(columns), y: size.height * (CGFloat(i / columns) + 0.5) / CGFloat(rows))
    }

    private func pop(_ i: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.pop(i)
        if result == false {
            wrong = i
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? PluralBubbles.done : nil, missName: round.bubbles[i].word) } else { s.ask(round.bubbles[round.call].word, source: source, after: round.bubbles[i].word) }
    }
}
