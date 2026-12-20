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
            if rounds.isEmpty { rounds = ProblemBook.deal(s.id, s.level) }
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
                                .font(.headline).foregroundStyle(Color.ink)
                                .frame(maxWidth: 240, minHeight: 44)
                                .background(Color(hex: "FFEDC1"), in: RoundedRectangle(cornerRadius: 18))
                                .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color(hex: "C08B3D")))
                        }
                        .buttonStyle(.plain).accessibilityIdentifier("problem-table")
                        .sheet(isPresented: $s.showingDetail) {
                            ScratchSheet(problem: problem, table: table, reader: s.reader, notes: $notes)
                        }
                    }
                    Text(s.hint || s.solved ? problem.hint : "")
                        .multilineTextAlignment(.center)
                        .font(.headline).foregroundStyle(Color.tealGame)
                        .lineLimit(2).minimumScaleFactor(0.7).frame(height: 46)
                    ForEach(0..<2, id: \.self) { row in
                        HStack(spacing: 10) {
                            choice(2 * row)
                            choice(2 * row + 1)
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
        return Button { choose(index) } label: {
            Text(problem.choices[index])
                .font(.title3.bold()).foregroundStyle(Color.ink)
                .lineLimit(1).minimumScaleFactor(0.5)
                .padding(.leading, 26).padding(.trailing, 5)
                .frame(maxWidth: .infinity, minHeight: 57)
                .background(shape.fill(fill))
                .background(shape.fill(edge).offset(y: 3))
                .overlay(shape.stroke(edge))
                .overlay(alignment: .topLeading) {
                    Text(right ? "✓" : wrong ? "×" : String(index + 1))
                        .font(.caption.bold()).foregroundStyle(Color.tealGame)
                        .frame(width: 20, height: 20)
                        .background(Color.paper, in: Circle()).padding(4)
                }
        }
        .buttonStyle(.plain).disabled(s.solved)
        .accessibilityLabel(problem.choices[index])
        .accessibilityIdentifier("problem-choice-\(index)")
    }
}

private struct SpokenStory: View {
    let problem: StoryProblem
    @ObservedObject var reader: BoardReader

    var body: some View {
        VStack(spacing: 4) {
            ForEach(problem.lines.indices, id: \.self) { index in
                let line = problem.lines[index]
                let question = index == problem.lines.count - 1
                Button { reader.read(line) } label: {
                    speech(line)
                        .font(.body.weight(question ? .heavy : .semibold))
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

    private func speech(_ line: Reading) -> Text {
        guard let range = reader.highlight(for: line) else { return Text(line.text) }
        return Text(String(line.text[..<range.lowerBound])) +
            Text(String(line.text[range])).font(.title2.bold()).foregroundColor(Color(hex: "7C3306")) +
            Text(String(line.text[range.upperBound...]))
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
                    .font(.headline).foregroundStyle(Color.tealGame)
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
            .font(.subheadline.bold()).multilineTextAlignment(.center)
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
