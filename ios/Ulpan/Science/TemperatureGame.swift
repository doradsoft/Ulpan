import SwiftUI

struct TemperatureGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds: [ThermalScale] = []

    var body: some View {
        VStack(spacing: 0) {
            if rounds.indices.contains(s.stage) {
                ThermalBoard(s: s, scale: rounds[s.stage]).id(s.stage)
            }
        }
        .frame(maxWidth: 580, maxHeight: .infinity)
        .environment(\.layoutDirection, .leftToRight)
        .task(id: s.stage) {
            if rounds.isEmpty {
                rounds = DealHistory.dealRounds(key: "TEMP:\(s.level.rawValue)", signature: \.chemical.symbol) {
                    Matter.shared.temperatureDeal(s.level)
                }
            }
            s.begin(total: rounds.count, question: "כוונו את נקודות ההתכה והרתיחה",
                    source: "מעלות צלזיוס בקירוב · לחץ של אטמוספרה אחת",
                    hint: true, narration: [rounds[s.stage].chemical.reading])
        }
    }
}

private struct ThermalBoard: View {
    @ObservedObject var s: GameSession
    let scale: ThermalScale
    @State private var melt: Int?
    @State private var boil: Int?
    @GestureState private var movement: DragGesture.Value?

    func stored(_ upper: Bool) -> Int? { upper ? boil : melt }
    func current(_ upper: Bool) -> Int { stored(upper) ?? scale.start(upper) }
    func locked(_ upper: Bool) -> Bool { stored(upper) == scale.target(upper) }
    func dividerName(_ upper: Bool) -> String { upper ? "רתיחה" : "התכה" }

    var body: some View {
        GeometryReader { bounds in
            let compact = bounds.size.height < 290 && bounds.size.width >= 430
            let layout = compact ? AnyLayout(HStackLayout(spacing: 8)) : AnyLayout(VStackLayout(spacing: 0))
            layout {
                specimen(compact: compact)
                VStack(spacing: 0) {
                    GeometryReader { proxy in
                        rail(proxy.size)
                    }
                    .accessibilityIdentifier("temperature-rail")
                    HStack(spacing: 0) {
                        controls(false)
                        Spacer(minLength: 6)
                        controls(true)
                    }
                }
            }
        }
    }

    private func specimen(compact: Bool) -> some View {
        let chemical = scale.chemical
        let sample = chemical.sample
        let layout = compact ? AnyLayout(VStackLayout(spacing: 3)) : AnyLayout(HStackLayout(spacing: 12))
        return Button { s.reader.read(chemical.reading) } label: {
            layout {
                SamplePortrait(sample: sample).frame(width: 62, height: 62)
                VStack(spacing: 1) {
                    HStack(spacing: 7) {
                        Text(verbatim: chemical.symbol)
                        Text(chemical.reading.text)
                    }.font(.perek(.headline))
                    Text("דוגמה ב־\(Matter.Sample.conditions)").font(.perek(.caption, .bold))
                }
                .lineLimit(1).minimumScaleFactor(0.65)
            }
            .foregroundStyle(Color.ink).padding(.horizontal, 10).padding(.vertical, 4)
            .frame(width: compact ? 145 : nil)
            .background(Color(hex: "FFE7B1"), in: RoundedRectangle(cornerRadius: 18))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(sample.label(chemical.reading.text, symbol: chemical.symbol))
        .accessibilityIdentifier("temperature-sample")
    }

    private func change(_ upper: Bool, _ value: Int, drag: Bool) {
        guard !s.solved, !locked(upper) else { return }
        s.dismissHint()
        let next = scale.move(upper, to: value, other: current(!upper), snap: drag)
        if upper { boil = next } else { melt = next }
        if next == scale.target(upper) {
            if locked(!upper) { s.answer(true) }
        } else if drag {
            s.answer(false)
        }
    }

    private func controls(_ upper: Bool) -> some View {
        HStack(spacing: 0) {
            ForEach([-1, 1], id: \.self) { step in
                Button { change(upper, current(upper) + step, drag: false) } label: {
                    Image(systemName: step == 1 ? "plus" : "minus")
                        .font(.perek(.title3, .bold)).frame(maxWidth: .infinity, minHeight: 44)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel((step == 1 ? "העלאת" : "הורדת") + " נקודת ה" + dividerName(upper) + " במעלה אחת")
                .accessibilityValue(handleValue(upper, stored(upper)))
                .disabled(s.solved || locked(upper))
            }
        }.frame(maxWidth: 112)
    }

    private func rail(_ size: CGSize) -> some View {
        let third = size.width / 3
        let grip: CGFloat = size.height < 230 ? 50 : 68
        let track = max(1, size.height - grip)
        func y(_ point: CGPoint) -> CGFloat { (point.y - grip / 2) / track }
        func side(_ point: CGPoint) -> Bool {
            if point.x < third { return false }
            if point.x > 2 * third { return true }
            let mid = (scale.position(current(true)) + scale.position(current(false))) / 2
            return y(point) <= mid
        }
        func shown(_ upper: Bool) -> Int? {
            guard let movement, side(movement.startLocation) == upper, !locked(upper) else { return stored(upper) }
            return scale.move(upper, to: scale.value(at: y(movement.location)), other: current(!upper), snap: false)
        }
        let top = scale.position(shown(true) ?? scale.start(true))
        let bottom = scale.position(shown(false) ?? scale.start(false))
        return ZStack {
            PhaseColumn(top: top, bottom: bottom)
                .frame(width: third, height: track).position(x: size.width / 2, y: size.height / 2)
            handle(false, shown(false), width: third, height: grip)
                .position(x: third, y: grip / 2 + track * bottom)
            handle(true, shown(true), width: third, height: grip)
                .position(x: 2 * third, y: grip / 2 + track * top)
        }
        .frame(width: size.width, height: size.height)
        .contentShape(Rectangle())
        .gesture(DragGesture(minimumDistance: 1)
            .updating($movement) { value, state, _ in state = value }
            .onChanged { _ in if s.hint { s.dismissHint() } }
            .onEnded { value in
                change(side(value.startLocation), scale.value(at: y(value.location)), drag: true)
            })
    }

    private func handleValue(_ upper: Bool, _ value: Int?) -> String {
        let target = scale.target(upper)
        if locked(upper) { return "\(target)°C, ננעל" }
        if s.hint { return "יעד \(target)°C" }
        guard let value else { return "גררו למעלה או למטה" }
        let direction = NumericGuidance(value, target: target)
        return "\(value)°C" + (direction.map { ", " + $0.accessibility } ?? "")
    }

    private func handle(_ upper: Bool, _ value: Int?, width: CGFloat, height: CGFloat) -> some View {
        let correct = locked(upper)
        let target = scale.target(upper)
        let direction = NumericGuidance(value, target: target)
        let color: Color = value == target ? .tealGame : value == nil ? .ink : Color(hex: "B43B26")
        let number = value.map { "\($0)°C" } ?? "↕"
        let label = correct ? "✓ \(target)°C" : s.hint ? "☞ \(target)°C" : number
        return ZStack(alignment: upper ? .trailing : .leading) {
            Rectangle().fill(color).frame(width: 2 * width, height: 4)
            VStack(spacing: 1) {
                Text(dividerName(upper))
                Text(label).monospacedDigit()
                if let direction, !s.hint {
                    Text(direction.display).font(.perek(fixed: height < 60 ? 12 : 15, .heavy))
                }
            }
            .font(height < 60 ? .perek(.caption, .bold) : .perek(.headline))
            .lineLimit(1).minimumScaleFactor(0.65).foregroundStyle(.white)
            .padding(2).frame(width: width, height: height)
            .background(color, in: RoundedRectangle(cornerRadius: 15))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(dividerName(upper))
            .accessibilityValue(handleValue(upper, value))
            .accessibilityAdjustableAction { direction in
                switch direction {
                case .increment: change(upper, current(upper) + 1, drag: false)
                case .decrement: change(upper, current(upper) - 1, drag: false)
                @unknown default: break
                }
            }
        }
    }
}

private struct PhaseColumn: View {
    let top, bottom: CGFloat

    var body: some View {
        GeometryReader { proxy in
            let h = proxy.size.height
            VStack(spacing: 0) {
                phase("גז", color: "FFDFBA", rows: 3).frame(height: h * top)
                phase("נוזל", color: "B9E8FB", rows: 6).frame(height: h * (bottom - top))
                phase("מוצק", color: "C7EBD6", rows: 7).frame(height: h * (1 - bottom))
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 17))
        .overlay(RoundedRectangle(cornerRadius: 17).stroke(Color.ink, lineWidth: 2))
    }

    private func phase(_ name: String, color: String, rows: Int) -> some View {
        ZStack {
            Color(hex: color)
            Canvas { context, size in
                let step = size.height / CGFloat(rows)
                let radius = min(step / 3, size.width / 28)
                for row in 0..<rows {
                    let shift: CGFloat = rows == 7 || row.isMultiple(of: 2) ? 0 : rows == 6 ? 0.038 : 0.078
                    let x = (0.09 + shift) * size.width
                    let y = (CGFloat(row) + 0.5) * step
                    for point in [x, size.width - x] {
                        let box = CGRect(x: point - radius, y: y - radius, width: radius * 2, height: radius * 2)
                        context.fill(Path(ellipseIn: box), with: .color(Color.ink.opacity(0.52)))
                    }
                }
            }
            Text(name).font(.perek(.headline)).minimumScaleFactor(0.45).lineLimit(1)
        }
    }
}
