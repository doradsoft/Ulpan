import SwiftUI
import UIKit

struct MemorySubject: Identifiable {
    let scene: VisualLibrary.Scene
    let crop: VisualLibrary.Detail
    var id: String { "\(scene.id):\(crop.name)" }
}

// The reducer knows nothing about transport or view lifetime. A move names its board and turn.
struct LocalMemoryMatch {
    struct Move {
        let boardID: UUID
        let player, revision, index: Int
    }

    let id = UUID()
    let deck: [MemorySubject]
    var scores: [Int]
    private(set) var turn: Int
    private(set) var revision = 0
    private(set) var moves = 0
    private(set) var first: Int?
    private(set) var second: Int?
    private(set) var matched = Set<Int>()

    init(deck: [MemorySubject], scores: [Int], stage: Int) {
        precondition(!deck.isEmpty && (1...4).contains(scores.count))
        precondition(Dictionary(grouping: deck, by: \.id).values.allSatisfy { $0.count == 2 })
        self.deck = deck
        self.scores = scores
        self.turn = 0
        if stage > 0 {
            let leaders = winners
            turn = leaders.first { $0 >= stage % scores.count } ?? leaders[0]
        }
    }

    static func boards(_ level: Level, today: HebrewDay) -> [[MemorySubject]] {
        let pairs = [2, 4, 6, 10][level.rawValue]
        var stock = VisualLibrary.shared.scenes.shuffled()
        var usedNames = Set<String>()
        return (0..<3).map { board in
            let featured = board == 0 ? Array(stock.filter { $0.matches(today) }.prefix(pairs - 1)) : []
            let rest = stock.filter { s in !featured.contains(where: { $0.id == s.id }) }
            let fill = board == 0 ? rest.sorted { !$0.matches(today) && $1.matches(today) } : rest
            let scenes = featured + Array(fill.prefix(pairs - featured.count))
            let reserved = Set(scenes.map(\.memory.name))
            var boardNames = Set<String>()
            let chosen = scenes.map { scene in
                let candidates = scene.memorySubjects().filter {
                    ($0.name == scene.memory.name || !reserved.contains($0.name)) && !boardNames.contains($0.name)
                }.shuffled()
                let crop = candidates.first { !usedNames.contains($0.name) } ?? candidates.first ?? scene.memory
                boardNames.insert(crop.name)
                usedNames.insert(crop.name)
                return MemorySubject(scene: scene, crop: crop)
            }
            let ids = Set(chosen.map(\.scene.id))
            stock.removeAll { ids.contains($0.id) }
            stock += chosen.map(\.scene).shuffled()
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
    func memorySubjects() -> [VisualLibrary.Detail] {
        var result = [memory]
        var names = Set([memory.name])
        for detail in details {
            guard names.insert(detail.name).inserted else { continue }
            let rx = min(max(detail.rx, 40), floor(width / 5))
            let ry = min(max(detail.ry, 36), floor(height / 4))
            let x = min(max(detail.x, rx), width - rx)
            let y = min(max(detail.y, ry), height - ry)
            result.append(VisualLibrary.Detail(x: x, y: y, rx: rx, ry: ry,
                                               name: detail.name, edit: detail.edit, hue: detail.hue, args: detail.args))
        }
        return result
    }

    // Keep one small image for a pair. Copying the region lets the full painting
    // go out of memory until the player explicitly opens it.
    func memoryImage(crop: VisualLibrary.Detail? = nil) -> UIImage? {
        let box = crop ?? memory
        guard let path = Bundle.main.path(forResource: image, ofType: "webp"),
              let painting = UIImage(contentsOfFile: path)?.cgImage else { return nil }
        let sx = CGFloat(painting.width) / width, sy = CGFloat(painting.height) / height
        let left = max(0, floor((box.x - box.rx) * sx))
        let top = max(0, floor((box.y - box.ry) * sy))
        let right = min(CGFloat(painting.width), floor((box.x + box.rx) * sx))
        let bottom = min(CGFloat(painting.height), floor((box.y + box.ry) * sy))
        let rect = CGRect(x: left, y: top, width: right - left, height: bottom - top)
        guard let cropped = painting.cropping(to: rect),
              let context = CGContext(data: nil, width: cropped.width, height: cropped.height,
                                      bitsPerComponent: 8, bytesPerRow: 0, space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return nil }
        context.draw(cropped, in: CGRect(origin: .zero, size: rect.size))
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
                    Text(scene.story).font(.perek(.headline))
                    if !scene.caption.isEmpty { Text(scene.caption).font(.perek(.title2)).lineSpacing(7) }
                }.padding().multilineTextAlignment(.center)
            }
            .background(Color.paper)
            .toolbar { Button("סגירה") { dismiss() } }
        }
    }
}

struct LocalPlayers {
    struct NameEdit {
        let seat: Int
        var text: String {
            didSet {
                let line = text.components(separatedBy: .newlines).joined(separator: " ")
                text = String(line.drop(while: \.isWhitespace).prefix(12))
            }
        }
    }

    private var names = [""]
    var count: Int { names.count }

    mutating func resize(to count: Int) {
        precondition((1...4).contains(count))
        names = (0..<count).map { names.indices.contains($0) ? names[$0] : "" }
    }

    func name(_ seat: Int) -> String { names[seat].isEmpty ? "שחקן \(seat + 1)" : names[seat] }

    func edit(_ seat: Int) -> NameEdit { NameEdit(seat: seat, text: names[seat]) }

    mutating func save(_ edit: NameEdit) {
        names[edit.seat] = edit.text.trimmingCharacters(in: .whitespaces)
    }
}

struct PictureMemory: View {
    @ObservedObject var s: GameSession
    @State private var decks: [[MemorySubject]] = []
    @State private var match: LocalMemoryMatch?
    @State private var pictures: [String: UIImage] = [:]
    @State private var opened: VisualLibrary.Scene?
    @State private var editingName = false
    @State private var draft = LocalPlayers.NameEdit(seat: 0, text: "")
    @State private var currentStage = -1
    private var players: Int { s.players.count }

    var body: some View {
        VStack(spacing: 5) {
            if let game = match {
                HStack(spacing: 4) {
                    Menu {
                        ForEach(1...4, id: \.self) { n in
                            Button(n == 1 ? "שחקן יחיד" : "\(n) שחקנים") {
                                guard n != players else { return }
                                s.players.resize(to: n)
                                s.jump(to: 0, solved: false)
                                start(0, reset: true)
                            }
                        }
                    } label: {
                        Label("\(players)", systemImage: "person.2.fill")
                            .frame(minWidth: 44, minHeight: 44)
                    }.accessibilityLabel("מספר שחקנים")
                    if players > 1 {
                        ForEach(game.scores.indices, id: \.self) { i in
                            playerButton(game, seat: i)
                        }
                    } else {
                        Spacer()
                        Text("\(game.moves) מהלכים")
                    }
                }.font(.perek(.subheadline, .bold)).lineLimit(1).minimumScaleFactor(0.65)
                if players > 1 {
                    HStack {
                        Text(status(game)).font(.perek(.headline))
                        Spacer()
                        Text("\(game.moves) מהלכים").font(.perek(.subheadline))
                    }.lineLimit(1).minimumScaleFactor(0.65)
                }
                grid(game)
            }
        }
        .onChange(of: opened != nil || editingName) { _, shown in s.showingDetail = shown }
        .alert("שם השחקן", isPresented: $editingName) {
            TextField("שחקן \(draft.seat + 1)", text: $draft.text)
                .autocorrectionDisabled()
            Button("שמירה") { s.players.save(draft) }
            Button("ביטול", role: .cancel) {}
        }
        .sheet(item: $opened) { PaintingCaption(scene: $0) }
        .task(id: s.stage) {
            if currentStage != s.stage { start(s.stage, reset: decks.isEmpty) }
        }
        .task(id: match?.revision) {
            guard let game = match, game.second != nil else { return }
            do { try await Task.sleep(for: .milliseconds(1250)) } catch { return }
            match?.conceal(boardID: game.id, revision: game.revision)
        }
    }

    private func start(_ stage: Int, reset: Bool) {
        if reset {
            decks = DealHistory.dealFresh(key: "MEMORY:\(s.level.rawValue)",
                                          signature: { $0[0].map(\.id).sorted().joined(separator: ",") }) {
                LocalMemoryMatch.boards(s.level, today: s.today)
            }
        }
        currentStage = stage
        let scores = reset ? Array(repeating: 0, count: players) : match!.scores
        match = LocalMemoryMatch(deck: decks[stage], scores: scores, stage: stage)
        let subjects = Dictionary(decks[stage].map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
        pictures = subjects.compactMapValues { $0.scene.memoryImage(crop: $0.crop) }
        s.begin(total: 3, question: "מצאו זוגות של תמונות",
                source: players == 1 ? "הפכו שני קלפים בכל תור" : "מצאתם זוג? קיבלתם תור נוסף")
        if s.reader.soundOn { s.reader.prepare(subjects.values.compactMap { s.reader.reading($0.crop.name) }) }
    }

    private func playerButton(_ game: LocalMemoryMatch, seat: Int) -> some View {
        let active = game.complete ? game.winners.contains(seat) : game.turn == seat
        let name = s.players.name(seat)
        return Button {
            draft = s.players.edit(seat)
            editingName = true
        } label: {
            VStack(spacing: 1) {
                Text(verbatim: name)
                Text("\(game.scores[seat])").monospacedDigit()
            }
            .padding(.horizontal, 4)
            .frame(maxWidth: .infinity, minHeight: 44)
            .background(active ? Color.tealGame : Color.white, in: RoundedRectangle(cornerRadius: 12))
            .foregroundStyle(active ? Color.white : Color.ink)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(name), \(game.scores[seat]) נקודות")
        .accessibilityHint("שינוי שם השחקן")
        .accessibilityAddTraits(active ? .isSelected : [])
    }

    private func status(_ game: LocalMemoryMatch) -> String {
        guard game.complete else { return "תור \(s.players.name(game.turn))" }
        let final = s.next == nil
        let leaders = game.winners
        guard leaders.count == 1 else { return final ? "תיקו!" : "שוויון בנקודות" }
        let name = s.players.name(leaders[0])
        return final ? "\(name) ניצח!" : "\(name) מוביל"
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
        let subject = game.deck[i]
        let known = game.visible(i)
        let name = subject.crop.name
        return Button {
            if game.matched.contains(i) { opened = subject.scene }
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
                        if let picture = pictures[subject.id] {
                            Image(uiImage: picture).resizable().scaledToFit()
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                        }
                        Text(name).font(.perek(fixed: height < 85 ? 14 : 18, .bold))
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
        .buttonStyle(AnswerStyle(preview: known ? { s.reader.preview(name) } : nil))
        .disabled(game.second != nil || game.first == i)
        .accessibilityLabel(known ? name : "קלף \(i + 1)")
    }
}
