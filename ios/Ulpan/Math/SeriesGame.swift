import SwiftUI

struct SeriesGame: View {
    @ObservedObject var s: GameSession
    @State private var puzzles = [SeriesPuzzle]()

    var body: some View {
        VStack {
            if puzzles.indices.contains(s.stage) {
                SeriesBoard(s: s, reader: s.reader, puzzle: puzzles[s.stage]).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .task {
            if puzzles.isEmpty {
                puzzles = DealHistory.dealFresh(key: "SERIES:\(s.id):\(s.level.rawValue)",
                                                signature: { "\($0[0].terms):\($0[0].hole)" }) {
                    SeriesPuzzle.deal(s.id, s.level)
                }
            }
        }
    }
}

private struct SeriesBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let puzzle: SeriesPuzzle
    @State private var miss: Int?
    @State private var attempt = 0

    var body: some View {
        GeometryReader { geo in
            let count = puzzle.terms.count
            let capacity = max(5, Int((geo.size.width - 26) / 47))
            let rows = (count + capacity - 1) / capacity
            let columns = (count + rows - 1) / rows
            let width = max(1, (geo.size.width - 20) / CGFloat(columns) - 4)
            let height = min(122, max(1, (geo.size.height - 48) / CGFloat(rows + 1)))
            VStack(spacing: 6) {
                ForEach(0..<rows, id: \.self) { row in
                    HStack(spacing: 4) {
                        Image(systemName: puzzle.symbols ? "arrow.left" : "arrow.right")
                            .font(.perek(.body, .bold)).foregroundStyle(Color.tealGame).frame(width: 20)
                            .accessibilityLabel(puzzle.symbols ? "מימין לשמאל" : "משמאל לימין")
                        ForEach(0..<columns, id: \.self) { column in
                            let index = row * columns + column
                            if index < count { term(index).frame(width: width, height: height) }
                            else { Color.clear.frame(width: width, height: height) }
                        }
                    }
                    .environment(\.layoutDirection, puzzle.symbols ? .rightToLeft : .leftToRight)
                }
                Text(s.hint || s.solved ? puzzle.rule
                    : puzzle.hole == puzzle.terms.count - 1 ? "בחרו את ההמשך" : "בחרו את המספר החסר")
                    .lineLimit(1).minimumScaleFactor(0.65).font(.perek(.headline))
                    .foregroundStyle(Color.tealGame).frame(height: 24)
                HStack(spacing: 8) {
                    ForEach(puzzle.choices.indices, id: \.self) { index in
                        choice(index)
                    }
                }.frame(height: height)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .onAppear {
            s.begin(total: 5, question: puzzle.question, source: puzzle.tip, hint: true)
            s.onNumber = { choose($0) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func choose(_ index: Int) {
        guard !s.solved, let right = puzzle.matches(index) else { return }
        miss = right ? nil : index
        attempt += 1
        s.answer(right)
    }

    private func term(_ index: Int) -> some View {
        let value = puzzle.terms[index]
        let name = puzzle.reading(value)
        let target = index == puzzle.hole
        let blank = target && !s.solved
        let lit = s.hint && puzzle.clue(at: index)
        let selected = !blank && reader.highlight(for: name) != nil
        let fill = selected || target && s.solved ? Color(hex: "CCF1DF") :
            lit ? Color(hex: "FFD169") : blank ? Color(hex: "FFEDC1") : .white
        let shape = RoundedRectangle(cornerRadius: 12)
        return Button { reader.read(name) } label: {
            ZStack {
                shape.fill(fill)
                shape.stroke(Color(hex: blank || lit ? "B57019" : "B5D3CF"))
                if blank { Text("?").font(.perek(.title, .bold)).foregroundStyle(Color.tealGame) }
                else { piece(value).padding(3) }
            }
        }
        .buttonStyle(.plain).disabled(blank)
        .accessibilityLabel(blank ? "חסר" : name.text)
        .accessibilityIdentifier("series-term-\(index)")
    }

    private func choice(_ index: Int) -> some View {
        let value = puzzle.choices[index]
        let right = s.solved && value == puzzle.answer
        let wrong = miss == index
        let fill = right ? Color(hex: "CCF1DF") : wrong ? Color(hex: "FFD7CD") : .white
        let edge = wrong ? Color(hex: "B52F1E") : Color.tealGame
        let shape = RoundedRectangle(cornerRadius: 18)
        return Button { choose(index) } label: {
            ZStack {
                shape.fill(edge).offset(y: 3)
                shape.fill(fill)
                shape.stroke(edge)
                piece(value).padding(7)
            }
            .overlay(alignment: .topLeading) {
                Text(right ? "✓" : wrong ? "×" : String(index + 1))
                    .font(.perek(.caption, .bold)).foregroundStyle(Color.ink)
                    .frame(width: 19, height: 19)
                    .background(Color.paper, in: Circle()).padding(3)
            }
        }
        .buttonStyle(AnswerStyle(preview: puzzle.symbols ? nil : { s.reader.preview(puzzle.reading(value)) })).disabled(s.solved)
        .accessibilityLabel(puzzle.reading(value).text)
        .accessibilityIdentifier("series-choice-\(index)")
    }

    @ViewBuilder private func piece(_ value: Int) -> some View {
        if puzzle.symbols {
            Art(SeriesPuzzle.pieces[value].0)
        } else {
            Text(String(value).replacingOccurrences(of: "-", with: "−"))
                .font(.perek(fixed: 40, .bold))
                .minimumScaleFactor(0.25).lineLimit(1).foregroundStyle(Color.ink)
                .environment(\.layoutDirection, .leftToRight)
        }
    }
}
