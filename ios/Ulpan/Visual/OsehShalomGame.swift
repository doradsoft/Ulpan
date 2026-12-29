import SwiftUI

/// The sides are always those of the boy who prays, never of the screen.
enum OsehSide: CaseIterable {
    case left, right
    var other: Self { self == .left ? .right : .left }
    var name: String { self == .left ? "שמאל" : "ימין" }
}

/// The whole line, split between the bows as in שולחן ערוך and משנה ברורה קכ״ג.
enum OsehBow: CaseIterable {
    case left, right, middle
    init(_ side: OsehSide?) { self = side == .left ? .left : side == .right ? .right : .middle }
    var side: OsehSide? { self == .left ? .left : self == .right ? .right : nil }
    var words: String { ["עושה שלום במרומיו", "הוא יעשה שלום עלינו", "ועל כל ישראל ואמרו אמן"][Self.allCases.firstIndex(of: self)!] }
    var label: String { ["קידה לצד שמאל", "קידה לצד ימין", "קידה לפנים"][Self.allCases.firstIndex(of: self)!] }
}

/// Where the boy is. The feet are measured in regular steps back. Keep in sync with osehShalom.ts and OsehShalom.kt.
struct OsehWalk: Equatable {
    enum Phase: String {
        case back = "שלוש פסיעות לאחור", bow = "שלוש קידות", wait = "מחכים רגע במקום", forward = "שלוש פסיעות לפנים", done = "עושה שלום"
    }

    static let question = "איך נפרדים בסוף התפילה?"
    /// A tiny step of the right foot, and then left, right and left until the feet are side by side.
    static let steps: [(side: OsehSide, to: Double)] = [(.right, 0.25), (.left, 1), (.right, 2), (.left, 2)]
    /// Long enough to hear and read the words of the last bow.
    static let waiting = 2800

    private(set) var phase = Phase.back
    private(set) var count = 0
    private(set) var left = 0.0, right = 0.0
    private(set) var last: OsehSide?
    private(set) var mistakes = 0

    func foot(_ side: OsehSide) -> Double { side == .left ? left : right }

    /// Where a foot goes now, or nil when it is not its turn. The שולחן ערוך starts with the left foot at once.
    func target(_ side: OsehSide) -> Double? {
        switch phase {
        case .back: Self.steps[count].side == side ? Self.steps[count].to : count == 0 ? Self.steps[1].to : nil
        case .forward: last == side ? nil : count == 0 ? 1 : 0
        default: nil
        }
    }

    /// What the guide lights.
    var nextFoot: OsehSide? {
        switch phase {
        case .back: Self.steps[count].side
        case .forward: last?.other ?? .right
        default: nil
        }
    }
    var nextBow: OsehBow? { phase == .bow ? OsehBow.allCases[count] : nil }

    private mutating func again() -> Bool {
        let missed = mistakes + 1
        self = OsehWalk()
        mistakes = missed
        return false
    }

    /// False for a mistake, true at the end of the round, and nil for anything between them.
    mutating func step(_ side: OsehSide) -> Bool? {
        guard phase != .wait, phase != .done else { return nil }
        guard let to = target(side) else { return again() }
        count += phase == .back && count == 0 && side == .left ? 2 : 1
        if side == .left { left = to } else { right = to }
        last = side
        if phase == .back, count == Self.steps.count { (phase, count, last) = (.bow, 0, nil) }
        if phase == .forward, count == 3 {
            phase = .done
            return true
        }
        return nil
    }

    mutating func bow(_ to: OsehBow) -> Bool? {
        guard phase == .bow else { return nil }
        guard to == nextBow else { return again() }
        count += 1
        if count == OsehBow.allCases.count { (phase, count) = (.wait, 0) }
        return nil
    }

    mutating func waited() { if phase == .wait { phase = .forward } }
}

/// `front` shows the boy from the front, so his left is at the right of the screen.
struct OsehRound {
    enum Guide: CaseIterable { case glow, prints, none }
    let front: Bool
    let guide: Guide

    static func deal(level: Level) -> [OsehRound] {
        level.rawValue < Level.big.rawValue ? Guide.allCases.map { OsehRound(front: false, guide: $0) }
            : [OsehRound(front: false, guide: .prints), OsehRound(front: false, guide: .none), OsehRound(front: true, guide: .none)]
    }

    /// The side of the boy at a side of the screen.
    func at(_ screen: OsehSide) -> OsehSide { front ? screen.other : screen }

    // The places on a stage of 900 by 1000, as in tools/oseh-art.mjs.
    var down: CGFloat { front ? -1 : 1 }
    func floor(_ back: Double) -> CGFloat { (front ? 870 : 650) + down * CGFloat(back) * 110 }
    func x(_ side: OsehSide) -> CGFloat { at(.left) == side ? 398 : 502 }
}

struct OsehShalomGame: View {
    @ObservedObject var s: GameSession

    var body: some View {
        let rounds = OsehRound.deal(level: s.level)
        OsehBoard(s: s, round: rounds[min(s.stage, rounds.count - 1)], total: rounds.count).id(s.stage)
            .environment(\.layoutDirection, .leftToRight)
    }
}

private struct OsehBoard: View {
    @ObservedObject var s: GameSession
    let round: OsehRound
    let total: Int
    @State private var walk = OsehWalk()
    @State private var said: OsehBow?
    @State private var held: Held?
    @State private var pull: CGFloat = 0
    @State private var tilt: Double = 0
    @State private var shake: CGFloat = 0
    @State private var latest: (side: OsehSide, at: Date)?

    private enum Held: Equatable { case foot(OsehSide), body, nothing }
    private static let lean = 17.0

    private var glowing: Bool { !s.solved && (s.hint || round.guide == .glow || walk.mistakes > 1) }
    private var forward: CGFloat { walk.phase == .forward ? -1 : 1 }
    private var leaning: Double {
        walk.phase == .bow && walk.count > 0 ? (walk.count == 1 ? -Self.lean : Self.lean) * Double(round.down) : 0
    }

    var body: some View {
        VStack(spacing: 6) {
            Text(s.solved ? OsehWalk.Phase.done.rawValue : walk.phase.rawValue).font(.perek(21, .heavy)).foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.7).accessibilityIdentifier("oseh-status")
            stage.aspectRatio(0.9, contentMode: .fit).frame(maxWidth: 640)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: OsehWalk.question, source: "שולחן ערוך, אורח חיים קכ״ג", hint: true, hintDuration: 6)
            // The keys follow the screen: left, right and forward.
            s.onNumber = { index in
                guard !s.solved, index < 3 else { return }
                let side = index == 2 ? nil : round.at(OsehSide.allCases[index])
                if walk.phase == .bow { bow(OsehBow(side)) } else if let side { step(side) }
            }
        }
        .onDisappear { s.onNumber = nil }
        .task(id: walk.phase) {
            guard walk.phase == .wait else { return }
            do { try await Task.sleep(for: .milliseconds(OsehWalk.waiting)) } catch { return }
            said = nil
            withAnimation(.easeOut(duration: 0.32)) { walk.waited() }
        }
    }

    private func finish(_ result: Bool?, _ words: String?) {
        s.dismissHint()
        if result == false {
            said = nil
            latest = nil
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
        }
        if let result { s.answer(result) } else if let words { s.reader.preview(words) }
    }

    private func step(_ side: OsehSide) {
        guard !s.solved, walk.phase != .wait else { return }
        let now = Date()
        // A trembling finger must not count as another step.
        if let latest, latest.side == side, now.timeIntervalSince(latest.at) < 0.35 { return }
        latest = (side, now)
        let name = walk.phase == .back && s.level.rawValue < Level.big.rawValue ? side.name : nil
        var next = walk
        let result = next.step(side)
        withAnimation(.easeOut(duration: 0.32)) { walk = next }
        finish(result, name)
    }

    private func bow(_ to: OsehBow) {
        guard !s.solved, walk.phase == .bow else { return }
        var next = walk
        let result = next.bow(to)
        said = to
        withAnimation(.easeOut(duration: 0.32)) { walk = next }
        finish(result, to.words)
    }

    private var stage: some View {
        GeometryReader { area in
            let u = area.size.width / 900
            let pulled = Double(pull * forward)
            ZStack(alignment: .topLeading) {
                OsehScene(round: round, walk: walk, glowing: glowing, solved: s.solved,
                          left: walk.left + (held == .foot(.left) ? pulled : 0), right: walk.right + (held == .foot(.right) ? pulled : 0),
                          lean: tilt != 0 ? tilt : leaning)
                    .accessibilityHidden(true)
                // What can be done, for tests and screen readers. The touches belong to the whole stage.
                if !s.solved {
                    if walk.phase == .bow {
                        ForEach(OsehBow.allCases, id: \.self) { to in
                            let x: CGFloat = to == .middle ? 324 : to.side == round.at(.left) ? 0 : 576
                            target(to.label, "oseh-bow-\(to)", CGRect(x: x, y: 0, width: to == .middle ? 252 : 324, height: 560), u) { bow(to) }
                        }
                    }
                    ForEach(OsehSide.allCases, id: \.self) { side in
                        target("רגל \(side.name)", "oseh-foot-\(side)", CGRect(x: round.x(side) - 50, y: round.floor(walk.foot(side)) - 80, width: 100, height: 110), u) { step(side) }
                    }
                }
            }
            .overlay(alignment: .top) {
                if let said {
                    Text(said.words).font(.perek(22, .heavy)).foregroundStyle(Color.ink).lineLimit(1).minimumScaleFactor(0.6)
                        .padding(.horizontal, 16).padding(.vertical, 5).background(Color.paper, in: Capsule()).padding(6)
                        .allowsHitTesting(false).accessibilityIdentifier("oseh-words")
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 26))
            .contentShape(Rectangle())
            .teaches("step", !s.solved && walk.phase == .back && walk.count == 0) { size in
                [0, 0.6].map { CGPoint(x: round.x(.right) * size.width / 900, y: round.floor($0) * size.width / 900) }
            }
            // Both ways and back, so that the hand does not tell the side.
            .teaches("bow", !s.solved && walk.phase == .bow && walk.count == 0) { size in
                [CGFloat(0), -120, 120, 0].map { CGPoint(x: (450 + $0) * size.width / 900, y: (round.floor(2) - 330) * size.width / 900) }
            }
            .gesture(DragGesture(minimumDistance: 0).onChanged { drag($0, u) }.onEnded { drop($0, u) })
            .modifier(OsehShake(amount: shake))
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("oseh-stage")
        }
    }

    private func target(_ label: String, _ id: String, _ place: CGRect, _ u: CGFloat, _ act: @escaping () -> Void) -> some View {
        Color.clear.frame(width: place.width * u, height: place.height * u)
            .accessibilityElement().accessibilityLabel(label).accessibilityIdentifier(id).accessibilityAddTraits(.isButton)
            .accessibilityAction { act() }
            .offset(x: place.minX * u, y: place.minY * u)
    }

    private func drag(_ touch: DragGesture.Value, _ u: CGFloat) {
        guard !s.solved, u > 0 else { return }
        if held == nil {
            let x = touch.startLocation.x / u, y = touch.startLocation.y / u
            let foot = OsehSide.allCases.first { side in
                abs(x - round.x(side) - (round.x(side) < 450 ? -16 : 16)) < 68 && abs(y - round.floor(walk.foot(side)) + 20) < 80
            }
            held = foot.map { .foot($0) } ?? (walk.phase == .bow ? .body : .nothing)
        }
        let dx = touch.translation.width / u, dy = touch.translation.height / u
        guard hypot(dx, dy) > 14 else { return }
        switch held {
        case .foot(let side):
            let from = walk.foot(side)
            let reach = CGFloat(abs((walk.target(side) ?? from + Double(forward)) - from))
            pull = min(reach, max(0, dy * round.down * forward / 110))
        case .body: tilt = abs(dx) > abs(dy) ? min(Self.lean, max(-Self.lean, Double(dx) / 6)) : 0
        default: break
        }
    }

    private func drop(_ touch: DragGesture.Value, _ u: CGFloat) {
        let what = held
        withAnimation(.easeOut(duration: 0.2)) {
            held = nil
            pull = 0
            tilt = 0
        }
        guard !s.solved, u > 0 else { return }
        let dx = touch.translation.width / u, dy = touch.translation.height / u
        let moved = hypot(dx, dy) > 14
        switch what {
        case .foot(let side): if !moved || dy * round.down * forward > 14 { step(side) }
        case .body:
            guard !moved || hypot(dx, dy) > 40 else { return }
            let x = touch.startLocation.x / u
            let screen: OsehSide? = moved ? (abs(dx) <= abs(dy) ? nil : dx < 0 ? .left : .right) : x < 324 ? .left : x > 576 ? .right : nil
            bow(OsehBow(screen.map(round.at)))
        default: break
        }
    }
}

private struct OsehShake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: sin(amount * 4 * .pi) * 7 * amount, y: 0))
    }
}

/// Everything on the stage, in its own units. The feet and the body glide to every new place.
private struct OsehScene: View, Animatable {
    let round: OsehRound
    let walk: OsehWalk
    let glowing: Bool
    let solved: Bool
    var left: Double
    var right: Double
    var lean: Double

    var animatableData: AnimatablePair<AnimatablePair<Double, Double>, Double> {
        get { AnimatablePair(AnimatablePair(left, right), lean) }
        set { (left, right, lean) = (newValue.first.first, newValue.first.second, newValue.second) }
    }

    private static let gold = Color(hex: "FFC23C")
    private func foot(_ side: OsehSide) -> Double { side == .left ? left : right }

    private var prints: [(side: OsehSide, to: Double)] {
        if solved { return [] }
        if walk.phase == .back { return Array(OsehWalk.steps.dropFirst(walk.count)) }
        if walk.phase == .forward, let side = walk.nextFoot, let to = walk.target(side) { return [(side, to)] }
        return []
    }

    var body: some View {
        Canvas { context, size in
            var ctx = context
            ctx.scaleBy(x: size.width / 900, y: size.width / 900)
            draw(ctx)
        }
    }

    private func picture(_ name: String, _ place: CGRect, _ ctx: GraphicsContext) {
        guard let image = Art.load("object_oseh_\(name)") else { return }
        ctx.draw(Image(uiImage: image), in: place)
    }

    private func draw(_ ctx: GraphicsContext) {
        let view = round.front ? "front" : "back"
        picture(round.front ? "rear" : "hall", CGRect(x: 0, y: 0, width: 900, height: 1000), ctx)
        for (i, print) in prints.enumerated() {
            let lit = glowing && i == 0
            guard lit || round.guide != .none else { continue }
            var place = ctx
            place.translateBy(x: round.x(print.side), y: round.floor(print.to))
            place.scaleBy(x: (print.side == .right) != round.front ? -1 : 1, y: round.front ? -1 : 1)
            place.opacity = lit ? 1 : 0.75
            picture(lit ? "print_next" : "print", CGRect(x: -46, y: -60, width: 92, height: 120), place)
        }
        let hip = (round.floor(left) + round.floor(right)) / 2 - 150
        for side in OsehSide.allCases {
            var leg = Path()
            leg.move(to: CGPoint(x: 450 + (round.x(side) - 450) * 0.62, y: hip - 12))
            leg.addLine(to: CGPoint(x: round.x(side), y: round.floor(foot(side)) - 20))
            ctx.stroke(leg, with: .color(Color(hex: "33466A")), lineWidth: 44)
        }
        for side in OsehSide.allCases {
            var place = ctx
            place.translateBy(x: round.x(side), y: round.floor(foot(side)) - 55)
            place.scaleBy(x: round.x(side) > 450 ? -1 : 1, y: 1)
            picture("shoe_\(view)", CGRect(x: -49.5, y: 0, width: 99, height: 90), place)
        }
        if glowing, let side = walk.nextFoot {
            let ring = CGRect(x: round.x(side) - 62, y: round.floor(foot(side)) - 68, width: 124, height: 116)
            ctx.stroke(Path(ellipseIn: ring), with: .color(Self.gold), lineWidth: 12)
        }
        let bent = walk.phase == .back && walk.count > 0 || walk.phase == .bow || walk.phase == .wait
        var torso = ctx
        torso.translateBy(x: 450, y: hip)
        torso.rotate(by: .degrees(lean))
        // The last bow is the deepest.
        torso.scaleBy(x: 1, y: walk.phase == .wait ? 0.86 : 1)
        picture(bent ? "\(view)_bow" : view, CGRect(x: -150, y: -385, width: 300, height: 400), torso)
        if walk.phase == .bow, !solved, glowing || round.guide != .none {
            for to in OsehBow.allCases { arrow(to, hip, ctx) }
        }
    }

    private func arrow(_ to: OsehBow, _ hip: CGFloat, _ ctx: GraphicsContext) {
        let lit = glowing && to == walk.nextBow
        var place = ctx
        if to == .middle, round.front {
            place.translateBy(x: 450, y: round.floor(2) + 70)
            place.scaleBy(x: 1, y: -1)
            place.translateBy(x: 0, y: 260)
        } else {
            place.translateBy(x: 450, y: hip - 190)
            if to != .middle, to.side == round.at(.left) { place.scaleBy(x: -1, y: 1) }
        }
        var shaft = Path(), tip = Path()
        if to == .middle {
            shaft.move(to: CGPoint(x: 0, y: -200))
            shaft.addLine(to: CGPoint(x: 0, y: -250))
            tip.addLines([CGPoint(x: -32, y: -250), CGPoint(x: 0, y: -290), CGPoint(x: 32, y: -250)])
        } else {
            shaft.move(to: CGPoint(x: 110, y: -150))
            shaft.addQuadCurve(to: CGPoint(x: 216, y: -60), control: CGPoint(x: 190, y: -130))
            tip.addLines([CGPoint(x: 250, y: -62), CGPoint(x: 226, y: -10), CGPoint(x: 186, y: -56)])
        }
        tip.closeSubpath()
        let color = lit ? Self.gold : Color(hex: "16786B").opacity(0.6)
        place.stroke(shaft, with: .color(color), style: StrokeStyle(lineWidth: 16, lineCap: .round))
        place.fill(tip, with: .color(color))
    }
}
