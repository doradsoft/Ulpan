import SwiftUI

@MainActor
struct LineFace {
    let reading: String
    let content: AnyView
    let plain: Bool
    let labelled: Bool
    private(set) var voice: Reading?

    init(_ reading: String, image: String? = nil, text: String? = nil) {
        self.reading = reading
        plain = image == nil && text == nil
        labelled = image == nil
        if let image {
            content = AnyView(Art(image))
        } else {
            content = AnyView(Text(text ?? reading).minimumScaleFactor(0.45).lineLimit(3))
        }
    }

    init(_ voice: Reading, text: String) {
        self.init(voice.text, text: text)
        self.voice = voice
    }

    init<V: View>(_ voice: Reading, @ViewBuilder content: () -> V) {
        self.init(voice.text, labelled: true, content: content)
        self.voice = voice
    }

    func preview(using reader: BoardReader) -> (() -> Void)? {
        guard labelled else { return nil }
        if let voice { return { reader.preview(voice) } }
        return { reader.preview(reading) }
    }

    init<V: View>(_ reading: String, labelled: Bool = false, @ViewBuilder content: () -> V) {
        self.reading = reading
        self.labelled = labelled
        plain = false
        self.content = AnyView(content())
    }
}

struct LineReading: View {
    @ObservedObject var reader: BoardReader
    let text: String
    let size: CGFloat
    var lines = 3

    var body: some View {
        let reading = reader.reading(text) ?? Reading(text, "")
        return SpokenText(text: text, active: reader.emphasis(for: reading),
                          emphasis: .perek(fixed: size * 1.19, .heavy))
            .font(.perek(fixed: size, .bold))
            .multilineTextAlignment(.center)
            .lineLimit(text.wordLines == 1 ? 1 : lines).minimumScaleFactor(0.45)
    }
}

struct LinePair {
    let id: String
    let first, second: LineFace
}

struct LinePrompts {
    let instruction, chooseFirst, chooseSecond, tip, solved, complete, next: String

    init(_ instruction: String, chooseFirst: String, chooseSecond: String, tip: String,
         solved: String = "כל הכבוד! חיברתם את כל הזוגות",
         complete: String = "יישר כוח! השלמתם את כל הלוחות", next: String = "ללוח הבא") {
        self.instruction = instruction
        self.chooseFirst = chooseFirst
        self.chooseSecond = chooseSecond
        self.tip = tip
        self.solved = solved
        self.complete = complete
        self.next = next
    }
}

struct MatchingRound {
    struct Endpoint: Equatable {
        let first: Bool
        let slot: Int
    }
    var order: [Int]
    var matched: Set<Int> = []
    var selected: Endpoint?

    static func permutation(_ size: Int, previous: [Int]) -> [Int] {
        let slots = Array(0..<size)
        var order = slots.shuffled()
        while size > 2 && (order == slots || order == previous) { order = slots.shuffled() }
        return order
    }

    func pair(_ point: Endpoint) -> Int { point.first ? point.slot : order[point.slot] }

    mutating func pick(_ point: Endpoint) -> Bool? {
        guard order.indices.contains(point.slot), !matched.contains(pair(point)) else { return nil }
        guard let start = selected, start.first != point.first else {
            selected = point
            return nil
        }
        selected = nil
        guard pair(start) == pair(point) else { return false }
        matched.insert(pair(point))
        return true
    }
}

struct LineMatchingBoard: View {
    @ObservedObject var s: GameSession
    @State private var boards: [Page] = []
    private let groups: [[LinePair]]?
    private let deck: [LinePair]?
    private let boardSize: Int
    private let prompts: [LinePrompts]

    private struct Page {
        let pairs: [LinePair]
        let order: [Int]
        let prompt: LinePrompts
        let colorOffset: Int
    }

    init(s: GameSession, pages: [[LinePair]], prompts: [LinePrompts]) {
        self.s = s
        self.groups = pages
        self.deck = nil
        self.boardSize = pages.first?.count ?? 1
        self.prompts = prompts
    }

    init(s: GameSession, deck: [LinePair], boardSize: Int, prompt: LinePrompts) {
        self.s = s
        self.groups = nil
        self.deck = deck
        self.boardSize = boardSize
        let count = max(1, (deck.count + boardSize - 1) / boardSize)
        self.prompts = Array(repeating: prompt, count: count)
    }

    var body: some View {
        ZStack {
            if boards.indices.contains(s.stage) {
                let board = boards[s.stage]
                LinePage(s: s, pairs: board.pairs, prompt: board.prompt, total: boards.count,
                         colorOffset: board.colorOffset, round: MatchingRound(order: board.order)).id(s.stage)
            }
        }
        .onAppear {
            guard boards.isEmpty else { return }
            let key = "\(s.id):\(s.level.rawValue)"
            let resolvedGroups: [[LinePair]]
            if let deck {
                resolvedGroups = DealHistory.dealFresh(key: "LINE:\(key)", signature: { pages in
                    (pages.first?.map(\.id).sorted().joined(separator: ",") ?? "")
                }) {
                    let shuffled = deck.shuffled()
                    return stride(from: 0, to: deck.count, by: boardSize).map {
                        Array(shuffled.dropFirst($0).prefix(boardSize))
                    }
                }
            } else {
                resolvedGroups = groups ?? []
            }
            var previous = DealHistory.previousLayout(for: key)
            boards = resolvedGroups.enumerated().map { index, group in
                precondition(!group.isEmpty && Set(group.map(\.id)).count == group.count)
                previous = MatchingRound.permutation(group.count, previous: previous)
                let colorOffset = Int.random(in: 0..<6)
                return Page(pairs: group.shuffled(), order: previous,
                            prompt: prompts[min(index, prompts.count - 1)], colorOffset: colorOffset)
            }
            DealHistory.recordLayout(previous, for: key)
        }
    }
}

private struct LinePage: View {
    typealias Endpoint = MatchingRound.Endpoint
    @ObservedObject var s: GameSession
    let pairs: [LinePair]
    let prompt: LinePrompts
    let total: Int
    let colorOffset: Int
    @State var round: MatchingRound
    @State private var drag: CGPoint?
    @State private var miss: (Endpoint, Endpoint)?
    @State private var attempt = 0
    @State private var opacity: Double = 1
    @State private var previous: Endpoint?

    private var colors: [Color] { [.tealGame, .indigo, .brown, .purple, .cyan, .pink] }

    var body: some View {
        GeometryReader { geo in
            let size = geo.size
            let layout = LineLayout(size: size, count: pairs.count)
            ZStack {
                ForEach(Array(round.matched), id: \.self) { i in
                    stroke(layout.anchor(Endpoint(first: true, slot: i)),
                           layout.anchor(Endpoint(first: false, slot: round.order.firstIndex(of: i)!)),
                           colors[(i + colorOffset) % colors.count])
                }
                if let miss {
                    stroke(layout.anchor(miss.0), layout.anchor(miss.1), .red).opacity(opacity)
                }
                if let drag, let start = round.selected { stroke(layout.anchor(start), drag, .orange) }
                ForEach(pairs.indices, id: \.self) { i in
                    face(Endpoint(first: true, slot: i), layout)
                    face(Endpoint(first: false, slot: i), layout)
                }
            }
            .frame(width: size.width, height: size.height)
            .coordinateSpace(name: "lines")
        }
        .environment(\.layoutDirection, .leftToRight)
        .onAppear {
            s.begin(total: total, question: prompt.instruction, source: prompt.tip)
            s.onNumber = { select(Endpoint(first: true, slot: $0)) }
            s.onLetter = { select(Endpoint(first: false, slot: $0)) }
        }
        .task(id: attempt) {
            guard miss != nil else { return }
            do { try await Task.sleep(for: .milliseconds(350)) } catch { return }
            withAnimation(.easeOut(duration: 0.65)) { opacity = 0 }
        }
    }

    private func drawLine(from start: Endpoint, _ layout: LineLayout) -> AnyGesture<DragGesture.Value> {
        AnyGesture(DragGesture(minimumDistance: 8, coordinateSpace: .named("lines"))
            .onChanged { value in
                guard !s.solved, !round.matched.contains(round.pair(start)) else { return }
                if drag == nil {
                    previous = round.selected
                    round.selected = start
                    miss = nil
                }
                drag = value.location
            }.onEnded { value in
                guard drag != nil else { return }
                drag = nil
                round.selected = previous
                guard !s.solved, let end = layout.hit(value.location) else { return }
                if start == end { select(start) }
                else if start.first != end.first && !round.matched.contains(round.pair(end)) {
                    round.selected = start
                    select(end)
                }
            })
    }

    private func stroke(_ a: CGPoint, _ b: CGPoint, _ color: Color) -> some View {
        Path { p in
            p.move(to: a)
            p.addLine(to: b)
        }.stroke(color, style: StrokeStyle(lineWidth: 4, lineCap: .round))
    }

    private func face(_ point: Endpoint, _ layout: LineLayout) -> some View {
        let i = round.pair(point)
        let face = point.first ? pairs[i].first : pairs[i].second
        let done = round.matched.contains(i)
        let active = round.selected == point
        let tint = done ? colors[(i + colorOffset) % colors.count] : (active ? Color.orange : Color.brown.opacity(0.35))
        let rect = layout.card(point)
        let key = point.first ? "\(point.slot + 1)" : String(Array("אבגדהוזחטיכלמנסעפצקרשת")[point.slot])
        let label = Group {
            if face.plain { LineReading(reader: s.reader, text: face.reading, size: min(27, rect.height * 0.34)) }
            else { face.content }
        }
            .font(.perek(fixed: min(27, rect.height * 0.34), .bold))
            .multilineTextAlignment(.center).foregroundStyle(Color.ink)
            .environment(\.layoutDirection, .rightToLeft)
            .padding(.vertical, 5)
            .padding(.leading, 16).padding(.trailing, 12)
            .frame(width: rect.width, height: rect.height)
            .background(done ? tint.opacity(0.12) : Color.white, in: RoundedRectangle(cornerRadius: 15))
            .overlay(RoundedRectangle(cornerRadius: 15).stroke(tint, lineWidth: active || done ? 2.5 : 1.25))
            .overlay(alignment: .topLeading) {
                Text(done ? "✓" : key).font(.perek(.caption, .bold)).foregroundStyle(Color.ink)
                    .frame(width: 20, height: 20).background(Color.paper, in: Circle()).padding(3)
            }
            .frame(width: rect.width + 8, height: layout.step)
        return Button { select(point) } label: { label }
            .buttonStyle(AnswerStyle(drag: drawLine(from: point, layout),
                                     preview: face.preview(using: s.reader)))
            .accessibilityLabel(face.reading)
            .accessibilityValue(done ? "נכון" : active ? "נבחר" : "")
            .accessibilityIdentifier("match-\(point.first ? "first" : "second")-\(point.slot)")
            .position(x: rect.midX, y: rect.midY)
    }

    private func select(_ point: Endpoint) {
        guard pairs.indices.contains(point.slot) else { return }
        let pair = pairs[round.pair(point)]
        let words = point.first ? pair.first.reading : pair.second.reading
        if round.matched.contains(round.pair(point)) { s.say(words); return }
        miss = nil
        let start = round.selected
        let result = round.pick(point)
        if let selected = round.selected {
            s.question = selected.first ? prompt.chooseSecond : prompt.chooseFirst
            s.say([words, s.question])
        } else if result == false, let start {
            miss = (start, point)
            opacity = 1
            attempt += 1
            s.question = prompt.instruction
            s.answer(false)
        } else if result == true {
            s.say(words)
            s.question = prompt.instruction
            if round.matched.count == pairs.count {
                s.answer(true)
                s.question = s.stage + 1 == total ? prompt.complete : prompt.solved
            }
        }
    }
}

private struct LineLayout {
    let size: CGSize
    let count: Int
    var step: CGFloat { size.height / CGFloat(count) }
    var width: CGFloat { size.width * 0.39 }

    func card(_ point: MatchingRound.Endpoint) -> CGRect {
        let h = max(18, min(step - 8, step * (point.first ? 0.94 : 0.84)))
        return CGRect(x: point.first ? size.width - width - 2 : 2,
                      y: step * (CGFloat(point.slot) + 0.5) - h / 2, width: width, height: h)
    }

    func anchor(_ point: MatchingRound.Endpoint) -> CGPoint {
        let rect = card(point)
        return CGPoint(x: point.first ? rect.minX : rect.maxX, y: rect.midY)
    }

    func hit(_ p: CGPoint) -> MatchingRound.Endpoint? {
        guard step > 0, (0..<size.height).contains(p.y), (0...size.width).contains(p.x),
              min(p.x, size.width - p.x) < width + 8 else { return nil }
        return MatchingRound.Endpoint(first: p.x > size.width / 2, slot: Int(p.y / step))
    }
}
