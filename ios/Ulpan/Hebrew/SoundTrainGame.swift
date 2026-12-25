import SwiftUI

/// What a wagon asks of the picture that travels in it. Keep in sync with Compose.
enum TrainRule {
    /// The engine carries a sample, and every wagon takes a word with the same first or last sound.
    case sameStart, sameEnd
    /// Every wagon has its own letter.
    case firstLetter, lastLetter
    /// Every wagon has a letter with its vowel.
    case syllable
    /// Every word starts with the sound that ended the one before it.
    case chain

    var question: String {
        switch self {
        case .sameStart: "העלו לרכבת תמונות שמתחילות באותו צליל"
        case .sameEnd: "העלו לרכבת תמונות שנגמרות באותו צליל"
        case .firstLetter, .syllable: "העלו כל תמונה לקרון של הצליל הראשון"
        case .lastLetter: "העלו כל תמונה לקרון של הצליל האחרון"
        case .chain: "כל מילה מתחילה בצליל שסיים את הקודמת"
        }
    }

    var source: String {
        switch self {
        case .sameStart: "הקשיבו לתחילת המילה"
        case .sameEnd: "הקשיבו לסוף המילה"
        case .firstLetter: "באיזה צליל המילה מתחילה?"
        case .lastLetter: "באיזה צליל המילה נגמרת?"
        case .syllable: "שימו לב לאות וגם לניקוד"
        case .chain: "חברו את הקרונות לפי הסדר"
        }
    }

    var sampled: Bool { self == .sameStart || self == .sameEnd }
    /// The wagons fill from the engine back, so one tap is enough.
    var inOrder: Bool { sampled || self == .chain }
    var marksStart: Bool { self != .sameEnd && self != .lastLetter }
    var marksEnd: Bool { self == .sameEnd || self == .lastLetter || self == .chain }
}

extension PictureWord {
    private var sounds: String { (Reading.lookup(name)?.ipa ?? "").replacingOccurrences(of: "ˈ", with: "").replacingOccurrences(of: "|", with: "") }

    /// The consonant that opens the word, as it sounds.
    var opening: String { sounds.hasPrefix("ts") ? "ts" : String(sounds.prefix(1)) }

    /// The consonant that closes the word, or nil after a vowel.
    var closing: String? {
        guard let last = sounds.last, !"aeiou".contains(last) else { return nil }
        return sounds.hasSuffix("ts") ? "ts" : String(last)
    }
}

/// The rules of one train, kept apart from the view.
struct SoundTrain {
    /// The first letter with its vowel, for words whose first syllable is easy to hear.
    static let syllableSigns = [
        "balloon": "בַּ", "egg": "בֵּ", "fish": "דָּ", "door": "דֶּ", "dolphin": "דוֹ", "elephant": "פִּי", "flower": "פֶּ",
        "hammer": "פַּ", "cat": "חָ", "wheat": "חִ", "beach": "חוֹ", "horse": "סוּ", "book": "סֵ", "boat": "סִי",
        "drum": "תּוֹ", "strawberry": "תּוּ", "apple": "תַּ", "jug": "כַּ", "crown": "כֶּ", "snake": "נָ", "candle": "נֵ",
        "camel": "גָּ", "carrot": "גֶּ", "key": "מַ", "bed": "מִ", "bouquet": "זֵ", "olive": "זַ",
    ]
    private static let words = PictureWord.all.values.sorted { $0.id < $1.id }
    /// Words of up to two syllables. א and ע sound the same in speech, so no word of theirs opens a round.
    private static let short = words.filter { (Reading.lookup($0.name)?.ipa.filter { "aeiou".contains($0) }.count ?? 9) <= 2 }
    private static let starts = Dictionary(grouping: short.filter { $0.opening != "ʔ" }, by: \.opening)
    private static let ends = Dictionary(grouping: short.filter { $0.closing != nil }, by: { $0.closing! })

    let rule: TrainRule
    let engine: PictureWord?
    /// One right picture for every wagon, counted from the engine back.
    let order: [PictureWord]
    let tray: [PictureWord]
    let signs: [String]
    private(set) var loaded = [Int: PictureWord]()
    /// The picture that waits for the player to choose its wagon.
    private(set) var picked: PictureWord?

    init(rule: TrainRule, engine: PictureWord?, order: [PictureWord], tray: [PictureWord], signs: [String]) {
        self.rule = rule
        self.engine = engine
        self.order = order
        self.tray = tray
        self.signs = signs
    }

    var nextWagon: Int? { order.indices.first { loaded[$0] == nil } }
    func gone(_ word: PictureWord) -> Bool { loaded.values.contains(word) }

    func fits(_ word: PictureWord, _ wagon: Int) -> Bool {
        switch rule {
        case .sameStart: word.opening == engine?.opening
        case .sameEnd: word.closing == engine?.closing
        case .firstLetter: word.opening == order[wagon].opening
        case .lastLetter: word.closing == order[wagon].closing
        case .syllable: Self.syllableSigns[word.id] == signs[wagon]
        case .chain: word.opening == (wagon == 0 ? engine : loaded[wagon - 1])?.closing
        }
    }

    mutating func pick(_ word: PictureWord) {
        if tray.contains(word) && !gone(word) { picked = word }
    }

    /// Returns false for a picture that does not belong there, and true when the train is full.
    mutating func load(_ word: PictureWord, _ target: Int) -> Bool? {
        guard let wagon = rule.inOrder ? nextWagon : target, order.indices.contains(wagon), loaded[wagon] == nil,
              tray.contains(word), !gone(word) else { return nil }
        picked = nil
        guard fits(word, wagon) else { return false }
        loaded[wagon] = word
        return loaded.count == order.count ? true : nil
    }

    /// Four trains for each level: a sample for BABY, letters for LITTLE, vowels and word chains for BIG.
    static func deal(level: Level) -> [SoundTrain] {
        switch level {
        case .baby:
            let sounds = starts.filter { $0.value.count >= 3 }.keys.shuffled().prefix(3)
            let last = ends.filter { $0.value.count >= 3 }.keys.randomElement()!
            return sounds.map { sampled(.sameStart, $0) } + [sampled(.sameEnd, last)]
        case .little:
            return lettered(.firstLetter, starts) + lettered(.lastLetter, ends)
        default:
            let ids = Dictionary(grouping: syllableSigns.keys, by: { String(PictureWord.all[$0]!.name.prefix(1)) })
            let pairs = ids.values.map { Array($0.shuffled().prefix(2)) }.shuffled()
            let vowels = [pairs[0] + pairs[1], pairs[2] + pairs[3]].map { ids -> SoundTrain in
                let order = ids.shuffled().map { PictureWord.all[$0]! }
                return SoundTrain(rule: .syllable, engine: nil, order: order, tray: order.shuffled(), signs: order.map { syllableSigns[$0.id]! })
            }
            return vowels + [chain(), chain()]
        }
    }

    private static func sampled(_ rule: TrainRule, _ sound: String) -> SoundTrain {
        func heard(_ word: PictureWord) -> String? { rule == .sameStart ? word.opening : word.closing }
        let group = Array((rule == .sameStart ? starts : ends)[sound]!.shuffled().prefix(3))
        let others = short.filter { heard($0) != nil && heard($0) != sound }.shuffled().prefix(2)
        let order = Array(group.dropFirst())
        return SoundTrain(rule: rule, engine: group[0], order: order, tray: (order + others).shuffled(), signs: ["", ""])
    }

    private static func lettered(_ rule: TrainRule, _ groups: [String: [PictureWord]]) -> [SoundTrain] {
        let deck = groups.values.shuffled().prefix(8).map { $0.randomElement()! }
        return [Array(deck.prefix(4)), Array(deck.dropFirst(4))].map { order in
            SoundTrain(rule: rule, engine: nil, order: order, tray: order.shuffled(),
                       signs: order.map { String(rule == .firstLetter ? $0.name.first! : $0.name.last!) })
        }
    }

    /// Deals a chain in which every wagon has exactly one picture that fits.
    private static func chain() -> SoundTrain {
        while true {
            var line = [words.filter { $0.closing != nil }.randomElement()!]
            while line.count < 5 {
                let last = line.count == 4
                guard let next = words.filter({ $0.opening == line.last!.closing && !line.contains($0) && ($0.closing != nil || last) })
                    .randomElement() else { break }
                line.append(next)
            }
            let needs = line.dropLast().map(\.closing)
            guard line.count == 5, Set(needs).count == needs.count else { continue }
            let order = Array(line.dropFirst())
            let extra = words.filter { !needs.contains($0.opening) && !line.contains($0) }.randomElement()!
            return SoundTrain(rule: .chain, engine: line[0], order: order, tray: (order + [extra]).shuffled(), signs: ["", "", "", ""])
        }
    }
}

struct SoundTrainGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [SoundTrain]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                TrainStation(s: s, train: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "PHONEMES:\(s.level.rawValue)",
                                               signature: { $0.map { $0.tray.map(\.id).joined(separator: ",") }.joined(separator: ";") }) {
                    SoundTrain.deal(level: s.level)
                }
            }
        }
    }
}

private struct TrainStation: View {
    @ObservedObject var s: GameSession
    @State var train: SoundTrain
    let total: Int
    @State private var held: PictureWord?
    @State private var drag = CGSize.zero
    @State private var missed: PictureWord?
    @State private var shake: CGFloat = 0
    @State private var leftAt: Date?
    @State private var stage = CGSize.zero
    @State private var wagons = [Int: CGRect]()

    private static let finals: [String: String] = ["ך": "כ", "ם": "מ", "ן": "נ", "ף": "פ", "ץ": "צ"]

    private var hint: (word: PictureWord, wagon: Int)? {
        guard s.hint else { return nil }
        let words = train.picked.map { [$0] } ?? train.tray.filter { !train.gone($0) }
        for word in words {
            if let wagon = train.order.indices.first(where: {
                train.loaded[$0] == nil && train.fits(word, $0) && (!train.rule.inOrder || $0 == train.nextWagon)
            }) { return (word, wagon) }
        }
        return nil
    }

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                scene(area.size)
                    .onAppear { stage = area.size }
                    .onChange(of: area.size) { _, size in stage = size }
            }
                .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved { platform.zIndex(1) }
        }
        .coordinateSpace(name: "station").modifier(HasCards { train.tray.flatMap { [train.gone($0), train.picked == $0] } })
        // The engine stands on the right, where Hebrew words start, on both platforms.
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: train.rule.question, source: train.rule.source, hint: true,
                    narration: [train.engine.flatMap { Reading.lookup($0.name) }].compactMap { $0 })
            s.onNumber = { index in
                if train.tray.indices.contains(index) { tap(train.tray[index]) }
            }
        }
    }

    /// Says the name of the letter on a wagon, or the syllable that opens its picture.
    private func hear(_ wagon: Int) {
        let sign = train.signs[wagon]
        if train.rule == .syllable {
            let sound = Reading.lookup(train.order[wagon].name)?.pronunciation.split(separator: "|").first
            if let sound { s.reader.preview(Reading(sign, String(sound))) }
            return
        }
        if let letter = HebrewLessons.shared.letters[Self.finals[sign] ?? sign] { s.reader.preview(letter.reading) }
    }

    private func tap(_ word: PictureWord) {
        guard !s.solved else { return }
        if train.rule.inOrder {
            give(word, 0)
        } else {
            train.pick(word)
            s.reader.preview(word.name)
        }
    }

    private func give(_ word: PictureWord, _ wagon: Int) {
        guard !s.solved, !train.gone(word) else { return }
        s.dismissHint()
        let before = train.loaded.count
        var next = train
        let result = next.load(word, wagon)
        withAnimation(.spring(response: 0.4, dampingFraction: 0.55)) { train = next }
        switch result {
        case true?:
            leftAt = Date()
            s.answer(true, completionName: word.name)
        case false?:
            missed = word
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false, completionName: nil, missName: word.name)
        case nil: if next.loaded.count > before { s.reader.preview(word.name) }
        }
    }

    private func wagonWidth(_ size: CGSize) -> CGFloat { min(size.width / (CGFloat(train.order.count) + 1.15), size.height * 0.46, 168) }
    private func trainStart(_ size: CGSize) -> CGFloat { (size.width + wagonWidth(size) * CGFloat(train.order.count + 1)) / 2 }

    private func scene(_ size: CGSize) -> some View {
        let unit = wagonWidth(size), start = trainStart(size), ground = size.height * 0.72
        let aim = hint?.wagon
        return ZStack {
            TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
                Canvas { ctx, size in
                    // A full train pulls out: the land rolls by, the wheels turn and the chimney smokes.
                    let age = leftAt.map { time.date.timeIntervalSince($0) } ?? 0
                    let roll = s.solved ? CGFloat(age * age / (age + 3)) * 0.35 : 0
                    let art = TrainArt(size: size, ground: ground, unit: unit, roll: roll)
                    art.landscape(in: &ctx)
                    for wagon in train.order.indices {
                        art.wagon(left: start - unit * CGFloat(wagon + 2), index: wagon,
                                  lit: aim == wagon || train.picked != nil && train.loaded[wagon] == nil, in: &ctx)
                    }
                    art.engine(left: start - unit, smoking: s.solved, in: &ctx)
                }
            }
            .allowsHitTesting(false)
            if let engine = train.engine { cargo(engine, x: start - unit * 0.72, y: ground - unit * 1.02, side: unit * 0.42) }
            ForEach(train.order.indices, id: \.self) { wagon in
                let middle = start - unit * (CGFloat(wagon) + 1.5)
                Button {
                    if let word = train.picked, train.loaded[wagon] == nil {
                        give(word, wagon)
                    } else {
                        hear(wagon)
                    }
                } label: {
                    Color.clear.frame(width: unit, height: unit * 1.2).contentShape(Rectangle())
                }
                .buttonStyle(AnswerStyle(preview: { hear(wagon) })).modifier(Placed(space: "station") { wagons[wagon] = $0 }).disabled(s.solved || train.rule.inOrder)
                .accessibilityLabel(train.signs[wagon].isEmpty ? "קרון \(wagon + 1)" : train.signs[wagon])
                .accessibilityIdentifier("wagon-\(wagon)")
                .position(x: middle, y: ground - unit * 0.5)
                if !train.signs[wagon].isEmpty {
                    Text(train.signs[wagon]).font(.system(size: unit * 0.25, weight: .bold)).foregroundStyle(Color.ink).fixedSize()
                        .padding(.horizontal, unit * 0.1).background(Color.paper, in: RoundedRectangle(cornerRadius: 8))
                        .position(x: middle, y: ground - unit * 0.33).allowsHitTesting(false)
                }
                if let word = train.loaded[wagon] { cargo(word, x: middle, y: ground - unit * 0.84, side: unit * 0.62) }
            }
        }
        .accessibilityElement(children: .contain).accessibilityIdentifier("train")
    }

    /// A picture on the train. A tap or a hold reads it, and its name appears once the train leaves.
    private func cargo(_ word: PictureWord, x: CGFloat, y: CGFloat, side: CGFloat) -> some View {
        Button { s.reader.preview(word.name) } label: {
            ZStack {
                if let picture = Art.load(word.picture) {
                    Image(uiImage: picture).resizable().scaledToFit().frame(width: side, height: side)
                }
            }
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(word.name) }))
        .overlay(alignment: .top) {
            if s.solved {
                marked(word.name).font(.custom("Assistant-ExtraLight", size: side < 60 ? 15 : 20).weight(.bold)).fixedSize()
                    .padding(.horizontal, 6).background(Color.paper.opacity(0.92), in: RoundedRectangle(cornerRadius: 9))
                    .offset(y: -32)
            }
        }
        .position(x: x, y: y)
        .transition(.move(edge: .top).combined(with: .opacity))
        .accessibilityLabel(word.name).accessibilityIdentifier("loaded-\(word.id)")
    }

    private func marked(_ name: String) -> Text {
        let head = train.rule.marksStart ? 1 : 0, tail = train.rule.marksEnd ? 1 : 0
        return Text(String(name.prefix(head))).foregroundColor(Color(hex: "C8431F"))
            + Text(String(name.dropFirst(head).dropLast(tail))).foregroundColor(Color.ink)
            + Text(String(name.suffix(tail))).foregroundColor(Color(hex: "2F62C4"))
    }

    /// The pictures wait on the platform. They are dragged onto the train, or tapped.
    private var platform: some View {
        GeometryReader { area in
            let count = CGFloat(train.tray.count)
            let side = min(104, (area.size.width - 20 - 8 * (count - 1)) / count)
            HStack(spacing: 8) {
                ForEach(train.tray, id: \.self) { card($0, side: side) }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
        .frame(height: 124)
        .background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(Color(hex: "C9AE80"), lineWidth: 2).allowsHitTesting(false))
    }

    /// The nearest wagon, with its middle.
    private func under(_ point: CGPoint) -> (wagon: Int, middle: CGPoint)? {
        wagons.min { abs($0.value.midX - point.x) < abs($1.value.midX - point.x) }.map { (wagon: $0.key, middle: CGPoint(x: $0.value.midX, y: $0.value.midY)) }
    }

    private func card(_ word: PictureWord, side: CGFloat) -> some View {
        let gone = train.gone(word), lit = word == train.picked || word == hint?.word
        let shape = RoundedRectangle(cornerRadius: 18)
        let movement = DragGesture(minimumDistance: 6, coordinateSpace: .named("station")).onChanged { value in
            if held != word {
                s.pairs.lift()
                s.reader.preview(word.name)
            }
            held = word
            drag = value.translation
            let at = value.translation.height < -side * 0.4 ? under(value.location) : nil
            s.pairs.over("station", at?.middle ?? .zero)
        }.onEnded { value in
            held = nil
            drag = .zero
            guard value.translation.height < -side * 0.4 else { return }
            // Any height above the platform is good enough. The nearest wagon gets the picture.
            if let at = under(value.location) { s.pairs.drop("station", at.middle) { give(word, at.wagon) } }
        }
        return Button {
            s.pairs.tap("station", read: { s.reader.preview(word.name) }, drop: { point in if let at = under(point) { give(word, at.wagon) } }, otherwise: { tap(word) })
        } label: {
            ZStack {
                shape.fill(.white)
                if let picture = Art.load(word.picture) {
                    Image(uiImage: picture).resizable().scaledToFit().frame(width: side * 0.76, height: side * 0.76).carried(held == word, drag)
                }
            }
            .frame(width: side, height: side)
            .overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color(hex: "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(word.name) }))
        .teaches("card", !s.solved && word == train.tray.first { !train.gone($0) }, (0.5, 0.4), (0.5, -1.2))
        .modifier(CargoShake(amount: missed == word ? shake : 0))
        .zIndex(held == word ? 1 : 0)
        .opacity(gone ? 0 : 1).allowsHitTesting(!gone)
        .accessibilityLabel(word.name)
        .accessibilityIdentifier("cargo-\(word.id)")
    }
}

private struct CargoShake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: CGFloat(sin(Double(amount) * 22)) * 10 * amount, y: 0))
    }
}

/// Draws the land and the train. `roll` counts screen widths. Positions match Compose.
private struct TrainArt {
    let size: CGSize
    let ground, unit, roll: CGFloat

    private static let paints = ["2E9E8A", "E9A23B", "5B79D6", "C75C9A"].map { Color(hex: $0) }
    private static let dark = Color(hex: "3B424C")

    private func circle(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: x - radius, y: y - radius, width: radius * 2, height: radius * 2))
    }

    func landscape(in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height, small = min(w, h)
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(
            Gradient(colors: [Color(hex: "BFE6F7"), Color(hex: "F3FAEE")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: ground)))
        ctx.fill(circle(w * 0.12, h * 0.14, small * 0.08), with: .color(Color(hex: "FFE27A")))
        for i in 0..<3 {
            // Clouds leave on the left and come back on the right.
            var place = (0.35 + CGFloat(i) * 0.42 - roll * 0.12).truncatingRemainder(dividingBy: 1.3)
            if place < 0 { place += 1.3 }
            let puff = small * 0.05, x = w * (place - 0.15), y = h * (0.12 + 0.1 * CGFloat(i % 2))
            for (dx, r) in [(CGFloat(-1.1), CGFloat(0.75)), (0, 1.1), (1.1, 0.8)] {
                ctx.fill(circle(x + puff * dx, y, puff * r), with: .color(.white.opacity(0.8)))
            }
        }
        let hills: [(speed: CGFloat, height: CGFloat, color: String)] = [(0.25, 0.3, "BFDDAF"), (0.6, 0.17, "94C981")]
        for hill in hills {
            let step = w / 2, shift = (roll * hill.speed * w).truncatingRemainder(dividingBy: step)
            for i in 0...3 {
                ctx.fill(Path(ellipseIn: CGRect(x: CGFloat(i) * step - shift - step * 0.25, y: ground - h * hill.height,
                                                width: step * 1.5, height: h * hill.height * 2.4)), with: .color(Color(hex: hill.color)))
            }
        }
        ctx.fill(Path(CGRect(x: 0, y: ground, width: w, height: h - ground)), with: .color(Color(hex: "7DB968")))
        var x = -(roll * w).truncatingRemainder(dividingBy: 30)
        while x < w {
            ctx.fill(Path(CGRect(x: x, y: ground + 5, width: 12, height: 10)), with: .color(Color(hex: "8A6442")))
            x += 30
        }
        ctx.fill(Path(CGRect(x: 0, y: ground, width: w, height: 5)), with: .color(Color(hex: "6E7681")))
    }

    private func wheel(_ x: CGFloat, _ y: CGFloat, _ radius: CGFloat, in ctx: inout GraphicsContext) {
        ctx.fill(circle(x, y, radius), with: .color(Self.dark))
        ctx.fill(circle(x, y, radius * 0.62), with: .color(Color(hex: "D9DEE5")))
        let turn = Double(roll * size.width / radius)
        for i in 0..<3 {
            let angle = turn + Double(i) * .pi / 3
            let dx = CGFloat(cos(angle)) * radius * 0.62, dy = CGFloat(sin(angle)) * radius * 0.62
            var spoke = Path()
            spoke.move(to: CGPoint(x: x - dx, y: y - dy))
            spoke.addLine(to: CGPoint(x: x + dx, y: y + dy))
            ctx.stroke(spoke, with: .color(Self.dark), lineWidth: radius * 0.16)
        }
        ctx.fill(circle(x, y, radius * 0.2), with: .color(Self.dark))
    }

    func wagon(left: CGFloat, index: Int, lit: Bool, in ctx: inout GraphicsContext) {
        let radius = unit * 0.1
        let body = CGRect(x: left + unit * 0.06, y: ground - unit * 0.56, width: unit * 0.88, height: unit * 0.42)
        var hook = Path()
        hook.move(to: CGPoint(x: left - unit * 0.06, y: ground - radius * 2))
        hook.addLine(to: CGPoint(x: left + unit * 1.06, y: ground - radius * 2))
        ctx.stroke(hook, with: .color(Self.dark), lineWidth: unit * 0.05)
        ctx.fill(Path(roundedRect: body, cornerRadius: unit * 0.07), with: .color(Self.paints[index % Self.paints.count]))
        ctx.fill(Path(roundedRect: CGRect(x: body.minX, y: body.minY, width: body.width, height: unit * 0.07), cornerRadius: unit * 0.035),
                 with: .color(.white.opacity(0.3)))
        if lit { ctx.stroke(Path(roundedRect: body, cornerRadius: unit * 0.07), with: .color(Color(hex: "FFC94A")), lineWidth: unit * 0.05) }
        for x in [CGFloat(0.27), 0.73] { wheel(left + unit * x, ground - radius, radius, in: &ctx) }
    }

    func engine(left: CGFloat, smoking: Bool, in ctx: inout GraphicsContext) {
        func block(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, _ corner: CGFloat, _ color: Color) {
            ctx.fill(Path(roundedRect: CGRect(x: left + unit * x, y: ground - unit * y, width: unit * width, height: unit * height),
                          cornerRadius: unit * corner), with: .color(color))
        }
        let red = Color(hex: "D8452F")
        // The boiler, its chimney and the cow catcher face the way the train drives.
        block(0.4, 0.58, 0.52, 0.4, 0.12, red)
        block(0.72, 0.84, 0.11, 0.28, 0, Self.dark)
        block(0.68, 0.88, 0.19, 0.07, 0.03, Self.dark)
        block(0.02, 1.34, 0.52, 1.18, 0.06, Color(hex: "274E63"))
        block(0.05, 1.27, 0.46, 0.5, 0.05, Color(hex: "FFF7E2"))
        block(-0.02, 1.42, 0.6, 0.1, 0.05, red)
        block(0.02, 0.2, 0.92, 0.06, 0, Self.dark)
        var catcher = Path()
        catcher.addLines([CGPoint(x: left + unit * 0.92, y: ground - unit * 0.22), CGPoint(x: left + unit * 1.06, y: ground - unit * 0.02),
                          CGPoint(x: left + unit * 0.88, y: ground - unit * 0.02)])
        catcher.closeSubpath()
        ctx.fill(catcher, with: .color(Color(hex: "E9A23B")))
        ctx.fill(circle(left + unit * 0.91, ground - unit * 0.42, unit * 0.055), with: .color(Color(hex: "FFE28A")))
        for x in [CGFloat(0.22), 0.7] { wheel(left + unit * x, ground - unit * 0.13, unit * 0.13, in: &ctx) }
        guard smoking else { return }
        for i in 0..<6 {
            let age = (roll * 3 + CGFloat(i) / 6).truncatingRemainder(dividingBy: 1)
            ctx.fill(circle(left + unit * (0.77 - age * 0.9), ground - unit * (0.95 + age * 0.45), unit * (0.06 + 0.14 * age)),
                     with: .color(.white.opacity(0.75 * Double(1 - age))))
        }
    }
}
