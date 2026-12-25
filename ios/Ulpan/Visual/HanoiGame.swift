import SwiftUI

/// From the smallest to the largest.
enum HanoiRing: Int, CaseIterable {
    case red, yellow, green, blue, purple

    var name: String {
        switch self {
        case .red: "טבעת אדומה"
        case .yellow: "טבעת צהובה"
        case .green: "טבעת ירוקה"
        case .blue: "טבעת כחולה"
        case .purple: "טבעת סגולה"
        }
    }

    /// Light above, dark below.
    var colors: [Color] {
        switch self {
        case .red: ["EE8F81", "E5533D", "B34130"].map { Color(hex: $0) }
        case .yellow: ["F9D17A", "F5B833", "BF9028"].map { Color(hex: $0) }
        case .green: ["90CF9E", "55B56A", "428D53"].map { Color(hex: $0) }
        case .blue: ["82B6E4", "3F8FD6", "3170A7"].map { Color(hex: $0) }
        case .purple: ["BA9CDC", "9566C9", "74509D"].map { Color(hex: $0) }
        }
    }
}

/// Rings on three pegs, and the peg on which the whole tower should stand. `start` says on which peg each ring is, from the smallest.
/// With `neighbors` a ring moves only to the next peg. Keep everything here in sync with Compose.
struct HanoiTowers {
    static let pegs = 3

    let start: [Int], goal: Int, neighbors: Bool
    private var table = [Int]()

    init(_ start: [Int], goal: Int, neighbors: Bool = false) {
        self.start = start
        self.goal = goal
        self.neighbors = neighbors
        table = distances()
    }

    /// The fewest moves from the start.
    var best: Int { left(start) }

    private func code(_ at: [Int]) -> Int { at.reduce(0) { $0 * Self.pegs + $1 } }
    func left(_ at: [Int]) -> Int { table[code(at)] }
    func top(_ at: [Int], _ peg: Int) -> Int? { at.firstIndex(of: peg) }
    func near(_ from: Int, _ to: Int) -> Bool { !neighbors || abs(from - to) <= 1 }
    func may(_ at: [Int], _ ring: Int, _ peg: Int) -> Bool { peg != at[ring] && (top(at, peg) ?? Int.max) > ring && near(at[ring], peg) }

    /// Every place that is one move away: the ring, and where everything is after it.
    func moves(_ at: [Int]) -> [(ring: Int, after: [Int])] {
        var found = [(ring: Int, after: [Int])]()
        for from in 0..<Self.pegs {
            guard let ring = top(at, from) else { continue }
            for peg in 0..<Self.pegs where may(at, ring, peg) {
                var after = at
                after[ring] = peg
                found.append((ring, after))
            }
        }
        return found
    }

    /// Every move can be made back, so the way is counted from the finished tower.
    private func distances() -> [Int] {
        var found = [Int](repeating: -1, count: start.reduce(1) { size, _ in size * Self.pegs })
        var edge = [[Int](repeating: goal, count: start.count)], steps = 0
        found[code(edge[0])] = 0
        while !edge.isEmpty {
            steps += 1
            var next = [[Int]]()
            for place in edge {
                for move in moves(place) where found[code(move.after)] < 0 {
                    found[code(move.after)] = steps
                    next.append(move.after)
                }
            }
            edge = next
        }
        return found
    }
}

/// A wooden toy. A ring is lifted with a tap or a drag, and a large ring never lies on a small one.
struct HanoiToy {
    static let done = "איזה מגדל!", largeOnSmall = "גדולה לא על קטנה!", onlyNeighbor = "רק לעמוד השכן!"
    static let onFlag = "בונים מגדל בעמוד עם הדגל!", byNeighbors = "בונים מגדל, רק מעמוד לשכן!"

    let towers: HanoiTowers
    private var steps: [[Int]]
    private(set) var leapt = false

    init(_ towers: HanoiTowers) {
        self.towers = towers
        steps = [towers.start]
    }

    var question: String { towers.neighbors ? Self.byNeighbors : Self.onFlag }
    var source: String { towers.neighbors ? "מעבירים טבעת רק לעמוד הסמוך, ולא מניחים גדולה על קטנה" : "מעבירים טבעת אחת בכל פעם, ולא מניחים גדולה על קטנה" }
    var at: [Int] { steps[steps.count - 1] }
    var made: Int { steps.count - 1 }
    var miss: String { leapt ? Self.onlyNeighbor : Self.largeOnSmall }
    var next: (ring: Int, after: [Int])? { towers.moves(at).min { towers.left($0.after) < towers.left($1.after) } }

    mutating func move(_ ring: Int, to peg: Int) -> Bool? {
        guard at[ring] != peg, towers.top(at, at[ring]) == ring else { return nil }
        guard towers.may(at, ring, peg) else {
            leapt = !towers.near(at[ring], peg)
            return false
        }
        var after = at
        after[ring] = peg
        steps.append(after)
        return after.allSatisfy { $0 == towers.goal } ? true : nil
    }

    mutating func undo(all: Bool) {
        if all { steps = [steps[0]] } else if steps.count > 1 { steps.removeLast() }
    }

    static func deal(level: Level) -> [HanoiToy] {
        /// Rings that are scattered, so that the way is as long as it should be.
        func scattered(_ rings: Int, _ way: ClosedRange<Int>, neighbors: Bool = false) -> HanoiTowers {
            while true {
                let towers = HanoiTowers((0..<rings).map { _ in Int.random(in: 0..<HanoiTowers.pegs) }, goal: Int.random(in: 0..<HanoiTowers.pegs), neighbors: neighbors)
                if way.contains(towers.best) { return towers }
            }
        }
        func tower(_ rings: Int) -> HanoiTowers {
            let pegs = Array(0..<HanoiTowers.pegs).shuffled()
            return HanoiTowers([Int](repeating: pegs[0], count: rings), goal: pegs[1])
        }
        let rounds: [HanoiTowers]
        switch level {
        case .baby: rounds = [scattered(2, 2...3), scattered(3, 2...4), scattered(3, 4...6)]
        case .little: rounds = [scattered(3, 4...6), tower(3), scattered(4, 6...8)]
        case .big: rounds = [scattered(4, 8...12), tower(4), scattered(5, 9...14)]
        case .teen: rounds = [scattered(3, 12...20, neighbors: true), tower(5), scattered(5, 18...28)]
        }
        return rounds.map(HanoiToy.init)
    }
}

struct HanoiGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [HanoiToy]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) { HanoiBoard(s: s, toy: rounds[s.stage], total: rounds.count).id(s.stage).environment(\.layoutDirection, .leftToRight) }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "TOWER_OF_HANOI:\(s.level.rawValue)", signature: { $0.map { "\($0.towers.start)\($0.towers.goal)" }.joined(separator: ";") }) {
                    HanoiToy.deal(level: s.level)
                }
            }
        }
    }
}

@ViewBuilder private func art(_ name: String) -> some View {
    if let image = Art.load("object_\(name)") { Image(uiImage: image).resizable().scaledToFit() }
}

private func label(_ text: String, _ size: CGFloat, _ color: Color = .ink) -> some View {
    Text(text).font(.custom("Assistant-ExtraLight", size: size).weight(.heavy)).foregroundStyle(color).multilineTextAlignment(.center).minimumScaleFactor(0.6).environment(\.layoutDirection, .rightToLeft)
}

private func moment(_ date: Date) -> Double { date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 1000) }

/// The sizes of the toy on its table.
private struct HanoiScene {
    let count: Int, wide: CGFloat, tall: CGFloat

    var column: CGFloat { wide / CGFloat(HanoiTowers.pegs) }
    var floor: CGFloat { tall * 0.86 }
    var thick: CGFloat { max(1, min(62, tall * 0.56 / CGFloat(count + 1))) }
    var pole: CGFloat { thick * (CGFloat(count) + 0.9) }
    func middle(_ peg: Int) -> CGFloat { column * (CGFloat(peg) + 0.5) }
    func width(_ ring: Int) -> CGFloat { max(1, column * (0.42 + 0.52 * CGFloat(ring + 1) / CGFloat(count))) }
    func peg(_ x: CGFloat) -> Int { min(HanoiTowers.pegs - 1, max(0, Int(x / max(1, column)))) }
}

/// The wall with its window, the table and the three pegs on their board.
private struct HanoiRoom: View {
    let scene: HanoiScene, neighbors: Bool

    var body: some View {
        Canvas { ctx, size in
            let ground = scene.floor, wood = Color(hex: "C48A4F")
            ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: [Color(hex: "FFF3D6"), Color(hex: "FFE3B0")]), startPoint: .zero, endPoint: CGPoint(x: 0, y: size.height)))
            for i in 0...11 {
                let x = size.width * CGFloat(i * 29 % 100) / 100, y = ground * 0.62 * CGFloat(i * 47 % 100) / 100, r = CGFloat(14 + i % 4 * 7)
                ctx.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2)), with: .color(.white.opacity(0.2)))
            }
            window(ctx, size)
            ctx.fill(Path(CGRect(x: 0, y: ground + 14, width: size.width, height: size.height)), with: .color(Color(hex: "D9A066")))
            ctx.fill(Path(CGRect(x: 0, y: ground + 14, width: size.width, height: 5)), with: .color(wood))
            for peg in 0..<HanoiTowers.pegs {
                let x = scene.middle(peg)
                ctx.fill(Path(roundedRect: CGRect(x: x - 6, y: ground - scene.pole, width: 12, height: scene.pole), cornerRadius: 6),
                         with: .linearGradient(Gradient(colors: [Color(hex: "B97B45"), Color(hex: "E8B981"), Color(hex: "A86C38")]), startPoint: CGPoint(x: x - 6, y: 0), endPoint: CGPoint(x: x + 6, y: 0)))
                if neighbors { board(ctx, CGRect(x: scene.column * CGFloat(peg) + 10, y: ground, width: max(1, scene.column - 20), height: 18)) }
            }
            if !neighbors { return board(ctx, CGRect(x: 10, y: ground, width: max(1, size.width - 20), height: 18)) }
            // Arrows show that a ring passes only between neighbors.
            for peg in 1..<HanoiTowers.pegs {
                let x = scene.column * CGFloat(peg), y = ground + (size.height - ground) * 0.62
                var arrow = Path()
                arrow.move(to: CGPoint(x: x - 20, y: y - 10))
                arrow.addLine(to: CGPoint(x: x - 30, y: y))
                arrow.addLine(to: CGPoint(x: x - 20, y: y + 10))
                arrow.move(to: CGPoint(x: x - 30, y: y))
                arrow.addLine(to: CGPoint(x: x + 30, y: y))
                arrow.move(to: CGPoint(x: x + 20, y: y - 10))
                arrow.addLine(to: CGPoint(x: x + 30, y: y))
                arrow.addLine(to: CGPoint(x: x + 20, y: y + 10))
                ctx.stroke(arrow, with: .color(.white), style: StrokeStyle(lineWidth: 5, lineCap: .round, lineJoin: .round))
            }
        }
        .allowsHitTesting(false).accessibilityHidden(true)
    }

    private func board(_ ctx: GraphicsContext, _ rect: CGRect) { ctx.fill(Path(roundedRect: rect, cornerRadius: 9), with: .color(Color(hex: "9A6236"))) }

    /// When there is place for it.
    private func window(_ ctx: GraphicsContext, _ size: CGSize) {
        let high = scene.floor - scene.pole - 110, wide = min(size.width * 0.5, high * 1.3), wood = Color(hex: "C48A4F")
        guard high > 90 else { return }
        let glass = CGRect(x: (size.width - wide) / 2, y: 24, width: wide, height: high)
        ctx.fill(Path(roundedRect: glass.insetBy(dx: -8, dy: -8), cornerRadius: 12), with: .color(wood))
        ctx.fill(Path(glass), with: .linearGradient(Gradient(colors: [Color(hex: "8FD3F5"), Color(hex: "DDF3FC")]), startPoint: glass.origin, endPoint: CGPoint(x: glass.minX, y: glass.maxY)))
        func circle(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: CGRect(x: glass.minX + wide * x - high * r, y: glass.minY + high * y - high * r, width: high * r * 2, height: high * r * 2)), with: .color(color))
        }
        circle(0.78, 0.24, 0.13, Color(hex: "FFD35A"))
        circle(0.2, 0.42, 0.1, .white)
        circle(0.3, 0.42, 0.13, .white)
        circle(0.4, 0.42, 0.1, .white)
        ctx.fill(Path(CGRect(x: glass.midX - 3.5, y: glass.minY, width: 7, height: high)), with: .color(wood))
        ctx.fill(Path(CGRect(x: glass.minX, y: glass.minY + high * 0.6 - 3.5, width: wide, height: 7)), with: .color(wood))
    }
}

/// A polished ring, seen from its side.
private struct HanoiWood: View {
    let ring: HanoiRing, lit: Bool, size: CGSize

    var body: some View {
        let round = RoundedRectangle(cornerRadius: size.height * 0.46)
        round.fill(LinearGradient(colors: ring.colors, startPoint: .top, endPoint: .bottom))
            .overlay(alignment: .top) { Capsule().fill(.white.opacity(0.4)).frame(width: size.width * 0.82, height: size.height * 0.13).padding(.top, size.height * 0.17) }
            .overlay { if lit { round.stroke(Color(hex: "FF9F1C"), lineWidth: 4) } }
            .padding(.vertical, 1.5).frame(width: size.width, height: size.height)
    }
}

private struct HanoiBoard: View {
    @ObservedObject var s: GameSession
    @State var toy: HanoiToy
    let total: Int
    @State private var held: Int?
    @State private var finger: CGPoint?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0

    private var towers: HanoiTowers { toy.towers }
    private var count: Int { towers.start.count }
    private var help: (ring: Int, after: [Int])? { s.hint && !s.solved ? toy.next : nil }

    var body: some View {
        VStack(spacing: 8) {
            GeometryReader { area in board(HanoiScene(count: count, wide: area.size.width, tall: area.size.height)) }.clipShape(RoundedRectangle(cornerRadius: 24))
            HStack(spacing: 8) {
                label(tally, 18).lineLimit(2).frame(maxWidth: .infinity)
                if !s.solved {
                    PuzzleCommand(s: s, name: PuzzleCommand.back, ready: toy.made > 0, id: "undo") { undo(all: false) }.frame(maxWidth: 200)
                    PuzzleCommand(s: s, name: PuzzleCommand.restart, ready: toy.made > 0, id: "restart") { undo(all: true) }.frame(maxWidth: 200)
                }
            }
            .frame(height: 56)
        }
        .onAppear { s.begin(total: total, question: toy.question, source: toy.source, hint: true) }
    }

    private var tally: String {
        let made = "צעדים: \(toy.made)"
        if !s.solved { return made + "\nאפשר ב־\(towers.best)" }
        return toy.made == towers.best ? made + "\nהכי מעט שאפשר!" : made
    }

    private func undo(all: Bool) {
        held = nil
        withAnimation(.easeInOut(duration: 0.3)) { toy.undo(all: all) }
    }

    private func lift(_ peg: Int) -> Bool {
        guard !s.solved, let ring = towers.top(toy.at, peg) else { return false }
        withAnimation(.easeOut(duration: 0.2)) { held = ring }
        s.reader.preview(HanoiRing.allCases[ring].name)
        return true
    }

    private func put(_ ring: Int, _ peg: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        var outcome: Bool?
        withAnimation(.spring(response: 0.4, dampingFraction: 0.75)) {
            held = nil
            finger = nil
            outcome = toy.move(ring, to: peg)
        }
        guard let result = outcome else { return }
        if !result {
            missed = ring
            shake = 1
            withAnimation(.linear(duration: 0.9)) { shake = 0 }
        }
        s.answer(result, completionName: HanoiToy.done, missName: toy.miss)
    }

    private func tap(_ peg: Int) {
        guard let ring = held else {
            _ = lift(peg)
            return
        }
        if toy.at[ring] == peg { withAnimation(.easeOut(duration: 0.2)) { held = nil } } else { put(ring, peg) }
    }

    private func board(_ scene: HanoiScene) -> some View {
        ZStack {
            HanoiRoom(scene: scene, neighbors: towers.neighbors)
            ForEach(0..<HanoiTowers.pegs, id: \.self) { peg in column(peg, scene) }
            flag(scene).position(x: scene.middle(towers.goal) + (s.solved ? 26 : 17), y: scene.floor - scene.pole - (s.solved ? 22 : 14)).allowsHitTesting(false).accessibilityHidden(true)
            ForEach((0..<count).reversed(), id: \.self) { ring in wood(ring, scene) }
        }
        .frame(width: scene.wide, height: scene.tall)
        .contentShape(Rectangle())
        .teaches("ring", !s.solved) { size in
            let x = scene.middle(toy.at[0]), to = x < size.width / 2 ? x + size.width * 0.3 : x - size.width * 0.3
            return [CGPoint(x: x, y: size.height * 0.7), CGPoint(x: x, y: size.height * 0.35), CGPoint(x: to, y: size.height * 0.35)]
        }
        .highPriorityGesture(DragGesture(minimumDistance: 8).onChanged { move in
            guard !s.solved else { return }
            if finger == nil, !lift(scene.peg(move.startLocation.x)) { return }
            finger = move.location
        }.onEnded { move in
            guard finger != nil, let ring = held else { return }
            let peg = scene.peg(move.location.x)
            if toy.at[ring] == peg {
                withAnimation(.easeOut(duration: 0.2)) {
                    held = nil
                    finger = nil
                }
            } else { put(ring, peg) }
        })
    }

    private func column(_ peg: Int, _ scene: HanoiScene) -> some View {
        let lit = held.map { toy.at[$0] != peg } ?? help.map { $0.after[$0.ring] == peg } ?? false
        let high = scene.pole + scene.thick * 2.6
        return Button { tap(peg) } label: {
            RoundedRectangle(cornerRadius: 20).fill(Color(hex: "FFC23C").opacity(lit ? 0.33 : 0.001)).frame(width: max(1, scene.column - 8), height: high)
        }
        .buttonStyle(AnswerStyle(preview: { if let ring = towers.top(toy.at, peg) { s.reader.preview(HanoiRing.allCases[ring].name) } }))
        .position(x: scene.middle(peg), y: scene.floor - scene.pole - scene.thick * 1.8 + high / 2)
        .accessibilityLabel("עמוד \(peg + 1)").accessibilityIdentifier("peg-\(peg)")
    }

    private func flag(_ scene: HanoiScene) -> some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { time in
            art("flag").frame(width: s.solved ? 72 : 48, height: s.solved ? 72 : 48).rotationEffect(.degrees(sin(moment(time.date) * 3) * 3), anchor: UnitPoint(x: 0.14, y: 0.9))
        }
    }

    private func wood(_ ring: Int, _ scene: HanoiScene) -> some View {
        let at = s.solved ? [Int](repeating: towers.goal, count: count) : toy.at, peg = at[ring]
        let under = ((ring + 1)..<max(count, ring + 1)).filter { at[$0] == peg }.count, lifted = held == ring
        let rest = CGPoint(x: scene.middle(peg), y: lifted ? scene.floor - scene.pole - scene.thick * 0.9 : scene.floor - scene.thick * (CGFloat(under) + 0.5))
        return TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
            HanoiWood(ring: HanoiRing.allCases[ring], lit: help?.ring == ring, size: CGSize(width: scene.width(ring), height: scene.thick))
                .offset(y: s.solved ? -abs(CGFloat(sin(moment(time.date) * 3 + Double(ring) * 0.5))) * 4 : 0)
        }
        .frame(width: scene.width(ring), height: scene.thick)
        .modifier(Shake(amount: missed == ring ? shake : 0))
        .position(lifted ? finger ?? rest : rest)
        .allowsHitTesting(false).accessibilityHidden(true)
    }
}
