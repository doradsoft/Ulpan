import Foundation

/// One step of a piece. `taken` is the square of a piece that leaves the board, or -1. A piece that `becomes` another one is changed.
struct BoardMove: Hashable {
    let from: Int, to: Int
    var taken = -1, becomes = 0
}

/// A board in the middle of a game. The pieces of the player are positive, and they go up. The other ones are negative. Keep in sync with Compose.
protocol BoardPosition: AnyObject {
    var side: Int { get }
    var cells: [Int] { get }
    /// Whether it is the turn of the player.
    var player: Bool { get }
    var moves: [BoardMove] { get }
    /// 1 when the player won, -1 when the player lost, 0 for a draw, and nil when the game goes on.
    var verdict: Int? { get }
    /// Whether a piece that can be taken must be taken.
    var mustTake: Bool { get }
    func after(_ move: BoardMove) -> any BoardPosition
    /// How good it is for the player.
    func worth() -> Int
}

/// Looks for good moves until its time is over.
struct BoardThinker {
    private static let win = 100_000
    private let end: UInt64

    init(seconds: Double) { end = DispatchTime.now().uptimeNanoseconds + UInt64(seconds * 1_000_000_000) }

    private var late: Bool { DispatchTime.now().uptimeNanoseconds > end }

    /// The best move, as far as `depth` turns are seen in time.
    func think(_ position: any BoardPosition, depth: Int) -> BoardMove? {
        var order = position.moves.shuffled()
        guard var best = order.first else { return nil }
        for deep in 1...max(1, depth) {
            var low = -Self.win * 2, high = Self.win * 2
            var scores = [BoardMove: Int]()
            for move in order {
                let score = search(position.after(move), deep - 1, low, high)
                if deep > 1, late { return best }
                scores[move] = score
                if position.player { low = max(low, score) } else { high = min(high, score) }
            }
            let sign = position.player ? 1 : -1
            // Equal moves keep their places.
            let ranked = order.enumerated().sorted { a, b in
                let first = (scores[a.element] ?? 0) * sign, second = (scores[b.element] ?? 0) * sign
                return first == second ? a.offset < b.offset : first > second
            }
            order = ranked.map(\.element)
            best = order[0]
            if abs(scores[best] ?? 0) > Self.win / 2 { break }
        }
        return best
    }

    /// Looks on after the last turn while pieces are taken, so that a trade is not stopped in its middle.
    private func search(_ position: any BoardPosition, _ depth: Int, _ low: Int, _ high: Int) -> Int {
        if let verdict = position.verdict { return verdict * (Self.win + depth) }
        let all = position.moves, player = position.player
        let takes = all.filter { $0.taken >= 0 }
        let quiet = depth <= 0 && (!position.mustTake || takes.isEmpty)
        var a = low, b = high
        var best = player ? -Self.win * 2 : Self.win * 2
        if quiet {
            best = position.worth()
            if depth <= -4 || takes.isEmpty || late { return best }
            if player { a = max(a, best) } else { b = min(b, best) }
        }
        let cells = position.cells
        let order = quiet ? takes.sorted { abs(cells[$0.taken]) > abs(cells[$1.taken]) } : takes + all.filter { $0.taken < 0 }
        for move in order {
            if a >= b { break }
            let score = search(position.after(move), depth - 1, a, b)
            if player {
                best = max(best, score)
                a = max(a, score)
            } else {
                best = min(best, score)
                b = min(b, score)
            }
            if late { break }
        }
        return best
    }

    /// A move that wins by force within `turns` turns of the player.
    static func mating(_ position: any BoardPosition, _ turns: Int) -> BoardMove? {
        position.moves.first { move in
            let after = position.after(move)
            if after.verdict == 1 { return true }
            guard turns > 1, after.verdict == nil else { return false }
            return after.moves.allSatisfy { reply in
                let next = after.after(reply)
                return next.verdict == nil && mating(next, turns - 1) != nil
            }
        }
    }
}

/// The pieces, by their numbers on the board.
enum ChessMan: Int, CaseIterable {
    case pawn = 1, knight, bishop, rook, queen, king

    var picture: String { "\(self)" }

    var name: String {
        switch self {
        case .pawn: "הרגלי: צעד קדימה, ואוכל באלכסון"
        case .knight: "הפרש: שניים ישר ואחד הצידה, בקפיצה"
        case .bishop: "הרץ: באלכסון, כמה שרוצים"
        case .rook: "הצריח: ישר, כמה שרוצים"
        case .queen: "המלכה: ישר או באלכסון, כמה שרוצים"
        case .king: "המלך: צעד אחד לכל כיוון"
        }
    }

    var price: Int {
        switch self {
        case .pawn: 100
        case .knight: 320
        case .bishop: 330
        case .rook: 500
        case .queen: 900
        case .king: 0
        }
    }
}

/// Chess with all its rules: castling, a pawn that is taken while it passes, promotion, check, mate and draws. `rights` has a bit for every
/// castling that is still allowed: of the player to the right and to the left, and then of the other side. A pawn can be taken on `passing`.
/// `quiet` counts moves without a pawn and without a capture. In a `race` there are only pawns, and the first one at the end wins.
final class ChessPosition: BoardPosition {
    static let start = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR"
    /// Boards with exactly one mate in one move.
    static let matesInOne: [String] = [
        "8/8/8/1p6/4Q3/8/k1K5/8", "8/8/8/1R6/1p6/4K2k/8/6R1", "8/5p2/8/8/1Q6/1K4B1/p7/3k4", "8/5p1K/2p5/8/8/8/2Q5/3N1k2", "5k2/5p2/8/4KN2/R7/8/5p2/8", "5K2/7R/8/1p6/8/5Q2/1r6/6k1",
        "5k2/R4p2/5P2/8/K7/4p3/8/8", "8/5K1k/3Q2p1/8/8/8/8/8", "7k/K4R2/8/5p2/8/2R5/8/8", "Q7/8/7p/8/6B1/2K1k3/3p4/8", "8/8/8/k1Kp4/2p5/8/2Q2N2/8", "8/1p6/8/7K/2R5/7k/6p1/4B3", "5k2/8/1p2K3/8/8/7Q/R2r4/8",
    ]
    /// Boards with exactly one move that mates in two.
    static let matesInTwo: [String] = [
        "8/8/8/k7/3KQ3/8/8/8", "8/8/6k1/1K6/8/8/5R2/4R3", "8/7K/3B4/7k/2Q5/8/p7/8", "8/7K/4Q3/7k/8/2p5/8/5N2", "r7/3K4/5k2/1R1Q3p/8/8/8/8", "5k2/8/8/R2p4/2R5/8/K5Pp/8",
        "k7/8/7Q/K7/8/8/8/8", "3RR3/8/1K6/8/2k5/8/8/8", "8/8/4Q3/k2K4/2B5/8/p7/8", "4Q3/8/k7/8/1K6/2N3p1/8/8", "8/2K3p1/8/5rk1/8/5R2/2Q5/8",
    ]
    private static let ways: [(Int, Int)] = [(0, 1), (1, 0), (0, -1), (-1, 0), (1, 1), (1, -1), (-1, 1), (-1, -1)]
    private static let jumps: [(Int, Int)] = [(1, 2), (2, 1), (-1, 2), (-2, 1), (1, -2), (2, -1), (-1, -2), (-2, -1)]

    let cells: [Int], player: Bool, rights: Int, passing: Int, quiet: Int, race: Bool
    var side: Int { 8 }
    var mustTake: Bool { false }
    private let own: Int

    init(_ cells: [Int], player: Bool = true, rights: Int = 0, passing: Int = -1, quiet: Int = 0, race: Bool = false) {
        self.cells = cells
        self.player = player
        self.rights = rights
        self.passing = passing
        self.quiet = quiet
        self.race = race
        own = player ? 1 : -1
    }

    /// From the notation that chess players use, with capitals for the player.
    convenience init(_ text: String, player: Bool = true, rights: Int = 0, race: Bool = false) {
        var cells = [Int]()
        for sign in text where sign != "/" {
            if let empty = sign.wholeNumberValue { cells += Array(repeating: 0, count: empty) } else {
                let man = (Array("pnbrqk").firstIndex(of: Character(sign.lowercased())) ?? 0) + 1
                cells.append(sign.isUppercase ? man : -man)
            }
        }
        self.init(cells, player: player, rights: rights, race: race)
    }

    private func king(_ sign: Int) -> Int? { cells.firstIndex(of: ChessMan.king.rawValue * sign) }

    /// Whether the pieces of `by`, 1 or -1, reach a square.
    private func reached(_ square: Int, by: Int) -> Bool {
        let x = square % 8, y = square / 8
        func at(_ a: Int, _ b: Int) -> Int { a >= 0 && a < 8 && b >= 0 && b < 8 ? cells[b * 8 + a] * by : 0 }
        // A pawn comes from below when it goes up.
        if at(x - 1, y + by) == 1 || at(x + 1, y + by) == 1 { return true }
        for jump in Self.jumps where at(x + jump.0, y + jump.1) == 2 { return true }
        for (i, way) in Self.ways.enumerated() {
            var a = x + way.0, b = y + way.1, step = 1
            while a >= 0, a < 8, b >= 0, b < 8 {
                let piece = cells[b * 8 + a] * by
                if piece != 0 {
                    if piece == 5 || piece == (i < 4 ? 4 : 3) || (step == 1 && piece == 6) { return true }
                    break
                }
                a += way.0
                b += way.1
                step += 1
            }
        }
        return false
    }

    /// The square of the king whose turn it is, when it is attacked.
    var check: Int? { king(own).flatMap { reached($0, by: -own) ? $0 : nil } }

    private func steps() -> [BoardMove] {
        var found = [BoardMove]()
        for from in 0..<64 {
            let piece = cells[from] * own
            if piece <= 0 { continue }
            let x = from % 8, y = from / 8
            func go(_ a: Int, _ b: Int) -> Bool {
                guard a >= 0, a < 8, b >= 0, b < 8 else { return false }
                let to = b * 8 + a, there = cells[to] * own
                if there <= 0 { found.append(BoardMove(from: from, to: to, taken: there < 0 ? to : -1)) }
                return there == 0
            }
            switch piece {
            case 1:
                let last = player ? 0 : 7, ahead = from - 8 * own
                guard ahead >= 0, ahead < 64 else { continue }
                func walk(_ to: Int, _ taken: Int) {
                    if to / 8 != last { found.append(BoardMove(from: from, to: to, taken: taken)) } else {
                        for man in race ? [5] : [5, 4, 3, 2] { found.append(BoardMove(from: from, to: to, taken: taken, becomes: man * own)) }
                    }
                }
                if cells[ahead] == 0 {
                    walk(ahead, -1)
                    if y == (player ? 6 : 1), cells[ahead - 8 * own] == 0 { found.append(BoardMove(from: from, to: ahead - 8 * own)) }
                }
                for a in [x - 1, x + 1] where a >= 0 && a < 8 {
                    let to = ahead - x + a
                    if cells[to] * own < 0 { walk(to, to) } else if to == passing { found.append(BoardMove(from: from, to: to, taken: to + 8 * own)) }
                }
            case 2:
                for jump in Self.jumps { _ = go(x + jump.0, y + jump.1) }
            case 6:
                for way in Self.ways { _ = go(x + way.0, y + way.1) }
                let allowed = player ? rights & 3 : rights >> 2, home = player ? 60 : 4
                if allowed != 0, from == home, !reached(home, by: -own) {
                    if allowed & 1 != 0, cells[home + 1] == 0, cells[home + 2] == 0, !reached(home + 1, by: -own) { found.append(BoardMove(from: home, to: home + 2)) }
                    if allowed & 2 != 0, cells[home - 1] == 0, cells[home - 2] == 0, cells[home - 3] == 0, !reached(home - 1, by: -own) { found.append(BoardMove(from: home, to: home - 2)) }
                }
            default:
                for way in piece == 4 ? Self.ways[0..<4] : piece == 3 ? Self.ways[4..<8] : Self.ways[0..<8] {
                    var step = 1
                    while go(x + way.0 * step, y + way.1 * step) { step += 1 }
                }
            }
        }
        return found
    }

    private func apply(_ move: BoardMove) -> ChessPosition {
        var next = cells
        let piece = next[move.from]
        if move.taken >= 0 { next[move.taken] = 0 }
        next[move.from] = 0
        next[move.to] = move.becomes != 0 ? move.becomes : piece
        if abs(piece) == 6, abs(move.to - move.from) == 2 {
            let right = move.to > move.from, corner = right ? move.to + 1 : move.to - 2
            next[right ? move.to - 1 : move.to + 1] = next[corner]
            next[corner] = 0
        }
        var left = rights
        for square in [move.from, move.to] {
            switch square {
            case 60: left &= 12
            case 63: left &= 14
            case 56: left &= 13
            case 4: left &= 3
            case 7: left &= 11
            case 0: left &= 7
            default: break
            }
        }
        let pawn = abs(piece) == 1
        return ChessPosition(next, player: !player, rights: left, passing: pawn && abs(move.to - move.from) == 16 ? (move.to + move.from) / 2 : -1,
                             quiet: pawn || move.taken >= 0 ? 0 : quiet + 1, race: race)
    }

    private(set) lazy var moves: [BoardMove] = {
        guard king(own) != nil else { return steps() }
        return steps().filter { move in
            let next = apply(move)
            guard let square = next.king(own) else { return false }
            return !next.reached(square, by: -own)
        }
    }()

    func after(_ move: BoardMove) -> any BoardPosition {
        let next = apply(move)
        // In a race, a side that cannot move lets the other one go on.
        return race && next.moves.isEmpty ? ChessPosition(next.cells, player: player, race: true) : next
    }

    var verdict: Int? {
        if race {
            if cells[0..<8].contains(where: { $0 > 0 }) { return 1 }
            if cells[56..<64].contains(where: { $0 < 0 }) { return -1 }
            return moves.isEmpty ? 0 : nil
        }
        if moves.isEmpty { return check == nil ? 0 : -own }
        let men = cells.filter { $0 != 0 && abs($0) != 6 }
        let few = men.isEmpty || (men.count == 1 && (abs(men[0]) == 2 || abs(men[0]) == 3))
        return quiet >= 100 || few ? 0 : nil
    }

    func worth() -> Int {
        var sum = 0
        for (square, piece) in cells.enumerated() where piece != 0 {
            let sign = piece > 0 ? 1 : -1, x = square % 8
            // How far it went from its own side.
            let y = piece > 0 ? 7 - square / 8 : square / 8
            let across = 7 - abs(2 * x - 7), middle = across + 7 - abs(2 * y - 7)
            let value: Int
            switch abs(piece) {
            case 1: value = 100 + (race ? y * y * 8 : y * 5 + across * 2)
            case 2, 3: value = (ChessMan(rawValue: abs(piece))?.price ?? 0) + middle * 4
            case 6: value = -y * 12
            default: value = (ChessMan(rawValue: abs(piece))?.price ?? 0) + middle
            }
            sum += sign * value
        }
        return sum
    }
}

/// Checkers as it is played in Israel. A man goes one step ahead, and jumps ahead, and in the same turn it may go on and jump back. A queen flies
/// over a whole diagonal and lands anywhere behind the piece that it takes. Whoever can take must take. 1 is a man and 2 is a queen, and `chain`
/// is a piece in the middle of its turn.
final class CheckersPosition: BoardPosition {
    private static let ways: [(Int, Int)] = [(1, 1), (1, -1), (-1, 1), (-1, -1)]

    let side: Int, cells: [Int], player: Bool, chain: Int, quiet: Int
    var mustTake: Bool { true }
    private let own: Int

    init(side: Int, _ cells: [Int], player: Bool = true, chain: Int = -1, quiet: Int = 0) {
        self.side = side
        self.cells = cells
        self.player = player
        self.chain = chain
        self.quiet = quiet
        own = player ? 1 : -1
    }

    private func inside(_ x: Int, _ y: Int) -> Bool { x >= 0 && x < side && y >= 0 && y < side }

    /// What a man becomes on the last row.
    private func crown(_ from: Int, _ to: Int) -> Int { abs(cells[from]) == 1 && to / side == (player ? 0 : side - 1) ? 2 * own : 0 }

    private func takes(_ from: Int) -> [BoardMove] {
        var found = [BoardMove]()
        let x = from % side, y = from / side, queen = abs(cells[from]) == 2
        for way in Self.ways where queen || chain == from || way.1 == -own {
            var over = -1
            for step in 1...side {
                let a = x + way.0 * step, b = y + way.1 * step
                guard inside(a, b) else { break }
                let here = b * side + a, piece = cells[here] * own
                if piece > 0 || (piece < 0 && over >= 0) { break }
                if piece < 0 { over = here } else if over >= 0 { found.append(BoardMove(from: from, to: here, taken: over, becomes: crown(from, here))) }
                if !queen && (over < 0 || step == 2) { break }
            }
        }
        return found
    }

    private func walks(_ from: Int) -> [BoardMove] {
        var found = [BoardMove]()
        let queen = abs(cells[from]) == 2
        for way in Self.ways where queen || way.1 == -own {
            for step in 1...(queen ? side : 1) {
                let a = from % side + way.0 * step, b = from / side + way.1 * step
                guard inside(a, b), cells[b * side + a] == 0 else { break }
                found.append(BoardMove(from: from, to: b * side + a, becomes: crown(from, b * side + a)))
            }
        }
        return found
    }

    private(set) lazy var moves: [BoardMove] = {
        if chain >= 0 { return takes(chain) }
        let mine = cells.indices.filter { cells[$0] * own > 0 }, taking = mine.flatMap { takes($0) }
        return taking.isEmpty ? mine.flatMap { walks($0) } : taking
    }()

    func step(_ move: BoardMove) -> CheckersPosition {
        var next = cells
        let man = abs(next[move.from]) == 1
        if move.taken >= 0 { next[move.taken] = 0 }
        next[move.to] = move.becomes != 0 ? move.becomes : next[move.from]
        next[move.from] = 0
        let calm = man || move.taken >= 0 ? 0 : quiet + 1
        if move.taken >= 0, move.becomes == 0 {
            let more = CheckersPosition(side: side, next, player: player, chain: move.to, quiet: calm)
            if !more.moves.isEmpty { return more }
        }
        return CheckersPosition(side: side, next, player: !player, quiet: calm)
    }

    func after(_ move: BoardMove) -> any BoardPosition { step(move) }

    var verdict: Int? { moves.isEmpty ? -own : quiet >= 30 ? 0 : nil }

    func worth() -> Int {
        var sum = 0
        for (square, piece) in cells.enumerated() where piece != 0 {
            let far = piece > 0 ? side - 1 - square / side : square / side
            sum += piece == 1 ? 100 + far * 4 : piece == -1 ? -100 - far * 4 : piece * 160
        }
        return sum
    }

    static func start(side: Int) -> CheckersPosition {
        let rows = side / 2 - 1
        return CheckersPosition(side: side, (0..<side * side).map { square in
            let y = square / side
            if (square % side + y) % 2 == 0 { return 0 }
            return y < rows ? -1 : y >= side - rows ? 1 : 0
        })
    }

    /// A board on which one piece can take all `count` others in one turn, but also goes astray.
    static func feast(_ count: Int) -> CheckersPosition {
        let dark = (0..<64).filter { ($0 % 8 + $0 / 8) % 2 == 1 }
        while true {
            var cells = Array(repeating: 0, count: 64)
            let queen = count > 2 && Bool.random()
            guard let from = dark.filter({ queen || $0 / 8 >= 4 }).randomElement() else { continue }
            cells[from] = queen ? 2 : 1
            let inner = dark.filter { $0 != from && (1...6).contains($0 % 8) && (1...6).contains($0 / 8) }
            for square in inner.shuffled().prefix(count) { cells[square] = -1 }
            let board = CheckersPosition(side: 8, cells)
            if feasting(board) != nil, count < 3 || board.astray() { return board }
        }
    }

    /// The next jump of a turn that takes everyone.
    static func feasting(_ board: CheckersPosition) -> BoardMove? {
        board.moves.first { move in
            guard move.taken >= 0 else { return false }
            let after = board.step(move)
            return !after.cells.contains { $0 < 0 } || (after.player && feasting(after) != nil)
        }
    }

    /// Whether a wrong jump can end the turn too early.
    private func astray() -> Bool {
        moves.contains { move in
            let next = step(move)
            return next.cells.contains { $0 < 0 } && (!next.player || next.astray())
        }
    }
}

/// `stars` are gathered by one piece. A `feast` is a turn that takes everyone. A mate has to come in time.
enum BoardAim: Int { case stars, feast, mateInOne, mateInTwo, race, game }

/// A game on a board, against the computer or alone. Whatever is legal can be played, and every move can be taken back.
struct BoardPlay {
    static let playChess = "משחקים שחמט נגד המחשב!", playCheckers = "משחקים דמקה נגד המחשב!", gatherStars = "אוספים את כל הכוכבים!", racePawns = "מביאים רגלי לשורה האחרונה!"
    static let mateInOne = "מט במהלך אחד!", mateInTwo = "מט בשני מהלכים!", eatAll = "אוכלים את כולם בתור אחד!"
    static let allStars = "כל הכוכבים שלכם!", youWon = "ניצחתם!", nobodyWon = "תיקו!", mate = "מט!", ateAll = "אכלתם את כולם!"
    static let computerWon = "המחשב ניצח", notYet = "עוד לא!", checked = "שח!"
    static let checkersMan = "הרגלי: צעד אחד באלכסון קדימה", checkersQueen = "המלכה: באלכסון, כמה שרוצים"

    /// After every move: the board, how it came, and what is still to be done.
    private struct Moment { let position: any BoardPosition, last: BoardMove?, stars: Set<Int>, turns: Int }

    let aim: BoardAim, chess: Bool
    /// How far the computer sees, and how often it plays without looking, out of a hundred.
    private let depth: Int, careless: Int
    private var moments: [Moment]

    init(_ aim: BoardAim, _ start: any BoardPosition, stars: Set<Int> = [], depth: Int = 2, careless: Int = 0) {
        self.aim = aim
        self.depth = depth
        self.careless = careless
        chess = start is ChessPosition
        moments = [Moment(position: start, last: nil, stars: stars, turns: 0)]
    }

    private var turns: Int { aim == .mateInOne ? 1 : aim == .mateInTwo ? 2 : 0 }
    private var current: Moment { moments[moments.count - 1] }
    var now: any BoardPosition { current.position }
    var first: any BoardPosition { moments[0].position }
    var stars: Set<Int> { current.stars }
    var last: BoardMove? { current.last }
    var made: Int { moments.count - 1 }
    var against: Bool { aim == .race || aim == .game }
    var check: Int? { (now as? ChessPosition)?.check }
    var signature: String { "\(aim.rawValue)\(first.cells)\(moments[0].stars.sorted())" }

    var question: String {
        switch aim {
        case .stars: Self.gatherStars
        case .feast: Self.eatAll
        case .mateInOne: Self.mateInOne
        case .mateInTwo: Self.mateInTwo
        case .race: Self.racePawns
        case .game: chess ? Self.playChess : Self.playCheckers
        }
    }
    var source: String {
        switch aim {
        case .stars: "לוחצים על הכלי, ורואים לאן הוא יכול ללכת"
        case .feast: "מדלגים מעל כלי אל משבצת פנויה, וממשיכים באותו כלי"
        case .mateInOne: "המלך מותקף, ואין לו לאן לברוח"
        case .mateInTwo: "מהלך, תשובה של המחשב, ומט"
        case .race: "הרגלי הולך ישר, ואוכל באלכסון"
        case .game: chess ? "לחיצה ארוכה על כלי מספרת איך הוא זז" : "כשאפשר לאכול חייבים לאכול, והמלכה רצה לאורך כל האלכסון"
        }
    }
    var done: String {
        if now.verdict == 0 { return Self.nobodyWon }
        switch aim {
        case .stars: return Self.allStars
        case .feast: return Self.ateAll
        case .mateInOne, .mateInTwo: return Self.mate
        case .race, .game: return won ? Self.youWon : Self.nobodyWon
        }
    }
    var miss: String { against ? Self.computerWon : Self.notYet }

    private var won: Bool {
        switch aim {
        case .stars: stars.isEmpty
        case .feast: !now.cells.contains { $0 < 0 }
        default: now.verdict == 1
        }
    }

    /// The computer won, or the turns are over. The moves can still be taken back.
    var lost: Bool {
        if aim == .stars { return false }
        if now.verdict == -1, !won { return true }
        if against || won { return false }
        return aim == .feast ? !now.player : current.turns >= turns || now.verdict == 0
    }

    /// The same board came for the third time.
    private var again: Bool { aim == .game && moments.filter { $0.position.player == now.player && $0.position.cells == now.cells }.count >= 3 }

    /// Makes a move of either side: true when the round is over, and false when it is lost.
    mutating func make(_ move: BoardMove) -> Bool? {
        let before = current
        var after = before.position.after(move)
        // Whoever gathers stars is alone, and is always next.
        if aim == .stars { after = ChessPosition(after.cells) }
        moments.append(Moment(position: after, last: move, stars: before.stars.subtracting([move.to]), turns: before.turns + (before.position.player && !after.player ? 1 : 0)))
        if won || (against && (after.verdict == 0 || again)) { return true }
        return lost ? false : nil
    }

    /// Takes back everything since the last turn of the player began.
    mutating func undo(all: Bool) {
        if all { moments = [moments[0]] } else if moments.count > 1 {
            moments.removeLast()
            while moments.count > 1, !now.player { moments.removeLast() }
        }
    }

    /// The move that the computer makes now.
    func reply(seconds: Double = 1.3) -> BoardMove? {
        if Int.random(in: 0..<100) < careless { return now.moves.randomElement() }
        return BoardThinker(seconds: seconds).think(now, depth: against ? depth : 3)
    }

    /// A good move for the player.
    func advice(seconds: Double = 1.3) -> BoardMove? {
        switch aim {
        case .stars: toStar()
        case .feast: (now as? CheckersPosition).flatMap { CheckersPosition.feasting($0) }
        case .mateInOne, .mateInTwo: BoardThinker.mating(now, turns - current.turns)
        case .race, .game: BoardThinker(seconds: seconds).think(now, depth: 3)
        }
    }

    /// The first step of the shortest way to a star.
    private func toStar() -> BoardMove? {
        func place(_ cells: [Int]) -> Int { cells.firstIndex { $0 != 0 } ?? 0 }
        var seen: Set<Int> = [place(now.cells)]
        var edge: [(BoardMove, ChessPosition)] = now.moves.map { ($0, ChessPosition(now.after($0).cells)) }
        while !edge.isEmpty {
            if let found = edge.first(where: { stars.contains(place($0.1.cells)) }) { return found.0 }
            var next = [(BoardMove, ChessPosition)]()
            for (first, board) in edge where seen.insert(place(board.cells)).inserted {
                for move in board.moves { next.append((first, ChessPosition(board.after(move).cells))) }
            }
            edge = next
        }
        return nil
    }

    func name(_ square: Int) -> String? {
        let piece = abs(now.cells[square])
        if piece == 0 { return nil }
        return chess ? ChessMan(rawValue: piece)?.name : piece == 2 ? Self.checkersQueen : Self.checkersMan
    }

    // MARK: Dealing

    private static func mates(_ boards: [String], _ aim: BoardAim) -> [BoardPlay] {
        boards.shuffled().prefix(2).map { text in
            // A board and its mirror image are not the same for the player.
            let mirrored = text.split(separator: "/").map { String($0.reversed()) }.joined(separator: "/")
            return BoardPlay(aim, ChessPosition(Bool.random() ? mirrored : text))
        }
    }

    private static func gathering(_ men: [ChessMan]) -> BoardPlay {
        let man = men.randomElement() ?? .rook, from = Int.random(in: 0..<64)
        var cells = Array(repeating: 0, count: 64)
        cells[from] = man.rawValue
        let free = (0..<64).filter { $0 != from && (man != .bishop || ($0 % 8 + $0 / 8 + from % 8 + from / 8) % 2 == 0) }
        return BoardPlay(.stars, ChessPosition(cells), stars: Set(free.shuffled().prefix(4)))
    }

    static func chess(level: Level) -> [BoardPlay] {
        let start = ChessPosition(ChessPosition.start, rights: 15)
        switch level {
        case .big: return mates(ChessPosition.matesInOne, .mateInOne) + [BoardPlay(.game, start, depth: 1, careless: 25)]
        case .teen: return mates(ChessPosition.matesInTwo, .mateInTwo) + [BoardPlay(.game, start, depth: 3)]
        default: return [gathering([.rook, .bishop]), gathering([.knight, .queen]), BoardPlay(.race, ChessPosition("8/pppppppp/8/8/8/8/PPPPPPPP/8", race: true), depth: 1, careless: 35)]
        }
    }

    static func checkers(level: Level) -> [BoardPlay] {
        func feasts(_ counts: [Int]) -> [BoardPlay] { counts.map { BoardPlay(.feast, CheckersPosition.feast($0)) } }
        switch level {
        case .big: return feasts([2, 3]) + [BoardPlay(.game, CheckersPosition.start(side: 8), depth: 2, careless: 15)]
        case .teen: return feasts([4, 5]) + [BoardPlay(.game, CheckersPosition.start(side: 8), depth: 8)]
        default: return feasts([1, 2]) + [BoardPlay(.game, CheckersPosition.start(side: 6), depth: 1, careless: 50)]
        }
    }
}
