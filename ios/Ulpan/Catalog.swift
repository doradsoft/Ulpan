import Foundation

enum Level: Int, Codable, CaseIterable, Identifiable, Comparable {
    case baby, little, big, teen
    var id: Int { rawValue }
    private var guidance: Catalog.Age { Catalog.shared.ages[rawValue] }
    var label: String { guidance.label }
    var ageRange: String { guidance.range }
    var ageDescription: String { guidance.description }
    var symbol: String { ["figure.child.circle", "figure.child", "figure.walk", "figure.run"][rawValue] }
    static func < (lhs: Self, rhs: Self) -> Bool { lhs.rawValue < rhs.rawValue }
}

struct Topic: Identifiable, Decodable, Hashable {
    let id, category, name: String
}

struct Lesson: Identifiable, Decodable, Hashable {
    let id, title, subtitle, progress: String
    let levels: [Level]
    let topics, dates, portions: [String]
    let art, fill, edge, screen: String

    func matches(_ day: HebrewDay) -> Bool {
        if dates.contains("@pictures") || portions.contains("@pictures") {
            return VisualLibrary.shared.scenes.contains { $0.matches(day) }
        }
        return (!day.occasions.isEmpty && dates.contains("*")) ||
            (!day.parashot.isEmpty && portions.contains("*")) ||
            dates.contains(where: day.occasions.contains) || portions.contains(where: day.parashot.contains)
    }
}

struct GameSeries: Identifiable, Decodable, Hashable {
    let id, title, subtitle, art, fill, edge: String
    let games: [String]
}

enum LibraryRowItem: Identifiable, Hashable {
    case single(Lesson)
    case series(GameSeries, [Lesson])

    var id: String {
        switch self {
        case .single(let lesson): return "game-" + lesson.id
        case .series(let series, _): return "series-" + series.id
        }
    }

    var label: String {
        switch self {
        case .single(let lesson): return lesson.title
        case .series(let series, _): return series.title
        }
    }
}

struct Catalog: Decodable {
    struct Age: Decodable {
        let label, range, description: String
    }
    let ages: [Age]
    let topics: [Topic]
    let cards: [Lesson]
    let series: [GameSeries]

    func series(for gameId: String) -> GameSeries? {
        series.first { $0.games.contains(gameId) }
    }

    static let shared: Catalog = {
        guard let url = Bundle.main.url(forResource: "catalog", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let model = try? JSONDecoder().decode(Catalog.self, from: data)
        else { preconditionFailure("Missing or invalid spec.md catalog") }
        return model
    }()
}

enum StudyLanguage: String, CaseIterable, Identifiable, Hashable, Decodable {
    case english = "ENGLISH"
    case arabic = "ARABIC"
    case french = "FRENCH"
    case spanish = "SPANISH"
    case russian = "RUSSIAN"
    case german = "GERMAN"
    case yiddish = "YIDDISH"

    var id: String { rawValue }
    var label: String {
        if let pack = LanguageLibrary.shared.languages.first(where: { $0.id == self }) { return pack.label }
        switch self {
        case .english: return "אנגלית"
        case .arabic: return "ערבית"
        case .french: return "צרפתית"
        case .spanish: return "ספרדית"
        case .russian: return "רוסית"
        case .german: return "גרמנית"
        case .yiddish: return "יידיש"
        }
    }
}

struct LanguageSelection: Equatable {
    var primary: StudyLanguage = .english
    var secondary: StudyLanguage? = nil

    var nativeLabel: String { "עברית" }
    var activeLanguages: [String] { [nativeLabel, primary.label] + (secondary.map { [$0.label] } ?? []) }
    var hasLessons: Bool { !LanguageLibrary.shared.available(to: self).isEmpty }

    func withPrimary(_ language: StudyLanguage) -> Self {
        Self(primary: language, secondary: secondary == language ? nil : secondary)
    }

    func withSecondary(_ language: StudyLanguage?) -> Self {
        Self(primary: primary, secondary: language == primary ? nil : language)
    }
}

struct LibraryFilter: Equatable {
    var seasonal = false
    var selected = false
    var topics = Set<String>()
    var age: Level? = nil
    var languages = LanguageSelection()

    func games(on day: HebrewDay) -> [Lesson] {
        let languageCards = LanguageLibrary.shared.cardIDs(for: languages)
        return Catalog.shared.cards.filter { card in
            (card.screen != "Language" || languageCards.contains(card.id)) &&
            (!seasonal || card.matches(day)) &&
            (!selected || topics.isEmpty || card.topics.contains(where: topics.contains)) &&
            (age.map(card.levels.contains) ?? true)
        }
    }

    /// Only Home repeats shared games. Search and random play use the unique eligible list.
    func gamesByTopic(_ eligible: [Lesson]) -> [String: [Lesson]] {
        var rows = [String: [Lesson]]()
        for game in eligible {
            for topic in game.topics where !selected || topics.isEmpty || topics.contains(topic) {
                rows[topic, default: []].append(game)
            }
        }
        return rows
    }

    /// Collapse a row's eligible games into Series (2+), standalone Single (1), or omit (0).
    func rowItems(for rowGames: [Lesson]) -> [LibraryRowItem] {
        let byId = Dictionary(uniqueKeysWithValues: rowGames.map { ($0.id, $0) })
        var seen = Set<String>()
        var result = [LibraryRowItem]()
        for lesson in rowGames {
            guard let series = Catalog.shared.series(for: lesson.id) else {
                result.append(.single(lesson))
                continue
            }
            if seen.insert(series.id).inserted {
                let matching = series.games.compactMap { byId[$0] }
                switch matching.count {
                case 0: break
                case 1: result.append(.single(matching[0]))
                default: result.append(.series(series, matching))
                }
            }
        }
        return result
    }

    func level(for game: Lesson, preferred: Level) -> Level {
        if let age, game.levels.contains(age) { return age }
        return game.levels.min {
            abs($0.rawValue - preferred.rawValue) < abs($1.rawValue - preferred.rawValue)
        } ?? game.levels[0]
    }
}

enum LibrarySearch {
    static func key(_ text: String) -> String {
        let plain = text.decomposedStringWithCanonicalMapping.unicodeScalars.filter {
            !CharacterSet.nonBaseCharacters.contains($0)
        }
        return String(plain).lowercased().split(whereSeparator: \.isWhitespace).joined(separator: " ")
    }

    /// Search the unique eligible games before Home groups them by topic and series.
    static func results(for query: String, in games: [Lesson]) -> [Lesson] {
        let needle = key(query)
        return needle.isEmpty ? games : games.filter { key($0.title).contains(needle) }
    }
}
