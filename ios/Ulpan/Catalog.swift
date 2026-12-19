import Foundation

enum Level: Int, Codable, CaseIterable, Identifiable, Comparable {
    case baby, little, big, teen
    var id: Int { rawValue }
    var label: String { ["פעוטות", "קטנים", "גדולים", "נוער"][rawValue] }
    var symbol: String { ["figure.child.circle", "figure.child", "figure.walk", "figure.run"][rawValue] }
    static func < (lhs: Self, rhs: Self) -> Bool { lhs.rawValue < rhs.rawValue }
}

struct Topic: Identifiable, Decodable, Hashable {
    let id, category, name: String
}

struct Lesson: Identifiable, Decodable, Hashable {
    let id, title, subtitle, progress, shortcut: String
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

struct Catalog: Decodable {
    let topics: [Topic]
    let cards: [Lesson]

    static let shared: Catalog = {
        guard let url = Bundle.main.url(forResource: "catalog", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let model = try? JSONDecoder().decode(Catalog.self, from: data)
        else { preconditionFailure("Missing or invalid spec.md catalog") }
        return model
    }()
}

struct LibraryFilter: Equatable {
    var seasonal = false
    var selected = false
    var topics = Set<String>()
    var ages = Set<Level>()

    func games(on day: HebrewDay) -> [Lesson] {
        Catalog.shared.cards.filter { card in
            (!seasonal || card.matches(day)) &&
            (!selected || topics.isEmpty || card.topics.contains(where: topics.contains)) &&
            (ages.isEmpty || card.levels.contains(where: ages.contains))
        }
    }

    func level(for game: Lesson, preferred: Level) -> Level {
        game.levels.filter { ages.isEmpty || ages.contains($0) }.min {
            abs($0.rawValue - preferred.rawValue) < abs($1.rawValue - preferred.rawValue)
        } ?? game.levels[0]
    }
}
