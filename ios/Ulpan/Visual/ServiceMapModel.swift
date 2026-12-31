import CoreGraphics
import Foundation

/// The regions of one service. Points are in board units, from the physical top left.
struct ServiceMap: Decodable, Sendable {
    struct Station: Decodable, Sendable {
        let name: String
        /// A country has a shape for its card, in a square of 100 units.
        let shape: [[CGFloat]]?
        private let at: [CGFloat]
        var point: CGPoint { CGPoint(x: at[0], y: at[1]) }
    }

    struct Piece: Decodable, Sendable {
        let name: String
        private let label: [CGFloat]
        private let outline: [CGFloat]
        /// More outlines: islands, and holes for a country within this one.
        private let islands: [[CGFloat]]?
        let stations: [Station]
        /// Too small for a loose piece, so it is on the map from the start.
        private let fixed: Bool?
        var isFixed: Bool { fixed ?? false }

        var center: CGPoint { CGPoint(x: label[0], y: label[1]) }
        var points: [CGPoint] { ServiceMap.points(outline) }
        var path: CGPath { ServiceMap.path([outline] + (islands ?? [])) }
    }

    static func points(_ ring: [CGFloat]) -> [CGPoint] {
        stride(from: 0, to: ring.count, by: 2).map { CGPoint(x: ring[$0], y: ring[$0 + 1]) }
    }

    /// Fill it by the even-odd rule, for the holes.
    static func path(_ rings: [[CGFloat]]) -> CGPath {
        let path = CGMutablePath()
        for ring in rings {
            path.addLines(between: points(ring))
            path.closeSubpath()
        }
        return path
    }

    /// An enlarged window over the sea, for the small regions of the center.
    struct Lens: Decodable, Sendable {
        let x, y, w, h, zoom, dx, dy: CGFloat
        var frame: CGRect { CGRect(x: x, y: y, width: w, height: h) }
        func source(_ point: CGPoint) -> CGPoint { CGPoint(x: (point.x - dx) / zoom, y: (point.y - dy) / zoom) }

        /// Whether a name fits in the lens. It is then written there, and not on the small map.
        func fits(_ name: String, at point: CGPoint) -> Bool {
            let from = source(frame.origin), side = CGFloat(name.count)
            return CGRect(x: from.x, y: from.y, width: w / zoom, height: h / zoom)
                .contains(CGRect(x: point.x - side, y: point.y - 2, width: 2 * side, height: 4))
        }
    }

    struct Board: Decodable, Sendable {
        /// What to do on the puzzle, and with the stations after it, if there are any.
        let puzzle, stations: String
        let pieces: [Piece]
        let lens: Lens?
        /// The width and height of a board of the world. Other boards share one size.
        private let size: [CGFloat]?
        /// Land without a name, behind the pieces.
        let land: [[CGFloat]]?
        /// The sea beside an inland board, behind the pieces.
        let sea: [[CGFloat]]?

        var width: CGFloat { size?[0] ?? 360 }
        var height: CGFloat { size?[1] ?? 490 }
        /// Whether the board is a part of the country, with land around it and not sea.
        var inland: Bool { lens == nil && size == nil }

        /// The map of the world, or of a continent.
        var world: Bool { size != nil }

        func zoom(at point: CGPoint) -> CGFloat { lens.map { $0.frame.contains(point) ? $0.zoom : 1 } ?? 1 }

        /// The place on the map under a point of the board, which may be seen through the lens.
        func mapPoint(_ point: CGPoint) -> CGPoint {
            guard let lens, lens.frame.contains(point) else { return point }
            return lens.source(point)
        }

        /// Towns that lie inside another region come last, and win.
        func region(at point: CGPoint) -> Int? {
            let at = mapPoint(point)
            return pieces.lastIndex { $0.path.contains(at, using: .evenOdd) }
        }
    }

    let country: Board
    /// The divisions of a large region, for the services that have them.
    let districts: [Board]
    /// The same country with more stations, for the older levels.
    let more: [Board]?

    var boards: [Board] { [country] + districts + (more ?? []) }
    var vocabulary: [String] {
        boards.flatMap { [$0.puzzle, $0.stations].filter { !$0.isEmpty } + $0.pieces.flatMap { [$0.name] + $0.stations.map(\.name) } }
    }

    /// The map of a card has its id without the ending.
    static func map(for lesson: Lesson) -> ServiceMap? {
        lesson.id == "CONTINENTS" ? world : lesson.id.hasSuffix("_MAP") ? all[String(lesson.id.dropLast(4))] : nil
    }

    static let all = load("service_regions")
    static let world = load("world_regions")["CONTINENTS"]!

    private static func load(_ file: String) -> [String: ServiceMap] {
        guard let url = Bundle.main.url(forResource: file, withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let maps = try? JSONDecoder().decode([String: ServiceMap].self, from: data) else {
            preconditionFailure("Missing service maps")
        }
        return maps
    }

    /// How many large regions a deal goes on to.
    static func partCount(_ level: Level) -> Int { level == .little ? 0 : level == .teen ? 2 : 1 }

    /// The whole country first. Where a service divides its large regions, the older levels go on
    /// to one or two of them and put the stations there. Otherwise the stations go on the country,
    /// and the older levels get its other stations too. The countries always go on the world,
    /// and the older levels go on to build one or two of the continents.
    func deal(_ level: Level, parts chosen: [Board]? = nil) -> [MapRound] {
        var rounds = [MapRound(puzzle: country, level: level)]
        let parts = chosen ?? Array(districts.shuffled().prefix(Self.partCount(level)))
        if parts.allSatisfy({ $0.stations.isEmpty }) { rounds.append(MapRound(stations: country, level: level)) }
        for part in parts {
            rounds.append(MapRound(puzzle: part, level: level))
            if !part.stations.isEmpty { rounds.append(MapRound(stations: part, level: level)) }
        }
        if level != .little {
            for board in more ?? [] { rounds.append(MapRound(stations: board, level: level)) }
        }
        return rounds
    }
}

/// One board of a deal. Keep in sync with Kotlin and the website.
struct MapRound {
    struct Card { let name: String; let region: Int; var at: CGPoint?; var shape: [[CGFloat]]? }
    enum Result: Equatable { case ignore, retry, placed, solved }

    /// A piece snaps when its middle is this close to its place, in board units.
    static let snap: CGFloat = 20
    /// How many cards wait beside the map at once.
    static let handSize = 4

    let board: ServiceMap.Board
    let isPuzzle: Bool
    let question: String
    let cards: [Card]
    /// Regions that are on the map from the start.
    let ready: Set<Int>
    /// Whether the empty places are outlined, and whether the stations wait on the map.
    let outlined, dots: Bool
    private(set) var placed = [Int]()

    var signature: String { board.puzzle + cards.map(\.name).joined(separator: ",") }
    var hand: [Int] { slots.compactMap { $0 } }
    /// The cards beside the map. A new card takes the slot of the placed one, and the others stay where they are.
    var slots: [Int?] {
        func card(_ i: Int) -> Int? { cards.indices.contains(i) ? i : nil }
        var slots = (0..<Self.handSize).map(card)
        for (i, done) in placed.enumerated() {
            if let slot = slots.firstIndex(of: done) { slots[slot] = card(Self.handSize + i) }
        }
        return slots
    }

    init(puzzle board: ServiceMap.Board, level: Level) {
        let order = board.pieces.indices.filter { !board.pieces[$0].isFixed }.shuffled()
        // A continent has more countries than fit in one round. The others help to find the place.
        let most = board.stations.isEmpty ? (level == .big ? 8 : 12) : order.count
        let count = min(level == .little ? 6 : most, order.count)
        self.board = board
        question = board.puzzle
        isPuzzle = true
        cards = order.prefix(count).map { Card(name: board.pieces[$0].name, region: $0) }
        ready = Set(board.pieces.indices).subtracting(order.prefix(count))
        outlined = level != .teen
        dots = false
    }

    init(stations board: ServiceMap.Board, level: Level) {
        // Take one station of every region before a second one of any.
        let rows = board.pieces.enumerated().map { region, piece in
            piece.stations.shuffled().map { Card(name: $0.name, region: region, at: $0.point, shape: $0.shape) }
        }.shuffled()
        let depth = rows.map(\.count).max() ?? 0
        let all = (0..<depth).flatMap { i in rows.compactMap { i < $0.count ? $0[i] : nil } }
        self.board = board
        question = board.stations
        isPuzzle = false
        cards = all.prefix(level == .little ? 4 : level == .teen ? 8 : 6).shuffled()
        ready = Set(board.pieces.indices)
        outlined = true
        dots = level == .little
    }

    func shows(_ region: Int) -> Bool {
        ready.contains(region) || (isPuzzle && placed.contains { cards[$0].region == region })
    }

    /// Where a card lands. A puzzle piece snaps from nearby. Nothing happens in the sea
    /// or on a region that is already in place, so neither counts as a mistake.
    func landing(_ card: Int, at point: CGPoint) -> Int? {
        let region = cards[card].region, under = board.region(at: point)
        if !isPuzzle || under == region { return under }
        let at = board.mapPoint(point), home = board.pieces[region].center
        if hypot(at.x - home.x, at.y - home.y) * board.zoom(at: point) <= Self.snap { return region }
        return under.flatMap { shows($0) ? nil : $0 }
    }

    mutating func put(_ card: Int, on region: Int) -> Result {
        guard hand.contains(card), board.pieces.indices.contains(region) else { return .ignore }
        guard cards[card].region == region else { return .retry }
        placed.append(card)
        return placed.count == cards.count ? .solved : .placed
    }
}
