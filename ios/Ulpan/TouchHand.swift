import SwiftUI

/// Shows with a hand how something on the board is dragged. It goes away at the first touch, or after it was shown `times` times.
/// A gesture that was shown and followed by a touch is not shown again in the same game. Keep in sync with Compose.
@MainActor
final class Teacher: ObservableObject {
    /// One gesture: its name, and the way of the finger on the screen.
    struct Demo {
        let id: UUID
        let gesture: String
        var way: [CGPoint]
    }

    static let times = 3, turn = 2.1, pause = 0.25
    private static let press = 0.17...0.84

    /// The parts of the board that ask.
    @Published private var asks = [Demo]()
    @Published private var taught = Set<String>()
    /// Nil before the first showing and after the last one.
    @Published private(set) var began: Date?
    private var task: Task<Void, Never>?
    private var shown: String?
    private var touches = 0
    /// Whether the demo of now was seen.
    private var seen = false

    /// The highest part that has something new. The board itself comes before the cards below it.
    var demo: Demo? { asks.filter { !taught.contains($0.gesture) }.min { $0.way[0].y < $1.way[0].y } }

    func show(_ id: UUID, _ gesture: String, _ way: [CGPoint]) {
        guard !taught.contains(gesture) else { return }
        guard way.count > 1 else { return drop(id) }
        if let at = asks.firstIndex(where: { $0.id == id }) {
            if asks[at].way != way { asks[at].way = way }
        } else { asks.append(Demo(id: id, gesture: gesture, way: way)) }
        play()
    }

    func drop(_ id: UUID) {
        guard asks.contains(where: { $0.id == id }) else { return }
        asks.removeAll { $0.id == id }
        play()
    }

    /// The player touched the board. A later gesture is taught only after it was seen, and it waits until the player rests.
    func touched() {
        guard let demo else { return }
        if seen || touches == 0 { taught.insert(demo.gesture) }
        touches += 1
        play(again: true)
    }

    /// Begins again for another gesture, or after a touch.
    private func play(again: Bool = false) {
        guard again || shown != demo?.gesture else { return }
        shown = demo?.gesture
        task?.cancel()
        if began != nil { began = nil }
        seen = false
        guard shown != nil else { return }
        let wait = touches == 0 ? 0.6 : 2.5
        task = Task { [weak self] in
            try? await Task.sleep(for: .seconds(wait))
            guard !Task.isCancelled else { return }
            self?.seen = true
            self?.began = Date()
            try? await Task.sleep(for: .seconds(Double(Self.times) * (Self.turn + Self.pause)))
            guard !Task.isCancelled else { return }
            self?.began = nil
        }
    }

    /// How far the finger is on its way, from 0 to 1, or nil between the showings.
    func step(_ now: Date) -> Double? {
        guard let began else { return nil }
        let step = max(0, now.timeIntervalSince(began)).truncatingRemainder(dividingBy: Self.turn + Self.pause) / Self.turn
        return step < 1 ? step : nil
    }

    nonisolated static func pressed(_ step: Double) -> Bool { press.contains(step) }

    nonisolated static func along(_ way: [CGPoint], step: Double) -> CGPoint {
        let part = min(1, max(0, (step - 0.22) / 0.58))
        return along(way, part: CGFloat(part * part * (3 - 2 * part)))
    }

    /// The point at a part of the length of a broken line.
    nonisolated static func along(_ way: [CGPoint], part: CGFloat) -> CGPoint {
        let steps = Array(zip(way, way.dropFirst()))
        let whole: CGFloat = steps.reduce(0) { sum, step in sum + hypot(step.1.x - step.0.x, step.1.y - step.0.y) }
        var rest = whole * part
        for (a, b) in steps {
            let long = hypot(b.x - a.x, b.y - a.y)
            if rest <= long, long > 0 { return CGPoint(x: a.x + (b.x - a.x) * rest / long, y: a.y + (b.y - a.y) * rest / long) }
            rest -= long
        }
        return way.last ?? .zero
    }

    /// Where the finger is on the screen while it presses. A board may let the thing itself follow it.
    func finger(_ gesture: String, _ now: Date) -> CGPoint? {
        guard let demo, demo.gesture == gesture, let step = step(now), Self.pressed(step) else { return nil }
        return Self.along(demo.way, step: step)
    }

    /// A way around `center` from one angle to another, in degrees clockwise from the right.
    nonisolated static func around(_ center: CGPoint, _ radius: CGFloat, from: CGFloat, to: CGFloat) -> [CGPoint] {
        (0...16).map {
            let angle = (from + (to - from) * CGFloat($0) / 16) * .pi / 180
            return CGPoint(x: center.x + cos(angle) * radius, y: center.y + sin(angle) * radius)
        }
    }
}

private struct TeacherKey: EnvironmentKey { static let defaultValue: Teacher? = nil }
private struct CarryKey: EnvironmentKey { static let defaultValue = CGSize.zero }

extension EnvironmentValues {
    var teacher: Teacher? {
        get { self[TeacherKey.self] }
        set { self[TeacherKey.self] = newValue }
    }

    /// How far the face of a card is dragged away from it.
    var carry: CGSize {
        get { self[CarryKey.self] }
        set { self[CarryKey.self] = newValue }
    }
}

/// Tells the teacher the way of a finger on this part of the board, in its own points.
private struct Teaches: ViewModifier {
    let gesture: String
    let enabled: Bool
    let way: (CGSize) -> [CGPoint]
    @Environment(\.teacher) private var teacher
    @State private var id = UUID()

    func body(content: Content) -> some View {
        content.background(GeometryReader { area in
            let frame = area.frame(in: .global)
            Color.clear
                .onAppear { tell(frame, enabled) }
                .onChange(of: frame) { _, new in tell(new, enabled) }
                .onChange(of: enabled) { _, new in tell(frame, new) }
                .onDisappear { teacher?.drop(id) }
        })
    }

    private func tell(_ frame: CGRect, _ enabled: Bool) {
        guard enabled, frame.width > 0, frame.height > 0 else {
            teacher?.drop(id)
            return
        }
        teacher?.show(id, gesture, way(frame.size).map { CGPoint(x: $0.x + frame.minX, y: $0.y + frame.minY) })
    }
}

extension View {
    /// The way of a finger that shows the `gesture` on this part of the board.
    func teaches(_ gesture: String, _ enabled: Bool = true, way: @escaping (CGSize) -> [CGPoint]) -> some View {
        modifier(Teaches(gesture: gesture, enabled: enabled, way: way))
    }

    /// The same with `points` as parts of the width and the height.
    func teaches(_ gesture: String, _ enabled: Bool, _ points: (CGFloat, CGFloat)...) -> some View {
        teaches(gesture, enabled) { size in points.map { CGPoint(x: size.width * $0.0, y: size.height * $0.1) } }
    }

    /// Only the thing on a card is dragged, and the card stays in its place.
    func carried(_ held: Bool, _ drag: CGSize) -> some View {
        scaleEffect(held ? 1.12 : 1).offset(held ? drag : .zero)
    }

    /// A name stays on its card when the picture above it is dragged.
    func staysOnCard() -> some View { modifier(StaysOnCard()) }
}

private struct StaysOnCard: ViewModifier {
    @Environment(\.carry) private var carry

    func body(content: Content) -> some View { content.offset(x: -carry.width / 1.12, y: -carry.height / 1.12) }
}

/// The board of a round, with the hand above everything on it.
struct Taught<Content: View>: View {
    @ObservedObject var teacher: Teacher
    @ViewBuilder let content: () -> Content
    @State private var last: CGPoint?

    var body: some View {
        content()
            .environment(\.teacher, teacher)
            // Only a board that shows a hand listens to every touch.
            .simultaneousGesture(DragGesture(minimumDistance: 0).onChanged { touch in
                guard touch.startLocation != last else { return }
                last = touch.startLocation
                teacher.touched()
            }, including: teacher.demo == nil ? .subviews : .all)
            .overlay {
                GeometryReader { area in
                    let corner = area.frame(in: .global).origin
                    TimelineView(.animation(minimumInterval: 1 / 60, paused: teacher.began == nil)) { time in
                        Canvas { ctx, _ in
                            guard let demo = teacher.demo, let step = teacher.step(time.date) else { return }
                            let tip = Teacher.along(demo.way, step: step)
                            // It comes, presses, moves along its way and leaves.
                            ctx.opacity = max(0, min(step / 0.12, (1 - step) / 0.12, 1))
                            touchHand(CGPoint(x: tip.x - corner.x, y: tip.y - corner.y), pressed: Teacher.pressed(step), in: ctx)
                        }
                    }
                }
                .allowsHitTesting(false).accessibilityHidden(true)
                .environment(\.layoutDirection, .leftToRight)
            }
    }
}

/// A white hand whose finger touches the screen at `tip`.
private func touchHand(_ tip: CGPoint, pressed: Bool, in context: GraphicsContext) {
    let ink = Color(hex: "16423F")
    if pressed {
        let ring = Path(ellipseIn: CGRect(x: tip.x - 21, y: tip.y - 21, width: 42, height: 42))
        context.fill(ring, with: .color(Color(hex: "FFC23C").opacity(0.45)))
        context.stroke(ring, with: .color(.white), lineWidth: 3)
    }
    var ctx = context
    ctx.translateBy(x: tip.x, y: tip.y - (pressed ? 0 : 7))
    ctx.rotate(by: .degrees(-22))
    let parts: [(CGRect, CGFloat)] = [
        (CGRect(x: -7, y: -5, width: 14, height: 49), 7), (CGRect(x: 6, y: 21, width: 13, height: 27), 6.5), (CGRect(x: 18, y: 24, width: 12, height: 26), 6),
        (CGRect(x: 29, y: 28, width: 11, height: 24), 5.5), (CGRect(x: -7, y: 34, width: 47, height: 34), 13),
    ]
    let thumb = Path { path in
        path.move(to: CGPoint(x: -4, y: 58))
        path.addQuadCurve(to: CGPoint(x: -20, y: 36), control: CGPoint(x: -14, y: 48))
    }
    for (color, wide) in [(ink, CGFloat(5)), (Color.white, 0)] {
        ctx.stroke(thumb, with: .color(color), style: StrokeStyle(lineWidth: 11 + wide, lineCap: .round))
        for (box, round) in parts {
            let part = Path(roundedRect: box, cornerRadius: round)
            if wide > 0 { ctx.stroke(part, with: .color(color), lineWidth: wide) }
            ctx.fill(part, with: .color(color))
        }
    }
    for (x, top) in [(CGFloat(6.5), CGFloat(26)), (18.5, 28), (29.5, 32)] {
        ctx.stroke(Path { $0.addLines([CGPoint(x: x, y: top), CGPoint(x: x, y: 42)]) }, with: .color(ink), lineWidth: 1.6)
    }
}
