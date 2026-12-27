import SwiftUI

struct PatternGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [PatternPuzzle]()
    @State private var question = ""

    var body: some View {
        VStack {
            if puzzles.indices.contains(s.stage) {
                PatternBoard(s: s, puzzle: puzzles[s.stage], question: question, total: puzzles.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .task {
            if puzzles.isEmpty {
                let deck = PatternDeck(s.id, s.level)
                question = deck.question
                puzzles = DealHistory.dealFresh(key: "PATTERN:\(s.id):\(s.level.rawValue)",
                                                signature: { "\($0[0].family):\($0[0].layout)" }) {
                    deck.deal()
                }
            }
        }
    }
}

private struct PatternBoard: View {
    @ObservedObject var s: GameSession
    let puzzle: PatternPuzzle
    let question: String
    let total: Int
    @State private var miss: Int?
    @State private var attempt = 0

    private var continuous: Bool { s.id == "PATTERN_PATCH" }
    private var gap: CGFloat { continuous ? 0 : 4 }

    var body: some View {
        GeometryReader { geo in
            let width = geo.size.width
            let height = geo.size.height
            if !puzzle.odd && width > 500 && height < 310 {
                // On short landscape phones give each matrix the full board height.
                let w = width * 0.45
                let h = max(44, (height - 54) / 2)
                let across = puzzle.choices.count == 4 ? 2 : 3
                let size = cellSize(width: width - w - 10, height: height,
                                    answerSide: min(h - 24, w / CGFloat(across) - 18))
                HStack(spacing: 10) {
                    grid(size)
                    answers(width: w, height: h, across: across, side: size)
                }.frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                let count = puzzle.choices.count
                let pairs = puzzle.odd || (puzzle.rows == 1 && count == 4 && width < 540 && height >= 340)
                let across = pairs ? 2 : count
                let rows = puzzle.rows + (pairs ? 2 : 1)
                let h = min(220, max(44, (height - 58) / CGFloat(rows) + (pairs ? 0 : 12)))
                let area = height - 58 - h * (pairs ? 2 : 1)
                let size = cellSize(width: width, height: area,
                                    answerSide: min(h - 24, width / CGFloat(across) - 18))
                VStack(spacing: 0) {
                    if !puzzle.odd { grid(size) }
                    answers(width: width, height: h, across: across, side: size)
                }.frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .onAppear {
            let source = continuous || puzzle.odd ? "בחרו אחת מהאפשרויות" : "קראו כל שורה מימין לשמאל"
            s.begin(total: total, question: question, source: source, hint: true)
            s.onNumber = { choose($0) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func cellSize(width: CGFloat, height: CGFloat, answerSide: CGFloat) -> CGFloat {
        guard !puzzle.odd else { return 0 }
        let horizontal = (width + gap) / CGFloat(puzzle.columns) - gap
        let vertical = (height + gap) / CGFloat(puzzle.rows) - gap
        let limit = puzzle.family == "size" ? answerSide + 4 : 175
        return max(1, min(horizontal, vertical, limit))
    }

    private func choose(_ index: Int) {
        guard !s.solved, let correct = puzzle.matches(index) else { return }
        miss = correct ? nil : index
        attempt += 1
        s.answer(correct)
    }

    private func grid(_ side: CGFloat) -> some View {
        VStack(spacing: gap) {
            ForEach(0..<puzzle.rows, id: \.self) { r in
                HStack(spacing: gap) {
                    ForEach(0..<puzzle.columns, id: \.self) { c in
                        let index = r * puzzle.columns + c
                        let blank = index == puzzle.hole && !s.solved
                        let shape = RoundedRectangle(cornerRadius: continuous ? 0 : 8)
                        ZStack {
                            shape.fill(blank ? Color(hex: "FFEDC1") : .white)
                            if blank { Text("?").font(.perek(.title, .bold)).foregroundStyle(Color.tealGame) }
                            else { tile(puzzle.cells[index], side: continuous ? side : side - 4) }
                            if !continuous || blank {
                                shape.stroke(index == puzzle.hole ? Color.tealGame : Color(hex: "AAC9C3"))
                            }
                        }
                        .frame(width: side, height: side)
                        .accessibilityIdentifier("pattern-cell-\(index)")
                    }
                }
            }
        }
        .environment(\.layoutDirection, continuous ? .leftToRight : .rightToLeft)
    }

    private func answers(width: CGFloat, height: CGFloat, across: Int, side: CGFloat) -> some View {
        let w = min(202, (width + 8) / CGFloat(across) - 8)
        let limit = puzzle.family == "size" ? side - 4 : w
        let icon = min(limit, w - 10, height - 24)
        return VStack(spacing: 8) {
            Text(s.hint || s.solved ? puzzle.clue : puzzle.source)
                .font(.perek(.headline)).lineLimit(2).multilineTextAlignment(.center).minimumScaleFactor(0.55)
                .foregroundStyle(Color.tealGame).frame(width: width, height: 38)
            ForEach(0..<(puzzle.choices.count / across), id: \.self) { r in
                HStack(spacing: 8) {
                    ForEach(0..<across, id: \.self) { c in
                        choice(r * across + c, side: icon).frame(width: w, height: height)
                    }
                }
            }
        }
    }

    private func choice(_ index: Int, side: CGFloat) -> some View {
        let right = s.solved && puzzle.matches(index) == true
        let wrong = miss == index
        let fill = right ? Color(hex: "CCF1DF") : wrong ? Color(hex: "FFD7CD") : .white
        let edge = wrong ? Color(hex: "B52F1E") : Color.tealGame
        let shape = RoundedRectangle(cornerRadius: 18)
        return Button { choose(index) } label: {
            ZStack {
                shape.fill(edge).offset(y: 3)
                shape.fill(fill)
                shape.stroke(edge)
                tile(puzzle.choices[index], side: side).offset(y: 7)
            }
            .overlay(alignment: .topLeading) {
                Text(right ? "✓" : wrong ? "×" : String(index + 1))
                    .font(.perek(.caption, .bold)).foregroundStyle(Color.ink)
                    .frame(width: 18, height: 18).background(Color.paper, in: Circle()).padding(2)
            }
        }
        .buttonStyle(AnswerStyle()).disabled(s.solved)
        .accessibilityLabel("אפשרות \(index + 1)")
        .accessibilityIdentifier("pattern-choice-\(index)")
    }

    @ViewBuilder private func tile(_ id: Int, side: CGFloat) -> some View {
        let name = "pattern_" + s.id.lowercased() + "_\(id / 64)"
        if let sheet = Art.load(name)?.cgImage {
            let unit = CGFloat(sheet.width / 8)
            let area = CGRect(x: CGFloat(id % 8) * unit, y: CGFloat(id % 64 / 8) * unit, width: unit, height: unit)
            if let icon = sheet.cropping(to: area) {
                Image(decorative: icon, scale: 1, orientation: .up)
                    .resizable().frame(width: max(1, side), height: max(1, side))
            }
        }
    }
}
