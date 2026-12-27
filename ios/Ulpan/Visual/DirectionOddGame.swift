import SwiftUI

enum FlockScene {
    case sky, meadow, sea

    var colors: [Color] {
        switch self {
        case .sky: [Color(hex: "6CB9E8"), Color(hex: "D3EEFA")]
        case .meadow: [Color(hex: "BFE6F5"), Color(hex: "A9D68B")]
        case .sea: [Color(hex: "5CC0D0"), Color(hex: "1B7391")]
        }
    }
}

/// The animals are the ones children already sort in the classification games. Their pictures face left.
enum Flyer: String, CaseIterable {
    case dove, bee, dolphin, shark, whale

    var label: String {
        switch self {
        case .dove: "יונה"
        case .bee: "דבורה"
        case .dolphin: "דולפין"
        case .shark: "כריש"
        case .whale: "לווייתן"
        }
    }

    var picture: String { "organism_\(rawValue)" }

    var scene: FlockScene {
        switch self {
        case .dove: .sky
        case .bee: .meadow
        case .dolphin, .shark, .whale: .sea
        }
    }
}

/// The flock faces `heading`. The stray is turned from it by `turn`. Degrees run clockwise from facing right.
struct FlockWave: Equatable {
    let heading, stray, turn: Int
}

/// `columns` lists the animals in each line of the formation. With `steering` the player turns the stray back
/// instead of having it turn by itself.
struct FlockPlan {
    static let steerStep = 15
    let columns: [Int]
    let waves, step: Int
    let turns: [Int]
    let steering: Bool
    var size: Int { columns.reduce(0, +) }

    /// The four missions of a game, in order. LITTLE starts by spotting the stray and ends by steering it back.
    static func plans(for level: Level) -> [FlockPlan] {
        if level == .baby {
            let pair = FlockPlan(columns: [2, 1], waves: 1, step: 180, turns: [180], steering: false)
            return [pair, pair, pair, pair]
        }
        let spot = FlockPlan(columns: [3, 2], waves: 2, step: 45, turns: [-90, 90, 180], steering: false)
        let steer = FlockPlan(columns: [3, 2, 3], waves: 2, step: 45, turns: [-45, 45], steering: true)
        return [spot, spot, steer, steer]
    }
}

/// The rules of one mission, kept apart from the view.
struct FlockMission {
    let flyer: Flyer
    let plan: FlockPlan
    let waves: [FlockWave]
    private(set) var index = 0
    private(set) var offset: Int
    private(set) var steering = false
    private(set) var done = false

    init(flyer: Flyer, plan: FlockPlan, waves: [FlockWave]) {
        self.flyer = flyer
        self.plan = plan
        self.waves = waves
        offset = waves[0].turn
    }

    var wave: FlockWave { waves[index] }
    var signature: String { "\(flyer.rawValue):\(waves)" }

    /// Every maneuver adds a full spin, so watching the turn doesn't give the next stray away.
    func angle(_ i: Int) -> Int { flockAngle + (i == wave.stray ? offset : 0) }

    var flockAngle: Int { index * 360 + wave.heading }

    /// Returns false for an animal that already faces the right way and true once the flock can take off.
    mutating func pick(_ i: Int) -> Bool? {
        guard !done, !steering, (0..<plan.size).contains(i) else { return nil }
        guard i == wave.stray else { return false }
        if plan.steering {
            steering = true
            return nil
        }
        offset = 0
        return rejoin()
    }

    mutating func steer(_ steps: Int) -> Bool? {
        guard steering else { return nil }
        offset += steps * FlockPlan.steerStep
        return rejoin()
    }

    /// Follow a finger without rejoining until it lets go.
    mutating func aim(_ degrees: Double) {
        guard steering else { return }
        let gap = (degrees - Double(wave.heading + offset)).truncatingRemainder(dividingBy: 360)
        let delta = (gap + 540).truncatingRemainder(dividingBy: 360) - 180
        offset += Int((delta / Double(FlockPlan.steerStep)).rounded()) * FlockPlan.steerStep
    }

    mutating func rejoin() -> Bool? {
        guard offset % 360 == 0 else { return nil }
        steering = false
        if index == waves.count - 1 {
            done = true
            return true
        }
        index += 1
        offset = wave.turn
        return nil
    }

    static func deal(level: Level) -> [FlockMission] {
        zip(Flyer.allCases.shuffled(), FlockPlan.plans(for: level)).map { flyer, plan in
            var waves = [FlockWave]()
            while waves.count < plan.waves {
                let wave = FlockWave(heading: Int.random(in: 0..<(360 / plan.step)) * plan.step,
                                     stray: Int.random(in: 0..<plan.size), turn: plan.turns.randomElement()!)
                // A vertical flock has no upright side to share, so a slight stray could be the only one on its back.
                if plan.steering && wave.heading % 180 == 90 { continue }
                if let last = waves.last, last.stray == wave.stray || last.heading == wave.heading { continue }
                waves.append(wave)
            }
            return FlockMission(flyer: flyer, plan: plan, waves: waves)
        }
    }
}

struct DirectionOddGame: View {
    @ObservedObject var s: GameSession
    @State private var missions = [FlockMission]()

    var body: some View {
        ZStack {
            if missions.indices.contains(s.stage) {
                FlockBoard(s: s, mission: missions[s.stage], total: missions.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if missions.isEmpty {
                missions = DealHistory.dealFresh(key: "DIRECTION_ODD:\(s.level.rawValue)",
                                                 signature: { $0[0].signature }) {
                    FlockMission.deal(level: s.level)
                }
            }
        }
    }
}

private struct FlockBoard: View {
    @ObservedObject var s: GameSession
    @State var mission: FlockMission
    let total: Int
    @State private var miss: Int?
    @State private var shake = 0.0
    @State private var lap = 0.0

    var body: some View {
        GeometryReader { geo in
            let plan = mission.plan
            let widest = CGFloat(plan.columns.max()!)
            let rowHeight = (geo.size.height - (plan.steering ? 64 : 0)) / CGFloat(plan.columns.count)
            let cell = min(geo.size.width / widest, rowHeight, 170)
            let centers = places(width: geo.size.width, rowHeight: rowHeight, cell: cell)
            let span = max(geo.size.width, geo.size.height) * 1.25
            ZStack {
                LinearGradient(colors: mission.flyer.scene.colors, startPoint: .top, endPoint: .bottom)
                TimelineView(.animation(minimumInterval: 1 / 30)) { time in
                    Canvas { ctx, size in drawScene(in: &ctx, scene: mission.flyer.scene, size: size, drift: drift(time.date)) }
                }
                ForEach(0..<plan.size, id: \.self) { i in
                    animal(i, cell: cell, span: span).position(centers[i])
                }
                if mission.steering {
                    Color.clear.contentShape(Rectangle())
                        .teaches("steer") { size in Teacher.around(centers[mission.wave.stray], min(size.width, size.height) * 0.16, from: -60, to: 40) }
                        .gesture(DragGesture(minimumDistance: 4).onChanged { value in
                            let center = centers[mission.wave.stray]
                            let angle = atan2(value.location.y - center.y, value.location.x - center.x)
                            withAnimation(.linear(duration: 0.14)) { mission.aim(Double(angle) * 180 / .pi) }
                        }.onEnded { _ in finish { $0.rejoin() } })
                        .accessibilityHidden(true)
                    controls.frame(maxHeight: .infinity, alignment: .bottom)
                }
            }
            .frame(width: geo.size.width, height: geo.size.height)
            .clipShape(RoundedRectangle(cornerRadius: 24))
        }
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: "מי פונה לכיוון שונה?",
                    source: "מישהו טעה בדרך! מצאו אותו והחזירו אותו לכיוון", hint: true)
            s.onNumber = { pick($0) }
        }
    }

    /// Reading order: the first animal is at the top right.
    private func places(width: CGFloat, rowHeight: CGFloat, cell: CGFloat) -> [CGPoint] {
        let columns = mission.plan.columns
        let gap = min(width / CGFloat(columns.max()!), cell * 1.5)
        return columns.enumerated().flatMap { r, count in
            (0..<count).map { c in
                CGPoint(x: width / 2 + gap * (CGFloat(count - 1) / 2 - CGFloat(c)), y: rowHeight * (CGFloat(r) + 0.5))
            }
        }
    }

    private func drift(_ date: Date) -> Double {
        date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 4.2) / 4.2 * 2 * .pi
    }

    private func pick(_ i: Int) {
        guard !s.solved, !mission.steering, (0..<mission.plan.size).contains(i) else { return }
        s.dismissHint()
        if i != mission.wave.stray {
            miss = i
            shake = 1
            withAnimation(.linear(duration: 0.6)) { shake = 0 }
            s.answer(false)
            return
        }
        miss = nil
        finish { $0.pick(i) }
    }

    private func finish(_ move: (inout FlockMission) -> Bool?) {
        var next = mission
        let result = move(&next)
        withAnimation(.easeInOut(duration: next.steering ? 0.14 : 0.75)) { mission = next }
        if result == true {
            // The rescued flock leaves the scene and comes back around from the other side.
            // The whole lap has to fit in the pause before the next round, `AdvanceButton.defaultDelay`.
            withAnimation(.linear(duration: 1.5).delay(0.15)) { lap = 1 }
            s.answer(true)
        }
    }

    private func animal(_ i: Int, cell: CGFloat, span: CGFloat) -> some View {
        let steering = mission.steering && i == mission.wave.stray
        return Button { pick(i) } label: {
            FlyerView(flyer: mission.flyer, angle: Double(mission.angle(i)), flock: Double(mission.flockAngle), shake: miss == i ? shake : 0, lap: lap,
                      span: span, trail: s.hint && !s.solved && !mission.steering, dial: steering,
                      goal: steering && s.hint ? Double(mission.wave.heading) : nil)
                .frame(width: cell, height: cell)
                .contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview(mission.flyer.label) })).allowsHitTesting(!s.solved && !mission.steering)
        .accessibilityLabel("\(mission.flyer.label) \(i + 1)")
        .accessibilityIdentifier("flock-\(i)")
    }

    private var controls: some View {
        HStack(spacing: 12) {
            steerButton("arrow.counterclockwise", "סיבוב נגד כיוון השעון", steps: -1)
            Text("סובבו עד שיפנה כמו כולם")
                .font(.perek(.callout, .bold)).foregroundStyle(Color.ink).multilineTextAlignment(.center)
                .padding(.horizontal, 12).padding(.vertical, 8)
                .background(Color.paper, in: RoundedRectangle(cornerRadius: 16))
            steerButton("arrow.clockwise", "סיבוב עם כיוון השעון", steps: 1)
        }
        .padding(6)
    }

    private func steerButton(_ symbol: String, _ label: String, steps: Int) -> some View {
        Button { finish { $0.steer(steps) } } label: {
            Image(systemName: symbol).font(.title2.bold()).foregroundStyle(Color.tealGame)
                .frame(width: 52, height: 52).background(Color.paper, in: Circle())
        }
        .buttonStyle(.plain).accessibilityLabel(label)
        .accessibilityIdentifier(steps > 0 ? "steer-right" : "steer-left")
    }
}

/// Animates the heading itself, so an animal can roll upright halfway through a turn.
private struct FlyerView: View, Animatable {
    let flyer: Flyer
    var angle, flock, shake, lap: Double
    let span: CGFloat
    let trail, dial: Bool
    let goal: Double?

    var animatableData: AnimatablePair<AnimatablePair<Double, Double>, AnimatablePair<Double, Double>> {
        get { AnimatablePair(AnimatablePair(angle, flock), AnimatablePair(shake, lap)) }
        set {
            angle = newValue.first.first
            flock = newValue.first.second
            shake = newValue.second.first
            lap = newValue.second.second
        }
    }

    /// One that is only slightly off course rolls with its flock, otherwise a stray near the vertical
    /// would stand out by its flipped belly and not by its direction.
    private var roll: Double {
        let gap = ((angle - flock).truncatingRemainder(dividingBy: 360) + 540).truncatingRemainder(dividingBy: 360) - 180
        return abs(gap) < 80 ? flock : angle
    }

    private func rim(_ degrees: Double, _ radius: CGFloat) -> CGPoint {
        CGPoint(x: cos(degrees * .pi / 180) * radius, y: sin(degrees * .pi / 180) * radius)
    }

    private func dot(_ center: CGPoint, _ radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
    }

    var body: some View {
        // Accelerate out of the scene, then slow down on the way back in.
        let flown = lap < 0.5 ? pow(lap * 2, 2) : -pow(2 - lap * 2, 2)
        let way = rim(angle, CGFloat(flown) * span)
        let moving = lap > 0 && lap < 1
        Canvas { ctx, size in
            let cell = size.width
            ctx.translateBy(x: size.width / 2, y: size.height / 2)
            if moving || trail {
                var lines = ctx
                lines.rotate(by: .degrees(angle))
                for (i, y) in [-0.16, 0, 0.16].enumerated() {
                    let end: CGFloat = i == 1 ? 0.5 : 0.46
                    var line = Path()
                    line.move(to: CGPoint(x: -cell * 0.36, y: cell * y))
                    line.addLine(to: CGPoint(x: -cell * end, y: cell * y))
                    lines.stroke(line, with: .color(.white.opacity(0.85)),
                                 style: StrokeStyle(lineWidth: cell * 0.035, lineCap: .round))
                }
            }
            var body = ctx
            body.rotate(by: .degrees(angle + sin(shake * 22) * 14 * shake))
            // The pictures face left. An animal rolls upright when it heads that way.
            body.scaleBy(x: -1, y: cos(roll * .pi / 180) < -0.001 ? -1 : 1)
            if let picture = Art.load(flyer.picture) {
                let width = cell * 0.8, height = width * picture.size.height / picture.size.width
                body.draw(Image(uiImage: picture), in: CGRect(x: -width / 2, y: -height / 2, width: width, height: height))
            }
            if dial {
                // A steering ring with its handle at the animal's head. The hint marks where the flock is heading.
                let radius = cell * 0.44
                ctx.stroke(dot(.zero, radius), with: .color(.paper), style: StrokeStyle(lineWidth: 3, dash: [7, 6]))
                if let goal { ctx.fill(dot(rim(goal, radius), 9), with: .color(Color(hex: "39C27F"))) }
                ctx.fill(dot(rim(angle, radius), 8), with: .color(.paper))
                ctx.fill(dot(rim(angle, radius), 5.5), with: .color(Color(hex: "E4572E")))
            }
        }
        .offset(x: way.x, y: way.y)
    }
}

/// Fixed pseudo-random spots, so the scenery stays put between frames.
private func spot(_ i: Int, _ salt: Int) -> CGFloat {
    CGFloat(abs(sin(Double(i) * 12.9898 + Double(salt) * 78.233) * 43758.547).truncatingRemainder(dividingBy: 1))
}

private func drawScene(in ctx: inout GraphicsContext, scene: FlockScene, size: CGSize, drift: Double) {
    let unit = min(size.width, size.height)
    func circle(_ x: CGFloat, _ y: CGFloat, _ r: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: x - r, y: y - r, width: r * 2, height: r * 2))
    }
    switch scene {
    case .sky:
        let puffs: [(CGFloat, CGFloat, CGFloat)] = [(-1.1, 0.2, 0.75), (0, -0.2, 1), (1.1, 0.2, 0.8)]
        for i in 0..<7 {
            let x = size.width * spot(i, 4) + CGFloat(sin(drift + Double(i))) * unit * 0.015
            let y = size.height * spot(i, 5)
            let puff = unit * (0.045 + 0.035 * spot(i, 6))
            for (dx, dy, r) in puffs {
                ctx.fill(circle(x + dx * puff, y + dy * puff, puff * r), with: .color(.white.opacity(0.75)))
            }
        }
    case .sea:
        for i in 0..<18 {
            let rise = (spot(i, 7) + 1 - CGFloat(drift / (2 * .pi))).truncatingRemainder(dividingBy: 1)
            ctx.stroke(circle(size.width * spot(i, 9), size.height * rise, unit * (0.006 + 0.012 * spot(i, 8))),
                       with: .color(.white.opacity(0.4)), lineWidth: 1.5)
        }
        for i in 0..<9 {
            let x = size.width * (CGFloat(i) + 0.5) / 9
            let tall = unit * (0.1 + 0.1 * spot(i, 10))
            let sway = CGFloat(sin(drift + Double(i))) * unit * 0.02
            var weed = Path()
            weed.move(to: CGPoint(x: x, y: size.height))
            weed.addQuadCurve(to: CGPoint(x: x + sway, y: size.height - tall),
                              control: CGPoint(x: x - sway, y: size.height - tall / 2))
            ctx.stroke(weed, with: .color(Color(hex: "2E8B6B")), style: StrokeStyle(lineWidth: unit * 0.018, lineCap: .round))
        }
    case .meadow:
        let petals = [Color(hex: "F27BA5"), Color.white, Color(hex: "B07CE0")]
        for i in 0..<12 {
            let x = size.width * spot(i, 11), y = size.height * (0.72 + 0.25 * spot(i, 12))
            let petal = unit * 0.014
            for p in 0..<5 {
                let a = Double(p) * 2 * .pi / 5
                ctx.fill(circle(x + CGFloat(cos(a)) * petal * 1.3, y + CGFloat(sin(a)) * petal * 1.3, petal),
                         with: .color(petals[i % 3]))
            }
            ctx.fill(circle(x, y, petal * 0.8), with: .color(Color(hex: "FFD166")))
        }
    }
}
