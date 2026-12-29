import Foundation

struct AdventureLibrary: Decodable {
    let languages: [AdventurePack]

    static let shared: AdventureLibrary = {
        guard let url = Bundle.main.url(forResource: "adventures", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let library = try? JSONDecoder().decode(Self.self, from: data)
        else { preconditionFailure("Missing adventure lessons") }
        return library
    }()

    func pack(for card: String) -> AdventurePack? {
        languages.first { $0.cards.ids.contains(card) }
    }
}

struct AdventurePack: Decodable {
    struct Cards: Decodable {
        let room, story, shop: String
        var ids: [String] { [room, story, shop] }
    }

    struct Word: Decodable, Identifiable, Equatable {
        let id, text, he, art: String
    }

    struct Command: Decodable, Equatable {
        let item, text, he: String
        let place: RoomPlace
    }

    struct Request: Decodable, Equatable {
        let item, text, he, which, howMany: String
        let count: Int
    }

    struct Story: Decodable {
        struct Scene: Decodable, Equatable {
            let item, text, he, art: String
        }
        let id, title, he, text, question, questionHe, answer: String
        let scenes: [Scene]
    }

    let id: StudyLanguage
    let locale, speaker: String
    let rtl: Bool
    let cards: Cards
    let words: [Word]
    let room: [Command]
    let shop: [Request]
    let stories: [Story]
    let pronunciations: [String: String]

    func reading(_ text: String) -> Reading? {
        guard let ipa = pronunciations[text], !ipa.isEmpty else { return nil }
        return Reading(text, ipa, speaker: speaker)
    }

    func deal(_ card: String, level: Level) -> [Adventure] {
        guard level >= .little else { return [] }
        let width = level.rawValue + 1, count = width + 1
        switch card {
        case cards.room:
            let places = RoomPlace.available(level)
            let deck = room.filter { places.contains($0.place) }
            return orders(deck, count: count, pair: level == .teen, item: \.item, different: { $0.place != $1.place }).map { steps in
                .room(RoomTask(steps: steps, places: places, tray: tray(steps.map(\.item), from: words, width: width)))
            }
        case cards.story:
            return stories.shuffled().prefix(width).map { story in
                .story(StoryTask(story: story, level: level))
            }
        case cards.shop:
            let deck = shop.filter { (1...width).contains($0.count) }
            let products = words.filter { word in deck.contains { $0.item == word.id } }
            return orders(deck, count: count, pair: level == .teen, item: \.item, different: { _, _ in true }).map { lines in
                .shop(ShopTask(requests: lines, shelf: tray(lines.map(\.item), from: products, width: width)))
            }
        default: return []
        }
    }

    private func tray(_ ids: [String], from pool: [Word], width: Int) -> [Word] {
        let wanted = pool.filter { ids.contains($0.id) }
        let others = pool.filter { !ids.contains($0.id) }.shuffled().prefix(width - wanted.count)
        return (wanted + others).shuffled()
    }

    /// Draw different opening items first. A second line uses a distinct item and, in a room, another place.
    private func orders<Line>(_ bank: [Line], count: Int, pair: Bool, item: KeyPath<Line, String>,
                              different: (Line, Line) -> Bool) -> [[Line]] {
        var pool = bank.shuffled()
        var used = Set<String>()
        var result = [[Line]]()
        for _ in 0..<count {
            guard !pool.isEmpty else { break }
            let index = pool.firstIndex { !used.contains($0[keyPath: item]) } ?? 0
            let first = pool.remove(at: index)
            used.insert(first[keyPath: item])
            var order = [first]
            if pair {
                guard let second = pool.firstIndex(where: {
                    $0[keyPath: item] != first[keyPath: item] && different(first, $0)
                }) else { break }
                order.append(pool.remove(at: second))
            }
            result.append(order)
        }
        return result
    }
}

enum RoomPlace: String, Decodable, CaseIterable {
    case on, under, next

    static func available(_ level: Level) -> [Self] { level == .little ? [.on, .under] : allCases }

    var label: String { self == .next ? "next to" : rawValue }
}

struct RoomTask {
    let steps: [AdventurePack.Command]
    let places: [RoomPlace]
    let tray: [AdventurePack.Word]
    private(set) var completed = 0
    private(set) var selected: String?

    var finished: Bool { completed == steps.count }
    var placed: ArraySlice<AdventurePack.Command> { steps.prefix(completed) }
    var prompt: [AdventurePack.Command] { finished ? steps : [steps[completed]] }

    /// Return only a new pick. Tapping the highlighted item again deselects it.
    mutating func select(_ id: String) -> AdventurePack.Word? {
        guard !finished, let word = tray.first(where: { $0.id == id }),
              !placed.contains(where: { $0.item == id }) else { return nil }
        if selected == id { selected = nil; return nil }
        selected = id
        return word
    }

    /// A direct drag has no preceding tap. A tap followed by a drop is still one selection.
    mutating func place(_ item: String, at position: RoomPlace) -> (correct: Bool, direct: AdventurePack.Word?)? {
        guard !finished, let word = tray.first(where: { $0.id == item }), places.contains(position),
              !placed.contains(where: { $0.item == item || $0.place == position }) else { return nil }
        let direct = selected == item ? nil : word
        selected = nil
        let correct = steps[completed].item == item && steps[completed].place == position
        if correct { completed += 1 }
        return (correct, direct)
    }
}

struct StoryTask {
    enum Pick { case wrong, solved, beginOrdering, ordered, ignored }

    let story: AdventurePack.Story
    private let level: Level
    private(set) var ordering = false
    private(set) var choices: [AdventurePack.Story.Scene]
    private(set) var ordered = [String]()

    init(story: AdventurePack.Story, level: Level) {
        self.story = story
        self.level = level
        choices = reordered(story.scenes)
    }

    var canCheck: Bool { ordering && ordered.count == choices.count }
    var correct: Bool { canCheck && ordered == story.scenes.map(\.item) }

    mutating func choose(_ item: String) -> Pick {
        guard choices.contains(where: { $0.item == item }), !ordered.contains(item) else { return .ignored }
        if ordering {
            ordered.append(item)
            return .ordered
        }
        guard item == story.answer else { return .wrong }
        guard level != .little else { return .solved }
        // Keep this story in the same stage. A fresh layout must not give away the timeline.
        var mix = reordered(story.scenes)
        if mix == choices {
            mix.reverse()
            if mix == story.scenes { mix.swapAt(0, 1) }
        }
        choices = mix
        ordering = true
        return .beginOrdering
    }

    mutating func undo() { _ = ordered.popLast() }
}

struct ShopTask {
    let requests: [AdventurePack.Request]
    let shelf: [AdventurePack.Word]
    private(set) var basket = [String]()

    var correct: Bool {
        basket.count == requests.reduce(0, { $0 + $1.count }) &&
            requests.allSatisfy { line in basket.filter { $0 == line.item }.count == line.count }
    }

    @discardableResult
    mutating func add(_ id: String) -> Bool {
        guard shelf.contains(where: { $0.id == id }), basket.count < 10 else { return false }
        basket.append(id)
        return true
    }
    mutating func undo() { _ = basket.popLast() }
    mutating func clear() { basket.removeAll() }
}

enum Adventure {
    case room(RoomTask), story(StoryTask), shop(ShopTask)

    var lines: [String] {
        switch self {
        case .room(let task): task.prompt.map(\.text)
        case .story(let task): task.story.scenes.map(\.text) + (task.ordering ? [] : [task.story.question])
        case .shop(let task): task.requests.map(\.text)
        }
    }

    var meaning: String {
        switch self {
        case .room(let task): task.prompt.map(\.he).joined(separator: " ")
        case .story(let task): task.story.he + (task.ordering ? "" : "\n" + task.story.questionHe)
        case .shop(let task): task.requests.map(\.he).joined(separator: " ")
        }
    }

    var instruction: String {
        switch self {
        case .room: "הניחו את החפץ במקום המתאים"
        case .story(let task): task.ordering ? "סדרו את התמונות לפי הסיפור" : "בחרו את התמונה המתאימה"
        case .shop: "הכינו את הסל ללקוח"
        }
    }

    func visibleLines(_ level: Level, hint: Bool, solved: Bool, audioAvailable: Bool) -> [String] {
        if case .story(let task) = self, level == .teen, !hint, !solved, audioAvailable {
            return task.ordering ? [] : [task.story.question]
        }
        return lines
    }

    var opening: String {
        switch self {
        case .room(let task): task.steps[0].text
        case .story(let task): task.story.id
        case .shop(let task): task.requests[0].text
        }
    }
}
