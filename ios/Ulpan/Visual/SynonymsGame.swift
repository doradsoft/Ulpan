import SwiftUI

/// Two words for the same thing. Keep everything here in sync with Compose.
struct SynonymTwins {
    let word: String, twin: String

    static let daily = [SynonymTwins(word: "גדול", twin: "ענק"), SynonymTwins(word: "קטן", twin: "זעיר"), SynonymTwins(word: "יפה", twin: "נאה"), SynonymTwins(word: "שמח", twin: "עליז"), SynonymTwins(word: "מהר", twin: "בזריזות"), SynonymTwins(word: "חכם", twin: "נבון"), SynonymTwins(word: "חבר", twin: "ידיד"), SynonymTwins(word: "עצוב", twin: "עגום"), SynonymTwins(word: "שקט", twin: "דממה")]
    static let rich = [SynonymTwins(word: "ירח", twin: "לבנה"), SynonymTwins(word: "שמש", twin: "חמה"), SynonymTwins(word: "בית", twin: "מעון"), SynonymTwins(word: "דרך", twin: "נתיב"), SynonymTwins(word: "שקט", twin: "דממה"), SynonymTwins(word: "מתנה", twin: "תשורה"), SynonymTwins(word: "גשם", twin: "מטר"), SynonymTwins(word: "זהב", twin: "פז")]
    static let high = [SynonymTwins(word: "עשיר", twin: "אמיד"), SynonymTwins(word: "פתאום", twin: "לפתע"), SynonymTwins(word: "אולי", twin: "ייתכן"), SynonymTwins(word: "עכשיו", twin: "כעת"), SynonymTwins(word: "לכן", twin: "על כן"), SynonymTwins(word: "סוף", twin: "קץ"), SynonymTwins(word: "טעות", twin: "שגגה"), SynonymTwins(word: "להסתיר", twin: "להצפין")]
}

/// Words of one kind, from the weakest to the strongest.
enum SynonymStrength: CaseIterable {
    case size, heat, voice, pace

    var question: String {
        switch self {
        case .size: "מהקטן לגדול"
        case .heat: "מהקר לחם"
        case .voice: "מהשקט לרועש"
        case .pace: "מהאיטי למהיר"
        }
    }
    var words: [String] {
        switch self {
        case .size: ["זעיר", "קטן", "גדול", "ענק"]
        case .heat: ["קפוא", "קר", "חם", "רותח"]
        case .voice: ["לוחש", "מדבר", "צועק", "שואג"]
        case .pace: ["זוחל", "הולך", "רץ", "דוהר"]
        }
    }
}

/// Stories in which every marked word gets a word that means the same.
enum SynonymStory: CaseIterable {
    case gift, night, judge, sky, help

    static let tale = OppositeTale(question: "אותו סיפור, מילים חדשות", source: "שמים על כל מילה מודגשת מילה נרדפת לה", done: "סיפור יפה!", miss: "לא אותה משמעות")

    var deep: Bool { [.judge, .sky, .help].contains(self) }
    var bits: [OppositeBit] {
        switch self {
        case .gift: [OppositeBit(text: "המלך", from: "החכם", to: "הנבון"), OppositeBit(text: "שלח", from: "מתנה", to: "תשורה"), OppositeBit(text: "אל", from: "הבית", to: "המעון")]
        case .night: [OppositeBit(text: "הנער", from: "השמח", to: "העליז"), OppositeBit(text: "הסתכל", from: "בשקט", to: "בדממה"), OppositeBit(text: "אל", from: "הירח", to: "הלבנה")]
        case .judge: [OppositeBit(text: "השופט מוכן", from: "להסכים", to: "להיאות"), OppositeBit(text: "ורוצה", from: "להתחיל", to: "להחל")]
        case .sky: [OppositeBit(text: "החוקר אוהב", from: "להסתכל", to: "להתבונן"), OppositeBit(text: "ולא", from: "להפסיק", to: "לחדול")]
        case .help: [OppositeBit(text: "המנהל בא", from: "לעזור", to: "לסייע"), OppositeBit(text: "וגם", from: "לדבר", to: "לשוחח")]
        }
    }
    var round: OppositeTelling {
        let others = Self.allCases.filter { $0 != self && $0.deep == deep }.flatMap(\.bits).map(\.to)
        return OppositeTelling(Self.tale, bits: bits, spare: Array(others.shuffled().prefix(deep ? 2 : 1)))
    }
}

/// A place for a card. A step of a bridge has a word of its own, and a stair has none.
struct SynonymStep {
    let word: String?, card: String
}

/// Cards that become a bridge or stairs, and a boy who walks over them as far as they go, from the right.
struct SynonymPath {
    static let bridge = "בונים גשר מילים", across = "עברנו!", ontoTop = "הגענו למעלה!", notThere = "לא במקום"

    let question: String, steps: [SynonymStep], cards: [String], miss: String
    private(set) var placed = Set<Int>()

    init(_ twins: [SynonymTwins], spare: SynonymTwins) {
        question = Self.bridge
        steps = twins.map { SynonymStep(word: $0.word, card: $0.twin) }
        cards = (twins.map(\.twin) + [spare.twin]).shuffled()
        miss = SynonymStory.tale.miss
    }

    init(_ strength: SynonymStrength) {
        question = strength.question
        steps = strength.words.map { SynonymStep(word: nil, card: $0) }
        cards = strength.words.shuffled()
        miss = Self.notThere
    }

    var stairs: Bool { steps.allSatisfy { $0.word == nil } }
    var source: String { stairs ? "ארבע מילים מאותו סוג, בעוצמה עולה" : "על כל מילה מניחים מילה נרדפת לה" }
    var done: String { stairs ? Self.ontoTop : Self.across }
    /// How far the boy can walk.
    var walked: Int { steps.indices.prefix { placed.contains($0) }.count }

    func used(_ card: Int) -> Bool { placed.contains { steps[$0].card == cards[card] } }

    mutating func put(_ card: Int, on step: Int) -> Bool? {
        guard !placed.contains(step), !used(card) else { return nil }
        guard steps[step].card == cards[card] else { return false }
        placed.insert(step)
        return placed.count == steps.count ? true : nil
    }
}

enum SynonymTask {
    case path(SynonymPath), story(OppositeTelling)

    var key: String {
        switch self {
        case .path(let round): "\(round.steps.map(\.card))\(round.cards)"
        case .story(let round): "\(round.bits[0].text)\(round.words)"
        }
    }

    static func deal(level: Level) -> [SynonymTask] {
        let stories = SynonymStory.allCases.filter { $0.deep == (level == .teen) }.shuffled(), strength = SynonymStrength.allCases.shuffled()[0]
        func bridge(_ twins: ArraySlice<SynonymTwins>, _ spare: SynonymTwins) -> SynonymTask { .path(SynonymPath(Array(twins), spare: spare)) }
        switch level {
        case .baby, .little:
            let twins = SynonymTwins.daily.shuffled()
            return [bridge(twins[0..<3], twins[8]), .path(SynonymPath(Bool.random() ? .size : .heat)), bridge(twins[3..<6], twins[8]), bridge(twins[6...], twins[0])]
        case .big:
            let twins = SynonymTwins.rich.shuffled()
            return [bridge(twins[0..<4], twins[4]), .path(SynonymPath(strength)), .story(stories[0].round), bridge(twins[4...], twins[0])]
        case .teen:
            let twins = SynonymTwins.high.shuffled()
            return [bridge(twins[0..<4], twins[4]), .story(stories[0].round), .path(SynonymPath(strength)), bridge(twins[4...], twins[0]), .story(stories[1].round)]
        }
    }
}

struct SynonymsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [SynonymTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "SYNONYMS:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    SynonymTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: SynonymTask) -> some View {
        switch task {
        case .path(let round): SynonymPathBoard(s: s, round: round, total: rounds.count)
        case .story(let round): OppositeStoryBoard(s: s, round: round, total: rounds.count)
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

/// Where everything of a path is, in points.
private struct SynonymPlan {
    let size: CGSize, count: Int, stairs: Bool

    let plank: CGFloat = 54
    var bank: CGFloat { min(size.width * 0.12, 90) }
    var each: CGFloat { max(1, (size.width - bank * 2) / CGFloat(max(1, count))) }
    var boy: CGFloat { min(size.height * 0.3, 130) }
    var rise: CGFloat { stairs ? max(0, (size.height - boy - plank - 34) / CGFloat(max(1, count))) : 0 }
    var ground: CGFloat { stairs ? size.height - 26 : size.height * 0.56 }

    func top(_ step: Int) -> CGFloat { stairs ? ground - rise * CGFloat(step + 1) : ground }
    func middle(_ step: Int) -> CGFloat { size.width - bank - each * (CGFloat(step) + 0.5) }

    /// He stands on the bank, then on a step, and at the end on the other bank or on the highest stair.
    func spot(_ step: Int) -> CGPoint {
        if step <= 0 { return CGPoint(x: size.width - max(bank / 2, 34), y: ground) }
        if step > count { return stairs ? CGPoint(x: middle(count - 1), y: top(count - 1)) : CGPoint(x: bank * 0.75, y: ground) }
        return CGPoint(x: middle(step - 1), y: top(step - 1))
    }
}

private struct SynonymWalker: View, Animatable {
    let plan: SynonymPlan
    let happy: Bool
    var way: CGFloat

    var animatableData: CGFloat {
        get { way }
        set { way = newValue }
    }

    var body: some View {
        let step = Int(way), part = way - CGFloat(step), from = plan.spot(step), to = plan.spot(step + 1), high = plan.boy * 420 / 384, hop = sin(part * 9.42)
        art(happy && part == 0 ? "kid_boy_wave" : "kid_boy").frame(width: high * 240 / 420, height: high)
            .position(x: from.x + (to.x - from.x) * part, y: from.y + (to.y - from.y) * part - high * (406.0 / 420 - 0.5) - hop * hop * 8)
    }
}

private struct SynonymPathBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SynonymPath
    let total: Int
    @State private var picked: Int?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var waiting: Int? { round.steps.indices.first { !round.placed.contains($0) } }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let plan = SynonymPlan(size: area.size, count: round.steps.count, stairs: round.stairs)
                ZStack(alignment: .topLeading) {
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, _ in draw(plan, moment(time.date), in: ctx) } }.accessibilityHidden(true)
                    if !plan.stairs { art("tree_green").frame(width: plan.bank * 1.1, height: plan.bank * 1.25).position(x: plan.bank * 0.4, y: plan.ground - plan.bank * 0.625 + 4).accessibilityHidden(true) }
                    ForEach(round.steps.indices, id: \.self) { step($0, plan) }
                    SynonymWalker(plan: plan, happy: s.solved, way: CGFloat(s.solved ? round.steps.count + 1 : round.walked)).animation(.easeInOut(duration: 0.9), value: s.solved ? round.steps.count + 1 : round.walked)
                        .allowsHitTesting(false).accessibilityHidden(true)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: Array(round.cards.indices), height: 60, words: true, space: "path", name: { round.cards[$0] }, shown: { !round.used($0) }, lit: { picked == $0 || (s.hint && waiting.map { round.steps[$0].card } == round.cards[$0]) }, shake: { missed == $0 ? shake : 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { card, point in if let step = under(point) { put(card, step) } }, tap: { card in
                    picked = card
                    s.reader.preview(round.cards[card])
                }) { card in label(round.cards[card], 22).lineLimit(1) }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "path")
        .onAppear { s.begin(total: total, question: round.question, source: round.source, hint: true) }
    }

    @ViewBuilder private func step(_ i: Int, _ plan: SynonymPlan) -> some View {
        let step = round.steps[i], there = s.solved || round.placed.contains(i), shape = RoundedRectangle(cornerRadius: 12), lit = over == i || (s.hint && i == waiting)
        Button { if let picked, !there { put(picked, i) } else if let name = there ? step.card : step.word { s.reader.preview(name) } } label: {
            ZStack { if there { label(step.card, 17, .white).lineLimit(1).padding(.horizontal, 3).transition(.scale(scale: 0.6)) } }
                .frame(width: max(1, plan.each - 4), height: plan.plank).background(there ? Color(hex: "C98B5A") : lit ? Color(hex: "FFC23C") : .white.opacity(0.6), in: shape)
                .overlay(shape.strokeBorder(Color(hex: there ? "8A5A34" : "B9C8D0"), lineWidth: 3))
        }
        .buttonStyle(AnswerStyle(preview: { if let name = there ? step.card : step.word { s.reader.preview(name) } })).modifier(Placed(space: "path") { frames[i] = $0 })
        .position(x: plan.middle(i), y: plan.top(i) + plan.plank / 2).animation(.spring(response: 0.4, dampingFraction: 0.5), value: there)
        .accessibilityLabel(there ? step.card : "\(i + 1)").accessibilityIdentifier("step-\(i)")
        if let word = step.word {
            Button { s.reader.preview(word) } label: { label(word, 18).lineLimit(1).frame(width: max(1, plan.each - 8), height: 50).background(Color(hex: "FFF0C2"), in: shape) }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(word) })).position(x: plan.middle(i), y: plan.top(i) + plan.plank + 35).accessibilityLabel(word)
        }
    }

    private func draw(_ plan: SynonymPlan, _ clock: Double, in ctx: GraphicsContext) {
        let size = plan.size, w = size.width, h = size.height, grass = Color(hex: "7DBB5E")
        func rect(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, _ color: Color, _ corner: CGFloat = 0) {
            ctx.fill(Path(roundedRect: CGRect(x: x, y: y, width: max(0, width), height: max(0, height)), cornerRadius: corner), with: .color(color))
        }
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "9FDCF7"), Color(hex: "E8F8FE")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: h)))
        if plan.stairs {
            rect(0, plan.ground, w, h, grass)
            for i in round.steps.indices {
                let top = plan.top(i) + plan.plank / 2
                rect(plan.middle(i) - plan.each / 2 + 3, top, plan.each - 6, plan.ground - top, Color(hex: s.solved || round.placed.contains(i) ? "E0B65E" : "D5E3EA"), 8)
            }
        } else {
            rect(0, h * 0.8, w, h * 0.2, Color(hex: "3E8FC4"))
            for i in 0...12 {
                let x = w * CGFloat(i) / 12 + CGFloat(sin(clock + Double(i))) * 6, y = h * (0.86 + CGFloat(i % 2) * 0.06) + 6
                ctx.stroke(Path { path in
                    path.move(to: CGPoint(x: x - 20, y: y))
                    path.addQuadCurve(to: CGPoint(x: x + 20, y: y), control: CGPoint(x: x, y: y - 12))
                }, with: .color(.white.opacity(0.4)), style: StrokeStyle(lineWidth: 3, lineCap: .round))
            }
            for x in [-20, w - plan.bank] {
                rect(x, plan.ground, plan.bank + 20, h, Color(hex: "B98A5E"), 12)
                rect(x, plan.ground, plan.bank + 20, 18, grass, 9)
            }
            for i in round.steps.indices { rect(plan.middle(i) - 5, plan.ground + plan.plank / 2, 10, h, Color(hex: "8A5A34")) }
        }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func put(_ card: Int, _ step: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        picked = nil
        let result = round.put(card, on: step)
        if result == false {
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? round.done : nil, missName: round.miss) }
    }
}
