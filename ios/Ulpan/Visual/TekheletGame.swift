import SwiftUI

/// A way to wind with תכלת. Some of the eight ends are blue, and a turn of `groups` is true when it is blue. The numbers of the parts are `big` and `teen`.
/// Keep in sync with Compose.
enum TekheletWay: String, CaseIterable {
    case rambam = "לפי הרמב״ם", raavad = "לפי הראב״ד", tosafot = "לפי תוספות", gra = "לפי הגר״א"

    var ends: Int {
        switch self {
        case .rambam: 1
        case .raavad, .gra: 2
        case .tosafot: 4
        }
    }

    var groups: [[Bool]] {
        let white = [false, false, false], blue = [true, true, true]
        switch self {
        case .rambam: return [[false, true, true]] + Array(repeating: blue, count: 5) + [[true, true, false]]
        case .raavad: return Array(repeating: (0..<7).map { $0 % 2 == 1 }, count: 4)
        case .tosafot: return Array(repeating: white + blue, count: 3) + [white]
        case .gra: return Array(repeating: white + blue + white + blue, count: 3) + [white]
        }
    }

    /// Knots close every group. By the רמב״ם there are only small spaces.
    var knots: Bool { self != .rambam }

    var big: ClosedRange<Int> {
        switch self {
        case .rambam: 0...2
        case .raavad, .tosafot: 0...1
        case .gra: 0...0
        }
    }

    var teen: ClosedRange<Int> {
        switch self {
        case .rambam: 3...6
        case .raavad, .gra: 2...3
        case .tosafot: 1...3
        }
    }

    var rule: String {
        switch self {
        case .rambam: "קצה אחד תכלת. הכריכה הראשונה והאחרונה לבנות, והשאר תכלת"
        case .raavad: "שני קצוות תכלת. לבן ותכלת לסירוגין, פותחים ומסיימים בלבן"
        case .tosafot: "ארבעה קצוות תכלת. שלוש כריכות לבנות, שלוש תכלת, ומסיימים בלבן"
        case .gra: "שני קצוות תכלת. שלוש כריכות לבנות, שלוש תכלת, ומסיימים בלבן"
        }
    }

    var turns: [Bool] { groups.flatMap { $0 } }
}

/// The player chooses whose way to follow, and winds white and blue strings by it.
struct Tekhelet {
    static let whose = "לפי מי כורכים?", question = "כורכים לבן ותכלת", nowWhite = "עכשיו לבן", nowBlue = "עכשיו תכלת", white = "חוט לבן", blue = "חוט תכלת", done = "פתיל תכלת!"
    static let source = "לכל שיטה מספר משלה של חוטי תכלת וסדר כריכות משלה"

    let teen: Bool
    private(set) var way: TekheletWay?
    /// How many turns are around the cord.
    private(set) var count = 0

    init(teen: Bool) { self.teen = teen }

    private func turns(before group: Int) -> Int { (way?.groups ?? []).prefix(group).reduce(0) { $0 + $1.count } }
    private var end: Int { way.map { turns(before: (teen ? $0.teen : $0.big).upperBound + 1) } ?? 0 }

    /// The color of the next turn, or nil when the part of the player is done.
    var next: Bool? {
        guard let way, count < end else { return nil }
        return way.turns[count]
    }

    mutating func choose(_ way: TekheletWay) {
        self.way = way
        count = turns(before: (teen ? way.teen : way.big).lowerBound)
    }

    /// One turn with the blue string or with the white one.
    mutating func wind(tinted: Bool) -> Bool? {
        guard let next else { return nil }
        guard tinted == next else { return false }
        count += 1
        return count == end ? true : nil
    }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).environment(\.layoutDirection, .rightToLeft)
}

private let blueShade = Color(hex: "17326E"), blueColor = Color(hex: "2F62C4"), gold = Color(hex: "E79D13")
private let paper = LinearGradient(colors: [Color(hex: "9CC79A"), Color(hex: "6E9F74")], startPoint: .top, endPoint: .bottom)

/// Draws a corner of a garment and the cord that hangs from it.
private struct TekheletCord {
    let way: TekheletWay
    let size: CGSize

    var wide: CGFloat { min(size.height * 0.075, size.width * 0.3) }
    private var top: CGFloat { size.height * 0.13 }
    private var gap: CGFloat { way.knots ? 1.5 : 0.6 }
    private var unit: CGFloat { size.height * 0.56 / (CGFloat(way.turns.count) + CGFloat(way.groups.count + 1) * gap) }
    private var middle: CGFloat { size.width / 2 }

    /// The height of every turn.
    var places: [CGFloat] {
        var y = top + unit, all = [CGFloat]()
        for group in way.groups {
            y += unit * gap
            for _ in group {
                all.append(y + unit * 0.55)
                y += unit
            }
        }
        return all
    }

    private func string(_ path: Path, _ tinted: Bool, _ width: CGFloat, _ core: CGFloat, in ctx: inout GraphicsContext) {
        ctx.stroke(path, with: .color(tinted ? blueShade : TzitzitArt.shade), style: StrokeStyle(lineWidth: width, lineCap: .round))
        ctx.stroke(path, with: .color(tinted ? blueColor : .white), style: StrokeStyle(lineWidth: core, lineCap: .round))
    }

    /// Draws `count` turns, and returns where the last one ends.
    func draw(_ count: Int, whole: Bool, in ctx: inout GraphicsContext) -> CGFloat {
        TzitzitArt.cloth(size, top, CGPoint(x: middle, y: top * 0.55), wide * 0.3, in: &ctx)
        // The blue ends lie among the white ones.
        let tinted = [3, 5, 1, 6].prefix(way.ends)
        for i in 0..<8 {
            let place = CGFloat(i) - 3.5, x = middle + place * wide * 0.13
            string(Path { path in
                path.move(to: CGPoint(x: x, y: top * 0.6))
                path.addLine(to: CGPoint(x: x, y: size.height * 0.72))
                path.addQuadCurve(to: CGPoint(x: middle + place * wide * 0.5, y: size.height * 0.95), control: CGPoint(x: x, y: size.height * 0.84))
            }, tinted.contains(i), wide * 0.24, wide * 0.17, in: &ctx)
        }
        let colors = way.turns, places = places
        for i in 0..<count {
            let turn = Path { $0.addLines([CGPoint(x: middle - wide * 0.52, y: places[i] + unit * 0.2), CGPoint(x: middle + wide * 0.52, y: places[i] - unit * 0.2)]) }
            string(turn, colors[i], unit * 0.95, unit * 0.7, in: &ctx)
        }
        if way.knots {
            var before = 0
            for i in 0...way.groups.count {
                let last = i == way.groups.count
                if count < before || (last && !whole) { break }
                let y = last ? (places.last ?? 0) + unit * 1.2 : places[before] - unit * 1.35
                TzitzitArt.knot(CGPoint(x: middle, y: y), wide, in: &ctx)
                if !last { before += way.groups[i].count }
            }
        }
        return count == 0 ? places[0] - unit * 0.5 : places[count - 1] + unit * 0.3
    }

    /// The string that waits at its side, or follows the finger.
    func loose(_ tinted: Bool, from y: CGFloat, to end: CGPoint, in ctx: inout GraphicsContext) {
        let from = CGPoint(x: middle + (end.x < middle ? -0.5 : 0.5) * wide, y: y)
        string(Path { path in
            path.move(to: from)
            path.addQuadCurve(to: end, control: CGPoint(x: (from.x + end.x) / 2, y: max(from.y, end.y)))
        }, tinted, wide * 0.26, wide * 0.18, in: &ctx)
    }
}

struct TekheletBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Tekhelet
    let total: Int
    @State private var shake: CGFloat = 0
    @State private var finger: CGPoint?
    @State private var held = false
    @State private var side: CGFloat = 0
    @State private var wrong = false

    var body: some View {
        ZStack {
            if let way = round.way ?? (s.solved ? TekheletWay.rambam : nil) { cord(way) } else { ways }
        }
        .onAppear { s.begin(total: total, question: Tekhelet.whose, source: Tekhelet.source, hint: true) }
    }

    private var ways: some View {
        GeometryReader { area in
            let columns = area.size.width > 620 ? 4 : 2, all = TekheletWay.allCases
            VStack(spacing: 10) {
                ForEach(Array(stride(from: 0, to: all.count, by: columns)), id: \.self) { first in
                    HStack(spacing: 10) { ForEach(Array(all[first..<min(first + columns, all.count)].reversed()), id: \.self) { choice($0) } }
                }
            }
        }
    }

    private func choice(_ way: TekheletWay) -> some View {
        let shape = RoundedRectangle(cornerRadius: 22)
        return Button {
            round.choose(way)
            s.dismissHint()
            s.ask(Tekhelet.question, source: way.rule, after: way.rawValue)
        } label: {
            VStack(spacing: 6) {
                Canvas { ctx, size in _ = TekheletCord(way: way, size: size).draw(way.turns.count, whole: true, in: &ctx) }
                label(way.rawValue, 20, .white).lineLimit(1).padding(.vertical, 5).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 12))
            }
            .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity).background(paper, in: shape)
            .overlay(shape.strokeBorder(s.hint ? gold : Color(hex: "DFD5BF"), lineWidth: s.hint ? 5 : 2))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(way.rawValue) })).accessibilityLabel(way.rawValue).accessibilityIdentifier("way-\(way)")
    }

    private func cord(_ way: TekheletWay) -> some View {
        VStack(spacing: 10) {
            Button { s.reader.preview(way.rawValue) } label: {
                label(way.rawValue, 22, .white).lineLimit(1).padding(.vertical, 6).frame(maxWidth: .infinity).background(Color(hex: "2F4F8A"), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(way.rawValue) })).accessibilityIdentifier("title")
            HStack(spacing: 0) {
                GeometryReader { area in strings(way, area.size) }
                // The finished cord, with a mark beside the turn that is done now.
                if !s.solved, !round.teen || s.hint { model(way).frame(width: 92) }
            }
            .background(paper).clipShape(RoundedRectangle(cornerRadius: 24))
        }
    }

    private func strings(_ way: TekheletWay, _ size: CGSize) -> some View {
        ZStack(alignment: .bottom) {
            Canvas { ctx, size in
                let cord = TekheletCord(way: way, size: size), at = cord.draw(s.solved ? way.turns.count : round.count, whole: s.solved, in: &ctx)
                guard !s.solved else { return }
                for tinted in [true, false] {
                    let rest = CGPoint(x: size.width * (tinted ? 0.16 : 0.84), y: size.height * 0.8)
                    cord.loose(tinted, from: at, to: held == tinted ? finger ?? rest : rest, in: &ctx)
                }
            }
            .contentShape(Rectangle())
            .teaches("tekhelet", !s.solved, (0.84, 0.8), (0.2, 0.6), (0.8, 0.55))
            .gesture(DragGesture(minimumDistance: 8, coordinateSpace: .named("cord")).onChanged { pull($0, size) }.onEnded { _ in
                finger = nil
                side = 0
            })
            .accessibilityElement().accessibilityLabel(way.rawValue).accessibilityValue("\(round.count)").accessibilityIdentifier("cord")
            if !s.solved {
                HStack(spacing: 0) {
                    end(true, size)
                    Spacer(minLength: 0)
                    end(false, size)
                }
            }
        }
        .coordinateSpace(name: "cord").modifier(Shake(amount: shake))
    }

    /// The end of a string. A tap winds it once.
    private func end(_ tinted: Bool, _ size: CGSize) -> some View {
        let lit = s.hint && round.next == tinted, name = tinted ? Tekhelet.blue : Tekhelet.white
        let movement = DragGesture(minimumDistance: 8, coordinateSpace: .named("cord")).onChanged { pull($0, size) }.onEnded { _ in
            finger = nil
            side = 0
        }
        return Button { wind(tinted) } label: {
            Circle().fill(tinted ? blueColor : .white).overlay(Circle().strokeBorder(lit ? Color(hex: "FFC23C") : tinted ? blueShade : TzitzitArt.shade, lineWidth: lit ? 6 : 3))
                .frame(width: 64, height: 64).frame(width: max(1, size.width * 0.32), height: max(1, size.height * 0.32))
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(movement), preview: { s.reader.preview(name) })).accessibilityLabel(name).accessibilityIdentifier(tinted ? "blue" : "white")
    }

    /// The blue string is on the left and the white one on the right. A turn is a pass over the middle, a little beyond it.
    private func pull(_ drag: DragGesture.Value, _ size: CGSize) {
        guard !s.solved else { return }
        if side == 0 {
            held = drag.startLocation.x < size.width / 2
            side = held ? -1 : 1
            wrong = false
            s.reader.preview(held ? Tekhelet.blue : Tekhelet.white)
        }
        guard !wrong else { return }
        finger = drag.location
        let away = drag.location.x - size.width / 2
        if abs(away) > 14, (away < 0 ? -1 : 1) != side {
            side = -side
            wind(held)
        }
    }

    private func wind(_ tinted: Bool) {
        guard !s.solved, let next = round.next else { return }
        s.dismissHint()
        let result = round.wind(tinted: tinted)
        if result == false {
            wrong = true
            finger = nil
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        if let result { s.answer(result, completionName: result ? Tekhelet.done : nil, missName: next ? Tekhelet.nowBlue : Tekhelet.nowWhite) }
    }

    private func model(_ way: TekheletWay) -> some View {
        Canvas { ctx, size in
            let cord = TekheletCord(way: way, size: size), places = cord.places, x = size.width / 2 + cord.wide * 0.75, y = places[min(round.count, places.count - 1)]
            _ = cord.draw(places.count, whole: true, in: &ctx)
            ctx.fill(Path { path in
                path.addLines([CGPoint(x: x, y: y), CGPoint(x: x + 11, y: y - 8), CGPoint(x: x + 11, y: y + 8)])
                path.closeSubpath()
            }, with: .color(gold))
        }
        .background(Color.white.opacity(0.33)).accessibilityElement().accessibilityLabel(way.rawValue).accessibilityIdentifier("model")
    }
}
