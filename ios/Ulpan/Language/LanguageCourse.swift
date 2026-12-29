import Foundation

struct LanguageTerm: Decodable, Equatable {
    let he, text, art: String
    let source, portion: String?
    /// Exact tiles, including punctuation. A word can have different meanings in two phrases.
    let meanings: [String: String]?
}

struct LanguagePack: Decodable {
    struct Cards: Decodable {
        let daily, conversation, parasha: String
        var ids: [String] { [daily, conversation, parasha] }
    }
    struct Instructions: Decodable {
        let picture, spell, sentence: String

        subscript(kind: LanguageExercise.Kind) -> String {
            switch kind {
            case .picture: return picture
            case .spelling: return spell
            case .sentence: return sentence
            }
        }
    }
    let id: StudyLanguage
    let label, locale: String
    let rtl: Bool
    let speaker: String?
    let pronunciations: [String: String]?
    let cards: Cards
    let instructions: Instructions
    let daily, conversation, parasha: [LanguageTerm]

    func reading(_ text: String) -> Reading? {
        guard let speaker, let ipa = pronunciations?[text], !ipa.isEmpty else { return nil }
        return Reading(text, ipa, speaker: speaker)
    }

    /// Never fall back to the target when the typed word is not in the local vocabulary.
    func spellingMeaning(_ input: String) -> String? {
        let word = input.trimmingCharacters(in: .whitespacesAndNewlines)
        return (daily + parasha).first { $0.text.caseInsensitiveCompare(word) == .orderedSame }?.he
    }

    func entries(for card: String) -> [LanguageTerm] {
        switch card {
        case cards.daily: return daily
        case cards.conversation: return conversation
        case cards.parasha: return parasha
        default: preconditionFailure("Unknown card \(card) in \(id)")
        }
    }
}

struct LanguageLibrary: Decodable {
    struct LetterName: Decodable {
        let marked, ipa: String
    }

    let languages: [LanguagePack]
    var letterNames: [String: [String: LetterName]]?

    func letters(_ inserted: String, in language: ExerciseLanguage) -> [Reading] {
        guard let names = letterNames?[language.rawValue] else { return [] }
        let speaker = language == .hebrew ? Reading.hebrewSpeaker : languages.first { $0.id == .english }?.speaker
        guard let speaker else { return [] }
        return inserted.lowercased().compactMap { letter in
            guard let name = names[String(letter)] else { return nil }
            return Reading(name.marked, name.ipa, speaker: speaker)
        }
    }

    static let shared: LanguageLibrary = {
        guard let url = Bundle.main.url(forResource: "languages", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let library = try? JSONDecoder().decode(LanguageLibrary.self, from: data)
        else { preconditionFailure("Missing language lessons") }
        return library
    }()

    // The subject on the card determines the pack even on a direct launch.
    func pack(for card: String) -> LanguagePack? {
        languages.first { $0.cards.ids.contains(card) }
    }

    func available(to selection: LanguageSelection) -> [LanguagePack] {
        languages.filter { $0.id == selection.primary || $0.id == selection.secondary }
    }

    func cardIDs(for selection: LanguageSelection) -> Set<String> {
        let packs = available(to: selection)
        let languages = Set(packs.map(\.id))
        let adventures = AdventureLibrary.shared.languages.filter { languages.contains($0.id) }
        return Set(packs.flatMap(\.cards.ids) + adventures.flatMap(\.cards.ids))
    }
}

/// Avoid giving the model away in the initial tile order, including with repeated words.
func reordered<T: Equatable>(_ items: [T]) -> [T] {
    var result = items.shuffled()
    if result == items, let first = items.first, let other = items.firstIndex(where: { $0 != first }) {
        result.swapAt(0, other)
    }
    return result
}

struct LanguageExercise {
    enum Kind: String { case picture, spelling, sentence }

    let kind: Kind
    let target: LanguageTerm
    let choices: [LanguageTerm]
    let tiles: [String]

    init(_ kind: Kind, _ target: LanguageTerm, pool: [LanguageTerm] = [], width: Int = 0) {
        self.kind = kind
        self.target = target
        if kind == .picture {
            var candidates = [target]
            for other in pool.shuffled() where candidates.count < width {
                guard !candidates.contains(where: { $0.art == other.art || $0.he == other.he || $0.text == other.text })
                else { continue }
                candidates.append(other)
            }
            choices = candidates.shuffled()
        } else {
            choices = []
        }
        tiles = kind == .sentence ? reordered(target.text.split(separator: " ").map(String.init)) : []
    }

    func pictureChoice(_ index: Int) -> (correct: Bool, meaning: String)? {
        guard kind == .picture, choices.indices.contains(index) else { return nil }
        let item = choices[index]
        return (item == target, item.he)
    }

    func accepts(_ input: String) -> Bool {
        kind == .spelling && input.trimmingCharacters(in: .whitespacesAndNewlines)
            .caseInsensitiveCompare(target.text) == .orderedSame
    }

    func accepts(positions: [Int]) -> Bool {
        kind == .sentence && positions.count == tiles.count && Set(positions).count == tiles.count &&
            positions.allSatisfy(tiles.indices.contains) && positions.map { tiles[$0] }.joined(separator: " ") == target.text
    }
}

struct LanguageCourse {
    private let pool: [LanguageTerm]
    let mainCount: Int
    private(set) var exercises: [LanguageExercise]
    private var missed = Set<Int>()

    init(id: String, level: Level, today: HebrewDay, pack: LanguagePack) {
        let count = level.rawValue + 2
        let words = pack.entries(for: id)
        pool = words
        var seen = Set<String>()
        let picked = Array(words.preferMatching(today) { word, day in
            word.portion.map(day.parashot.contains) ?? false
        }.filter { seen.insert($0.text).inserted }.prefix(count))
        if id == pack.cards.conversation {
            exercises = picked.map { LanguageExercise(.sentence, $0) }
        } else {
            exercises = picked.map { LanguageExercise(.picture, $0, pool: words, width: count - 1) }
            if level >= .big {
                exercises += reordered(picked).map { LanguageExercise(.spelling, $0) }
            }
        }
        mainCount = exercises.count
    }

    /// A miss creates one review slot per exercise, never per attempt or per word.
    /// Shuffle only the pending review tail. Answer positions and tiles are newly dealt.
    mutating func missedOnce(_ stage: Int) -> Bool {
        guard (0..<mainCount).contains(stage), missed.insert(stage).inserted else { return false }
        let review = reordered(missed.sorted()).map { index in
            let item = exercises[index]
            return LanguageExercise(item.kind, item.target, pool: pool, width: item.choices.count)
        }
        exercises = Array(exercises.prefix(mainCount)) + review
        return true
    }
}
