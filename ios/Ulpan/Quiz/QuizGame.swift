import SwiftUI

struct QuizGame: View {
    @ObservedObject var s: GameSession
    @State private var quizzes = [Quiz]()

    var body: some View {
        VStack {
            if quizzes.indices.contains(s.stage) {
                QuizBoard(s: s, reader: s.reader, quiz: quizzes[s.stage]).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .task {
            if quizzes.isEmpty { quizzes = Quiz.deal(s.id, s.level) }
        }
    }
}

private struct QuizBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let quiz: Quiz
    @State private var miss: Int?
    @State private var attempt = 0
    @State private var globe = false

    private var tip: String {
        switch quiz.key {
        case "fill": "השלימו את המילים לפי סדר הקריאה"
        case "count": "שתי הקבוצות יחד שוות לכמות למעלה"
        case "read": "חזרו אל הקטע וחפשו רמזים"
        case "pair", "word": "קראו את הזוג מימין לשמאל"
        case "next": "חפשו המשך שמתאים לכל הפרטים"
        default: "הסיכה מסמנת את מיקום עיר הבירה"
        }
    }

    var body: some View {
        GeometryReader { geo in
            let wide = geo.size.width > geo.size.height * 1.25
            let layout = wide ? AnyLayout(HStackLayout(spacing: 12)) : AnyLayout(VStackLayout(spacing: 8))
            layout {
                VStack(spacing: 5) {
                    stimulus
                    if s.solved || s.hint {
                        Text(quiz.clue).font(.headline).foregroundStyle(Color.tealGame)
                            .lineLimit(2).minimumScaleFactor(0.6).multilineTextAlignment(.center)
                    }
                }
                .padding(8).frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(.white, in: RoundedRectangle(cornerRadius: 21))
                .overlay(RoundedRectangle(cornerRadius: 21).stroke(Color(hex: "B5D3CF")))
                VStack(spacing: 8) {
                    ForEach(0..<((quiz.choices.count + 1) / 2), id: \.self) { row in
                        HStack(spacing: 8) {
                            ForEach(0..<2, id: \.self) { col in
                                let i = 2 * row + col
                                if i < quiz.choices.count { option(i) }
                            }
                        }.frame(maxHeight: .infinity)
                    }
                }.frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .onAppear {
            s.begin(total: 5, question: quiz.question, source: tip, hint: true,
                    narration: quiz.mapArt == nil ? [quiz.voice].compactMap { $0 } : [])
            s.onNumber = { choose($0) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(850)) } catch { return }
            miss = nil
        }
    }

    private func choose(_ index: Int) {
        guard !s.solved, let right = quiz.matches(index) else { return }
        miss = right ? nil : index
        attempt += 1
        s.answer(right)
    }

    @ViewBuilder private var stimulus: some View {
        if let voice = quiz.voice {
            Button { reader.read(voice) } label: {
                let size: CGFloat = quiz.text.count < 30 ? 36 : 25
                // In the voice text a space replaces the single newline between clauses.
                SpokenText(text: s.solved ? quiz.revealed : quiz.text,
                           active: s.solved ? nil : reader.emphasis(for: voice),
                           emphasis: .system(size: size * 1.15, weight: .heavy),
                           color: Color(hex: "AC471D"))
                    .font(.system(size: size, weight: .bold))
                    .minimumScaleFactor(0.4).lineLimit(8).multilineTextAlignment(.center)
                    .foregroundStyle(Color.ink).frame(maxWidth: .infinity, maxHeight: quiz.mapArt == nil ? .infinity : 46)
            }.buttonStyle(.plain).disabled(s.solved)
            if let stem = quiz.mapArt {
                Art(globe ? "world_land" : stem).aspectRatio(2.5, contentMode: .fit)
                    .overlay {
                        if globe {
                            GeometryReader { g in
                                Circle().fill(Color(hex: "C63420"))
                                    .overlay(Circle().stroke(.white, lineWidth: 2))
                                    .overlay(Circle().fill(.white).frame(width: 4, height: 4))
                                    .frame(width: 14, height: 14)
                                    .position(x: g.size.width * (quiz.point[0] + 180) / 360,
                                              y: g.size.height * (86 - quiz.point[1]) / 144)
                            }
                        }
                    }
                    .environment(\.layoutDirection, .leftToRight)
                    .accessibilityLabel(globe ? "מפת העולם" : "המדינה מסומנת בעיגול")
                Button { globe.toggle() } label: {
                    Text(globe ? "לתקריב המדינה" : "למפת העולם")
                        .font(.subheadline.bold()).foregroundStyle(Color.tealGame)
                        .padding(.horizontal, 18).padding(.vertical, 6).background(Color.paper, in: Capsule())
                }.buttonStyle(.plain)
            }
        } else {
            let total = quiz.counters[0], known = quiz.counters[1], missing = quiz.counters[2]
            CounterDots(count: total, boundary: s.hint ? known : total)
            HStack {
                ForEach(0..<2, id: \.self) { i in
                    ZStack {
                        RoundedRectangle(cornerRadius: 12).fill(i == missing ? Color(hex: "FFEDC1") : .paper)
                        if i == missing && !s.solved {
                            Text("?").font(.title.bold()).foregroundStyle(Color.ink)
                        } else {
                            CounterDots(count: i == missing ? total - known : known,
                                        boundary: i == missing ? 0 : known).padding(6)
                        }
                    }
                    if i == 0 { Text("+").font(.title.bold()).foregroundStyle(Color.tealGame) }
                }
            }
        }
    }


    private func option(_ i: Int) -> some View {
        let value = quiz.choices[i]
        let right = s.solved && value == quiz.answer
        let wrong = miss == i
        let fill = right ? Color(hex: "CCF1DF") : wrong ? Color(hex: "FFD7CD") : .white
        let edge = wrong ? Color(hex: "B52F1E") : Color.tealGame
        let shape = RoundedRectangle(cornerRadius: 18)
        return Button { choose(i) } label: {
            ZStack {
                shape.fill(edge).offset(y: 3)
                shape.fill(fill)
                shape.stroke(edge)
                Group {
                    if let count = Int(value) {
                        CounterDots(count: count, boundary: count)
                    } else {
                        Text(value).font(.system(size: 24, weight: .bold))
                            .lineLimit(4).minimumScaleFactor(0.4)
                            .multilineTextAlignment(.center).foregroundStyle(Color.ink)
                    }
                }.padding(6).padding(.leading, 16)
            }
            .overlay(alignment: .topLeading) {
                Text(right ? "✓" : wrong ? "×" : String(i + 1))
                    .font(.caption.bold()).foregroundStyle(Color.ink)
                    .frame(width: 19, height: 19)
                    .background(Color.paper, in: Circle()).padding(3)
            }
        }
        .buttonStyle(AnswerStyle(preview: Int(value) == nil ? { s.reader.preview(value) } : nil)).disabled(s.solved)
        .accessibilityLabel(value).accessibilityIdentifier("quiz-choice-\(i)")
    }
}

private struct CounterDots: View {
    let count, boundary: Int
    var body: some View {
        Canvas { context, size in
            let columns = min(4, count)
            let rows = (count + columns - 1) / columns
            let step = min(size.width / CGFloat(columns), size.height / CGFloat(rows), 46)
            for i in 0..<count {
                let x = size.width / 2 + (CGFloat(i % columns) - CGFloat(columns - 1) / 2) * step
                let y = size.height / 2 + (CGFloat(i / columns) - CGFloat(rows - 1) / 2) * step
                let r = step * 0.39
                context.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: 2 * r, height: 2 * r)),
                             with: .color(i < boundary ? .tealGame : Color(hex: "DA6926")))
                context.fill(Path(ellipseIn: CGRect(x: x - 0.22 * step, y: y - 0.23 * step,
                                                   width: 0.2 * step, height: 0.2 * step)),
                             with: .color(.white.opacity(0.45)))
            }
        }.accessibilityLabel(String(count))
    }
}
