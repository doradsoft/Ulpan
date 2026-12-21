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

    @MainActor
    func cakeBoards(_ level: Level) -> [MathLesson] {
        let deck = parts(level).shuffled()
        let tips = ["לוּשִׁי וַעֲשִׂי עֻגוֹת · בראשית י״ח, ו׳",
                    "זֶה נוֹטֵל שְׁלֹשָׁה חֲלָקִים, וְזֶה נוֹטֵל רְבִיעַ · משנה בבא מציעא א׳, א׳"]
        return tips.enumerated().map { i, tip in
            let batch = deck.dropFirst(i * deck.count / 2).prefix(deck.count / 2)
            let pairs = batch.map { part in
                LinePair(id: part.key,
                         first: LineFace(part.label) { Cake(d: part.d, filled: Set(0..<part.n)) },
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
        let equivalents = Dictionary(grouping: deck, by: value).values
            .filter { $0.count > 1 }.randomElement()!.sorted { $0.d < $1.d }
        let simple = equivalents[0]
        let expanded = equivalents.dropFirst().randomElement()!
        var used = Set([simple, expanded])
        var pairs: [(CakePart, CakePart)] = []
        for a in deck {
            for b in deck where a.difference(b) > 0 {
                if level == .teen && (a.d == b.d || 6 * a.difference(b) > a.d * b.d) { continue }
                pairs.append((a, b))
            }
        }
        var seen = Set<Int>()
        var choices = pairs.shuffled().filter { seen.insert(value($0.0) * 2520 + value($0.1)).inserted }
        var result = [Bool.random() ? (expanded, simple) : (simple, expanded)]
        for i in 0..<4 {
            func cost(_ k: Int) -> Int {
                (used.contains(choices[k].0) ? 1 : 0) + (used.contains(choices[k].1) ? 1 : 0)
            }
            let index = choices.indices.min { cost($0) < cost($1) }!
            let (a, b) = choices.remove(at: index)
            used.formUnion([a, b])
            result.append(i < 2 ? (a, b) : (b, a))
        }
        return result.shuffled()
    }

    func gifts(_ level: Level) -> [(Int, CakePart)] {
        baskets.dropFirst((level.rawValue - 1) * 5).prefix(5).map { option in
            let key = option.choices.randomElement()!
            return (option.total, fractions.first { $0.key == key }!)
        }.shuffled()
    }
}

private struct FractionText: View {
    let part: CakePart
    var body: some View {
        VStack(spacing: 1) {
            Text("\(part.n)")
            Rectangle().frame(width: 31, height: 2)
            Text("\(part.d)")
        }.font(.title2.bold()).foregroundStyle(Color.ink)
            .lineLimit(1).minimumScaleFactor(0.5).accessibilityLabel(part.label)
    }
}

private struct Cake: View {
    let d: Int
    let filled: Set<Int>
    var preview: Int?

    static func slot(_ p: CGPoint, size: CGSize, d: Int) -> Int? {
        let x = p.x - size.width / 2, y = p.y - size.height / 2
        guard hypot(x, y) < min(size.width, size.height) / 2 else { return nil }
        let angle = (atan2(y, x) + 2.5 * .pi).truncatingRemainder(dividingBy: 2 * .pi)
        return Int(angle / (2 * .pi) * CGFloat(d)) % d
    }

    var body: some View {
        Canvas { ctx, size in
            let r = min(size.width, size.height) * 0.47
            let c = CGPoint(x: size.width / 2, y: size.height / 2)
            let angle = 360.0 / Double(d)
            for i in 0..<d {
                var path = Path()
                let a = -90 + Double(i) * angle
                path.move(to: c)
                path.addArc(center: c, radius: r, startAngle: .degrees(a), endAngle: .degrees(a + angle), clockwise: false)
                path.closeSubpath()
                let base = preview == i ? Color.mint.opacity(0.35) : Color.brown.opacity(0.09)
                ctx.fill(path, with: .color(filled.contains(i) ? .brown : base))
                ctx.stroke(path, with: .color(filled.contains(i) ? .white : .brown.opacity(0.55)),
                           style: StrokeStyle(lineWidth: 1.5, dash: filled.contains(i) ? [] : [4, 3]))
                if filled.contains(i) {
                    let theta = CGFloat((a + angle / 2) * .pi / 180)
                    let cherry = CGPoint(x: c.x + cos(theta) * r * 0.68, y: c.y + sin(theta) * r * 0.68)
                    let dot = CGRect(x: cherry.x - r * 0.11, y: cherry.y - r * 0.11, width: r * 0.22, height: r * 0.22)
                    ctx.fill(Path(ellipseIn: dot), with: .color(.white))
                    ctx.fill(Path(ellipseIn: dot.insetBy(dx: r * 0.035, dy: r * 0.035)), with: .color(.red))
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
        case scale(CakePart, CakePart), basket(Int, CakePart), slices(CakePart)
    }

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                switch rounds[s.stage] {
                case let .scale(a, b): scale(a, b)
                case let .basket(n, part): basket(n, part)
                case let .slices(part): slices(part)
                }
            }
        }.onAppear {
            if !rounds.isEmpty { return }
            let library = MathLibrary.shared
            switch s.id {
            case "SCALES": rounds = library.comparisons(s.level).map { .scale($0.0, $0.1) }
            case "BASKET": rounds = library.gifts(s.level).map { .basket($0.0, $0.1) }
            default:
                let deck = library.parts(s.level) + (s.level == .little ? [library.weights[0]] : [])
                rounds = deck.shuffled().prefix(5).map(Exercise.slices)
            }
            start()
        }.onChange(of: s.stage) { _, _ in start() }
    }

    private func start() {
        chosen = []
        drag = nil
        preview = nil
        switch rounds[s.stage] {
        case let .scale(a, b):
            s.begin(total: 5, question: "איזה שבר גדול יותר?", source: "מֹאזְנֵי צֶדֶק אַבְנֵי צֶדֶק · ויקרא י״ט, ל״ו")
            s.onNumber = { if (0...2).contains($0) { chooseSide($0, a, b) } }
        case let .basket(total, part):
            s.begin(total: 5, question: "בחרו \(part.label) מהרימונים", source: "אֶרֶץ חִטָּה וּשְׂעֹרָה וְגֶפֶן וּתְאֵנָה וְרִמּוֹן · דברים ח׳, ח׳")
            s.onEnter = { confirm(part, total: total) }
        case let .slices(part):
            s.begin(total: 5, question: "הרכיבו \(part.label) מהעוגה", source: "לוּשִׁי וַעֲשִׂי עֻגוֹת · בראשית י״ח, ו׳")
            s.onEnter = { confirm(part, total: part.d) }
        }
    }

    private func chooseSide(_ i: Int, _ a: CakePart, _ b: CakePart) {
        if !s.solved { s.answer(i == 1 - a.difference(b).signum()) }
    }

    private func scale(_ a: CakePart, _ b: CakePart) -> some View {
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
                        pan(a).offset(y: shift)
                        pan(b).offset(y: -shift)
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

    private func pan(_ part: CakePart) -> some View {
        Button { s.say(part.label) } label: {
            VStack(spacing: 3) {
                FractionText(part: part)
                Cake(d: part.d, filled: Set(0..<part.n))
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
            Text("\(chosen.count) מתוך \(total)").font(.headline).foregroundStyle(Color.ink)
            if undo {
                Button { if !chosen.isEmpty { chosen.removeLast() } } label: {
                    Image(systemName: "arrow.uturn.backward.circle.fill").font(.title)
                }.disabled(chosen.isEmpty || s.solved).accessibilityLabel("הסירו את הפרוסה האחרונה")
            }
            Tile("בדיקה") { confirm(part, total: total) }.disabled(chosen.isEmpty || s.solved)
        }
    }

    private func basket(_ total: Int, _ part: CakePart) -> some View {
        VStack {
            GeometryReader { g in
                let cols = Int(ceil(sqrt(Double(total))))
                let rows = (total + cols - 1) / cols
                let span = min(g.size.width / CGFloat(cols), g.size.height / CGFloat(rows))
                ForEach(0..<total, id: \.self) { i in
                    Button { toggle(i) } label: {
                        Art("color_red").padding(6)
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

    private func slices(_ part: CakePart) -> some View {
        VStack {
            GeometryReader { geo in
                let size = geo.size
                let tray = min(88, size.width * 0.24)
                let board = CGSize(width: size.width - tray, height: size.height)
                ZStack(alignment: .leading) {
                    Cake(d: part.d, filled: Set(chosen), preview: preview)
                        .frame(width: board.width, height: board.height)
                        .contentShape(Rectangle())
                        .onTapGesture { p in
                            if let i = Cake.slot(p, size: board, d: part.d) { toggle(i) }
                        }
                    VStack {
                        ZStack {
                            ForEach(0..<min(4, part.d - chosen.count), id: \.self) { i in
                                Text("🍰").font(.system(size: tray * 0.52)).offset(y: -CGFloat(i) * 5)
                            }
                        }.frame(width: tray, height: tray)
                        Text("\(part.d - chosen.count)").bold()
                    }
                    .contentShape(Rectangle())
                    .position(x: size.width - tray / 2, y: size.height / 2)
                    .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .named("cake")).onChanged { value in
                        guard !s.solved && chosen.count < part.d else { return }
                        drag = value.location
                        let i = Cake.slot(value.location, size: board, d: part.d)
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
                    if let drag { Text("🍰").font(.largeTitle).position(drag).allowsHitTesting(false) }
                }.frame(width: size.width, height: size.height)
                    .coordinateSpace(name: "cake").environment(\.layoutDirection, .leftToRight)
            }
            controls(part, total: part.d, undo: true)
        }
    }
}
