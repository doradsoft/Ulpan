import Foundation

struct CountryCard: Equatable {
    let name, region, map: String

    static let all: [CountryCard] = {
        guard let file = Bundle.main.url(forResource: "continents", withExtension: "tsv"),
              let data = try? String(contentsOf: file, encoding: .utf8) else {
            preconditionFailure("Missing continents.tsv")
        }
        return data.split(whereSeparator: \.isNewline).map { row in
            let fields = row.components(separatedBy: "\t")
            // The two pronunciation columns also feed the shared Hebrew vocabulary.
            precondition(fields.count == 5)
            return CountryCard(name: fields[0], region: fields[2], map: fields[4])
        }
    }()
}

struct ContinentRound {
    static let question = "גררו כל מדינה ליבשת שלה"
    let regions: [String]
    let deck: [CountryCard]
    private(set) var slots: [CountryCard?]
    private(set) var placed = [CountryCard]()
    private var next: Int
    private(set) var selection: Int?

    private init(regions: [String], deck: [CountryCard]) {
        self.regions = regions
        self.deck = deck
        slots = deck.prefix(3).map { Optional($0) }
        next = 3
    }

    static func deal(_ level: Level) -> [ContinentRound] {
        let total = level == .little ? 6 : level == .big ? 8 : 10
        let targetCount = level == .little ? 3 : level == .big ? 4 : 6
        var pools = Dictionary(grouping: CountryCard.all.shuffled(), by: \.region)
        let order = pools.keys.shuffled()
        var rounds: [[String]]
        if level == .little {
            let first = Array(order[0..<3])
            let second = Array(order[3..<6])
            let third = Bool.random()
                ? Array(first.shuffled().prefix(2)) + Array(second.shuffled().prefix(1))
                : Array(second.shuffled().prefix(2)) + Array(first.shuffled().prefix(1))
            rounds = [first, second, third].shuffled()
        } else {
            rounds = (0..<3).map { stage in
                (0..<targetCount).map { order[(stage * targetCount + $0) % order.count] }
            }.shuffled()
        }
        var decks = rounds.map { keys in
            keys.map { key in pools[key]!.removeLast() }
        }
        for stage in rounds.indices {
            let futureUse: (String) -> Int = { key in
                rounds[(stage + 1)...].filter { $0.contains(key) }.count
            }
            if level == .teen {
                let available = rounds[stage].filter { pools[$0]!.count > futureUse($0) }.shuffled()
                for key in available.prefix(total - targetCount) {
                    decks[stage].append(pools[key]!.removeLast())
                }
            } else if level == .big && Bool.random() {
                let spare = rounds[stage].filter { pools[$0]!.count >= 2 + futureUse($0) * 2 }
                if let boost = spare.randomElement() {
                    let drop = rounds[stage].filter { $0 != boost }.randomElement()!
                    let extras = rounds[stage].filter { $0 != drop } + [boost]
                    for key in extras { decks[stage].append(pools[key]!.removeLast()) }
                } else {
                    for key in rounds[stage] { decks[stage].append(pools[key]!.removeLast()) }
                }
            } else {
                for key in rounds[stage] { decks[stage].append(pools[key]!.removeLast()) }
            }
            rounds[stage].shuffle()
        }
        return rounds.indices.map { ContinentRound(regions: rounds[$0], deck: decks[$0].shuffled()) }
    }

    var completed: Int { placed.count }
    var finished: Bool { completed == deck.count }

    @discardableResult
    mutating func select(_ slot: Int, toggle: Bool = false) -> CountryCard? {
        guard slots.indices.contains(slot), let card = slots[slot] else { return nil }
        selection = toggle && selection == slot ? nil : slot
        return card
    }

    mutating func hint() -> Int? {
        guard let slot = selection ?? slots.firstIndex(where: { $0 != nil }),
              let card = select(slot) else { return nil }
        return regions.firstIndex(of: card.region)
    }

    mutating func pair(with target: Int) -> Bool? {
        guard let slot = selection, let card = slots[slot], regions.indices.contains(target) else { return nil }
        guard card.region == regions[target] else { return false }
        placed.append(card)
        selection = nil
        if next < deck.count {
            slots[slot] = deck[next]
            next += 1
        } else {
            slots[slot] = nil
        }
        return true
    }
}
