import SwiftUI

enum ShelfObject: Equatable {
    case food(String, Int)
    case fruit(Int, Bool)
    case biscuit(Int, Int)

    static let colors = [0, 2, 3, 4, 5, 7]
    static let fruitArt = ["fruit_strawberry", "fruit_banana", "fruit_pear", "fruit_plum", "fruit_apricot", "fruit_guava"]
    static let otherNames = ["תות", "בננה", "אגס", "שזיף", "משמש", "גויאבה"]
    static let shapes = ["עיגול", "משולש", "ריבוע", "כוכב", "לב", "אליפסה מאורכת", "מלבן", "מעוין", "מחומש", "משושה"]
    static let masculine = ["", "", "שני", "שלושה", "ארבעה", "חמישה", "שישה", "שבעה", "שמונה", "תשעה",
                            "עשרה", "אחד עשר", "שנים עשר"]

    var spoken: String {
        switch self {
        case let .food(pack, n):
            if pack == "shelf_yogurt" { return n == 1 ? "גביע יוגורט אחד" : "\(Self.masculine[n]) גביעי יוגורט" }
            if n == 1 { return pack == "shelf_egg" ? "ביצה אחת" : "בננה אחת" }
            let number = n == 2 ? "שתי" : mathNumber(n)
            return number + (pack == "shelf_egg" ? " ביצים" : " בננות")
        case let .fruit(i, second):
            if second { return Self.otherNames[i] }
            return i == 5 ? "אשכולית" : MathLibrary.shared.colors[Self.colors[i]].item
        case let .biscuit(i, _): return Self.shapes[i]
        }
    }

    var value: Int {
        switch self {
        case let .food(_, n), let .fruit(n, _), let .biscuit(n, _): return n
        }
    }
}

struct ShelfCalculation {
    let prompt: String
    let speech: String
    let answer: Int
    var mistakes: [Int] = []

    static func phase(_ id: String, level: Level) -> [Self] {
        let teen = level == .teen
        let values: [Int]
        switch (id, level) {
        case ("SHELF_ADD", .teen), ("SHELF_SUBTRACT", .teen): values = (3...12).filter { $0 != 10 }
        case ("SHELF_ADD", .little): values = Array(3...8)
        case ("SHELF_ADD", _): values = Array(6...12)
        case ("SHELF_SUBTRACT", _): values = Array(2...10)
        case ("SHELF_MULTIPLY", .teen): values = Array(5...12)
        case ("SHELF_MULTIPLY", _): values = [4, 6, 8, 9, 10, 12]
        case ("SHELF_POWER", _): values = Array(3...12)
        default: return []
        }
        let draws = values.shuffled().prefix(4)
        let cubes = draws.filter { $0 <= 9 }.prefix(2)
        return draws.map { value in
            let known = Int.random(in: 2...7) * 10 + Int.random(in: min(9, 10 - value % 10)...9)
            switch id {
            case "SHELF_ADD":
                if teen {
                    return Self(prompt: "\(known) + ? = \(known + value)",
                                speech: "\(mathNumber(known)) ועוד כמה שווה \(mathNumber(known + value))",
                                answer: value, mistakes: [value + 10, value - 10])
                }
                let minimum = level == .little ? 1 : 2
                let a = Int.random(in: minimum...(value - minimum)), b = value - a
                return Self(prompt: "\(a) + \(b)", speech: "\(mathNumber(a)) ועוד \(mathNumber(b))",
                            answer: value, mistakes: [abs(a - b)])
            case "SHELF_SUBTRACT":
                let b = teen ? known : Int.random(in: 2...(14 - value))
                let a = b + value
                return Self(prompt: "\(a) − \(b)", speech: "\(mathNumber(a)) פחות \(mathNumber(b))",
                            answer: value, mistakes: [a + b, abs(a % 10 - b % 10)])
            case "SHELF_MULTIPLY":
                if teen {
                    let a = (4...12).filter { $0 != value }.randomElement()!
                    return Self(prompt: "\(a) × ? = \(a * value)",
                                speech: "\(mathNumber(a)) כפול כמה שווה \(mathNumber(a * value))",
                                answer: value, mistakes: [a])
                }
                let factor = (2..<value).filter { value % $0 == 0 }.randomElement()!
                let b = value / factor
                return Self(prompt: "\(factor) × \(b)", speech: "\(mathNumber(factor)) כפול \(mathNumber(b))",
                            answer: value, mistakes: [factor + b, value - factor, value - b])
            default:
                let cube = cubes.contains(value)
                let result = value * value * (cube ? value : 1)
                return Self(prompt: (cube ? "?³" : "?²") + " = \(result)",
                            speech: "כמה בחזקת \(cube ? "שלוש" : "שתיים") שווה \(mathNumber(result))",
                            answer: value, mistakes: [result / (cube ? 3 : 2), cube ? 3 : 2])
            }
        }
    }
}

struct ShelfLesson {
    let question, prompt, speech: String
    let objects: [ShelfObject]
    let targets: Set<Int>
    var correct: ShelfObject { objects[targets.min()!] }

    static func deal(_ id: String, level: Level) -> [Self] {
        let index = level.rawValue
        let sizes = [[8, 8, 10], [8, 10, 12], [10, 10, 12], [10, 12, 12]][index]
        let options: [Int]
        switch id {
        case "SHELF_SHAPES": options = [0...4, 0...6, 0...9, 5...9][index].shuffled()
        case "SHELF_COLORS": options = (0..<6).shuffled()
        default: options = [1...5, 3...8, 4...12, 7...12][index].shuffled()
        }
        var rounds: [Self] = []
        for phase in 0..<3 {
            let exercises = ShelfCalculation.phase(id, level: level)
            var four = (0..<4).shuffled().map { n -> Self in
                let answer = options[(phase * 4 + n) % options.count]
                let task = exercises.isEmpty ? nil : exercises[n]
                return make(id, level: level, amount: sizes[phase], win: phase + 2,
                            answer: task?.answer ?? answer, exercise: task)
            }
            if rounds.last?.prompt == four.first?.prompt {
                let repeated = four.removeFirst()
                four.append(repeated)
            }
            rounds += four
        }
        return rounds
    }

    private static func make(_ id: String, level: Level, amount: Int, win: Int, answer: Int,
                             exercise: ShelfCalculation?) -> Self {
        let question, prompt: String
        let matches: [ShelfObject], others: [ShelfObject]
        switch id {
        case "SHELF_COLORS":
            question = "מצאו את כל הפירות בצבע הזה"
            prompt = MathLibrary.shared.colors[ShelfObject.colors[answer]].label
            func fruits(_ i: Int) -> [ShelfObject] { [ShelfObject.fruit(i, true), .fruit(i, false)].shuffled() }
            matches = fruits(answer)
            let close: [Int] = [0, 1, 4].contains(answer) ? [0, 4, 1] : answer == 2 ? [2, 1, 4] : [5, 3, 0]
            var seen: Set<Int> = [answer]
            let groups = (close + (0..<6).shuffled()).filter { seen.insert($0).inserted }.map(fruits)
            others = (groups.map { $0[0] } + groups.map { $0[1] }).prefix(amount - 2).shuffled()
        case "SHELF_SHAPES":
            question = "מצאו את כל העוגיות בצורה הזאת"
            prompt = ShelfObject.shapes[answer]
            let close = [[5, 4], [7, 8], [6, 7], [8, 9], [5, 0], [0, 6], [7, 5], [6, 9], [9, 3], [8, 7]]
            let pool = level == .baby ? (0...4).shuffled() : close[answer] + (0...9).shuffled()
            var seen: Set<Int> = [answer]
            if answer == 6 || answer == 7 { seen.insert(2) }
            let count = amount - win - 2
            let wrong = Array(pool.filter { seen.insert($0).inserted }.prefix((count + 1) / 2))
            let limit = [7, 20, 55, 179][level.rawValue]
            var turns = (-limit...limit).shuffled()
            matches = (0..<win).map { _ in .biscuit(answer, turns.removeLast()) }
            let cookies = (0..<count).map { ShelfObject.biscuit(wrong[$0 % wrong.count], turns.removeLast()) }
            let fruit = (0..<6).shuffled().prefix(2).map { ShelfObject.fruit($0, Bool.random()) }
            others = (cookies + fruit).shuffled()
        default:
            if exercise == nil { question = "מצאו את כל הקבוצות המתאימות" }
            else if level == .teen && id != "SHELF_SUBTRACT" { question = "מהו המספר החסר? מצאו את כל ההתאמות" }
            else { question = "פתרו ומצאו את כל ההתאמות" }
            prompt = exercise?.prompt ?? String(answer)
            let limit = [5, 9, 12, 12][level.rawValue]
            func packs(_ n: Int) -> [String] {
                (n == 12 ? ["shelf_banana", "shelf_yogurt"] : ["shelf_egg", "shelf_banana", "shelf_yogurt"]).shuffled()
            }
            let containers = packs(answer)
            matches = (0..<win).map { .food(containers[$0 % containers.count], answer) }
            let pool = (1...limit).filter { $0 != answer }.shuffled().sorted { abs($0 - answer) < abs($1 - answer) }
            let mistakes = exercise?.mistakes.filter { pool.contains($0) && abs($0 - answer) > 1 } ?? []
            var seen: Set<Int> = []
            let count = amount - win
            let order = [answer - 1, answer + 1] + Array(mistakes.prefix(1)) + pool
            let wrong = Array(order.filter { pool.contains($0) && seen.insert($0).inserted }.prefix(max(3, (count + 1) / 2)))
            var distractors: [ShelfObject] = []
            for i in 0..<count {
                let value = wrong[i % wrong.count]
                let pack = packs(value).first { !distractors.contains(.food($0, value)) }!
                distractors.append(.food(pack, value))
            }
            others = distractors.shuffled()
        }
        let upper = (matches.count + Int.random(in: 0...1)) / 2
        let fillers = amount / 2 - upper
        let a = (Array(matches.prefix(upper)) + Array(others.prefix(fillers))).shuffled()
        let b = (Array(matches.dropFirst(upper)) + Array(others.dropFirst(fillers))).shuffled()
        let objects = a + b
        let targets = Set(objects.indices.filter { matches.contains(objects[$0]) })
        let words = exercise?.speech ?? (id == "SHELF_NUMBERS" ? mathNumber(answer) : prompt)
        return Self(question: question, prompt: prompt, speech: words, objects: objects, targets: targets)
    }
}
