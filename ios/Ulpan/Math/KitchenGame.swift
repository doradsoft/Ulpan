import SwiftUI

/// The texts of the kitchen. Their readings come from Compose, and both platforms use the same amounts.
enum Kitchen {
    static let fillToTop = "מלאו את הכוס עד הסוף", pourToLine = "מזגו עד הקו", emptyCup = "רוקנו את הכוס"
    static let pourRecipe = "מזגו לפי המתכון", weighRecipe = "שקלו לפי המתכון"
    static let tooMuch = "יותר מדי", bowlToo = "גם הקערה שוקלת", already = "כבר בקערה:"
    static let forTwo = "לשתי חלות:", makeFour = "מכינים ארבע חלות", makeOne = "מכינים חלה אחת"
    static let quarters = ["כוס ריקה", "רבע כוס", "חצי כוס", "שלושת רבעי כוס", "כוס אחת"]
    static let liters = [250: "רבע ליטר", 500: "חצי ליטר", 750: "שלושת רבעי ליטר", 1000: "ליטר אחד"]
    static let kilos = [250: "רבע קילו", 500: "חצי קילו"]
    static let liquids: [(label: String, color: String)] = [("מים:", "6CC3EA"), ("חלב:", "FFFDF7"), ("שמן:", "F0C53C"), ("מיץ:", "F29A3F")]
    static let powders: [(label: String, color: String)] = [("קמח:", "F6EBD3"), ("סוכר:", "FFFFFF"), ("אורז:", "F7F3E8")]
    static let scoops = [50, 100]
    /// The dial goes round once for a kilogram.
    static let scale = 1000
    /// How much of the glass is below the highest mark.
    static let full: CGFloat = 0.88

    static func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }
    static func milliliters(_ n: Int) -> Reading {
        Reading("\(n)\u{a0}מ״ל", n == 0 ? "ʔˈefes,milalˈiteʁ" : maleCount(n, one: "milalˈiteʁ", many: "milalˈiteʁ"))
    }
    static func grams(_ n: Int) -> Reading { Reading("\(n)\u{a0}גרם", n == 0 ? "ʔˈefes,ɡʁˈam" : maleCount(n, one: "ɡʁˈam", many: "ɡʁˈam")) }

    /// The reading of an amount that was written here.
    static func reading(of text: String) -> Reading? {
        guard let n = Int(text.prefix { $0.isNumber }), (0...1000).contains(n) else { return nil }
        if text.hasSuffix("מ״ל") { return milliliters(n) }
        return text.hasSuffix("גרם") ? grams(n) : nil
    }

    enum Step {
        case cup(Cup)
        case weigh(Weighing)
        case spoons(Spoons)

        var signature: String {
            switch self {
            case .cup(let cup): "\(cup.liquid):\(cup.target)"
            case .weigh(let scale): "\(scale.powder):\(scale.target)"
            case .spoons(let round): "\(round.powder)=\(round.target)"
            }
        }
    }

    static func deal(level: Level) -> [Step] {
        let wet = Array(liquids.indices).shuffled(), dry = Array(powders.indices).shuffled()
        func step(_ range: ClosedRange<Int>) -> Int { Int.random(in: range) * 50 }
        func wetLabel(_ i: Int) -> Reading { say(liquids[wet[i]].label) }
        func dryLabel(_ i: Int) -> Reading { say(powders[dry[i]].label) }
        switch level {
        case .baby:
            return [
                .cup(Cup(fillToTop, liquid: wet[0], marks: 8, target: 8)),
                .cup(Cup(pourToLine, liquid: wet[1], marks: 8, target: 4, line: true)),
                .cup(Cup(emptyCup, liquid: wet[0], marks: 8, target: 0, start: 8)),
                .cup(Cup(pourToLine, liquid: wet[2], marks: 8, target: [3, 5, 6].randomElement()!, line: true)),
            ]
        case .little:
            var steps = ([2] + [1, 3, 4].shuffled().prefix(2)).enumerated().map { i, target in
                Step.cup(Cup(pourRecipe, liquid: wet[i], marks: 4, target: target, recipe: [wetLabel(i) + say(quarters[target])]))
            }
            steps.insert(.spoons(Spoons(powder: dry[0], target: Int.random(in: 2...6))), at: 1)
            return steps
        case .big:
            let pours = Array((2...9).shuffled().prefix(2))
            let first = step(5...12), there = step(3...8), second = there + step(3...8)
            func pour(_ i: Int) -> Step {
                .cup(Cup(pourRecipe, liquid: wet[i], marks: 10, target: pours[i], ml: 500, recipe: [wetLabel(i) + milliliters(pours[i] * 50)]))
            }
            return [
                pour(0),
                .weigh(Weighing(powder: dry[0], target: first, recipe: [dryLabel(0) + grams(first)])),
                pour(1),
                .weigh(Weighing(powder: dry[1], target: second, start: there, recipe: [dryLabel(1) + grams(second), say(already) + grams(there)])),
            ]
        case .teen:
            let part = [250, 500, 750].randomElement()!, plain = step(5...11), kilo = [250, 500].randomElement()!
            // The recipe is for two loaves. It is doubled or halved.
            let double = Bool.random(), base = double ? step(5...9) : step(3...8) * 2, water = double ? base * 2 : base / 2
            return [
                .cup(Cup(pourRecipe, liquid: wet[0], marks: 20, target: part / 50, ml: 1000, recipe: [wetLabel(0) + say(liters[part]!)])),
                .weigh(Weighing(powder: dry[0], target: plain, bowl: step(3...6), recipe: [dryLabel(0) + grams(plain)])),
                .cup(Cup(pourRecipe, liquid: 0, marks: 20, target: water / 50, ml: 1000,
                         recipe: [say(forTwo) + milliliters(base), say(double ? makeFour : makeOne)])),
                .weigh(Weighing(powder: dry[1], target: kilo, bowl: step(3...6), recipe: [dryLabel(1) + say(kilos[kilo]!)])),
            ]
        }
    }
}

/// A liquid is poured while the jug is held, and it settles on the nearest of the `marks` when it is let go.
/// The round ends by itself on the `target` mark. `ml` is the size of the whole cup, or 0 for a cup of quarters.
struct Cup {
    let question: String
    let liquid, marks, target, ml: Int
    let line: Bool
    let recipe: [Reading]
    /// From 0 to 1.
    private(set) var level: CGFloat

    init(_ question: String, liquid: Int, marks: Int, target: Int, start: Int = 0, ml: Int = 0, line: Bool = false, recipe: [Reading] = []) {
        self.question = question
        self.liquid = liquid
        self.marks = marks
        self.target = target
        self.ml = ml
        self.line = line
        self.recipe = recipe
        level = CGFloat(start) / CGFloat(marks)
    }

    var mark: Int { Int((level * CGFloat(marks)).rounded()) }

    /// The amount up to `mark`, or nil for the cup of BABY, which has no numbers.
    func amount(_ mark: Int) -> String? {
        if ml > 0 { return Kitchen.milliliters(ml / marks * mark).text }
        return marks == 4 ? Kitchen.quarters[mark] : nil
    }

    /// Pours, or pours out when `change` is negative. Returns true once a full or an empty cup ends the round.
    mutating func pour(_ change: CGFloat) -> Bool {
        level = min(max(level + change, 0), 1)
        return target == marks && level == 1 || target == 0 && level == 0
    }

    /// The jug was let go. Too much is a miss, and too little only waits for more.
    mutating func settle(pouring: Bool = true) -> Bool? {
        let at = mark
        level = CGFloat(at) / CGFloat(marks)
        return at == target ? true : at > target && pouring ? false : nil
    }
}

/// Powder is added to the bowl with scoops of known weight. All weights are in grams.
/// The `bowl` of TEEN weighs something too, so the scale is set to zero first, or its weight is taken into account.
struct Weighing {
    let powder, target, bowl: Int
    let recipe: [Reading]
    /// What is in the bowl.
    private(set) var inside: Int
    private(set) var tare = 0

    init(powder: Int, target: Int, start: Int = 0, bowl: Int = 0, recipe: [Reading]) {
        self.powder = powder
        self.target = target
        self.bowl = bowl
        self.recipe = recipe
        inside = start
    }

    var shown: Int { bowl + inside - tare }

    /// Adds a scoop, or takes one out when `grams` is negative. The round ends by itself on the right weight.
    mutating func add(_ grams: Int) -> Bool? {
        let next = inside + grams
        guard next >= 0, bowl + next <= Kitchen.scale else { return nil }
        inside = next
        if inside == target { return true }
        return grams > 0 && (inside > target || tare == 0 && bowl > 0 && shown == target) ? false : nil
    }

    mutating func reset() { tare = bowl + inside }
}

struct KitchenGame: View {
    @ObservedObject var s: GameSession
    @State private var steps = [Kitchen.Step]()

    var body: some View {
        ZStack {
            if steps.indices.contains(s.stage) {
                switch steps[s.stage] {
                case .cup(let cup): CupBoard(s: s, cup: cup, total: steps.count).id(s.stage)
                case .weigh(let scale): ScaleBoard(s: s, scale: scale, total: steps.count).id(s.stage)
                case .spoons(let round): SpoonBoard(s: s, spoons: round, total: steps.count).id(s.stage)
                }
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if steps.isEmpty {
                steps = DealHistory.dealFresh(key: "KITCHEN_MEASURE:\(s.level.rawValue)",
                                              signature: { $0.map(\.signature).joined(separator: ";") }) {
                    Kitchen.deal(level: s.level)
                }
            }
        }
    }
}

/// The frame that both tools share: the recipe beside the counter, and the controls under it.
private struct KitchenFrame<Scene: View, Controls: View>: View {
    @ObservedObject var s: GameSession
    let recipe: [Reading]
    @ViewBuilder let scene: () -> Scene
    @ViewBuilder let controls: () -> Controls

    var body: some View {
        GeometryReader { area in
            VStack(spacing: 8) {
                if area.size.width > 560 {
                    HStack(spacing: 8) {
                        if !recipe.isEmpty { card.frame(width: 230).frame(maxHeight: .infinity).background(paper) }
                        scene().clipShape(RoundedRectangle(cornerRadius: 24))
                    }
                } else {
                    if !recipe.isEmpty { card.frame(maxWidth: .infinity).background(paper) }
                    scene().clipShape(RoundedRectangle(cornerRadius: 24))
                }
                if !s.solved {
                    HStack(spacing: 10) { controls() }.frame(height: 84).frame(maxWidth: .infinity)
                }
            }
        }
        .padding(.vertical, 4)
    }

    private var paper: some View {
        RoundedRectangle(cornerRadius: 18).fill(Color(hex: "FFF7DC"))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color(hex: "E7B84E"), lineWidth: 2))
    }

    private var card: some View {
        VStack(spacing: 2) {
            Text("המתכון").font(.custom("Assistant-ExtraLight", size: 17).weight(.semibold)).foregroundStyle(Color(hex: "9A6B14"))
            ForEach(recipe.indices, id: \.self) { index in
                Button { s.reader.preview(recipe[index]) } label: {
                    Text(recipe[index].text).font(.custom("Assistant-ExtraLight", size: 24).weight(.bold)).foregroundStyle(Color.ink)
                        .multilineTextAlignment(.center)
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(recipe[index]) })).accessibilityIdentifier("recipe-\(index)")
            }
        }
        .padding(.horizontal, 14).padding(.vertical, 8)
    }
}

/// The look of one control under the counter.
private struct ControlFace<Art: View>: View {
    let name: String
    let lit: Bool
    @ViewBuilder let art: () -> Art

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 18)
        VStack(spacing: 0) {
            art().frame(maxWidth: .infinity, maxHeight: .infinity)
            Text(name).font(.custom("Assistant-ExtraLight", size: 17).weight(.bold)).foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.7)
        }
        .padding(4).frame(maxWidth: 150, maxHeight: .infinity).background(.white, in: shape)
        .overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color(hex: "DFD5BF"), lineWidth: lit ? 5 : 2))
        .contentShape(shape)
    }
}

private struct CupBoard: View {
    @ObservedObject var s: GameSession
    @State var cup: Cup
    let total: Int
    /// 1 pours in, and -1 pours out.
    @State private var flow = 0
    @State private var pressed: Date?

    private static let pourSeconds: CGFloat = 4.5
    private let clock = Timer.publish(every: 1 / 60, on: .main, in: .common).autoconnect()

    var body: some View {
        KitchenFrame(s: s, recipe: cup.recipe) {
            TimelineView(.animation(minimumInterval: 1 / 30, paused: flow == 0)) { time in
                Canvas { ctx, size in draw(size, wave: flow == 0 ? 0 : time.date.timeIntervalSinceReferenceDate, in: &ctx) }
            }
            .accessibilityElement().accessibilityLabel(String(Kitchen.liquids[cup.liquid].label.dropLast()))
            .accessibilityValue(cup.amount(cup.mark) ?? "\(Int(cup.level * 100))%").accessibilityIdentifier("cup")
        } controls: {
            control("pour", "מזגו", 1) { ctx, size in
                KitchenArt.jug(CGPoint(x: size.width / 2 - size.height * 0.4, y: size.height * 0.1), size.height, Kitchen.liquids[cup.liquid].color, nil, in: &ctx)
            }
            control("pour-out", "שפכו", -1) { ctx, size in KitchenArt.sink(size, in: &ctx) }
        }
        .onReceive(clock) { _ in
            guard flow != 0, !s.solved else { return }
            if cup.pour(CGFloat(flow) / 60 / Self.pourSeconds) { letGo(flow) }
        }
        .onAppear {
            s.begin(total: total, question: cup.question, source: "החזיקו את הקנקן כדי למזוג", hint: true, narration: cup.recipe)
        }
    }

    private func letGo(_ way: Int) {
        flow = 0
        guard !s.solved else { return }
        if let right = cup.settle(pouring: way > 0) {
            s.answer(right, completionName: cup.recipe.isEmpty ? nil : cup.amount(cup.target), missName: Kitchen.tooMuch)
        } else if let amount = cup.amount(cup.mark) {
            s.reader.preview(s.reader.reading(amount) ?? Reading(amount, ""))
        }
    }

    /// A short tap pours one mark, also for a screen reader.
    private func tap(_ way: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        _ = cup.pour(CGFloat(way) / CGFloat(cup.marks))
        letGo(way)
    }

    private func control(_ id: String, _ name: String, _ way: Int, art: @escaping (inout GraphicsContext, CGSize) -> Void) -> some View {
        let need = cup.target - cup.mark
        return ControlFace(name: name, lit: s.hint && need * way > 0) { Canvas { ctx, size in art(&ctx, size) } }
            .gesture(DragGesture(minimumDistance: 0).onChanged { _ in
                guard pressed == nil, !s.solved else { return }
                let now = Date()
                pressed = now
                Task { @MainActor in
                    try? await Task.sleep(for: .milliseconds(180))
                    if pressed == now {
                        s.dismissHint()
                        flow = way
                    }
                }
            }.onEnded { _ in
                let held = flow != 0, began = pressed != nil
                pressed = nil
                if held { letGo(way) } else if began { tap(way) }
            })
            .accessibilityElement().accessibilityLabel(name).accessibilityAddTraits(.isButton)
            .accessibilityAction { tap(way) }.accessibilityIdentifier(id)
    }

    private func draw(_ size: CGSize, wave: Double, in ctx: inout GraphicsContext) {
        let shown = s.solved ? CGFloat(cup.target) / CGFloat(cup.marks) : cup.level
        let tall = min(size.height * 0.68, size.width * 0.85), wide = tall * 0.78, bottom = size.height * 0.94
        KitchenArt.wall(size, counter: size.height * 0.8, in: &ctx)
        let area = CGRect(x: (size.width - wide) / 2, y: bottom - tall, width: wide, height: tall)
        ctx.fill(Path(ellipseIn: CGRect(x: area.minX, y: bottom - tall * 0.02, width: wide, height: tall * 0.05)), with: .color(Color(hex: "402A10").opacity(0.2)))
        var labels = [Int: String]()
        for mark in 1...cup.marks {
            let ml = cup.ml / cup.marks * mark
            if cup.ml > 0 { if ml % 100 == 0 { labels[mark] = "\(ml) מ״ל" } }
            else if cup.marks == 4 { labels[mark] = ["¼ כוס", "½ כוס", "¾ כוס", "1 כוס"][mark - 1] }
        }
        let color = Kitchen.liquids[cup.liquid].color
        let font = min(30, max(12, tall * (cup.ml == 1000 ? 0.05 : 0.062)))
        KitchenArt.cup(area, level: shown, liquid: color, marks: cup.line || !labels.isEmpty ? cup.marks : 1, labels: labels,
                       line: cup.line ? cup.target : nil, lit: s.hint, wave: wave, font: font, in: &ctx)
        let side = min(size.height * 0.3, size.width * 0.34)
        if flow >= 0 {
            KitchenArt.jug(CGPoint(x: area.minX + wide * 0.72, y: area.minY - side * 0.12), side, color,
                           flow > 0 ? area.maxY - area.height * Kitchen.full * shown : nil, in: &ctx)
        }
    }
}

private struct ScaleBoard: View {
    @ObservedObject var s: GameSession
    @State var scale: Weighing
    let total: Int

    var body: some View {
        KitchenFrame(s: s, recipe: scale.recipe) {
            Color.clear.modifier(ScaleDrawing(shown: CGFloat(s.solved && scale.inside != scale.target ? scale.target : scale.shown),
                                              heap: CGFloat(s.solved ? scale.target : scale.inside) / 850, powder: Kitchen.powders[scale.powder].color))
                .animation(.interpolatingSpring(stiffness: 90, damping: 8), value: scale.shown)
                .accessibilityElement().accessibilityLabel("משקל").accessibilityValue(Kitchen.grams(max(0, scale.shown)).text)
                .accessibilityIdentifier("scale")
        } controls: {
            let rest = scale.target - scale.inside
            ForEach(Kitchen.scoops, id: \.self) { weight in
                let next = Kitchen.scoops.last { $0 <= rest } == weight && (scale.bowl == 0 || scale.tare > 0)
                Button { add(weight) } label: {
                    ControlFace(name: Kitchen.grams(weight).text, lit: s.hint && next) {
                        Canvas { ctx, size in KitchenArt.scoop(size, weight == 50 ? 0.62 : 0.95, "E9E0CE", in: &ctx) }
                    }
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(Kitchen.grams(weight)) })).accessibilityIdentifier("scoop-\(weight)")
            }
            Button { add(-50) } label: {
                ControlFace(name: "הוציאו 50", lit: s.hint && rest < 0) {
                    Canvas { ctx, size in KitchenArt.scoop(size, 0.62, "F1EFEA", in: &ctx) }
                }
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview("הוציאו חמישים גרם") })).accessibilityIdentifier("scoop-out")
            if scale.bowl > 0 {
                Button {
                    s.dismissHint()
                    scale.reset()
                } label: {
                    ControlFace(name: "איפוס", lit: s.hint && scale.tare == 0) {
                        Text("0").font(.custom("Assistant-ExtraLight", size: 24).weight(.heavy)).foregroundStyle(Color(hex: "9CF2C4"))
                            .frame(width: 42, height: 42).background(Color(hex: "39434E"), in: RoundedRectangle(cornerRadius: 10))
                    }
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview("איפוס") })).accessibilityIdentifier("tare")
            }
        }
        .onAppear {
            s.begin(total: total, question: Kitchen.weighRecipe,
                    source: scale.bowl > 0 ? "איפוס מחזיר את המחוג לאפס, גם כשהקערה על המשקל" : "הוסיפו כפות עד שהמחוג מראה את המשקל",
                    hint: true, narration: scale.recipe)
            s.onNumber = { index in
                if Kitchen.scoops.indices.contains(index) { add(Kitchen.scoops[index]) }
            }
        }
    }

    private func add(_ grams: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        guard let right = scale.add(grams) else { return }
        s.answer(right, completionName: Kitchen.grams(scale.target).text,
                 missName: scale.inside > scale.target ? Kitchen.tooMuch : Kitchen.bowlToo)
    }
}

/// Moves the needle and the heap smoothly.
private struct ScaleDrawing: ViewModifier, Animatable {
    var shown, heap: CGFloat
    let powder: String
    var animatableData: AnimatablePair<CGFloat, CGFloat> {
        get { AnimatablePair(shown, heap) }
        set {
            shown = newValue.first
            heap = newValue.second
        }
    }

    func body(content: Content) -> some View {
        content.overlay {
            Canvas { ctx, size in
                KitchenArt.wall(size, counter: size.height * 0.8, in: &ctx)
                let tall = min(size.height * 0.76, size.width * 0.95)
                KitchenArt.scale(CGRect(x: (size.width - tall) / 2, y: size.height * 0.95 - tall, width: tall, height: tall),
                                 shown: shown, heap: heap, powder: powder, font: min(24, max(10, tall * 0.04)), in: &ctx)
            }
        }
    }
}

/// The drawings match Compose.
private enum KitchenArt {
    private static func line(_ from: CGPoint, _ to: CGPoint, _ color: String, _ width: CGFloat, round: Bool = false, in ctx: inout GraphicsContext) {
        var path = Path()
        path.move(to: from)
        path.addLine(to: to)
        ctx.stroke(path, with: .color(Color(hex: color)), style: StrokeStyle(lineWidth: width, lineCap: round ? .round : .butt))
    }

    private static func polygon(_ points: [CGPoint]) -> Path {
        var path = Path()
        path.addLines(points)
        path.closeSubpath()
        return path
    }

    /// Half an ellipse on the right side of `box`, as a handle.
    private static func handle(_ box: CGRect, _ color: String, _ width: CGFloat, in ctx: inout GraphicsContext) {
        var path = Path()
        for i in 0...16 {
            let angle = (-80 + 10 * CGFloat(i)) * .pi / 180
            let at = CGPoint(x: box.midX + cos(angle) * box.width / 2, y: box.midY + sin(angle) * box.height / 2)
            if i == 0 { path.move(to: at) } else { path.addLine(to: at) }
        }
        ctx.stroke(path, with: .color(Color(hex: color)), lineWidth: width)
    }

    /// A tiled wall over a marble counter.
    static func wall(_ size: CGSize, counter: CGFloat, in ctx: inout GraphicsContext) {
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: "EAF5F2")))
        let tile = max(20, min(size.width, size.height) / 6)
        for y in stride(from: counter - tile, to: 0, by: -tile) {
            line(CGPoint(x: 0, y: y), CGPoint(x: size.width, y: y), "CFE5DF", tile * 0.03, in: &ctx)
        }
        for x in stride(from: tile / 2, to: size.width, by: tile) {
            line(CGPoint(x: x, y: 0), CGPoint(x: x, y: counter), "CFE5DF", tile * 0.03, in: &ctx)
        }
        ctx.fill(Path(CGRect(x: 0, y: counter, width: size.width, height: size.height - counter)), with: .color(Color(hex: "D8CFC4")))
        ctx.fill(Path(CGRect(x: 0, y: counter, width: size.width, height: (size.height - counter) * 0.3)), with: .color(Color(hex: "F4EEE6")))
    }

    /// A clear cup. `level` is from 0 to 1, and `labels` name some of the `marks`.
    static func cup(_ area: CGRect, level: CGFloat, liquid: String, marks: Int, labels: [Int: String], line target: Int?, lit: Bool, wave: Double,
                    font: CGFloat, in ctx: inout GraphicsContext) {
        let w = area.width, h = area.height, slope = w * 0.06
        let shape = polygon([CGPoint(x: area.minX, y: area.minY), CGPoint(x: area.maxX, y: area.minY),
                             CGPoint(x: area.maxX - slope, y: area.maxY), CGPoint(x: area.minX + slope, y: area.maxY)])
        func height(_ share: CGFloat) -> CGFloat { area.maxY - h * Kitchen.full * share }
        handle(CGRect(x: area.maxX - w * 0.17, y: area.minY + h * 0.2, width: w * 0.36, height: h * 0.5), "9FC3CF", w * 0.055, in: &ctx)
        ctx.fill(shape, with: .color(Color(hex: "F4FCFF").opacity(0.8)))
        if level > 0 {
            let top = height(level), swell = wave == 0 ? 0 : h * 0.012
            var surface = [CGPoint(x: area.minX, y: area.maxY)]
            for i in 0...12 {
                let lift = CGFloat(sin(wave * 9 + Double(i) * 0.9)) * swell
                surface.append(CGPoint(x: area.minX + w * CGFloat(i) / 12, y: top + lift))
            }
            surface.append(CGPoint(x: area.maxX, y: area.maxY))
            ctx.drawLayer { layer in
                layer.clip(to: shape)
                layer.fill(polygon(surface), with: .color(Color(hex: liquid)))
                layer.fill(Path(CGRect(x: area.minX, y: top, width: w, height: h * 0.024)), with: .color(.white.opacity(0.25)))
            }
        }
        for mark in 1...marks {
            let y = height(CGFloat(mark) / CGFloat(marks)), label = labels[mark]
            line(CGPoint(x: area.minX + w * 0.07, y: y), CGPoint(x: area.minX + w * (label == nil ? 0.21 : 0.31), y: y), "35606E", h * 0.009, in: &ctx)
            if let label {
                ctx.draw(Text(label).font(.custom("Assistant-ExtraLight", size: font).weight(.bold)).foregroundColor(Color(hex: "23505E")),
                         at: CGPoint(x: area.minX + w * 0.35, y: y), anchor: .leading)
            }
        }
        if let target {
            let y = height(CGFloat(target) / CGFloat(marks)), x = area.minX
            line(CGPoint(x: x - w * 0.05, y: y), CGPoint(x: area.maxX + w * 0.02, y: y), "E0562C", h * 0.018, in: &ctx)
            ctx.fill(polygon([CGPoint(x: x - w * 0.03, y: y), CGPoint(x: x - w * 0.16, y: y - h * 0.045), CGPoint(x: x - w * 0.16, y: y + h * 0.045)]),
                     with: .color(Color(hex: "E0562C")))
        }
        ctx.stroke(shape, with: .color(Color(hex: lit ? "FFB92E" : "8DB4C1")), lineWidth: w * (lit ? 0.035 : 0.022))
    }

    /// The jug tips over the cup and its liquid runs down to `surface`.
    static func jug(_ lip: CGPoint, _ side: CGFloat, _ liquid: String, _ surface: CGFloat?, in ctx: inout GraphicsContext) {
        if let surface {
            line(CGPoint(x: lip.x, y: lip.y + side * 0.02), CGPoint(x: lip.x, y: surface), liquid, side * 0.09, round: true, in: &ctx)
        }
        ctx.drawLayer { layer in
            layer.translateBy(x: lip.x, y: lip.y)
            layer.rotate(by: .degrees(surface == nil ? -8 : -62))
            func at(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: side * x, y: side * y) }
            handle(CGRect(x: side * 0.5, y: side * 0.16, width: side * 0.36, height: side * 0.46), "4A7FB5", side * 0.07, in: &layer)
            layer.fill(polygon([at(0, 0), at(0.14, 0.1), at(0.08, 0.8), at(0.72, 0.8), at(0.66, 0)]), with: .color(Color(hex: "6FA3D8")))
            layer.fill(polygon([at(0.12, 0.36), at(0.69, 0.36), at(0.7, 0.5), at(0.11, 0.5)]), with: .color(.white.opacity(0.55)))
        }
    }

    static func sink(_ size: CGSize, in ctx: inout GraphicsContext) {
        let side = min(size.width, size.height), left = (size.width - side) / 2
        func at(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: left + side * x, y: side * y) }
        var tap = Path()
        tap.move(to: at(0.3, 0.24))
        tap.addCurve(to: at(0.64, 0.24), control1: at(0.3, -0.03), control2: at(0.64, -0.03))
        tap.addLine(to: at(0.64, 0.58))
        ctx.stroke(tap, with: .color(Color(hex: "8A96A3")), lineWidth: side * 0.09)
        ctx.fill(Path(roundedRect: CGRect(x: left + side * 0.04, y: side * 0.56, width: side * 0.92, height: side * 0.36), cornerRadius: side * 0.12),
                 with: .color(Color(hex: "C3CCD5")))
        ctx.fill(Path(ellipseIn: CGRect(x: left + side * 0.12, y: side * 0.6, width: side * 0.76, height: side * 0.16)), with: .color(Color(hex: "6B7783")))
    }

    /// The needle stands up at zero and goes round once for the whole scale.
    private static func heading(_ grams: CGFloat) -> CGPoint {
        let angle = grams / CGFloat(Kitchen.scale) * 2 * .pi - .pi / 2
        return CGPoint(x: cos(angle), y: sin(angle))
    }

    /// A kitchen scale with a bowl on it. `shown` is what the needle tells and `heap` how full the bowl is, from 0 to 1.
    static func scale(_ area: CGRect, shown: CGFloat, heap: CGFloat, powder: String, font: CGFloat, in ctx: inout GraphicsContext) {
        let w = area.width, h = area.height
        func at(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: area.minX + w * x, y: area.minY + h * y) }
        ctx.fill(Path(ellipseIn: CGRect(origin: at(0.12, 0.95), size: CGSize(width: w * 0.76, height: h * 0.06))), with: .color(Color(hex: "402A10").opacity(0.2)))
        if heap > 0 {
            let top = 0.12 - 0.24 * heap
            var pile = Path()
            pile.move(to: at(0.24, 0.13))
            pile.addQuadCurve(to: at(0.5, top), control: at(0.37, top))
            pile.addQuadCurve(to: at(0.76, 0.13), control: at(0.63, top))
            pile.closeSubpath()
            ctx.fill(pile, with: .color(Color(hex: powder)))
        }
        var bowl = Path()
        bowl.move(to: at(0.17, 0.12))
        bowl.addLine(to: at(0.83, 0.12))
        bowl.addCurve(to: at(0.6, 0.31), control1: at(0.79, 0.28), control2: at(0.67, 0.31))
        bowl.addLine(to: at(0.4, 0.31))
        bowl.addCurve(to: at(0.17, 0.12), control1: at(0.33, 0.31), control2: at(0.21, 0.28))
        bowl.closeSubpath()
        ctx.fill(bowl, with: .color(Color(hex: "58A7C9")))
        ctx.fill(Path(roundedRect: CGRect(origin: at(0.22, 0.31), size: CGSize(width: w * 0.56, height: h * 0.045)), cornerRadius: h * 0.02),
                 with: .color(Color(hex: "8A96A3")))
        ctx.fill(polygon([at(0.3, 0.35), at(0.7, 0.35), at(0.9, 0.97), at(0.1, 0.97)]), with: .color(Color(hex: "D9534A")))
        let center = at(0.5, 0.665), radius = min(w * 0.3, h * 0.285)
        func disc(_ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2)) }
        func spot(_ way: CGPoint, _ share: CGFloat) -> CGPoint { CGPoint(x: center.x + way.x * radius * share, y: center.y + way.y * radius * share) }
        ctx.fill(disc(radius), with: .color(Color(hex: "FFFDF6")))
        ctx.stroke(disc(radius), with: .color(Color(hex: "7C2A25")), lineWidth: radius * 0.05)
        for mark in 0..<(Kitchen.scale / 50) {
            let way = heading(CGFloat(mark) * 50), big = mark % 2 == 0
            line(spot(way, 0.93), spot(way, big ? 0.8 : 0.86), "39434E", radius * (big ? 0.035 : 0.02), in: &ctx)
            if big {
                ctx.draw(Text("\(mark * 50)").font(.custom("Assistant-ExtraLight", size: font).weight(.bold)).foregroundColor(Color(hex: "39434E")),
                         at: spot(way, 0.62))
            }
        }
        let needle = heading(shown)
        line(spot(needle, -0.14), spot(needle, 0.88), "E0562C", radius * 0.045, round: true, in: &ctx)
        ctx.fill(disc(radius * 0.08), with: .color(Color(hex: "39434E")))
    }

    /// A heaped scoop.
    static func scoop(_ size: CGSize, _ share: CGFloat, _ powder: String, in ctx: inout GraphicsContext) {
        let tall = min(size.height, size.width / 1.3), w = tall * 1.3 * share, h = tall * share
        let x = (size.width - w) / 2, y = (size.height - h) / 2
        line(CGPoint(x: x + w * 0.6, y: y + h * 0.55), CGPoint(x: x + w * 0.98, y: y + h * 0.4), "8A96A3", h * 0.1, round: true, in: &ctx)
        ctx.fill(Path(ellipseIn: CGRect(x: x + w * 0.06, y: y + h * 0.18, width: w * 0.56, height: h * 0.6)), with: .color(Color(hex: powder)))
        var cup = Path()
        cup.move(to: CGPoint(x: x, y: y + h * 0.5))
        cup.addLine(to: CGPoint(x: x + w * 0.68, y: y + h * 0.5))
        cup.addCurve(to: CGPoint(x: x, y: y + h * 0.5), control1: CGPoint(x: x + w * 0.68, y: y + h * 1.03), control2: CGPoint(x: x, y: y + h * 1.03))
        ctx.fill(cup, with: .color(Color(hex: "AAB5C0")))
    }
}

// MARK: - Spoons

/// The recipe asks for spoons. The player counts them into the bowl, and mixes when there are enough.
struct Spoons {
    static let question = "הוסיפו כפות לפי המתכון", mixWord = "ערבבו", back = "החזרת כף", tooLittle = "פחות מדי"
    static let names = ["קערה ריקה", "כף אחת", "שתי כפות", "שלוש כפות", "ארבע כפות", "חמש כפות", "שש כפות", "שבע כפות", "שמונה כפות"]

    let powder, target: Int
    /// How many spoons are in the bowl.
    private(set) var count = 0

    init(powder: Int, target: Int) {
        self.powder = powder
        self.target = target
    }

    var recipe: Reading { Kitchen.say(Kitchen.powders[powder].label) + Kitchen.say(Self.names[target]) }
    var ready: Bool { count == target }
    mutating func add(_ spoon: Int) { count = min(max(count + spoon, 0), Self.names.count - 1) }
}

private struct SpoonBoard: View {
    @ObservedObject var s: GameSession
    @State var spoons: Spoons
    let total: Int
    @State private var fall: CGFloat = 1
    @State private var turn: CGFloat = 0

    var body: some View {
        KitchenFrame(s: s, recipe: [spoons.recipe]) {
            Color.clear.modifier(BowlDrawing(fall: fall, turn: turn, count: s.solved ? spoons.target : spoons.count, powder: Kitchen.powders[spoons.powder].color))
                .accessibilityElement().accessibilityLabel(String(Kitchen.powders[spoons.powder].label.dropLast()))
                .accessibilityValue(Spoons.names[spoons.count]).accessibilityIdentifier("bowl")
        } controls: {
            Button { move(1) } label: {
                ControlFace(name: "כף", lit: s.hint && spoons.count < spoons.target) {
                    Canvas { ctx, size in KitchenArt.scoop(size, 0.8, "E9E0CE", in: &ctx) }
                }
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(Spoons.names[1]) })).accessibilityIdentifier("spoon")
            Button { move(-1) } label: {
                ControlFace(name: Spoons.back, lit: s.hint && spoons.count > spoons.target) {
                    Canvas { ctx, size in KitchenArt.scoop(size, 0.8, "FFFFFF", in: &ctx) }
                }
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(Spoons.back) })).accessibilityIdentifier("spoon-back")
            Button(action: mix) {
                ControlFace(name: Spoons.mixWord, lit: s.hint && spoons.ready) {
                    Canvas { ctx, size in KitchenArt.whisk(CGPoint(x: size.width / 2, y: size.height / 2), size.height * 0.9, 0, in: ctx) }
                }
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(Spoons.mixWord) })).accessibilityIdentifier("mix")
        }
        .onAppear {
            s.begin(total: total, question: Spoons.question, source: "כשיש מספיק כפות, מערבבים", hint: true, narration: [spoons.recipe])
            if s.solved { turn = 1 }
        }
    }

    private func move(_ spoon: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        spoons.add(spoon)
        if spoon > 0 {
            fall = 0
            withAnimation(.easeIn(duration: 0.38)) { fall = 1 }
        }
        s.reader.preview(Spoons.names[spoons.count])
    }

    private func mix() {
        guard !s.solved else { return }
        s.dismissHint()
        if spoons.ready { withAnimation(.easeInOut(duration: 1.8)) { turn = 1 } }
        s.answer(spoons.ready, completionName: Spoons.names[spoons.target], missName: spoons.count > spoons.target ? Kitchen.tooMuch : Spoons.tooLittle)
    }
}

/// Every spoon stays a heap of its own, until the whisk goes round and there is a dough.
private struct BowlDrawing: ViewModifier, Animatable {
    var fall, turn: CGFloat
    let count: Int
    let powder: String
    var animatableData: AnimatablePair<CGFloat, CGFloat> {
        get { AnimatablePair(fall, turn) }
        set {
            fall = newValue.first
            turn = newValue.second
        }
    }

    func body(content: Content) -> some View {
        content.overlay {
            Canvas { ctx, size in
                KitchenArt.wall(size, counter: size.height * 0.8, in: &ctx)
                KitchenArt.spoonBowl(size, count: count, drop: fall, turn: turn, powder: powder, in: ctx)
            }
        }
    }
}

private extension KitchenArt {
    private static func oval(_ at: CGPoint, _ wide: CGFloat, _ tall: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: at.x - wide / 2, y: at.y - tall / 2, width: wide, height: tall))
    }

    /// The lower or the upper half of an oval.
    private static func half(_ at: CGPoint, _ rx: CGFloat, _ ry: CGFloat, upper: Bool) -> Path {
        var path = Path()
        path.addArc(center: .zero, radius: 1, startAngle: .degrees(0), endAngle: .degrees(180), clockwise: upper)
        path.closeSubpath()
        return path.applying(CGAffineTransform(translationX: at.x, y: at.y).scaledBy(x: rx, y: ry))
    }

    /// A whisk that leans by `angle`, in degrees.
    static func whisk(_ at: CGPoint, _ tall: CGFloat, _ angle: Double, in context: GraphicsContext) {
        var ctx = context
        ctx.translateBy(x: at.x, y: at.y)
        ctx.rotate(by: .degrees(angle))
        var handle = Path()
        handle.move(to: CGPoint(x: 0, y: -tall / 2))
        handle.addLine(to: .zero)
        ctx.stroke(handle, with: .color(Color(hex: "B57A48")), style: StrokeStyle(lineWidth: tall * 0.1, lineCap: .round))
        for part in [CGFloat(0.18), 0.36] { ctx.stroke(oval(CGPoint(x: 0, y: tall * 0.21), tall * part, tall * 0.5), with: .color(Color(hex: "8A96A3")), lineWidth: tall * 0.03) }
    }

    static func spoonBowl(_ size: CGSize, count: Int, drop: CGFloat, turn: CGFloat, powder: String, in ctx: GraphicsContext) {
        let wide = min(size.width * 0.86, size.height * 1.05), rim = CGPoint(x: size.width / 2, y: size.height * 0.56), r = wide * 0.085
        ctx.fill(half(rim, wide / 2, wide * 0.36, upper: false), with: .color(Color(hex: "3F8FB5")))
        ctx.fill(oval(rim, wide, wide * 0.34), with: .color(Color(hex: "2F6F8F")))
        ctx.fill(oval(rim, wide * 0.92, wide * 0.29), with: .color(Color(hex: "DCEFF6")))
        if turn < 1 {
            for i in 0..<count {
                let high = i == count - 1 ? (1 - drop) * size.height * 0.4 : 0
                let at = CGPoint(x: rim.x + wide * (CGFloat(i % 4) - 1.5) * 0.2, y: rim.y + wide * (i < 4 ? -0.035 : 0.075) - high)
                for (color, grow) in [("B9A98C", CGFloat(1.12)), (powder, 1)] {
                    let shade = GraphicsContext.Shading.color(Color(hex: color).opacity(Double(1 - turn)))
                    ctx.fill(half(at, r * grow, r * grow, upper: true), with: shade)
                    ctx.fill(half(at, r * grow, r * 0.3 * grow, upper: false), with: shade)
                }
            }
        }
        if turn > 0 {
            ctx.fill(oval(rim, wide * 0.8, wide * 0.23), with: .color(Color(hex: "F1D9A6").opacity(Double(turn))))
            let way = turn * 6 * .pi
            whisk(CGPoint(x: rim.x + cos(way) * wide * 0.2, y: rim.y + sin(way) * wide * 0.05 - wide * 0.12), wide * 0.5, 14, in: ctx)
        }
    }
}
