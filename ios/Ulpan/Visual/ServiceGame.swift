import SwiftUI

struct ServicePack: Decodable, Sendable {
    struct Rank: Decodable, Sendable { let name, art: String }
    /// The ranks run from the lowest to the highest.
    struct Track: Decodable, Sendable { let name: String, ranks: [Rank] }
    /// The look describes the insignia without naming its unit.
    struct Unit: Decodable, Sendable { let name, look, art: String }
    /// Where a figure wears an insignia, as fractions of the square picture.
    struct Wear: Decodable, Sendable {
        let figure: String
        let x, y, size: CGFloat
    }
    /// Berets, tags or pins that are worn in the same place.
    struct Insignia: Decodable, Sendable {
        let name, question: String
        let levels: [Int]
        let wear: Wear
        let units: [Unit]
    }
    struct Equipment: Decodable, Sendable { let name, icon, shelf: String }

    let tracks: [Track]
    let insignia: [Insignia]
    let equipment: [Equipment]

    var vocabulary: [String] {
        var labels = ServiceRound.Task.allCases.map(\.rawValue) + [WarehousePuzzle.depotQuestion]
        labels += tracks.flatMap { [$0.name] + $0.ranks.map(\.name) }
        labels += insignia.flatMap { [$0.name, $0.question] + $0.units.flatMap { [$0.name, $0.look] } }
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
    /// The questions about ranks. A set of insignia has its own question.
    enum Task: String, CaseIterable {
        case insignia = "התאימו לכל סמל את שם הדרגה"
        case order = "סדרו את הדרגות מהנמוכה לגבוהה"
    }

    struct Pair {
        let name, clue: String
        let badge: String
    }

    let question, heading: String
    /// Only the staircase of ranks has an order.
    let ordering: Bool
    let wear: ServicePack.Wear?
    /// The first three pieces are the targets. The others are left over.
    let pieces: [Pair]
    var targets: ArraySlice<Pair> { pieces.prefix(3) }
    let cards: [Int]
    private(set) var placed = Set<Int>()

    var signature: String {
        targets.map(\.name).joined(separator: "|") + ":" + cards.description
    }

    /// The names of the tracks or the sets of insignia that a level plays, one in each deal.
    static func groups(_ lesson: Lesson, level: Level) -> [String] {
        let pack = ServicePack.pack(for: lesson)
        if lesson.id.hasSuffix("_RANKS") { return pack.tracks.map(\.name) }
        return pack.insignia.filter { $0.levels.contains(level.rawValue) }.map(\.name)
    }

    init(_ lesson: Lesson, level: Level, group: String? = nil) {
        let pack = ServicePack.pack(for: lesson)
        let teen = level == .teen
        let group = group ?? Self.groups(lesson, level: level).randomElement()!
        if lesson.id.hasSuffix("_RANKS") {
            question = (teen ? Task.order : .insignia).rawValue
            ordering = teen
            wear = nil
            let track = pack.tracks.first { $0.name == group }!
            heading = track.name
            // Only the numbered staircase uses the official order of the track.
            let drawn = track.ranks.indices.shuffled().prefix(3)
            pieces = (teen ? drawn.sorted() : Array(drawn)).enumerated().map { index, place in
                let rank = track.ranks[place]
                return Pair(name: rank.name, clue: Pairs.placeNames[index], badge: rank.art)
            }
        } else {
            let set = pack.insignia.first { $0.name == group }!
            question = set.question
            ordering = false
            wear = set.wear
            heading = set.name
            // Two insignia of the older players belong to nobody on the board.
            pieces = set.units.shuffled().prefix(teen ? 5 : 3).map { Pair(name: $0.name, clue: $0.look, badge: $0.art) }
        }
        var tray = pieces.indices.shuffled()
        if ordering && tray.elementsEqual(pieces.indices) { tray.swapAt(0, 1) }
        cards = tray
    }

    enum Result: Equatable { case ignore, retry, placed, solved }

    mutating func put(_ card: Int, at target: Int) -> Result {
        guard pieces.indices.contains(card), targets.indices.contains(target),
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
            // Both levels share the cycle, so a track or a set comes back after all the others.
            let group = DealHistory.pickSubjects(
                key: s.id, from: ServiceRound.groups(s.lesson, level: s.level), count: 1, id: { $0 }
            ).first
            deal = DealHistory.dealFresh(key: "\(s.id):\(s.level.rawValue)", signature: \.signature) {
                ServiceRound(s.lesson, level: s.level, group: group)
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

    private var hint: Int? {
        guard s.hint else { return nil }
        if let picked, round.targets.indices.contains(picked) { return picked }
        return round.targets.indices.first { !round.placed.contains($0) }
    }

    var body: some View {
        GeometryReader { area in
            let compact = area.size.height < 300
            let trayHeight = min(round.ordering ? 156 : 100, area.size.height * 0.33)
            VStack(spacing: 0) {
                Button { s.reader.preview(round.heading) } label: {
                    Text(round.heading).font(.perek(compact ? 16 : 21, .bold))
                        .lineLimit(1).minimumScaleFactor(0.65).foregroundStyle(.white)
                        .padding(.vertical, compact ? 2 : 6).padding(.horizontal, 18)
                        .background(Color.tealGame, in: Capsule())
                }.buttonStyle(.plain)
                HStack(alignment: .bottom, spacing: 8) {
                    ForEach(round.targets.indices.reversed(), id: \.self) { i in
                        target(i, compact: compact)
                            .padding(.top, round.ordering ? CGFloat(2 - i) * area.size.height * 0.045 : 0)
                    }
                }
                .padding(.top, compact ? 6 : 14)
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
            let instruction = round.ordering ? "מתחילים בדרגה הנמוכה ביותר" : "גררו כרטיס או לחצו על שני החלקים"
            s.begin(total: 1, question: round.question, source: instruction, hint: true, hintDuration: 5)
            s.onNumber = { i in
                guard round.cards.indices.contains(i) else { return }
                if let picked { place(picked, at: i) } else { pick(round.cards[i]) }
            }
        }
    }

    private func target(_ i: Int, compact: Bool) -> some View {
        let item = round.targets[i]
        let done = round.placed.contains(i)
        let lit = hint == i || over == i
        let shape = RoundedRectangle(cornerRadius: 16)
        let fill = done ? Color(hex: "D8F3DC") : Color(hex: s.lesson.fill)
        let face = VStack(spacing: 2) {
            if let wear = round.wear {
                figure(wear, badge: done ? item.badge : nil).frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if round.ordering {
                Text("\(i + 1)").font(.perek(compact ? 16 : 22, .bold)).foregroundStyle(.white)
                    .padding(.horizontal, 10).background(Color.tealGame, in: Capsule())
            } else {
                Art(item.badge).frame(maxHeight: .infinity)
            }
            Group {
                if round.wear != nil { label(item.name, size: compact ? 15 : 18) }
                else if done { cardFace(i) }
                else { Text("?").font(.perek(.title, .bold)).foregroundStyle(Color.tealGame) }
            }
            .frame(maxWidth: .infinity, maxHeight: round.ordering ? .infinity : (compact ? 36 : 80))
            .background(.white.opacity(0.82), in: RoundedRectangle(cornerRadius: 11))
        }
        .padding(compact ? 4 : 8).frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(fill, in: shape)
        .overlay(shape.strokeBorder(lit ? Color.orange : done ? Color.tealGame : Color(hex: s.lesson.edge),
                                    lineWidth: lit ? 4 : 2))

        return Group {
            if done {
                Button { s.reader.preview(item.name) } label: { face }
                    .buttonStyle(.plain).accessibilityLabel(round.wear == nil ? item.clue + ", " + item.name : item.name + ", " + item.clue)
            } else {
                Button { if let picked { place(picked, at: i) } } label: { face }
                    .buttonStyle(AnswerStyle(preview: { s.reader.preview(round.wear == nil ? String(i + 1) : item.name) }))
                    .modifier(Placed(space: "service") { frames[i] = $0 })
                    .accessibilityLabel(round.wear == nil ? item.clue : item.name)
            }
        }
        .accessibilityIdentifier("service-target-\(i)")
    }

    /// A person who wears the insignia once it was given to them.
    private func figure(_ wear: ServicePack.Wear, badge: String?) -> some View {
        Art(wear.figure).overlay {
            GeometryReader { area in
                if let badge {
                    Art(badge).frame(width: area.size.width * wear.size, height: area.size.height * wear.size)
                        .position(x: area.size.width * wear.x, y: area.size.height * wear.y)
                }
            }
        }
    }

    private func label(_ text: String, size: CGFloat, lines: Int = 3) -> some View {
        Text(text).font(.perek(size, .bold)).multilineTextAlignment(.center)
            .lineLimit(lines).minimumScaleFactor(0.65).foregroundStyle(Color.ink)
            .environment(\.layoutDirection, .rightToLeft)
    }

    private func cardFace(_ i: Int) -> some View {
        let item = round.pieces[i]
        return VStack(spacing: 1) {
            if round.ordering || round.wear != nil { Art(item.badge) }
            if round.wear == nil { label(item.name, size: 19).layoutPriority(1) }
        }
    }

    private func tray(height: CGFloat) -> some View {
        PrayerHand(s: s, cards: round.cards, height: height, narrow: round.cards.count, words: round.wear == nil, space: "service",
                   name: spoken, shown: { !round.placed.contains($0) },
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
        s.reader.preview(spoken(card))
    }

    /// An insignia is described on the way, because its unit is the answer.
    private func spoken(_ card: Int) -> String {
        round.wear == nil ? round.pieces[card].name : round.pieces[card].clue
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
