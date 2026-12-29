import SwiftUI

/// The player's own hands on a board 400 units wide. Right is on the right in every layout direction. Keep in sync with Compose.
enum WashingHand: Int, CaseIterable {
    case right, left

    var name: String { self == .right ? "ימין" : "שמאל" }
    var middle: CGFloat { self == .right ? 290 : 110 }

    /// How many times this hand was washed.
    func washed(_ poured: Int) -> Int { self == .right ? (poured + 1) / 2 : poured / 2 }

    /// The hand under a dragged cup. A cup that already poured there has to pass near the middle
    /// of the board before it can pour on the same hand again.
    static func under(_ x: CGFloat, used: WashingHand?) -> WashingHand? {
        if x >= (used == .right ? 215 : 245) { return .right }
        if x <= (used == .left ? 185 : 155) { return .left }
        return nil
    }
}

/// The rules of one round, kept apart from the view.
struct Washing {
    struct Pour: Equatable {
        let id: Int
        let hand: WashingHand
        let missed: Bool
    }

    /// Three pours on each hand.
    static let pours = 6
    static let seconds = 0.7
    static let question = "פעם ימין, פעם שמאל, שלוש פעמים"

    private(set) var poured = 0
    private(set) var stream: Pour?
    /// The count that the last mistake emptied.
    private(set) var spilled = 0
    private var id = 0

    /// The right hand comes first, and then the hands take turns (או״ח ד׳, י׳).
    var next: WashingHand { poured % 2 == 0 ? .right : .left }

    /// Returns false when the turn is broken, and nil when the water still runs.
    mutating func pour(_ hand: WashingHand) -> Bool? {
        guard stream == nil, poured < Self.pours else { return nil }
        id += 1
        let good = hand == next
        stream = Pour(id: id, hand: hand, missed: !good)
        spilled = good ? 0 : poured
        poured = good ? poured + 1 : 0
        return good
    }

    /// The water has run down. Returns true after the last pour.
    mutating func settle() -> Bool {
        guard stream != nil else { return false }
        stream = nil
        return poured == Self.pours
    }

    /// The help fades: the next hand glows at once, then only after a wait.
    static func glowDelay(round: Int, poured: Int) -> Double { poured == 0 ? 0 : [0, 2.5, 5][round] }
}

struct WashingLook: Equatable {
    let skin, edge, sleeve, wall: String

    private static let skins = [("FBD7B8", "C28458"), ("F0BF95", "AD7044"), ("D9A077", "8F5A35")]
    private static let sleeves = ["E4573D", "3D9A8B", "7A63C7", "E5A02B", "4C86D6"]
    private static let walls = ["DFF1EC", "FDECCB", "E9E4FB", "DCEBFB"]

    /// Three children wash in turn. No color repeats within a game.
    static func deal() -> [WashingLook] {
        let sleeve = sleeves.shuffled(), wall = walls.shuffled()
        return skins.shuffled().enumerated().map { index, skin in
            WashingLook(skin: skin.0, edge: skin.1, sleeve: sleeve[index], wall: wall[index])
        }
    }
}

struct HandWashingGame: View {
    @ObservedObject var s: GameSession
    @State private var looks = [WashingLook]()

    var body: some View {
        ZStack {
            if looks.indices.contains(s.stage) {
                WashingBoard(s: s, look: looks[s.stage], round: s.stage, total: looks.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if looks.isEmpty {
                looks = DealHistory.dealFresh(key: "HAND_WASHING:\(s.level.rawValue)",
                                              signature: { $0.map { $0.skin + $0.sleeve + $0.wall }.joined(separator: ";") }) {
                    WashingLook.deal()
                }
            }
        }
    }
}

private struct WashingBoard: View {
    @ObservedObject var s: GameSession
    let look: WashingLook
    let round, total: Int
    @State private var washing = Washing()
    @State private var began = Date.distantPast
    @State private var glowing = false
    @State private var cup: CGPoint?
    @State private var used: WashingHand?

    private static let home = CGPoint(x: 200, y: 74)

    /// Where the cup is drawn, in board units, and its tilt.
    private var pose: (at: CGPoint, turn: Double) {
        guard let pour = washing.stream else { return (s.solved ? Self.home : cup ?? Self.home, 0) }
        let side: CGFloat = pour.hand == .right ? 1 : -1
        return (CGPoint(x: pour.hand.middle - side * 44, y: 104), Double(side) * 62)
    }

    var body: some View {
        GeometryReader { area in
            let width = max(1, min(area.size.width, area.size.height * 400 / 440, 620))
            board(width / 400)
                .frame(width: width, height: width * 1.1)
                .clipShape(RoundedRectangle(cornerRadius: 24))
                .position(x: area.size.width / 2, y: area.size.height / 2)
        }
        // Positions are physical: the right hand stays on the right.
        .environment(\.layoutDirection, .leftToRight)
        .onAppear {
            s.begin(total: total, question: Washing.question, source: "מתחילים ביד ימין. אותה יד פעמיים? חוזרים להתחלה", hint: true)
            s.onNumber = { index in
                if let hand = WashingHand(rawValue: index) { pour(hand) }
            }
        }
        .task(id: washing.stream) {
            glowing = false
            if washing.stream != nil {
                do { try await Task.sleep(for: .seconds(Washing.seconds)) } catch { return }
                if washing.settle() { s.answer(true, completionName: WashingHand.left.name) } else { reach() }
            } else {
                do { try await Task.sleep(for: .seconds(Washing.glowDelay(round: round, poured: washing.poured))) } catch { return }
                glowing = true
            }
        }
    }

    private func pour(_ hand: WashingHand) {
        guard !s.solved, let good = washing.pour(hand) else { return }
        s.dismissHint()
        began = Date()
        if !good {
            s.answer(false)
        } else if washing.poured < Washing.pours {
            s.reader.preview(hand.name)
        }
    }

    /// Pours when a dragged cup comes over a hand, also right after an earlier pour.
    private func reach() {
        guard let cup else { return }
        let under = WashingHand.under(cup.x, used: used)
        if under != used { used = nil }
        guard washing.stream == nil, let under, used == nil else { return }
        used = under
        pour(under)
    }

    private func board(_ unit: CGFloat) -> some View {
        let poured = s.solved ? Washing.pours : washing.poured
        let next = !s.solved && washing.stream == nil && (glowing || s.hint) ? washing.next : nil
        let pose = pose
        return ZStack(alignment: .topLeading) {
            TimelineView(.animation(minimumInterval: 1 / 60)) { time in
                Canvas { ctx, _ in
                    ctx.scaleBy(x: unit, y: unit)
                    WashingArt.draw(look, poured: poured, glow: next, stream: washing.stream, spilled: washing.spilled,
                                    elapsed: time.date.timeIntervalSince(began), clock: time.date.timeIntervalSinceReferenceDate,
                                    solved: s.solved, in: &ctx)
                }
            }
            .allowsHitTesting(false).accessibilityHidden(true)
            ForEach(WashingHand.allCases, id: \.self) { hand in
                Button { pour(hand) } label: {
                    Color.clear.frame(width: 176 * unit, height: 275 * unit).contentShape(Rectangle())
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(hand.name) }))
                .disabled(s.solved)
                .accessibilityLabel("יד \(hand.name), \(hand.washed(poured)) מתוך 3")
                .accessibilityIdentifier("hand-\(hand.rawValue)")
                .offset(x: (hand.middle - 88) * unit, y: 165 * unit)
            }
            if let image = Art.load("object_natla") {
                Image(uiImage: image).resizable().frame(width: 94 * unit, height: 86 * unit)
                    .rotationEffect(.degrees(pose.turn))
                    .animation(.easeOut(duration: 0.16), value: pose.turn)
                    .position(x: pose.at.x * unit, y: pose.at.y * unit)
                    .animation(cup != nil && washing.stream == nil ? nil : .easeOut(duration: 0.16), value: pose.at)
                    .allowsHitTesting(false).accessibilityHidden(true)
            }
            // The place of the cup stays still and only the drawn cup follows the finger.
            if !s.solved {
                Color.clear.frame(width: 120 * unit, height: 120 * unit).contentShape(Rectangle())
                    .teaches("cup", true, (0.5, 0.6), (1.2, 0.9))
                    .gesture(DragGesture(minimumDistance: 4).onChanged { value in
                        if cup == nil { used = nil }
                        cup = CGPoint(x: Self.home.x + value.translation.width / unit, y: Self.home.y + value.translation.height / unit)
                        reach()
                    }.onEnded { _ in
                        cup = nil
                        used = nil
                    })
                    .accessibilityHidden(true)
                    .offset(x: (Self.home.x - 60) * unit, y: (Self.home.y - 60) * unit)
            }
        }
        .accessibilityElement(children: .contain).accessibilityIdentifier("washing-board")
    }
}

/// The drawings match Compose and the website, in units of 400 by 440.
private enum WashingArt {
    /// Base x, tip x and tip y of each finger, from the little finger to the index finger.
    private static let fingers: [(CGFloat, CGFloat, CGFloat)] = [(-28, -36, 218), (-10, -13, 191), (9, 10, 184), (27, 33, 199)]
    private static let wet = [CGPoint(x: -14, y: 268), CGPoint(x: 16, y: 296), CGPoint(x: -4, y: 232)]
    private static let water = Color(hex: "5FB9E6"), blue = Color(hex: "2F9FDB")

    private static func point(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x, y: y) }

    private static let drop: Path = {
        var path = Path()
        path.move(to: point(0, -10))
        path.addCurve(to: point(7, 4), control1: point(3, -4), control2: point(7, -1))
        path.addArc(center: point(0, 4), radius: 7, startAngle: .zero, endAngle: .degrees(180), clockwise: false)
        path.addCurve(to: point(0, -10), control1: point(-7, -1), control2: point(-3, -4))
        path.closeSubpath()
        return path
    }()

    private static let sparkles: Path = {
        var path = Path()
        for (x, y, r) in [(-52, 214, 14), (50, 193, 17), (44, 343, 13)] as [(CGFloat, CGFloat, CGFloat)] {
            for corner in 0..<8 {
                let long = corner % 2 == 0 ? r : r * 0.4, angle = CGFloat(corner) * .pi / 4
                let at = point(x + cos(angle) * long, y + sin(angle) * long)
                if corner == 0 { path.move(to: at) } else { path.addLine(to: at) }
            }
            path.closeSubpath()
        }
        return path
    }()

    private static let hills: Path = {
        var path = Path()
        path.move(to: point(25, 80))
        path.addQuadCurve(to: point(97, 80), control: point(61, 66))
        path.addLine(to: point(97, 97))
        path.addLine(to: point(25, 97))
        path.closeSubpath()
        return path
    }()

    private static let spout = segment(0, 112, 0, 214)
    private static let streaks: [Path] = [-1, 0, 1].map { (side: CGFloat) in
        var path = Path()
        path.move(to: point(0, 200))
        if side == 0 {
            path.addLine(to: point(0, 358))
        } else {
            path.addQuadCurve(to: point(25 * side, 352), control: point(24 * side, 214))
        }
        return path
    }

    private static func segment(_ x1: CGFloat, _ y1: CGFloat, _ x2: CGFloat, _ y2: CGFloat) -> Path {
        var path = Path()
        path.move(to: point(x1, y1))
        path.addLine(to: point(x2, y2))
        return path
    }

    private static func box(_ x: CGFloat, _ y: CGFloat, _ width: CGFloat, _ height: CGFloat, _ round: CGFloat) -> Path {
        Path(roundedRect: CGRect(x: x, y: y, width: width, height: height), cornerRadius: round)
    }

    private static func oval(_ x: CGFloat, _ y: CGFloat, _ rx: CGFloat, _ ry: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: x - rx, y: y - ry, width: rx * 2, height: ry * 2))
    }

    static func draw(_ look: WashingLook, poured: Int, glow: WashingHand?, stream: Washing.Pour?, spilled: Int,
                     elapsed: Double, clock: Double, solved: Bool, in ctx: inout GraphicsContext) {
        let pulse = 0.725 + 0.275 * sin(clock * .pi / 1.1)
        room(look, in: ctx)
        for hand in WashingHand.allCases {
            let count = hand.washed(poured)
            var own = ctx
            own.translateBy(x: hand.middle, y: 0)
            if let stream, stream.missed, stream.hand == hand {
                let part = min(1, elapsed / Washing.seconds)
                own.translateBy(x: CGFloat(sin(part * 4 * .pi) * 9 * (1 - part)), y: 0)
            }
            var mirrored = own
            if hand == .right { mirrored.scaleBy(x: -1, y: 1) }
            draw(hand: look, glow: glow == hand ? pulse : 0, in: mirrored)
            if solved {
                own.fill(sparkles, with: .color(Color(hex: "FFC23C").opacity(pulse)))
            } else {
                for at in wet.prefix(count) {
                    let bead = drop.applying(CGAffineTransform(translationX: at.x, y: at.y))
                    own.fill(bead, with: .color(water))
                    own.stroke(bead, with: .color(.white), lineWidth: 1.5)
                }
            }
            own.fill(box(-46, 396, 92, 36, 18), with: .color(.white))
            for index in 0..<3 {
                let full = index < count
                let mark = drop.applying(CGAffineTransform(translationX: CGFloat(index - 1) * 27, y: 415).scaledBy(x: 1.25, y: 1.25))
                own.fill(mark, with: .color(full ? blue : Color(hex: "E8EFF1")))
                own.stroke(mark, with: .color(Color(hex: full ? "17719F" : "B5C6CC")), lineWidth: 2)
            }
            let fall = elapsed / 0.9
            if spilled > 0, fall < 1 {
                for index in 0..<hand.washed(spilled) {
                    let lost = drop.applying(CGAffineTransform(translationX: CGFloat(index - 1) * 27, y: 415 + 70 * CGFloat(fall * fall)))
                    own.fill(lost, with: .color(blue.opacity(1 - fall * fall)))
                }
            }
        }
        if let stream {
            var own = ctx
            own.translateBy(x: stream.hand.middle, y: 0)
            run(spout, 17, (elapsed - 0.1) / 0.52, in: own)
            for streak in streaks { run(streak, 13, (elapsed - 0.22) / 0.42, in: own) }
        }
    }

    /// Water that enters at the beginning of a way and leaves at its end.
    private static func run(_ way: Path, _ width: CGFloat, _ time: Double, in ctx: GraphicsContext) {
        guard time > 0, time < 1 else { return }
        let part = way.trimmedPath(from: CGFloat(max(0, time * 2 - 1)), to: CGFloat(min(1, time * 2)))
        ctx.stroke(part, with: .color(water.opacity(0.85)), style: StrokeStyle(lineWidth: width, lineCap: .round))
    }

    private static func room(_ look: WashingLook, in ctx: GraphicsContext) {
        func fill(_ path: Path, _ hex: String) { ctx.fill(path, with: .color(Color(hex: hex))) }
        func line(_ path: Path, _ color: Color, _ width: CGFloat, _ cap: CGLineCap = .butt) {
            ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: cap))
        }
        fill(box(0, 0, 400, 440, 0), look.wall)
        for y in [60, 120, 180] as [CGFloat] { line(segment(0, y, 400, y), .white.opacity(0.6), 3) }
        for x in [50, 125, 200, 275, 350] as [CGFloat] { line(segment(x, 0, x, 240), .white.opacity(0.6), 3) }
        // It is morning.
        fill(box(18, 16, 86, 88, 10), "FFFFFF")
        fill(box(25, 23, 72, 74, 5), "BFE5FA")
        fill(oval(61, 78, 17, 17), "FFC94A")
        fill(hills, "8CC06B")
        line(segment(61, 23, 61, 97), .white, 4)
        line(segment(25, 58, 97, 58), .white, 4)
        line(segment(296, 26, 388, 26), Color(hex: "9B7A52"), 7, .round)
        fill(box(310, 22, 64, 86, 6), "FFFFFF")
        for y in [82, 92] as [CGFloat] { line(segment(310, y, 374, y), Color(hex: look.sleeve), 5) }
        fill(box(0, 236, 400, 204, 0), "D9B98C")
        fill(box(0, 236, 400, 8, 0), "C39F6E")
        fill(oval(200, 306, 194, 112), "A9BFC6")
        fill(oval(200, 300, 194, 112), "FFFFFF")
        fill(oval(200, 304, 172, 93), "D5ECF5")
        fill(oval(200, 322, 140, 62), "BFE2F1")
        fill(oval(200, 318, 11, 11), "8FA9B3")
        fill(oval(200, 318, 6, 6), "5F7A85")
    }

    /// The back of a left hand, with its thumb on the right. A right hand is its mirror image.
    private static func draw(hand look: WashingLook, glow: Double, in ctx: GraphicsContext) {
        func shape(_ color: Color, _ extra: CGFloat) {
            func line(_ path: Path, _ width: CGFloat, _ cap: CGLineCap) {
                ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width + extra, lineCap: cap))
            }
            for (base, x, y) in fingers { line(segment(base, 268, x, y), 18, .round) }
            line(segment(22, 322, 60, 272), 20, .round)
            ctx.fill(box(-37 - extra / 2, 254 - extra / 2, 74 + extra, 82 + extra, 24 + extra / 2), with: .color(color))
            line(segment(0, 320, 0, 390), 50, .butt)
        }
        // Translucent parts would show where they overlap, so the glow changes its color instead.
        if glow > 0 { shape(Color(red: 1, green: 0.89 - 0.18 * glow, blue: 0.66 - 0.48 * glow), 20) }
        shape(Color(hex: look.edge), 5)
        shape(Color(hex: look.skin), 0)
        for (_, x, y) in fingers { ctx.fill(oval(x, y, 5, 6), with: .color(.white.opacity(0.6))) }
        var nail = ctx
        nail.translateBy(x: 59, y: 273)
        nail.rotate(by: .degrees(38))
        nail.fill(oval(0, 0, 5, 6.5), with: .color(.white.opacity(0.6)))
        ctx.fill(box(-52, 376, 104, 80, 14), with: .color(Color(hex: look.sleeve)))
        ctx.fill(box(-52, 376, 104, 13, 6.5), with: .color(.white.opacity(0.45)))
    }
}
