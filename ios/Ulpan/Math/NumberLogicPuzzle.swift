import Foundation

enum NumberFigure: CaseIterable {
    case steps, houses, pairs, triangles, machine
}

enum NumberPrompt: String {
    case missing = "מה המספר החסר?"
    case digit = "איזו ספרה מסתתרת?"
    case sign = "איזה סימן מתאים?"
    case integer = "איזה מספר שלם מתאים?"
}

struct NumberDiagram {
    let figure: NumberFigure
    let rows: [[Int]]
    let missingRow: Int
    let missing: Int
    var answer: Int { rows[missingRow][missing] }
}

struct NumberLogicPuzzle {
    let prompt: NumberPrompt
    let tip: String
    let clue: String
    let choices: [String]
    let answer: String
    var lines: [String] = []
    var blank = "?"
    var diagram: NumberDiagram?

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }

    func completed(_ line: String) -> String {
        line.replacingOccurrences(of: blank, with: answer)
    }

    static func deal(_ id: String, _ level: Level) -> [Self] {
        NumberLogicDealer(level: level).deal(id)
    }
}

private struct NumberLogicDealer {
    let level: Level
    var little: Bool { level == .little }
    var teen: Bool { level == .teen }

    func deal(_ id: String) -> [NumberLogicPuzzle] {
        switch id {
        case "NUMBER_FIGURES":
            return NumberFigure.allCases.shuffled().map(figure)
        case "PICTURE_EQUATIONS":
            let items = [
                ["🍏", "🍓", "🍋"], ["⚽", "🏀", "🎾"], ["🚌", "🚗", "🚲"],
                ["🎻", "🎺", "🎷"], ["🐘", "🐢", "🐬"], ["🌻", "🌷", "🌹"],
                ["🥕", "🍅", "🌽"], ["🐌", "🐝", "🐞"]
            ]
            return items.shuffled().prefix(5).enumerated().map { picture($0, $1.shuffled()) }.shuffled()
        case "HIDDEN_DIGIT":
            let icons = ["♥", "♣", "★", "♦", "●", "▲"].shuffled()
            return (1...(little ? 8 : 9)).shuffled().prefix(5).enumerated().map { hidden($0, $1, icons[$0]) }.shuffled()
        case "INEQUALITIES":
            return inequalities()
        default:
            preconditionFailure("Unsupported number logic game")
        }
    }

    private func numbers(
        _ answer: Int, _ tip: String, _ clue: String, lines: [String] = [],
        prompt: NumberPrompt = .missing, blank: String = "?", diagram: NumberDiagram? = nil
    ) -> NumberLogicPuzzle {
        let range = prompt == .digit ? 1...9 : max(0, answer - 5)...(answer + 5)
        let others = range.filter { $0 != answer }.shuffled().prefix(little ? 2 : 3)
        let choices = ([answer] + others).shuffled().map { String($0) }
        return NumberLogicPuzzle(prompt: prompt, tip: tip, clue: clue, choices: choices,
                                 answer: String(answer), lines: lines, blank: blank, diagram: diagram)
    }

    private func figure(_ shape: NumberFigure) -> NumberLogicPuzzle {
        func board(_ rows: [[Int]], _ missing: Int, _ tip: String, _ clue: String) -> NumberLogicPuzzle {
            let d = NumberDiagram(figure: shape, rows: rows, missingRow: Int.random(in: rows.indices), missing: missing)
            return numbers(d.answer, tip, clue, diagram: d)
        }
        switch shape {
        case .steps, .machine:
            let machine = shape == .machine
            let k = little ? 1 : Int.random(in: 2...(teen ? 8 : 5))
            let offset = little ? Int.random(in: 2...8) : teen ? Int.random(in: 1...5) : 0
            var inputs = Array((1...11).shuffled().prefix(machine ? 5 : 6))
            if !machine { inputs.sort() }
            let rows = inputs.map { [$0, k * $0 + offset] }
            let tip = machine ? "אותו כלל בכל החצים" : "בכל מדרגה עוברים מלמטה למעלה באותו כלל"
            let rule = little ? "מוסיפים \(offset) לכל מספר" :
                teen ? "כופלים ב־\(k) ומוסיפים \(offset)" : "כופלים ב־\(k)"
            return board(rows, teen || !machine && Bool.random() ? 0 : 1, tip, rule)
        case .houses:
            let maxValue = little ? 5 : teen ? 20 : 10
            let rows = (0..<3).map { _ -> [Int] in
                let floors = (0..<4).map { _ in Int.random(in: 1...maxValue) }
                return floors + [floors.reduce(0, +)]
            }
            return board(rows, teen ? Int.random(in: 0...3) : 4, "בכל בית מחברים את כל המספרים שבקומות",
                         teen ? "חסרו מהגג את סכום הקומות הגלויות" : "כתבו בגג את סכום הקומות")
        case .pairs, .triangles:
            let pairs = shape == .pairs
            let offset = teen && !pairs && Bool.random() ? Int.random(in: 1...4) : 0
            let operands = (2...9).shuffled()
            let rows = operands.prefix(pairs ? 4 : 3).enumerated().map { i, a -> [Int] in
                let b = operands[i + 4]
                return [a, b, little ? a + b : a * b - offset]
            }
            let tip = pairs ? "בעיגול הקטן מופיעה תוצאת הפעולה" : "מהבסיס לקודקוד פועלים באותו כלל"
            let rule = little ? "מחברים את שני המספרים" :
                offset > 0 ? "כופלים את שני המספרים ומחסרים \(offset)" : "כופלים את שני המספרים"
            let hideBase = pairs || teen || !little && Bool.random()
            return board(rows, hideBase ? Int.random(in: 0...1) : 2, tip, rule)
        }
    }

    private func picture(_ i: Int, _ icons: [String]) -> NumberLogicPuzzle {
        let (x, y, z) = (icons[0], icons[1], icons[2])
        let values = (2...8).shuffled()
        let (b, c, extra) = (values[0], values[1], values[2])
        let a = little ? b + extra : b * c
        let even = i.isMultiple(of: 2)
        var rows = [
            little || even ? "\(x) + \(x) = \(2 * a)" : "\(x) × \(extra) = \(a * extra)",
            little || even ? "\(y) + \(x) = \(a + b)" : "\(x) − \(y) = \(a - b)"
        ]
        if !little { rows.append(even ? "\(x) ÷ \(y) = \(z)" : "\(y) × \(z) = \(x)") }
        let answer: Int
        if little && even {
            rows.append("\(x) + \(y) + \(y) = ?")
            answer = a + 2 * b
        } else if little {
            rows.append("\(y) + ? = \(x)")
            answer = a - b
        } else if teen && even {
            rows.append("\(z) + \(x) × \(y) = ?")
            answer = c + a * b
        } else if even {
            rows.append("\(x) + \(y) + \(z) = ?")
            answer = a + b + c
        } else {
            rows.append("\(y) + \(z) + ? = \(x)")
            answer = a - b - c
        }
        let clue = "\(x) = \(a)     \(y) = \(b)" + (little ? "" : "     \(z) = \(c)")
        return numbers(answer, "לכל ציור ערך קבוע בכל השורות", clue, lines: rows)
    }

    private func hidden(_ i: Int, _ digit: Int, _ icon: String) -> NumberLogicPuzzle {
        let n = Int.random(in: digit...9)
        let k = Int.random(in: 2...(little ? 8 : 9))
        let equation: String
        switch i {
        case 0: equation = "\(icon)\(n) − \(icon) = \(icon)\(n - digit)"
        case 1 where little: equation = "\(icon)\(icon) + \(k) = \(11 * digit + k)"
        case 2 where little: equation = "\(icon)\(k) + \(icon) = \(11 * digit + k)"
        case 4 where little: equation = "\(k)\(icon) + \(icon) = \(10 * k + 2 * digit)"
        case 1: equation = "\(icon)\(icon) × \(icon) = \(11 * digit * digit)"
        case 2: equation = "\(icon)\(k) + \(k)\(icon) = \(11 * (digit + k))"
        case 3: equation = teen ? "\(icon)\(k)\(icon) − \(icon) = \(100 * digit + 10 * k)" :
            "\(icon)\(icon) − \(icon) = \(10 * digit)"
        default: equation = teen ? "\(k)\(icon)\(icon) + \(icon) = \(100 * k + 12 * digit)" :
            "\(k)\(icon) × \(icon) = \((10 * k + digit) * digit)"
        }
        let clue = i == 1 || i == 3 && !teen ? "שתי ספרות זהות יוצרות כפולה של 11" :
            "הציבו את אותה ספרה בכל הסמלים ובדקו את האחדות"
        return numbers(digit, "בכל מקום הסמל מחליף את אותה ספרה", clue,
                       lines: [equation], prompt: .digit, blank: icon)
    }

    private func inequalities() -> [NumberLogicPuzzle] {
        let signs = ["<", "=", ">"].shuffled()
        let bases = (4...13).shuffled()
        return bases.prefix(5).enumerated().map { i, x -> NumberLogicPuzzle in
            let a = Int.random(in: 2...5)
            let b = Int.random(in: 2...6)
            if i < (teen ? 1 : 3) {
                let sign = signs[i]
                let delta = sign == "<" ? 1 : sign == ">" ? -1 : 0
                let line = little ? "\(x) + \(a) ? \(a + delta) + \(x)" :
                    teen ? "\(a) − \(b) × \(x) ? \(a + delta) − \(b * x)" :
                    "\(x) × \(a) ? \(x * a + delta - b) + \(b)"
                let tip = little ? "השוו בלי לחשב את הסכומים" : "השוו את שני הצדדים"
                let clue = little ? "בשני הצדדים מוסיפים \(x). השוו את המספרים האחרים" :
                    "הפתח פונה לצד הגדול. לשוויון בחרו בסימן ="
                return NumberLogicPuzzle(prompt: .sign, tip: tip, clue: clue, choices: signs.shuffled(),
                    answer: sign, lines: [line])
            }
            let line: String
            let clue: String
            if little {
                line = "\(x - 1) < x < \(x + 1)"
                clue = "חפשו את המספר שבין שני הגבולות"
            } else if !teen {
                line = "\(a * (x - 1)) < \(a) × x < \(a * (x + 1))"
                clue = "חלקו את שני הגבולות ב־\(a)"
            } else if i.isMultiple(of: 2) {
                line = "\(a)×x + \(b * (x - 1)) < \(a + b)×x < \(a)×x + \(b * (x + 1))"
                clue = "חסרו מכל שלושת האגפים את הביטוי \(a)x"
            } else {
                let top = a * (x + b)
                line = "\(a * (b - 1)) < \(top) − \(a) × x < \(a * (b + 1))"
                clue = "כשמחלקים במספר שלילי הופכים את סימני האי־שוויון"
            }
            return numbers(x, "מצאו ערך שלם של x שמקיים את שני התנאים", clue,
                           lines: [line], prompt: .integer, blank: "x")
        }.shuffled()
    }
}
