import SwiftUI

struct QuizGame: View {
    @ObservedObject var s: GameSession
    @State private var quizzes = [Quiz]()
    @State private var patterns = [Int]()
    @State private var globes = [Bool]()

    var body: some View {
        VStack {
            if quizzes.indices.contains(s.stage) {
                QuizBoard(s: s, reader: s.reader, quiz: quizzes[s.stage],
                          dotPattern: patterns.indices.contains(s.stage) ? patterns[s.stage] : 0,
                          startGlobe: globes.indices.contains(s.stage) ? globes[s.stage] : false).id(s.stage)
            }
        }
        .frame(maxWidth: 940, maxHeight: .infinity)
        .task {
            if quizzes.isEmpty {
                quizzes = DealHistory.dealRounds(key: "QUIZ:\(s.id):\(s.level.rawValue)",
                                                 signature: { "\($0.key):\($0.text)" },
                                                 build: Quiz.dealer(s.id, s.level))
                patterns = quizzes.map { _ in Int.random(in: 0..<4) }
                globes = quizzes.map { s.level == .teen && !$0.point.isEmpty && Bool.random() }
            }
        }
    }
}

private struct QuizBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    let quiz: Quiz
    let dotPattern: Int
    let choicePictures: [String]
    @State private var miss: Int?
    @State private var attempt = 0
    @State private var globe: Bool

    init(s: GameSession, reader: BoardReader, quiz: Quiz, dotPattern: Int, startGlobe: Bool) {
        self.s = s
        self.reader = reader
        self.quiz = quiz
        self.dotPattern = dotPattern
        let choices = quiz.choicePictures
        self.choicePictures = choices.allSatisfy { Art.load($0) != nil } ? choices : []
        _globe = State(initialValue: startGlobe)
    }

    private var tip: String {
        switch quiz.key {
        case "fill": "השלימו את המילים לפי סדר הקריאה"
        case "count": "שתי הקבוצות יחד שוות לכמות למעלה"
        case "read": "חזרו אל הקטע וחפשו רמזים"
        case "pair", "word": "קראו את הזוג מימין לשמאל"
        case "next": "חפשו המשך שמתאים לכל הפרטים"
        case "opposite": "מצאו מילה בעלת משמעות הפוכה"
        case "synonym": "בחרו מילה אחרת שמשמעותה דומה"
        case "plural": "בדקו אם המילה מקבלת סיומת ־ים, ־ות, ־יים או צורה מיוחדת"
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
                        Text(quiz.clue).font(.perek(.headline)).foregroundStyle(Color.tealGame)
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
            let pictures = quiz.pictures(solved: s.solved)
            if let stem = quiz.art {
                Art(stem).aspectRatio(contentMode: .fit)
                    .frame(maxWidth: .infinity, maxHeight: 160)
                    .padding(.vertical, 2)
            }
            if pictures.isEmpty {
                spokenPrompt(voice, pictures: [])
                    .frame(maxWidth: .infinity, maxHeight: quiz.mapArt == nil ? (quiz.art == nil ? .infinity : 96) : 46)
            } else {
                GeometryReader { area in
                    ScrollView {
                        spokenPrompt(voice, pictures: pictures, side: min(80, max(38, area.size.height * 0.3)),
                                     minHeight: max(44, area.size.height))
                    }
                    .scrollBounceBehavior(.basedOnSize)
                }
            }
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
                        .font(.perek(.subheadline, .bold)).foregroundStyle(Color.tealGame)
                        .padding(.horizontal, 18).padding(.vertical, 6).background(Color.paper, in: Capsule())
                }.buttonStyle(.plain)
            }
        } else {
            let total = quiz.counters[0], known = quiz.counters[1], missing = quiz.counters[2]
            CounterDots(count: total, boundary: s.hint ? known : total, pattern: dotPattern)
            HStack {
                ForEach(0..<2, id: \.self) { i in
                    ZStack {
                        RoundedRectangle(cornerRadius: 12).fill(i == missing ? Color(hex: "FFEDC1") : .paper)
                        if i == missing && !s.solved {
                            Text("?").font(.perek(.title, .bold)).foregroundStyle(Color.ink)
                        } else {
                            CounterDots(count: i == missing ? total - known : known,
                                        boundary: i == missing ? 0 : known, pattern: dotPattern).padding(6)
                        }
                    }
                    if i == 0 { Text("+").font(.perek(.title, .bold)).foregroundStyle(Color.tealGame) }
                }
            }
        }
    }

    private func spokenPrompt(_ voice: Reading, pictures: [String], side: CGFloat = 0, minHeight: CGFloat = 44) -> some View {
        let text = s.solved ? quiz.revealed : quiz.text
        let size: CGFloat = text.count < 30 ? 36 : (!pictures.isEmpty && text.count > 60 ? 21 : 25)
        return Button { reader.read(voice) } label: {
            VStack(spacing: 5) {
                if !pictures.isEmpty { WordPictures(stems: pictures, side: side) }
                // In the voice text a space replaces the single newline between clauses.
                SpokenText(text: text, active: s.solved ? nil : reader.emphasis(for: voice),
                           emphasis: .perek(fixed: size * 1.15, .heavy), color: Color(hex: "AC471D"))
                    .font(.perek(fixed: size, .bold))
                    .minimumScaleFactor(0.4).lineLimit(pictures.isEmpty ? 8 : nil)
                    .multilineTextAlignment(.center).foregroundStyle(Color.ink)
            }
            .frame(maxWidth: .infinity, minHeight: minHeight, maxHeight: .infinity)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain).disabled(s.solved)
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
                        CounterDots(count: count, boundary: count, pattern: dotPattern)
                    } else {
                        HStack(spacing: 4) {
                            if choicePictures.indices.contains(i) {
                                Art(choicePictures[i]).frame(width: 34, height: 34)
                            }
                            Text(value).font(.perek(fixed: 24, .bold))
                                .lineLimit(4).minimumScaleFactor(0.4)
                                .multilineTextAlignment(.center).foregroundStyle(Color.ink)
                        }
                    }
                }.padding(6).padding(.leading, 16)
            }
            .overlay(alignment: .topLeading) {
                Text(right ? "✓" : wrong ? "×" : String(i + 1))
                    .font(.perek(.caption, .bold)).foregroundStyle(Color.ink)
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
    var pattern: Int = 0

    private static func coordinates(count: Int, pattern: Int) -> [(CGFloat, CGFloat)] {
        if pattern == 1 && (1...6).contains(count) {
            switch count {
            case 1: return [(0, 0)]
            case 2: return [(-0.6, -0.45), (0.6, 0.45)]
            case 3: return [(-0.75, -0.55), (0, 0), (0.75, 0.55)]
            case 4: return [(-0.55, -0.55), (0.55, -0.55), (-0.55, 0.55), (0.55, 0.55)]
            case 5: return [(-0.65, -0.65), (0.65, -0.65), (0, 0), (-0.65, 0.65), (0.65, 0.65)]
            default: return [(-0.65, -0.65), (0, -0.65), (0.65, -0.65), (-0.65, 0.65), (0, 0.65), (0.65, 0.65)]
            }
        }
        let columns: Int = switch pattern {
        case 1: min(3, count)
        case 2: min(5, count)
        case 3: count <= 3 ? count : min(4, (count + 1) / 2)
        default: min(4, count)
        }
        let rows = (count + columns - 1) / columns
        return (0..<count).map { i in
            let row = i / columns
            let rowCount = row == rows - 1 ? count - row * columns : columns
            let offset = CGFloat(pattern == 3 ? rowCount - 1 : columns - 1) / 2
            return (CGFloat(i % columns) - offset, CGFloat(row) - CGFloat(rows - 1) / 2)
        }
    }

    var body: some View {
        Canvas { context, size in
            let coords = Self.coordinates(count: count, pattern: pattern)
            let spanX = (coords.map(\.0).max()! - coords.map(\.0).min()!) + 1
            let spanY = (coords.map(\.1).max()! - coords.map(\.1).min()!) + 1
            let step = min(size.width / spanX, size.height / spanY, 46)
            for (i, pt) in coords.enumerated() {
                let x = size.width / 2 + pt.0 * step
                let y = size.height / 2 + pt.1 * step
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
