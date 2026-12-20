import SwiftUI

@MainActor
final class GameSession: ObservableObject {
    let lesson: Lesson
    var id: String { lesson.id }
    let level: Level
    let today: HebrewDay
    let roundID: UUID
    let reader: BoardReader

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
    private var restoreSolved = false
    private var retryTask: Task<Void, Never>?
    private var hintTask: Task<Void, Never>?

    init(lesson: Lesson, level: Level, today: HebrewDay, reader: BoardReader, roundID: UUID = UUID()) {
        self.lesson = lesson
        self.level = level
        self.today = today
        self.reader = reader
        self.roundID = roundID
        reader.useVocabulary(for: lesson, level: level)
    }

    func restarted(at nextLevel: Level?) -> GameSession {
        let next = GameSession(lesson: lesson, level: nextLevel ?? level, today: today, reader: reader,
                               roundID: nextLevel == nil ? UUID() : roundID)
        next.players = players
        return next
    }

    var next: Int? {
        if let nextStage { return nextStage() }
        return stage + 1 < total ? stage + 1 : nil
    }

    func begin(total: Int, question: String, source: String = "", hint: Bool = false, narration: [Reading] = []) {
        reader.stop()
        dismissHint()
        retryTask?.cancel()
        retrying = false
        boardID = UUID()
        solved = restoreSolved
        restoreSolved = false
        self.total = total
        self.question = question
        self.source = source
        self.hasHint = hint
        self.narration = narration
        if !solved { repeatPrompt() }
    }

    func repeatPrompt() {
        guard reader.soundOn else { return }
        let prompt = reader.reading(question) ?? Reading(question, "")
        reader.read(prompt, followedBy: narration)
        if !narration.isEmpty { reader.prepare(narration) }
    }

    func say(_ text: String) { reader.say(text) }
    func say(_ texts: [String]) {
        let words = texts.map { reader.reading($0) ?? Reading($0, "") }
        if let first = words.first { reader.read(first, followedBy: Array(words.dropFirst())) }
    }

    func answer(_ correct: Bool) {
        answer(correct, completionName: nil)
    }

    func answer(_ correct: Bool, completionName: String?) {
        guard !solved else { return }
        dismissHint()
        retryTask?.cancel()
        retrying = !correct
        if correct {
            solved = true
            reader.applaud(last: next == nil, after: completionName)
        } else {
            reader.retry()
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
        hintTask = Task { [weak self] in
            do { try await Task.sleep(for: .seconds(4.2)) } catch { return }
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
