import SwiftUI

/// The tile number is also its solved position. The last tile stays hidden until the puzzle is complete.
struct SlidingPictureRound {
    static let question = "השלימו את התמונה"

    let scene: VisualLibrary.Scene
    let side: Int
    let scramble: [Int]
    let start: [Int]
    private(set) var tiles: [Int]
    private(set) var moves = [Int]()

    var hidden: Int { tiles.count - 1 }
    var gap: Int { tiles.firstIndex(of: hidden)! }
    var complete: Bool { tiles.elementsEqual(tiles.indices) }

    static func deal(_ level: Level, day: HebrewDay) -> [Self] {
        VisualLibrary.shared.paintings(day).map { Self($0, level: level) }
    }

    init(_ scene: VisualLibrary.Scene, level: Level) {
        self.scene = scene
        let steps: Int
        switch level {
        case .baby, .little: side = 3; steps = 8
        case .big: side = 4; steps = 32
        case .teen: side = 5; steps = 80
        }
        let deal = Self.mix(side: side, steps: steps)
        scramble = deal.path
        start = deal.tiles
        tiles = deal.tiles
    }

    static func neighbors(_ a: Int, _ b: Int, side: Int) -> Bool {
        let bounds = 0..<(side * side)
        return bounds.contains(a) && bounds.contains(b) &&
            abs(a % side - b % side) + abs(a / side - b / side) == 1
    }

    static func trivial(_ tiles: [Int], side: Int) -> Bool {
        if tiles.elementsEqual(tiles.indices) { return true }
        let home = tiles.count - 1
        guard let gap = tiles.firstIndex(of: home), neighbors(gap, home, side: side) else { return false }
        return tiles.indices.allSatisfy { $0 == gap || $0 == home || tiles[$0] == $0 }
    }

    /// A walk of the gap produces a reachable board. Reject closed walks even mid-deal so the
    /// reverse walk can be played from start to finish without triggering an early completion.
    private static func mix(side: Int, steps: Int) -> (tiles: [Int], path: [Int]) {
        retry: while true {
            var tiles = Array(0..<(side * side))
            var gap = tiles.count - 1
            var previous = -1
            var path = [Int]()
            for _ in 0..<steps {
                let choices = [gap - side, gap - 1, gap + 1, gap + side].filter {
                    $0 != previous && neighbors($0, gap, side: side)
                }
                let next = choices.randomElement()!
                tiles.swapAt(next, gap)
                if tiles.elementsEqual(tiles.indices) { continue retry }
                path.append(next)
                previous = gap
                gap = next
            }
            if !trivial(tiles, side: side) { return (tiles, path) }
        }
    }

    func movable(_ slot: Int) -> Bool { Self.neighbors(slot, gap, side: side) }

    /// Project the finger onto the single permitted axis. A sideways or backward swipe does nothing.
    func travel(from slot: Int, translation: CGSize, unit: CGFloat) -> CGSize {
        guard movable(slot) else { return .zero }
        let dx = CGFloat(gap % side - slot % side), dy = CGFloat(gap / side - slot / side)
        let along = translation.width * dx + translation.height * dy
        let across = translation.width * dy - translation.height * dx
        guard along > abs(across) else { return .zero }
        let distance = min(unit, along)
        return CGSize(width: dx * distance, height: dy * distance)
    }

    func accepts(from slot: Int, translation: CGSize, unit: CGFloat) -> Bool {
        let offset = travel(from: slot, translation: translation, unit: unit)
        return unit > 0 && max(abs(offset.width), abs(offset.height)) >= min(24, unit * 0.23)
    }

    @discardableResult
    mutating func slide(_ slot: Int) -> Bool {
        guard !complete, movable(slot) else { return false }
        let blank = gap
        moves.append(blank)
        tiles.swapAt(slot, blank)
        return true
    }

    mutating func undo() {
        guard let last = moves.popLast() else { return }
        let blank = gap
        tiles.swapAt(last, blank)
    }

    mutating func restart() {
        tiles = start
        moves.removeAll()
    }

    /// All rendering uses the same continuous center crop, including non-integral tile boundaries.
    func source(_ tile: Int, in size: CGSize) -> CGRect {
        let square = min(size.width, size.height)
        let unit = square / CGFloat(side)
        return CGRect(x: (size.width - square) / 2 + CGFloat(tile % side) * unit,
                      y: (size.height - square) / 2 + CGFloat(tile / side) * unit,
                      width: unit, height: unit)
    }
}

struct SlidingPictureGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [SlidingPictureRound]()

    var body: some View {
        ZStack {
            if rounds.indices.contains(s.stage) {
                SlidingPictureBoard(s: s, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty else { return }
            rounds = DealHistory.dealRounds(key: "SLIDING_PICTURE:\(s.level.rawValue)",
                                             signature: { $0.scene.image }, detail: { "\($0.start)" }) {
                SlidingPictureRound.deal(s.level, day: s.today)
            }
        }
    }
}

private struct SlidingPictureBoard: View {
    @ObservedObject var s: GameSession
    @State var round: SlidingPictureRound
    let total: Int

    @GestureState private var drag: (tile: Int, offset: CGSize)? = nil
    @State private var caption = false
    @State private var reveal = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var scene: VisualLibrary.Scene { round.scene }
    private var ready: Bool { !round.moves.isEmpty && !s.solved && !s.hint && drag == nil }
    private var animation: Animation? { reduceMotion ? nil : .easeOut(duration: 0.16) }

    var body: some View {
        GeometryReader { proxy in
            let size = proxy.size
            let wide = size.width > size.height * 1.35 && size.width > 440
            if reveal {
                VStack(spacing: 4) {
                    Art(scene.image)
                        .aspectRatio(scene.ratio, contentMode: .fit)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        .accessibilityElement(children: .ignore).accessibilityLabel(scene.alt)
                        .accessibilityIdentifier("sliding-complete")
                    captionButton(lines: 1)
                }
                .frame(width: size.width, height: size.height)
            } else if wide {
                let panel = min(340, size.width * 0.39)
                HStack(spacing: 12) {
                    board(edge: min(size.width - panel - 12, size.height))
                    VStack(spacing: 10) {
                        captionButton(lines: size.height > 220 ? 4 : 2)
                        status
                        controls
                    }.frame(width: panel)
                }
                .frame(width: size.width, height: size.height)
            } else {
                VStack(spacing: 8) {
                    captionButton(lines: 2)
                    GeometryReader { space in
                        board(edge: min(space.size.width, space.size.height))
                            .frame(width: space.size.width, height: space.size.height)
                    }
                    status
                    controls
                }
                .frame(width: size.width, height: size.height)
            }
        }
        .frame(maxWidth: 1080, maxHeight: 880)
        .onAppear {
            s.begin(total: total, question: SlidingPictureRound.question, source: scene.story,
                    hint: true, hintDuration: 4.5)
        }
        .onChange(of: caption) { _, shown in s.showingDetail = shown }
        .sheet(isPresented: $caption) { PaintingCaption(scene: scene) }
        .task(id: round.complete) {
            guard round.complete else { return }
            do { try await Task.sleep(for: .milliseconds(350)) } catch { return }
            withAnimation(animation) { reveal = true }
        }
    }

    private func captionButton(lines: Int) -> some View {
        Button { caption = true } label: {
            HStack(spacing: 6) {
                Image(systemName: "book").font(.subheadline)
                Text(scene.caption.isEmpty ? "סיפור התמונה" : scene.caption)
                    .font(.perek(.headline)).lineLimit(lines).minimumScaleFactor(0.8)
                    .multilineTextAlignment(.center)
            }
            .foregroundStyle(Color.tealGame).frame(minHeight: 40)
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("sliding-caption")
    }

    private var status: some View {
        Text(s.hint ? "כך נראית התמונה" : "הזיזו חלק הסמוך למקום הריק")
            .font(.perek(.subheadline, .bold)).foregroundStyle(Color.ink)
            .lineLimit(1).minimumScaleFactor(0.7)
            .opacity(s.solved ? 0 : 1)
    }

    private var controls: some View {
        HStack(spacing: 6) {
            PuzzleCommand(s: s, name: PuzzleCommand.back, ready: ready, id: "sliding-undo") {
                if ready { withAnimation(animation) { round.undo() } }
            }
            PuzzleCommand(s: s, name: PuzzleCommand.restart, color: "FDE9BF", ready: ready, id: "sliding-restart") {
                if ready { round.restart() }
            }
        }
        .frame(maxWidth: 400).frame(height: 46)
        .disabled(!ready).allowsHitTesting(ready)
        .opacity(s.solved ? 0 : 1)
    }

    private func board(edge: CGFloat) -> some View {
        let length = max(1, edge - 12)
        let unit = length / CGFloat(round.side)
        return ZStack(alignment: .topLeading) {
            Color(hex: "174943")
            if let image = Art.load(scene.image) {
                ForEach(0...round.hidden, id: \.self) { tile in
                    if tile != round.hidden || round.complete {
                        piece(tile, image: image, unit: unit)
                    }
                }
                if s.hint {
                    Button { s.dismissHint() } label: {
                        Image(uiImage: image).resizable().scaledToFill()
                            .frame(width: length, height: length).clipped()
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("סגירת הרמז")
                    .accessibilityIdentifier("sliding-reference")
                    .zIndex(3)
                }
            }
        }
        .frame(width: length, height: length)
        .teaches("sliding-picture", !s.hint && !s.solved && round.moves.isEmpty) { _ in
            guard let first = round.scramble.dropLast().last else { return [] }
            return [first, round.gap].map { slot in
                CGPoint(x: (CGFloat(slot % round.side) + 0.5) * unit,
                        y: (CGFloat(slot / round.side) + 0.5) * unit)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 10))
        .padding(5)
        .background(Color(hex: "CDB995"), in: RoundedRectangle(cornerRadius: 14))
        .coordinateSpace(name: "sliding-board")
        .environment(\.layoutDirection, .leftToRight)
        .accessibilityIdentifier("sliding-grid")
    }

    private func piece(_ tile: Int, image: UIImage, unit: CGFloat) -> some View {
        let slot = round.tiles.firstIndex(of: tile)!
        let active = drag?.tile == tile
        let enabled = !s.hint && !s.solved && round.movable(slot)
        let source = round.source(tile, in: image.size)
        let scale = unit / source.width
        let move = DragGesture(minimumDistance: 5, coordinateSpace: .named("sliding-board"))
            .updating($drag) { value, held, _ in
                held = (tile, round.travel(from: slot, translation: value.translation, unit: unit))
            }
            .onEnded { value in
                if round.accepts(from: slot, translation: value.translation, unit: unit) { slide(tile, from: slot) }
            }
        return Button { slide(tile, from: slot) } label: {
            Image(uiImage: image).resizable()
                .frame(width: image.size.width * scale, height: image.size.height * scale)
                .offset(x: -source.minX * scale, y: -source.minY * scale)
                .frame(width: unit, height: unit, alignment: .topLeading)
                .clipped()
                .overlay {
                    if !round.complete {
                        Rectangle().strokeBorder(active ? Color.white : Color.paper.opacity(0.88),
                                                 lineWidth: active ? 3 : 1)
                    }
                }
                .contentShape(Rectangle())
        }
        .buttonStyle(AnswerStyle(drag: AnyGesture(move)))
        .disabled(!enabled).allowsHitTesting(enabled)
        .accessibilityLabel("שורה \(slot / round.side + 1), עמודה \(slot % round.side + 1) משמאל")
        .accessibilityIdentifier("sliding-slot-\(slot)")
        .accessibilityHidden(!enabled)
        .offset(active ? (drag?.offset ?? .zero) : .zero)
        .position(x: (CGFloat(slot % round.side) + 0.5) * unit,
                  y: (CGFloat(slot / round.side) + 0.5) * unit)
        .zIndex(active ? 2 : 1)
    }

    private func slide(_ tile: Int, from slot: Int) {
        guard !s.solved, !s.hint, round.tiles[slot] == tile else { return }
        withAnimation(animation) { _ = round.slide(slot) }
        if round.complete { s.answer(true) }
    }
}
