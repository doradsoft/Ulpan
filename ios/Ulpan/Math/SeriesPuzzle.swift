import Foundation

struct SeriesPuzzle: Equatable {
    static let pieces = [
        ("series_circle", "עיגול"), ("series_triangle", "משולש"), ("series_star", "כוכב"),
        ("series_square", "ריבוע"), ("series_heart", "לב"), ("series_diamond", "מעוין")
    ]
    let terms: [Int]
    let choices: [Int]
    let period: Int

    var symbols: Bool { period > 0 }
    var answer: Int { terms.last! }
    var difference: Int { terms[1] - terms[0] }
    var question: String { symbols ? "איזה סמל ממשיך את הדגם?" : "מה המספר הבא?" }
    var tip: String {
        symbols ? "חפשו דגם שחוזר על עצמו" : "בכל צעד מוסיפים או מחסרים את אותו מספר"
    }
    var rule: String {
        if symbols { return "הדגם חוזר בכל \(period) סמלים" }
        return difference > 0 ? "בכל צעד מוסיפים \(difference)" : "בכל צעד מחסרים \(-difference)"
    }

    func clue(at index: Int) -> Bool {
        symbols && index < terms.count - 1 && (terms.count - 1 - index).isMultiple(of: period)
    }

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }

    func reading(_ value: Int) -> Reading {
        if symbols { return Reading.lookup(Self.pieces[value].1)! }
        if value == 0 { return Reading("א|פס", "ʔˈe|fes") }
        if value < 0 {
            let positive = reading(-value)
            return Reading("מי|נוס \(positive.spelling)", "mˈi|nus \(positive.pronunciation)")
        }
        // Use the same standalone numerals as addition, including construct forms for 12 and 13.
        if value < 10 || value.isMultiple(of: 10) { return Reading.lookup(mathNumber(value))! }
        let ones = value % 10
        if value < 20 {
            let first = ones == 2 ? Reading("שתים", "ʃtˈejm") : ones == 3 ? Reading("שלוש", "ʃlˈoʃ") : reading(ones)
            return Reading("\(first.spelling) עש|רה", "\(first.pronunciation) ʔes|ʁˈe")
        }
        let first = reading(value - ones), last = reading(ones)
        return Reading("\(first.spelling) ו|\(last.spelling)", "\(first.pronunciation) ve|\(last.pronunciation)")
    }

    static func deal(_ id: String, _ level: Level) -> [Self] {
        if id == "SYMBOL_SERIES" {
            let motifs = [
                ["01"], ["001", "011", "010", "012"],
                ["0011", "0102", "0120", "0112", "0123"],
                ["00102", "01021", "01210", "01203", "01123", "01231"]
            ][level.rawValue].shuffled()
            let pool = Array(pieces.indices)
            let choiceCount = min(4, level.rawValue + 2)
            return pool.shuffled().prefix(5).enumerated().map { stage, first in
                let palette = [first] + pool.filter { $0 != first }.shuffled()
                let pattern = motifs[stage % motifs.count].map { palette[$0.wholeNumberValue!] }
                let count = 2 * pattern.count + Int.random(in: pattern.indices)
                let terms = (0...count).map { pattern[$0 % pattern.count] }
                return Self(terms: terms, choices: palette.prefix(choiceCount).shuffled(), period: pattern.count)
            }
        }
        precondition(id == "ARITHMETIC_SERIES" && level != .baby)
        let starts: [(Int, Int)]
        if level == .little {
            // Any five of these totals include 9 or 10, allowing a step of two.
            let totals = (5...10).shuffled().prefix(5)
            let byTwos = totals.filter { $0 >= 9 }.randomElement()!
            starts = totals.map { end in
                let step = end == byTwos || end >= 9 && Bool.random() ? 2 : 1
                return (end - 4 * step, step)
            }
        } else {
            let steps = (level == .big ? 2...10 : 4...18).shuffled()
            let signs = [1, 1, -1, -1, Bool.random() ? 1 : -1].shuffled()
            starts = steps.prefix(5).enumerated().map { index, magnitude in
                let step = signs[index] * magnitude
                let first: Int
                if level == .teen {
                    first = Int.random(in: (1 - magnitude)..<magnitude) - step * Int.random(in: 1...3)
                } else {
                    first = Int.random(in: 1...(90 - 4 * magnitude)) + (step < 0 ? 4 * magnitude : 0)
                }
                return (first, step)
            }
        }
        return starts.map { first, step in
            let terms = (0...4).map { first + $0 * step }
            let answer = terms[4]
            let range = level == .little ? 1...10 : level == .big ? 1...99 : -99...99
            let near = Set([-1, 1, -2, 2, -3, 3, step, -2 * step].map { answer + $0 })
            let wrong = near.filter { range.contains($0) && !terms.contains($0) }.shuffled()
            let extra = range.filter { !terms.contains($0) && !near.contains($0) }.shuffled()
            let count = level == .little ? 3 : 4
            let options = [answer] + (wrong + extra).prefix(count - 1)
            return Self(terms: terms, choices: options.shuffled(), period: 0)
        }
    }
}
