import Foundation

struct PatternPuzzle: Equatable {
    let family: String
    let columns: Int
    let source, clue: String
    let cells: [Int]
    let hole: Int
    var choices: [Int]

    var odd: Bool { columns == 0 }
    var rows: Int { odd ? 0 : cells.count / columns }
    var answer: Int { cells[hole] }
    var layout: [Int] { odd ? (choices + [answer]).sorted() : cells + [hole] }

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }
}

struct PatternDeck {
    let level: Level
    let question: String
    private var families = [String: [PatternPuzzle]]()

    init(_ id: String, _ level: Level) {
        self.level = level
        switch id {
        case "ODD_ONE": question = "מה יוצא דופן?"
        case "MOTION_PATTERNS": question = "מה הצורה הבאה?"
        case "VISUAL_MATRIX": question = "מה חסר בלוח?"
        case "SHAPE_ANALOGY": question = "איזו צורה משלימה את הקשר?"
        case "PATTERN_PATCH": question = "מה החלק החסר?"
        case "PAPER_FOLDING": question = "היכן יהיו החורים?"
        default: preconditionFailure("Unknown visual reasoning lesson \(id)")
        }
        let name = "pattern_" + id.lowercased()
        guard let url = Bundle.main.url(forResource: name, withExtension: "txt"),
              let text = try? String(contentsOf: url, encoding: .utf8) else {
            preconditionFailure("Missing \(name) deck")
        }
        var header = [String]()
        for line in text.split(whereSeparator: \.isNewline) {
            if line.hasPrefix("@") {
                header = line.dropFirst().split(separator: "|").map(String.init)
            } else if header[1].contains(String(level.rawValue)) {
                let halves = line.split(separator: "/")
                let cells = halves[0].split(separator: " ")
                let puzzle = PatternPuzzle(
                    family: header[0], columns: Int(header[2])!, source: header[3], clue: header[4],
                    cells: cells.map { Int($0.drop(while: { $0 == "?" }))! },
                    hole: cells.firstIndex { $0.hasPrefix("?") }!,
                    choices: halves[1].split(separator: " ").map { Int($0)! }
                )
                families[puzzle.family, default: []].append(puzzle)
            }
        }
    }

    func deal() -> [PatternPuzzle] {
        var random = SystemRandomNumberGenerator()
        return deal(using: &random)
    }

    func deal<R: RandomNumberGenerator>(using random: inout R) -> [PatternPuzzle] {
        var decks = families
        let names = decks.keys.sorted()
        for name in names {
            var seen = Set<[Int]>()
            decks[name] = families[name]!.shuffled(using: &random).filter { seen.insert($0.layout).inserted }
        }
        var order = [String]()
        var result = [PatternPuzzle]()
        for _ in 0..<5 {
            if order.isEmpty { order = names.shuffled(using: &random) }
            var puzzle = decks[order.removeLast()]!.removeLast()
            let count = level == .little && !puzzle.odd ? 3 : 4
            let distractors = puzzle.choices.shuffled(using: &random).prefix(count - 1)
            puzzle.choices = ([puzzle.answer] + distractors).shuffled(using: &random)
            result.append(puzzle)
        }
        return result
    }
}
