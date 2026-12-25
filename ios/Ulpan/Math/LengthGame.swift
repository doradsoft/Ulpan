import SwiftUI

enum LengthTask {
    case match, order, gap

    var question: String {
        switch self {
        case .match: "גזרו סרט באורך של החפץ"
        case .order: "גזרו סרט לפי ההזמנה"
        case .gap: "בכמה ארוך החפץ העליון? גזרו סרט כזה"
        }
    }

    var source: String {
        switch self {
        case .match: "מדדו למעלה, גזרו למטה"
        case .order: "גררו את המספריים אל המידה"
        case .gap: "מדדו את שני החפצים, וגזרו את ההפרש"
        }
    }
}

/// Things that fill their length exactly from the left tip to the right one. Keep in sync with Compose.
enum Tool: String, CaseIterable { case pencil, brush, key, nail, spoon }

/// Spoken and written lengths. All values are in millimeters.
enum Length {
    /// The length of both rulers.
    static let ruler = 140
    static let tooShort = "קצר מדי", tooLong = "ארוך מדי"

    private static func millimeters(_ n: Int) -> String { maleCount(n, one: "milimˈeteʁ", many: "milimˈetʁim") }

    static func text(_ mm: Int, small: Bool = false) -> String {
        if small { return "\(mm)\u{a0}מ״מ" }
        return mm % 10 == 0 ? "\(mm / 10)\u{a0}ס״מ" : "\(mm / 10).\(mm % 10)\u{a0}ס״מ"
    }

    static func reading(_ mm: Int, small: Bool = false) -> Reading {
        if small { return Reading(text(mm, small: true), millimeters(mm)) }
        let whole = maleCount(mm / 10, one: "santimˈeteʁ", many: "santimˈetʁim"), part = mm % 10
        let rest = part == 0 ? "" : part == 5 ? ",vaχˈetsi" : ",ve" + millimeters(part)
        return Reading(text(mm), whole + rest)
    }

    static func meters(_ n: Int) -> Reading { Reading("\(n)\u{a0}מטרים", maleCount(n, one: "mˈeteʁ", many: "mˈetʁim")) }

    /// The reading of a length that `text` wrote.
    static func reading(of text: String) -> Reading? {
        if text.hasSuffix("\u{a0}מטרים"), let n = Int(text.dropLast(6)) { return meters(n) }
        let small = text.hasSuffix("מ״מ")
        guard small || text.hasSuffix("ס״מ") else { return nil }
        let parts = text.prefix { $0.isNumber || $0 == "." }.split(separator: ".").map { Int($0) }
        guard let whole = parts.first ?? nil else { return nil }
        if small { return reading(whole, small: true) }
        return reading(whole * 10 + (parts.count > 1 ? parts[1] ?? 0 : 0))
    }
}

/// The rules of one ribbon, kept apart from the view. The player measures at the top and cuts at the bottom.
/// `shift` is where the things begin. Above zero, the upper ruler starts elsewhere and has to be dragged to them.
struct Ribbon {
    struct Thing {
        let tool: Tool
        let length: Int
    }

    let task: LengthTask
    let things: [Thing]
    let target, step, shift, firstMark: Int
    private(set) var cut = 10
    private(set) var rulerAt = 0
    /// The last wrong ribbon, which stays beside the thing until the next move.
    private(set) var wrong: Int?

    init(_ task: LengthTask, _ things: [Thing] = [], target: Int, step: Int, shift: Int = 0, firstMark: Int = 0) {
        self.task = task
        self.things = things
        self.target = target
        self.step = step
        self.shift = shift
        self.firstMark = firstMark
    }

    var source: String { firstMark > 0 ? "הסרגל נשבר ולא מתחיל באפס" : task.source }
    var order: Reading? { task == .order ? Length.reading(target, small: step == 1) : nil }

    mutating func moveCut(_ mm: Int) {
        let next = min(max(Int((Double(mm) / Double(step)).rounded()) * step, step), Length.ruler)
        guard next != cut else { return }
        wrong = nil
        cut = next
    }

    /// The ruler holds on to the start of the things, like a magnet.
    mutating func moveRuler(_ mm: Int) {
        guard shift > 0 else { return }
        rulerAt = abs(mm - shift) <= 2 ? shift : min(max(mm, 0), 45)
    }

    /// The scissors rest. They cut a right ribbon by themselves, and a wrong one is laid beside the thing without a miss.
    /// A millimeter more or less is still a good measurement, but an order is cut exactly.
    mutating func settle() -> Bool? {
        let right = abs(cut - target) <= (step == 1 && task != .order ? 1 : 0)
        wrong = right ? nil : cut
        return right ? true : nil
    }

    /// What is said about a wrong ribbon. An order is not told more than what was measured.
    var told: Reading? {
        guard let wrong else { return nil }
        if task == .order { return Length.reading(wrong, small: step == 1) }
        let text = wrong < target ? Length.tooShort : Length.tooLong
        return Reading.lookup(text) ?? Reading(text, "")
    }

    static func deal(level: Level) -> [Ribbon] {
        let tools = Tool.allCases.shuffled()
        func pick(_ range: ClosedRange<Int>, _ step: Int) -> Int { range.filter { $0 % step == 0 }.randomElement()! }
        func odd(_ range: ClosedRange<Int>) -> Int { range.filter { $0 % 5 != 0 }.randomElement()! }
        func shift() -> Int { Int.random(in: 12...34) }
        switch level {
        case .baby: return []
        case .little:
            let sizes = (4...12).shuffled().prefix(4).map { $0 * 10 }
            return [
                Ribbon(.order, target: sizes[0], step: 10),
                Ribbon(.match, [Thing(tool: tools[0], length: sizes[1])], target: sizes[1], step: 10),
                Ribbon(.order, target: sizes[2], step: 10),
                Ribbon(.match, [Thing(tool: tools[1], length: sizes[3])], target: sizes[3], step: 10),
            ]
        case .big:
            let whole = pick(50...100, 10), half = pick(50...90, 10) + 5, base = pick(35...55, 5), gap = pick(20...45, 5)
            return [
                Ribbon(.match, [Thing(tool: tools[0], length: whole)], target: whole, step: 5, shift: shift()),
                Ribbon(.order, target: pick(30...110, 10) + 5, step: 5),
                Ribbon(.match, [Thing(tool: tools[1], length: half)], target: half, step: 5, shift: shift()),
                Ribbon(.gap, [Thing(tool: tools[2], length: base + gap), Thing(tool: tools[3], length: base)], target: gap, step: 5, shift: shift()),
            ]
        case .teen:
            let first = odd(55...95), second = odd(45...85), base = odd(35...50), gap = odd(21...45)
            return [
                Ribbon(.order, target: odd(31...119), step: 1),
                Ribbon(.match, [Thing(tool: tools[0], length: first)], target: first, step: 1, shift: shift()),
                // The start of this ruler broke off, so its marks have to be subtracted.
                Ribbon(.match, [Thing(tool: tools[1], length: second)], target: second, step: 1, shift: shift(), firstMark: Int.random(in: 3...7)),
                Ribbon(.gap, [Thing(tool: tools[2], length: base + gap), Thing(tool: tools[3], length: base)], target: gap, step: 1, shift: shift()),
            ]
        }
    }
}

/// The planks of BABY, as lengths in units of the gap. One of them is long enough.
struct Bridge {
    static let question = "איזה קרש מגיע לצד השני?"
    static let friends = ["object_duck", "object_sheep", "object_rabbit", "object_hedgehog"]
    let planks: [CGFloat]
    var target: Int { planks.indices.max { planks[$0] < planks[$1] }! }

    static func deal() -> [Bridge] {
        // The wrong planks come closer to the right one from round to round.
        let short: [[CGFloat]] = [[0.45], [0.4, 0.65], [0.5, 0.72], [0.6, 0.8]]
        return short.map { Bridge(planks: ($0 + [1.16]).shuffled()) }
    }
}

struct LengthGame: View {
    @ObservedObject var s: GameSession
    @State private var ribbons = [Ribbon]()
    @State private var bridges = [Bridge]()
    /// TEEN puts sizes back on things after its first ribbon.
    @State private var sizes = Sizes()

    var body: some View {
        ZStack {
            if bridges.indices.contains(s.stage) {
                StreamView(s: s, bridge: bridges[s.stage], total: bridges.count).id(s.stage)
            } else if s.level == .teen && s.stage == 1 && !ribbons.isEmpty {
                SizeBoard(s: s, round: sizes, total: ribbons.count + 1).id(s.stage)
            } else {
                let extra = s.level == .teen ? 1 : 0, index = s.stage - (s.stage > 0 ? extra : 0)
                if ribbons.indices.contains(index) { Workshop(s: s, ribbon: ribbons[index], total: ribbons.count + extra).id(s.stage) }
            }
        }
        // Lengths run from left to right, like the numbers on a ruler.
        .environment(\.layoutDirection, .leftToRight)
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            guard ribbons.isEmpty && bridges.isEmpty else { return }
            if s.level == .baby {
                bridges = Bridge.deal()
            } else {
                ribbons = DealHistory.dealFresh(key: "LENGTH_MEASURE:\(s.level.rawValue)",
                                                signature: { $0.map { "\($0.target)" }.joined(separator: ",") }) {
                    Ribbon.deal(level: s.level)
                }
            }
        }
    }
}

private struct Workshop: View {
    @ObservedObject var s: GameSession
    @State var ribbon: Ribbon
    let total: Int
    @State private var rulerFrom: Int?

    private let edge: CGFloat = 18

    var body: some View {
        GeometryReader { area in
            let room = area.size.height - 16 - (s.solved ? 0 : 56)
            VStack(spacing: 8) {
                if let order = ribbon.order {
                    ticket(order).frame(height: room * 0.44)
                } else {
                    bench.frame(height: room * 0.53)
                }
                board
                if !s.solved { buttons.frame(height: 48) }
            }
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: ribbon.task.question, source: ribbon.source, hint: true,
                    narration: [ribbon.order].compactMap { $0 })
        }
        .onRest(ribbon.cut, enabled: !s.solved, settled: settle)
    }

    private func move(to mm: Int) {
        guard !s.solved else { return }
        let before = ribbon.cut
        ribbon.moveCut(mm)
        if ribbon.cut != before { s.dismissHint() }
    }

    private func settle() {
        guard !s.solved else { return }
        if ribbon.settle() == true {
            s.answer(true, completionName: Length.text(ribbon.target))
        } else if let told = ribbon.told {
            s.reader.preview(told)
        }
    }

    private var buttons: some View {
        HStack(spacing: 60) {
            nudge("−", "קצת פחות", "cut-less") { move(to: ribbon.cut - ribbon.step) }
            nudge("+", "קצת יותר", "cut-more") { move(to: ribbon.cut + ribbon.step) }
        }
        .frame(maxWidth: .infinity)
    }

    private func nudge(_ sign: String, _ name: String, _ id: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(sign).font(.custom("Assistant-ExtraLight", size: 24).weight(.bold)).foregroundStyle(Color.ink)
                .frame(width: 56, height: 44).background(.white, in: RoundedRectangle(cornerRadius: 18))
                .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color(hex: "DFD5BF")))
        }
        .buttonStyle(.plain).accessibilityLabel(name).accessibilityIdentifier(id)
    }

    /// What the customer asked for.
    private func ticket(_ order: Reading) -> some View {
        GeometryReader { area in
            let side = min(area.size.height * 0.86, 240)
            HStack(spacing: 18) {
                ZStack {
                    if let image = Art.load("object_bouquet") { Image(uiImage: image).resizable().scaledToFit() }
                    if s.solved {
                        Canvas { ctx, size in
                            LengthArt.bow(CGPoint(x: size.width * 0.5, y: size.height * 0.7), size.width * 0.17, in: &ctx)
                        }
                    }
                }
                .frame(width: side, height: side)
                Button { s.reader.preview(order) } label: {
                    Text(order.text).font(.custom("Assistant-ExtraLight", size: 34).weight(.heavy)).foregroundStyle(Color.ink)
                        .lineLimit(1).fixedSize().environment(\.layoutDirection, .rightToLeft)
                        .padding(.horizontal, 18).padding(.vertical, 8)
                        .background(Color.paper, in: RoundedRectangle(cornerRadius: 16))
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(Color(hex: "D94F7A"), lineWidth: 3))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(order) })).accessibilityIdentifier("order")
            }
            .frame(width: area.size.width, height: area.size.height)
        }
        .background(Color(hex: "FBE6CF"), in: RoundedRectangle(cornerRadius: 24))
    }

    /// The things and the ruler that measures them.
    private var bench: some View {
        GeometryReader { area in
            let mm = (area.size.width - 2 * edge) / CGFloat(Length.ruler)
            Canvas { ctx, size in drawBench(size, mm: mm, in: &ctx) }
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 4).onChanged { value in
                    guard !s.solved else { return }
                    let from = rulerFrom ?? ribbon.rulerAt
                    rulerFrom = from
                    ribbon.moveRuler(from + Int((value.translation.width / mm).rounded()))
                }.onEnded { _ in rulerFrom = nil })
                .overlay(alignment: .bottom) {
                    if ribbon.shift > 0 && ribbon.rulerAt == 0 && !s.solved {
                        Text("↔ גררו את הסרגל").font(.custom("Assistant-ExtraLight", size: 13).weight(.bold)).foregroundStyle(Color.ink)
                            .padding(.horizontal, 8).background(Color.paper.opacity(0.92), in: RoundedRectangle(cornerRadius: 8))
                            .padding(.bottom, 3).allowsHitTesting(false)
                    }
                }
        }
        .background(Color(hex: "E6C79C")).clipShape(RoundedRectangle(cornerRadius: 24))
        .accessibilityElement()
        .accessibilityLabel(ribbon.things.map { "\($0.tool.rawValue) \(Length.text($0.length))" }.joined(separator: ", "))
        .accessibilityIdentifier("bench")
    }

    private func drawBench(_ size: CGSize, mm: CGFloat, in ctx: inout GraphicsContext) {
        let start = edge + CGFloat(ribbon.shift) * mm, rulerTop = size.height * 0.66, count = ribbon.things.count
        let height = min(size.height * 0.08, 16)
        let lane = size.height * (count > 1 ? 0.27 : 0.4), tall = min(lane * 0.8, 64)
        // The lowest thing lies just above the ruler, with room for the ribbon between them.
        let top = rulerTop - height * 1.8 - tall - lane * CGFloat(count - 1)
        for i in 0..<7 {
            LengthArt.line(CGPoint(x: 0, y: size.height * CGFloat(i) / 6.5), CGPoint(x: size.width, y: size.height * (CGFloat(i) + 0.15) / 6.5),
                           Color(hex: "704214").opacity(0.13), 2, in: &ctx)
        }
        for (i, thing) in ribbon.things.enumerated() {
            LengthArt.tool(thing.tool, CGRect(x: start, y: top + lane * CGFloat(i), width: CGFloat(thing.length) * mm, height: tall), in: &ctx)
        }
        // The ribbon is laid beside the thing, so the difference shows.
        if let laid = s.solved ? ribbon.target : ribbon.wrong {
            let gap = ribbon.task == .gap
            let from = gap ? start + CGFloat(ribbon.things[1].length) * mm : start
            LengthArt.ribbon(from, from + CGFloat(laid) * mm, gap ? top + lane + tall / 2 : rulerTop - height * 0.9, height, in: &ctx)
        }
        LengthArt.ruler(zero: edge + CGFloat(ribbon.rulerAt) * mm, top: rulerTop, height: size.height * 0.27, mm: mm, first: ribbon.firstMark,
                        step: min(ribbon.step, 5), font: min(24, max(12, size.width / 24)), in: &ctx)
        if s.hint {
            for x in [start] + ribbon.things.map({ start + CGFloat($0.length) * mm }) {
                LengthArt.guide(x, top, rulerTop + size.height * 0.12, in: &ctx)
            }
        }
    }

    /// The ribbon and the scissors, which follow the finger anywhere on the board.
    private var board: some View {
        GeometryReader { area in
            let mm = (area.size.width - 2 * edge) / CGFloat(Length.ruler)
            let shown = s.solved ? ribbon.target : ribbon.cut
            Canvas { ctx, size in drawBoard(size, mm: mm, shown: shown, in: &ctx) }
                .contentShape(Rectangle())
                .teaches("scissors", !s.solved) { size in
                    let at = CGPoint(x: edge + CGFloat(shown) * mm, y: size.height * 0.4)
                    return [at, CGPoint(x: at.x + size.width * 0.2, y: at.y), CGPoint(x: at.x - size.width * 0.1, y: at.y)]
                }
                .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                    move(to: Int(((value.location.x - edge) / mm).rounded()))
                })
        }
        .background(Color(hex: "3E8E7E")).clipShape(RoundedRectangle(cornerRadius: 24))
        .accessibilityElement().accessibilityLabel("סרט").accessibilityValue(Length.text(s.solved ? ribbon.target : ribbon.cut))
        .accessibilityAdjustableAction { direction in
            move(to: ribbon.cut + (direction == .increment ? ribbon.step : -ribbon.step))
        }
        .accessibilityIdentifier("ribbon")
    }

    private func drawBoard(_ size: CGSize, mm: CGFloat, shown: Int, in ctx: inout GraphicsContext) {
        let rulerTop = size.height * 0.6, high = min(size.height * 0.2, 40), middle = rulerTop - high * 0.75
        let x = edge + CGFloat(shown) * mm
        LengthArt.ribbon(0, x, middle, high, in: &ctx)
        // The part before zero is the holder of the roll.
        ctx.fill(Path(CGRect(x: 0, y: 0, width: edge - 1, height: size.height)), with: .color(Color(hex: "2B6558")))
        LengthArt.ruler(zero: edge, top: rulerTop, height: size.height * 0.32, mm: mm, first: 0, step: min(ribbon.step, 5),
                        font: min(24, max(12, size.width / 24)), in: &ctx)
        if !s.solved {
            LengthArt.line(CGPoint(x: x, y: middle - high * 0.8), CGPoint(x: x, y: rulerTop + size.height * 0.14), .white, 1.5, in: &ctx)
            LengthArt.scissors(CGPoint(x: x, y: middle - high * 0.35), min(size.height * 0.5, 92), in: &ctx)
        }
        if s.hint && ribbon.step == 10 {
            let radius = size.height * 0.13, middle = CGPoint(x: edge + CGFloat(ribbon.target) * mm, y: rulerTop + size.height * 0.2)
            ctx.fill(LengthArt.circle(middle, radius), with: .color(Color(hex: "FFC94A").opacity(0.4)))
        }
    }
}

/// An animal wants to cross a stream, and one plank is long enough.
private struct StreamView: View {
    @ObservedObject var s: GameSession
    let bridge: Bridge
    let total: Int
    @State private var missed: Int?
    @State private var missedAt = Date.distantPast
    @State private var leftAt: Date?
    @State private var held: Int?
    @State private var drag = CGSize.zero

    private let share: CGFloat = 0.46

    var body: some View {
        VStack(spacing: 10) {
            TimelineView(.animation(minimumInterval: 1 / 30, paused: missed == nil && !s.solved)) { time in
                GeometryReader { area in scene(area.size, at: time.date) }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .accessibilityElement(children: .contain).accessibilityIdentifier("stream")
            if !s.solved { pile.zIndex(1) }
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: Bridge.question, source: "גררו קרש אל הנחל", hint: true)
            s.onNumber = { index in
                if bridge.planks.indices.contains(index) { lay(index) }
            }
        }
    }

    private func lay(_ plank: Int) {
        guard !s.solved else { return }
        if plank == bridge.target {
            missed = nil
            leftAt = Date()
            s.answer(true)
        } else {
            missed = plank
            missedAt = Date()
            s.answer(false, completionName: nil, missName: Length.tooShort)
        }
    }

    private func scene(_ size: CGSize, at date: Date) -> some View {
        let gap = size.width * share, ground = size.height * 0.62, thick = min(size.height * 0.07, 26)
        let side = min(size.height * 0.34, size.width * 0.2, 130)
        let walk: CGFloat = !s.solved ? 0 : leftAt.map { min(max(CGFloat(date.timeIntervalSince($0) - 0.3) / 2.6, 0), 1) } ?? 1
        let bob = walk > 0.01 && walk < 0.99 ? abs(sin(walk * 26)) : 0
        let up = walk > 0.18 && walk < 0.82 ? thick * 0.5 : 0
        return ZStack {
            Canvas { ctx, size in
                LengthArt.stream(size, gap: gap, ground: ground, in: &ctx)
                let age = CGFloat(date.timeIntervalSince(missedAt)) / 1.1
                if s.solved {
                    let width = gap * bridge.planks[bridge.target]
                    LengthArt.plank(CGRect(x: (size.width - width) / 2, y: ground - thick * 0.6, width: width, height: thick), bridge.target, in: &ctx)
                } else if let missed, age < 1 {
                    // A short plank hangs over the water for a moment and then drops into it.
                    let drop = max(0, (age - 0.3) / 0.7)
                    LengthArt.plank(CGRect(x: (size.width - gap) / 2 - 4, y: ground - thick * 0.6 + drop * drop * size.height * 0.45,
                                           width: gap * bridge.planks[missed], height: thick), missed, in: &ctx)
                }
            }
            if let image = Art.load(Bridge.friends[s.stage % Bridge.friends.count]) {
                Image(uiImage: image).resizable().scaledToFit().frame(width: side, height: side).scaleEffect(x: -1)
                    .position(x: (size.width - gap) / 4 + (size.width + gap) / 2 * walk, y: ground - side * 0.44 - up - side * 0.08 * bob)
            }
        }
    }

    private var pile: some View {
        GeometryReader { area in
            VStack(spacing: 6) {
                ForEach(bridge.planks.indices, id: \.self) { card($0, width: area.size.width * share * bridge.planks[$0]) }
            }
            .frame(width: area.size.width, height: area.size.height)
        }
        .frame(height: CGFloat(bridge.planks.count) * 58 + 10)
        .background(Color(hex: "E8D8BC"), in: RoundedRectangle(cornerRadius: 20))
    }

    private func card(_ index: Int, width: CGFloat) -> some View {
        let lit = s.hint && index == bridge.target
        let movement = DragGesture(minimumDistance: 6).onChanged { value in
            held = index
            drag = value.translation
        }.onEnded { value in
            held = nil
            drag = .zero
            if value.translation.height < -52 { lay(index) }
        }
        return Button { lay(index) } label: {
            Canvas { ctx, size in LengthArt.plank(CGRect(origin: .zero, size: size), index, in: &ctx) }
                .frame(width: width, height: 28).frame(width: width + 16, height: 52)
                .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(lit ? Color(hex: "E79D13") : .clear, lineWidth: 4))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement)))
        .teaches("card", !s.solved, (0.5, 0.5), (0.5, -2)).offset(held == index ? drag : .zero).zIndex(held == index ? 1 : 0)
        .accessibilityLabel("קרש \(index + 1)").accessibilityIdentifier("plank-\(index)")
    }
}

/// The drawings match Compose.
private enum LengthArt {
    static func circle(_ at: CGPoint, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: at.x - radius, y: at.y - radius, width: radius * 2, height: radius * 2))
    }

    static func line(_ from: CGPoint, _ to: CGPoint, _ color: Color, _ width: CGFloat, in ctx: inout GraphicsContext) {
        var path = Path()
        path.move(to: from)
        path.addLine(to: to)
        ctx.stroke(path, with: .color(color), lineWidth: width)
    }

    static func guide(_ x: CGFloat, _ from: CGFloat, _ to: CGFloat, in ctx: inout GraphicsContext) {
        var path = Path()
        path.move(to: CGPoint(x: x, y: from))
        path.addLine(to: CGPoint(x: x, y: to))
        ctx.stroke(path, with: .color(Color(hex: "E0672C")), style: StrokeStyle(lineWidth: 2.5, dash: [7, 5]))
    }

    static func tool(_ tool: Tool, _ area: CGRect, in ctx: inout GraphicsContext) {
        let x = area.minX, y = area.minY, w = area.width, h = area.height
        func box(_ color: String, _ left: CGFloat, _ top: CGFloat, _ width: CGFloat, _ height: CGFloat, corner: CGFloat = 0) {
            ctx.fill(Path(roundedRect: CGRect(x: x + left, y: y + h * top, width: width, height: h * height), cornerRadius: h * corner),
                     with: .color(Color(hex: color)))
        }
        func shape(_ color: String, _ points: [(CGFloat, CGFloat)]) {
            var path = Path()
            path.addLines(points.map { CGPoint(x: x + $0.0, y: y + h * $0.1) })
            path.closeSubpath()
            ctx.fill(path, with: .color(Color(hex: color)))
        }
        switch tool {
        case .pencil:
            box("EF8E9B", 0, 0.2, h * 0.5, 0.6, corner: 0.15)
            box("B9C2CC", h * 0.35, 0.2, h * 0.3, 0.6)
            box("F4B53A", h * 0.65, 0.2, w - h * 1.65, 0.6)
            box("FFD36B", h * 0.65, 0.38, w - h * 1.65, 0.2)
            shape("F1D3A6", [(w - h, 0.2), (w, 0.5), (w - h, 0.8)])
            shape("39434E", [(w - h * 0.36, 0.39), (w, 0.5), (w - h * 0.36, 0.61)])
        case .brush:
            box("3F8FC4", 0, 0.34, w - h * 1.3, 0.32, corner: 0.16)
            box("B9C2CC", w - h * 1.6, 0.26, h * 0.6, 0.48, corner: 0.05)
            var hair = Path()
            hair.move(to: CGPoint(x: x + w - h, y: y + h * 0.24))
            hair.addQuadCurve(to: CGPoint(x: x + w, y: y + h * 0.5), control: CGPoint(x: x + w - h * 0.4, y: y + h * 0.1))
            hair.addQuadCurve(to: CGPoint(x: x + w - h, y: y + h * 0.76), control: CGPoint(x: x + w - h * 0.4, y: y + h * 0.9))
            hair.closeSubpath()
            ctx.fill(hair, with: .color(Color(hex: "D9533F")))
        case .key:
            ctx.stroke(circle(CGPoint(x: x + h * 0.45, y: y + h * 0.5), h * 0.36), with: .color(Color(hex: "E0A92E")), lineWidth: h * 0.18)
            box("E0A92E", h * 0.85, 0.41, w - h * 0.85, 0.18)
            box("E0A92E", w - h * 0.2, 0.5, h * 0.2, 0.36)
            box("E0A92E", w - h * 0.62, 0.5, h * 0.2, 0.28)
        case .nail:
            box("7F8A96", 0, 0.16, h * 0.2, 0.68, corner: 0.06)
            box("A9B3BE", h * 0.2, 0.36, w - h * 0.7, 0.28)
            shape("A9B3BE", [(w - h * 0.51, 0.36), (w, 0.5), (w - h * 0.51, 0.64)])
        case .spoon:
            box("B57A48", 0, 0.4, w - h * 0.9, 0.2, corner: 0.1)
            ctx.fill(Path(ellipseIn: CGRect(x: x + w - h * 1.4, y: y + h * 0.1, width: h * 1.4, height: h * 0.8)), with: .color(Color(hex: "B57A48")))
            ctx.fill(Path(ellipseIn: CGRect(x: x + w - h * 1.18, y: y + h * 0.24, width: h, height: h * 0.52)), with: .color(Color(hex: "94602F")))
        }
    }

    /// A ruler whose first mark, `first` cm, is at `zero`. `mm` is the width of a millimeter, and `step` is the finest mark.
    static func ruler(zero: CGFloat, top: CGFloat, height: CGFloat, mm: CGFloat, first: Int, step: Int, font: CGFloat, in ctx: inout GraphicsContext) {
        let end = zero + CGFloat(Length.ruler + 3) * mm, left = zero - 3 * mm
        var wood = Path()
        wood.move(to: CGPoint(x: left, y: top))
        wood.addLine(to: CGPoint(x: end, y: top))
        wood.addLine(to: CGPoint(x: end, y: top + height))
        wood.addLine(to: CGPoint(x: left, y: top + height))
        if first > 0 {
            wood.addLine(to: CGPoint(x: left + mm * 2, y: top + height * 0.72))
            wood.addLine(to: CGPoint(x: left - mm * 1.5, y: top + height * 0.5))
            wood.addLine(to: CGPoint(x: left + mm * 1.5, y: top + height * 0.25))
        }
        wood.closeSubpath()
        ctx.fill(wood, with: .linearGradient(Gradient(colors: [Color(hex: "FFE9A8"), Color(hex: "F2C75B")]),
                                             startPoint: CGPoint(x: 0, y: top), endPoint: CGPoint(x: 0, y: top + height)))
        for at in stride(from: 0, through: Length.ruler, by: step) {
            let x = zero + CGFloat(at) * mm, whole = at % 10 == 0
            let mark: CGFloat = whole ? 0.42 : at % 5 == 0 ? 0.3 : 0.18
            line(CGPoint(x: x, y: top), CGPoint(x: x, y: top + height * mark), Color(hex: "5E4A1B"), mm * (whole ? 0.55 : 0.4), in: &ctx)
            if whole {
                ctx.draw(Text("\(first + at / 10)").font(.custom("Assistant-ExtraLight", size: font).weight(.bold)).foregroundColor(Color(hex: "4A3810")),
                         at: CGPoint(x: x, y: top + height * 0.44), anchor: .top)
            }
        }
    }

    static func ribbon(_ from: CGFloat, _ to: CGFloat, _ y: CGFloat, _ height: CGFloat, in ctx: inout GraphicsContext) {
        ctx.fill(Path(CGRect(x: from, y: y - height / 2, width: to - from, height: height)), with: .color(Color(hex: "D94F7A")))
        ctx.fill(Path(CGRect(x: from, y: y - height * 0.14, width: to - from, height: height * 0.28)), with: .color(Color(hex: "F58FAE")))
    }

    static func scissors(_ at: CGPoint, _ side: CGFloat, in ctx: inout GraphicsContext) {
        // The blades point down and meet on the line of the cut.
        for way: CGFloat in [-1, 1] {
            line(CGPoint(x: at.x - way * side * 0.05, y: at.y + side * 0.45), CGPoint(x: at.x + way * side * 0.14, y: at.y - side * 0.3),
                 Color(hex: "AEB9C5"), side * 0.09, in: &ctx)
            ctx.stroke(circle(CGPoint(x: at.x + way * side * 0.19, y: at.y - side * 0.46), side * 0.15), with: .color(Color(hex: "2E7FB8")),
                       lineWidth: side * 0.09)
        }
        ctx.fill(circle(CGPoint(x: at.x, y: at.y - side * 0.08), side * 0.045), with: .color(Color(hex: "39434E")))
    }

    static func bow(_ at: CGPoint, _ side: CGFloat, in ctx: inout GraphicsContext) {
        for way: CGFloat in [-1, 1] {
            let left = way < 0 ? -side * 1.1 : side * 0.1
            ctx.fill(Path(ellipseIn: CGRect(x: at.x + left, y: at.y - side * 0.45, width: side, height: side * 0.8)), with: .color(Color(hex: "D94F7A")))
            line(at, CGPoint(x: at.x + way * side * 0.7, y: at.y + side * 1.2), Color(hex: "D94F7A"), side * 0.25, in: &ctx)
        }
        ctx.fill(circle(at, side * 0.26), with: .color(Color(hex: "F58FAE")))
    }

    static func plank(_ area: CGRect, _ index: Int, in ctx: inout GraphicsContext) {
        ctx.fill(Path(roundedRect: area, cornerRadius: area.height * 0.15), with: .color(Color(hex: ["C98A52", "B8704A", "D9A860"][index % 3])))
        for i in 1...2 {
            let y = area.minY + area.height * CGFloat(i) / 3
            line(CGPoint(x: area.minX + area.width * 0.04, y: y), CGPoint(x: area.minX + area.width * 0.96, y: y),
                 Color(hex: "3A2414").opacity(0.33), area.height * 0.06, in: &ctx)
        }
        for x: CGFloat in [0.05, 0.95] {
            ctx.fill(circle(CGPoint(x: area.minX + area.width * x, y: area.midY), area.height * 0.09), with: .color(Color(hex: "6B4A2E")))
        }
    }

    /// A stream between two banks. The grass is at `ground`, and the gap is `gap` wide around the middle.
    static func stream(_ size: CGSize, gap: CGFloat, ground: CGFloat, in ctx: inout GraphicsContext) {
        let w = size.width, h = size.height
        ctx.fill(Path(CGRect(x: 0, y: 0, width: w, height: h)), with: .linearGradient(
            Gradient(colors: [Color(hex: "BDE7F8"), Color(hex: "F2FBF0")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: ground)))
        ctx.fill(circle(CGPoint(x: w * 0.86, y: h * 0.16), min(w, h) * 0.09), with: .color(Color(hex: "FFE27A")))
        ctx.fill(Path(ellipseIn: CGRect(x: -w * 0.1, y: ground - h * 0.2, width: w * 0.7, height: h * 0.6)), with: .color(Color(hex: "C5E0B0")))
        ctx.fill(Path(ellipseIn: CGRect(x: w * 0.4, y: ground - h * 0.14, width: w * 0.75, height: h * 0.5)), with: .color(Color(hex: "B3D59B")))
        let water = ground + h * 0.08
        ctx.fill(Path(CGRect(x: 0, y: water, width: w, height: h - water)), with: .linearGradient(
            Gradient(colors: [Color(hex: "6FC1E8"), Color(hex: "2E86BE")]), startPoint: CGPoint(x: 0, y: water), endPoint: CGPoint(x: 0, y: h)))
        for i in 0..<5 {
            let x = w / 2 - gap * 0.42 + gap * 0.17 * CGFloat(i), y = ground + h * (0.18 + 0.07 * CGFloat(i % 3))
            var wave = Path()
            wave.move(to: CGPoint(x: x, y: y))
            wave.addQuadCurve(to: CGPoint(x: x + gap * 0.14, y: y), control: CGPoint(x: x + gap * 0.07, y: y + h * 0.03))
            ctx.stroke(wave, with: .color(.white.opacity(0.6)), lineWidth: h * 0.008)
        }
        let bank = (w - gap) / 2
        for from in [0, (w + gap) / 2] {
            ctx.fill(Path(CGRect(x: from, y: ground, width: bank, height: h - ground)), with: .color(Color(hex: "A9774B")))
            ctx.fill(Path(CGRect(x: from, y: ground, width: bank, height: h * 0.07)), with: .color(Color(hex: "6FB155")))
        }
    }
}
