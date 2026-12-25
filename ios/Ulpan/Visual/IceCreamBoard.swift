import SwiftUI

/// Two thermometers without numbers. The ice cream goes to the colder place, and in the warmer one it melts. Keep in sync with Compose.
struct IceCream {
    static let question = "איפה קר יותר?", name = "גלידה", melted = "הגלידה נמסה"

    let degrees: [Int]
    var target: Int { degrees[0] < degrees[1] ? 0 : 1 }

    /// The degrees come from anywhere on the scale, so the colder place may be warm as well.
    static func deal() -> IceCream {
        let cold = Int.random(in: -10...16)
        return IceCream(degrees: [cold, cold + Int.random(in: 9...20)].shuffled())
    }
}

struct IceCreamBoard: View {
    @ObservedObject var s: GameSession
    let round: IceCream
    let total: Int
    @State private var began = Date()
    @State private var missed: Int?
    @State private var over: Int?
    /// From 0, a whole ice cream, to 1.
    @State private var melt: CGFloat = 1
    @State private var frames = [Int: CGRect]()

    var body: some View {
        VStack(spacing: 10) {
            HStack(spacing: 10) { ForEach(0..<2, id: \.self) { yard($0) } }
            if !s.solved {
                PrayerHand(s: s, cards: [0], height: 116, space: "icecream", name: { _ in IceCream.name }, shown: { _ in true }, lit: { _ in false }, shake: { _ in 0 },
                           hover: { point in over = point.flatMap(under) }, drop: { _, point in if let place = under(point) { give(place) } },
                           tap: { _ in s.reader.preview(IceCream.name) }) { _ in picture.padding(8) }
                    .zIndex(1)
            }
        }
        .coordinateSpace(name: "icecream")
        .onAppear {
            began = Date()
            s.begin(total: total, question: IceCream.question, source: "שימו את הגלידה במקום שבו היא לא תימס", hint: true)
            s.onNumber = { if round.degrees.indices.contains($0) { give($0) } }
        }
    }

    @ViewBuilder private var picture: some View {
        if let image = Art.load("object_icecream") { Image(uiImage: image).resizable().scaledToFit() }
    }

    private func under(_ point: CGPoint) -> Int? { frames.first { $0.value.contains(point) }?.key }

    private func give(_ place: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let right = place == round.target
        if !right {
            missed = place
            melt = 0
            withAnimation(.linear(duration: 1.5)) { melt = 1 }
        }
        s.answer(right, completionName: nil, missName: IceCream.melted)
    }

    private func yard(_ place: Int) -> some View {
        let degree = round.degrees[place], lit = !s.solved && (over == place || s.hint && place == round.target), shape = RoundedRectangle(cornerRadius: 24)
        return Button { give(place) } label: {
            GeometryReader { area in
                let side = min(area.size.width * 0.6, area.size.height * 0.26)
                ZStack {
                    TimelineView(.animation(minimumInterval: 1 / 30, paused: !s.solved)) { time in
                        Canvas { ctx, size in
                            // Only the thermometers tell the weather until the ice cream has its place.
                            if s.solved {
                                Outdoors.draw(size, warm: min(1, max(0, CGFloat(degree + 10) / 48)), grey: 0, snow: min(1, max(0, CGFloat(3 - degree) / 4)),
                                              CGFloat(time.date.timeIntervalSince(began)), in: &ctx)
                            } else {
                                ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(hex: "DDEBF3")))
                            }
                            gauge(size, degree, in: &ctx)
                        }
                    }
                    if s.solved && place == round.target || missed == place && melt < 1 {
                        picture.frame(width: side, height: side).modifier(Melting(part: s.solved ? 0 : melt))
                            .position(x: area.size.width / 2, y: area.size.height * 0.97 - side / 2)
                    }
                }
            }
            .clipShape(shape).overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color.clear, lineWidth: 6))
        }
        .buttonStyle(AnswerStyle(preview: { s.reader.preview("מדחום") })).modifier(Placed(space: "icecream") { frames[place] = $0 })
        .accessibilityLabel("מדחום").accessibilityValue(Celsius.degrees(degree).text).accessibilityIdentifier("yard-\(place)")
    }

    /// A thermometer with colors and without numbers.
    private func gauge(_ size: CGSize, _ degree: Int, in ctx: inout GraphicsContext) {
        let middle = size.width / 2, tube: CGFloat = 28, low = size.height * 0.6, top = size.height * 0.09
        func y(_ at: Int) -> CGFloat { top + (low - tube * 1.3 - top) * CGFloat(40 - at) / 55 }
        ctx.fill(Path(roundedRect: CGRect(x: middle - tube * 1.9, y: size.height * 0.03, width: tube * 3.8, height: low + tube * 1.4 - size.height * 0.03), cornerRadius: tube),
                 with: .color(.white))
        for (from, to, color) in [(-15, 15, "7FB6EA"), (15, 28, "8CCB74"), (28, 40, "F0806C")] {
            ctx.fill(Path(roundedRect: CGRect(x: middle + tube * 0.8, y: y(to), width: tube * 0.7, height: max(0, y(from) - y(to) - 3)), cornerRadius: 5), with: .color(Color(hex: color)))
        }
        func line(_ from: CGFloat, _ color: Color, _ width: CGFloat, _ cap: CGLineCap) {
            var path = Path()
            path.move(to: CGPoint(x: middle, y: from))
            path.addLine(to: CGPoint(x: middle, y: low))
            ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: cap))
        }
        func bulb(_ r: CGFloat, _ color: Color) {
            ctx.fill(Path(ellipseIn: CGRect(x: middle - r, y: low - r, width: r * 2, height: r * 2)), with: .color(color))
        }
        for (color, wide) in [("B9C6D3", tube + 6), ("F2F7FB", tube)] {
            line(top, Color(hex: color), wide, .round)
            bulb(wide * 0.95, Color(hex: color))
        }
        let liquid = Outdoors.color(Outdoors.mix(Outdoors.paint(0x2F78C8), Outdoors.paint(0xD9342B), CGFloat(degree + 2) / 26))
        bulb(tube * 0.85, liquid)
        line(y(degree), liquid, tube * 0.6, .butt)
    }
}

/// The ice cream sinks into a puddle.
private struct Melting: ViewModifier, Animatable {
    var part: CGFloat
    var animatableData: CGFloat {
        get { part }
        set { part = newValue }
    }

    func body(content: Content) -> some View {
        content.scaleEffect(x: 1 + part * 0.25, y: 1 - part * 0.9, anchor: .bottom).opacity(1 - part * part)
            .background(alignment: .bottom) {
                GeometryReader { area in
                    Ellipse().fill(Color(hex: "F6C5CF")).frame(width: area.size.width * part, height: area.size.height * 0.12)
                        .position(x: area.size.width / 2, y: area.size.height * 0.94)
                }
            }
    }
}
