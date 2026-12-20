import SwiftUI
import UIKit

// The reducer knows nothing about transport or view lifetime. A move names its board and turn.
struct LocalMemoryMatch {
    struct Move {
        let boardID: UUID
        let player, revision, index: Int
    }

    let id = UUID()
    let deck: [VisualLibrary.Scene]
    var scores: [Int]
    private(set) var turn: Int
    private(set) var revision = 0
    private(set) var moves = 0
    private(set) var first: Int?
    private(set) var second: Int?
    private(set) var matched = Set<Int>()

    init(deck: [VisualLibrary.Scene], scores: [Int], stage: Int) {
        precondition(!deck.isEmpty && (1...4).contains(scores.count))
        precondition(Dictionary(grouping: deck, by: \.id).values.allSatisfy { $0.count == 2 })
        self.deck = deck
        self.scores = scores
        self.turn = stage % scores.count
    }

    static func boards(_ level: Level, today: HebrewDay) -> [[VisualLibrary.Scene]] {
        let pairs = [2, 4, 6, 10][level.rawValue]
        var stock = VisualLibrary.shared.scenes.shuffled()
        return (0..<3).map { _ in
            let featured = stock.filter { $0.matches(today) }.prefix(pairs - 1)
            let rotated = stock.filter { !$0.matches(today) }.prefix(pairs - featured.count)
            let chosen = Array(featured) + Array(rotated)
            let ids = Set(chosen.map(\.id))
            stock.removeAll { ids.contains($0.id) }
            stock += chosen
            return (chosen + chosen).shuffled()
        }
    }

    var complete: Bool { matched.count == deck.count }
    var winners: [Int] { scores.indices.filter { scores[$0] == scores.max() } }

    func visible(_ i: Int) -> Bool { first == i || second == i || matched.contains(i) }

    func request(_ i: Int) -> Move { Move(boardID: id, player: turn, revision: revision, index: i) }

    @discardableResult
    mutating func flip(_ move: Move) -> Bool {
        let i = move.index
        guard move.boardID == id, move.player == turn, move.revision == revision,
              deck.indices.contains(i), second == nil, !visible(i) else { return false }
        revision += 1
        guard let previous = first else {
            first = i
            return true
        }
        moves += 1
        if deck[i].id == deck[previous].id {
            matched.formUnion([previous, i])
            first = nil
            scores[turn] += 1
        } else {
            second = i
            turn = (turn + 1) % scores.count
        }
        return true
    }

    mutating func conceal(boardID: UUID, revision expected: Int) {
        guard boardID == id, revision == expected, second != nil else { return }
        first = nil
        second = nil
        revision += 1
    }
}

extension VisualLibrary.Scene {
    // Keep one small image for a pair. Copying the region lets the full painting
    // go out of memory until the player explicitly opens it.
    func memoryImage() -> UIImage? {
        guard let path = Bundle.main.path(forResource: image, ofType: "webp"),
              let painting = UIImage(contentsOfFile: path)?.cgImage else { return nil }
        let sx = CGFloat(painting.width) / width, sy = CGFloat(painting.height) / height
        let left = floor((memory.x - memory.rx) * sx)
        let top = floor((memory.y - memory.ry) * sy)
        let rect = CGRect(x: left, y: top,
                          width: floor((memory.x + memory.rx) * sx) - left,
                          height: floor((memory.y + memory.ry) * sy) - top)
        guard let crop = painting.cropping(to: rect),
              let context = CGContext(data: nil, width: crop.width, height: crop.height,
                                      bitsPerComponent: 8, bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return nil }
        context.draw(crop, in: CGRect(origin: .zero, size: rect.size))
        guard let thumbnail = context.makeImage() else { return nil }
        return UIImage(cgImage: thumbnail)
    }
}

struct PaintingCaption: View {
    let scene: VisualLibrary.Scene
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 12) {
                    Art(scene.image).aspectRatio(scene.ratio, contentMode: .fit).accessibilityLabel(scene.alt)
                    Text(scene.story).font(.headline)
                    if !scene.caption.isEmpty { Text(scene.caption).font(.title2).lineSpacing(7) }
                }.padding().multilineTextAlignment(.center)
            }
            .background(Color.paper)
            .toolbar { Button("סגירה") { dismiss() } }
        }
    }
}

@MainActor
private enum MemoryRoster {
    static var stored: (roundID: UUID, players: Int)?
}

struct PictureMemory: View {
    @ObservedObject var s: GameSession
    @State private var decks: [[VisualLibrary.Scene]] = []
    @State private var match: LocalMemoryMatch?
    @State private var pictures: [String: UIImage] = [:]
    @State private var opened: VisualLibrary.Scene?
    @State private var players = 1
    @State private var currentStage = -1

    var body: some View {
        VStack(spacing: 5) {
            if let game = match {
                HStack {
                    Menu {
                        ForEach(1...4, id: \.self) { n in
                            Button(n == 1 ? "שחקן יחיד" : "\(n) שחקנים") {
                                guard n != players else { return }
                                players = n
                                MemoryRoster.stored = (s.roundID, n)
                                s.jump(to: 0, solved: false)
                                start(0, reset: true)
                            }
                        }
                    } label: {
                        Label("\(players)", systemImage: "person.2.fill")
                    }.accessibilityLabel("מספר שחקנים")
                    Spacer()
                    if players > 1 {
                        ForEach(game.scores.indices, id: \.self) { i in
                            Text("\(i + 1) · \(game.scores[i])")
                                .padding(6)
                                .background(i == game.turn ? Color.tealGame : Color.white, in: Capsule())
                                .foregroundStyle(i == game.turn ? Color.white : Color.ink)
                                .accessibilityLabel("שחקן \(i + 1), \(game.scores[i]) נקודות")
                        }
                    }
                    Spacer()
                    Text("\(game.moves) מהלכים")
                }.font(.subheadline.bold()).lineLimit(1).minimumScaleFactor(0.55)
                if players > 1 {
                    Text(status(game)).font(.headline).foregroundStyle(Color.ink)
                }
                grid(game)
            }
        }
        .onChange(of: opened != nil) { _, shown in s.showingDetail = shown }
        .sheet(item: $opened) { PaintingCaption(scene: $0) }
        .task(id: s.stage) {
            if decks.isEmpty, let last = MemoryRoster.stored, last.roundID == s.roundID {
                players = last.players
            }
            if currentStage != s.stage { start(s.stage, reset: decks.isEmpty) }
        }
        .task(id: match?.revision) {
            guard let game = match, game.second != nil else { return }
            do { try await Task.sleep(for: .milliseconds(1250)) } catch { return }
            match?.conceal(boardID: game.id, revision: game.revision)
        }
    }

    private func start(_ stage: Int, reset: Bool) {
        if reset { decks = LocalMemoryMatch.boards(s.level, today: s.today) }
        currentStage = stage
        let scores = reset ? Array(repeating: 0, count: players) : match!.scores
        match = LocalMemoryMatch(deck: decks[stage], scores: scores, stage: stage)
        let subjects = Dictionary(decks[stage].map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
        pictures = subjects.compactMapValues { $0.memoryImage() }
        s.begin(total: 3, question: "מצאו זוגות של תמונות",
                source: players == 1 ? "הפכו שני קלפים בכל תור" : "מצאתם זוג? קיבלתם תור נוסף")
        if s.reader.soundOn { s.reader.prepare(subjects.values.compactMap { s.reader.reading($0.memory.name) }) }
    }

    private func status(_ game: LocalMemoryMatch) -> String {
        if game.complete && currentStage == 2 {
            let names = game.winners.map { String($0 + 1) }.joined(separator: ", ")
            return game.winners.count == 1 ? "המנצח הוא שחקן \(names)" : "תיקו בין שחקנים \(names)"
        }
        return "תור שחקן \(game.turn + 1)"
    }

    private func grid(_ game: LocalMemoryMatch) -> some View {
        GeometryReader { proxy in
            let count = game.deck.count
            let wide = proxy.size.width > proxy.size.height
            let cols = wide ? [4: 2, 8: 4, 12: 4, 20: 5][count]! : [4: 2, 8: 2, 12: 3, 20: 4][count]!
            let rows = count / cols
            let w = max(1, (proxy.size.width + 5) / CGFloat(cols) - 5)
            let h = max(1, (proxy.size.height + 5) / CGFloat(rows) - 5)
            LazyVGrid(columns: Array(repeating: GridItem(.fixed(w), spacing: 5), count: cols), spacing: 5) {
                ForEach(game.deck.indices, id: \.self) { i in
                    card(game, i, width: w, height: h)
                }
            }
        }
    }

    private func card(_ game: LocalMemoryMatch, _ i: Int, width: CGFloat, height: CGFloat) -> some View {
        let scene = game.deck[i]
        let known = game.visible(i)
        let name = scene.memory.name
        return Button {
            if game.matched.contains(i) { opened = scene }
            else if match?.flip(game.request(i)) == true {
                if match?.complete == true { s.answer(true, completionName: name) }
                else { s.say(name) }
            }
        } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 10).fill(known ? Color.white : Color.tealGame)
                if known {
                    let wide = width > height * 1.35
                    let layout = wide ? AnyLayout(HStackLayout(spacing: 3)) : AnyLayout(VStackLayout(spacing: 1))
                    layout {
                        if let picture = pictures[scene.id] {
                            Image(uiImage: picture).resizable().scaledToFit()
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                        }
                        Text(name).font(.system(size: height < 85 ? 14 : 18, weight: .bold))
                            .foregroundStyle(Color.ink).lineLimit(1).minimumScaleFactor(0.65)
                            .frame(width: wide ? width * 0.38 : nil)
                            .layoutPriority(1)
                    }.padding(4)
                } else { Art("ulpan").frame(width: width * 0.65, height: height * 0.75) }
                if game.matched.contains(i) {
                    RoundedRectangle(cornerRadius: 10).stroke(Color.tealGame, lineWidth: 3)
                }
            }.frame(width: width, height: height)
        }
        .buttonStyle(.plain)
        .disabled(game.second != nil || game.first == i)
        .accessibilityLabel(known ? name : "קלף \(i + 1)")
    }
}
