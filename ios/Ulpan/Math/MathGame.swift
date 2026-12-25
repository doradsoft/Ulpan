import SwiftUI

struct MathGame: View {
    @ObservedObject var s: GameSession

    @ViewBuilder var body: some View {
        switch s.id {
        case "FRACTIONS", "NUMBERS", "COLORS", "ANGLES", "TRIANGLES": MathLines(s: s)
        case "SCALES", "BASKET", "SLICES": FractionGame(s: s)
        case "NUMBER_FIGURES", "PICTURE_EQUATIONS", "HIDDEN_DIGIT", "INEQUALITIES": NumberLogicGame(s: s)
        case "WORD_PROBLEMS", "TRAVEL", "ELECTRIC_POWER": ProblemsGame(s: s)
        case "SYMBOL_SERIES", "ARITHMETIC_SERIES": SeriesGame(s: s)
        case "ADDITION": AdditionGame(s: s)
        case "MARK_ANGLES": MarkAngles(s: s)
        case "CLOCK": ClockGame(s: s)
        case "DIGITAL_DURATION": JourneyGame(s: s)
        case "ANALOG_DURATION": DialGame(s: s)
        case "DIGITAL_CLOCK": DigitalClockGame(s: s)
        case "KITCHEN_MEASURE": KitchenGame(s: s)
        case "LENGTH_MEASURE": LengthGame(s: s)
        case "SHEKELS": MoneyGame(s: s)
        case "SMART_SHOPPING": ShoppingGame(s: s)
        case "CURRENCY": CurrencyGame(s: s)
        default: MovingShelves(s: s)
        }
    }
}

struct MathLibrary: Decodable {
    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "math", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let library = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("The bundled math.json is missing or invalid")
        }
        return library
    }()

    struct Count: Decodable, Hashable {
        let id, label, source: String
        let amount: Int
        let dates, portions: [String]
        func matches(_ day: HebrewDay) -> Bool { day.matches(dates: dates, portions: portions) }
    }
    struct Paint: Decodable, Hashable {
        let id, label, image, item: String
        let rgb: Int
        let dates, portions: [String]
        var ink: Color {
            Color(red: Double(rgb >> 16) / 255, green: Double((rgb >> 8) & 255) / 255, blue: Double(rgb & 255) / 255)
        }
        func matches(_ day: HebrewDay) -> Bool { day.matches(dates: dates, portions: portions) }
    }
    let counts: [Count]
    let colors: [Paint]
    let fractions, weights: [CakePart]

    func countingBoards(_ level: Level, today: HebrewDay? = nil) -> [[Count]] {
        let width = [2, 3, 4, 4][level.rawValue]
        var pool = counts.filter { level.rawValue >= 2 || $0.amount <= 8 }
        return (0..<[4, 2, 2, 3][level.rawValue]).map { page in
            var board: [Count] = []
            var used = Set<Int>()
            func pick(where predicate: (Count) -> Bool) -> Count? {
                let eligible = pool.filter { !used.contains($0.amount) && predicate($0) }
                guard !eligible.isEmpty else { return nil }
                let preferred = today.map { day in eligible.filter { $0.matches(day) } } ?? []
                let source = preferred.isEmpty ? eligible : preferred
                let byAmount = Dictionary(grouping: source, by: \.amount)
                guard let amount = byAmount.keys.randomElement(), let item = byAmount[amount]?.randomElement() else {
                    return nil
                }
                used.insert(amount)
                return item
            }
            if level == .teen, let big = pick(where: { $0.amount >= 10 }) { board.append(big) }
            else if level == .big && page == 0, let six = pick(where: { $0.amount >= 6 }) { board.append(six) }
            while board.count < width {
                guard let item = pick(where: { level != .teen || $0.amount < 10 }) ?? pick(where: { _ in true }) else { break }
                board.append(item)
            }
            pool.removeAll { board.contains($0) }
            return board.shuffled()
        }
    }

    func colorGroups(_ level: Level, today: HebrewDay? = nil) -> [[Paint]] {
        let width = level.rawValue + 2
        let pool = colors.prefix(width * 2).preferMatching(today) { $0.matches($1) }
        return [Array(pool.prefix(width)), Array(pool.suffix(width))]
    }
}

struct MathLesson {
    let pairs: [LinePair]
    let prompts: LinePrompts
}

private struct MathLines: View {
    @ObservedObject var s: GameSession
    @State private var lessons: [MathLesson] = []

    var body: some View {
        ZStack {
            if !lessons.isEmpty {
                LineMatchingBoard(s: s, pages: lessons.map(\.pairs), prompts: lessons.map(\.prompts))
            }
        }.onAppear {
            if lessons.isEmpty { start() }
        }
    }

    private func start() {
        lessons = DealHistory.dealFresh(key: "MATH:\(s.id):\(s.level.rawValue)", attempts: 24, signature: { next in
            let first = next[0].pairs.map(\.id).sorted().joined(separator: ",")
            let last = next.last?.pairs.map(\.id).sorted().joined(separator: ",") ?? ""
            if s.id == "NUMBERS" {
                let all = next.flatMap(\.pairs).map(\.id).sorted().joined(separator: ",")
                return "\(first)|\(all)"
            }
            return "\(first)|\(last)"
        }) {
            deal()
        }
    }

    private func deal() -> [MathLesson] {
        let library = MathLibrary.shared
        switch s.id {
        case "NUMBERS":
            return library.countingBoards(s.level, today: s.today).map { board in
                let pairs = board.map { item in
                    let image = LineFace(item.label, labelled: true) {
                        VStack(spacing: 1) {
                            CountPicture(item: item)
                            LineReading(reader: s.reader, text: item.label, size: 17, lines: 2)
                        }
                    }
                    let number = LineFace(spokenNumber(item.amount)) {
                        if s.level == .baby {
                            CountableNumber(value: item.amount, color: .tealGame).padding(.trailing, 8)
                        } else {
                            Text("\(item.amount)").font(.system(size: 48, weight: .heavy, design: .rounded))
                                .foregroundStyle(Color.tealGame).minimumScaleFactor(0.4)
                        }
                    }
                    return LinePair(id: item.id, first: image, second: number)
                }
                let prompt = LinePrompts("חברו כל איור למספר המתאים", chooseFirst: "בחרו את האיור המתאים",
                                         chooseSecond: "כמה יש?", tip: board.map(\.source).joined(separator: " · "))
                return MathLesson(pairs: pairs, prompts: prompt)
            }
        case "COLORS":
            return library.colorGroups(s.level, today: s.today).flatMap { group in
                [s.level != .big, s.level == .big].map { pictures in
                    let pairs = group.map { paint in
                        let angle = Double.random(in: 0..<360)
                        let flip = Bool.random()
                        return LinePair(id: paint.id,
                                        first: pictures ? LineFace(paint.item, image: paint.image) : LineFace(paint.label),
                                        second: LineFace(paint.label) { PaintSplash(ink: paint.ink, rotation: angle, flipX: flip) })
                    }
                    let prompt = LinePrompts(pictures ? "חברו כל חפץ לצבע שלו" : "חברו כל שם לצבע המתאים",
                                             chooseFirst: pictures ? "בחרו את החפץ" : "בחרו את שם הצבע",
                                             chooseSecond: "מצאו את הצבע",
                                             tip: pictures ? "הסתכלו על הצבע העיקרי בכל איור" : "אפשר לגעת במילה ולשמוע אותה")
                    return MathLesson(pairs: pairs, prompts: prompt)
                }
            }
        case "FRACTIONS": return library.cakeBoards(s.level)
        default: return GeometryLesson.deal(triangles: s.id == "TRIANGLES", level: s.level)
        }
    }
}

struct PaintSplash: View {
    let ink: Color
    var rotation: Double = 0
    var flipX: Bool = false
    var body: some View {
        Canvas { context, size in
            let r = min(size.width, size.height) * 0.39
            let c = CGPoint(x: size.width / 2, y: size.height / 2)
            var path = Path()
            for i in 0...100 {
                let angle = CGFloat(i) * .pi / 50
                let d = r * (1 + 0.13 * cos(6 * angle) + 0.09 * sin(9 * angle))
                let p = CGPoint(x: c.x + cos(angle) * d, y: c.y + sin(angle) * d)
                if i == 0 { path.move(to: p) } else { path.addLine(to: p) }
            }
            context.fill(path, with: .color(ink))
            context.stroke(path, with: .color(.black.opacity(0.4)), lineWidth: 2)
            context.fill(Path(ellipseIn: CGRect(x: c.x - r / 2, y: c.y - r / 2, width: r * 0.32,
                                               height: r * 0.2)), with: .color(.white.opacity(0.55)))
        }
        .scaleEffect(x: flipX ? -1 : 1, y: 1)
        .rotationEffect(.degrees(rotation))
    }
}

func mathNumber(_ number: Int) -> String {
    let digits = ["אפס", "אחת", "שתיים", "שלוש", "ארבע", "חמש", "שש", "שבע", "שמונה", "תשע"]
    let tens = ["", "עשר", "עשרים", "שלושים", "ארבעים", "חמישים", "שישים", "שבעים", "שמונים", "תשעים"]
    if number < 10 { return digits[number] }
    let ones = number % 10
    if number < 20 && ones > 0 { return (ones == 2 ? "שתים" : digits[ones]) + " עשרה" }
    if number < 100 { return tens[number / 10] + (ones == 0 ? "" : " ו" + digits[ones]) }
    let h = number / 100
    let name = h == 1 ? "מאה" : h == 2 ? "מאתיים" : digits[h] + " מאות"
    let rest = number % 100
    return rest == 0 ? name : name + (rest < 20 || ones == 0 ? " ו" : " ") + mathNumber(rest)
}

struct AdditionExercise {
    let left, right: Int
    let choices: [Int]
    let paletteIndex: Int
    var sum: Int { left + right }

    static func deal(_ level: Level, items: Bool) -> [Self] {
        let totals = [2...5, 4...10, items ? 11...18 : 20...99, items ? 19...30 : 200...999][level.rawValue]
        let operands = [1...4, 1...7, items ? 1...10 : 10...89, items ? 4...15 : 100...899][level.rawValue]
        let pairs: [(Int, Int)]
        if level == .baby {
            pairs = [(1,1), (1,2), (1,3), (2,2), (1,4), (2,3)].shuffled().prefix(5).map {
                Bool.random() ? $0 : ($0.1, $0.0)
            }
        } else {
            pairs = totals.shuffled().prefix(5).map { total in
                let low = max(operands.lowerBound, total - operands.upperBound)
                let high = min(operands.upperBound, total - operands.lowerBound)
                let a = Int.random(in: low...high)
                return (a, total - a)
            }
        }
        let palettes = (0..<4).shuffled()
        return pairs.enumerated().map { index, pair in
            let (a, b) = pair
            let offsets = totals.upperBound <= 30 ? [1, 2, 3] : [1, 2, 9, 10, 11, 20, 30, 100]
            var seen = Set([a + b])
            let options = offsets.flatMap { [a + b - $0, a + b + $0] }
                .filter { (1...totals.upperBound).contains($0) && seen.insert($0).inserted }.shuffled()
            let choices = [a + b] + Array(options.prefix(min(3, level.rawValue + 1)))
            return Self(left: a, right: b, choices: choices.shuffled(), paletteIndex: palettes[index % palettes.count])
        }
    }
}

private struct AdditionGame: View {
    static let palettes: [(left: Color, right: Color)] = [
        (Color(hex: "FFEDC1"), Color(hex: "DFEBFF")),
        (Color(hex: "E4F4E7"), Color(hex: "FFE6D6")),
        (Color(hex: "EEE8FF"), Color(hex: "FFF1C9")),
        (Color(hex: "E0F4F4"), Color(hex: "FFE5EE")),
    ]
    @ObservedObject var s: GameSession
    @SceneStorage("math.addition.items") private var items = true
    @State private var exercises: [AdditionExercise] = []
    @State private var objects: [(source: String, object: CountableObject)] = []
    @State private var shown: Set<Int> = []

    var body: some View {
        VStack(spacing: 8) {
            Picker("חיבור", selection: $items) {
                Text("פריטים").tag(true)
                Text("מספרים").tag(false)
            }.pickerStyle(.segmented)
            if exercises.indices.contains(s.stage) {
                let e = exercises[s.stage]
                HStack(spacing: 5) {
                    operand(e.left, 0, paletteIndex: e.paletteIndex)
                    Text("+").font(.largeTitle.bold())
                    operand(e.right, 1, paletteIndex: e.paletteIndex)
                }.environment(\.layoutDirection, .leftToRight)
                HStack {
                    ForEach(e.choices.indices, id: \.self) { i in
                        let n = e.choices[i]
                        let selected = s.solved && n == e.sum
                        if s.level == .baby {
                            Button { check(i) } label: {
                                CountableNumber(value: n, color: selected ? .white : .ink)
                                    .padding(4).frame(height: 54)
                                    .background(selected ? Color.tealGame : .white, in: RoundedRectangle(cornerRadius: 14))
                                    .overlay(RoundedRectangle(cornerRadius: 14)
                                        .stroke(selected ? Color.ink : Color(hex: "DFCEB3")))
                            }
                            .buttonStyle(AnswerStyle { s.reader.preview(String(n)) })
                            .accessibilityLabel(mathNumber(n))
                        } else {
                            Tile("\(n)", selected: selected, preview: { s.reader.preview(String(n)) }) { check(i) }
                        }
                    }
                }
            }
        }
        .onAppear { if exercises.isEmpty { reset() } }
        .onChange(of: items) { _, _ in reset() }
        .onChange(of: s.stage) { _, _ in start() }
    }

    private func dealObjects(_ topics: [StudyTopic], count: Int) -> [(source: String, object: CountableObject)] {
        var queues = topics.map { topic in topic.items.shuffled().map { (topic.source, $0) } }
        var picked: [(source: String, object: CountableObject)] = []
        var seenSymbols = Set<String>()
        while picked.count < count && queues.contains(where: { !$0.isEmpty }) {
            for i in queues.indices {
                while !queues[i].isEmpty {
                    let candidate = queues[i].removeFirst()
                    if seenSymbols.insert(candidate.1.symbol).inserted {
                        picked.append(candidate)
                        break
                    }
                }
                if picked.count == count { break }
            }
        }
        while picked.count < count, let topic = topics.first {
            picked.append((topic.source, topic.items[picked.count % topic.items.count]))
        }
        return picked
    }

    private func reset() {
        let topics = studyTopics(s.today)
        let deal: ([AdditionExercise], [(source: String, object: CountableObject)]) = DealHistory.dealFresh(
            key: "ADDITION:\(s.level.rawValue):\(items)",
            signature: { "\($0.0[0].left)+\($0.0[0].right)/\($0.1.first?.object.symbol ?? "")" }
        ) {
            let ex = AdditionExercise.deal(s.level, items: items)
            let obs = items ? dealObjects(topics, count: ex.count) : []
            return (ex, obs)
        }
        exercises = deal.0
        objects = deal.1
        if s.stage == 0 { start() } else { s.stage = 0 }
    }

    private func start() {
        shown = []
        let tip: String
        if items && objects.indices.contains(s.stage) {
            let entry = objects[s.stage]
            tip = "\(entry.object.item) · \(entry.source)\nלחצו על קבוצה כדי לגלות כמה יש בה"
        } else {
            tip = "לחצו על מספר כדי לשמוע אותו"
        }
        s.begin(total: exercises.count, question: items ? "כמה יש ביחד?" : "מה הסכום?", source: tip)
        s.onNumber = { check($0) }
    }

    private func check(_ i: Int) {
        let e = exercises[s.stage]
        guard !s.solved, e.choices.indices.contains(i) else { return }
        s.answer(e.choices[i] == e.sum)
    }

    private func operand(_ n: Int, _ index: Int, paletteIndex: Int) -> some View {
        let palette = Self.palettes[paletteIndex % Self.palettes.count]
        let fill = index == 0 ? palette.left : palette.right
        return Button {
            if shown.contains(index) { shown.remove(index) } else { shown.insert(index) }
            s.say(mathNumber(n))
        } label: {
            GeometryReader { g in
                let columns = min(n, Int(ceil(sqrt(Double(n) * 1.35))), 5)
                let rows = (n + columns - 1) / columns
                let cell = min(g.size.width / CGFloat(columns), (g.size.height - 34) / CGFloat(rows), 70)
                VStack(spacing: 0) {
                    if items && objects.indices.contains(s.stage) {
                        let symbol = objects[s.stage].object.symbol
                        ForEach(0..<rows, id: \.self) { row in
                            HStack(spacing: 0) {
                                ForEach(0..<min(columns, n - row * columns), id: \.self) { _ in
                                    Text(symbol).font(.system(size: max(8, cell * 0.76)))
                                        .frame(width: max(8, cell), height: max(8, cell))
                                }
                            }
                        }
                    }
                    if !items || shown.contains(index) || s.solved {
                        Text("\(n)").font(.system(size: items ? 24 : 56, weight: .heavy))
                            .foregroundStyle(Color.ink).lineLimit(1).minimumScaleFactor(0.45)
                    }
                }.frame(width: g.size.width, height: g.size.height)
            }.background(fill, in: RoundedRectangle(cornerRadius: 18))
        }.buttonStyle(.plain).accessibilityLabel(mathNumber(n))
    }
}
