import SwiftUI

/// One picture bead. The picture is an illustration shared with the other games. Keep in sync with Compose.
struct RhymeWord: Hashable {
    let id, name, picture: String

    init(_ id: String, _ name: String, _ picture: String? = nil) {
        self.id = id
        self.name = name
        self.picture = picture ?? "object_\(id)"
    }
}

/// Words that rhyme from the stressed vowel on. `ending` is how all of them end in writing.
struct RhymeFamily {
    let ending: String
    let words: [RhymeWord]

    private static let shortPairs = [
        RhymeFamily(ending: "ר", words: [RhymeWord("candle", "נר"), RhymeWord("bouquet", "זר")]),
        RhymeFamily(ending: "וף", words: [RhymeWord("monkey", "קוף", "organism_monkey"), RhymeWord("drum", "תוף")]),
        RhymeFamily(ending: "ד", words: [RhymeWord("hand", "יד"), RhymeWord("jug", "כד")]),
        RhymeFamily(ending: "ף", words: [RhymeWord("nose", "אף"), RhymeWord("spoon", "כף")]),
        RhymeFamily(ending: "ן", words: [RhymeWord("tooth", "שן"), RhymeWord("nest", "קן")]),
    ]
    private static let firstPairs = [
        RhymeFamily(ending: "ית", words: [RhymeWord("house", "בית"), RhymeWord("olive", "זית")]),
    ]
    private static let catPair = RhymeFamily(ending: "תול", words: [RhymeWord("cat", "חתול"), RhymeWord("diaper", "חיתול")])
    private static let sailPair = RhymeFamily(ending: "ירה", words: [RhymeWord("boat", "סירה"), RhymeWord("castle", "טירה")])
    private static let longPairs = [
        catPair,
        RhymeFamily(ending: "לון", words: [RhymeWord("balloon", "בלון"), RhymeWord("window", "חלון")]),
        RhymeFamily(ending: "גל", words: [RhymeWord("leg", "רגל"), RhymeWord("flag", "דגל")]),
        RhymeFamily(ending: "רח", words: [RhymeWord("flower", "פרח"), RhymeWord("ice", "קרח")]),
        RhymeFamily(ending: "יטה", words: [RhymeWord("bed", "מיטה"), RhymeWord("wheat", "חיטה", "organism_wheat")]),
        RhymeFamily(ending: "ין", words: [RhymeWord("eye", "עין"), RhymeWord("wine", "יין")]),
        RhymeFamily(ending: "יל", words: [RhymeWord("elephant", "פיל"), RhymeWord("coat", "מעיל")]),
    ]
    private static let threes = [
        RhymeFamily(ending: "ייה", words: [RhymeWord("umbrella", "מטרייה"), RhymeWord("mushroom", "פטרייה"),
                                           RhymeWord("cookie", "עוגייה"), RhymeWord("candy", "סוכרייה")]),
        RhymeFamily(ending: "יים", words: [RhymeWord("glasses", "משקפיים"), RhymeWord("bicycle", "אופניים"),
                                           RhymeWord("pants", "מכנסיים"), RhymeWord("socks", "גרביים"),
                                           RhymeWord("scissors", "מספריים")]),
        RhymeFamily(ending: "ון", words: [RhymeWord("balloon", "בלון"), RhymeWord("window", "חלון"), RhymeWord("lemon", "לימון"),
                                          RhymeWord("bell", "פעמון"), RhymeWord("clock", "שעון"), RhymeWord("pencil", "עיפרון")]),
        RhymeFamily(ending: "ית", words: [RhymeWord("car", "מכונית"), RhymeWord("taxi", "מונית"), RhymeWord("rocket", "חללית")]),
        RhymeFamily(ending: "ין", words: [RhymeWord("crocodile", "תנין"), RhymeWord("dolphin", "דולפין", "organism_dolphin"),
                                          RhymeWord("penguin", "פינגווין", "organism_penguin")]),
    ]

    static func all(_ level: Level) -> [RhymeFamily] {
        switch level {
        case .baby: shortPairs + firstPairs + [catPair, sailPair]
        case .little: longPairs + shortPairs
        default: threes
        }
    }
}

/// The rules of one round, kept apart from the view.
struct RhymeBoard {
    static let pairQuestion = "מתחו חוט בין שתי מילים שמתחרזות"
    static let threeQuestion = "השחילו יחד שלוש מילים שמתחרזות"

    let families: [RhymeFamily]
    /// Pairs stand on two sides, the first half on the right. Longer strings lie around a ring.
    let beads: [RhymeWord]
    /// Finished families in the order they were threaded.
    private(set) var found = [Int]()
    /// Beads on the loose thread.
    private(set) var strung = [Int]()

    /// How many beads make a string.
    var length: Int { families[0].words.count }
    var pairs: Bool { length == 2 }

    init(families: [RhymeFamily]) {
        self.families = families
        let laid = families.map { $0.words.shuffled() }
        guard families[0].words.count == 2 else {
            beads = laid.flatMap { $0 }.shuffled()
            return
        }
        let right = laid.indices.shuffled()
        var left = right.shuffled()
        // Straight lines all the way would give the rhymes away.
        while families.count > 2 && left == right { left.shuffle() }
        beads = right.map { laid[$0][0] } + left.map { laid[$0][1] }
    }

    func family(_ bead: Int) -> Int { families.firstIndex { $0.words.contains(beads[bead]) }! }
    func side(_ bead: Int) -> Bool { bead < beads.count / 2 }

    /// Returns false when the thread snaps, and true when the last string is complete.
    mutating func thread(_ bead: Int) -> Bool? {
        guard beads.indices.contains(bead), !found.contains(family(bead)), !strung.contains(bead) else { return nil }
        // Another bead of the same side replaces the first one.
        if pairs && strung.count == 1 && side(strung[0]) == side(bead) { strung = [] }
        let next = strung + [bead]
        guard family(next[0]) == family(bead) else {
            strung = []
            return false
        }
        if next.count < length {
            strung = next
            return nil
        }
        strung = []
        found.append(family(bead))
        return found.count == families.count ? true : nil
    }

    mutating func drop() { strung = [] }

    /// Rhymes and beads are the same word in Hebrew, so every rhyme found is threaded on a string of beads.
    static func deal(level: Level) -> [RhymeBoard] {
        let families = RhymeFamily.all(level).shuffled()
        if level == .big {
            // Every family rests in at least one round and every round differs from the last.
            return (0..<4).map { round in
                RhymeBoard(families: (0..<3).map { index in
                    let family = families[(index + round) % families.count]
                    return RhymeFamily(ending: family.ending, words: Array(family.words.shuffled().prefix(3)))
                })
            }
        }
        let size = level == .baby ? 2 : 4
        return (0..<(level == .baby ? 4 : 3)).map { RhymeBoard(families: Array(families[($0 * size)..<(($0 + 1) * size)])) }
    }
}

struct RhymeGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [RhymeBoard]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                RhymeTray(s: s, board: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "RHYMES:\(s.level.rawValue)",
                                               signature: { $0.map { $0.beads.map(\.id).joined(separator: ",") }.joined(separator: ";") }) {
                    RhymeBoard.deal(level: s.level)
                }
            }
        }
    }
}

private struct BeadPlace {
    var at: CGPoint
    var side: CGFloat
}

/// The finished necklace hangs over the board, and fills it once the round is solved.
private struct RhymeLayout {
    let size: CGSize
    let count: Int
    let pairs: Bool

    var top: CGFloat { size.width < 600 ? 62 : 74 }

    func loose(_ bead: Int) -> BeadPlace {
        let room = size.height - top, middle = size.width / 2
        if pairs {
            let rows = count / 2
            let side = min(room / CGFloat(rows) * 0.88, size.width * 0.32, 150)
            let reach = min(size.width * 0.32, 290)
            return BeadPlace(at: CGPoint(x: middle + (bead < rows ? reach : -reach),
                                         y: top + room * (CGFloat(bead % rows) + 0.5) / CGFloat(rows)), side: side)
        }
        let side = min(size.width * 0.235, room * 0.235, 112)
        // The name under each bead needs a little room as well.
        let spot = ring((min(size.width, 800) - side) / 2 * 0.95, (room - side - 40) / 2, CGFloat(bead) / CGFloat(count))
        return BeadPlace(at: CGPoint(x: middle + spot.x, y: top + room / 2 - 10 + spot.y), side: side)
    }

    /// A point on an ellipse, after walking the given share of its outline from the top.
    private func ring(_ across: CGFloat, _ down: CGFloat, _ share: CGFloat) -> CGPoint {
        let points = (0...180).map { step -> CGPoint in
            let angle = Double(step) / 90 * .pi - .pi / 2
            return CGPoint(x: CGFloat(cos(angle)) * across, y: CGFloat(sin(angle)) * down)
        }
        let walks = zip(points, points.dropFirst()).map { hypot($1.x - $0.x, $1.y - $0.y) }
        var left = walks.reduce(0, +) * share
        for (index, walk) in walks.enumerated() {
            left -= walk
            if left < 0 { return points[index] }
        }
        return points[0]
    }

    func strung(order: Int, index: Int, length: Int, families: Int, solved: Bool) -> BeadPlace {
        if solved {
            // Each rhyme gets its own string, with the words below the pictures.
            let side = min(size.width / CGFloat(length) * 0.66, size.height / CGFloat(families) * 0.64, 128)
            let step = min(size.width / CGFloat(length), side * 1.7)
            return BeadPlace(at: CGPoint(x: size.width / 2 + (CGFloat(length - 1) / 2 - CGFloat(index)) * step,
                                         y: size.height * (CGFloat(order) + 0.5) / CGFloat(families) - side * 0.12), side: side)
        }
        let total = CGFloat(families * length)
        let share = (CGFloat(order * length + index) + 0.7) / (total + 0.4)
        return BeadPlace(at: cord(share), side: min(size.width * 0.94 / total * 0.92, top * 0.68))
    }

    /// A point on the hanging cord, from its right end to its left end.
    func cord(_ share: CGFloat) -> CGPoint {
        CGPoint(x: size.width * (0.97 - 0.94 * share), y: (0.3 + 0.34 * 4 * share * (1 - share)) * top)
    }
}

/// A line whose points move together with the beads.
private struct BeadString: Shape {
    var points: [CGPoint]

    var animatableData: BeadVector {
        get { BeadVector(values: points.flatMap { [$0.x, $0.y] }) }
        set {
            guard newValue.values.count == points.count * 2 else { return }
            points = points.indices.map { CGPoint(x: newValue.values[$0 * 2], y: newValue.values[$0 * 2 + 1]) }
        }
    }

    func path(in rect: CGRect) -> Path {
        var path = Path()
        guard points.count > 1 else { return path }
        path.addLines(points)
        return path
    }
}

private struct BeadVector: VectorArithmetic {
    var values: [CGFloat]

    static var zero: BeadVector { BeadVector(values: []) }
    var magnitudeSquared: Double { values.reduce(0) { $0 + Double($1 * $1) } }

    mutating func scale(by rhs: Double) { values = values.map { $0 * CGFloat(rhs) } }

    private static func merge(_ a: BeadVector, _ b: BeadVector, _ join: (CGFloat, CGFloat) -> CGFloat) -> BeadVector {
        BeadVector(values: (0..<max(a.values.count, b.values.count)).map {
            join($0 < a.values.count ? a.values[$0] : 0, $0 < b.values.count ? b.values[$0] : 0)
        })
    }

    static func + (a: BeadVector, b: BeadVector) -> BeadVector { merge(a, b, +) }
    static func - (a: BeadVector, b: BeadVector) -> BeadVector { merge(a, b, -) }
}

private struct RhymeTray: View {
    @ObservedObject var s: GameSession
    @State var board: RhymeBoard
    let total: Int
    @State private var finger: CGPoint?
    @State private var dragging = false
    /// A snapped or finished thread ends the drag, even if the finger is still down.
    @State private var released = false
    @State private var start: Int?
    @State private var missed = [Int]()
    @State private var snap: CGFloat = 0

    private static let threads = [Color(hex: "16806E"), Color(hex: "D9542B"), Color(hex: "5A63C4"), Color(hex: "B8397F")]
    private static let loose = Color(hex: "E79D13")

    private var hinted: Int? {
        guard s.hint else { return nil }
        return board.strung.first.map(board.family) ?? board.families.indices.first { !board.found.contains($0) }
    }

    var body: some View {
        GeometryReader { area in
            let layout = RhymeLayout(size: area.size, count: board.beads.count, pairs: board.pairs)
            let places = board.beads.indices.map { place($0, layout) }
            ZStack {
                if !s.solved { tray(layout) }
                ForEach(Array(board.found.enumerated()), id: \.element) { order, family in
                    line(members(family).map { places[$0].at }, Self.threads[order % Self.threads.count])
                }
                line(board.strung.map { places[$0].at } + (board.strung.isEmpty ? [] : [finger].compactMap { $0 }), Self.loose)
                    .animation(nil, value: finger)
                if snap > 0 && missed.count == 2 { broken(places[missed[0]].at, places[missed[1]].at) }
                ForEach(board.beads.indices, id: \.self) { bead($0, places[$0]) }
            }
            .frame(width: area.size.width, height: area.size.height)
            .contentShape(Rectangle())
            .simultaneousGesture(DragGesture(minimumDistance: 8, coordinateSpace: .local)
                .onChanged { drag($0, places) }
                .onEnded { _ in endDrag() })
        }
        // Positions are measured from the left on both platforms.
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .accessibilityElement(children: .contain).accessibilityIdentifier("rhyme-board")
        .onAppear {
            s.begin(total: total, question: board.pairs ? RhymeBoard.pairQuestion : RhymeBoard.threeQuestion,
                    source: "הקשיבו לסוף המילה", hint: true)
            s.onNumber = { index in choose(index) }
        }
    }

    private func members(_ family: Int) -> [Int] { board.beads.indices.filter { board.family($0) == family } }

    private func place(_ bead: Int, _ layout: RhymeLayout) -> BeadPlace {
        let family = board.family(bead)
        guard let order = board.found.firstIndex(of: family) else { return layout.loose(bead) }
        return layout.strung(order: order, index: members(family).firstIndex(of: bead)!, length: board.length,
                             families: board.families.count, solved: s.solved)
    }

    private func choose(_ bead: Int) {
        guard !s.solved, board.beads.indices.contains(bead) else { return }
        s.dismissHint()
        let before = board.strung + [bead]
        var next = board
        let result = next.thread(bead)
        withAnimation(.spring(response: 0.55, dampingFraction: 0.75)) { board = next }
        let name = board.beads[bead].name
        switch result {
        case true?: withAnimation(.spring(response: 0.55, dampingFraction: 0.75)) { s.answer(true, completionName: name) }
        case false?:
            missed = Array(before.suffix(2))
            snap = 1
            withAnimation(.linear(duration: 0.65)) { snap = 0 }
            s.answer(false)
        case nil: s.reader.preview(name)
        }
    }

    private func drag(_ value: DragGesture.Value, _ places: [BeadPlace]) {
        guard !s.solved, !released else { return }
        func bead(at point: CGPoint) -> Int? {
            board.beads.indices.first {
                !board.found.contains(board.family($0)) && hypot(places[$0].at.x - point.x, places[$0].at.y - point.y) < places[$0].side / 2
            }
        }
        if !dragging {
            dragging = true
            start = bead(at: value.startLocation)
            if let start, !board.strung.contains(start) {
                board.drop()
                choose(start)
            }
        }
        guard let start else { return }
        finger = value.location
        // The thread passes over a bead of its own side without picking it up.
        guard let over = bead(at: value.location), !board.strung.contains(over),
              !(board.pairs && board.side(over) == board.side(start)) else { return }
        choose(over)
        if board.strung.isEmpty {
            released = true
            finger = nil
        }
    }

    private func endDrag() {
        if start != nil { board.drop() }
        finger = nil
        start = nil
        dragging = false
        released = false
    }

    private func line(_ points: [CGPoint], _ color: Color) -> some View {
        ZStack {
            BeadString(points: points).stroke(.white, style: StrokeStyle(lineWidth: 10, lineCap: .round, lineJoin: .round))
            BeadString(points: points).stroke(color, style: StrokeStyle(lineWidth: 5, lineCap: .round, lineJoin: .round))
        }
        .allowsHitTesting(false)
    }

    /// The thread snaps in the middle and both ends fall.
    private func broken(_ a: CGPoint, _ b: CGPoint) -> some View {
        SnappedThread(from: a, to: b, amount: snap)
            .stroke(Color(hex: "B53121"), style: StrokeStyle(lineWidth: 5, lineCap: .round))
            .allowsHitTesting(false)
    }

    /// The jeweller's tray that holds the loose beads, and the hanging cord above it.
    private func tray(_ layout: RhymeLayout) -> some View {
        ZStack(alignment: .top) {
            RoundedRectangle(cornerRadius: 28)
                .fill(LinearGradient(colors: [Color(hex: "E3F1EC"), Color(hex: "CFE6DE")], startPoint: .top, endPoint: .bottom))
                .overlay(RoundedRectangle(cornerRadius: 28).strokeBorder(Color(hex: "9CC7B8"), lineWidth: 2))
                .padding(.top, layout.top)
            Canvas { ctx, _ in
                var cord = Path()
                cord.addLines((0...30).map { layout.cord(CGFloat($0) / 30) })
                ctx.stroke(cord, with: .color(Color(hex: "B08A55")), style: StrokeStyle(lineWidth: 3, lineCap: .round))
                for end in [layout.cord(0), layout.cord(1)] {
                    ctx.fill(Path(ellipseIn: CGRect(x: end.x - 5, y: end.y - 5, width: 10, height: 10)), with: .color(Color(hex: "D9A441")))
                }
            }
        }
        .allowsHitTesting(false)
    }

    private func bead(_ index: Int, _ place: BeadPlace) -> some View {
        let word = board.beads[index], family = board.family(index)
        let order = board.found.firstIndex(of: family)
        let lit = order == nil && (board.strung.contains(index) || hinted == family)
        let shade = order.map { Self.threads[$0 % Self.threads.count] } ?? (lit ? Self.loose : Color(hex: "D5B98A"))
        return Button { choose(index) } label: {
            ZStack {
                Circle().fill(RadialGradient(colors: [.white, Color(hex: "FFF3DA")], center: .center, startRadius: 0, endRadius: place.side / 2))
                Circle().strokeBorder(shade, lineWidth: place.side * (lit ? 0.075 : 0.05))
                if let picture = Art.load(word.picture) {
                    Image(uiImage: picture).resizable().scaledToFit().frame(width: place.side * 0.62, height: place.side * 0.62)
                }
            }
            .frame(width: place.side, height: place.side)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .overlay(alignment: .bottom) {
            if s.solved || !board.pairs && order == nil {
                // The shared ending only lights up after the rhyme was found by ear.
                label(word.name, ending: board.families[family].ending.count, color: s.solved ? shade : Color.ink)
                    .font(.custom("Assistant-ExtraLight", size: s.solved ? 20 : 16).weight(.bold)).fixedSize()
                    .padding(.horizontal, 6).background(Color.paper.opacity(0.85), in: RoundedRectangle(cornerRadius: 8))
                    .offset(y: 27)
            }
        }
        .modifier(BeadShake(amount: missed.contains(index) ? snap : 0))
        .position(place.at)
        .allowsHitTesting(order == nil && !s.solved)
        .accessibilityElement(children: .ignore).accessibilityLabel(word.name).accessibilityAddTraits(.isButton)
        .accessibilityIdentifier("rhyme-\(word.id)")
    }

    private func label(_ name: String, ending: Int, color: Color) -> Text {
        Text(String(name.dropLast(ending))).foregroundColor(Color.ink) + Text(String(name.suffix(ending))).foregroundColor(color)
    }
}

private struct SnappedThread: Shape {
    let from, to: CGPoint
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func path(in rect: CGRect) -> Path {
        var path = Path()
        guard amount > 0 else { return path }
        for (a, b) in [(from, to), (to, from)] {
            path.move(to: a)
            path.addLine(to: CGPoint(x: a.x + (b.x - a.x) * 0.42 * amount, y: a.y + (b.y - a.y) * 0.42 * amount + (1 - amount) * 60))
        }
        return path
    }
}

private struct BeadShake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: CGFloat(sin(Double(amount) * 24)) * 9 * amount, y: 0))
    }
}
