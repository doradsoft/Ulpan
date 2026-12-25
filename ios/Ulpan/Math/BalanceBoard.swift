import SwiftUI

/// Two heaps of money on a balance that is still locked. The player says which is worth more, and the balance is let go. Keep in sync with Compose.
struct Balance {
    static let question = "איפה יש יותר כסף?"

    let heaps: [[Int]]
    var sums: [Int] { heaps.map { $0.reduce(0, +) } }
    var target: Int { sums[0] > sums[1] ? 0 : 1 }

    /// One heap has few large pieces and the other has many small ones, and either of them may be worth more.
    static func deal() -> Balance {
        while true {
            let few = (0..<Int.random(in: 1...2)).map { _ in [1000, 2000, 5000].randomElement()! }
            let many = (0..<Int.random(in: 4...6)).map { _ in [50, 100, 200, 500, 1000].randomElement()! }
            guard (100...1500).contains(abs(few.reduce(0, +) - many.reduce(0, +))) else { continue }
            return Balance(heaps: [few, many].map { $0.sorted(by: >) }.shuffled())
        }
    }
}

struct BalanceBoard: View {
    @ObservedObject var s: GameSession
    let round: Balance
    let total: Int
    /// 1 when the right pan is down.
    @State private var tilt: CGFloat = 0

    private var way: CGFloat { round.target == 1 ? 1 : -1 }

    var body: some View {
        GeometryReader { area in
            let w = area.size.width, h = area.size.height, swing = h * 0.13, pan = w * 0.45
            ZStack {
                Color.clear.modifier(BalanceDrawing(tilt: tilt, swing: swing, pan: pan))
                ForEach(0..<2, id: \.self) { side in
                    heap(side, pan: pan, unit: min(pan / 3.5, h * 0.1, 76))
                        .frame(width: pan, height: h * 0.72, alignment: .bottom)
                        .position(x: w * (side == 0 ? 0.25 : 0.75), y: h * 0.36)
                        .offset(y: swing * tilt * (side == 0 ? -1 : 1))
                }
            }
        }
        .background(Color(hex: "DFF1EA")).clipShape(RoundedRectangle(cornerRadius: 24))
        .environment(\.layoutDirection, .leftToRight)
        .padding(.vertical, 4)
        .accessibilityElement(children: .contain).accessibilityIdentifier("balance")
        .onAppear {
            s.begin(total: total, question: Balance.question, source: "הרבה מטבעות הם לא תמיד הרבה כסף", hint: true)
            if s.solved { tilt = way }
            s.onNumber = { if round.heaps.indices.contains($0) { choose($0) } }
        }
    }

    private func choose(_ side: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let right = side == round.target
        if right {
            withAnimation(.interpolatingSpring(stiffness: 60, damping: 5)) { tilt = way }
        } else {
            withAnimation(.easeOut(duration: 0.25)) { tilt = way * 0.3 }
            withAnimation(.interpolatingSpring(stiffness: 120, damping: 7).delay(0.25)) { tilt = 0 }
        }
        s.answer(right, completionName: Money.text(round.sums[round.target]), missName: Money.text(round.sums[1 - round.target]))
    }

    private func heap(_ side: Int, pan: CGFloat, unit: CGFloat) -> some View {
        let pieces = round.heaps[side], lit = s.hint && side == round.target, shape = RoundedRectangle(cornerRadius: 16)
        let rows = stride(from: 0, to: pieces.count, by: 3).map { Array(pieces[$0..<min($0 + 3, pieces.count)]) }
        return Button { choose(side) } label: {
            VStack(spacing: 6) {
                if s.solved {
                    Text(Money.text(round.sums[side])).font(.custom("Assistant-ExtraLight", size: 26).weight(.heavy)).foregroundStyle(Color.ink)
                        .lineLimit(1).fixedSize().padding(.horizontal, 12).padding(.vertical, 3).background(.white, in: RoundedRectangle(cornerRadius: 12))
                }
                VStack(spacing: 5) {
                    ForEach(rows.indices, id: \.self) { row in
                        HStack(alignment: .bottom, spacing: 5) {
                            ForEach(rows[row].indices, id: \.self) { MoneyPiece(value: rows[row][$0], unit: unit) }
                        }
                    }
                }
                .padding(6).overlay(shape.strokeBorder(lit ? Color(hex: "E79D13") : Color.clear, lineWidth: 5))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom).contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(preview: {})).disabled(s.solved)
        .accessibilityLabel(pieces.map { Money.text($0) }.joined(separator: ", ")).accessibilityIdentifier("pan-\(side)")
    }
}

/// The beam with its two pans.
private struct BalanceDrawing: ViewModifier, Animatable {
    var tilt: CGFloat
    let swing, pan: CGFloat
    var animatableData: CGFloat {
        get { tilt }
        set { tilt = newValue }
    }

    func body(content: Content) -> some View {
        content.overlay {
            Canvas { ctx, size in
                let w = size.width, h = size.height, dip = swing * tilt, top = h * 0.16, wood = Color(hex: "8A5B36"), gold = Color(hex: "E7B84E")
                func line(_ from: CGPoint, _ to: CGPoint, _ color: Color, _ width: CGFloat) {
                    var path = Path()
                    path.move(to: from)
                    path.addLine(to: to)
                    ctx.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
                }
                ctx.fill(Path(CGRect(x: 0, y: h * 0.93, width: w, height: h * 0.07)), with: .color(Color(hex: "D8A873")))
                line(CGPoint(x: w / 2, y: top), CGPoint(x: w / 2, y: h * 0.92), wood, 14)
                ctx.fill(Path(roundedRect: CGRect(x: w / 2 - 60, y: h * 0.9, width: 120, height: h * 0.05), cornerRadius: 10), with: .color(wood))
                let ends = [CGPoint(x: w * 0.25, y: top - dip), CGPoint(x: w * 0.75, y: top + dip)]
                line(ends[0], ends[1], Color(hex: "C98F3C"), 12)
                ctx.fill(Path(ellipseIn: CGRect(x: w / 2 - 13, y: top - 13, width: 26, height: 26)), with: .color(gold))
                for side in 0..<2 {
                    let end = ends[side], y = h * 0.72 + (side == 0 ? -dip : dip)
                    for edge in [CGFloat(-1), 1] { line(end, CGPoint(x: end.x + edge * pan * 0.48, y: y), Color(hex: "9A7B4F"), 3) }
                    ctx.fill(Path(roundedRect: CGRect(x: end.x - pan / 2, y: y, width: pan, height: 14), cornerRadius: 7), with: .color(gold))
                }
            }
        }
    }
}
