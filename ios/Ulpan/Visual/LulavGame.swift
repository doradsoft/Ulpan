import SwiftUI

/// The ways of the lulav, clockwise from the top of the screen and 60 degrees apart. The boy always faces east.
enum LulavWay: CaseIterable {
    case up, east, south, down, west, north

    var name: String {
        switch self {
        case .up: "למעלה"
        case .east: "מזרח"
        case .south: "דרום"
        case .down: "למטה"
        case .west: "מערב"
        case .north: "צפון"
        }
    }
    var x: CGFloat { self == .up || self == .down ? 0 : self == .east || self == .south ? 0.866 : -0.866 }
    var y: CGFloat { self == .up ? -1 : self == .down ? 1 : self == .east || self == .north ? -0.5 : 0.5 }
    var opposite: Self { Self.allCases[(Self.allCases.firstIndex(of: self)! + 3) % 6] }
    var angle: Angle { .radians(Double(atan2(y, x))) }

    static func nearest(_ to: CGSize) -> Self {
        allCases.max { $0.x * to.width + $0.y * to.height < $1.x * to.width + $1.y * to.height }!
    }
}

/// The שולחן ערוך goes around to the right, and the האר״י starts from the south.
enum LulavCustom: CaseIterable {
    case ashkenaz, sepharad
    var order: [LulavWay] {
        self == .ashkenaz ? [.east, .south, .west, .north, .up, .down] : [.south, .north, .east, .up, .down, .west]
    }
    var question: String { self == .ashkenaz ? "איך מנענעים במנהג אשכנז?" : "איך מנענעים במנהג ספרד?" }
    var source: String { self == .ashkenaz ? "שולחן ערוך, אורח חיים תרנ״א" : "האר״י, שער הכוונות" }
}

/// The two customs always come in pairs, and either may be first.
struct LulavRound: Equatable {
    /// What helps: the next way glows, the whole order is written, or nothing.
    enum Guide { case glow, order, none }
    /// The verse has a word for every way, and nothing is waved at the Name, which follows the first word.
    static let hallelWords = ["הודו", "כי", "טוב", "כי", "לעולם", "חסדו"]

    let custom: LulavCustom
    let guide: Guide
    let hallel: Bool

    static func deal(level: Level, customs: [LulavCustom] = LulavCustom.allCases.shuffled()) -> [LulavRound] {
        let guides: [Guide] = level == .big ? [.order, .none] : level == .teen ? [.none] : [.glow]
        return guides.flatMap { guide in customs.map { LulavRound(custom: $0, guide: guide, hallel: level == .teen) } }
    }

    func word(_ step: Int) -> String { hallel ? Self.hallelWords[step] : custom.order[step].name }
}

/// What was waved. Keep in sync with lulav.ts and Lulav.kt.
struct LulavRun: Equatable {
    static let waves = 3
    static let nameMillis = 1200

    let round: LulavRound
    private(set) var step = 0
    private(set) var waved = 0
    private(set) var resting = false
    private(set) var mistakes = 0
    private(set) var misses = 0

    init(_ round: LulavRound) { self.round = round }

    var finished: Bool { step == LulavWay.allCases.count }
    var wanted: LulavWay? { resting || finished ? nil : round.custom.order[step] }

    /// One wave out and back. False for a mistake, which keeps whatever was done, and nil when nobody waves.
    mutating func wave(_ way: LulavWay) -> Bool? {
        guard let wanted else { return nil }
        guard way == wanted else {
            mistakes += 1
            misses += 1
            return false
        }
        misses = 0
        waved += 1
        if waved == Self.waves {
            resting = round.hallel && step == 0
            step += 1
            waved = 0
        }
        return true
    }

    mutating func rested() { resting = false }
}

/// One touch, which may hold many waves. The stage is 900 wide.
struct LulavSwing: Equatable {
    static let far: CGFloat = 90, near: CGFloat = 45
    private(set) var out: LulavWay?
    private(set) var idle = false
    private(set) var last: LulavWay?

    /// Follows the hands and tells which way was waved, at the return. A wrong way is told at once.
    /// Swinging a little past the chest after a wave is not a wave to the other side.
    mutating func move(_ to: CGSize, next: LulavWay?) -> LulavWay? {
        let distance = hypot(to.width, to.height)
        if let done = out {
            guard distance <= Self.near else { return nil }
            out = nil
            if idle {
                idle = false
                return nil
            }
            last = done
            return done
        }
        guard distance >= Self.far else { return nil }
        let way = LulavWay.nearest(to)
        out = way
        idle = way != next
        return idle && next != nil && way.opposite != last ? way : nil
    }
}

struct LulavGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [LulavRound]()

    var body: some View {
        // An empty Group never appears, so it would never deal.
        ZStack {
            if !rounds.isEmpty {
                LulavBoard(s: s, round: rounds[min(s.stage, rounds.count - 1)], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear { if rounds.isEmpty { rounds = LulavRound.deal(level: s.level) } }
    }
}

private struct LulavBoard: View {
    @ObservedObject var s: GameSession
    let round: LulavRound
    let total: Int
    @State private var run: LulavRun
    @State private var pull = CGSize.zero
    @State private var held: Held?
    @State private var swing = LulavSwing()
    @State private var shake: CGFloat = 0
    @State private var flicks = 0

    private enum Held: Equatable { case species, arrow(LulavWay), nothing }
    private static let reach: CGFloat = 150

    init(s: GameSession, round: LulavRound, total: Int) {
        self.s = s
        self.round = round
        self.total = total
        _run = State(initialValue: LulavRun(round))
    }

    private var glowing: LulavWay? {
        !s.solved && (s.hint || round.guide == .glow || run.misses > 1) ? run.wanted : nil
    }

    var body: some View {
        VStack(spacing: 6) {
            order.environment(\.layoutDirection, .rightToLeft)
            stage.aspectRatio(0.9, contentMode: .fit).frame(maxWidth: 640).environment(\.layoutDirection, .leftToRight)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: round.custom.question, source: round.custom.source, hint: true, hintDuration: 6)
            // Clockwise from the top.
            s.onNumber = { index in
                guard LulavWay.allCases.indices.contains(index) else { return }
                tap(LulavWay.allCases[index])
            }
        }
        .onDisappear { s.onNumber = nil }
        .task(id: run.resting) {
            guard run.resting else { return }
            do { try await Task.sleep(for: .milliseconds(LulavRun.nameMillis)) } catch { return }
            run.rested()
        }
    }

    /// True for a right wave.
    @discardableResult
    private func wave(_ way: LulavWay) -> Bool {
        guard !s.solved else { return false }
        let first = run.waved == 0, step = run.step
        guard let right = run.wave(way) else { return false }
        s.dismissHint()
        if !right {
            shake = 1
            withAnimation(.linear(duration: 0.5)) { shake = 0 }
            s.answer(false)
        } else if run.finished {
            s.answer(true)
        } else if first {
            s.reader.preview(round.word(step))
        }
        return right
    }

    /// A tap waves once by itself.
    private func tap(_ way: LulavWay) {
        guard wave(way) else { return }
        flicks += 1
        let mine = flicks
        withAnimation(.easeOut(duration: 0.17)) { pull = CGSize(width: way.x * Self.reach, height: way.y * Self.reach) }
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(170))
            guard mine == flicks, held == nil else { return }
            withAnimation(.easeIn(duration: 0.17)) { pull = .zero }
        }
    }

    /// The six ways from right to left. What was done is filled in, and a guide also writes what is next.
    private var order: some View {
        HStack(spacing: 4) {
            ForEach(Array(round.custom.order.enumerated()), id: \.element) { i, way in
                let done = i < run.step, now = i == run.step && !run.resting, lit = way == glowing
                let shown = done || lit || round.guide != .none
                VStack(spacing: 1) {
                    ZStack {
                        if shown { LulavArrow().fill(Color(hex: "16786B")).rotationEffect(way.angle) } else { Circle().fill(Color(hex: "D9CBA9")).frame(width: 6, height: 6) }
                    }
                    .frame(width: 25, height: 25)
                    Text(shown || round.hallel ? round.word(i) : " ").font(.perek(12, .heavy)).foregroundStyle(Color.ink).lineLimit(1).minimumScaleFactor(0.6)
                    HStack(spacing: 3) {
                        ForEach(0..<LulavRun.waves, id: \.self) { n in
                            Circle().fill(Color(hex: done || i == run.step && n < run.waved ? "3FA34D" : "D9CBA9")).frame(width: 6, height: 6)
                        }
                    }
                }
                .frame(maxWidth: .infinity).padding(.vertical, 4)
                .background(slot(done: done, now: now, lit: lit))
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(shown || round.hallel ? round.word(i) : "כיוון \(i + 1)")
                .accessibilityValue("\(done ? LulavRun.waves : i == run.step ? run.waved : 0) מתוך \(LulavRun.waves)")
                .accessibilityIdentifier("lulav-slot-\(i)")
                if round.hallel, i == 0 {
                    Text("לה׳").font(.perek(13, .heavy)).foregroundStyle(Color.ink).fixedSize()
                        .padding(.horizontal, 6).frame(maxHeight: .infinity)
                        .background(slot(done: run.step > 0 && !run.resting, now: run.resting, lit: run.resting))
                        .accessibilityIdentifier("lulav-name")
                }
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .frame(maxWidth: 560)
    }

    private func slot(done: Bool, now: Bool, lit: Bool) -> some View {
        RoundedRectangle(cornerRadius: 12).fill(lit ? Color(hex: "FFE9B5") : done ? Color(hex: "D8F3ED") : Color.paper)
            .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(Color(hex: lit ? "D99A1C" : now ? "16786B" : done ? "6FBCAE" : "D9CBA9"), lineWidth: 2))
    }

    private var stage: some View {
        GeometryReader { area in
            let u = area.size.width / 900
            ZStack(alignment: .topLeading) {
                LulavScene(hallel: round.hallel, glowing: glowing, x: pull.width, y: pull.height).accessibilityHidden(true)
                // For tests and screen readers. The touches belong to the whole stage.
                ForEach(LulavWay.allCases, id: \.self) { way in label(way, u, area.size.width) }
            }
            .clipShape(RoundedRectangle(cornerRadius: 26))
            .contentShape(Rectangle())
            .teaches("wave", !s.solved && run.step == 0 && run.waved == 0 && round.guide != .none) { size in
                let way = round.custom.order[0]
                let u: CGFloat = size.width / 900
                let far: CGFloat = Self.reach * u
                let hands = CGPoint(x: LulavScene.hands.x * u, y: LulavScene.hands.y * u)
                let steps: [CGFloat] = [0, 1, 0, 1, 0]
                return steps.map { (step: CGFloat) -> CGPoint in
                    CGPoint(x: hands.x + way.x * far * step, y: hands.y + way.y * far * step)
                }
            }
            .gesture(DragGesture(minimumDistance: 0).onChanged { drag($0, u) }.onEnded { drop($0, u) })
            .modifier(LulavShake(amount: shake))
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("lulav-stage")
        }
    }

    private func label(_ way: LulavWay, _ u: CGFloat, _ width: CGFloat) -> some View {
        let spot = LulavScene.spot(way)
        let font: CGFloat = min(21, max(12, width / 27))
        let x: CGFloat = (spot.x - 95) * u
        let y: CGFloat = (spot.y - 50) * u
        let traits: AccessibilityTraits = way == glowing ? [.isButton, .isSelected] : .isButton
        return Text(way.name).font(.perek(font, .heavy)).foregroundStyle(Color.ink).lineLimit(1).fixedSize()
            .padding(.horizontal, 7).background(Color.paper.opacity(0.85), in: Capsule())
            .frame(width: 190 * u, height: 150 * u, alignment: .bottom)
            .accessibilityElement(children: .ignore).accessibilityLabel(way.name)
            .accessibilityIdentifier("lulav-way-\(way)").accessibilityAddTraits(traits)
            .accessibilityAction { tap(way) }
            .offset(x: x, y: y)
    }

    private func drag(_ touch: DragGesture.Value, _ u: CGFloat) {
        guard u > 0 else { return }
        if held == nil {
            let x = touch.startLocation.x / u, y = touch.startLocation.y / u
            let arrow = LulavWay.allCases.first { abs(x - LulavScene.spot($0).x) < 95 && abs(y - LulavScene.spot($0).y - 25) < 75 }
            held = arrow.map { .arrow($0) } ?? ((324...621).contains(x) && (190...610).contains(y) ? .species : .nothing)
            swing = LulavSwing()
            if held == .species {
                flicks += 1
                pull = .zero
            }
        }
        guard held == .species, !s.solved else { return }
        let to = CGSize(width: touch.translation.width / u, height: touch.translation.height / u)
        let distance = hypot(to.width, to.height)
        guard distance > 14 || pull != .zero else { return }
        let part = min(1, Self.reach / max(1, distance))
        pull = CGSize(width: to.width * part, height: to.height * part)
        if let way = swing.move(to, next: run.wanted) { wave(way) }
    }

    private func drop(_ touch: DragGesture.Value, _ u: CGFloat) {
        let what = held, last = swing
        held = nil
        swing = LulavSwing()
        guard u > 0 else { return }
        switch what {
        case .arrow(let way): if hypot(touch.translation.width, touch.translation.height) / u <= 14 { tap(way) }
        case .species:
            withAnimation(.easeOut(duration: 0.15)) { pull = .zero }
            // The hands come back by themselves.
            if let way = last.out, !last.idle { wave(way) }
        default: break
        }
    }
}

private struct LulavArrow: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.addLines([(-44, -13), (8, -13), (8, -36), (52, 0), (8, 36), (8, 13), (-44, 13)].map {
            CGPoint(x: rect.midX + $0.0 * rect.width / 120, y: rect.midY + $0.1 * rect.width / 120)
        })
        path.closeSubpath()
        return path
    }
}

private struct LulavShake: GeometryEffect {
    var amount: CGFloat
    var animatableData: CGFloat {
        get { amount }
        set { amount = newValue }
    }

    func effectValue(size: CGSize) -> ProjectionTransform {
        ProjectionTransform(CGAffineTransform(translationX: sin(amount * 4 * .pi) * 7 * amount, y: 0))
    }
}

/// Everything on a stage of 900 by 1000, as in tools/lulav-art.mjs.
private struct LulavScene: View, Animatable {
    static let hands = CGPoint(x: 470, y: 530)
    static func spot(_ way: LulavWay) -> CGPoint {
        let far: CGFloat = way == .up ? 420 : way == .down ? 360 : 300
        return CGPoint(x: hands.x + way.x * far, y: hands.y + way.y * far)
    }

    let hallel: Bool
    let glowing: LulavWay?
    var x: CGFloat
    var y: CGFloat

    var animatableData: AnimatablePair<CGFloat, CGFloat> {
        get { AnimatablePair(x, y) }
        set { (x, y) = (newValue.first, newValue.second) }
    }

    var body: some View {
        Canvas { context, size in
            var ctx = context
            ctx.scaleBy(x: size.width / 900, y: size.width / 900)
            draw(ctx)
        }
    }

    private func picture(_ name: String, _ place: CGRect, _ ctx: GraphicsContext) {
        guard let image = Art.load("object_lulav_\(name)") else { return }
        ctx.draw(Image(uiImage: image), in: place)
    }

    private func draw(_ ctx: GraphicsContext) {
        picture(hallel ? "shul" : "sukkah", CGRect(x: 0, y: 0, width: 900, height: 1000), ctx)
        for way in LulavWay.allCases {
            let lit = way == glowing
            var place = ctx
            place.translateBy(x: Self.spot(way).x, y: Self.spot(way).y)
            place.rotate(by: way.angle)
            place.scaleBy(x: lit ? 1.35 : 1.15, y: lit ? 1.35 : 1.15)
            let arrow = LulavArrow().path(in: CGRect(x: -60, y: -60, width: 120, height: 120))
            place.stroke(arrow, with: .color(lit ? Color(hex: "A86A00") : Color.paper), style: StrokeStyle(lineWidth: 8, lineJoin: .round))
            place.fill(arrow, with: .color(Color(hex: lit ? "FFC23C" : "16786B")))
        }
        // North is on the far side of the boy.
        let behind = x < -8 && y < -8
        if behind { species(ctx) }
        picture("boy", CGRect(x: 225, y: 330, width: 300, height: 460), ctx)
        if !behind { species(ctx) }
    }

    private func species(_ ctx: GraphicsContext) {
        let at = CGPoint(x: Self.hands.x + x, y: Self.hands.y + y)
        var sleeve = Path()
        sleeve.move(to: CGPoint(x: 396, y: 516))
        sleeve.addQuadCurve(to: CGPoint(x: at.x + 2, y: at.y + 14), control: CGPoint(x: (396 + at.x) / 2 + 8, y: max(516, at.y) + 26))
        ctx.stroke(sleeve, with: .color(Color(hex: "CFDBE4")), style: StrokeStyle(lineWidth: 42, lineCap: .round))
        ctx.stroke(sleeve, with: .color(Color(hex: "FDFDFB")), style: StrokeStyle(lineWidth: 35, lineCap: .round))
        var place = ctx
        place.translateBy(x: at.x, y: at.y)
        place.rotate(by: .degrees(Double(x) / 22))
        picture("bundle", CGRect(x: -120, y: -330, width: 240, height: 420), place)
    }
}
