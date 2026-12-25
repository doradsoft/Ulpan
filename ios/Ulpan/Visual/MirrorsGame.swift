import SwiftUI

/// A picture that is the same on both sides. Only its left half is used, and the other one is its mirror image.
enum MirrorTwin: String, CaseIterable {
    case butterfly, bear = "face_bear", lion = "face_lion", rabbit = "face_rabbit", mouse = "face_mouse", fox = "face_fox", frog, owl, crown, flower

    var name: String {
        switch self {
        case .butterfly: return "פרפר"
        case .bear: return "דוב"
        case .lion: return "אריה"
        case .rabbit: return "ארנב"
        case .mouse: return "עכבר"
        case .fox: return "שועל"
        case .frog: return "צפרדע"
        case .owl: return "ינשוף"
        case .crown: return "כתר"
        case .flower: return "פרח"
        }
    }
}

/// A half that is offered: the mirror image of a left half, or a copy of it that was not turned.
struct MirrorPiece: Hashable {
    let twin: MirrorTwin
    var mirrored = true
}

struct MirrorHalf {
    static let question = "מוצאים את החצי החסר!", miss = "זה לא החצי המתאים!"
    let twin: MirrorTwin, pieces: [MirrorPiece]
}

enum MirrorPaint: Character, CaseIterable {
    case red = "r", orange = "o", yellow = "y", green = "g", blue = "b", purple = "p", brown = "n"

    var color: String {
        switch self {
        case .red: return "E5533D"
        case .orange: return "FF9A3D"
        case .yellow: return "FFD24A"
        case .green: return "56B85F"
        case .blue: return "3F97E0"
        case .purple: return "A06BD6"
        case .brown: return "9A6A45"
        }
    }
    var name: String {
        switch self {
        case .red: return "אדום"
        case .orange: return "כתום"
        case .yellow: return "צהוב"
        case .green: return "ירוק"
        case .blue: return "כחול"
        case .purple: return "סגול"
        case .brown: return "חום"
        }
    }
}

/// How the missing part follows from the part that is given.
enum MirrorWay { case side, water, slant, quarters, halfTurn, thirdTurn }

private func around(_ degrees: CGFloat, _ r: CGFloat = 1) -> CGPoint { CGPoint(x: cos(degrees * .pi / 180) * r, y: sin(degrees * .pi / 180) * r) }

/// A mosaic of which a part is given, and the rest is painted. Every cell has an outline, the paint it should have or nil, and the given cell that it repeats. Keep it in sync with Compose.
struct MirrorMosaic {
    static let miss = "עוד לא!", done = "בדיוק כמו במראה!", turns = "הגלגל מסתובב!"

    let way: MirrorWay, cells: [[CGPoint]], want: [MirrorPaint?], twins: [Int], mirrors: [(from: CGPoint, to: CGPoint)]
    private(set) var put = [Int: MirrorPaint]()
    var brush: MirrorPaint
    private var erasing = false
    /// Cells that were wrong when everything was full.
    private(set) var wrong = Set<Int>()

    init(way: MirrorWay, cells: [[CGPoint]], want: [MirrorPaint?], twins: [Int], mirrors: [(from: CGPoint, to: CGPoint)]) {
        self.way = way
        self.cells = cells
        self.want = want
        self.twins = twins
        self.mirrors = mirrors
        brush = MirrorPaint.allCases.first { want.contains($0) } ?? .red
    }

    var question: String {
        switch way {
        case .side: return "משלימים את התמונה במראה!"
        case .water: return "מציירים את ההשתקפות במים!"
        case .slant: return "משלימים מעבר לאלכסון!"
        case .quarters: return "משלימים את השטיח!"
        case .halfTurn, .thirdTurn: return "משלימים את הגלגל המסתובב!"
        }
    }
    var source: String {
        switch way {
        case .side: return "בוחרים צבע, וצובעים באצבע את הצד השני"
        case .water: return "מה שקרוב למים קרוב למים גם בהשתקפות"
        case .slant: return "קו המראה עובר באלכסון"
        case .quarters: return "שני קווי מראה: כל רבע הוא ההשתקפות של שכניו"
        case .halfTurn: return "הגלגל נראה אותו הדבר אחרי חצי סיבוב"
        case .thirdTurn: return "הגלגל נראה אותו הדבר אחרי שליש סיבוב"
        }
    }
    var end: String { way == .halfTurn || way == .thirdTurn ? Self.turns : Self.done }
    var open: [Int] { cells.indices.filter { twins[$0] != $0 } }
    var paints: [MirrorPaint] { MirrorPaint.allCases.filter { want.contains($0) } }
    var right: Bool { open.allSatisfy { put[$0] == want[$0] } }
    func paint(_ cell: Int) -> MirrorPaint? { twins[cell] == cell ? want[cell] : put[cell] }

    /// A stroke that begins on a cell with the paint of the brush cleans.
    mutating func begin(_ cell: Int) {
        wrong = []
        erasing = put[cell] == brush
    }

    mutating func touch(_ cell: Int) {
        if twins[cell] != cell { put[cell] = erasing ? nil : brush }
    }

    /// The end of a stroke: right, or wrong when nothing is left to be painted.
    mutating func finish() -> Bool? {
        if right { return true }
        guard !erasing, open.allSatisfy({ want[$0] == nil || put[$0] != nil }) else { return nil }
        wrong = Set(open.filter { put[$0] != want[$0] })
        return false
    }

    mutating func clean() {
        put = [:]
        wrong = []
    }

    var next: Int? { open.first { put[$0] != nil && put[$0] != want[$0] } ?? open.first { put[$0] != want[$0] } }

    func cell(_ point: CGPoint) -> Int? {
        cells.firstIndex { outline in
            var inside = false
            for (i, a) in outline.enumerated() {
                let b = outline[(i + 1) % outline.count]
                if (a.y > point.y) != (b.y > point.y), point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x { inside.toggle() }
            }
            return inside
        }
    }

    // MARK: Dealing

    /// A mosaic of squares. `twin` tells for a column and a row which cell they repeat.
    static func squares(_ way: MirrorWay, _ rows: [String], falls: Bool = true, twin: (Int, Int) -> (Int, Int)) -> MirrorMosaic {
        let letters = rows.map(Array.init), high = rows.count, wide = letters[0].count, w = CGFloat(wide), h = CGFloat(high)
        var cells = [[CGPoint]](), want = [MirrorPaint?](), twins = [Int]()
        for y in 0..<high {
            for x in 0..<wide {
                cells.append([(0, 0), (1, 0), (1, 1), (0, 1)].map { CGPoint(x: x + $0.0, y: y + $0.1) })
                want.append(MirrorPaint(rawValue: letters[y][x]))
                let (a, b) = twin(x, y)
                twins.append(b * wide + a)
            }
        }
        let upright = (from: CGPoint(x: w / 2, y: 0), to: CGPoint(x: w / 2, y: h)), level = (from: CGPoint(x: 0, y: h / 2), to: CGPoint(x: w, y: h / 2))
        let slanted = falls ? (from: CGPoint(x: 0, y: 0), to: CGPoint(x: w, y: h)) : (from: CGPoint(x: 0, y: h), to: CGPoint(x: w, y: 0))
        return MirrorMosaic(way: way, cells: cells, want: want, twins: twins, mirrors: way == .side ? [upright] : way == .water ? [level] : way == .slant ? [slanted] : [upright, level])
    }

    /// Left halves.
    static let halves: [[String]] = [
        [".r.", "rrr", "rrr", ".rr", "..r"],
        ["..g", ".gg", "ggg", "..n", "..n"],
        ["bb.", "byb", "..b", "byb", "bb."],
        ["..r", ".rr", "rrr", "yyy", "yyb"],
        ["y.y", "yyy", "yry", "yyy"],
        [".rr", "rry", "rrr", "..y", "..y"],
        [".yy", "yby", "yyy", "yrr", ".yy"],
    ]
    /// What stands above the water.
    static let shores: [[String]] = [
        ["....r...", "...rry..", "..rrryy.", ".nnnnnn."],
        ["..r...g.", ".rrr.ggg", ".yyy.ggg", ".yby..n."],
        ["r......r", "p..rr..p", "pppppppp", "ppynnypp"],
        [".yy.....", "oyb....y", ".yyyyyyy", "..yyyyy."],
        ["..r..r..", "..o..o..", ".yyyyyy.", "bbybbybb"],
    ]
    /// The same on both sides of the diagonal that goes down to the right.
    static let slants: [[String]] = [
        ["rryyb..", "rryyb..", "yyrrb..", "yyrrb..", "bbbb...", ".....n.", "......n"],
        ["rr.....", "rbbb...", ".bybb..", ".bbbbr.", "..bbbrr", "...rro.", "....r.y"],
        ["ooo....", "oobo...", "obooo..", ".oooop.", "..ooo.p", "...p...", "....p.."],
        ["oo.....", "oooo...", ".oooo..", ".oooog.", "..oogg.", "...ggg.", "......g"],
        ["ggg....", "gyggg..", "ggyggg.", ".ggygg.", ".gggyg.", "..gggy.", "......n"],
    ]

    static func side(_ half: [String]) -> MirrorMosaic {
        let right = Bool.random()
        return squares(.side, half.map { $0 + String($0.reversed()) }) { x, y in ((x < 3) == right ? 5 - x : x, y) }
    }

    static func water(_ shore: [String]) -> MirrorMosaic { squares(.water, shore + shore.reversed()) { x, y in (x, y > 3 ? 7 - y : y) } }

    static func slant(_ rows: [String]) -> MirrorMosaic {
        let flip = Bool.random(), above = Bool.random()
        return squares(.slant, flip ? rows.map { String($0.reversed()) } : rows, falls: !flip) { x, y in
            let column = flip ? 6 - x : x, turned = above == (y > column), a = turned ? y : column, b = turned ? column : y
            return (flip ? 6 - a : a, b)
        }
    }

    /// A rug of four quarters. No paint fills a whole line in the middle, so that the lines never make a plain figure.
    static func quarters() -> MirrorMosaic {
        let paints = Array(MirrorPaint.allCases.filter { $0 != .brown }.shuffled().prefix(4))
        while true {
            let quarter: [[MirrorPaint]] = (0..<3).map { _ in (0..<3).map { _ in paints[Int.random(in: 0..<4)] } }
            let turned: [[MirrorPaint]] = (0..<3).map { y in (0..<3).map { x in quarter[x][y] } }
            guard Set(quarter.joined()).count == 4, Set(quarter[2]).count > 1, Set(turned[2]).count > 1, quarter != turned else { continue }
            let top = quarter.map { row in String((row + row.reversed()).map(\.rawValue)) }
            return squares(.quarters, top + top.reversed()) { x, y in (min(x, 5 - x), min(y, 5 - y)) }
        }
    }

    /// A round window of three rings. A part of it is given, and it comes again and again on the way around.
    static func wheel(_ turns: Int) -> MirrorMosaic {
        let part = turns == 2 ? 4 : 3, count = part * turns
        let paints = Array(MirrorPaint.allCases.filter { $0 != .brown }.shuffled().prefix(turns == 2 ? 3 : 4))
        func at(_ r: CGFloat, _ sector: CGFloat) -> CGPoint { around(sector / CGFloat(count) * 360 - 90, r) }
        while true {
            let rings: [[MirrorPaint]] = (0..<3).map { _ in (0..<part).map { _ in paints[Int.random(in: 0..<paints.count)] } }
            // It is not its own mirror image, and neighbours in a ring differ.
            guard Set(rings.joined()).count == paints.count, rings.allSatisfy({ ring in (0..<part).allSatisfy { ring[$0] != ring[($0 + 1) % part] } }) else { continue }
            let same = (0..<part).contains { shift in rings.allSatisfy { ring in (0..<part).allSatisfy { ring[$0] == ring[(shift + part - $0) % part] } } }
            if same { continue }
            var cells = [[CGPoint]](), want = [MirrorPaint?](), twins = [Int]()
            for ring in 0..<3 {
                let inner = 0.16 + 0.28 * CGFloat(ring)
                for sector in 0..<count {
                    let outside = (0...6).map { at(inner + 0.28, CGFloat(sector) + CGFloat($0) / 6) }, inside = (0...6).reversed().map { at(inner, CGFloat(sector) + CGFloat($0) / 6) }
                    cells.append(outside + inside)
                    want.append(rings[ring][sector % part])
                    twins.append(ring * count + sector % part)
                }
            }
            return MirrorMosaic(way: turns == 2 ? .halfTurn : .thirdTurn, cells: cells, want: want, twins: twins, mirrors: [(from: .zero, to: at(1.06, 0)), (from: .zero, to: at(1.06, CGFloat(part)))])
        }
    }
}

/// A paper that can be folded, inside a circle of radius 1. `axes` are the angles of its mirrors in degrees, from 0 up to 180.
struct MirrorPaper {
    let name: String, outline: [CGPoint], axes: [CGFloat]

    init(_ name: String, _ outline: [CGPoint], _ axes: [CGFloat]) {
        self.name = name
        self.outline = outline
        self.axes = axes
    }

    /// The paper lies turned.
    func turned(_ by: CGFloat) -> MirrorPaper {
        let x = around(by)
        return MirrorPaper("\(name)\(Int(by))", outline.map { CGPoint(x: $0.x * x.x - $0.y * x.y, y: $0.x * x.y + $0.y * x.x) }, axes.map { ($0 + by + 360).truncatingRemainder(dividingBy: 180) })
    }

    /// Points on a circle, and points between them on a smaller one.
    private static func star(_ name: String, _ n: Int, _ inner: CGFloat = 0) -> MirrorPaper {
        var outline = [CGPoint](), axes = [CGFloat]()
        for i in 0..<n {
            let angle = 360 * CGFloat(i) / CGFloat(n)
            outline.append(around(angle - 90))
            if inner > 0 { outline.append(around(angle - 90 + 180 / CGFloat(n), inner)) }
            axes.append((90 + angle / 2).truncatingRemainder(dividingBy: 180))
        }
        return MirrorPaper(name, outline, axes.sorted())
    }

    private static func paper(_ name: String, _ axes: [CGFloat], _ points: [CGFloat]) -> MirrorPaper {
        MirrorPaper(name, stride(from: 0, to: points.count, by: 2).map { CGPoint(x: points[$0], y: points[$0 + 1]) }, axes)
    }

    private static let heart: MirrorPaper = MirrorPaper("heart", (0..<48).map { i -> CGPoint in
        let t = Double(i) / 48 * 2 * Double.pi, s = sin(t)
        let high = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
        return CGPoint(x: 16 * s * s * s / 17.5, y: -high / 17.5)
    }, [90])
    private static let half: MirrorPaper = MirrorPaper("half", (0...24).map { i -> CGPoint in
        let point = around(-180 + CGFloat(i) * 7.5, 0.95)
        return CGPoint(x: point.x, y: point.y + 0.4)
    }, [90])
    private static let ellipse: MirrorPaper = MirrorPaper("ellipse", (0..<36).map { i -> CGPoint in
        let point = around(CGFloat(i) * 10)
        return CGPoint(x: point.x * 0.95, y: point.y * 0.55)
    }, [0, 90])

    /// With one mirror.
    static let folded: [MirrorPaper] = [
        heart,
        paper("arrow", [90], [0.0, -1.0, 0.75, -0.2, 0.3, -0.2, 0.3, 0.95, -0.3, 0.95, -0.3, -0.2, -0.75, -0.2]),
        paper("triangle", [90], [0.0, -1.0, 0.55, 0.8, -0.55, 0.8]),
        paper("trapezoid", [90], [-0.4, -0.6, 0.4, -0.6, 0.85, 0.5, -0.85, 0.5]),
        paper("kite", [90], [0.0, -0.95, 0.6, -0.35, 0.0, 0.95, -0.6, -0.35]),
        paper("house", [90], [0.0, -0.95, 0.75, -0.2, 0.6, -0.2, 0.6, 0.75, -0.6, 0.75, -0.6, -0.2, -0.75, -0.2]),
        half,
    ]
    /// With some mirrors.
    static let many: [MirrorPaper] = [
        star("three", 3), star("four", 4), star("five", 5), star("six", 6), star("star five", 5, 0.45), star("star six", 6, 0.577), star("star three", 3, 0.32),
        paper("rectangle", [0, 90], [-0.9, -0.5, 0.9, -0.5, 0.9, 0.5, -0.9, 0.5]),
        paper("rhombus", [0, 90], [0.0, -0.95, 0.55, 0.0, 0.0, 0.95, -0.55, 0.0]),
        ellipse,
    ]
    /// That look even, and have no mirror at all.
    static let none: [MirrorPaper] = [
        paper("parallelogram", [], [-0.95, 0.45, -0.35, -0.45, 0.95, -0.45, 0.35, 0.45]),
        paper("letter", [], [-0.75, -0.75, 0.35, -0.75, 0.35, 0.4, 0.75, 0.4, 0.75, 0.75, -0.35, 0.75, -0.35, -0.4, -0.75, -0.4]),
        paper("lightning", [], [0.25, -0.95, -0.55, 0.15, -0.05, 0.15, -0.25, 0.95, 0.55, -0.2, 0.05, -0.2]),
        paper("flag", [], [-0.6, -0.9, 0.8, -0.5, -0.35, -0.1, -0.35, 0.95, -0.6, 0.95]),
    ]
}

/// A mirror is turned over a paper, and then the paper is folded along it. When both parts meet, the mirror stays.
struct MirrorFold {
    static let foldIt = "מקפלים!", noMore = "אין עוד!", matches = "מתלכד בדיוק!", miss = "לא מתלכד!", notDone = "עוד לא!", foundAll = "מצאנו את כולם!"

    let paper: MirrorPaper, all: Bool
    /// Of the mirror, in degrees.
    var angle: CGFloat
    private(set) var found = [CGFloat]()

    init(_ papers: [MirrorPaper], all: Bool) {
        paper = papers[Int.random(in: 0..<papers.count)].turned(CGFloat(Int.random(in: 0..<24)) * 15)
        self.all = all
        angle = CGFloat(Int.random(in: 0..<12)) * 15 + 7
    }

    var question: String { all ? "מוצאים את כל קווי המראה!" : "מוצאים את קו המראה!" }
    var source: String { all ? "מסובבים את המראה ומקפלים. יש צורות בלי אף קו" : "מסובבים את המראה באצבע, ומקפלים" }

    /// How many degrees are between two mirrors.
    static func between(_ a: CGFloat, _ b: CGFloat) -> CGFloat {
        let far = abs(a - b).truncatingRemainder(dividingBy: 180)
        return min(far, 180 - far)
    }

    var near: CGFloat? { paper.axes.first { Self.between($0, angle) < 7 } }

    /// Folds along the mirror: true when it was the last one, false when the parts do not meet.
    mutating func fold() -> Bool? {
        guard let axis = near else { return false }
        angle = axis
        if !found.contains(axis) { found.append(axis) }
        return all ? nil : true
    }

    /// Whether there are no more mirrors.
    var finished: Bool { found.count == paper.axes.count }
    var next: CGFloat? { paper.axes.first { !found.contains($0) } }

    /// The part of an outline that lies on one side of a line through the middle.
    static func cut(_ outline: [CGPoint], _ across: CGPoint, _ side: CGFloat) -> [CGPoint] {
        var part = [CGPoint]()
        for (i, a) in outline.enumerated() {
            let b = outline[(i + 1) % outline.count]
            let from = (a.x * across.x + a.y * across.y) * side, to = (b.x * across.x + b.y * across.y) * side
            if from >= 0 { part.append(a) }
            if (from >= 0) != (to >= 0) {
                let way = from / (from - to)
                part.append(CGPoint(x: a.x + (b.x - a.x) * way, y: a.y + (b.y - a.y) * way))
            }
        }
        return part
    }
}

enum MirrorTask {
    case half(MirrorHalf), paint(MirrorMosaic), fold(MirrorFold)

    var key: String {
        switch self {
        case .half(let round): return round.pieces.map { "\($0.twin.rawValue)\($0.mirrored)" }.joined(separator: ",")
        case .paint(let mosaic): return String(mosaic.want.map { $0?.rawValue ?? "." })
        case .fold(let fold): return fold.paper.name
        }
    }

    static func deal(level: Level) -> [MirrorTask] {
        switch level {
        case .baby:
            let twins = MirrorTwin.allCases.shuffled()
            return (0..<3).map { i in
                let twin = twins[i * 3]
                var pieces = [MirrorPiece(twin: twin), MirrorPiece(twin: twins[i * 3 + 1])]
                if i == 1 { pieces.append(MirrorPiece(twin: twins[5])) }
                if i == 2 { pieces.append(MirrorPiece(twin: twin, mirrored: false)) }
                return .half(MirrorHalf(twin: twin, pieces: pieces.shuffled()))
            }
        case .little: return MirrorMosaic.halves.shuffled().prefix(3).map { .paint(.side($0)) }
        case .big:
            let papers = MirrorPaper.folded.shuffled()
            return [.paint(.water(MirrorMosaic.shores.randomElement()!)), .fold(MirrorFold(Array(papers.prefix(3)), all: false)),
                    .paint(.slant(MirrorMosaic.slants.randomElement()!)), .fold(MirrorFold(Array(papers.dropFirst(3)), all: false))]
        default:
            return [.fold(MirrorFold(MirrorPaper.many, all: true)), .paint(.quarters()), .fold(MirrorFold(MirrorPaper.none + MirrorPaper.none + MirrorPaper.folded, all: true)), .paint(.wheel(Int.random(in: 2...3)))]
        }
    }
}

struct MirrorsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [MirrorTask]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { board(rounds[s.stage]).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "SYMMETRY:\(s.level.rawValue)", signature: { $0.map(\.key).joined(separator: ";") }) {
                    MirrorTask.deal(level: s.level)
                }
            }
        }
    }

    @ViewBuilder private func board(_ task: MirrorTask) -> some View {
        switch task {
        case .half(let round): MirrorHalfBoard(s: s, round: round, total: rounds.count)
        case .paint(let mosaic): MirrorPaintBoard(s: s, mosaic: mosaic, total: rounds.count)
        case .fold(let round): MirrorFoldBoard(s: s, round: round, total: rounds.count)
        }
    }
}

private let glow = Color(hex: "9DF3FF"), gold = Color(hex: "FFC23C")
private let night = LinearGradient(colors: [Color(hex: "3B2F6B"), Color(hex: "241C49")], startPoint: .top, endPoint: .bottom)

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> CGFloat { CGFloat(date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000)) }

private extension GraphicsContext {
    func outline(_ points: [CGPoint], _ color: Color, _ width: CGFloat = 0) {
        let path = Path { path in
            path.addLines(points)
            path.closeSubpath()
        }
        if width > 0 { stroke(path, with: .color(color), lineWidth: width) } else { fill(path, with: .color(color)) }
    }

    func dot(_ at: CGPoint, _ r: CGFloat, _ color: Color) { fill(Path(ellipseIn: CGRect(x: at.x - r, y: at.y - r, width: r * 2, height: r * 2)), with: .color(color)) }

    func line(_ from: CGPoint, _ to: CGPoint, _ width: CGFloat, _ color: Color) {
        stroke(Path { path in
            path.move(to: from)
            path.addLine(to: to)
        }, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    /// A mirror of light that breathes.
    func mirror(_ from: CGPoint, _ to: CGPoint, _ clock: CGFloat) {
        let breath = 0.5 + 0.5 * sin(clock * 2.4), run = (clock * 0.35).truncatingRemainder(dividingBy: 1)
        line(from, to, 22, glow.opacity(Double(0.14 + 0.1 * breath)))
        line(from, to, 11, glow.opacity(0.35))
        line(from, to, 4, .white)
        dot(CGPoint(x: from.x + (to.x - from.x) * run, y: from.y + (to.y - from.y) * run), 6, .white)
    }

    func sky(_ size: CGSize, _ clock: CGFloat) {
        for i in 0...36 {
            let at = CGPoint(x: size.width * CGFloat(i * 37 % 101) / 101, y: size.height * CGFloat(i * 53 % 97) / 97)
            dot(at, CGFloat(1 + i % 3), .white.opacity(Double(0.12 + 0.1 * sin(clock * 1.5 + CGFloat(i)))))
        }
    }
}

// MARK: Halves

/// The left half of a picture on the left, or on the right as in a mirror, or on the right without turning it.
private struct MirrorHalfArt: View {
    let twin: MirrorTwin, side: CGFloat
    var right = false, mirrored = true

    var body: some View {
        ZStack {
            if let image = Art.load("object_\(twin.rawValue)") {
                Image(uiImage: image).resizable().frame(width: side, height: side)
                    .frame(width: side / 2, height: side, alignment: .leading).clipped()
                    .scaleEffect(x: right && mirrored ? -1 : 1)
            }
        }
        .frame(width: side / 2, height: side)
    }
}

private struct MirrorHalfBoard: View {
    @ObservedObject var s: GameSession
    let round: MirrorHalf, total: Int
    @State private var place = CGRect.zero
    @State private var over = false
    @State private var tried: MirrorPiece?
    @State private var attempt = 0

    private var fits: MirrorPiece { MirrorPiece(twin: round.twin) }

    var body: some View {
        VStack(spacing: 12) {
            GeometryReader { area in
                let side = max(1, min(area.size.width * 0.86, area.size.height * 0.84, 460))
                ZStack {
                    TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                        let clock = moment(time.date)
                        ZStack {
                            Canvas { ctx, size in ctx.sky(size, clock) }
                            HStack(spacing: 0) {
                                MirrorHalfArt(twin: round.twin, side: side)
                                ZStack {
                                    if let shown = tried ?? (s.solved ? fits : nil) { MirrorHalfArt(twin: shown.twin, side: side, right: true, mirrored: shown.mirrored) }
                                }
                                .frame(width: side / 2, height: side)
                            }
                            .scaleEffect(x: s.solved ? 0.86 + 0.14 * cos(clock * 5) : 1)
                            if !s.solved { Canvas { ctx, size in ctx.mirror(CGPoint(x: size.width / 2, y: (size.height - side * 1.1) / 2), CGPoint(x: size.width / 2, y: (size.height + side * 1.1) / 2), clock) } }
                        }
                    }
                    if tried == nil, !s.solved {
                        RoundedRectangle(cornerRadius: 20).strokeBorder(over || s.hint ? gold : glow.opacity(0.5), lineWidth: over ? 5 : 3)
                            .frame(width: side / 2 - 12, height: side - 12).modifier(Placed(space: "mirror") { place = $0 }).offset(x: side / 4)
                    }
                }
                .frame(width: area.size.width, height: area.size.height)
            }
            .background(night).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                PrayerHand(s: s, cards: round.pieces, height: 128, narrow: round.pieces.count, endless: true, space: "mirror", name: \.twin.name, shown: { _ in true }, lit: { s.hint && $0 == fits }, shake: { _ in 0 },
                           hover: { point in over = point.map { place.contains($0) } ?? false }, drop: { piece, point in if place.contains(point) { put(piece) } }, tap: put) { piece in
                    MirrorHalfArt(twin: piece.twin, side: 108, right: true, mirrored: piece.mirrored)
                }
                .zIndex(1)
            }
        }
        .coordinateSpace(name: "mirror")
        .onAppear { s.begin(total: total, question: MirrorHalf.question, source: "שני החצאים נראים כמו משני צדי המראה", hint: true) }
    }

    private func put(_ piece: MirrorPiece) {
        guard !s.solved else { return }
        s.dismissHint()
        over = false
        tried = piece
        attempt += 1
        let mine = attempt
        s.answer(piece == fits, completionName: MirrorMosaic.done, missName: MirrorHalf.miss)
        // A half that does not fit stays for a moment, so that the funny creature is seen.
        if piece != fits { DispatchQueue.main.asyncAfter(deadline: .now() + 1.3) { if mine == attempt { tried = nil } } }
    }
}

// MARK: Painting

private struct MirrorPaintBoard: View {
    @ObservedObject var s: GameSession
    @State var mosaic: MirrorMosaic
    let total: Int
    @State private var last: Int?
    @State private var busy = false
    @State private var finished: Date?

    private static let restart = PuzzleCommand.restart

    var body: some View {
        VStack(spacing: 10) {
            GeometryReader { area in board(area.size) }.background(night).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                HStack(spacing: 8) {
                    ForEach(mosaic.paints, id: \.self) { pot($0) }
                    PuzzleCommand(s: s, name: Self.restart, ready: !mosaic.put.isEmpty, id: "restart") { mosaic.clean() }.frame(width: 92)
                }
                .frame(height: 66)
            }
        }
        .onAppear { s.begin(total: total, question: mosaic.question, source: mosaic.source, hint: true) }
    }

    private func pot(_ paint: MirrorPaint) -> some View {
        let chosen = mosaic.brush == paint, lit = s.hint && mosaic.next.flatMap { mosaic.want[$0] } == paint, color = Color(hex: paint.color)
        return Button {
            withAnimation(.spring(response: 0.3, dampingFraction: 0.5)) { mosaic.brush = paint }
            s.reader.preview(paint.name)
        } label: {
            Circle().fill(color).overlay(Circle().fill(LinearGradient(colors: [.white.opacity(0.35), .clear], startPoint: .top, endPoint: .bottom)))
                .overlay(Circle().strokeBorder(chosen ? Color(hex: "241C49") : lit ? gold : .white, lineWidth: chosen ? 5 : lit ? 7 : 2))
                .frame(width: 64, height: 64).scaleEffect(chosen ? 1 : 0.78)
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(paint.name) })).accessibilityLabel(paint.name).accessibilityIdentifier("pot-\(paint.rawValue)")
    }

    private func board(_ size: CGSize) -> some View {
        let mosaic = self.mosaic, help = s.hint && !s.solved ? mosaic.next : nil, solved = s.solved
        let all = mosaic.cells.joined(), left = all.map(\.x).min() ?? 0, right = all.map(\.x).max() ?? 1, top = all.map(\.y).min() ?? 0, bottom = all.map(\.y).max() ?? 1
        let unit = max(1, min(size.width * 0.92 / (right - left), size.height * 0.92 / (bottom - top)))
        let corner = CGPoint(x: (size.width - unit * (left + right)) / 2, y: (size.height - unit * (top + bottom)) / 2)
        return TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            Canvas { ctx, size in
                let clock = moment(time.date), since = solved ? CGFloat(finished.map { time.date.timeIntervalSince($0) } ?? 0) : 0
                func spot(_ point: CGPoint) -> CGPoint {
                    let at = alive(point, since, clock)
                    return CGPoint(x: at.x * unit + corner.x, y: at.y * unit + corner.y)
                }
                ctx.sky(size, clock)
                if mosaic.way == .water { water(ctx, size, clock) }
                for (i, cell) in mosaic.cells.enumerated() {
                    let paint = mosaic.paint(i), open = mosaic.twins[i] != i, count = CGFloat(cell.count)
                    let sum = cell.reduce(CGPoint.zero) { CGPoint(x: $0.x + $1.x, y: $0.y + $1.y) }, middle = spot(CGPoint(x: sum.x / count, y: sum.y / count)), corners = cell.map(spot)
                    func part(_ share: CGFloat, _ up: CGFloat) -> [CGPoint] { corners.map { CGPoint(x: middle.x + ($0.x - middle.x) * share, y: middle.y + ($0.y - middle.y) * share - up) } }
                    let points = part(0.93, 0)
                    if let paint {
                        ctx.outline(points, Color(hex: paint.color))
                        ctx.outline(points, .black.opacity(0.28))
                        ctx.outline(part(0.84, unit * 0.02), Color(hex: paint.color))
                        ctx.outline(part(0.84, unit * 0.02), .white.opacity(0.1))
                    } else if !solved {
                        ctx.outline(points, .white.opacity(open ? 0.2 : 0.07))
                    }
                    if mosaic.wrong.contains(i) { ctx.outline(points, .white, 3 + 2 * sin(clock * 8)) }
                    if let help, i == help || i == mosaic.twins[help] { ctx.outline(points, gold, 5) }
                }
                if !solved { for line in mosaic.mirrors { ctx.mirror(spot(line.from), spot(line.to), clock) } }
            }
        }
        .contentShape(Rectangle())
        .gesture(DragGesture(minimumDistance: 0).onChanged { move in
            stroke(CGPoint(x: (move.location.x - corner.x) / unit, y: (move.location.y - corner.y) / unit))
        }.onEnded { _ in
            busy = false
            if last != nil { finish() }
        })
        .accessibilityElement().accessibilityLabel(mosaic.question).accessibilityIdentifier("mosaic")
    }

    private func stroke(_ point: CGPoint) {
        guard !s.solved, let cell = mosaic.cell(point), cell != last, last != nil || !busy else { return }
        if last == nil {
            s.dismissHint()
            mosaic.begin(cell)
            busy = true
        }
        last = cell
        mosaic.touch(cell)
        if mosaic.right { finish() }
    }

    private func finish() {
        last = nil
        guard !s.solved, let result = mosaic.finish() else { return }
        if result { finished = Date() }
        s.answer(result, completionName: mosaic.end, missName: MirrorMosaic.miss)
    }

    private func water(_ ctx: GraphicsContext, _ size: CGSize, _ clock: CGFloat) {
        ctx.fill(Path(CGRect(x: 0, y: size.height / 2, width: size.width, height: size.height / 2)), with: .linearGradient(Gradient(colors: [Color(hex: "2F86B8"), Color(hex: "16456F")]), startPoint: CGPoint(x: 0, y: size.height / 2), endPoint: CGPoint(x: 0, y: size.height)))
        for i in 0...14 {
            let x = size.width * CGFloat(i * 41 % 97) / 97 + 8 * sin(clock + CGFloat(i)), y = size.height * (0.53 + 0.03 * CGFloat(i))
            ctx.line(CGPoint(x: x, y: y), CGPoint(x: x + size.width * 0.09, y: y), 3, .white.opacity(0.16))
        }
    }

    /// Where a point of the finished mosaic is, when it came alive `since` seconds ago.
    private func alive(_ point: CGPoint, _ since: CGFloat, _ clock: CGFloat) -> CGPoint {
        if since <= 0 { return point }
        let ease = min(1, since)
        switch mosaic.way {
        // It flaps.
        case .side: return CGPoint(x: 3 + (point.x - 3) * (1 - ease * (0.16 - 0.16 * cos(clock * 5))), y: point.y)
        // Waves pass in the water.
        case .water: return point.y > 4 ? CGPoint(x: point.x + ease * 0.1 * (point.y - 4) * sin(clock * 3 + point.y * 1.6), y: point.y) : point
        // It flies along the mirror.
        case .slant:
            let line = mosaic.mirrors[0], far = ease * 0.22 * sin(clock * 4) / 7
            return CGPoint(x: point.x + (line.to.x - line.from.x) * far, y: point.y + (line.to.y - line.from.y) * far)
        case .quarters:
            let x = point.x - 3, y = point.y - 3, share = 1 - ease * 0.07 * (1 + sin(clock * 4 - hypot(x, y) * 1.4))
            return CGPoint(x: 3 + x * share, y: 3 + y * share)
        case .halfTurn, .thirdTurn:
            let angle = max(0, since - 0.2) * 0.9
            return CGPoint(x: point.x * cos(angle) - point.y * sin(angle), y: point.x * sin(angle) + point.y * cos(angle))
        }
    }
}

// MARK: Folding

/// A paper with a mirror over it. `fold` goes from 0, flat, to 1, folded.
private struct MirrorSheet: View, Animatable {
    let round: MirrorFold, met: Bool, solved: Bool, folding: Bool, help: Bool
    var fold: CGFloat

    var animatableData: CGFloat {
        get { fold }
        set { fold = newValue }
    }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in Canvas { ctx, size in draw(ctx, size, moment(time.date)) } }
    }

    private func draw(_ ctx: GraphicsContext, _ size: CGSize, _ clock: CGFloat) {
        let r = min(size.width, size.height) * 0.39, beat = solved && !folding ? 1 + 0.04 * sin(clock * 5) : 1
        func spot(_ point: CGPoint) -> CGPoint { CGPoint(x: size.width / 2 + point.x * r * beat, y: size.height / 2 + point.y * r * beat) }
        func ends(_ angle: CGFloat, _ long: CGFloat) -> [CGPoint] { [spot(around(angle, -long)), spot(around(angle, long))] }
        let color = Color(hex: "FFB347"), outline = round.paper.outline
        ctx.sky(size, clock)
        ctx.stroke(Path(ellipseIn: CGRect(x: size.width / 2 - r * 1.16, y: size.height / 2 - r * 1.16, width: r * 2.32, height: r * 2.32)), with: .color(.white.opacity(0.12)), lineWidth: 2)
        if fold > 0 {
            let across = around(round.angle + 90), turn = 1 - cos(fold * .pi)
            let flap = MirrorFold.cut(outline, across, 1).map { point -> CGPoint in
                let far = (point.x * across.x + point.y * across.y) * turn
                return spot(CGPoint(x: point.x - across.x * far, y: point.y - across.y * far))
            }
            // What was there, what stays, and the part that comes over it.
            ctx.outline(outline.map(spot), .white.opacity(0.13))
            ctx.outline(MirrorFold.cut(outline, across, -1).map(spot), color)
            ctx.outline(flap, fold < 0.5 ? color : Color(hex: met ? "8BE08F" : "FF7F6B").opacity(0.82))
        } else {
            let low = outline.map(spot).map { CGPoint(x: $0.x, y: $0.y + r * 0.03) }
            ctx.outline(low, Color(hex: "A6742E"))
            ctx.outline(outline.map(spot), color)
            ctx.outline(outline.map { spot(CGPoint(x: $0.x * 0.88, y: $0.y * 0.88)) }, Color(hex: "FFC974"))
        }
        for axis in round.found {
            let line = ends(axis, 1.1)
            ctx.line(line[0], line[1], 5, Color(hex: "FFE08A"))
        }
        if help, let axis = round.next { for end in ends(axis, 1.16) { ctx.dot(end, 20, gold.opacity(Double(0.6 + 0.3 * sin(clock * 6)))) } }
        if !solved || folding {
            let line = ends(round.angle, 1.16)
            ctx.mirror(line[0], line[1], clock)
            for end in line {
                ctx.dot(end, 15, .white)
                ctx.dot(end, 10, Color(hex: "3FA9C9"))
            }
        }
    }
}

private struct MirrorFoldBoard: View {
    @ObservedObject var s: GameSession
    @State var round: MirrorFold
    let total: Int
    @State private var fold: CGFloat = 0
    @State private var folding = false
    @State private var met = false

    var body: some View {
        VStack(spacing: 10) {
            if round.all { label("קווי מראה: \(round.found.count)", 19).padding(.horizontal, 14).padding(.vertical, 6).background(Color(hex: "E3F1FB"), in: RoundedRectangle(cornerRadius: 14)) }
            GeometryReader { area in
                MirrorSheet(round: round, met: met, solved: s.solved, folding: folding, help: s.hint && !s.solved, fold: fold)
                    .contentShape(Rectangle())
                    .teaches("paper", !s.solved) { size in Teacher.around(CGPoint(x: size.width / 2, y: size.height / 2), min(size.width, size.height) * 0.36, from: -30, to: 40) }
                    .gesture(DragGesture(minimumDistance: 0).onChanged { move in
                        let x = move.location.x - area.size.width / 2, y = move.location.y - area.size.height / 2
                        guard !s.solved, !folding, hypot(x, y) > 24 else { return }
                        s.dismissHint()
                        round.angle = (atan2(y, x) * 180 / .pi + 360).truncatingRemainder(dividingBy: 180)
                    })
                    .accessibilityElement().accessibilityLabel(round.question).accessibilityIdentifier("paper")
            }
            .background(night).clipShape(RoundedRectangle(cornerRadius: 24))
            if !s.solved {
                HStack(spacing: 10) {
                    if round.all {
                        PuzzleCommand(s: s, name: MirrorFold.noMore, color: s.hint && round.next == nil ? "FFC23C" : "E6E0F5", ready: !folding, id: "no-more") {
                            guard !folding else { return }
                            s.dismissHint()
                            s.answer(round.finished, completionName: MirrorFold.foundAll, missName: MirrorFold.notDone)
                        }
                    }
                    PuzzleCommand(s: s, name: MirrorFold.foldIt, sign: "↷", color: "BFEFC4", ready: !folding, id: "fold", act: crease)
                }
                .frame(height: 62)
            }
        }
        .onAppear { s.begin(total: total, question: round.question, source: round.source, hint: true) }
    }

    /// The paper is folded first, and only then is it told whether the parts meet.
    private func crease() {
        guard !folding, !s.solved else { return }
        s.dismissHint()
        folding = true
        met = round.near != nil
        if let axis = round.near { round.angle = axis }
        withAnimation(.easeInOut(duration: 0.65)) { fold = 1 }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.65) {
            let before = round.found.count
            if let result = round.fold() {
                s.answer(result, completionName: MirrorFold.matches, missName: MirrorFold.miss)
            } else if round.found.count > before {
                s.reader.preview(MirrorFold.matches)
            }
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.35) { withAnimation(.easeInOut(duration: 0.45)) { fold = 0 } }
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.8) { folding = false }
    }
}
