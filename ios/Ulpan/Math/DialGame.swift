import SwiftUI

/// The same stories as on the road of time, on a clock with hands. The time that passes is a slice of the dial: a quarter of the
/// dial is a quarter of an hour, and a second hour lies in an inner ring. Keep in sync with Compose.
extension Journey {
    var dialQuestion: String {
        switch missing {
        case .end: "סובבו את המחוג עד הסוף"
        case .start: "סובבו את המחוג אחורה"
        case .length: missing.question
        }
    }

    var dialSource: String { missing == .length ? "הניחו פרוסות זמן עד שעת הסיום" : "הפרוסה הצבעונית מראה כמה זמן עבר" }

    /// The hand was let go. Too much is a miss, and too little waits for more.
    func letGo() -> Bool? {
        let rest = (goal - at) * (missing == .start ? -1 : 1)
        return rest == 0 ? true : rest < 0 ? false : nil
    }

    static func dealDial(level: Level) -> [Journey] {
        guard level == .teen else { return deal(level: level) }
        let stories = Story.daily.shuffled()
        func five(_ from: Int, _ to: Int) -> Int { Int.random(in: from / 5...to / 5) * 5 }
        func one(_ missing: Missing, _ story: Story, _ hour: ClosedRange<Int>, _ minute: Int, _ lengths: Int...) -> Journey {
            Journey(missing, story, Int.random(in: hour) * 60 + minute, lengths, step: 5)
        }
        return [one(.end, stories[0], 8...10, five(25, 50), five(65, 100)), one(.length, stories[1], 13...15, five(20, 50), five(35, 55)),
                one(.start, .candles, 15...16, five(35, 55), five(35, 80)),
                one(.end, .errand, 13...15, five(5, 50), five(15, 25), five(35, 55)),
                one(.length, stories[2], 8...10, five(20, 50), five(65, 95))]
    }
}

struct DialGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [Journey]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                DialBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .onAppear {
            if rounds.isEmpty {
                rounds = DealHistory.dealFresh(key: "ANALOG_DURATION:\(s.level.rawValue)",
                                               signature: { $0.map { "\($0.story.id)\($0.start):\($0.total)" }.joined(separator: ";") }) {
                    Journey.dealDial(level: s.level)
                }
            }
        }
    }
}

private struct DialBoard: View {
    @ObservedObject var s: GameSession
    @State var round: Journey
    let total: Int
    /// Where the finger was, as an angle, and how far the hand has turned in minutes.
    @State private var angle: CGFloat?
    @State private var turned: CGFloat = 0

    private var slices: Bool { round.missing == .length && !s.solved }
    private var now: Int { s.solved ? round.goal : round.at }

    var body: some View {
        GeometryReader { area in
            let size = area.size
            if size.width > 560 && size.width > size.height {
                HStack(spacing: 14) {
                    VStack(spacing: 14) {
                        StoryCard(s: s, round: round, words: true)
                        if slices { tray }
                    }
                    .frame(maxWidth: .infinity)
                    dial(max(1, min(size.height, size.width * 0.52)))
                }
                .frame(width: size.width, height: size.height)
            } else {
                VStack(spacing: 0) {
                    StoryCard(s: s, round: round, words: true)
                    Spacer(minLength: 0)
                    dial(max(1, min(size.width, size.height - (slices ? 240 : 140))))
                    Spacer(minLength: 0)
                    if slices { tray }
                }
                .frame(width: size.width, height: size.height)
            }
        }
        .padding(.vertical, 4)
        .onAppear {
            s.begin(total: total, question: round.dialQuestion, source: round.dialSource, hint: true,
                    narration: round.lines.filter { $0.value != nil }.map(\.reading))
            s.onNumber = { index in
                if round.missing == .length && round.pieces.indices.contains(index) { lay(round.pieces[index]) }
            }
        }
    }

    private func act(_ result: Bool?) {
        guard !s.solved, let result else { return }
        s.answer(result, completionName: round.answer.text)
    }

    private func lay(_ piece: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let result = round.lay(piece)
        if result == nil { s.reader.preview(TimeLength.reading(piece)) } else { act(result) }
    }

    private func dial(_ side: CGFloat) -> some View {
        Dial(round: round, place: CGFloat(now), solved: s.solved, hint: s.hint)
            .animation(.easeInOut(duration: round.missing == .length ? 0.5 : 0.06), value: now)
            .frame(width: side, height: side)
            .contentShape(Circle())
            .gesture(DragGesture(minimumDistance: 0).onChanged { value in
                guard !s.solved else { return }
                s.dismissHint()
                let x = value.location.x - side / 2, y = value.location.y - side / 2
                let next = atan2(x, -y) * 180 / .pi
                if let angle {
                    // The hand turns as far as the finger, from where it was.
                    if hypot(x, y) > side * 0.06 {
                        turned = min(max(turned + ClockTime.delta(angle, next) / 6, CGFloat(round.from)), CGFloat(round.to))
                        round.hold(turned)
                    }
                } else {
                    turned = CGFloat(round.at)
                }
                angle = next
            }.onEnded { _ in
                angle = nil
                act(round.letGo())
            }, including: round.missing == .length ? .none : .all)
            .environment(\.layoutDirection, .leftToRight)
            .accessibilityElement().accessibilityLabel("שעון").accessibilityValue(round.clock(now).text).accessibilityIdentifier("dial")
            // A screen reader turns the hand by one mark, and an answer is given at the right time only.
            .accessibilityAdjustableAction { way in
                guard !s.solved, round.missing != .length else { return }
                round.hold(CGFloat(round.at + (way == .increment ? round.step : -round.step)))
                if round.at == round.goal { act(true) }
            }
    }

    /// The slices of time, in the shape that they have on the dial.
    private var tray: some View {
        let next = round.pieces.first { round.at + $0 <= round.end }, shape = RoundedRectangle(cornerRadius: 16)
        return HStack(spacing: 8) {
            ForEach(round.pieces, id: \.self) { piece in
                let lit = s.hint && piece == next
                Button { lay(piece) } label: {
                    VStack(spacing: 2) {
                        ZStack {
                            Circle().fill(Color(hex: "F1E9DA"))
                            Slice(from: -90, degrees: Double(piece) * 6).fill(TimeLength.color(piece))
                        }
                        .frame(width: 48, height: 48)
                        .environment(\.layoutDirection, .leftToRight)
                        Text("\(piece) דק׳").font(.custom("Assistant-ExtraLight", size: 17).weight(.bold)).foregroundStyle(Color.ink)
                            .lineLimit(1).minimumScaleFactor(0.7)
                    }
                    .frame(maxWidth: 110).frame(height: 88).background(.white, in: shape)
                    .overlay(shape.strokeBorder(Color(hex: lit ? "E79D13" : "DFD5BF"), lineWidth: lit ? 5 : 2))
                }
                .buttonStyle(AnswerStyle(preview: { s.reader.preview(TimeLength.reading(piece)) })).accessibilityIdentifier("slice-\(piece)")
            }
            if !round.laid.isEmpty {
                Button {
                    guard !s.solved else { return }
                    s.dismissHint()
                    act(round.lift(round.laid.count - 1))
                } label: {
                    VStack(spacing: 2) {
                        Text("↶").font(.system(size: 30, weight: .bold))
                        Text("חזרה").font(.custom("Assistant-ExtraLight", size: 17).weight(.bold)).lineLimit(1).minimumScaleFactor(0.7)
                    }
                    .foregroundStyle(Color(hex: "B53A24")).frame(maxWidth: 110).frame(height: 88).background(Color(hex: "FFE1D3"), in: shape)
                }
                .buttonStyle(AnswerStyle()).accessibilityIdentifier("slice-back")
            }
        }
        .frame(maxWidth: 460)
    }
}

/// A slice of a circle, clockwise from an angle in degrees.
private struct Slice: Shape {
    let from, degrees: Double

    func path(in rect: CGRect) -> Path {
        let center = CGPoint(x: rect.midX, y: rect.midY), radius = min(rect.width, rect.height) / 2
        if abs(degrees) >= 360 { return Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)) }
        var path = Path()
        path.move(to: center)
        path.addArc(center: center, radius: radius, startAngle: .degrees(from), endAngle: .degrees(from + degrees), clockwise: degrees < 0)
        path.closeSubpath()
        return path
    }
}

/// The clock with its slices of time. `place` moves smoothly, in minutes.
private struct Dial: View, Animatable {
    let round: Journey
    var place: CGFloat
    let solved, hint: Bool

    var animatableData: CGFloat {
        get { place }
        set { place = newValue }
    }

    var body: some View {
        Canvas { ctx, size in
            let r = min(size.width, size.height) / 2, center = CGPoint(x: size.width / 2, y: size.height / 2)
            func disc(_ radius: CGFloat) -> Path {
                Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
            }
            ctx.fill(disc(r * 0.978), with: .color(.ink))
            ctx.fill(disc(r * 0.963), with: .color(.tealGame))
            ctx.fill(disc(r * 0.9), with: .color(Color(hex: "FFD178")))
            ctx.fill(disc(r * 0.87), with: .color(Color(hex: "A96626")))
            ctx.fill(disc(r * 0.86), with: .color(Color(hex: "FFF9EB")))
            var walked: CGFloat = 0
            for (length, color) in runs {
                for part in parts(from: walked, length: length, r: r, center: center) { ctx.fill(part, with: .color(color.opacity(0.55))) }
                walked += length
            }
            if hint {
                for part in parts(from: 0, length: CGFloat(round.goal - round.anchor), r: r, center: center) {
                    ctx.stroke(part, with: .color(Color(hex: "E79D13")), lineWidth: r * 0.03)
                }
            }
            for i in 0..<60 {
                let major = i % 5 == 0, degrees = CGFloat(i * 6) - 90
                var tick = Path()
                tick.addLines([mathPolar(center, degrees, r * (major ? 0.76 : 0.8)), mathPolar(center, degrees, r * 0.835)])
                ctx.stroke(tick, with: .color(Color(hex: major ? "B53A24" : "957D60")),
                           style: StrokeStyle(lineWidth: r * (major ? 0.023 : 0.009), lineCap: .round))
                // TEEN has no numerals, as in the clock game.
                if major && (round.step > 5 || hint) {
                    ctx.draw(Text("\(i == 0 ? 12 : i / 5)").font(.system(size: r * (i % 15 == 0 ? 0.19 : 0.16), weight: .bold)).foregroundColor(.ink),
                             at: mathPolar(center, degrees, r * 0.64))
                }
            }
            for (degrees, length, width, color) in [(place / 2, 0.48, 0.085, Color.ink), (place * 6, 0.79, 0.05, Color(hex: "B53A24"))] as [(CGFloat, CGFloat, CGFloat, Color)] {
                var hand = Path()
                hand.addLines([mathPolar(center, degrees + 90, r * 0.12), mathPolar(center, degrees - 90, r * length)])
                ctx.stroke(hand, with: .color(.white), style: StrokeStyle(lineWidth: r * (width + 0.02), lineCap: .round))
                ctx.stroke(hand, with: .color(color), style: StrokeStyle(lineWidth: r * width, lineCap: .round))
            }
            ctx.fill(disc(r * 0.084), with: .color(.ink))
            ctx.fill(disc(r * 0.05), with: .color(Color(hex: "FFD178")))
        }
    }

    private var runs: [(CGFloat, Color)] {
        if round.missing == .length && !solved { return round.laid.map { (CGFloat($0), TimeLength.color($0)) } }
        if round.lengths.count > 1 && solved {
            return round.lengths.enumerated().map { (CGFloat($0.element), TimeLength.color($0.offset == 0 ? 30 : 15)) }
        }
        return [(place - CGFloat(round.anchor), TimeLength.color(30))]
    }

    /// The slices of a length that begins `from` minutes after the known time. Every full hour goes to a smaller ring.
    private func parts(from: CGFloat, length: CGFloat, r: CGFloat, center: CGPoint) -> [Path] {
        var at = from, rest = length, paths = [Path]()
        while abs(rest) > 0.01 {
            let ring = (abs(at) / 60).rounded(.down)
            let part = rest > 0 ? min(rest, 60 * (ring + 1) - at) : max(rest, -60 * (ring + 1) - at)
            let radius = r * max(0.74 - 0.2 * ring, 0.2)
            let box = CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)
            paths.append(Slice(from: Double((CGFloat(round.anchor) + at) * 6 - 90), degrees: Double(part * 6)).path(in: box))
            at += part
            rest -= part
        }
        return paths
    }
}
