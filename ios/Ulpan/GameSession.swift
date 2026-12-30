import SwiftUI

/// Keeps recent deal signatures per game/level so relaunches and replays stay fresh.
@MainActor
enum DealHistory {
    private static let maxRecent = 3
    private static var recent: [String: [String]] = [:]
    private static var lastOpening: [String: String] = [:]
    private static var layouts: [String: [Int]] = [:]
    private static var recentGames: [String] = []
    /// The subjects of the current cycle by game, and those of the last deal.
    private static var subjects: [String: (played: [String], last: [String])] = [:]

    static func dealFresh<T>(
        key: String,
        attempts: Int = 12,
        signature: (T) -> String,
        build: () -> T
    ) -> T {
        choose(key: key, attempts: attempts, identify: { (signature($0), nil) }, build: build)
    }

    /// Draws the subjects of a deal, such as the district of a map.
    /// A subject comes back only after all of the others were played.
    static func pickSubjects<T>(key: String, from items: [T], count: Int, id: (T) -> String) -> [T] {
        let (played, last) = subjects[key] ?? ([], [])
        func age(_ item: T) -> Int { last.contains(id(item)) ? 2 : played.contains(id(item)) ? 1 : 0 }
        let mixed = items.shuffled()
        let chosen = Array((0...2).flatMap { step in mixed.filter { age($0) == step } }.prefix(count))
        guard !chosen.isEmpty else { return [] }
        let ids = chosen.map(id)
        subjects[key] = (chosen.contains { age($0) > 0 } ? ids : played + ids, ids)
        return chosen
    }

    /// Compare the exercise the child sees first separately from the rest of the deal.
    /// Re-deal only on a collision, without moving harder exercises to the front.
    static func dealRounds<Round>(
        key: String,
        attempts: Int = 5,
        signature: (Round) -> String,
        detail: (Round) -> String = { _ in "" },
        build: () -> [Round]
    ) -> [Round] {
        choose(key: key, attempts: attempts, identify: { rounds in
            let ids = rounds.map(signature)
            let all = zip(ids, rounds).map { $0 + "\u{1f}" + detail($1) }
            return (all.joined(separator: "\u{1e}"), ids.first)
        }, build: build)
    }

    private static func choose<T>(
        key: String, attempts: Int, identify: (T) -> (deal: String, opening: String?), build: () -> T
    ) -> T {
        var history = recent[key] ?? []
        func draw() -> (value: T, deal: String, opening: String?, rank: (Int, Int)) {
            let candidate = build()
            let (deal, opening) = identify(candidate)
            let changed = opening == nil || opening != lastOpening[key]
            // Prefer a fresh opener. With a fixed opener, prefer an unseen deal, then the oldest.
            let rank = (changed ? 1 : 0, history.firstIndex(of: deal) ?? Int.max)
            return (candidate, deal, opening, rank)
        }
        var picked = draw()
        for _ in 1..<max(1, attempts) {
            if picked.rank == (1, Int.max) { break }
            let candidate = draw()
            if candidate.rank > picked.rank { picked = candidate }
        }
        record(key, &history, picked.deal)
        lastOpening[key] = picked.opening
        return picked.value
    }

    static func previousLayout(for key: String) -> [Int] { layouts[key] ?? [] }
    static func recordLayout(_ layout: [Int], for key: String) { layouts[key] = layout }

    static func pickGame(_ games: [Lesson]) -> Lesson? {
        guard !games.isEmpty else { return nil }
        let fresh = games.filter { !recentGames.contains($0.id) }
        guard let chosen = (fresh.isEmpty ? games : fresh).randomElement() else { return nil }
        recentGames.removeAll { $0 == chosen.id }
        recentGames.append(chosen.id)
        let cap = min(max(1, games.count - 1), 6)
        if recentGames.count > cap { recentGames.removeFirst(recentGames.count - cap) }
        return chosen
    }

    static func clear() {
        recent.removeAll()
        subjects.removeAll()
        lastOpening.removeAll()
        layouts.removeAll()
        recentGames.removeAll()
    }

    private static func record(_ key: String, _ history: inout [String], _ sig: String) {
        history.removeAll { $0 == sig }
        history.append(sig)
        if history.count > maxRecent { history.removeFirst(history.count - maxRecent) }
        recent[key] = history
    }
}

@MainActor
final class GameSession: ObservableObject {
    let lesson: Lesson
    var id: String { lesson.id }
    let level: Level
    let today: HebrewDay
    let roundID: UUID
    let reader: BoardReader
    /// Shows with a hand what can be dragged.
    let teacher: Teacher
    /// Joins cards with places.
    let pairs: Pairs

    @Published var players = LocalPlayers()
    @Published private(set) var boardID = UUID()
    @Published var stage = 0
    @Published var solved = false
    @Published var hint = false
    @Published var showingDetail = false
    @Published var question = ""
    @Published var progressOverride: Int?
    @Published private(set) var total = 1
    @Published private(set) var hasHint = false
    @Published private(set) var source = ""
    @Published private(set) var retrying = false
    @Published private(set) var writing = false
    /// Later stages build on this one. After it was completed once, it can be skipped until the player leaves the game.
    @Published private(set) var foundation = false
    private(set) var built = false
    var canSkip: Bool { foundation && built && !solved && next != nil }

    var nextStage: (() -> Int?)?
    var onNumber: ((Int) -> Void)?
    var onLetter: ((Int) -> Void)?
    var onEnter: (() -> Void)?
    /// True when the space bar goes down, and false when it is released.
    var onSpace: ((Bool) -> Void)?
    private var narration = [Reading]()
    private var spokenInstructions = [Reading]()
    private var hintDuration = 4.2
    private var restoreSolved = false
    private var retryTask: Task<Void, Never>?
    private var hintTask: Task<Void, Never>?

    init(lesson: Lesson, level: Level, today: HebrewDay, reader: BoardReader, roundID: UUID = UUID(), teacher: Teacher? = nil) {
        self.lesson = lesson
        self.level = level
        self.today = today
        self.reader = reader
        self.roundID = roundID
        self.teacher = teacher ?? Teacher()
        pairs = Pairs(reader: reader)
        reader.useVocabulary(for: lesson, level: level)
        pairs.quiet = { [weak self] in self?.dismissHint() }
    }

    func restarted(at nextLevel: Level?) -> GameSession {
        let next = GameSession(lesson: lesson, level: nextLevel ?? level, today: today, reader: reader,
                               roundID: nextLevel == nil ? UUID() : roundID, teacher: nextLevel == nil ? teacher : nil)
        next.players = players
        next.built = built
        return next
    }

    var next: Int? {
        if let nextStage { return nextStage() }
        return stage + 1 < total ? stage + 1 : nil
    }

    func begin(total: Int, question: String, source: String = "", hint: Bool = false,
               hintDuration: Double = 4.2, narration: [Reading] = [], writing: Bool = false, foundation: Bool = false, autoplay: (() -> Void)? = nil) {
        reader.stop()
        dismissHint()
        pairs.begin()
        retryTask?.cancel()
        retrying = false
        boardID = UUID()
        solved = restoreSolved
        restoreSolved = false
        self.total = total
        self.question = question
        self.source = source
        self.hasHint = hint
        self.hintDuration = hintDuration
        self.narration = narration
        self.writing = writing
        self.foundation = foundation
        spokenInstructions = []
        guard !solved else { return }
        if let autoplay { autoplay() } else { repeatPrompt() }
    }

    func addReviewExercise() { total += 1 }

    /// Changes the question inside a round, after the name of the last pick.
    func ask(_ question: String, source: String, after name: String) {
        self.question = question
        self.source = source
        say([name, question])
    }

    func ask(_ question: String, source: String) {
        self.question = question
        self.source = source
        say(question)
    }

    /// A `replay` that the player asked for alternates the speed of a language prompt.
    func repeatPrompt(replay: Bool = false) {
        guard reader.soundOn else { return }
        if !spokenInstructions.isEmpty { return reader.recite(spokenInstructions, replay: replay) }
        let prompt = reader.reading(question) ?? Reading(question, "")
        reader.read(prompt, followedBy: narration)
        if !narration.isEmpty { reader.prepare(narration) }
    }

    /// Some lessons display directions in Hebrew but ask the child to listen in another language.
    func speakInstructions(_ lines: [Reading], question: String? = nil) {
        if let question { self.question = question }
        retryTask?.cancel()
        retrying = false
        spokenInstructions = lines
        repeatPrompt()
    }

    func say(_ text: String) { reader.say(text) }
    func say(_ texts: [String]) {
        let words = texts.map { reader.reading($0) ?? Reading($0, "") }
        if let first = words.first { reader.read(first, followedBy: Array(words.dropFirst())) }
    }

    func answer(_ correct: Bool) {
        answer(correct, completionName: nil)
    }

    /// `completionName` is spoken after a right answer, and `missName` before "try again".
    func answer(_ correct: Bool, completionName: String?, missName: String? = nil) {
        guard !solved else { return }
        dismissHint()
        pairs.answers += 1
        retryTask?.cancel()
        retrying = !correct
        if correct {
            solved = true
            if foundation { built = true }
            Analytics.visit.board(last: next == nil)
            reader.applaud(last: next == nil, after: completionName)
        } else {
            Analytics.visit.mistake()
            reader.retry(after: missName)
            retryTask = Task { [weak self] in
                do { try await Task.sleep(for: .seconds(2)) } catch { return }
                self?.retrying = false
            }
        }
    }

    func jump(to index: Int, solved: Bool) {
        guard index >= 0 else { return }
        dismissHint()
        restoreSolved = solved
        self.solved = solved
        stage = index
    }

    func toggleHint() {
        guard hasHint, !solved else { return }
        if hint { dismissHint(); return }
        hint = true
        Analytics.visit.hint()
        hintTask = Task { [weak self, hintDuration] in
            do { try await Task.sleep(for: .seconds(hintDuration)) } catch { return }
            self?.hint = false
        }
    }

    func dismissHint() {
        hintTask?.cancel()
        hint = false
    }

    // Gesture callbacks may hold the child view and therefore its observed session.
    func leave() {
        onNumber = nil
        onLetter = nil
        onEnter = nil
        nextStage = nil
        retryTask?.cancel()
        dismissHint()
        reader.stop()
    }
}
