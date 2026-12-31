import SwiftUI

/// What the people of one service wear. Only the IDF and the police have it.
struct Uniform: Decodable, Sendable {
    /// The middle, the size and the turn of a place, in parts of the figure.
    struct Spot: Decodable, Sendable {
        let x, y, width, height, turn: CGFloat
        init(from decoder: Decoder) throws {
            var list = try decoder.unkeyedContainer()
            x = try list.decode(CGFloat.self)
            y = try list.decode(CGFloat.self)
            width = try list.decode(CGFloat.self)
            height = try list.decode(CGFloat.self)
            turn = try list.decode(CGFloat.self)
        }
    }
    struct Worn: Decodable, Sendable { let spot, art: String }
    /// What has no pictures comes from a kit.
    struct Place: Decodable, Sendable {
        let name, spot: String
        let arts: [String]?
    }
    struct Piece: Decodable, Sendable { let spot, look, art: String }
    /// What one unit wears. The first item is the beret.
    struct Kit: Decodable, Sendable {
        let name, question, cloth: String
        let items: [Piece]
        /// The air force and the navy have officer ranks in their own colors.
        let ranks: [String]?
    }

    let question, cloth: String
    let mixed: String?
    let places: [Place]
    let kits: [Kit]
    /// Ranks are worn on both shoulders.
    let spots: [String: [Spot]]
    /// The left, the top, the width and the height of the part of the figure that is shown.
    let views: [String: [CGFloat]]

    var vocabulary: [String] {
        [question] + [mixed].compactMap { $0 } + places.map(\.name) + kits.flatMap { [$0.name, $0.question] + $0.items.map(\.look) }
    }
}

struct UniformRound {
    /// On the first stage an item goes to its place on the uniform. Later it goes to the person who wears it.
    enum Stage { case places, dress, line, mixed }

    struct Item: Equatable {
        /// What is read, which never names the unit.
        let label, spot, art: String
        /// The place or the person that it belongs to. It is missing when nobody here wears it.
        var home: Int?
    }

    struct Figure {
        let art: String
        var name: String?
        var worn: Uniform.Worn?
    }

    static let people = 3

    let stage: Stage
    let question, view: String
    let figures: [Figure]
    let items: [Item]
    private(set) var placed = Set<Int>()

    init(stage: Stage, question: String, view: String, figures: [Figure], items: [Item]) {
        self.stage = stage
        self.question = question
        self.view = view
        self.figures = figures
        self.items = items
    }

    var targets: Int { stage == .places ? items.count : figures.count }
    var signature: String { question + figures.compactMap(\.name).joined(separator: "|") + ":" + items.map(\.art).joined(separator: "|") }

    enum Result: Equatable { case ignore, retry, placed, solved }

    mutating func put(_ card: Int, at target: Int) -> Result {
        guard items.indices.contains(card), !placed.contains(card), (0..<targets).contains(target) else { return .ignore }
        guard items[card].home == target else { return .retry }
        placed.insert(card)
        return items.indices.allSatisfy { placed.contains($0) || items[$0].home == nil } ? .solved : .placed
    }

    func dressed(_ figure: Int) -> Bool {
        items.indices.allSatisfy { placed.contains($0) || items[$0].home != figure }
    }

    static func sets(_ pack: ServicePack, level: Level) -> [ServicePack.Insignia] {
        pack.insignia.filter { $0.levels.contains(level.rawValue) }
    }

    /// The unit on parade is this many steps after the dressed one, so it also comes back only after all the others.
    private static let stride = Int.random(in: 0..<Int(Int32.max))

    /// The unit of the first stage, which is never the dressed one.
    static func parade(_ kits: [Uniform.Kit], own: Uniform.Kit) -> Uniform.Kit? {
        guard kits.count > 1, let place = kits.firstIndex(where: { $0.name == own.name }) else { return nil }
        return kits[(place + 1 + stride % (kits.count - 1)) % kits.count]
    }

    static func deal(_ pack: ServicePack, level: Level, set: ServicePack.Insignia? = nil, kit: Uniform.Kit? = nil) -> [UniformRound] {
        guard let uniform = pack.uniform else { preconditionFailure("A service without uniforms") }
        let teen = level == .teen
        let set = set ?? sets(pack, level: level).randomElement()!
        let own = kit ?? uniform.kits.randomElement()
        let others = uniform.kits.filter { $0.name != own?.name }.shuffled()
        func faces() -> [Int] { Array(0..<people).shuffled() }
        func figure(_ cloth: String, _ face: Int) -> String { "figure_\(cloth)_\(face)" }
        func item(_ piece: Uniform.Piece, home: Int? = nil) -> Item { Item(label: piece.look, spot: piece.spot, art: piece.art, home: home) }

        let parade = own.flatMap { Self.parade(uniform.kits, own: $0) }
        var places = uniform.places.compactMap { place -> Item? in
            let arts = place.spot == "rank" ? parade?.ranks ?? place.arts : place.arts
            let art = arts?.randomElement() ?? parade?.items.first { $0.spot == place.spot }?.art
            return art.map { Item(label: place.name, spot: place.spot, art: $0) }
        }.shuffled()
        for i in places.indices { places[i].home = i }
        var rounds = [UniformRound(stage: .places, question: uniform.question, view: "whole",
                                   figures: [Figure(art: figure(parade?.cloth ?? uniform.cloth, faces()[0]))], items: places)]

        if let own {
            // Every distractor competes with something that the unit does wear.
            var rivals = [Uniform.Piece]()
            let pool = others.flatMap(\.items)
            while rivals.count < (teen ? 6 - own.items.count : 2) {
                let spot = own.items[rivals.count % own.items.count].spot
                let taken = (own.items + rivals).map(\.art)
                guard let rival = pool.first(where: { $0.spot == spot && !taken.contains($0.art) }) else { break }
                rivals.append(rival)
            }
            rounds.append(UniformRound(stage: .dress, question: own.question, view: "whole", figures: [Figure(art: figure(own.cloth, faces()[0]))],
                                       items: (own.items.map { item($0, home: 0) } + rivals.map { item($0) }).shuffled()))
        }

        // Two insignia of the older players belong to nobody in the line.
        let units = set.units.shuffled()
        for line in 0..<(uniform.kits.isEmpty ? 2 : 1) {
            let turn = Array(units.dropFirst(line * people) + units.prefix(line * people)), face = faces()
            rounds.append(UniformRound(
                stage: .line, question: set.question, view: set.view,
                figures: turn.prefix(people).enumerated().map { i, unit in
                    Figure(art: figure(unit.cloth ?? set.cloth, face[i]), name: unit.name, worn: set.worn)
                },
                items: turn.prefix(teen ? 5 : people).enumerated().map { i, unit in
                    Item(label: unit.look, spot: set.spot, art: unit.art, home: i < people ? i : nil)
                }.shuffled()))
        }

        if teen, let question = uniform.mixed {
            // Two units with the same beret could swap it, so each beret appears once.
            var trio = [Uniform.Kit]()
            for kit in others where trio.count < people && !trio.contains(where: { $0.items[0].art == kit.items[0].art }) { trio.append(kit) }
            let face = faces()
            rounds.append(UniformRound(
                stage: .mixed, question: question, view: "half",
                figures: trio.enumerated().map { i, kit in Figure(art: figure(kit.cloth, face[i]), name: kit.name) },
                items: trio.enumerated().flatMap { home, kit in kit.items.prefix(2).map { item($0, home: home) } }.shuffled()))
        }
        return rounds
    }
}

struct UniformGame: View {
    @ObservedObject var s: GameSession
    @State private var rounds = [UniformRound]()

    var body: some View {
        let pack = ServicePack.pack(for: s.lesson)
        ZStack {
            if rounds.indices.contains(s.stage), let uniform = pack.uniform {
                UniformBoard(s: s, uniform: uniform, round: rounds[s.stage], total: rounds.count).id(s.stage)
            }
        }
        .onAppear {
            guard rounds.isEmpty, let uniform = pack.uniform else { return }
            // Both levels share the cycles, so a set or a unit comes back after all the others.
            let set = DealHistory.pickSubjects(key: s.id, from: UniformRound.sets(pack, level: s.level), count: 1, id: \.name).first
            let kit = DealHistory.pickSubjects(key: s.id + ":kits", from: uniform.kits, count: 1, id: \.name).first
            rounds = DealHistory.dealRounds(key: "\(s.id):\(s.level.rawValue)", signature: \.signature) {
                UniformRound.deal(pack, level: s.level, set: set, kit: kit)
            }
        }
    }
}

private struct UniformBoard: View {
    @ObservedObject var s: GameSession
    let uniform: Uniform
    @State var round: UniformRound
    let total: Int
    @State private var picked: Int?
    @State private var over: Int?
    @State private var missed: Int?
    @State private var shake: CGFloat = 0
    /// The second shoulder of the ranks is the same target.
    @State private var frames = [Int: CGRect]()
    private static let twin = 100

    private var places: Bool { round.stage == .places }
    private var view: CGRect {
        let part = uniform.views[round.view] ?? [0, 0, 1, 1]
        return CGRect(x: part[0], y: part[1], width: part[2], height: part[3])
    }
    /// Small insignia need wide cards. Only the first stage has a large figure and no room for two rows.
    private var columns: Int { places ? round.items.count : min(round.items.count, 3) }
    private var hint: Int? {
        guard s.hint, !s.solved else { return nil }
        if let picked, round.items[picked].home != nil { return picked }
        return round.items.indices.first { !round.placed.contains($0) && round.items[$0].home != nil }
    }

    var body: some View {
        GeometryReader { area in
            let rows: CGFloat = round.items.count > columns && area.size.width <= 620 ? 2 : 1
            let tray = min(round.items.count > columns ? 76 : 92, area.size.height * 0.36 / rows)
            let used = s.solved ? 0 : tray * rows + 8 * (rows - 1) + 12
            VStack(spacing: 12) {
                people(in: CGSize(width: area.size.width, height: max(60, area.size.height - used)))
                if !s.solved { hand(height: tray) }
            }
            .frame(width: area.size.width, height: area.size.height)
            .coordinateSpace(name: "uniform")
        }
        .environment(\.layoutDirection, .leftToRight)
        .frame(maxWidth: 860, maxHeight: 720)
        .onAppear {
            s.begin(total: total, question: round.question,
                    source: places ? "גררו כל דבר למקומו על המדים, או געו בו ואז במקום" : "גררו כל דבר למי שעונד אותו, או געו בשניהם",
                    hint: true, hintDuration: 5, foundation: places)
            s.onNumber = { i in
                if let picked { place(picked, at: i) } else if round.items.indices.contains(i) { pick(i) }
            }
        }
    }

    private func people(in size: CGSize) -> some View {
        let count = CGFloat(round.figures.count), label: CGFloat = round.figures[0].name == nil ? 0 : 48
        let ratio = view.width * 400 / (view.height * 440)
        let width = min((size.width - 8 * (count - 1)) / count, (size.height - label) * ratio, count > 1 ? 260 : 520)
        return HStack(spacing: 8) {
            ForEach(round.figures.indices.reversed(), id: \.self) { i in
                stand(i, CGSize(width: width, height: width / ratio), label: label)
            }
        }
    }

    @ViewBuilder
    private func stand(_ i: Int, _ size: CGSize, label: CGFloat) -> some View {
        let figure = round.figures[i], done = !places && (s.solved || round.dressed(i)), lit = !places && !done && over == i
        let shape = RoundedRectangle(cornerRadius: 18)
        let sky = LinearGradient(colors: [Color(hex: "E2F0F4"), Color(hex: "F7F1DF"), Color(hex: "E6D9B8")], startPoint: .top, endPoint: .bottom)
        let face = VStack(spacing: 0) {
            scene(i, figure, size)
            if let name = figure.name {
                Text(name).font(.perek(17, .bold)).multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.6)
                    .foregroundStyle(Color.tealGame).environment(\.layoutDirection, .rightToLeft)
                    .padding(.horizontal, 4).frame(width: size.width, height: label).background(Color(hex: "FFFDF6"))
            }
        }
        .background(sky).clipShape(shape)
        .overlay(shape.strokeBorder(lit ? Color.orange : done ? Color.tealGame : Color(hex: "C9B98F"), lineWidth: lit ? 4 : 2))
        if places {
            face
        } else if done {
            Button { read(figure.name) } label: { face }
                .buttonStyle(.plain).accessibilityLabel(figure.name ?? "החייל").accessibilityIdentifier("uniform-figure-\(i)")
        } else {
            Button { if let picked { place(picked, at: i) } } label: { face }
                .buttonStyle(AnswerStyle(preview: { read(figure.name) }))
                .modifier(Placed(space: "uniform") { frames[i] = $0 })
                .accessibilityLabel(figure.name ?? "החייל").accessibilityIdentifier("uniform-figure-\(i)")
        }
    }

    private func read(_ name: String?) {
        if let name { s.reader.preview(name) }
    }

    /// A person in uniform, cut to the view of the stage.
    private func scene(_ index: Int, _ figure: UniformRound.Figure, _ size: CGSize) -> some View {
        let whole = CGSize(width: size.width / view.width, height: size.height / view.height)
        func middle(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: (x - view.minX) * whole.width, y: (y - view.minY) * whole.height) }
        func worn(_ art: String, _ spot: Uniform.Spot) -> some View {
            Art(art).frame(width: spot.width * whole.width, height: spot.height * whole.height)
                .rotationEffect(.degrees(spot.turn)).position(middle(spot.x, spot.y)).allowsHitTesting(false)
        }
        let mine = round.items.indices.filter { round.items[$0].home != nil && (places || round.items[$0].home == index) }
        return ZStack {
            Art(figure.art).frame(width: whole.width, height: whole.height).position(middle(0.5, 0.5))
            if let under = figure.worn, let spot = uniform.spots[under.spot]?.first { worn(under.art, spot) }
            ForEach(mine, id: \.self) { i in
                let spots = uniform.spots[round.items[i].spot] ?? []
                ForEach(spots.indices, id: \.self) { side in
                    let spot = spots[side]
                    if round.placed.contains(i) {
                        worn(round.items[i].art, spot)
                    } else {
                        empty(i, lit: hint == i || (places && over == i))
                            .frame(width: spot.width * whole.width, height: spot.height * whole.height)
                            .rotationEffect(.degrees(spot.turn)).position(middle(spot.x, spot.y)).allowsHitTesting(false)
                        if places {
                            target(i, side: side)
                                .frame(width: max(spot.width * 0.85, 0.12) * whole.width, height: max(spot.height * 0.85, 0.1) * whole.height)
                                .modifier(Placed(space: "uniform") { frames[i + side * Self.twin] = $0 })
                                .position(middle(spot.x, spot.y))
                        }
                    }
                }
            }
        }
        .frame(width: size.width, height: size.height).clipped()
    }

    private func empty(_ i: Int, lit: Bool) -> some View {
        let shape = RoundedRectangle(cornerRadius: 10)
        return shape.fill(lit ? Color(hex: "FFD45A").opacity(0.45) : Color.white.opacity(0.22))
            .overlay(shape.stroke(Color(hex: "3D3A2C").opacity(0.5), lineWidth: lit ? 0 : 3.5))
            .overlay(shape.strokeBorder(lit ? Color.orange : Color(hex: "FFFDF4"), style: StrokeStyle(lineWidth: lit ? 4 : 2, dash: lit ? [] : [6, 4])))
    }

    /// The target stays level and is large enough for a finger.
    private func target(_ i: Int, side: Int) -> some View {
        Button { if let picked { place(picked, at: i) } } label: { Color.clear.contentShape(Rectangle()) }
            .buttonStyle(AnswerStyle(preview: { s.reader.preview(Pairs.placeNames[i]) }))
            .accessibilityLabel(Pairs.placeNames[i]).accessibilityHidden(side > 0)
            .accessibilityIdentifier(side == 0 ? "uniform-place-\(i)" : "")
    }

    private func hand(height: CGFloat) -> some View {
        PrayerHand(s: s, cards: Array(round.items.indices), height: height, narrow: columns, space: "uniform",
                   name: { round.items[$0].label }, shown: { !round.placed.contains($0) },
                   lit: { picked == $0 || hint == $0 }, shake: { missed == $0 ? shake : 0 },
                   hover: { over = $0.flatMap(under) },
                   drop: { card, point in if let i = under(point) { place(card, at: i) } },
                   tap: pick) { i in
            VStack(spacing: 1) {
                Art(round.items[i].art)
                if places {
                    Text(round.items[i].label).font(.perek(15, .bold)).multilineTextAlignment(.center).lineLimit(2).minimumScaleFactor(0.65)
                        .foregroundStyle(Color.ink).environment(\.layoutDirection, .rightToLeft).staysOnCard().layoutPriority(1)
                }
            }
        }
    }

    private func under(_ point: CGPoint) -> Int? {
        frames.first { key, frame in
            let i = key % Self.twin
            return frame.contains(point) && (places ? !round.placed.contains(i) : !round.dressed(i))
        }.map { $0.key % Self.twin }
    }

    private func pick(_ card: Int) {
        guard !s.solved, !round.placed.contains(card) else { return }
        s.dismissHint()
        picked = picked == card ? nil : card
        s.reader.preview(round.items[card].label)
    }

    private func place(_ card: Int, at i: Int) {
        guard !s.solved else { return }
        s.dismissHint()
        let name = places ? round.items[card].label : round.figures.indices.contains(i) ? round.figures[i].name : nil
        switch round.put(card, at: i) {
        case .ignore: return
        case .retry:
            missed = card
            shake = 1
            withAnimation(.linear(duration: 0.6)) { shake = 0 }
            s.answer(false)
        case .placed: read(name)
        case .solved: s.answer(true, completionName: name)
        }
        picked = nil
    }
}
