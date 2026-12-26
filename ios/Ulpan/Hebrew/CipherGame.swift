import SwiftUI

/// The secret alphabet: one animal of the classification games for each letter. Keep in sync with Compose.
enum CipherCode {
    static let alphabet = Array("אבגדהוזחטיכלמנסעפצקרשת")
    static let animals: [(picture: String, name: String)] = [
        ("lion", "אריה"), ("duck", "ברווז"), ("bee", "דבורה"), ("snail", "חילזון"), ("whale", "לוויתן"), ("ant", "נמלה"),
        ("horse", "סוס"), ("spider", "עכביש"), ("butterfly", "פרפר"), ("turtle", "צב"), ("monkey", "קוף"), ("octopus", "תמנון"),
        ("dove", "יונה"), ("shark", "כריש"), ("crab", "סרטן"), ("owl", "ינשוף"), ("frog", "צפרדע"), ("rooster", "תרנגול"),
        ("penguin", "פינגווין"), ("parrot", "תוכי"), ("scorpion", "עקרב"), ("bat", "עטלף"),
    ]
    static let medial = Array("כמנפצ")
    static let final = Array("ךםןףץ")

    static func index(_ char: Character) -> Int {
        let base = final.firstIndex(of: char).map { medial[$0] } ?? char
        return alphabet.firstIndex(of: base)!
    }

    static func mod(_ value: Int) -> Int { ((value % 22) + 22) % 22 }

    static func image(_ animal: Int) -> Image {
        Art.load("organism_\(animals[animal].picture)").map { Image(uiImage: $0) } ?? Image(systemName: "pawprint")
    }
}

struct CipherSaying: Equatable {
    let text, source: String
    let words: [String]
    /// The alphabet index of every letter, word by word. A final form shares its letter's animal.
    let letters: [Int]
    /// The slot numbers of each word.
    let slots: [Range<Int>]

    init(_ text: String, _ source: String) {
        self.text = text
        self.source = source
        words = text.split(separator: " ").map(String.init)
        letters = words.joined().map(CipherCode.index)
        var start = 0
        slots = words.map { word in
            defer { start += word.count }
            return start..<(start + word.count)
        }
    }

    /// How a letter looks in a slot. Hebrew spelling turns it into its final form at the end of a word.
    func shown(_ letter: Int, _ slot: Int) -> Character {
        let char = CipherCode.alphabet[letter]
        guard slots.contains(where: { $0.upperBound == slot + 1 }),
              let final = CipherCode.medial.firstIndex(of: char) else { return char }
        return CipherCode.final[final]
    }

    /// The slot that opens the second half, or nil when a half would be too short to recognize.
    var middle: Int? {
        slots.dropFirst().map(\.lowerBound).filter { min($0, letters.count - $0) >= 5 }
            .min { abs(2 * $0 - letters.count) < abs(2 * $1 - letters.count) }
    }

    /// Every message is a saying from Pirkei Avot. Check the wording and the mishna before adding one.
    static let wheel = [
        CipherSaying("עשה לך רב וקנה לך חבר", "אבות א׳, ו׳"),
        CipherSaying("אם אין אני לי מי לי", "אבות א׳, י״ד"),
        CipherSaying("איזהו עשיר השמח בחלקו", "אבות ד׳, א׳"),
        CipherSaying("אמור מעט ועשה הרבה", "אבות א׳, ט״ו"),
        CipherSaying("עשה תורתך קבע", "אבות א׳, ט״ו"),
        CipherSaying("יהי ביתך פתוח לרווחה", "אבות א׳, ה׳"),
        CipherSaying("מרבה תורה מרבה חיים", "אבות ב׳, ז׳"),
        CipherSaying("הרחק משכן רע", "אבות א׳, ז׳"),
        CipherSaying("היום קצר והמלאכה מרובה", "אבות ב׳, ט״ו"),
        CipherSaying("מצוה גוררת מצוה", "אבות ד׳, ב׳"),
        CipherSaying("אל תסתכל בקנקן", "אבות ד׳, כ׳"),
        CipherSaying("לא עליך המלאכה לגמור", "אבות ב׳, ט״ז"),
    ]

    static let code = [
        CipherSaying("איזהו חכם הלומד מכל אדם", "אבות ד׳, א׳"),
        CipherSaying("איזהו גבור הכובש את יצרו", "אבות ד׳, א׳"),
        CipherSaying("איזהו מכובד המכבד את הבריות", "אבות ד׳, א׳"),
        CipherSaying("על שלשה דברים העולם עומד", "אבות א׳, ב׳"),
        CipherSaying("ולא המדרש הוא העיקר אלא המעשה", "אבות א׳, י״ז"),
        CipherSaying("והוי מקבל את כל האדם בסבר פנים יפות", "אבות א׳, ט״ו"),
        CipherSaying("והוי דן את כל האדם לכף זכות", "אבות א׳, ו׳"),
        CipherSaying("ובמקום שאין אנשים השתדל להיות איש", "אבות ב׳, ה׳"),
        CipherSaying("אם אין תורה אין דרך ארץ", "אבות ג׳, י״ז"),
        CipherSaying("יהי כבוד חברך חביב עליך כשלך", "אבות ב׳, י׳"),
        CipherSaying("אל תהי בז לכל אדם", "אבות ד׳, ג׳"),
    ]
}

/// Letter n is written with the animal n + key. Turning the inner ring by the same key puts every letter
/// back under its animal. The two halves of a message may use different keys.
struct WheelPuzzle {
    let saying: CipherSaying
    let keys: [Int]
    let parts: [Range<Int>]
    private(set) var opened = 0
    private(set) var turn = 0

    init(saying: CipherSaying, keys: [Int]) {
        self.saying = saying
        self.keys = keys
        let count = saying.letters.count
        if keys.count == 2, let cut = saying.middle { parts = [0..<cut, cut..<count] } else { parts = [0..<count] }
    }

    var done: Bool { opened == parts.count }

    func part(of slot: Int) -> Int { parts.firstIndex { $0.contains(slot) }! }
    func animal(_ slot: Int) -> Int { CipherCode.mod(saying.letters[slot] + keys[part(of: slot)]) }

    /// What the wheel reads now, or nil for a part that is still sealed.
    func letter(_ slot: Int) -> Int? {
        let part = part(of: slot)
        if part < opened { return saying.letters[slot] }
        return part == opened ? CipherCode.mod(animal(slot) - turn) : nil
    }

    mutating func rotate(_ steps: Int) {
        if !done { turn = CipherCode.mod(turn + steps) }
    }

    /// Returns false for a message that is still gibberish and true once the last part is open.
    mutating func open() -> Bool? {
        guard !done else { return nil }
        guard turn == keys[opened] else { return false }
        opened += 1
        return done ? true : nil
    }

    static func deal() -> [WheelPuzzle] {
        let sayings = CipherSaying.wheel.shuffled()
        // The key changes halfway through the last two letters.
        let split = Array(sayings.filter { $0.middle != nil }.prefix(2))
        return sayings.filter { !split.contains($0) }.prefix(2).map { WheelPuzzle(saying: $0, keys: [Int.random(in: 1..<22)]) }
            + split.map { saying in
                let first = Int.random(in: 1..<22)
                return WheelPuzzle(saying: saying, keys: [first, CipherCode.mod(first + Int.random(in: 3..<20))])
            }
    }
}

/// Every letter has a random animal. `animals` maps a letter's index to its animal, and `given` letters start solved.
struct CodePuzzle {
    let saying: CipherSaying
    let animals: [Int]
    let given: Set<Int>
    /// The distinct letters in reading order.
    let order: [Int]
    /// What the player reads for each letter of the message.
    private(set) var guesses: [Int: Int]
    private(set) var selected: Int
    private(set) var done = false

    init(saying: CipherSaying, animals: [Int], given count: Int) {
        self.saying = saying
        self.animals = animals
        var order = [Int]()
        for letter in saying.letters where !order.contains(letter) { order.append(letter) }
        let given = Set(order.shuffled().prefix(count))
        self.order = order
        self.given = given
        guesses = Dictionary(uniqueKeysWithValues: given.map { ($0, $0) })
        selected = order.first { !given.contains($0) }!
    }

    mutating func select(_ slot: Int) {
        let letter = saying.letters[slot]
        if !done && !given.contains(letter) { selected = letter }
    }

    /// Writes a letter under every copy of the selected animal. A wrong guess stays until the player changes it.
    /// Returns nil until the message is full, and then whether it is right.
    mutating func guess(_ letter: Int) -> Bool? {
        guard !done, !given.contains(letter) else { return nil }
        if guesses[selected] == letter {
            guesses[selected] = nil
            return nil
        }
        guesses = guesses.filter { $0.value != letter }
        guesses[selected] = letter
        if guesses.count == order.count {
            done = guesses.allSatisfy { $0.key == $0.value }
            return done
        }
        let from = order.firstIndex(of: selected)!
        selected = (order[from...] + order[..<from]).first { guesses[$0] == nil }!
        return nil
    }

    static func deal() -> [CodePuzzle] {
        zip(CipherSaying.code.shuffled(), [4, 3, 3, 2]).map { saying, given in
            CodePuzzle(saying: saying, animals: Array(0..<22).shuffled(), given: given)
        }
    }
}

/// BIG turns a cipher wheel until gibberish becomes Hebrew. TEEN breaks a scrambled code by deduction.
struct CipherGame: View {
    @ObservedObject var s: GameSession
    @State private var wheels = [WheelPuzzle]()
    @State private var codes = [CodePuzzle]()

    var body: some View {
        ZStack {
            if wheels.indices.contains(s.stage) {
                WheelBoard(s: s, puzzle: wheels[s.stage], total: wheels.count).id(s.stage)
            } else if codes.indices.contains(s.stage) {
                CodeBoard(s: s, puzzle: codes[s.stage], total: codes.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            guard wheels.isEmpty, codes.isEmpty else { return }
            let key = "CIPHER:\(s.level.rawValue)"
            if s.level == .teen {
                codes = DealHistory.dealFresh(key: key, signature: { $0[0].saying.text }) { CodePuzzle.deal() }
            } else {
                wheels = DealHistory.dealFresh(key: key, signature: { $0[0].saying.text }) { WheelPuzzle.deal() }
            }
        }
    }
}

private let cipherQuestion = "מה כתוב במכתב הסודי?"
private let parchment = Color(hex: "FBEFD0")
private let parchmentEdge = Color(hex: "D9B777")
private let gold = Color(hex: "FFC94A")

private struct WheelBoard: View {
    @ObservedObject var s: GameSession
    @State var puzzle: WheelPuzzle
    let total: Int
    /// The ring's angle. It follows the finger and settles on a whole step when it is released.
    @State private var ring = 0.0
    @State private var last: Double?
    @State private var shake = 0.0

    private let step = 360.0 / 22

    var body: some View {
        let done = s.solved || puzzle.done
        GeometryReader { geo in
            ScrollView {
                VStack(spacing: 8) {
                    SecretLetter(saying: puzzle.saying, done: done, width: geo.size.width, maxCell: 54, animal: puzzle.animal,
                                 letter: { done ? puzzle.saying.letters[$0] : puzzle.letter($0) },
                                 style: { slot in
                                     let part = puzzle.part(of: slot)
                                     if done || part < puzzle.opened { return .open }
                                     if part > puzzle.opened { return .sealed }
                                     return s.hint && slot == puzzle.parts[puzzle.opened].lowerBound ? .marked : .plain
                                 })
                    wheel(side: min(geo.size.width, max(280, geo.size.height * 0.62), 520), done: done)
                }
                .frame(maxWidth: .infinity, minHeight: geo.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .onAppear {
            s.begin(total: total, question: cipherQuestion,
                    source: "סובבו את הגלגל עד שהחיות מדברות עברית, ואז לחצו על החותם", hint: true)
        }
    }

    private func turn(_ steps: Int) {
        puzzle.rotate(steps)
        withAnimation(.easeOut(duration: 0.16)) { ring += Double(steps) * step }
    }

    private func open() {
        switch puzzle.open() {
        case true?: s.answer(true)
        case false?:
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false)
        case nil: s.dismissHint()
        }
    }

    private func wheel(side: CGFloat, done: Bool) -> some View {
        let radius = side / 2
        let slot = puzzle.parts[min(puzzle.opened, puzzle.parts.count - 1)].lowerBound
        return ZStack {
            plate(radius: radius)
            if s.hint && !done {
                // Bringing these two together solves this part.
                Circle().fill(gold).frame(width: radius * 0.26)
                    .offset(place(Double(puzzle.animal(slot)) * step, radius * 0.84))
                CipherRing(angle: ring, shake: shake) { turned in
                    Circle().fill(gold).frame(width: radius * 0.2)
                        .offset(place(Double(puzzle.saying.letters[slot]) * step + turned, radius * 0.6))
                }
            }
            ForEach(0..<22, id: \.self) { i in
                CipherCode.image(i).resizable().scaledToFit().frame(width: radius * 0.21, height: radius * 0.21)
                    .offset(place(Double(i) * step, radius * 0.84))
            }
            CipherRing(angle: ring, shake: shake) { turned in
                ZStack {
                    ForEach(0..<22, id: \.self) { i in
                        Rectangle().fill(parchmentEdge).frame(width: 1, height: radius * 0.22)
                            .offset(y: -radius * 0.59).rotationEffect(.degrees((Double(i) + 0.5) * step + turned))
                        Text(String(CipherCode.alphabet[i]))
                            .font(.custom("FrankRuhlLibre-Bold", size: side * 0.058)).foregroundStyle(Color.ink)
                            .offset(place(Double(i) * step + turned, radius * 0.6))
                    }
                }
            }
            Color.clear.contentShape(Circle())
                .teaches("wheel", !done) { size in Teacher.around(CGPoint(x: size.width / 2, y: size.height / 2), size.width * 0.44, from: -70, to: 0) }
                .gesture(DragGesture(minimumDistance: 2).onChanged { value in
                    guard !done else { return }
                    let angle = atan2(value.location.y - radius, value.location.x - radius) * 180 / .pi
                    if let last {
                        ring += (Double(angle) - last + 540).truncatingRemainder(dividingBy: 360) - 180
                        puzzle.rotate(CipherCode.mod(Int((ring / step).rounded())) - puzzle.turn)
                    }
                    last = Double(angle)
                }.onEnded { _ in
                    last = nil
                    withAnimation(.easeOut(duration: 0.16)) { ring = (ring / step).rounded() * step }
                })
                .accessibilityLabel("גלגל הצופן").accessibilityIdentifier("cipher-wheel")
            Button(action: open) {
                Text(done ? "נפתח!" : "פתחו את\nהחותם")
                    .font(.custom("FrankRuhlLibre-Bold", size: side * 0.05)).foregroundStyle(.white)
                    .multilineTextAlignment(.center)
                    .frame(width: side * 0.36, height: side * 0.36)
                    .background(RadialGradient(colors: [Color(hex: "DB5A4C"), Color(hex: "B8342B")], center: .center,
                                               startRadius: 0, endRadius: side * 0.18), in: Circle())
                    .overlay(Circle().strokeBorder(Color(hex: "8E231D"), lineWidth: 4))
            }
            .buttonStyle(.plain).disabled(done).accessibilityIdentifier("cipher-seal")
            if !done {
                HStack {
                    steer("arrow.clockwise", "סיבוב עם כיוון השעון", 1, "cipher-turn-right")
                    Spacer()
                    steer("arrow.counterclockwise", "סיבוב נגד כיוון השעון", -1, "cipher-turn-left")
                }
                .frame(maxHeight: .infinity, alignment: .bottom)
            }
        }
        .frame(width: side, height: side)
        .environment(\.layoutDirection, .leftToRight)
    }

    private func plate(radius: CGFloat) -> some View {
        ZStack {
            Circle().fill(Color(hex: "9A6A3A")).padding(radius * 0.01)
            Circle().fill(parchment).padding(radius * 0.04)
            ForEach(0..<22, id: \.self) { i in
                Rectangle().fill(parchmentEdge).frame(width: 1, height: radius * 0.24)
                    .offset(y: -radius * 0.84).rotationEffect(.degrees((Double(i) + 0.5) * step))
            }
            Circle().fill(Color(hex: "9A6A3A")).frame(width: radius * 1.44)
            Circle().fill(RadialGradient(colors: [.white, Color(hex: "F3DDA8")], center: .center,
                                         startRadius: 0, endRadius: radius * 0.7)).frame(width: radius * 1.4)
        }
    }

    private func place(_ degrees: Double, _ distance: CGFloat) -> CGSize {
        let angle = (degrees - 90) * .pi / 180
        return CGSize(width: CGFloat(cos(angle)) * distance, height: CGFloat(sin(angle)) * distance)
    }

    private func steer(_ symbol: String, _ label: String, _ steps: Int, _ id: String) -> some View {
        Button { turn(steps) } label: {
            Image(systemName: symbol).font(.title2.bold()).foregroundStyle(Color.tealGame)
                .frame(width: 52, height: 52).background(Color.paper, in: Circle())
        }
        .buttonStyle(.plain).accessibilityLabel(label).accessibilityIdentifier(id)
    }
}

/// Animates the ring's angle itself, so its letters move along the circle and stay upright.
private struct CipherRing<Content: View>: View, Animatable {
    var angle, shake: Double
    @ViewBuilder let content: (Double) -> Content

    var animatableData: AnimatablePair<Double, Double> {
        get { AnimatablePair(angle, shake) }
        set {
            angle = newValue.first
            shake = newValue.second
        }
    }

    var body: some View { content(angle + sin(shake * 20) * 6 * shake) }
}

private struct CodeBoard: View {
    @ObservedObject var s: GameSession
    @State var puzzle: CodePuzzle
    let total: Int

    var body: some View {
        let done = s.solved || puzzle.done
        GeometryReader { geo in
            let wide = geo.size.width >= 600
            ScrollView {
                VStack(spacing: 12) {
                    SecretLetter(saying: puzzle.saying, done: done, width: geo.size.width, maxCell: wide ? 58 : 36,
                                 animal: { puzzle.animals[puzzle.saying.letters[$0]] },
                                 letter: { slot in
                                     let letter = puzzle.saying.letters[slot]
                                     return done ? letter : puzzle.guesses[letter]
                                 },
                                 style: { slot in
                                     let letter = puzzle.saying.letters[slot]
                                     if done || puzzle.given.contains(letter) { return .open }
                                     return letter == puzzle.selected ? .marked : .plain
                                 },
                                 onPreview: { s.reader.preview($0) }, onTap: { puzzle.select($0) })
                    if !done { keys(columns: wide ? 11 : 6) }
                }
                .frame(maxWidth: .infinity, minHeight: geo.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .onAppear {
            s.begin(total: total, question: cipherQuestion,
                    source: "כל חיה היא אות אחת. בחרו חיה, נחשו אות ותקנו עד שהמשפט מתגלה", hint: true)
        }
    }

    private func keys(columns: Int) -> some View {
        VStack(spacing: 6) {
            ForEach(Array(stride(from: 0, to: 22, by: columns)), id: \.self) { start in
                HStack(spacing: 6) {
                    ForEach(start..<min(start + columns, 22), id: \.self) { key($0) }
                }
            }
        }
        .environment(\.layoutDirection, .rightToLeft)
    }

    private func key(_ letter: Int) -> some View {
        let locked = puzzle.given.contains(letter)
        let used = puzzle.guesses.values.contains(letter)
        let fill = s.hint && letter == puzzle.selected ? gold : used ? Color(hex: "E3EFEA") : Color.white
        let shape = RoundedRectangle(cornerRadius: 12)
        return Button {
            if let result = puzzle.guess(letter) { s.answer(result) } else { s.dismissHint() }
        } label: {
            Text(String(CipherCode.alphabet[letter]))
                .font(.custom("FrankRuhlLibre-Bold", size: 22)).foregroundStyle(used ? Color.tealGame : Color.ink)
                .frame(maxWidth: 52).frame(height: 44)
                .background(fill, in: shape)
                .overlay(shape.stroke(used ? Color(hex: "A9C7BF") : Color.tealGame, lineWidth: 1.5))
        }
        .buttonStyle(AnswerStyle(preview: {
            if let name = HebrewLessons.shared.letters[String(CipherCode.alphabet[letter])]?.reading { s.reader.preview(name) }
        })).disabled(locked).opacity(locked ? 0.35 : 1)
        .accessibilityLabel("אות \(String(CipherCode.alphabet[letter]))")
        .accessibilityIdentifier("cipher-key-\(String(CipherCode.alphabet[letter]))")
    }
}

private enum SlotStyle {
    case plain, marked, open, sealed

    var fill: Color {
        switch self {
        case .plain: .white
        case .marked: Color(hex: "FFE08A")
        case .open: Color(hex: "CCF1DF")
        case .sealed: Color(hex: "EFDDB2")
        }
    }

    var edge: Color {
        switch self {
        case .plain: parchmentEdge
        case .marked: Color(hex: "D8943A")
        case .open: Color(hex: "2B7A78")
        case .sealed: Color(hex: "E3CB95")
        }
    }
}

/// The parchment: an animal over a box for each letter. A decoded message shows its source and lets the dove go.
private struct SecretLetter: View {
    let saying: CipherSaying
    let done: Bool
    let width, maxCell: CGFloat
    let animal: (Int) -> Int
    let letter: (Int) -> Int?
    let style: (Int) -> SlotStyle
    var onPreview: ((String) -> Void)?
    var onTap: ((Int) -> Void)?
    @State private var flight = 0.0

    var body: some View {
        let longest = CGFloat(saying.words.map(\.count).max()!)
        let cell = min(maxCell, (width - 28) / longest - 3)
        let shape = RoundedRectangle(cornerRadius: 20)
        VStack(spacing: 4) {
            CenteredWrap(hSpacing: cell * 0.45, vSpacing: 8) {
                ForEach(saying.slots, id: \.lowerBound) { word in
                    HStack(spacing: 3) {
                        ForEach(word, id: \.self) { slotView($0, cell: cell) }
                    }
                }
            }
            .frame(maxWidth: .infinity)
            if done {
                Text(saying.source).font(.custom("FrankRuhlLibre-Bold", size: 16)).foregroundStyle(Color(hex: "795124"))
                    .accessibilityIdentifier("cipher-source")
            }
        }
        .padding(.horizontal, 12).padding(.vertical, 10)
        .background(LinearGradient(colors: [parchment, Color(hex: "F5E0B0")], startPoint: .top, endPoint: .bottom), in: shape)
        .overlay(shape.stroke(parchmentEdge, lineWidth: 2))
        .overlay {
            if done {
                // The picture faces left, so the dove crosses from right to left.
                CipherCode.image(12).resizable().scaledToFit().frame(width: 72, height: 72)
                    .offset(x: width / 2 - 36 - flight * (width + 72), y: -flight * 70)
                    .opacity(flight < 1 ? 1 : 0)
                    .environment(\.layoutDirection, .leftToRight)
                    .allowsHitTesting(false).accessibilityHidden(true)
                    .onAppear { withAnimation(.easeInOut(duration: 1.5)) { flight = 1 } }
            }
        }
    }

    private func slotView(_ slot: Int, cell: CGFloat) -> some View {
        let look = style(slot)
        let read = letter(slot).map { String(saying.shown($0, slot)) } ?? ""
        let creature = animal(slot)
        let box = RoundedRectangle(cornerRadius: 8)
        return Button { onTap?(slot) } label: {
            VStack(spacing: 0) {
                CipherCode.image(creature).resizable().scaledToFit().frame(width: cell * 0.88, height: cell * 0.88)
                    .opacity(look == .sealed ? 0.45 : 1)
                Text(read).font(.custom("FrankRuhlLibre-Bold", size: cell * 0.52)).foregroundStyle(Color.ink)
                    .frame(width: cell, height: cell * 0.82)
                    .background(look.fill, in: box)
                    .overlay(box.stroke(look.edge, lineWidth: look == .marked ? 2.5 : 1.2))
            }
        }
        .buttonStyle(AnswerStyle(preview: onPreview.map { hear in { hear(CipherCode.animals[creature].name) } })).allowsHitTesting(onTap != nil && !done)
        .accessibilityLabel("\(CipherCode.animals[creature].name) \(read)")
        .accessibilityIdentifier("cipher-slot-\(slot)")
    }
}

/// Rows of whole items, each row in the middle.
struct CenteredWrap: Layout {
    let hSpacing: CGFloat
    let vSpacing: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        var rows: [(width: CGFloat, height: CGFloat)] = []
        var rowW: CGFloat = 0
        var rowH: CGFloat = 0
        for sub in subviews {
            let sz = sub.sizeThatFits(.unspecified)
            if rowW > 0 && rowW + hSpacing + sz.width > maxWidth {
                rows.append((rowW, rowH))
                rowW = sz.width
                rowH = sz.height
            } else {
                rowW = rowW == 0 ? sz.width : rowW + hSpacing + sz.width
                rowH = max(rowH, sz.height)
            }
        }
        if rowW > 0 { rows.append((rowW, rowH)) }
        let totalH = rows.reduce(0) { $0 + $1.height } + vSpacing * CGFloat(max(0, rows.count - 1))
        let totalW = rows.map(\.width).max() ?? 0
        return CGSize(width: min(maxWidth, totalW), height: totalH)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var rows: [[(LayoutSubview, CGSize)]] = []
        var current: [(LayoutSubview, CGSize)] = []
        var rowW: CGFloat = 0
        for sub in subviews {
            let sz = sub.sizeThatFits(.unspecified)
            if rowW > 0 && rowW + hSpacing + sz.width > bounds.width {
                rows.append(current)
                current = [(sub, sz)]
                rowW = sz.width
            } else {
                current.append((sub, sz))
                rowW = rowW == 0 ? sz.width : rowW + hSpacing + sz.width
            }
        }
        if !current.isEmpty { rows.append(current) }
        var y = bounds.minY
        for row in rows {
            let w = row.reduce(0) { $0 + $1.1.width } + hSpacing * CGFloat(max(0, row.count - 1))
            let h = row.map(\.1.height).max() ?? 0
            var x = bounds.minX + max(0, (bounds.width - w) / 2)
            for (sub, sz) in row {
                sub.place(at: CGPoint(x: x, y: y + (h - sz.height) / 2), proposal: ProposedViewSize(sz))
                x += sz.width + hSpacing
            }
            y += h + vSpacing
        }
    }
}
