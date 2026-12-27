import SwiftUI

struct PaintGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds: [PaintExercise] = []

    var body: some View {
        VStack(spacing: 14) {
            if rounds.indices.contains(s.stage) {
                let mix = rounds[s.stage]
                equation(mix)
                HStack(spacing: 7) {
                    ForEach(mix.options.indices, id: \.self) { index in
                        let color = mix.options[index]
                        let lit = (s.solved || s.hint) && color == mix.target
                        Button { s.answer(color == mix.target) } label: {
                            PaintSwatch(pigment: color, reader: s.reader).padding(6)
                                .background(lit ? Color(hex: "C1EFDA") : .white, in: RoundedRectangle(cornerRadius: 18))
                                .overlay(RoundedRectangle(cornerRadius: 18)
                                    .stroke(lit ? Color.tealGame : Color(hex: "D7BD99"), lineWidth: lit ? 3 : 1))
                        }
                        .buttonStyle(AnswerStyle { s.reader.preview(color.reading) }).disabled(s.solved)
                        .accessibilityIdentifier("mix-choice-\(index)")
                    }
                }
            }
        }
        .frame(maxWidth: 760, maxHeight: .infinity).padding(.vertical, 6)
        .task(id: s.stage) {
            if rounds.isEmpty {
                rounds = DealHistory.dealRounds(key: "PAINT:\(s.level.rawValue)",
                                                signature: { $0.colors.map(\.hex).sorted().joined(separator: ",") },
                                                detail: { $0.target.hex }) {
                    Matter.shared.paintDeal(s.level)
                }
            }
            let mix = rounds[s.stage]
            s.begin(total: rounds.count, question: mix.prompt,
                    source: "מערבבים צבעי ציור · הגוון תלוי בסוג הצבעים ובכמויות",
                    hint: true, narration: mix.colors.filter { $0 != mix.target }.map(\.reading))
            s.onNumber = { [weak s] index in
                guard mix.options.indices.contains(index) else { return }
                s?.answer(mix.options[index] == mix.target)
            }
        }
    }

    private func equation(_ mix: PaintExercise) -> some View {
        HStack(spacing: 4) {
            ForEach(mix.colors.indices, id: \.self) { i in
                if i > 0 {
                    Text(i == 1 ? "+" : "=").font(.perek(.title, .bold)).fixedSize()
                }
                if i == mix.hole && !s.solved && !s.hint {
                    Text("?").font(.perek(.largeTitle, .bold)).foregroundStyle(Color.tealGame)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(Color.paper, in: RoundedRectangle(cornerRadius: 23))
                } else {
                    Button { s.reader.read(mix.colors[i].reading) } label: {
                        PaintSwatch(pigment: mix.colors[i], reader: s.reader)
                    }.buttonStyle(.plain)
                }
            }
        }
        .environment(\.layoutDirection, .leftToRight)
        .padding(7).background(Color.white, in: RoundedRectangle(cornerRadius: 26))
        .overlay(RoundedRectangle(cornerRadius: 26).stroke(Color(hex: "E6CEAC"), lineWidth: 2))
    }
}

private struct PaintSwatch: View {
    let pigment: Matter.Pigment
    @ObservedObject var reader: BoardReader

    var body: some View {
        let name = pigment.reading
        let ink = Color(hex: pigment.hex)
        VStack(spacing: 4) {
            GeometryReader { proxy in
                let w = min(proxy.size.width, proxy.size.height) * 0.85
                ZStack {
                    Circle().fill(ink)
                    Circle().fill(RadialGradient(colors: [.white.opacity(0.38), .clear, .black.opacity(0.12)],
                                               center: UnitPoint(x: 0.35, y: 0.3), startRadius: 0, endRadius: w * 0.75))
                    Circle().stroke(Color.ink.opacity(0.48), lineWidth: 1.5)
                    Circle().fill(Color.white.opacity(0.73)).frame(width: w * 0.14)
                        .offset(x: -w * 0.16, y: -w * 0.225)
                    Circle().fill(Color.white.opacity(0.65)).frame(width: w * 0.06)
                        .offset(x: -w * 0.29, y: -w * 0.11)
                    Circle().fill(ink).overlay(Circle().stroke(Color.ink.opacity(0.48)))
                        .frame(width: w * 0.12).offset(x: w * 0.455, y: -w * 0.42)
                }.frame(width: w, height: w)
                    .position(x: proxy.size.width / 2, y: proxy.size.height / 2)
            }
            SpokenText(text: name.text, active: reader.emphasis(for: name), emphasis: .perek(.title2, .bold))
                .font(.perek(.headline)).lineLimit(1).minimumScaleFactor(0.5)
        }
        .padding(4).frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityLabel(name.text)
    }

}
