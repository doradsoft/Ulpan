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
        var queues = order.map { $0.items.shuffled() }
        let symbols = Dictionary(uniqueKeysWithValues: order.map { ($0.name, $0.symbol) })
        var prevNames = Set<String>()
        func draw(_ count: Int, groupIndex: Int) -> [Card] {
            let pool = order[groupIndex].items
            let need = min(count, pool.count)
            var picked: [Card] = []
            func take(_ candidates: [Card]) {
                for item in candidates {
                    if picked.count == need { break }
                    if !picked.contains(where: { $0.name == item.name }) { picked.append(item) }
                }
            }
            take(queues[groupIndex].filter { !prevNames.contains($0.name) })
            let firstNames = Set(picked.map(\.name))
            queues[groupIndex].removeAll { firstNames.contains($0.name) }
            if picked.count < need {
                let chosen = { Set(picked.map(\.name)) }
                take(pool.filter { !prevNames.contains($0.name) && !chosen().contains($0.name) }.shuffled())
                take(queues[groupIndex].filter { !chosen().contains($0.name) })
                take(pool.filter { !chosen().contains($0.name) }.shuffled())
                let finalNames = chosen()
                queues[groupIndex].removeAll { finalNames.contains($0.name) }
                let queuedNames = Set(queues[groupIndex].map(\.name))
                queues[groupIndex].append(contentsOf: pool.filter { !finalNames.contains($0.name) && !queuedNames.contains($0.name) }.shuffled())
            }
            return picked
        }
        let extraGroup = (0..<order.count).shuffled()
        return (0..<3).map { board in
            let quotas: [Int]
            switch level {
            case .teen:
                if order.count == 3 && Bool.random() && order.allSatisfy({ $0.items.count >= 3 }) {
                    quotas = [3, 2, 1].shuffled()
                } else if order.count == 2 && Bool.random() && order.allSatisfy({ $0.items.count >= 3 }) {
                    quotas = [3, 1].shuffled()
                } else {
                    quotas = Array(repeating: 2, count: order.count)
                }
            case .big:
                let boosted = extraGroup[board % extraGroup.count]
                quotas = (0..<order.count).map { $0 == boosted ? 2 : 1 }
            default:
                quotas = Array(repeating: 1, count: order.count)
            }
            var cards: [SortingPage.Item] = []
            var boardNames = Set<String>()
            for index in order.indices {
                for card in draw(quotas[index], groupIndex: index) {
                    boardNames.insert(card.name)
                    cards.append(.init(name: card.name, image: card.image ?? "", destination: order[index].name,
                                       symbol: card.image == nil ? card.symbol : nil))
                }
            }
            prevNames = boardNames
            return SortingPage(items: cards.shuffled(), targets: order.map(\.name).shuffled(),
                               setting: nil, question: question, instruction: "גררו כל כרטיס לקבוצה שלו",
                               source: source, symbols: symbols)
        }
    }
}
