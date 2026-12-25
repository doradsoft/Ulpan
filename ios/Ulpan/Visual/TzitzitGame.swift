import SwiftUI

/// What hangs on the line. Only a garment with four corners needs ציצית. Keep in sync with Compose.
enum TzitzitGarment: String, CaseIterable {
    case katan = "טלית קטן", gadol = "טלית גדול", scarf = "מטפחת", cape = "גלימה", shirt = "חולצה"

    var needs: Bool { self == .katan || self == .gadol }
    var reason: String { self == .scarf ? "רק שלוש כנפות" : "אין לה כנפות" }
    var picture: String { "garment_\(self)" }
}

/// A corner of a garment on the line, from the top left.
struct TzitzitCorner: Hashable {
    let garment: TzitzitGarment
    let index: Int
}

/// Garments on a line. A tassel goes on every corner of what has four of them.
struct TzitzitLine {
    static let question = "למי צריך ציצית?", done = "ארבע כנפות!", tzitzit = "ציצית"

    let garments: [TzitzitGarment]
    private(set) var corners = Set<TzitzitCorner>()

    init(_ garments: [TzitzitGarment]) { self.garments = garments.shuffled() }

    mutating func hang(_ corner: TzitzitCorner) -> Bool? {
        guard !corners.contains(corner) else { return nil }
        guard corner.garment.needs else { return false }
        corners.insert(corner)
        return corners.count == garments.filter(\.needs).count * 4 ? true : nil
    }
}

/// Strings through the hole of one corner. Every string is folded, so four of them hang as eight. Then the first knot is tied.
struct TzitzitThreads {
    static let question = "משחילים חוטים", done = "שמונה חוטים!", thread = "חוט", tooMany = "יותר מדיי", missing = "חסר חוט", knot = "קשרו"
    static let need = 4

    private(set) var strings = 0

    /// Returns false when there are enough strings.
    mutating func put() -> Bool? {
        guard strings < Self.need else { return false }
        strings += 1
        return nil
    }

    func tie() -> Bool { strings == Self.need }
}

/// How many times the long string goes around between the five knots, by custom.
enum TzitzitWinding: String, CaseIterable {
    case ashkenaz = "מנהג אשכנז", sepharad = "מנהג ספרד"

    var turns: [Int] { self == .ashkenaz ? [7, 8, 11, 13] : [10, 5, 6, 5] }
}

/// The long string goes around the others, and a knot closes every group, from group `from` until `to`.
struct TzitzitTying {
    static let question = "כורכים וקושרים", done = "ציצית כשרה!", missing = "חסרה כריכה"

    let winding: TzitzitWinding
    let to: Int
    private(set) var group: Int
    private(set) var turns = 0

    init(_ winding: TzitzitWinding, from: Int, to: Int) {
        self.winding = winding
        self.to = to
        group = from
    }

    /// The turns that the open group needs.
    var need: Int { group < to ? winding.turns[group] : 0 }

    /// One turn around the strings. One too many opens the group again.
    mutating func wind() -> Bool? {
        guard group < to else { return nil }
        if turns == need {
            turns = 0
            return false
        }
        turns += 1
        return nil
    }

    mutating func tie() -> Bool? {
        guard group < to else { return nil }
        if turns < need { return false }
        turns = 0
        group += 1
        return group == to ? true : nil
    }
}

/// Something on the ציצית with a number. The word, the strings and the knots make 613.
enum TzitzitPart: String, CaseIterable {
    case word = "ציצית", strings = "חוטים", knots = "קשרים", corners = "כנפות", turns = "כריכות"

    var number: Int {
        switch self {
        case .word: 600
        case .strings: 8
        case .knots: 5
        case .corners: 4
        case .turns: 39
        }
    }
    var counts: Bool { self != .corners && self != .turns }
}

/// What Rashi counts on the ציצית until it is 613, like the commandments.
struct TzitzitSum {
    static let question = "איפה המצוות?", done = "תרי״ג מצוות!", notCounted = "לא בחשבון"

    let parts = TzitzitPart.allCases.shuffled()
    private(set) var found = [TzitzitPart]()

    mutating func add(_ part: TzitzitPart) -> Bool? {
        guard !found.contains(part) else { return nil }
        guard part.counts else { return false }
        found.append(part)
        return found.count == 3 ? true : nil
    }
}

/// A garment to put on, and how its blessing ends.
enum TzitzitWrap: String, CaseIterable {
    case katan = "על מצוות ציצית", gadol = "להתעטף בציצית"

    var garment: TzitzitGarment { self == .katan ? .katan : .gadol }
}

/// The sun is pulled up until blue and white can be told apart, and then every garment gets its blessing.
struct TzitzitDawn {
    static let question = "מתי מברכים?", whichWords = "איזו ברכה עכשיו?", done = "בוקר טוב!", bless = "מברכים", dark = "עדיין חשוך"
    static let seen = 0.5

    let wraps: [TzitzitWrap] = Bool.random() ? [.katan, .gadol] : [.gadol, .katan]
    private(set) var light = 0.0
    private(set) var morning = false
    private(set) var given = Set<TzitzitWrap>()

    mutating func rise(_ by: Double) { if !morning { light = min(1, max(0, light + by)) } }

    mutating func bless() -> Bool? {
        guard !morning else { return nil }
        guard light >= Self.seen else { return false }
        morning = true
        return nil
    }

    mutating func give(_ words: TzitzitWrap, to wrap: TzitzitWrap) -> Bool? {
        guard morning, !given.contains(words) else { return nil }
        guard words == wrap else { return false }
        given.insert(words)
        return given.count == TzitzitWrap.allCases.count ? true : nil
    }
}

/// The state of one corner: the lengths of its ends, and how many thumbs the hole is from the edge.
enum TzitzitState: CaseIterable {
    case whole, short, torn, three, far, edge

    var fit: Bool { self == .whole || self == .short }
    var ends: [CGFloat] {
        switch self {
        case .short: [1, 1, 1, 0.55, 1, 1, 1, 1]
        case .torn: [1, 1, 1, 0.03, 0.03, 1, 1, 1]
        case .three: Array(repeating: 1, count: 6)
        default: Array(repeating: 1, count: 8)
        }
    }
    var hole: CGFloat { self == .far ? 4.2 : self == .edge ? 0.2 : 2 }
}

/// Four corners of one garment, close up. Every one that is not fit is found.
struct TzitzitCheck {
    static let question = "איפה הציצית פסולה?", fit = "היא כשרה", done = "בדקנו הכול!"

    let corners: [TzitzitState]
    private(set) var found = Set<Int>()

    /// One or two corners that are not fit, and always one with a short end, which is still fit.
    init() {
        let bad = TzitzitState.allCases.filter { !$0.fit }.shuffled().prefix(Int.random(in: 1...2))
        corners = (Array(bad) + [.short] + Array(repeating: .whole, count: 3 - bad.count)).shuffled()
    }

    mutating func pick(_ index: Int) -> Bool? {
        guard !found.contains(index) else { return nil }
        guard !corners[index].fit else { return false }
        found.insert(index)
        return found.count == corners.filter { !$0.fit }.count ? true : nil
    }
}

/// The last knot is pulled until the windings are a third of the tassel and the loose strings are two thirds.
struct TzitzitThird {
    static let question = "עד איפה כורכים?", done = "שליש ושני שלישים!", shorter = "פחות כריכות", longer = "יותר כריכות"

    /// How much of the tassel is wound.
    private(set) var part: CGFloat = Bool.random() ? 0.72 : 0.12

    var miss: String { part > 1 / 3 ? Self.shorter : Self.longer }
    mutating func pull(to new: CGFloat) { part = min(0.9, max(0.08, new)) }
    func rest() -> Bool { abs(part - 1 / 3) < 0.045 }
}

enum TzitzitTask {
    case line(TzitzitLine), threads(TzitzitThreads), tying(TzitzitTying), sum(TzitzitSum), dawn(TzitzitDawn), check(TzitzitCheck), third(TzitzitThird), tekhelet(Tekhelet)

    var key: String {
        switch self {
        case .line(let round): round.garments.map(\.rawValue).sorted().joined(separator: ",")
        case .threads: "threads"
        case .tying(let round): "\(round.winding)\(round.group)"
        case .sum(let round): "\(round.parts)"
        case .dawn(let round): "\(round.wraps)"
        case .check(let round): "\(round.corners)"
        case .third(let round): "\(round.part)"
        case .tekhelet: "tekhelet"
        }
    }

    static func deal(level: Level) -> [TzitzitTask] {
        switch level {
        case .baby, .little:
            let rest = [TzitzitGarment.scarf, .cape, .shirt].shuffled()
            return [.line(TzitzitLine([.katan, rest[0]])), .threads(TzitzitThreads()), .line(TzitzitLine([.gadol, .katan, rest[1], rest[2]]))]
        case .big: return [.dawn(TzitzitDawn()), .tying(TzitzitTying(.ashkenaz, from: 0, to: 2)), .tekhelet(Tekhelet(teen: false)), .sum(TzitzitSum())]
        case .teen:
            let white = Bool.random() ? TzitzitTying(.sepharad, from: 0, to: 4) : TzitzitTying(.ashkenaz, from: 2, to: 4)
            return [.check(TzitzitCheck()), .tying(white), .third(TzitzitThird()), .check(TzitzitCheck()), .tekhelet(Tekhelet(teen: true))]
        }
    }
}

struct TzitzitGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [TzitzitTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "TZITZIT:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    TzitzitTask.deal(level: s.level)
                }
            }
        }
    }

    // Dragging needs left to right, so the boards put their rows in the Hebrew order by themselves.
    @ViewBuilder private func board(_ task: TzitzitTask) -> some View {
        switch task {
        case .line(let round): TzitzitLineBoard(s: s, round: round, total: rounds.count)
        case .threads(let round): TzitzitThreadsBoard(s: s, round: round, total: rounds.count)
        case .tying(let round): TzitzitTyingBoard(s: s, round: round, total: rounds.count)
        case .sum(let round): TzitzitSumBoard(s: s, round: round, total: rounds.count)
        case .dawn(let round): TzitzitDawnBoard(s: s, round: round, total: rounds.count)
        case .check(let round): TzitzitCheckBoard(s: s, round: round, total: rounds.count)
        case .third(let round): TzitzitThirdBoard(s: s, round: round, total: rounds.count)
        case .tekhelet(let round): TekheletBoard(s: s, round: round, total: rounds.count)
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private func say(_ text: String) -> Reading { Reading.lookup(text) ?? Reading(text, "") }
private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

private let sky = LinearGradient(colors: [Color(hex: "7FA9DC"), Color(hex: "5B7FB8")], startPoint: .top, endPoint: .bottom)

/// Draws strings, knots and cloth.
enum TzitzitArt {
    static let light = Color(hex: "FFFDF4"), shade = Color(hex: "B4AA94")

    static func string(_ path: Path, _ width: CGFloat, _ color: Color = light, in ctx: inout GraphicsContext) {
        ctx.stroke(path, with: .color(shade), style: StrokeStyle(lineWidth: width * 1.5, lineCap: .round))
        ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    static func line(_ a: CGPoint, _ b: CGPoint, _ width: CGFloat, _ color: Color, in ctx: inout GraphicsContext) {
        ctx.stroke(Path { $0.addLines([a, b]) }, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    static func knot(_ at: CGPoint, _ wide: CGFloat, in ctx: inout GraphicsContext) {
        ctx.fill(Path(ellipseIn: CGRect(x: at.x - wide * 0.8, y: at.y - wide * 0.42, width: wide * 1.6, height: wide * 0.84)), with: .color(shade))
        ctx.fill(Path(ellipseIn: CGRect(x: at.x - wide * 0.7, y: at.y - wide * 0.33, width: wide * 1.4, height: wide * 0.6)), with: .color(light))
        for x in [CGFloat(-0.32), 0, 0.32] {
            line(CGPoint(x: at.x + wide * (x - 0.14), y: at.y + wide * 0.16), CGPoint(x: at.x + wide * (x + 0.14), y: at.y - wide * 0.22), wide * 0.07, shade, in: &ctx)
        }
    }

    /// A tassel that hangs from `at`: windings and five knots on its first `third`, and loose `ends` after them.
    static func tassel(_ at: CGPoint, _ height: CGFloat, third: CGFloat = 1 / 3, ends: [CGFloat] = Array(repeating: 1, count: 8), wide given: CGFloat? = nil, sway: CGFloat = 0, in ctx: inout GraphicsContext) {
        let wide = given ?? height * 0.075, low = at.y + height * third
        for (i, part) in ends.enumerated() {
            let place = CGFloat(i) - CGFloat(ends.count - 1) / 2, x = at.x + place * wide * 0.13, y = low - wide * 0.2, long = (at.y + height - low) * part, way = place * wide * 0.46
            string(Path { path in
                path.move(to: CGPoint(x: x, y: y))
                path.addCurve(to: CGPoint(x: x + way + sway * 1.6, y: y + long), control1: CGPoint(x: x + way * 0.6, y: y + long * 0.35), control2: CGPoint(x: x + way * 1.2 + sway, y: y + long * 0.6))
            }, wide * 0.16, in: &ctx)
        }
        ctx.fill(Path(roundedRect: CGRect(x: at.x - wide / 2, y: at.y, width: wide, height: low - at.y), cornerRadius: wide * 0.3), with: .color(shade))
        let step = (low - at.y) / 24
        for i in 0..<24 {
            line(CGPoint(x: at.x - wide * 0.46, y: at.y + step * (CGFloat(i) + 0.7)), CGPoint(x: at.x + wide * 0.46, y: at.y + step * (CGFloat(i) + 0.25)), step * 0.62, light, in: &ctx)
        }
        for i in 0..<5 { knot(CGPoint(x: at.x, y: at.y + (low - at.y) * CGFloat(i) / 4), wide, in: &ctx) }
    }

    /// The corner of a white garment, with its hole.
    static func cloth(_ size: CGSize, _ bottom: CGFloat, _ hole: CGPoint, _ radius: CGFloat, in ctx: inout GraphicsContext) {
        ctx.fill(Path(CGRect(x: 0, y: 0, width: size.width, height: bottom + 3)), with: .color(Color(hex: "B9B1A0")))
        ctx.fill(Path(CGRect(x: 0, y: 0, width: size.width, height: bottom)), with: .color(Color(hex: "FFFDF6")))
        for (x, wide) in [(CGFloat(0.06), CGFloat(0.05)), (0.14, 0.018), (0.18, 0.018)] {
            ctx.fill(Path(CGRect(x: size.width * x, y: 0, width: size.width * wide, height: bottom)), with: .color(Color(hex: "26324F")))
        }
        for (r, hex) in [(radius * 1.45, "B9B1A0"), (radius, "5C5470")] { ctx.fill(Path(ellipseIn: CGRect(x: hole.x - r, y: hole.y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: hex))) }
    }
}

/// The button that ties a knot.
private struct TzitzitKnotButton: View {
    @ObservedObject var s: GameSession
    let lit: Bool
    let tie: () -> Void

    var body: some View {
        Button(action: tie) {
            VStack(spacing: 0) {
                Canvas { ctx, size in
                    let wide = size.height * 0.62, middle = CGPoint(x: size.width / 2, y: size.height / 2)
                    for side in [CGFloat(-1), 1] {
                        for up in [CGFloat(-1), 1] {
                            TzitzitArt.string(Path { $0.addLines([middle, CGPoint(x: middle.x + side * wide * (up < 0 ? 0.35 : 0.8), y: middle.y + up * size.height * 0.45)]) }, wide * 0.12, in: &ctx)
                        }
                    }
                    TzitzitArt.knot(middle, wide, in: &ctx)
                }
                label(TzitzitThreads.knot, 20)
            }
            .padding(6).frame(width: 150, height: 100).background(.white, in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(TzitzitThreads.knot) })).accessibilityLabel(TzitzitThreads.knot).accessibilityIdentifier("tie")
    }
}

// MARK: - The line

private struct TzitzitLineBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitLine
    let total: Int
    @State private var over: TzitzitCorner?
    @State private var shake: CGFloat = 0
    @State private var frames = [TzitzitCorner: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in
                let count = round.garments.count, columns = area.size.width > 620 ? count : count == 2 ? 1 : 2, rows = count / columns, h = area.size.height / CGFloat(rows)
                let side = max(1, min(area.size.width / CGFloat(columns) * 0.88, h * 0.8))
                ZStack(alignment: .topLeading) {
                    Canvas { ctx, size in ropes(size, rows, in: &ctx) }
                    ForEach(round.garments.indices, id: \.self) { i in
                        garment(round.garments[i], side).position(x: area.size.width * (CGFloat(i % columns) + 0.5) / CGFloat(columns), y: h * (CGFloat(i / columns) + 0.05) + side / 2)
                    }
                }
            }
            .background(LinearGradient(colors: [Color(hex: "8FD3F4"), Color(hex: "E3F6FD")], startPoint: .top, endPoint: .bottom)).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: [0], height: 106, narrow: 3, paper: { _ in Color(hex: "7FA9DC") }, space: "line", name: { _ in TzitzitLine.tzitzit }, shown: { _ in true }, lit: { _ in false }, shake: { _ in shake },
                           hover: { point in over = point.flatMap(under) }, drop: { _, point in if let corner = under(point) { give(corner) } }, tap: { _ in s.reader.preview(TzitzitLine.tzitzit) }) { _ in
                    Canvas { ctx, size in TzitzitArt.tassel(CGPoint(x: size.width / 2, y: size.height * 0.08), size.height * 0.86, in: &ctx) }.background(Color(hex: "7FA9DC"))
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "line")
        .onAppear { s.begin(total: total, question: TzitzitLine.question, source: "בגד של ארבע כנפות", hint: true) }
    }

    private func under(_ point: CGPoint) -> TzitzitCorner? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ corner: TzitzitCorner) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.hang(corner)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? TzitzitLine.done : nil, missName: corner.garment.reason) } else { s.reader.preview(corner.garment.rawValue) }
    }

    private func garment(_ garment: TzitzitGarment, _ side: CGFloat) -> some View {
        ZStack {
            art(garment.picture)
            TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                Canvas { ctx, size in tassels(garment, size, moment(time.date), in: &ctx) }
            }
            // The tassels of the lower corners hang below the garment.
            .frame(width: side, height: side * 1.4).offset(y: side * 0.2)
            VStack(spacing: 0) {
                ForEach(0..<2, id: \.self) { y in
                    HStack(spacing: 0) {
                        ForEach(0..<2, id: \.self) { x in
                            let corner = TzitzitCorner(garment: garment, index: y * 2 + x)
                            Button { give(corner) } label: { Color.clear.contentShape(Rectangle()) }.buttonStyle(AnswerStyle(preview: { s.reader.preview(garment.rawValue) }))
                                .modifier(Placed(space: "line") { frames[corner] = $0 }).accessibilityLabel(garment.rawValue).accessibilityIdentifier("corner-\(garment)-\(corner.index)")
                        }
                    }
                }
            }
        }
        .frame(width: side, height: side)
    }

    private func tassels(_ garment: TzitzitGarment, _ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        let side = size.width, out = garment == .gadol ? CGPoint(x: 0.045, y: 0.22) : CGPoint(x: 0.13, y: 0.11)
        for i in 0..<4 {
            let corner = TzitzitCorner(garment: garment, index: i), at = CGPoint(x: side * (i % 2 == 0 ? out.x + 0.05 : 0.95 - out.x), y: side * (i < 2 ? out.y + 0.03 : 0.95 - out.y))
            if round.corners.contains(corner) || (s.solved && garment.needs) {
                TzitzitArt.tassel(at, side * 0.3, sway: CGFloat(sin(clock * 2 + Double(i))) * 3, in: &ctx)
            } else if over == corner || (s.hint && garment.needs) {
                let r = side * 0.11
                ctx.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "FFC23C").opacity(0.67)))
            }
        }
    }

    private func ropes(_ size: CGSize, _ rows: Int, in ctx: inout GraphicsContext) {
        ctx.fill(Path(ellipseIn: CGRect(x: -size.width * 0.2, y: size.height * 0.86, width: size.width * 1.4, height: size.height * 0.4)), with: .color(Color(hex: "8CC56A")))
        for row in 0..<rows {
            let y = size.height * (CGFloat(row) + 0.055) / CGFloat(rows)
            ctx.stroke(Path { path in
                path.move(to: CGPoint(x: 0, y: y - 6))
                path.addQuadCurve(to: CGPoint(x: size.width, y: y - 6), control: CGPoint(x: size.width / 2, y: y + 10))
            }, with: .color(Color(hex: "7A5233")), lineWidth: 3)
        }
    }
}

// MARK: - The strings

private struct TzitzitThreadsBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitThreads
    let total: Int
    @State private var over = false
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    var body: some View {
        VStack(spacing: 10) {
            Button(action: put) {
                TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(size, moment(time.date), in: &ctx) } }
                    .background(sky).clipShape(RoundedRectangle(cornerRadius: 24)).contentShape(Rectangle())
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(TzitzitThreads.thread) })).modifier(Placed(space: "threads") { frame = $0 })
            .accessibilityLabel(TzitzitThreads.thread).accessibilityValue("\(round.strings)").accessibilityIdentifier("corner")
            if !s.solved {
                HStack(spacing: 10) {
                    TzitzitKnotButton(s: s, lit: s.hint && round.strings == TzitzitThreads.need) {
                        guard !s.solved else { return }
                        s.dismissHint()
                        let right = round.tie()
                        if !right { wobble() }
                        s.answer(right, completionName: right ? TzitzitThreads.done : nil, missName: TzitzitThreads.missing)
                    }
                    PrayerHand(s: s, cards: [0], height: 100, narrow: 1, paper: { _ in Color(hex: "7FA9DC") }, space: "threads", name: { _ in TzitzitThreads.thread }, shown: { _ in true }, lit: { _ in false }, shake: { _ in shake },
                               hover: { point in over = point.map { frame.contains($0) } ?? false }, drop: { _, point in if frame.contains(point) { put() } }, tap: { _ in put() }) { _ in
                        Canvas { ctx, size in
                            for i in 0..<6 {
                                let x = size.width * (CGFloat(i) + 1) / 7
                                TzitzitArt.string(Path { $0.addLines([CGPoint(x: x, y: size.height * 0.12), CGPoint(x: x, y: size.height * 0.88)]) }, 5, in: &ctx)
                            }
                        }
                        .background(Color(hex: "7FA9DC"))
                    }
                    .frame(width: 150)
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "threads")
        .onAppear { s.begin(total: total, question: TzitzitThreads.question, source: "ארבעה חוטים כפולים בכל כנף", hint: true) }
    }

    private func wobble() {
        shake = 1
        withAnimation(.linear(duration: 0.9)) { shake = 0 }
    }

    private func put() {
        guard !s.solved else { return }
        s.dismissHint()
        if round.put() == false {
            wobble()
            s.answer(false, completionName: nil, missName: TzitzitThreads.tooMany)
        }
    }

    private func draw(_ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        let bottom = size.height * 0.4, hole = CGPoint(x: size.width / 2, y: bottom - size.height * 0.11), r = size.height * 0.035, open: CGFloat = s.solved ? 0 : 1
        TzitzitArt.cloth(size, bottom, hole, r, in: &ctx)
        if over || (s.hint && !s.solved && round.strings < TzitzitThreads.need) {
            ctx.stroke(Path(ellipseIn: CGRect(x: hole.x - r * 2.2, y: hole.y - r * 2.2, width: r * 4.4, height: r * 4.4)), with: .color(Color(hex: "FFC23C")), lineWidth: 6)
        }
        let step = min(size.width / 11, 34), long = size.height * 0.52
        for i in 0..<(s.solved ? TzitzitThreads.need : round.strings) {
            for side in [CGFloat(-1), 1] {
                let end = CGPoint(x: hole.x + side * (CGFloat(i) + 0.6) * step + CGFloat(sin(clock * 2 + Double(i))) * 4, y: bottom + long)
                let tight = CGPoint(x: hole.x + side * (r * 0.25 * (1 - open) + step * 0.35 * CGFloat(i + 1) * open), y: bottom + r)
                TzitzitArt.string(Path { path in
                    path.move(to: hole)
                    path.addQuadCurve(to: tight, control: CGPoint(x: hole.x + side * step * 0.3 * open, y: bottom))
                    path.addQuadCurve(to: end, control: CGPoint(x: end.x, y: bottom + long * 0.4))
                }, 5, in: &ctx)
            }
        }
        if s.solved { TzitzitArt.knot(CGPoint(x: hole.x, y: bottom + r), r * 2.6, in: &ctx) }
    }
}

// MARK: - The windings

private struct TzitzitTyingBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitTying
    let total: Int
    @State private var shake: CGFloat = 0
    @State private var finger: CGPoint?
    @State private var side: CGFloat = 0

    var body: some View {
        let title = round.winding.rawValue
        VStack(spacing: 10) {
            Button { s.reader.preview(title) } label: {
                HStack(spacing: 8) {
                    // The groups are read from right to left, like the title.
                    ForEach((0..<4).reversed(), id: \.self) { i in
                        label("\(round.winding.turns[i])", 19, i > round.group ? .white : .ink).frame(width: 40, height: 40)
                            .background(i < round.group ? Color(hex: "6FB65A") : i == round.group ? Color(hex: "FFD35A") : Color.white.opacity(0.27), in: Circle())
                    }
                    label(title, 20, .white).lineLimit(1).minimumScaleFactor(0.6)
                }
                .padding(.vertical, 5).padding(.horizontal, 10).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(title) })).accessibilityIdentifier("title")
            GeometryReader { area in
                ZStack(alignment: .leading) {
                    Canvas { ctx, size in draw(size, in: &ctx) }.modifier(Shake(amount: shake)).contentShape(Rectangle())
                        .teaches("wind", !s.solved, (0.25, 0.5), (0.75, 0.5), (0.25, 0.5))
                        .gesture(DragGesture(minimumDistance: 0).onChanged { drag in
                            guard !s.solved, hypot(drag.translation.width, drag.translation.height) > 8 else { return }
                            if finger == nil { side = drag.startLocation.x < area.size.width / 2 ? -1 : 1 }
                            finger = drag.location
                            // A turn is a pass over the middle, a little beyond it.
                            let away = drag.location.x - area.size.width / 2
                            if abs(away) > 14, (away < 0 ? -1 : 1) != side {
                                side = -side
                                wind()
                            }
                        }.onEnded { _ in
                            if finger == nil { wind() }
                            finger = nil
                        })
                        .accessibilityElement().accessibilityLabel(title).accessibilityValue("\(round.turns)").accessibilityAction { wind() }.accessibilityIdentifier("strings")
                    if !s.solved {
                        label("\(round.turns)", 30, round.turns == round.need ? .white : .ink).frame(width: 64, height: 64).background(round.turns == round.need ? Color(hex: "6FB65A") : .white, in: Circle()).padding(.leading, 14).allowsHitTesting(false)
                    }
                }
            }
            .background(sky).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved { TzitzitKnotButton(s: s, lit: s.hint && round.turns == round.need) { act({ $0.tie() }, TzitzitTying.missing) } }
        }
        .onAppear { s.begin(total: total, question: TzitzitTying.question, source: "חמישה קשרים, וביניהם כריכות. העבירו אצבע מצד לצד", hint: true, narration: [say(title)]) }
    }

    private func wind() { act({ $0.wind() }, TzitzitThreads.tooMany) }

    private func act(_ step: (inout TzitzitTying) -> Bool?, _ miss: String) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = step(&round)
        if result == false {
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? TzitzitTying.done : nil, missName: miss) }
    }

    private func draw(_ size: CGSize, in ctx: inout GraphicsContext) {
        let top = size.height * 0.13, wide = min(size.height * 0.075, size.width * 0.13), turns = round.winding.turns, unit = size.height * 0.56 / CGFloat(turns.reduce(0, +) + 9), middle = size.width / 2
        TzitzitArt.cloth(size, top, CGPoint(x: middle, y: top * 0.55), wide * 0.3, in: &ctx)
        for i in 0..<8 {
            let x = middle + (CGFloat(i) - 3.5) * wide * 0.13
            TzitzitArt.string(Path { path in
                path.move(to: CGPoint(x: x, y: top * 0.6))
                path.addLine(to: CGPoint(x: x, y: size.height * 0.72))
                path.addQuadCurve(to: CGPoint(x: middle + (CGFloat(i) - 3.5) * wide * 0.5, y: size.height * 0.95), control: CGPoint(x: x, y: size.height * 0.84))
            }, wide * 0.14, in: &ctx)
        }
        var y = top + unit
        for i in 0...round.group {
            TzitzitArt.knot(CGPoint(x: middle, y: y + unit * 0.4), wide, in: &ctx)
            y += unit * 1.5
            for _ in 0..<(i < round.group ? turns[i] : round.turns) {
                TzitzitArt.line(CGPoint(x: middle - wide * 0.52, y: y + unit * 0.75), CGPoint(x: middle + wide * 0.52, y: y + unit * 0.35), unit * 0.95, TzitzitArt.shade, in: &ctx)
                TzitzitArt.line(CGPoint(x: middle - wide * 0.5, y: y + unit * 0.7), CGPoint(x: middle + wide * 0.5, y: y + unit * 0.3), unit * 0.7, TzitzitArt.light, in: &ctx)
                y += unit
            }
        }
        guard !s.solved else { return }
        // The long string goes from the last coil to the finger.
        let end = finger ?? CGPoint(x: middle + wide * (round.turns % 2 == 0 ? 2.2 : -2.2), y: y + wide), from = CGPoint(x: middle + wide * (end.x > middle ? 0.5 : -0.5), y: y)
        TzitzitArt.string(Path { path in
            path.move(to: from)
            path.addQuadCurve(to: end, control: CGPoint(x: (middle + end.x) / 2, y: from.y + wide * 0.8))
        }, wide * 0.17, Color(hex: "FFE9A8"), in: &ctx)
    }
}

// MARK: - 613

private struct TzitzitSumBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitSum
    let total: Int
    @State private var over = false
    @State private var missed: TzitzitPart?
    @State private var shake: CGFloat = 0
    @State private var frame = CGRect.zero

    var body: some View {
        let shown = s.solved ? TzitzitPart.allCases.filter(\.counts) : round.found, sum = shown.reduce(0) { $0 + $1.number }
        VStack(spacing: 10) {
            GeometryReader { area in
                ZStack(alignment: .trailing) {
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                        Canvas { ctx, size in
                            TzitzitArt.tassel(CGPoint(x: size.width * 0.18, y: size.height * 0.06), size.height * 0.88, wide: min(size.height * 0.06, size.width * 0.07), sway: CGFloat(sin(moment(time.date) * 2)) * 6, in: &ctx)
                        }
                    }
                    VStack(spacing: 8) {
                        label("\(sum)", 54).contentTransition(.numericText()).frame(width: 170, height: 96).background(Color(hex: sum == 613 ? "FFD35A" : "FFFDF6"), in: RoundedRectangle(cornerRadius: 20))
                        label("613", 30, .white.opacity(0.6))
                        ForEach(shown, id: \.self) { label("\($0.rawValue) \($0.number)", 22, .white).padding(6).frame(width: 170).background(.white.opacity(0.2), in: RoundedRectangle(cornerRadius: 12)) }
                    }
                    .frame(width: area.size.width * 0.62)
                }
                .animation(.easeOut(duration: 0.5), value: sum)
            }
            .background(LinearGradient(colors: [Color(hex: "2F4F8A"), Color(hex: "5B7FB8")], startPoint: .top, endPoint: .bottom)).clipShape(RoundedRectangle(cornerRadius: 24))
            .overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(over ? Color(hex: "E79D13") : Color.clear, lineWidth: 5)).modifier(Placed(space: "sum") { frame = $0 })
            .accessibilityElement(children: .contain).accessibilityIdentifier("sum")
            if !s.solved {
                PrayerHand(s: s, cards: round.parts, height: 74, narrow: 3, words: true, space: "sum", name: \.rawValue, shown: { !round.found.contains($0) }, lit: { s.hint && $0.counts }, shake: { missed == $0 ? shake : 0 },
                           hover: { point in over = point.map { frame.contains($0) } ?? false }, drop: { part, point in if frame.contains(point) { give(part) } }, tap: give) { part in
                    VStack(spacing: 0) {
                        label("\(part.number)", 26)
                        label(part.rawValue, 17)
                    }
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "sum")
        .onAppear {
            s.begin(total: total, question: TzitzitSum.question, source: "רש״י: הגימטרייה של ציצית, החוטים והקשרים", hint: true)
            s.onNumber = { if round.parts.indices.contains($0) { give(round.parts[$0]) } }
        }
    }

    private func give(_ part: TzitzitPart) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.add(part)
        if result == false {
            missed = part
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? TzitzitSum.done : nil, missName: TzitzitSum.notCounted) } else { s.reader.preview(part.rawValue) }
    }
}

// MARK: - The dawn

private struct TzitzitDawnBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitDawn
    let total: Int
    @State private var over: TzitzitWrap?
    @State private var picked: TzitzitWrap?
    @State private var shake: CGFloat = 0
    @State private var frames = [TzitzitWrap: CGRect]()
    @State private var from: CGFloat?

    var body: some View {
        let open = round.morning || s.solved
        VStack(spacing: 10) {
            GeometryReader { area in
                ZStack {
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(size, moment(time.date), in: &ctx) } }.contentShape(Rectangle())
                        .teaches("sun", !round.morning && !s.solved, (0.8, 0.88), (0.8, 0.4))
                        .gesture(DragGesture(minimumDistance: 4).onChanged { drag in
                            guard !s.solved, !round.morning else { return }
                            s.dismissHint()
                            round.rise(Double(((from ?? 0) - drag.translation.height) / area.size.height * 1.3))
                            from = drag.translation.height
                        }.onEnded { _ in from = nil })
                        .accessibilityElement().accessibilityLabel("שמש").accessibilityAdjustableAction { round.rise($0 == .increment ? 0.2 : -0.2) }.accessibilityIdentifier("sky")
                    if open { HStack(spacing: 10) { ForEach(round.wraps, id: \.self) { wrap($0) } }.padding(10) }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                if round.morning {
                    PrayerHand(s: s, cards: TzitzitWrap.allCases, height: 84, narrow: 2, words: true, space: "dawn", name: \.rawValue, shown: { !round.given.contains($0) }, lit: { picked == $0 }, shake: { _ in shake },
                               hover: { point in over = point.flatMap(under) }, drop: { words, point in if let wrap = under(point) { give(words, wrap) } }, tap: { words in
                                   picked = words
                                   s.reader.preview(words.rawValue)
                               }) { words in label(words.rawValue, 20).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).padding(6) }
                        .zIndex(1)
                } else {
                    Button(action: bless) {
                        label(TzitzitDawn.bless, 26).frame(width: 200, height: 84).background(.white, in: RoundedRectangle(cornerRadius: 18))
                            .overlay(RoundedRectangle(cornerRadius: 18).strokeBorder(Color(hex: s.hint && round.light >= TzitzitDawn.seen ? "E79D13" : "DFD5BF"), lineWidth: 4))
                    }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(TzitzitDawn.bless) })).modifier(Shake(amount: shake)).accessibilityIdentifier("bless")
                }
            }
        }
        .coordinateSpace(name: "dawn")
        .onAppear(perform: begin)
    }

    private func begin() {
        s.begin(total: total, question: round.morning ? TzitzitDawn.whichWords : TzitzitDawn.question, source: round.morning ? "טלית קטן, וטלית גדול שמתעטפים בה" : "משיכיר בין תכלת ללבן. משכו את השמש", hint: true)
    }

    private func under(_ point: CGPoint) -> TzitzitWrap? { frames.first { $0.value.contains(point) }?.key }

    private func wobble() {
        shake = 1
        withAnimation(.linear(duration: 0.9)) { shake = 0 }
    }

    private func bless() {
        guard !s.solved else { return }
        s.dismissHint()
        if round.bless() == false {
            wobble()
            s.answer(false, completionName: nil, missName: TzitzitDawn.dark)
        } else { begin() }
    }

    private func give(_ words: TzitzitWrap, _ wrap: TzitzitWrap) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.give(words, to: wrap)
        if result == false { wobble() }
        if let result { s.answer(result, completionName: result ? TzitzitDawn.done : nil, missName: wrap.garment.rawValue) }
    }

    private func wrap(_ wrap: TzitzitWrap) -> some View {
        let done = s.solved || round.given.contains(wrap), lit = over == wrap || (s.hint && !done && picked == wrap)
        return Button { if let picked { give(picked, wrap) } else { s.reader.preview(wrap.garment.rawValue) } } label: {
            VStack(spacing: 2) {
                art(wrap.garment.picture).frame(maxWidth: 220, maxHeight: 220)
                label(wrap.garment.rawValue, 19).lineLimit(1).minimumScaleFactor(0.7)
                label(done ? wrap.rawValue : " ", 17, Color(hex: "2F4F8A")).lineLimit(2).minimumScaleFactor(0.7).multilineTextAlignment(.center).frame(minHeight: 44)
            }
            .padding(8).frame(maxWidth: .infinity).background(lit ? Color(hex: "FFC23C").opacity(0.6) : Color.white.opacity(0.27), in: RoundedRectangle(cornerRadius: 20)).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(wrap.garment.rawValue) })).modifier(Placed(space: "dawn") { frames[wrap] = $0 }).accessibilityIdentifier("wrap-\(wrap)")
    }

    private func mix(_ a: Int, _ b: Int, _ part: Double) -> Color {
        func channel(_ shift: Int) -> Double { (Double(a >> shift & 255) * (1 - part) + Double(b >> shift & 255) * part) / 255 }
        return Color(red: channel(16), green: channel(8), blue: channel(0))
    }

    private func draw(_ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        let open = round.morning || s.solved, day = open ? 1 : round.light
        ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [mix(0x070B22, 0x8FD3F4, day), mix(0x1A2148, 0xFFE0A3, day)]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
        for i in 0..<17 {
            let r = 1.3 + CGFloat(i % 3) * 0.6
            ctx.fill(Path(ellipseIn: CGRect(x: size.width * CGFloat(i * 37 % 100) / 100, y: size.height * CGFloat(4 + i * 23 % 50) / 100, width: r * 2, height: r * 2)), with: .color(.white.opacity(max(0, 1 - day * 2.2))))
        }
        let sun = CGPoint(x: size.width * 0.8, y: size.height * (0.92 - 0.62 * day)), r = min(size.width, size.height) * 0.1
        ctx.fill(Path(ellipseIn: CGRect(x: sun.x - r * 3, y: sun.y - r * 3, width: r * 6, height: r * 6)),
                 with: .radialGradient(Gradient(colors: [Color(hex: "FFD36B").opacity(0.67), Color(hex: "FFD36B").opacity(0)]), center: sun, startRadius: 0, endRadius: r * 3))
        ctx.fill(Path(ellipseIn: CGRect(x: sun.x - r, y: sun.y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "FFD35A")))
        if s.hint, !open, round.light < TzitzitDawn.seen { TzitzitArt.line(CGPoint(x: sun.x, y: sun.y - r * 1.4), CGPoint(x: sun.x, y: sun.y - r * 3), 8, Color(hex: "FFC23C"), in: &ctx) }
        ctx.fill(Path(ellipseIn: CGRect(x: -size.width * 0.3, y: size.height * 0.74, width: size.width * 1.2, height: size.height * 0.6)), with: .color(mix(0x0D1428, 0x8CC56A, day)))
        ctx.fill(Path(ellipseIn: CGRect(x: size.width * 0.35, y: size.height * 0.8, width: size.width, height: size.height * 0.5)), with: .color(mix(0x121A32, 0x6FAE4A, day)))
        guard !open else { return }
        // In the dark both threads look the same.
        let seen = min(1, max(0, (round.light - 0.42) / 0.28))
        for (x, color) in [(CGFloat(0.3), 0x2456C8), (0.52, 0xFFFDF4)] {
            let sway = CGFloat(sin(clock * 1.6 + Double(x) * 9)) * 8, at = size.width * x
            let path = Path { path in
                path.move(to: CGPoint(x: at, y: 0))
                path.addCurve(to: CGPoint(x: at + sway, y: size.height * 0.7), control1: CGPoint(x: at - 26, y: size.height * 0.25), control2: CGPoint(x: at + 26 + sway, y: size.height * 0.45))
            }
            ctx.stroke(path, with: .color(mix(0x1F243C, color, seen * 0.4)), style: StrokeStyle(lineWidth: 26, lineCap: .round))
            ctx.stroke(path, with: .color(mix(0x3A4060, color, seen)), style: StrokeStyle(lineWidth: 20, lineCap: .round))
        }
    }
}

// MARK: - The check

private struct TzitzitCheckBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitCheck
    let total: Int
    @State private var missed: Int?
    @State private var shake: CGFloat = 0

    var body: some View {
        GeometryReader { area in
            let columns = area.size.width > 620 ? 4 : 2
            VStack(spacing: 8) {
                ForEach(0..<(4 / columns), id: \.self) { row in HStack(spacing: 8) { ForEach(0..<columns, id: \.self) { corner(row * columns + $0) } } }
            }
        }
        .onAppear {
            s.begin(total: total, question: TzitzitCheck.question, source: "חוט שלם שנקרע, וחור עד שלושה אגודלים מהקצה", hint: true)
            s.onNumber = { if round.corners.indices.contains($0) { pick($0) } }
        }
    }

    private func pick(_ index: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        guard let result = round.pick(index) else { return }
        if !result {
            missed = index
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: result ? TzitzitCheck.done : nil, missName: TzitzitCheck.fit)
    }

    private func corner(_ i: Int) -> some View {
        let state = round.corners[i], done = round.found.contains(i) || (s.solved && !state.fit), lit = s.hint && !state.fit
        return Button { pick(i) } label: {
            TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(state, size, CGFloat(sin(moment(time.date) * 1.7 + Double(i))) * 4, in: &ctx) } }
                .background(sky).clipShape(RoundedRectangle(cornerRadius: 20))
                .overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(done ? Color(hex: "E5432F") : lit ? Color(hex: "FFC23C") : Color.clear, lineWidth: 6)).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: {})).modifier(Shake(amount: missed == i ? shake : 0)).accessibilityLabel("כנף \(i + 1)").accessibilityIdentifier("corner-\(i)")
    }

    private func draw(_ state: TzitzitState, _ size: CGSize, _ sway: CGFloat, in ctx: inout GraphicsContext) {
        let edge = size.height * 0.36, thumb = size.height * 0.07, hole = CGPoint(x: size.width * 0.56, y: edge - state.hole * thumb)
        TzitzitArt.cloth(size, edge, hole, thumb * 0.28, in: &ctx)
        // A ruler of thumbs, from the edge up.
        for mark in 0..<5 {
            let y = edge - CGFloat(mark) * thumb
            TzitzitArt.line(CGPoint(x: size.width, y: y), CGPoint(x: size.width * (mark == 3 ? 0.8 : 0.88), y: y), 3, Color(hex: mark == 3 ? "E5432F" : "8E99A6"), in: &ctx)
        }
        if state.hole > 1 { for side in [CGFloat(-1), 1] { TzitzitArt.line(hole, CGPoint(x: hole.x + side * thumb * 0.2, y: edge), thumb * 0.2, TzitzitArt.shade, in: &ctx) } }
        TzitzitArt.tassel(CGPoint(x: hole.x, y: edge + thumb * 0.1), size.height * 0.58, ends: state.ends, wide: min(size.height * 0.055, size.width * 0.1), sway: sway, in: &ctx)
    }
}

// MARK: - A third

private struct TzitzitThirdBoard: View {
    @ObservedObject var s: GameSession
    @State var round: TzitzitThird
    let total: Int
    @State private var from: CGFloat?

    private static let long: CGFloat = 0.82

    var body: some View {
        GeometryReader { area in
            TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in Canvas { ctx, size in draw(size, moment(time.date), in: &ctx) } }.contentShape(Rectangle())
                .teaches("third", !s.solved) { size in
                    let wide = min(size.height * 0.06, size.width * 0.12)
                    let at = CGPoint(x: size.width / 2 + wide * 2.4, y: size.height * (0.12 + Self.long * CGFloat(round.part)) + wide * 0.3)
                    return [at, CGPoint(x: at.x, y: at.y + size.height * 0.1), CGPoint(x: at.x, y: at.y - size.height * 0.1)]
                }
                .gesture(DragGesture(minimumDistance: 4).onChanged { drag in
                    guard !s.solved else { return }
                    s.dismissHint()
                    let start = from ?? round.part
                    from = start
                    round.pull(to: start + drag.translation.height / area.size.height / Self.long)
                }.onEnded { _ in
                    from = nil
                    guard !s.solved else { return }
                    let right = round.rest()
                    s.answer(right, completionName: right ? TzitzitThird.done : nil, missName: round.miss)
                })
                .accessibilityElement().accessibilityLabel("קשר").accessibilityValue("\(Int(round.part * 100))%").accessibilityIdentifier("third")
        }
        .background(sky).clipShape(RoundedRectangle(cornerRadius: 24))
        .onAppear { s.begin(total: total, question: TzitzitThird.question, source: "שליש גדיל ושני שלישים ענף", hint: true) }
    }

    private func draw(_ size: CGSize, _ clock: Double, in ctx: inout GraphicsContext) {
        let top = size.height * 0.12, height = size.height * Self.long, wide = min(size.height * 0.06, size.width * 0.12), middle = size.width / 2, part = s.solved ? 1 / 3 : round.part, start = top + wide * 0.3
        TzitzitArt.cloth(size, top, CGPoint(x: middle, y: top * 0.6), wide * 0.3, in: &ctx)
        TzitzitArt.tassel(CGPoint(x: middle, y: start), height, third: part, wide: wide, sway: s.solved ? CGFloat(sin(clock * 2)) * 5 : 0, in: &ctx)
        if !s.solved {
            let at = CGPoint(x: middle + wide * 2.4, y: start + height * part), r = wide * 0.95
            ctx.fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(Color(hex: "FFC23C")))
            for side in [CGFloat(-1), 1] {
                var arrow = Path()
                arrow.addLines([CGPoint(x: at.x, y: at.y + side * wide * 0.65), CGPoint(x: at.x - wide * 0.35, y: at.y + side * wide * 0.2), CGPoint(x: at.x + wide * 0.35, y: at.y + side * wide * 0.2)])
                ctx.fill(arrow, with: .color(.white))
            }
        }
        if s.hint || s.solved {
            for i in 0..<4 {
                let y = start + height * CGFloat(i) / 3
                TzitzitArt.line(CGPoint(x: middle - wide * 3.4, y: y), CGPoint(x: middle - wide * 2.2, y: y), 4, Color(hex: "FFE9A8"), in: &ctx)
            }
        }
    }
}
