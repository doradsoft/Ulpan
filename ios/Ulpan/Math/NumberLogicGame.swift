import SwiftUI

struct NumberLogicGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [NumberLogicPuzzle]()

    var body: some View {
        VStack {
            if puzzles.indices.contains(s.stage) {
                NumberLogicBoard(s: s, puzzle: puzzles[s.stage]).id(s.stage)
            }
        }
        .frame(maxWidth: 720, maxHeight: .infinity)
        .task {
            if puzzles.isEmpty {
                puzzles = DealHistory.dealFresh(key: "NUMLOGIC:\(s.id):\(s.level.rawValue)",
                                                signature: { "\($0[0].diagram?.figure.hashValue ?? 0):\($0[0].lines.joined(separator: "|"))" }) {
                    NumberLogicPuzzle.deal(s.id, s.level)
                }
            }
        }
    }
}

private let mintFill = Color(hex: "CCF1DF")
private let sandFill = Color(hex: "FFEDC1")
private let skyFill = Color(hex: "D8EAFB")

private struct NumberLogicBoard: View {
    @ObservedObject var s: GameSession
    let puzzle: NumberLogicPuzzle
    @State private var miss: Int?
    @State private var attempt = 0

    var body: some View {
        VStack(spacing: 6) {
            VStack(spacing: 3) {
                if let diagram = puzzle.diagram {
                    NumberFigureBoard(diagram: diagram, solved: s.solved)
                }
                ForEach(puzzle.lines.indices, id: \.self) { i in
                    let line = puzzle.lines[i]
                    let fill = i < puzzle.lines.count - 1 ? Color.white : s.solved ? mintFill : sandFill
                    Group {
                        if let amounts = puzzle.quantities {
                            let shared = min(amounts.left, amounts.right)
                            HStack(spacing: 0) {
                                quantity(amounts.left, shared: shared, index: 0)
                                expression(s.solved ? puzzle.answer : "?").frame(width: 54)
                                quantity(amounts.right, shared: shared, index: 1)
                            }.environment(\.layoutDirection, .leftToRight)
                        } else {
                            expression(s.solved ? puzzle.completed(line) : line)
                        }
                    }
                    .padding(3)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(fill, in: RoundedRectangle(cornerRadius: 14))
                }
            }
            .padding(6).frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 18))
            ZStack {
                if s.hint || s.solved {
                    if puzzle.lines.count > 1 { expression(puzzle.clue, 22) }
                    else {
                        Text(puzzle.clue).font(.headline).lineLimit(2).minimumScaleFactor(0.6)
                            .multilineTextAlignment(.center).foregroundStyle(Color.tealGame)
                    }
                }
            }.frame(height: 36)
            HStack(spacing: 7) {
                ForEach(puzzle.choices.indices, id: \.self) { index in
                    choice(index)
                }
            }.frame(height: 74)
        }
        .onAppear {
            s.begin(total: 5, question: puzzle.prompt.rawValue, source: puzzle.tip, hint: true)
            s.onNumber = { choose($0) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func choose(_ index: Int) {
        guard !s.solved, let correct = puzzle.matches(index) else { return }
        miss = correct ? nil : index
        attempt += 1
        s.answer(correct)
    }

    private func expression(_ text: String, _ limit: CGFloat = 44) -> some View {
        Text(verbatim: "\u{202D}\(text)\u{202C}")
            .font(.system(size: limit, weight: .bold, design: .rounded))
            .minimumScaleFactor(0.22).lineLimit(1).foregroundStyle(Color.ink)
            .environment(\.layoutDirection, .leftToRight)
    }

    // Same grid on both sides so the hint can mark only unpaired dots.
    private func quantity(_ count: Int, shared: Int, index: Int) -> some View {
        let emphasize = s.hint || s.solved
        return Button {
            if let name = Reading.lookup(mathNumber(count)) { s.reader.read(name) }
        } label: {
            VStack(spacing: 0) {
                Canvas { context, size in
                    let step = min(size.width, size.height) / 3
                    for i in 0..<count {
                        let x = size.width / 2 + CGFloat(i % 3 - 1) * step
                        let y = size.height / 2 + CGFloat(i / 3 - 1) * step
                        let radius = step * 0.39
                        let dot = CGRect(x: x - radius, y: y - radius, width: 2 * radius, height: 2 * radius)
                        let ink = emphasize && i >= shared ? Color(hex: "BE501E") : Color.tealGame
                        context.fill(Path(ellipseIn: dot), with: .color(ink))
                    }
                }.aspectRatio(1, contentMode: .fit)
                expression(String(count), 35)
            }
            .padding(5).frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(.white, in: RoundedRectangle(cornerRadius: 12)).padding(6)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(mathNumber(count))
        .accessibilityIdentifier("comparison-side-\(index)")
    }

    private func choice(_ index: Int) -> some View {
        let value = puzzle.choices[index]
        let correct = s.solved && value == puzzle.answer
        let wrong = miss == index
        let fill = correct ? mintFill : wrong ? Color(hex: "FFD7CD") : .white
        let edge = wrong ? Color(hex: "B52F1E") : Color.tealGame
        let shape = RoundedRectangle(cornerRadius: 18)
        return Button { choose(index) } label: {
            ZStack {
                shape.fill(edge).offset(y: 3)
                shape.fill(fill)
                shape.stroke(edge)
                expression(value, 34).padding(.top, 12).padding(.horizontal, 4)
            }
            .overlay(alignment: .topLeading) {
                Text(correct ? "✓" : wrong ? "×" : String(index + 1))
                    .font(.caption.bold()).foregroundStyle(Color.ink)
                    .frame(width: 19, height: 19)
                    .background(Color.paper, in: Circle()).padding(3)
            }
        }
        .buttonStyle(AnswerStyle { s.reader.preview(value) }).disabled(s.solved)
        .accessibilityLabel(value)
        .accessibilityIdentifier("number-logic-choice-\(index)")
    }
}

private struct NumberFigureBoard: View {
    let diagram: NumberDiagram
    let solved: Bool

    private func value(_ r: Int, _ c: Int) -> String {
        !solved && r == diagram.missingRow && c == diagram.missing ? "?" : String(diagram.rows[r][c])
    }

    var body: some View {
        Canvas { context, size in
            let factor = min(size.width / 360, size.height / 200)
            context.translateBy(x: size.width / 2 - factor * 180, y: size.height / 2 - factor * 100)
            context.scaleBy(x: factor, y: factor)
            for r in diagram.rows.indices { draw(r, context) }
        }
        .environment(\.layoutDirection, .leftToRight)
        .accessibilityLabel(diagram.rows.indices.map { r in
            diagram.rows[r].indices.map { value(r, $0) }.joined(separator: ", ")
        }.joined(separator: ". "))
    }

    private func draw(_ r: Int, _ context: GraphicsContext) {
        let color = [mintFill, skyFill, sandFill][r % 3]
        let i = CGFloat(r)
        func label(_ c: Int, _ x: CGFloat, _ y: CGFloat) {
            let target = r == diagram.missingRow && c == diagram.missing
            if target {
                let circle = Path(ellipseIn: CGRect(x: x - 15, y: y - 15, width: 30, height: 30))
                context.fill(circle, with: .color(solved ? mintFill : Color(hex: "FFC44D")))
            }
            let label = Text(value(r, c)).font(.system(size: 21, weight: .bold, design: .rounded))
                .foregroundColor(target && solved ? Color.tealGame : Color.ink)
            context.draw(label, at: CGPoint(x: x, y: y))
        }
        func paint(_ path: Path, _ color: Color) {
            context.fill(path, with: .color(color))
            context.stroke(path, with: .color(.tealGame), style: StrokeStyle(lineWidth: 2, lineJoin: .round))
        }
        func polygon(_ color: Color, _ xy: CGFloat...) {
            var path = Path()
            path.move(to: CGPoint(x: xy[0], y: xy[1]))
            for j in stride(from: 2, to: xy.count, by: 2) {
                path.addLine(to: CGPoint(x: xy[j], y: xy[j + 1]))
            }
            path.closeSubpath()
            paint(path, color)
        }
        func edge(_ x: CGFloat, _ y: CGFloat, _ x2: CGFloat, _ y2: CGFloat) {
            var path = Path()
            path.move(to: CGPoint(x: x, y: y))
            path.addLine(to: CGPoint(x: x2, y: y2))
            context.stroke(path, with: .color(.tealGame), lineWidth: 2)
        }
        switch diagram.figure {
        case .steps:
            let x = 6 + 58 * i, y = 155 - 23 * i
            polygon(color, x,y, x+58,y, x+58,195, x,195)
            label(0, x+29, y+20)
            label(1, x+29, y-19)
        case .houses:
            let x = 60 + 120 * i
            polygon(color, x-48,78, x+48,78, x+48,176, x-48,176)
            edge(x,78,x,176)
            edge(x-48,127,x+48,127)
            polygon(sandFill, x-56,78, x,10, x+56,78)
            for c in 0...3 { label(c, x-24+48*CGFloat(c%2), 103+49*CGFloat(c/2)) }
            label(4, x, 54)
        case .triangles:
            let x = 60 + 120 * i
            polygon(color, x-57,180, x,12, x+57,180)
            label(0, x-23, 153)
            label(1, x+23, 153)
            label(2, x, 77)
        case .pairs:
            let vertical = r >= 2
            let x: CGFloat = vertical ? 208 + (i-2)*96 : 72
            let y: CGFloat = vertical ? 84 : 37 + i*100
            let dx: CGFloat = vertical ? 0 : 29
            let dy: CGFloat = vertical ? 29 : 0
            let bounds = CGRect(x: x-35-dx, y: y-32-dy, width: 70+2*dx, height: 64+2*dy)
            paint(Path(ellipseIn: bounds), color)
            if vertical { edge(x-35,y,x+35,y) } else { edge(x,y-32,x,y+32) }
            label(0, x-dx, y-dy)
            label(1, x+dx, y+dy)
            let result = y + 39 + dy
            paint(Path(ellipseIn: CGRect(x: x-19, y: result-19, width: 38, height: 38)), .white)
            label(2, x, result)
        case .machine:
            let y = 20 + 40 * i
            for c in 0...1 {
                let x = 90 + CGFloat(c)*180
                polygon(c == 0 ? skyFill : mintFill, x-48,y, x-36,y-17, x+36,y-17,
                        x+48,y, x+36,y+17, x-36,y+17)
                label(c, x, y)
            }
            polygon(.tealGame, 150,y-3, 191,y-3, 191,y-10, 208,y, 191,y+10, 191,y+3, 150,y+3)
        }
    }
}
