import Foundation

/// Where the player is: in the sea or quiet, and on dry land or making noise.
enum CallPlace: Int { case sea, land }

/// One call and the place where the player has to be. From the syllable `key` a move already counts.
struct ListeningCall {
    let spoken: Reading
    let target: CallPlace
    /// How long a call that asks for no move still tempts the player.
    let hold: Int
    var key = 0
    var art: String?
    /// The caller jumps to the wrong side.
    var trick = false
}

/// All times are in milliseconds. A window of 0 waits for the player and repeats a missed call.
struct ListeningPace {
    var window: Int
    var rest = 0
    var noise = 0
    var hush = 0
}

struct ListeningRound {
    let calls: [ListeningCall]
    let pace: ListeningPace
    let start: CallPlace
    var source: String?
    var haman: Bool { pace.noise > 0 }
    var signature: String { calls.map(\.spoken.text).joined(separator: " ") }
}

/// The lines of listening.json, which every platform shares.
struct ListeningBook: Decodable {
    struct Spoken: Decodable {
        let reading: Reading
        init(from decoder: Decoder) throws {
            var row = try decoder.unkeyedContainer()
            reading = Reading(try row.decode(String.self), try row.decode(String.self))
        }
    }

    struct Phrase: Decodable {
        let reading: Reading
        /// 1 names המן, and 2 sounds close.
        let kind: Int
        init(from decoder: Decoder) throws {
            var row = try decoder.unkeyedContainer()
            reading = Reading(try row.decode(String.self), try row.decode(String.self))
            kind = try row.decode(Int.self)
        }
    }

    struct Thing: Decodable {
        let word: Spoken
        let art: String
        let side: Int?
        let haman: Bool?
    }

    struct Sea: Decodable {
        struct Pace: Decodable {
            let window, rest, calls: Int
            let things, tricks: [Int]
        }
        let sides: [Spoken]
        let things: [Thing]
        let paces: [Pace]
    }

    struct Megillah: Decodable {
        struct Pace: Decodable { let window, hold, noise, hush: Int }
        struct Verse: Decodable {
            let source: String
            let levels: [Int]
            let trap: Bool?
            let phrases: [Phrase]
        }
        let paces: [Pace]
        let bait: Int
        let names: [Thing]
        let verses: [Verse]
    }

    let sea: Sea
    let haman: Megillah

    static let shared: Self = {
        guard let url = Bundle.main.url(forResource: "listening", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let book = try? JSONDecoder().decode(Self.self, from: data) else {
            preconditionFailure("Missing listening games")
        }
        return book
    }()

    /// Sides for one run. Staying is as much an answer as jumping, but never three times in a row.
    static func sides(_ count: Int, _ level: Level) -> [CallPlace] {
        if level == .baby { return (0..<count).map { $0 % 2 == 0 ? .sea : .land } }
        while true {
            let sides: [CallPlace] = (0..<count).map { _ in Bool.random() ? .sea : .land }
            let stays = sides.indices.map { sides[$0] == ($0 > 0 ? sides[$0 - 1] : .land) }
            let total = stays.filter { $0 }.count
            let long = stays.indices.dropLast(2).contains { stays[$0] && stays[$0 + 1] && stays[$0 + 2] }
            if total >= 2, count - total >= 3, !long { return sides }
        }
    }

    /// Stage 0 to 2 of ים יבשה. The player starts every run on dry land.
    func dealSea(_ level: Level, stage: Int) -> ListeningRound {
        let pace = sea.paces[level.rawValue]
        let sides = Self.sides(pace.calls, level)
        let named = Set(sides.indices.shuffled().prefix(pace.things[stage]))
        let tricks = Set(sides.indices.shuffled().prefix(pace.tricks[stage]))
        var pools = [0, 1].map { side in sea.things.filter { $0.side == side }.shuffled() }
        let calls = sides.indices.map { index in
            let side = sides[index]
            let thing = named.contains(index) ? pools[side.rawValue].popLast() : nil
            return ListeningCall(spoken: (thing?.word ?? sea.sides[side.rawValue]).reading, target: side, hold: pace.window,
                                 art: thing?.art, trick: tricks.contains(index))
        }
        return ListeningRound(calls: calls, pace: ListeningPace(window: pace.window, rest: pace.rest), start: .land)
    }

    /// Names for toddlers, and whole verses from קטנים.
    func dealHaman(_ level: Level) -> [ListeningRound] {
        let rule = haman.paces[level.rawValue]
        let pace = ListeningPace(window: rule.window, noise: rule.noise, hush: rule.hush)
        func call(_ spoken: Reading, _ kind: Int, _ art: String? = nil) -> ListeningCall {
            ListeningCall(spoken: spoken, target: kind == 1 ? .land : .sea, hold: kind == 2 ? haman.bait : rule.hold,
                          key: spoken.spans.count - (kind == 1 ? 2 : 0), art: art)
        }
        if level == .baby {
            let villain = haman.names.first { $0.haman == true }!
            return [1, 2, 2].map { count in
                var calls = haman.names.filter { $0.haman != true }.shuffled().map { call($0.word.reading, 0, $0.art) }
                for spot in [1, 2, 3].shuffled().prefix(count).sorted(by: >) {
                    calls.insert(call(villain.word.reading, 1, villain.art), at: spot)
                }
                return ListeningRound(calls: calls, pace: pace, start: .sea)
            }
        }
        let pool = haman.verses.filter { $0.levels.contains(level.rawValue) }.shuffled()
        var chosen = Array(pool.filter { $0.trap != true }.prefix(level == .teen ? 2 : 3))
        // One verse sounds like המן and never names him.
        if let trap = pool.first(where: { $0.trap == true }) { chosen.insert(trap, at: Int.random(in: 1...2)) }
        return chosen.map { verse in
            ListeningRound(calls: verse.phrases.map { call($0.reading, $0.kind) }, pace: pace, start: .sea, source: verse.source)
        }
    }

    func deal(_ id: String, _ level: Level) -> [ListeningRound] {
        id == "HAMAN" ? dealHaman(level) : (0..<3).map { dealSea(level, stage: $0) }
    }
}

/// One run of calls. Each call names the place where the player has to be, and the first mistake
/// sends the run back to its beginning. Shared by ים יבשה and רעשן במגילה.
struct CallRun {
    enum Phase: String { case ready, listen, open, react, noise, hush, rest, missed, done }
    private static let quietTime = 400

    private(set) var round: ListeningRound
    private(set) var phase = Phase.ready
    private(set) var index = 0
    private(set) var place: CallPlace
    /// Changes whenever a call has to be heard again.
    private(set) var attempt = 0
    private var left = 0
    private var quiet = 0
    private var before: CallPlace
    private var moved = false

    init(_ round: ListeningRound) {
        self.round = round
        place = round.start
        before = round.start
    }

    var call: ListeningCall { round.calls[index] }
    private var patient: Bool { round.pace.window == 0 }
    /// In ים יבשה the player stays in the place of the last call. A noise always ends.
    private var staying: Bool { !round.haman }

    mutating func start(_ next: ListeningRound? = nil) {
        if let next { round = next }
        index = 0
        if staying { place = round.start }
        listen()
    }

    private mutating func listen() {
        phase = .listen
        moved = false
        before = staying ? place : .sea
        attempt += 1
    }

    /// A call that was cut in the middle is heard again from its start.
    mutating func rewind() {
        guard phase == .listen || phase == .open else { return }
        phase = .listen
        moved = false
        if staying { place = before }
    }

    /// The word that asks for a move began.
    mutating func open() {
        if phase == .listen, call.target != before { phase = .open }
    }

    /// The whole call was heard.
    mutating func spoken() {
        guard phase == .listen || phase == .open else { return }
        if moved { return pass() }
        phase = .react
        left = call.target == before ? call.hold : round.pace.window
    }

    mutating func move(to next: CallPlace) {
        guard next != place else { return }
        place = next
        switch phase {
        case .listen, .rest: phase = .missed
        case .open, .react:
            if next == call.target, next != before {
                moved = true
                if phase == .react { pass() }
            } else if staying || next == .land { phase = .missed }
        default: break
        }
    }

    /// After a mistake. Toddlers hear the same call again, and everyone else goes back to the start.
    mutating func retry(_ next: ListeningRound? = nil) {
        guard phase == .missed else { return }
        if !patient { return start(next) }
        if staying { place = before }
        listen()
    }

    private mutating func pass() {
        phase = staying ? .rest : .noise
        left = staying ? round.pace.rest : round.pace.noise
    }

    private mutating func next() {
        if index + 1 == round.calls.count {
            phase = .done
            return
        }
        index += 1
        listen()
    }

    mutating func tick(_ milliseconds: Int) {
        guard [.react, .noise, .hush, .rest].contains(phase) else { return }
        left -= milliseconds
        if phase == .hush {
            quiet = place == .land ? 0 : quiet + milliseconds
            if quiet >= Self.quietTime { next() }
            else if round.pace.hush > 0, left <= 0, place == .land { phase = .missed }
            return
        }
        guard left <= 0 else { return }
        switch phase {
        case .noise:
            phase = .hush
            left = round.pace.hush
            quiet = 0
        case .rest: next()
        default:
            if call.target == before { next() } else if !patient { phase = .missed }
        }
    }
}

/// Turns shakes, swings and taps into noise that lasts as long as they do. Times are in milliseconds.
struct Rattle {
    private var last = -100_000
    private var until = -100_000
    private var ways: [(from: CGFloat, way: CGFloat)?] = [nil, nil]

    /// One change of direction. A single one may be an accident.
    mutating func pulse(_ now: Int) {
        if now - last < 450 { until = now + 420 }
        last = now
    }

    /// A tap or a key.
    mutating func burst(_ now: Int) { until = max(until, now + 800) }

    /// Follows a finger along one axis, and counts every turn of at least `least` points.
    mutating func follow(_ axis: Int, _ at: CGFloat, least: CGFloat, _ now: Int) {
        guard let seen = ways[axis] else {
            ways[axis] = (at, 0)
            return
        }
        let step = at - seen.from
        if seen.way * step > 0 { ways[axis] = (at, seen.way) }
        else if abs(step) >= least {
            if seen.way != 0 { pulse(now) }
            ways[axis] = (at, step > 0 ? 1 : -1)
        }
    }

    mutating func lift() { ways = [nil, nil] }

    func on(_ now: Int) -> Bool { now < until }
}
