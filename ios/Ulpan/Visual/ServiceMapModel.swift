import CoreGraphics
import Foundation

/// The regions of one service. Points are in board units, from the physical top left.
struct ServiceMap: Decodable, Sendable {
    struct Station: Decodable, Sendable {
        let name: String
        private let at: [CGFloat]
        var point: CGPoint { CGPoint(x: at[0], y: at[1]) }
    }

    struct Piece: Decodable, Sendable {
        let name: String
        private let label: [CGFloat]
        private let outline: [CGFloat]
        let stations: [Station]

        var center: CGPoint { CGPoint(x: label[0], y: label[1]) }
        var points: [CGPoint] { stride(from: 0, to: outline.count, by: 2).map { CGPoint(x: outline[$0], y: outline[$0 + 1]) } }
        var path: CGPath {
            let path = CGMutablePath()
            path.addLines(between: points)
            path.closeSubpath()
            return path
        }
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
        static let size = CGSize(width: 360, height: 490)
        /// What to do on the puzzle, and with the stations after it.
        let puzzle, stations: String
        let pieces: [Piece]
        let lens: Lens?

        func zoom(at point: CGPoint) -> CGFloat { lens.map { $0.frame.contains(point) ? $0.zoom : 1 } ?? 1 }

        /// The place on the map under a point of the board, which may be seen through the lens.
        func mapPoint(_ point: CGPoint) -> CGPoint {
            guard let lens, lens.frame.contains(point) else { return point }
            return lens.source(point)
        }

        /// Towns that lie inside another region come last, and win.
        func region(at point: CGPoint) -> Int? {
            let at = mapPoint(point)
            return pieces.lastIndex { $0.path.contains(at) }
        }
    }

    let country: Board
    /// The divisions of a large region, for the services that have them.
    let districts: [Board]
    /// The same country with more stations, for the older levels.
    let more: [Board]?

    var boards: [Board] { [country] + districts + (more ?? []) }
    var vocabulary: [String] {
        boards.flatMap { [$0.puzzle, $0.stations] + $0.pieces.flatMap { [$0.name] + $0.stations.map(\.name) } }
    }

    /// The map of a card has its id without the ending.
    static func map(for lesson: Lesson) -> ServiceMap? {
        lesson.id.hasSuffix("_MAP") ? all[String(lesson.id.dropLast(4))] : nil
    }

    static let all: [String: ServiceMap] = {
        guard let url = Bundle.main.url(forResource: "service_regions", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let maps = try? JSONDecoder().decode([String: ServiceMap].self, from: data) else {
            preconditionFailure("Missing service maps")
        }
        return maps
    }()

    /// The whole country first. Where a service divides its large regions, the older levels go on
    /// to one or two of them and put the stations there. Otherwise the stations go on the country,
    /// and the older levels get its other stations too.
    func deal(_ level: Level) -> [MapRound] {
        var rounds = [MapRound(puzzle: country, level: level)]
        let parts = level == .little ? [] : Array(districts.shuffled().prefix(level == .teen ? 2 : 1))
        if parts.isEmpty { rounds.append(MapRound(stations: country, level: level)) }
        for part in parts {
            rounds.append(MapRound(puzzle: part, level: level))
            rounds.append(MapRound(stations: part, level: level))
        }
        if level != .little {
            for board in more ?? [] { rounds.append(MapRound(stations: board, level: level)) }
        }
        return rounds
    }
}

/// One board of a deal. Keep in sync with Kotlin and the website.
struct MapRound {
    struct Card { let name: String; let region: Int; var at: CGPoint? }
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
    var hand: [Int] { Array(cards.indices.filter { !placed.contains($0) }.prefix(Self.handSize)) }

    init(puzzle board: ServiceMap.Board, level: Level) {
        let order = board.pieces.indices.shuffled()
        let count = level == .little ? min(6, order.count) : order.count
        self.board = board
        question = board.puzzle
        isPuzzle = true
        cards = order.prefix(count).map { Card(name: board.pieces[$0].name, region: $0) }
        ready = Set(order.dropFirst(count))
        outlined = level != .teen
        dots = false
    }

    init(stations board: ServiceMap.Board, level: Level) {
        // Take one station of every region before a second one of any.
        let rows = board.pieces.enumerated().map { region, piece in
            piece.stations.shuffled().map { Card(name: $0.name, region: region, at: $0.point) }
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
        guard cards.indices.contains(card), !placed.contains(card), board.pieces.indices.contains(region) else { return .ignore }
        guard cards[card].region == region else { return .retry }
        placed.append(card)
        return placed.count == cards.count ? .solved : .placed
    }
}
