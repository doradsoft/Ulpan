import SwiftUI

private let violet = Color(hex: "504487")
private let gold = Color(hex: "FFC341")
private func bit(_ on: Bool) -> String { on ? "1" : "0" }

struct LogicGatesGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds: [LogicExercise] = []
    @State private var bits = 0

    var body: some View {
        GeometryReader { proxy in
            if rounds.indices.contains(s.stage) {
                let puzzle = rounds[s.stage]
                let compact = proxy.size.height < 285
                let layout = compact ? AnyLayout(HStackLayout(spacing: 6)) : AnyLayout(VStackLayout(spacing: 6))
                VStack(spacing: 6) {
                    LogicBoard(s: s, puzzle: puzzle, bits: bits) { index in
                        guard !s.solved else { return }
                        s.dismissHint()
                        bits ^= 1 << index
                        if puzzle.solved(bits) { s.answer(true) }
                    }
                    .environment(\.layoutDirection, .leftToRight)
                    layout {
                        ForEach(puzzle.circuit.gates, id: \.self) { gate in
                            GateRule(gate: gate, reader: s.reader).frame(height: compact ? 42 : 50)
                        }
                    }
                }
            }
        }
        .frame(maxWidth: 940)
        .task(id: s.stage) {
            if rounds.isEmpty { rounds = LogicExercise.deal(s.level) }
            let puzzle = rounds[s.stage]
            bits = puzzle.start
            s.begin(total: rounds.count, question: puzzle.prompt, source: "לחצו על המתגים · נורה דולקת מסמנת 1", hint: true)
            if s.reader.soundOn { s.reader.prepare(puzzle.circuit.gates.compactMap { s.reader.reading($0.rule) }) }
        }
    }
}

private struct GateRule: View {
    let gate: LogicGate
    @ObservedObject var reader: BoardReader

    var body: some View {
        Button { reader.say(gate.rule) } label: {
            HStack(spacing: 8) {
                Text(gate.rawValue).font(.headline).foregroundStyle(.white)
                    .frame(width: 60, height: 32).background(violet, in: RoundedRectangle(cornerRadius: 10))
                Text(text).font(.headline).foregroundStyle(Color.ink)
                    .lineLimit(2).minimumScaleFactor(0.54).frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(.horizontal, 7).frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color(hex: "EDE9FF"), in: RoundedRectangle(cornerRadius: 13))
        }.buttonStyle(.plain)
    }

    private var text: AttributedString {
        let rule = gate.rule
        guard let reading = reader.reading(rule), let range = reader.highlight(for: reading) else {
            return AttributedString(rule)
        }
        var word = AttributedString(String(rule[range]))
        word.font = .title2.bold()
        word.foregroundColor = Color.tealGame
        var result = AttributedString(String(rule[..<range.lowerBound]))
        result.append(word)
        result.append(AttributedString(String(rule[range.upperBound...])))
        return result
    }
}

private struct LogicLayout {
    let inputs, gates, lamps: [CGPoint]
    let side, bulb, buttonWidth, buttonHeight, goalWidth, goalHeight: CGFloat

    init(_ size: CGSize, _ circuit: LogicCircuit) {
        let w = size.width, h = size.height
        let cascade = circuit.second != nil
        side = min(w * (cascade ? 0.18 : 0.31), h * 0.46, 148)
        bulb = min(side, w * (cascade ? 0.168 : 0.23))
        let ys: [CGFloat] = switch circuit.switches {
        case 3: [0.17, 0.50, 0.83]
        case 2: [0.27, 0.73]
        default: [0.48]
        }
        inputs = ys.map { CGPoint(x: w * (cascade ? 0.105 : 0.145), y: h * $0) }
        gates = cascade ? [CGPoint(x: w * 0.325, y: h * 0.335), CGPoint(x: w * 0.71, y: h * 0.60)]
            : [CGPoint(x: w * 0.50, y: h * 0.48)]
        lamps = gates.enumerated().map { i, p in
            let x: CGFloat = cascade ? (i == 0 ? 0.515 : 0.91) : 0.85
            return CGPoint(x: w * x, y: p.y)
        }
        buttonWidth = min(w * (cascade ? 0.175 : 0.22), 108)
        buttonHeight = min(h * 0.28, 62, buttonWidth * 0.9)
        goalWidth = min(w * 0.17, 88)
        goalHeight = min(24, h * 0.15)
    }
}

private struct LogicBoard: View {
    @ObservedObject var s: GameSession
    let puzzle: LogicExercise
    let bits: Int
    let change: (Int) -> Void

    var body: some View {
        GeometryReader { proxy in
            let l = LogicLayout(proxy.size, puzzle.circuit)
            let lit = puzzle.circuit.lamps(bits)
            let marked = s.hint ? puzzle.hint(bits) : nil
            ZStack(alignment: .topLeading) {
                wires(l, lit)
                ForEach(l.inputs.indices, id: \.self) { i in
                    input(i, layout: l, marked: marked == i)
                }
                ForEach(l.gates.indices, id: \.self) { i in
                    gate(i, layout: l)
                    lamp(i, layout: l, lit: lit[i])
                }
            }
        }
        .background(Color(hex: "F3F8FF"), in: RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(Color(hex: "C2D7ED"), lineWidth: 1))
    }

    private func input(_ i: Int, layout l: LogicLayout, marked: Bool) -> some View {
        let label = ["A", "B", "C"][i]
        let on = bits & (1 << i) != 0
        let pin = max(1, min(l.buttonHeight - 8, l.buttonWidth * 0.48))
        return Button { change(i) } label: {
            HStack(spacing: 0) {
                Text(label).foregroundStyle(.white).frame(maxWidth: .infinity)
                Text(bit(on)).foregroundStyle(Color.ink).frame(width: pin, height: pin)
                    .background(on ? gold : Color.white, in: Circle())
            }.font(.title3.bold()).lineLimit(1).minimumScaleFactor(0.55)
                .padding(4).frame(width: l.buttonWidth, height: l.buttonHeight)
                .background(on ? Color.tealGame : violet, in: Capsule())
                .overlay(Capsule().stroke(marked ? gold : Color.ink, lineWidth: marked ? 4 : 1))
        }
        .buttonStyle(.plain).disabled(s.solved)
        .accessibilityLabel("מתג \(label)").accessibilityValue(bit(on) + (marked ? ", רמז" : ""))
        .accessibilityIdentifier("logic-switch-\(i)")
        .position(l.inputs[i])
    }

    private func gate(_ i: Int, layout l: LogicLayout) -> some View {
        let gate = puzzle.circuit.gates[i]
        return Button { s.say(gate.rule) } label: {
            Art(gate.art).frame(width: l.side, height: l.side)
                .overlay(alignment: .bottom) {
                    Text(gate.rawValue).font(.headline).foregroundStyle(violet)
                        .lineLimit(1).minimumScaleFactor(0.5).offset(y: 16)
                }
        }
        .buttonStyle(.plain).accessibilityLabel("הסבר על השער \(gate.rawValue)")
        .accessibilityIdentifier("logic-gate-\(i)").position(l.gates[i])
    }

    private func lamp(_ i: Int, layout l: LogicLayout, lit: Bool) -> some View {
        let target = puzzle.target[i]
        return Art(lit ? "logic_on" : "logic_off")
            .frame(width: l.bulb, height: l.bulb)
            .overlay {
                Text(bit(lit)).font(.system(size: min(30, l.bulb * 0.35), weight: .bold))
                    .foregroundStyle(Color.ink).offset(y: -l.bulb * 0.06)
            }
            .overlay(alignment: .bottom) {
                Text("יעד \(bit(target))").font(.headline).foregroundStyle(.white)
                    .lineLimit(1).minimumScaleFactor(0.5).padding(.horizontal, 3)
                    .frame(width: l.goalWidth, height: l.goalHeight)
                    .background(target == lit ? Color.tealGame : violet, in: Capsule())
                    .offset(y: l.goalHeight + 1)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("פלט \(puzzle.circuit.gates[i].rawValue) · \(bit(lit)) · יעד \(bit(target))")
            .accessibilityIdentifier("logic-lamp-\(i)")
            .position(l.lamps[i])
    }

    private func wires(_ l: LogicLayout, _ lit: [Bool]) -> some View {
        Canvas { context, size in
            var dots = Path()
            for x in stride(from: 20.0, to: size.width - 9, by: 20) {
                for y in stride(from: 20.0, to: size.height - 9, by: 20) {
                    dots.addEllipse(in: CGRect(x: x - 1, y: y - 1, width: 2, height: 2))
                }
            }
            context.fill(dots, with: .color(Color(hex: "D2E1F2")))
            func wire(_ from: CGPoint, _ to: CGPoint, _ on: Bool) {
                let bend = (from.x + to.x) / 2
                var path = Path()
                path.move(to: from)
                path.addLine(to: CGPoint(x: bend, y: from.y))
                path.addLine(to: CGPoint(x: bend, y: to.y))
                path.addLine(to: to)
                context.stroke(path, with: .color(Color(hex: on ? "E78A0A" : "7688A1")),
                               style: StrokeStyle(lineWidth: on ? 5 : 3, lineJoin: .round))
            }
            func pin(_ i: Int, _ top: Bool) -> CGPoint {
                let gate = l.gates[i]
                return CGPoint(x: gate.x, y: gate.y + l.side * (top ? -0.17 : 0.17))
            }
            wire(l.inputs[0], l.inputs.count == 1 ? l.gates[0] : pin(0, true), bits & 1 != 0)
            if l.inputs.count > 1 { wire(l.inputs[1], pin(0, false), bits & 2 != 0) }
            if l.inputs.count == 3 {
                wire(l.lamps[0], pin(1, true), lit[0])
                wire(l.inputs[2], pin(1, false), bits & 4 != 0)
            }
            for i in l.gates.indices { wire(l.gates[i], l.lamps[i], lit[i]) }
        }
    }
}
