import SwiftUI

typealias PenStroke = [CGPoint]

extension CGPoint {
    func penDistance(_ other: CGPoint) -> CGFloat { hypot(x - other.x, y - other.y) }
}

extension Array where Element == CGPoint {
    var penLength: CGFloat { zip(self, dropFirst()).reduce(0) { $0 + $1.0.penDistance($1.1) } }

    var samples: [CGPoint] {
        guard count >= 2 else { return self }
        let length = penLength
        var next = 1
        var start: CGFloat = 0
        var segment = self[0].penDistance(self[1])
        return (0...64).map { i in
            let distance = length * CGFloat(i) / 64
            while start + segment < distance && next + 1 < count {
                start += segment
                next += 1
                segment = self[next - 1].penDistance(self[next])
            }
            let t = segment == 0 ? 0 : Swift.min(1, Swift.max(0, (distance - start) / segment))
            let a = self[next - 1], b = self[next]
            return CGPoint(x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t)
        }
    }

    func acceptsStroke(_ ink: PenStroke) -> Bool {
        guard count >= 2, ink.count >= 2, ink.penLength >= penLength * 0.55,
              ink.penLength <= penLength * 1.7, self[0].penDistance(ink[0]) <= 12,
              last!.penDistance(ink.last!) <= 12 else { return false }
        let errors = zip(samples, ink.samples).map { $0.0.penDistance($0.1) }
        return errors.allSatisfy { $0 <= 17 } && errors.reduce(0, +) <= CGFloat(errors.count) * 9
    }
}

struct TraceLesson {
    let word: WritingWord?
    let letters: [TraceLetter]
    let models: [PenStroke]
    let boundaries: [Int]
    var ink: [PenStroke] = []

    init(_ text: String, word: WritingWord? = nil) {
        self.word = word
        let letters = text.map { HebrewLessons.shared.letters[String($0)]! }
        self.letters = letters
        var counts = [0]
        for letter in letters { counts.append(counts.last! + letter.strokes.count) }
        boundaries = counts
        models = letters.flatMap { $0.strokes }.map { path in
            stride(from: 0, to: path.count, by: 2).map { CGPoint(x: path[$0], y: path[$0 + 1]) }
        }
    }

    var done: Bool { ink.count == models.count }
    var focus: Int { min(letters.count - 1, boundaries.lastIndex(where: { $0 <= ink.count }) ?? 0) }
    func indices(_ letter: Int) -> Range<Int> { boundaries[letter]..<boundaries[letter + 1] }
}

struct TraceGame: View {
    @ObservedObject var s: GameSession
    @State private var notebooks = [[TraceLesson]]()
    @State private var pages = [0, 0]
    @SceneStorage("hebrew.trace.mode") private var mode = 0
    @SceneStorage("hebrew.trace.neighbors") private var neighbors = true

    var body: some View {
        VStack(spacing: 6) {
            HStack {
                Picker("תרגול", selection: Binding(get: { mode }, set: { next in
                    guard mode != next, notebooks.indices.contains(next) else { return }
                    pages[mode] = s.stage
                    mode = next
                    let page = pages[next]
                    s.jump(to: page, solved: notebooks[next][page].done)
                })) {
                    Text("מילים").tag(0)
                    Text("אותיות").tag(1)
                }.pickerStyle(.segmented)
                if mode == 0 {
                    Toggle("אותיות סמוכות", isOn: $neighbors).fixedSize().font(.perek(.footnote))
                }
            }
            if notebooks.indices.contains(mode), notebooks[mode].indices.contains(s.stage) {
                TraceBoard(s: s, reader: s.reader, lesson: $notebooks[mode][s.stage],
                           neighbors: neighbors && mode == 0)
                    .id(mode + s.stage * 2)
            }
        }
        .frame(maxWidth: 750)
        .onAppear {
            guard notebooks.isEmpty else { return }
            let words = DealHistory.dealRounds(key: "TRACE:words:\(s.level.rawValue)", signature: \.word) {
                WritingWord.deal(level: s.level, today: s.today)
            }
            let pool = HebrewLessons.shared.letters.keys.filter {
                s.level.rawValue > 1 || !"ךםןףץ".contains($0)
            }
            let letters = DealHistory.dealRounds(key: "TRACE:letters:\(s.level.rawValue)", signature: { $0 }) {
                Array(pool.shuffled().prefix(5))
            }
            notebooks = [words.map { TraceLesson($0.word, word: $0) }, letters.map { TraceLesson($0) }]
        }
    }
}

private struct TraceBoard: View {
    @ObservedObject var s: GameSession
    @ObservedObject var reader: BoardReader
    @Binding var lesson: TraceLesson
    let neighbors: Bool
    @State private var live = PenStroke()
    @State private var rejected = PenStroke()
    @State private var fade = 0.0
    @State private var demo = PenStroke()
    @State private var playback: Task<Void, Never>?
    @State private var tapped: Int?

    private var focus: Int { lesson.focus }
    private var current: TraceLetter { lesson.letters[focus] }
    private var step: String {
        if lesson.done { return "הושלם" }
        return "קו \(lesson.ink.count - lesson.boundaries[focus] + 1) מתוך \(current.strokes.count)"
    }

    var body: some View {
        VStack(spacing: 5) {
            if let word = lesson.word {
                HStack(spacing: 3) {
                    ForEach(lesson.letters.indices, id: \.self) { i in
                        Button {
                            tapped = i
                            reader.read(lesson.letters[i].reading)
                        } label: {
                            glyph(i, strip: true)
                                .background(highlighted(i, word) ? Color.yellow.opacity(0.4) : Color.white,
                                            in: RoundedRectangle(cornerRadius: 9))
                                .overlay(RoundedRectangle(cornerRadius: 9).stroke(
                                    i == focus && !lesson.done ? Color.tealGame : Color.clear, lineWidth: 2))
                        }.buttonStyle(.plain)
                            .accessibilityLabel(lesson.letters[i].reading.text)
                            .accessibilityValue(i < focus || lesson.done ? "הושלם" : i == focus ? "בכתיבה" : "טרם נכתב")
                    }
                    Button {
                        tapped = nil
                        reader.read(word.whole, followedBy: [word.spelling])
                    } label: {
                        WordSpeaker(word: word.word)
                    }.accessibilityLabel("האזנה למילה ולאותיות")
                }.frame(maxHeight: 66)
            }
            Text(step).font(.perek(.subheadline, .bold))
            HStack(spacing: 3) {
                if neighbors { neighbor(focus - 1) }
                glyph(focus, strip: false)
                    .aspectRatio(1, contentMode: .fit)
                    .frame(maxWidth: 450, maxHeight: 450)
                    .background(.white, in: RoundedRectangle(cornerRadius: 12))
                    .overlay {
                        GeometryReader { proxy in
                            let scale = 100 / max(1, min(proxy.size.width, proxy.size.height))
                            let side = min(proxy.size.width, proxy.size.height)
                            Color.clear.frame(width: side, height: side).contentShape(Rectangle())
                                .highPriorityGesture(DragGesture(minimumDistance: 0)
                                    .onChanged { point in append(point.location, scale: scale) }
                                    .onEnded { point in
                                        append(point.location, scale: scale)
                                        submit()
                                    })
                                .position(x: proxy.size.width / 2, y: proxy.size.height / 2)
                        }.environment(\.layoutDirection, .leftToRight)
                    }
                    .accessibilityLabel(current.reading.text + " " + step)
                if neighbors { neighbor(focus + 1) }
            }
            HStack {
                Tile("הדגמה") { demonstrate() }.disabled(lesson.done)
                Tile("ביטול קו") {
                    cancelDemo()
                    if !lesson.ink.isEmpty && !lesson.done { lesson.ink.removeLast() }
                }.disabled(lesson.ink.isEmpty || lesson.done)
            }.frame(height: 46)
        }
        .foregroundStyle(Color.ink)
        .onAppear {
            if let word = lesson.word {
                s.begin(total: 5, question: "כתבו את המילה", source: word.source, narration: [word.whole, word.spelling])
            } else {
                s.begin(total: 5, question: "כתבו את האות " + current.reading.text,
                        source: "התחילו בנקודה והמשיכו בכיוון החץ")
            }
        }
        .onDisappear { cancelDemo() }
    }

    private func highlighted(_ index: Int, _ word: WritingWord) -> Bool {
        let position = word.word.index(word.word.startIndex, offsetBy: index)
        return reader.highlight(for: word.whole)?.contains(position) == true ||
            reader.highlight(for: word.spelling)?.contains(position) == true ||
            tapped == index && reader.highlight(for: lesson.letters[index].reading) != nil
    }

    private func neighbor(_ i: Int) -> some View {
        Group {
            if lesson.letters.indices.contains(i) { glyph(i, strip: true) }
            else { Color.clear }
        }.frame(maxWidth: 70).allowsHitTesting(false)
    }

    private func glyph(_ i: Int, strip: Bool) -> some View {
        Canvas { context, size in
            let unit = min(size.width, size.height) / 100
            context.translateBy(x: size.width / 2 - 50 * unit, y: size.height / 2 - 50 * unit)
            context.scaleBy(x: unit, y: unit)
            if !strip {
                for y: CGFloat in [5, 20, 50, 80, 95] {
                    let strong = y == 20 || y == 80
                    context.drawPen([CGPoint(x: 0, y: y), CGPoint(x: 100, y: y)],
                                    color: .blue.opacity(strong ? 0.35 : 0.15), width: strong ? 0.8 : 0.4)
                }
            }
            for index in lesson.indices(i) {
                if index < lesson.ink.count {
                    context.drawPen(lesson.ink[index], color: .tealGame, width: strip ? 6 : 3)
                } else if strip {
                    context.drawPen(lesson.models[index], color: .gray.opacity(0.32), width: 5)
                } else if s.level != .teen {
                    let spacing: CGFloat = [6, 10, 16][s.level.rawValue]
                    context.drawPen(lesson.models[index], color: .tealGame.opacity(0.4), width: 2, dash: [2, spacing - 2])
                }
            }
            if i == focus && !lesson.done {
                if !strip {
                    let model = lesson.models[lesson.ink.count]
                    let start = model[0], toward = model[1]
                    let angle = atan2(toward.y - start.y, toward.x - start.x)
                    func offset(_ d: CGFloat, _ a: CGFloat) -> CGPoint {
                        CGPoint(x: start.x + d * cos(angle + a), y: start.y + d * sin(angle + a))
                    }
                    context.drawPen([start], color: .orange, width: 7)
                    context.drawPen([start, offset(12, 0), offset(7, -0.45), offset(12, 0), offset(7, 0.45)],
                                    color: .orange, width: 1.8)
                    context.drawPen(demo, color: .orange, width: 3)
                    context.drawPen(rejected, color: .red.opacity(fade), width: 3)
                }
                context.drawPen(live, color: .ink, width: strip ? 6 : 3)
            }
        }
        .environment(\.layoutDirection, .leftToRight)
    }

    private func cancelDemo() {
        playback?.cancel()
        playback = nil
        demo = []
    }

    private func demonstrate() {
        guard !lesson.done else { return }
        cancelDemo()
        let samples = lesson.models[lesson.ink.count].samples
        reader.read(current.reading)
        playback = Task {
            for count in 1...samples.count {
                guard !Task.isCancelled else { return }
                demo = Array(samples.prefix(count))
                try? await Task.sleep(for: .milliseconds(23))
            }
            try? await Task.sleep(for: .milliseconds(350))
            if !Task.isCancelled { demo = [] }
        }
    }

    private func append(_ p: CGPoint, scale: CGFloat) {
        guard !lesson.done else { return }
        if live.isEmpty {
            cancelDemo()
            reader.stop()
            rejected = []
        }
        let point = CGPoint(x: p.x * scale, y: p.y * scale)
        if live.count < 512 && (live.last?.penDistance(point) ?? 1) > 0.65 { live.append(point) }
    }

    private func submit() {
        guard !lesson.done else { return }
        let previous = focus
        if lesson.models[lesson.ink.count].acceptsStroke(live) {
            lesson.ink.append(live)
            if lesson.done { s.answer(true) }
            else if previous != focus { reader.read(current.reading) }
        } else {
            rejected = live
            fade = 1
            withAnimation(.linear(duration: 0.6)) { fade = 0 }
            s.answer(false)
        }
        live = []
    }
}

extension GraphicsContext {
    func drawPen(_ points: PenStroke, color: Color, width: CGFloat, dash: [CGFloat] = []) {
        guard let start = points.first else { return }
        if points.count == 1 {
            let rect = CGRect(x: start.x - width / 2, y: start.y - width / 2, width: width, height: width)
            fill(Path(ellipseIn: rect), with: .color(color))
        } else {
            var path = Path()
            path.addLines(points)
            stroke(path, with: .color(color),
                   style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round, dash: dash))
        }
    }
}
