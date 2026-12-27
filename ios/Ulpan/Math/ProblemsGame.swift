import SwiftUI

struct ProblemsGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds: [StoryProblem] = []

    var body: some View {
        VStack {
            if rounds.indices.contains(s.stage) {
                ProblemBoard(s: s, problem: rounds[s.stage], total: rounds.count)
                    .id(s.stage)
            }
        }
        .frame(maxWidth: 680, maxHeight: .infinity)
        .task {
            if rounds.isEmpty {
                rounds = DealHistory.dealRounds(key: "PROBLEMS:\(s.id):\(s.level.rawValue)",
                                                signature: \.subject,
                                                detail: { $0.lines.map(\.text).joined(separator: "|") }) {
                    ProblemBook.deal(s.id, s.level)
                }
            }
        }
    }
}

private struct ProblemBoard: View {
    @ObservedObject var s: GameSession
    let problem: StoryProblem
    let total: Int
    @State private var miss: Int?
    @State private var attempt = 0
    @State private var notes = [String](repeating: "", count: 6)

    var body: some View {
        GeometryReader { geo in
            ScrollView {
                VStack(spacing: 8) {
                    SpokenStory(problem: problem, reader: s.reader)
                    if let table = problem.table, !s.solved {
                        Button { s.showingDetail = true } label: {
                            Label("טבלת עזר", systemImage: "tablecells")
                                .font(.perek(.headline)).foregroundStyle(Color.ink)
                                .frame(maxWidth: 240, minHeight: 44)
                                .background(Color(hex: "FFEDC1"), in: RoundedRectangle(cornerRadius: 18))
                                .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color(hex: "C08B3D")))
                        }
                        .buttonStyle(.plain).accessibilityIdentifier("problem-table")
                        .sheet(isPresented: $s.showingDetail) {
                            ScratchSheet(problem: problem, table: table, reader: s.reader, notes: $notes)
                        }
                    }
                    VStack(spacing: 0) {
                        if let start = problem.startingCount, let result = Int(problem.answer) {
                            StoryCounters(result: result, start: start, stem: problem.counterArt)
                                .frame(width: 142, height: 56)
                        }
                        Text(problem.hint)
                            .multilineTextAlignment(.center)
                            .font(.perek(.headline)).foregroundStyle(Color.tealGame)
                            .lineLimit(2).minimumScaleFactor(0.7).frame(height: 46)
                    }
                    .opacity(s.hint || s.solved ? 1 : 0)
                    .accessibilityHidden(!s.hint && !s.solved)
                    let columns = problem.startingCount == nil ? 2 : 3
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: columns),
                              spacing: 10) {
                        ForEach(problem.choices.indices, id: \.self) { index in
                            choice(index)
                        }
                    }
                }
                .padding(.vertical, 4)
                .frame(minHeight: geo.size.height)
            }
        }
        .onAppear {
            s.begin(total: total, question: "פתרו את הבעיה", source: problem.source,
                    hint: true, narration: problem.lines)
            s.onNumber = { choose($0) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func choose(_ index: Int) {
        guard !s.showingDetail, !s.solved, let right = problem.matches(index) else { return }
        miss = right ? nil : index
        attempt += 1
        s.answer(right)
    }

    private func choice(_ index: Int) -> some View {
        let right = s.solved && problem.matches(index) == true
        let wrong = miss == index
        let fill = right ? Color(hex: "CCF1DF") : wrong ? Color(hex: "FFD7CD") : .white
        let edge = wrong ? Color(hex: "B52F1E") : Color.tealGame
        let shape = RoundedRectangle(cornerRadius: 18)
        let little = problem.startingCount != nil
        return Button { choose(index) } label: {
            VStack(spacing: 0) {
                Text(problem.choices[index])
                    .font(little ? .perek(.title, .bold) : .perek(.title3, .bold)).foregroundStyle(Color.ink)
                    .lineLimit(1).minimumScaleFactor(0.5)
                    .padding(.leading, little ? 5 : 26).padding(.trailing, 5)
                if little, let value = Int(problem.choices[index]) {
                    StoryCounters(result: value, start: value, stem: problem.counterArt)
                        .frame(maxWidth: 120).frame(height: 48)
                        .padding(.horizontal, 6)
                }
            }
                .frame(maxWidth: .infinity, minHeight: little ? 92 : 57)
                .background(shape.fill(fill))
                .background(shape.fill(edge).offset(y: 3))
                .overlay(shape.stroke(edge))
                .overlay(alignment: .topLeading) {
                    if !little || right || wrong {
                        Text(right ? "✓" : wrong ? "×" : String(index + 1))
                            .font(.perek(.caption, .bold)).foregroundStyle(Color.tealGame)
                            .frame(width: 20, height: 20)
                            .background(Color.paper, in: Circle()).padding(4)
                    }
                }
        }
        .buttonStyle(AnswerStyle { s.reader.preview(problem.choices[index]) }).disabled(s.solved)
        .accessibilityLabel(problem.choices[index])
        .accessibilityIdentifier("problem-choice-\(index)")
    }
}

private struct StoryCounters: View {
    let result, start: Int
    let stem: String?

    var body: some View {
        let image = stem.flatMap(Art.load)
        return Canvas { context, size in
            let count = max(start, result)
            let step = min(size.width / 5, size.height / 2)
            let radius = step * (image == nil ? 0.4 : 0.48)
            for i in 0..<count {
                let x = size.width / 2 + (CGFloat(min(5, count) - 1) / 2 - CGFloat(i % 5)) * step
                let y = size.height / 2 + (count <= 5 ? 0 : (CGFloat(i / 5) - 0.5) * step)
                let added = i >= start
                let removed = i >= result
                let color = added ? Color(hex: "FFC044") : removed ? Color(hex: "FFD7CD") : .tealGame
                let bounds = CGRect(x: x - radius, y: y - radius, width: radius * 2, height: radius * 2)
                context.fill(Path(ellipseIn: bounds), with: .color(color))
                if let image {
                    let scale = radius * 1.78 / max(image.size.width, image.size.height)
                    let w = image.size.width * scale, h = image.size.height * scale
                    context.draw(Image(uiImage: image), in: CGRect(x: x - w / 2, y: y - h / 2, width: w, height: h))
                }
                if added || removed {
                    let dx = step * (added ? 0.25 : 0.29)
                    let dy: CGFloat = added ? 0 : dx
                    var mark = Path()
                    mark.move(to: CGPoint(x: x - dx, y: y - dy))
                    mark.addLine(to: CGPoint(x: x + dx, y: y + dy))
                    mark.move(to: CGPoint(x: x + dy, y: y - dx))
                    mark.addLine(to: CGPoint(x: x - dy, y: y + dx))
                    let ink = Color(hex: added ? "76420A" : "AA3020")
                    if image != nil { context.stroke(mark, with: .color(.white), lineWidth: step * 0.23) }
                    context.stroke(mark, with: .color(ink), lineWidth: step * 0.13)
                }
            }
        }
        .accessibilityHidden(true)
    }
}

private struct SpokenStory: View {
    let problem: StoryProblem
    @ObservedObject var reader: BoardReader

    var body: some View {
        VStack(spacing: 4) {
            let pictures = problem.pictures
            if !pictures.isEmpty { WordPictures(stems: pictures, side: 58) }
            ForEach(problem.lines.indices, id: \.self) { index in
                let line = problem.lines[index]
                let question = index == problem.lines.count - 1
                Button { reader.read(line) } label: {
                    SpokenText(text: line.text, active: reader.emphasis(for: line),
                               emphasis: .perek(.title2, .bold), color: Color(hex: "7C3306"))
                        .font(.perek(.body, question ? .heavy : .semibold))
                        .foregroundStyle(question ? Color.tealGame : Color.ink)
                        .multilineTextAlignment(.center)
                        .frame(maxWidth: .infinity, minHeight: 26)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .buttonStyle(.plain).disabled(!reader.soundOn)
                .accessibilityIdentifier("problem-line-\(index)")
            }
        }
        .padding(10)
        .background(.white, in: RoundedRectangle(cornerRadius: 18))
        .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color(hex: "B5D3CF")))
    }

}

private struct ScratchSheet: View {
    let problem: StoryProblem
    let table: ScratchTable
    @ObservedObject var reader: BoardReader
    @Binding var notes: [String]
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ScrollView {
            VStack(spacing: 10) {
                SpokenStory(problem: problem, reader: reader)
                Text("טבלת עזר · לחישוב בלבד")
                    .font(.perek(.headline)).foregroundStyle(Color.tealGame)
                HStack(spacing: 4) {
                    Color.clear.frame(maxWidth: .infinity, maxHeight: 1)
                    ForEach(table.headers, id: \.self) { heading in
                        Text(heading).frame(maxWidth: .infinity)
                    }
                }
                ForEach(table.rows.indices, id: \.self) { row in
                    HStack(spacing: 4) {
                        Text(table.rows[row]).frame(maxWidth: .infinity)
                        ForEach(table.headers.indices, id: \.self) { col in
                            cell(row: row, col: col)
                        }
                    }
                }
                Button { dismiss() } label: {
                    Text("חזרה לפתרון").frame(maxWidth: .infinity, minHeight: 44)
                        .foregroundStyle(.white).background(Color.tealGame, in: RoundedRectangle(cornerRadius: 16))
                }
            }
            .font(.perek(.subheadline, .bold)).multilineTextAlignment(.center)
            .padding(12).frame(maxWidth: 640)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(Color.paper)
        .presentationDragIndicator(.visible)
    }

    private func cell(row: Int, col: Int) -> some View {
        let index = row * table.headers.count + col
        let input = Binding<String>(
            get: { notes[index] },
            set: { text in notes[index] = String(text.filter(\.isNumber).prefix(5)) }
        )
        return TextField("", text: input)
            .keyboardType(.numberPad).textFieldStyle(.plain)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity, minHeight: 48)
            .background(.white, in: RoundedRectangle(cornerRadius: 10))
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.tealGame))
            .accessibilityLabel(table.rows[row] + " · " + table.headers[col])
            .accessibilityIdentifier("problem-cell-\(index)")
    }
}
