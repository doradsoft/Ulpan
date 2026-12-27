import SwiftUI

struct CakePart: Decodable, Hashable {
    let n, d: Int
    let label: String
    var key: String { "\(n)-\(d)" }
    func difference(_ other: Self) -> Int { n * other.d - d * other.n }
}

extension MathLibrary {
    func parts(_ level: Level) -> [CakePart] {
        Array(fractions[[0..<0, 0..<4, 4..<10, 10..<18][level.rawValue]])
    }

    private func levelFractionPool(_ level: Level) -> [CakePart] {
        let range: ClosedRange<Int> = level == .little ? 2...4 : level == .big ? 3...6 : 4...10
        let all = (fractions + weights).filter { range.contains($0.d) }.shuffled()
        var byValue = Set<Int>()
        return all.filter { byValue.insert($0.n * (2520 / $0.d)).inserted }
    }

    @MainActor
    func cakeBoards(_ level: Level) -> [MathLesson] {
        let count = [0, 4, 6, 8][level.rawValue]
        let deck = Array(levelFractionPool(level).prefix(count))
        let tips = ["לוּשִׁי וַעֲשִׂי עֻגוֹת · בראשית י״ח, ו׳",
                    "זֶה נוֹטֵל שְׁלֹשָׁה חֲלָקִים, וְזֶה נוֹטֵל רְבִיעַ · משנה בבא מציעא א׳, א׳"]
        return tips.enumerated().map { i, tip in
            let batch = deck.dropFirst(i * deck.count / 2).prefix(deck.count / 2)
            let pairs = batch.map { part in
                let start = Double(Int.random(in: 0..<12) * 30 - 90)
                let flavor = Int.random(in: 0..<4)
                let scatter = level.rawValue >= 2 && part.n >= 2 && part.d - part.n >= 2 && Int.random(in: 0..<3) == 0
                let slots = scatter ? Set((0..<part.d).shuffled().prefix(part.n)) : Set(0..<part.n)
                return LinePair(id: part.key,
                                first: LineFace(part.label) { Cake(d: part.d, filled: slots, startAngle: start, flavor: flavor) },
                                second: LineFace(part.label, labelled: true) { FractionText(part: part) })
            }
            let prompts = LinePrompts("חברו בקו כל עוגה לשבר המתאים", chooseFirst: "בחרו את העוגה המתאימה",
                                      chooseSecond: "איזה חלק מהעוגה נשאר?", tip: tip,
                                      solved: "יפה מאוד! מצאתם את השבר המתאים לכל עוגה",
                                      complete: "יישר כוח! התאמתם את כל השברים", next: "לעוגות הבאות")
            return MathLesson(pairs: pairs, prompts: prompts)
        }
    }

    func comparisons(_ level: Level) -> [(CakePart, CakePart)] {
        let limit = [0, 4, 6, 10][level.rawValue]
        let deck = (fractions + weights).filter { $0.d <= limit }
        func value(_ part: CakePart) -> Int { part.n * (2520 / part.d) }
        let equalGroups = Dictionary(grouping: deck, by: value).values
            .filter { $0.count > 1 }.shuffled()
        let equalCount = level == .little ? 1 : (Bool.random() ? 1 : 2)
        var used = Set<CakePart>()
        var result: [(CakePart, CakePart)] = []
        for group in equalGroups.prefix(equalCount) {
            let sorted = group.sorted { $0.d < $1.d }
            let simple = sorted[0]
            let expanded = sorted.dropFirst().randomElement()!
            used.formUnion([simple, expanded])
            result.append(Bool.random() ? (expanded, simple) : (simple, expanded))
        }
        var pairs: [(CakePart, CakePart)] = []
        for a in deck {
            for b in deck where a.difference(b) > 0 {
                if level == .teen && (a.d == b.d || 6 * a.difference(b) > a.d * b.d) { continue }
                pairs.append((a, b))
            }
        }
        var seen = Set<Int>()
        var choices = pairs.shuffled().filter { seen.insert(value($0.0) * 2520 + value($0.1)).inserted }
        let remaining = 5 - result.count
        let leftWins = level == .little ? 2 : Int.random(in: 1...(remaining - 1))
        for i in 0..<remaining {
            func cost(_ k: Int) -> Int {
                (used.contains(choices[k].0) ? 1 : 0) + (used.contains(choices[k].1) ? 1 : 0)
            }
            let index = choices.indices.min { cost($0) < cost($1) }!
            let (a, b) = choices.remove(at: index)
            used.formUnion([a, b])
            result.append(i < leftWins ? (a, b) : (b, a))
        }
        return result.shuffled()
    }

    func gifts(_ level: Level) -> [(Int, CakePart)] {
        let vocabulary = Dictionary((fractions + weights).map { ($0.key, $0) }, uniquingKeysWith: { first, _ in first })
        let (totals, allowed): (ClosedRange<Int>, [String]) = switch level {
        case .little: (3...8, ["1-2", "1-3", "1-4", "3-4"])
        case .big: (6...12, ["1-3", "2-3", "1-4", "3-4", "1-5", "2-5", "4-5", "1-6", "5-6"])
        default: (10...16, ["2-3", "3-4", "2-5", "3-5", "4-5", "5-6", "3-7", "5-7", "3-8", "5-8", "7-8"])
        }
        var candidates: [(Int, CakePart)] = []
        for total in totals {
            for key in allowed {
                if let part = vocabulary[key], total.isMultiple(of: part.d) {
                    candidates.append((total, part))
                }
            }
        }
        candidates.shuffle()
        var chosen: [(Int, CakePart)] = []
        let maxSameFraction = level == .little ? 2 : 1
        for pair in candidates {
            if chosen.count == 5 { break }
            if chosen.filter({ $0.1.key == pair.1.key }).count >= maxSameFraction { continue }
            if level != .little && chosen.filter({ $0.0 == pair.0 }).count >= 2 { continue }
            chosen.append(pair)
        }
        for pair in candidates {
            if chosen.count == 5 { break }
            if !chosen.contains(where: { $0.0 == pair.0 && $0.1 == pair.1 }) { chosen.append(pair) }
        }
        return chosen.shuffled()
    }

    func sliceParts(_ level: Level) -> [CakePart] {
        if level == .little {
            return Array((parts(level) + [weights[0]]).shuffled().prefix(5))
        }
        return Array(levelFractionPool(level).prefix(5))
    }
}

private struct FractionText: View {
    let part: CakePart
    var body: some View {
        VStack(spacing: 1) {
            Text("\(part.n)")
            Rectangle().frame(width: 31, height: 2)
            Text("\(part.d)")
        }.font(.perek(.title2, .bold)).foregroundStyle(Color.ink)
            .lineLimit(1).minimumScaleFactor(0.5).accessibilityLabel(part.label)
    }
}

private struct Cake: View {
    static let flavors: [(fill: Color, berry: Color)] = [
        (Color(hex: "8B5A2B"), Color(hex: "D93829")),
        (Color(hex: "E2B778"), Color(hex: "B82850")),
        (Color(hex: "E5C95B"), Color(hex: "3D64A8")),
        (Color(hex: "7EA868"), Color(hex: "C94A2A")),
    ]
    let d: Int
    let filled: Set<Int>
    var preview: Int?
    var startAngle: Double = -90
    var flavor: Int = 0

    static func slot(_ p: CGPoint, size: CGSize, d: Int, startAngle: Double = -90) -> Int? {
        let x = p.x - size.width / 2, y = p.y - size.height / 2
        guard hypot(x, y) < min(size.width, size.height) / 2 else { return nil }
        let raw = atan2(y, x) - CGFloat(startAngle * .pi / 180)
        let angle = (raw.truncatingRemainder(dividingBy: 2 * .pi) + 2 * .pi).truncatingRemainder(dividingBy: 2 * .pi)
        return Int(angle / (2 * .pi) * CGFloat(d)) % d
    }

    var body: some View {
        let palette = Self.flavors[abs(flavor) % Self.flavors.count]
        Canvas { ctx, size in
            let r = min(size.width, size.height) * 0.47
            let c = CGPoint(x: size.width / 2, y: size.height / 2)
            let angle = 360.0 / Double(d)
            for i in 0..<d {
                var path = Path()
                let a = startAngle + Double(i) * angle
                path.move(to: c)
                path.addArc(center: c, radius: r, startAngle: .degrees(a), endAngle: .degrees(a + angle), clockwise: false)
                path.closeSubpath()
                let base = preview == i ? Color.mint.opacity(0.35) : palette.fill.opacity(0.10)
                ctx.fill(path, with: .color(filled.contains(i) ? palette.fill : base))
                ctx.stroke(path, with: .color(filled.contains(i) ? .white : palette.fill.opacity(0.55)),
                           style: StrokeStyle(lineWidth: 1.5, dash: filled.contains(i) ? [] : [4, 3]))
                if filled.contains(i) {
                    let theta = CGFloat((a + angle / 2) * .pi / 180)
                    let cherry = CGPoint(x: c.x + cos(theta) * r * 0.68, y: c.y + sin(theta) * r * 0.68)
                    let dot = CGRect(x: cherry.x - r * 0.11, y: cherry.y - r * 0.11, width: r * 0.22, height: r * 0.22)
                    ctx.fill(Path(ellipseIn: dot), with: .color(.white))
                    ctx.fill(Path(ellipseIn: dot.insetBy(dx: r * 0.035, dy: r * 0.035)), with: .color(palette.berry))
                }
            }
        }
    }
}

struct FractionGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds: [Exercise] = []
    @State private var chosen: [Int] = []
    @State private var preview: Int?
    @State private var drag: CGPoint?

    private enum Exercise {
        case scale(CakePart, CakePart, Int)
        case basket(Int, CakePart, Int)
        case slices(CakePart, Double, Int)
        var signature: String {
            switch self {
            case let .scale(a, b, _): "\(a.key)=\(b.key)"
            case let .basket(n, p, _): "\(n):\(p.key)"
            case let .slices(p, _, _): p.key
            }
        }
    }

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                switch rounds[s.stage] {
                case let .scale(a, b, flavor): scale(a, b, flavor: flavor)
                case let .basket(n, part, seed): basket(n, part, artSeed: seed)
                case let .slices(part, startAngle, flavor): slices(part, startAngle: startAngle, flavor: flavor)
                }
            }
        }.onAppear {
            if !rounds.isEmpty { return }
            let library = MathLibrary.shared
            rounds = DealHistory.dealFresh(key: "FRAC:\(s.id):\(s.level.rawValue)", signature: { $0.first?.signature ?? "" }) {
                switch s.id {
                case "SCALES":
                    return library.comparisons(s.level).map { .scale($0.0, $0.1, Int.random(in: 0..<4)) }
                case "BASKET":
                    return library.gifts(s.level).map { .basket($0.0, $0.1, Int.random(in: 0..<10000)) }
                default:
                    return library.sliceParts(s.level).map {
                        .slices($0, Double(Int.random(in: 0..<12) * 30 - 90), Int.random(in: 0..<4))
                    }
                }
            }
            start()
        }.onChange(of: s.stage) { _, _ in start() }
    }

    private func start() {
        chosen = []
        drag = nil
        preview = nil
        switch rounds[s.stage] {
        case let .scale(a, b, _):
            s.begin(total: 5, question: "איזה שבר גדול יותר?", source: "מֹאזְנֵי צֶדֶק אַבְנֵי צֶדֶק · ויקרא י״ט, ל״ו")
            s.onNumber = { if (0...2).contains($0) { chooseSide($0, a, b) } }
        case let .basket(total, part, _):
            s.begin(total: 5, question: "בחרו \(part.label) מהרימונים", source: "אֶרֶץ חִטָּה וּשְׂעֹרָה וְגֶפֶן וּתְאֵנָה וְרִמּוֹן · דברים ח׳, ח׳")
            s.onEnter = { confirm(part, total: total) }
        case let .slices(part, _, _):
            s.begin(total: 5, question: "הרכיבו \(part.label) מהעוגה", source: "לוּשִׁי וַעֲשִׂי עֻגוֹת · בראשית י״ח, ו׳")
            s.onEnter = { confirm(part, total: part.d) }
        }
    }

    private func chooseSide(_ i: Int, _ a: CakePart, _ b: CakePart) {
        if !s.solved { s.answer(i == 1 - a.difference(b).signum()) }
    }

    private func scale(_ a: CakePart, _ b: CakePart, flavor: Int) -> some View {
        let direction = s.solved ? CGFloat(a.difference(b).signum()) : 0
        return VStack(spacing: 8) {
            GeometryReader { geo in
                let h = geo.size.height, w = geo.size.width
                let shift = direction * min(h * 0.11, 34)
                ZStack {
                    Path { p in
                        p.move(to: CGPoint(x: w * 0.18, y: h * 0.82 + shift))
                        p.addLine(to: CGPoint(x: w * 0.82, y: h * 0.82 - shift))
                    }.stroke(Color.brown, lineWidth: 6)
                    Image(systemName: "triangle.fill").font(.title).foregroundStyle(Color.tealGame)
                        .position(x: w / 2, y: h * 0.88)
                    HStack(spacing: w * 0.28) {
                        pan(a, flavor: flavor).offset(y: shift)
                        pan(b, flavor: (flavor + 1) % Cake.flavors.count).offset(y: -shift)
                    }.frame(width: w, height: h * 0.64).position(x: w / 2, y: h * 0.5)
                }.animation(.spring, value: s.solved)
            }
            HStack {
                ForEach(0..<3, id: \.self) { i in
                    let title = ["השמאלי", "שווים", "הימני"][i]
                    Tile(title, selected: s.solved && i == 1 - Int(direction), preview: { s.reader.preview(title) }) {
                        chooseSide(i, a, b)
                    }
                }
            }
        }.environment(\.layoutDirection, .leftToRight)
    }

    private func pan(_ part: CakePart, flavor: Int) -> some View {
        Button { s.say(part.label) } label: {
            VStack(spacing: 3) {
                FractionText(part: part)
                Cake(d: part.d, filled: Set(0..<part.n), flavor: flavor)
                Capsule().fill(Color.orange).frame(height: 7)
            }
        }.buttonStyle(.plain)
    }

    private func toggle(_ i: Int) {
        guard !s.solved else { return }
        if let j = chosen.firstIndex(of: i) { chosen.remove(at: j) } else { chosen.append(i) }
    }

    private func confirm(_ part: CakePart, total: Int) {
        guard !chosen.isEmpty && !s.solved else { return }
        s.answer(chosen.count * part.d == part.n * total)
    }

    private func controls(_ part: CakePart, total: Int, undo: Bool) -> some View {
        HStack {
            Button { s.say(part.label) } label: { FractionText(part: part) }
            Text("\(chosen.count) מתוך \(total)").font(.perek(.headline)).foregroundStyle(Color.ink)
            if undo {
                Button { if !chosen.isEmpty { chosen.removeLast() } } label: {
                    Image(systemName: "arrow.uturn.backward.circle.fill").font(.title)
                }.disabled(chosen.isEmpty || s.solved).accessibilityLabel("הסירו את הפרוסה האחרונה")
            }
            Tile("בדיקה") { confirm(part, total: total) }.disabled(chosen.isEmpty || s.solved)
        }
        .onRest(chosen, enabled: !s.solved && chosen.count * part.d == part.n * total) { confirm(part, total: total) }
    }

    private func basket(_ total: Int, _ part: CakePart, artSeed: Int) -> some View {
        VStack {
            GeometryReader { g in
                let cols = Int(ceil(sqrt(Double(total))))
                let rows = (total + cols - 1) / cols
                let span = min(g.size.width / CGFloat(cols), g.size.height / CGFloat(rows))
                ForEach(0..<total, id: \.self) { i in
                    let h = abs(artSeed &* 31 &+ i &* 17)
                    let tilt = Double(h % 29) - 14.0
                    let mirror: CGFloat = (h / 29).isMultiple(of: 2) ? 1 : -1
                    Button { toggle(i) } label: {
                        Art("color_red").padding(6)
                            .scaleEffect(x: mirror, y: 1)
                            .rotationEffect(.degrees(tilt))
                            .background(chosen.contains(i) ? Color.mint.opacity(0.35) : Color.white, in: Circle())
                            .overlay(Circle().stroke(chosen.contains(i) ? Color.tealGame : .clear, lineWidth: 3))
                    }.buttonStyle(.plain)
                        .accessibilityLabel("רימון \(i + 1)").accessibilityValue(chosen.contains(i) ? "נבחר" : "")
                        .frame(width: span * 0.94, height: span * 0.94)
                        .position(x: g.size.width / 2 + (CGFloat(i % cols) - CGFloat(cols - 1) / 2) * span,
                                  y: g.size.height / 2 + (CGFloat(i / cols) - CGFloat(rows - 1) / 2) * span)
                }
            }
            controls(part, total: total, undo: false)
        }
    }

    private func slices(_ part: CakePart, startAngle: Double, flavor: Int) -> some View {
        VStack {
            GeometryReader { geo in
                let size = geo.size
                let tray = min(88, size.width * 0.24)
                let board = CGSize(width: size.width - tray, height: size.height)
                ZStack(alignment: .leading) {
                    Cake(d: part.d, filled: Set(chosen), preview: preview, startAngle: startAngle, flavor: flavor)
                        .frame(width: board.width, height: board.height)
                        .contentShape(Rectangle())
                        .onTapGesture { p in
                            if let i = Cake.slot(p, size: board, d: part.d, startAngle: startAngle) { toggle(i) }
                        }
                    VStack {
                        ZStack {
                            ForEach(0..<min(4, part.d - chosen.count), id: \.self) { i in
                                Text("🍰").font(.perek(fixed: tray * 0.52)).offset(y: -CGFloat(i) * 5)
                            }
                        }.frame(width: tray, height: tray)
                        Text("\(part.d - chosen.count)").bold()
                    }
                    .contentShape(Rectangle())
                    .position(x: size.width - tray / 2, y: size.height / 2)
                    .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .named("cake")).onChanged { value in
                        guard !s.solved && chosen.count < part.d else { return }
                        drag = value.location
                        let i = Cake.slot(value.location, size: board, d: part.d, startAngle: startAngle)
                        preview = i.flatMap { chosen.contains($0) ? nil : $0 }
                    }.onEnded { value in
                        defer { preview = nil; drag = nil }
                        guard !s.solved else { return }
                        let small = hypot(value.translation.width, value.translation.height) < 6
                        let slot = small ? (0..<part.d).first { !chosen.contains($0) } : preview
                        if let slot, !chosen.contains(slot) { toggle(slot) }
                    })
                    .accessibilityLabel("הוסיפו פרוסה")
                    .accessibilityAction { if let i = (0..<part.d).first(where: { !chosen.contains($0) }) { toggle(i) } }
                    if let drag { Text("🍰").font(.perek(.largeTitle)).position(drag).allowsHitTesting(false) }
                }.frame(width: size.width, height: size.height)
                    .coordinateSpace(name: "cake").environment(\.layoutDirection, .leftToRight)
            }
            controls(part, total: part.d, undo: true)
        }
    }
}
