import SwiftUI

/// Keeps recent deal signatures per game/level so relaunches and replays stay fresh.
@MainActor
enum DealHistory {
    private static let maxRecent = 3
    private static var recent: [String: [String]] = [:]
    private static var layouts: [String: [Int]] = [:]
    private static var recentGames: [String] = []

    static func dealFresh<T>(
        key: String,
        attempts: Int = 12,
        signature: (T) -> String,
        build: () -> T
    ) -> T {
        var history = recent[key] ?? []
        var best = build()
        var bestSig = signature(best)
        if !history.contains(bestSig) {
            record(key, &history, bestSig)
            return best
        }
        var bestAge = history.firstIndex(of: bestSig) ?? Int.max
        for _ in 1..<max(1, attempts) {
            let candidate = build()
            let sig = signature(candidate)
            if !history.contains(sig) {
                record(key, &history, sig)
                return candidate
            }
            let age = history.firstIndex(of: sig) ?? Int.max
            if age < bestAge {
                bestAge = age
                best = candidate
                bestSig = sig
            }
        }
        record(key, &history, bestSig)
        return best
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

    var nextStage: (() -> Int?)?
    var onNumber: ((Int) -> Void)?
    var onLetter: ((Int) -> Void)?
    var onEnter: (() -> Void)?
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
        return next
    }

    var next: Int? {
        if let nextStage { return nextStage() }
        return stage + 1 < total ? stage + 1 : nil
    }

    func begin(total: Int, question: String, source: String = "", hint: Bool = false,
               hintDuration: Double = 4.2, narration: [Reading] = [], autoplay: (() -> Void)? = nil) {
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

    func repeatPrompt() {
        guard reader.soundOn else { return }
        if let first = spokenInstructions.first {
            reader.read(first, followedBy: Array(spokenInstructions.dropFirst()))
            return
        }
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
            reader.applaud(last: next == nil, after: completionName)
        } else {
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
