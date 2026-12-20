import Foundation

/// The two native clients share the labelled specimens and the rules for each deal.
struct Classification: Decodable {
    struct Card: Decodable {
        let name: String
        let image, symbol: String?
    }
    struct Group: Decodable {
        let name, symbol: String
        let items: [Card]
    }
    let question, source: String
    let groups: [Group]

    static func load(_ id: String, illustration: (String) -> Bool = { Art.load($0) != nil }) -> Self {
        let book = ["STATES", "MAGNETS"].contains(id) ? "materials" : "life"
        guard let url = Bundle.main.url(forResource: book, withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let lessons = try? JSONDecoder().decode([String: Self].self, from: data),
              let lesson = lessons[id] else { preconditionFailure("Missing lesson \(id)") }
        if book == "materials" || id == "HORMONES" { return lesson }
        let illustrated = lesson.groups.compactMap { group -> Group? in
            let cards = group.items.filter { $0.image.map(illustration) == true }
            guard cards.count >= 2 else { return nil }
            return Group(name: group.name, symbol: group.symbol, items: cards)
        }
        return Self(question: lesson.question, source: lesson.source, groups: illustrated)
    }

    func deal(_ level: Level) -> [SortingPage] {
        let order = groups.shuffled()
        let decks = order.map { $0.items.shuffled() }
        let symbols = Dictionary(uniqueKeysWithValues: order.map { ($0.name, $0.symbol) })
        var cursor = [Int](repeating: 0, count: order.count)
        return (0..<3).map { board in
            var cards: [SortingPage.Item] = []
            for (index, deck) in decks.enumerated() {
                let extra = level == .teen || (level == .big && board % order.count == index)
                for _ in 0..<(extra ? 2 : 1) {
                    let card = deck[cursor[index] % deck.count]
                    cursor[index] += 1
                    cards.append(.init(name: card.name, image: card.image ?? "", destination: order[index].name,
                                       symbol: card.image == nil ? card.symbol : nil))
                }
            }
            return SortingPage(items: cards.shuffled(), targets: order.map(\.name).shuffled(),
                               setting: nil, question: question, instruction: "גררו כל כרטיס לקבוצה שלו",
                               source: source, symbols: symbols)
        }
    }
}
