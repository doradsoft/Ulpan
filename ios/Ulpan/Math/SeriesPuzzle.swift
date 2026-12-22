import Foundation

struct SeriesPuzzle: Equatable {
    static let pieces = [
        ("series_circle", "עיגול"), ("series_triangle", "משולש"), ("series_star", "כוכב"),
        ("series_square", "ריבוע"), ("series_heart", "לב"), ("series_diamond", "מעוין")
    ]
    let terms: [Int]
    let choices: [Int]
    let period: Int
    let hole: Int

    init(terms: [Int], choices: [Int], period: Int, hole: Int? = nil) {
        self.terms = terms
        self.choices = choices
        self.period = period
        self.hole = hole ?? (terms.count - 1)
    }

    var symbols: Bool { period > 0 }
    var answer: Int { terms[hole] }
    var difference: Int { terms[1] - terms[0] }
    var question: String {
        symbols ? "איזה סמל ממשיך את הדגם?" : "מה המספר הבא?"
    }
    var tip: String {
        symbols ? "חפשו דגם שחוזר על עצמו" : "בכל צעד מוסיפים או מחסרים את אותו מספר"
    }
    var rule: String {
        if symbols { return "הדגם חוזר בכל \(period) סמלים" }
        return difference > 0 ? "בכל צעד מוסיפים \(difference)" : "בכל צעד מחסרים \(-difference)"
    }

    func clue(at index: Int) -> Bool {
        symbols && index != hole && abs(hole - index).isMultiple(of: period)
    }

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }

    func reading(_ value: Int) -> Reading {
        if symbols { return Reading.lookup(Self.pieces[value].1)! }
        return spokenNumber(value)
    }

    static func deal(_ id: String, _ level: Level) -> [Self] {
        if id == "SYMBOL_SERIES" {
            let motifs = [
                ["01"],
                ["001", "011", "010", "012", "021"],
                ["0011", "0102", "0120", "0112", "0123", "0012", "0122", "0212"],
                ["00102", "01021", "01210", "01203", "01123", "01231", "00121", "01230", "02102"]
            ][level.rawValue].shuffled()
            let pool = Array(pieces.indices)
            let choiceCount = min(4, level.rawValue + 2)
            return pool.shuffled().prefix(5).enumerated().map { stage, first in
                let palette = [first] + pool.filter { $0 != first }.shuffled()
                let pattern = motifs[stage % motifs.count].map { palette[$0.wholeNumberValue!] }
                let count = 2 * pattern.count + Int.random(in: pattern.indices)
                let terms = (0...count).map { pattern[$0 % pattern.count] }
                let hole = terms.count - 1
                let answer = terms[hole]
                let used = Array(Set(pattern).filter { $0 != answer }).shuffled()
                let unused = palette.filter { $0 != answer && !used.contains($0) }.shuffled()
                let choices = ([answer] + (used + unused).prefix(choiceCount - 1)).shuffled()
                return Self(terms: terms, choices: choices, period: pattern.count, hole: hole)
            }
        }
        precondition(id == "ARITHMETIC_SERIES" && level != .baby)
        let starts: [(Int, Int, Int)]
        if level == .little {
            let totals = (5...10).shuffled().prefix(5)
            let byTwos = totals.filter { $0 >= 9 }.randomElement()!
            starts = totals.map { end in
                let step = end == byTwos || end >= 9 && Bool.random() ? 2 : 1
                return (end - 4 * step, step, 5)
            }
        } else {
            let steps = (level == .big ? 2...10 : 4...18).shuffled()
            let signs = [1, 1, -1, -1, Bool.random() ? 1 : -1].shuffled()
            starts = steps.prefix(5).enumerated().map { index, magnitude in
                let step = signs[index] * magnitude
                let length = Bool.random() ? 5 : 6
                let first: Int
                if level == .teen {
                    if Int.random(in: 0..<4) == 0 {
                        let span = (length - 1) * magnitude
                        let start = -Int.random(in: 1...max(2, 95 - span))
                        first = step > 0 ? start - span : start
                    } else {
                        first = Int.random(in: (1 - magnitude)..<magnitude) - step * Int.random(in: 1...(length - 2))
                    }
                } else {
                    let span = (length - 1) * magnitude
                    let maxStart = max(1, 95 - span)
                    first = Int.random(in: 1...maxStart) + (step < 0 ? span : 0)
                }
                return (first, step, length)
            }
        }
        return starts.map { first, step, length in
            let terms = (0..<length).map { first + $0 * step }
            let hole = (level.rawValue >= 2 && Int.random(in: 0..<10) < 4)
                ? Int.random(in: 1...(length - 2)) : length - 1
            let answer = terms[hole]
            let range = level == .little ? 1...10 : level == .big ? 1...99 : -99...99
            let near = Set([-1, 1, -2, 2, -3, 3, step, -step, -2 * step].map { answer + $0 })
            let wrong = near.filter { range.contains($0) && !terms.contains($0) }.shuffled()
            let extra = range.filter { !terms.contains($0) && !near.contains($0) }.shuffled()
            let count = level == .little ? 3 : 4
            let options = [answer] + (wrong + extra).prefix(count - 1)
            return Self(terms: terms, choices: options.shuffled(), period: 0, hole: hole)
        }
    }
}
