import SwiftUI

struct ServicePack: Decodable, Sendable {
    struct Rank: Decodable, Sendable { let name, art: String }
    /// The ranks run from the lowest to the highest.
    struct Track: Decodable, Sendable { let name: String, ranks: [Rank] }
    struct Unit: Decodable, Sendable { let name, role, parent: String }
    struct Equipment: Decodable, Sendable { let name, icon, shelf: String }

    let tracks: [Track]
    let units: [Unit]
    let equipment: [Equipment]

    var vocabulary: [String] {
        var labels = ServiceRound.Task.allCases.map(\.rawValue) + [WarehousePuzzle.depotQuestion]
        labels += tracks.flatMap { [$0.name] + $0.ranks.map(\.name) }
        labels += units.flatMap { [$0.name, $0.role, $0.parent] }
        labels += equipment.flatMap { [$0.name, $0.shelf] }
        return labels
    }

    static let all: [String: ServicePack] = {
        guard let url = Bundle.main.url(forResource: "services", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let packs = try? JSONDecoder().decode([String: ServicePack].self, from: data) else {
            preconditionFailure("Missing public service lessons")
        }
        return packs
    }()

    static func pack(for lesson: Lesson) -> ServicePack {
        guard let topic = lesson.topics.first, let pack = all[topic] else {
            preconditionFailure("Missing service for \(lesson.id)")
        }
        return pack
    }
}

struct ServiceRound {
    enum Task: String, CaseIterable {
        case insignia = "התאימו לכל סמל את שם הדרגה"
        case order = "סדרו את הדרגות מהנמוכה לגבוהה"
        case role = "התאימו כל יחידה לתפקיד שלה"
        case parent = "לאיזו מסגרת שייכת כל יחידה?"
    }

    struct Pair {
        let name, clue: String
        let badge: String?
    }

    let task: Task
    let heading: String
    let targets: [Pair]
    let cards: [Int]
    private(set) var placed = Set<Int>()

    var signature: String {
        targets.map(\.name).joined(separator: "|") + ":" + cards.description
    }

    init(_ lesson: Lesson, level: Level) {
        let pack = ServicePack.pack(for: lesson)
        let teen = level == .teen
        if lesson.id.hasSuffix("_RANKS") {
            task = teen ? .order : .insignia
            // Every rank opens the way to its own track, so long tracks come up more often.
            let track = pack.tracks.flatMap { track in track.ranks.map { _ in track } }.randomElement()!
            heading = track.name
            // Only the numbered staircase uses the official order of the track.
            let drawn = track.ranks.indices.shuffled().prefix(3)
            targets = (teen ? drawn.sorted() : Array(drawn)).enumerated().map { index, place in
                let rank = track.ranks[place]
                return Pair(name: rank.name, clue: Pairs.placeNames[index], badge: rank.art)
            }
        } else {
            task = teen ? .parent : .role
            heading = Catalog.shared.topics.first { $0.id == lesson.topics.first }!.name
            var seen = Set<String>()
            let units = pack.units.shuffled().filter { seen.insert(teen ? $0.parent : $0.role).inserted }
            targets = units.prefix(3).map { Pair(name: $0.name, clue: teen ? $0.parent : $0.role, badge: nil) }
        }
        var tray = targets.indices.shuffled()
        if task == .order && tray.elementsEqual(targets.indices) { tray.swapAt(0, 1) }
        cards = tray
    }

    enum Result: Equatable { case ignore, retry, placed, solved }

    mutating func put(_ card: Int, at target: Int) -> Result {
        guard targets.indices.contains(card), targets.indices.contains(target),
              !placed.contains(card), !placed.contains(target) else { return .ignore }
        guard card == target else { return .retry }
        placed.insert(card)
        return placed.count == targets.count ? .solved : .placed
    }
}

struct ServiceGame: View {
    @ObservedObject var s: GameSession
    @State private var deal: ServiceRound?

    var body: some View {
        ZStack {
            if let deal { ServiceChart(s: s, round: deal) }
        }
        .onAppear {
            guard deal == nil else { return }
            deal = DealHistory.dealFresh(key: "\(s.id):\(s.level.rawValue)", signature: \.signature) {
                ServiceRound(s.lesson, level: s.level)
            }
        }
    }
}

private struct ServiceChart: View {
    @ObservedObject var s: GameSession
    @State var round: ServiceRound
    @State private var picked: Int?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    @State private var frames = [Int: CGRect]()

    private var units: Bool { round.task == .role || round.task == .parent }
    private var hint: Int? {
        guard s.hint else { return nil }
        return picked ?? round.targets.indices.first { !round.placed.contains($0) }
    }

    var body: some View {
        GeometryReader { area in
            let compact = area.size.height < 300
            let trayHeight = min(round.task == .order ? 156 : 100, area.size.height * 0.33)
            VStack(spacing: 0) {
                Button { s.reader.preview(round.heading) } label: {
                    Text(round.heading).font(.perek(compact ? 16 : 21, .bold))
                        .lineLimit(1).minimumScaleFactor(0.65).foregroundStyle(.white)
                        .padding(.vertical, compact ? 2 : 6).padding(.horizontal, 18)
                        .background(Color.tealGame, in: Capsule())
                }.buttonStyle(.plain)
                if units { branches.frame(height: compact ? 11 : 26) }
                HStack(alignment: .bottom, spacing: 8) {
                    ForEach(round.targets.indices.reversed(), id: \.self) { i in
                        target(i, compact: compact)
                            .padding(.top, round.task == .order ? CGFloat(2 - i) * area.size.height * 0.045 : 0)
                    }
                }
                .padding(.top, units ? 0 : 6)
                if !s.solved {
                    tray(height: trayHeight).padding(.top, compact ? 6 : 18)
                }
            }
            .frame(width: area.size.width, height: area.size.height)
            .coordinateSpace(name: "service")
        }
        .environment(\.layoutDirection, .leftToRight)
        .frame(maxWidth: 820, maxHeight: 620)
        .onAppear {
            let instruction = round.task == .order ? "מתחילים בדרגה הנמוכה ביותר" : "גררו כרטיס או לחצו על שני החלקים"
            s.begin(total: 1, question: round.task.rawValue, source: instruction, hint: true, hintDuration: 5)
            s.onNumber = { i in
                guard round.cards.indices.contains(i) else { return }
                if let picked { place(picked, at: i) } else { pick(round.cards[i]) }
            }
        }
    }

    private var branches: some View {
        Canvas { context, size in
            var lines = Path()
            let center = size.width / 2, half = size.height / 2
            let inset = (size.width - 16) / 6
            lines.move(to: CGPoint(x: center, y: 0))
            lines.addLine(to: CGPoint(x: center, y: size.height))
            lines.move(to: CGPoint(x: inset, y: size.height))
            lines.addLine(to: CGPoint(x: inset, y: half))
            lines.addLine(to: CGPoint(x: size.width - inset, y: half))
            lines.addLine(to: CGPoint(x: size.width - inset, y: size.height))
            context.stroke(lines, with: .color(.tealGame), lineWidth: 3)
        }.accessibilityHidden(true)
    }

    private func target(_ i: Int, compact: Bool) -> some View {
        let item = round.targets[i]
        let done = round.placed.contains(i)
        let lit = hint == i || over == i
        let shape = RoundedRectangle(cornerRadius: 16)
        let fill = done ? Color(hex: "D8F3DC") : Color(hex: s.lesson.fill)
        let face = VStack(spacing: 2) {
            if units {
                label(item.clue, size: compact ? 15 : 18, lines: 5)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                Image(systemName: "arrow.down").font(.system(size: compact ? 12 : 19, weight: .bold))
                    .foregroundStyle(Color.tealGame)
            } else if round.task == .order {
                Text("\(i + 1)").font(.perek(compact ? 16 : 22, .bold)).foregroundStyle(.white)
                    .padding(.horizontal, 10).background(Color.tealGame, in: Capsule())
            } else if let badge = item.badge {
                Art(badge).frame(maxHeight: .infinity)
            }
            Group {
                if done { cardFace(i) }
                else { Text("?").font(.perek(.title, .bold)).foregroundStyle(Color.tealGame) }
            }
            .frame(maxWidth: .infinity, maxHeight: round.task == .order ? .infinity : (compact ? 36 : 80))
            .background(.white.opacity(0.82), in: RoundedRectangle(cornerRadius: 11))
        }
        .padding(compact ? 4 : 8).frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(fill, in: shape)
        .overlay(shape.strokeBorder(lit ? Color.orange : done ? Color.tealGame : Color(hex: s.lesson.edge),
                                    lineWidth: lit ? 4 : 2))

        return Group {
            if done {
                Button { s.reader.preview(item.name) } label: { face }
                    .buttonStyle(.plain).accessibilityLabel(item.clue + ", " + item.name)
            } else {
                Button { if let picked { place(picked, at: i) } } label: { face }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(units ? item.clue : String(i + 1)) }))
                    .modifier(Placed(space: "service") { frames[i] = $0 })
                    .accessibilityLabel(item.clue)
            }
        }
        .accessibilityIdentifier("service-target-\(i)")
    }

    private func label(_ text: String, size: CGFloat, lines: Int = 3) -> some View {
        Text(text).font(.perek(size, .bold)).multilineTextAlignment(.center)
            .lineLimit(lines).minimumScaleFactor(0.65).foregroundStyle(Color.ink)
            .environment(\.layoutDirection, .rightToLeft)
    }

    private func cardFace(_ i: Int) -> some View {
        let item = round.targets[i]
        return VStack(spacing: 1) {
            if round.task == .order, let badge = item.badge { Art(badge) }
            label(item.name, size: 19).layoutPriority(1)
        }
    }

    private func tray(height: CGFloat) -> some View {
        PrayerHand(s: s, cards: round.cards, height: height, narrow: 3, words: true, space: "service",
                   name: { round.targets[$0].name }, shown: { !round.placed.contains($0) },
                   lit: { picked == $0 || hint == $0 }, shake: { missed == $0 ? shake : 0 },
                   hover: { over = $0.flatMap(under) },
                   drop: { card, point in if let i = under(point) { place(card, at: i) } },
                   tap: pick, face: cardFace)
    }

    private func under(_ point: CGPoint) -> Int? {
        frames.first { !round.placed.contains($0.key) && $0.value.contains(point) }?.key
    }

    private func pick(_ card: Int) {
        guard !s.solved, !round.placed.contains(card) else { return }
        s.dismissHint()
        picked = picked == card ? nil : card
        s.reader.preview(round.targets[card].name)
    }

    private func place(_ card: Int, at i: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        switch round.put(card, at: i) {
        case .ignore: return
        case .retry:
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.6)) { shake = 0 }
            s.answer(false)
        case .placed: s.reader.preview(round.targets[card].name)
        case .solved: s.answer(true, completionName: round.targets[card].name)
        }
        picked = nil
    }
}
