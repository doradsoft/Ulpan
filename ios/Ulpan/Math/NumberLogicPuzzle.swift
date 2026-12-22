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
    var quantities: (left: Int, right: Int)?

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }

    func completed(_ line: String) -> String {
        line.replacingOccurrences(of: blank, with: answer)
    }

    static func deal(_ id: String, _ level: Level) -> [Self] {
        precondition(level == .big || level == .teen || (level == .little && id == "INEQUALITIES"))
        return NumberLogicDealer(level: level).deal(id)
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
            let templates = (0..<6).shuffled()
            return items.shuffled().prefix(5).enumerated().map { picture(templates[$0], $1.shuffled()) }.shuffled()
        case "HIDDEN_DIGIT":
            let icons = ["♥", "♣", "★", "♦", "●", "▲"].shuffled()
            let schemas = (0..<10).shuffled()
            return (1...9).shuffled().prefix(5).enumerated().map { hidden(schemas[$0], $1, icons[$0]) }.shuffled()
        case "INEQUALITIES":
            return inequalities()
        default:
            preconditionFailure("Unsupported number logic game")
        }
    }

    private func numbers(
        _ answer: Int, _ tip: String, _ clue: String, lines: [String] = [],
        prompt: NumberPrompt = .missing, blank: String = "?", diagram: NumberDiagram? = nil,
        extraWrong: [Int] = []
    ) -> NumberLogicPuzzle {
        let range = prompt == .digit ? 1...9 : prompt == .integer ? (answer - 6)...(answer + 6) : max(0, answer - 5)...(answer + 5)
        var picked: [Int] = []
        for candidate in extraWrong.shuffled() + range.shuffled() {
            if candidate == answer || picked.contains(candidate) { continue }
            if prompt == .digit && !(1...9).contains(candidate) { continue }
            if prompt != .integer && candidate < 0 { continue }
            picked.append(candidate)
            if picked.count == 3 { break }
        }
        let choices = ([answer] + picked).shuffled().map { String($0) }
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
            let k = Int.random(in: 2...(teen ? 8 : 5))
            let subtract = teen && Bool.random()
            let offset = teen ? Int.random(in: 1...5) : (Bool.random() ? Int.random(in: 1...4) : 0)
            let minIn = subtract ? max(1, (offset + k) / k) : 1
            var inputs = Array((minIn...(minIn + 10)).shuffled().prefix(machine ? 5 : 6))
            if !machine { inputs.sort() }
            let rows = inputs.map { [$0, k * $0 + (subtract ? -offset : offset)] }
            let tip = machine ? "אותו כלל בכל החצים" : "בכל מדרגה עוברים מלמטה למעלה באותו כלל"
            let rule: String = if offset == 0 { "כופלים ב־\(k)" }
                else if subtract { "כופלים ב־\(k) ומחסרים \(offset)" }
                else { "כופלים ב־\(k) ומוסיפים \(offset)" }
            return board(rows, Bool.random() ? 0 : 1, tip, rule)
        case .houses:
            let maxValue = teen ? 20 : 10
            let rows = (0..<3).map { _ -> [Int] in
                let floors = (0..<4).map { _ in Int.random(in: 1...maxValue) }
                return floors + [floors.reduce(0, +)]
            }
            let missing = teen || Bool.random() ? Int.random(in: 0...3) : 4
            return board(rows, missing, "בכל בית מחברים את כל המספרים שבקומות",
                         missing < 4 ? "חסרו מהגג את סכום הקומות הגלויות" : "כתבו בגג את סכום הקומות")
        case .pairs, .triangles:
            let pairs = shape == .pairs
            let offset = teen && Bool.random() ? Int.random(in: 1...4) : 0
            let operands = (2...9).shuffled()
            let rows = operands.prefix(pairs ? 4 : 3).enumerated().map { i, a -> [Int] in
                let b = operands[i + 4]
                return [a, b, a * b - offset]
            }
            let tip = pairs ? "בעיגול הקטן מופיעה תוצאת הפעולה" : "מהבסיס לקודקוד פועלים באותו כלל"
            let rule = offset > 0 ? "כופלים את שני המספרים ומחסרים \(offset)" : "כופלים את שני המספרים"
            let hideBase = (pairs && Bool.random()) || teen || Bool.random()
            return board(rows, hideBase ? Int.random(in: 0...1) : 2, tip, rule)
        }
    }

    private func picture(_ template: Int, _ icons: [String]) -> NumberLogicPuzzle {
        let (x, y, z) = (icons[0], icons[1], icons[2])
        let values = (2...8).shuffled()
        let (b, c, extra) = (values[0], values[1], values[2])
        let a = b * c
        var rows: [String] = []
        let answer: Int
        var wrong: [Int] = []
        switch template % 6 {
        case 0:
            rows = ["\(x) + \(x) = \(2 * a)", "\(y) + \(x) = \(a + b)", "\(x) ÷ \(y) = \(z)"]
            if teen {
                rows.append("\(z) + \(x) × \(y) = ?")
                answer = c + a * b
                wrong = [(c + a) * b, a + b + c]
            } else {
                rows.append("\(x) + \(y) + \(z) = ?")
                answer = a + b + c
            }
        case 1:
            rows = ["\(x) × \(extra) = \(a * extra)", "\(x) − \(y) = \(a - b)", "\(y) × \(z) = \(x)", "\(y) + \(z) + ? = \(x)"]
            answer = a - b - c
            wrong = [a - b + c, a + b - c]
        case 2:
            rows = ["\(y) + \(y) + \(y) = \(3 * b)", "\(y) × \(z) = \(a)", "\(x) − \(z) = \(a - c)"]
            if teen {
                rows.append("\(x) × \(z) − \(y) = ?")
                answer = a * c - b
                wrong = [a * (c - b), a * b - c]
            } else {
                rows.append("\(x) + \(z) − \(y) = ?")
                answer = a + c - b
                wrong = [a - c + b]
            }
        case 3:
            rows = ["\(z) × \(extra) = \(c * extra)", "\(y) + \(z) = \(b + c)", "\(x) = \(y) × \(z)"]
            if teen {
                rows.append("\(y) + \(z) × \(x) = ?")
                answer = b + c * a
                wrong = [(b + c) * a, a + b * c]
            } else {
                rows.append("\(x) − \(y) + \(z) = ?")
                answer = a - b + c
                wrong = [a - b - c]
            }
        case 4:
            rows = ["\(x) + \(y) = \(a + b)", "\(y) + \(y) = \(2 * b)", "\(x) ÷ \(y) = \(z)", "\(y) + \(z) + ? = \(x)"]
            answer = a - b - c
            wrong = [a + b - c]
        default:
            rows = ["\(z) + \(z) = \(2 * c)", "\(x) ÷ \(z) = \(y)", "\(x) + \(z) = \(a + c)"]
            if teen {
                rows.append("\(x) − \(y) × \(z) + \(extra) = ?")
                answer = extra
                wrong = [a - b, c + extra]
            } else {
                rows.append("\(x) + \(y) − \(z) = ?")
                answer = a + b - c
                wrong = [a - b + c]
            }
        }
        let clue = "\(x) = \(a)     \(y) = \(b)     \(z) = \(c)"
        return numbers(answer, "לכל ציור ערך קבוע בכל השורות", clue, lines: rows, extraWrong: wrong)
    }

    private func hidden(_ schema: Int, _ digit: Int, _ icon: String) -> NumberLogicPuzzle {
        let n = Int.random(in: digit...9)
        let k = Int.random(in: 2...9)
        let equation: String
        switch schema % 10 {
        case 0: equation = "\(icon)\(n) − \(icon) = \(icon)\(n - digit)"
        case 1: equation = "\(icon)\(icon) × \(icon) = \(11 * digit * digit)"
        case 2: equation = "\(icon)\(k) + \(k)\(icon) = \(11 * (digit + k))"
        case 3: equation = teen ? "\(icon)\(k)\(icon) − \(icon) = \(100 * digit + 10 * k)" : "\(icon)\(icon) − \(icon) = \(10 * digit)"
        case 4: equation = teen ? "\(k)\(icon)\(icon) + \(icon) = \(100 * k + 12 * digit)" : "\(k)\(icon) × \(icon) = \((10 * k + digit) * digit)"
        case 5: equation = "\(icon)\(icon) + \(icon) = \(12 * digit)"
        case 6: equation = "\(icon)\(k) × \(k) = \((10 * digit + k) * k)"
        case 7: equation = "\(icon)0 − \(icon) = \(9 * digit)"
        case 8: equation = "\(k)\(icon) + \(icon) = \(10 * k + 2 * digit)"
        default: equation = teen ? "\(icon)\(icon)\(icon) ÷ \(icon) = 111" : "\(icon)\(icon) + \(icon)\(icon) = \(22 * digit)"
        }
        let unique = schema % 10 == 9 && teen ? "\(icon)\(k)\(icon) + \(icon) = \(100 * digit + 10 * k + 2 * digit)" : equation
        let clue = [1, 3, 5, 9].contains(schema % 10) ? "שתי ספרות זהות יוצרות כפולה של 11" :
            "הציבו את אותה ספרה בכל הסמלים ובדקו את האחדות"
        return numbers(digit, "בכל מקום הסמל מחליף את אותה ספרה", clue,
                       lines: [unique], prompt: .digit, blank: icon)
    }

    private func comparisons(_ signs: [String]) -> [NumberLogicPuzzle] {
        // Distinct smaller values prevent a repeat even with the operands reversed.
        let pairs = (1...8).shuffled().prefix(4).enumerated().map { i, smaller in
            let larger = Int.random(in: (smaller + 1)...9)
            return i < 2 ? (smaller, larger) : (larger, smaller)
        }
        let same = Int.random(in: 1...9)
        return (pairs + [(same, same)]).shuffled().map { left, right in
            let sign = left < right ? "<" : left > right ? ">" : "="
            return NumberLogicPuzzle(prompt: .sign, tip: "ספרו את הנקודות בכל צד",
                clue: "הפתח פונה לצד שיש בו יותר נקודות. לשוויון בחרו בסימן =",
                choices: signs.shuffled(), answer: sign, lines: ["\(left) ? \(right)"], quantities: (left, right))
        }
    }

    private func inequalities() -> [NumberLogicPuzzle] {
        let signs = ["<", "=", ">"].shuffled()
        if little { return comparisons(signs) }
        let bases = (teen ? (-5...13).filter { $0 != 0 } : Array(4...13)).shuffled()
        return bases.prefix(5).enumerated().map { i, x -> NumberLogicPuzzle in
            let a = Int.random(in: 2...5)
            let b = Int.random(in: 2...6)
            if i < (teen ? 1 : 3) {
                let sign = signs[i]
                let delta = sign == "<" ? 1 : sign == ">" ? -1 : 0
                let absX = abs(x)
                let line: String
                if teen {
                    line = Bool.random()
                        ? "\(a) − \(b) × \(absX) ? \(a + delta) − \(b * absX)"
                        : "\(a * absX + b) − \(b) ? \(a * absX + delta)"
                } else {
                    line = Bool.random()
                        ? "\(absX) × \(a) ? \(absX * a + delta - b) + \(b)"
                        : "\(absX * a + b) − \(b) ? \(absX * a + delta)"
                }
                let tip = "השוו את שני הצדדים"
                let clue = "הפתח פונה לצד הגדול. לשוויון בחרו בסימן ="
                return NumberLogicPuzzle(prompt: .sign, tip: tip, clue: clue, choices: signs.shuffled(),
                    answer: sign, lines: [line])
            }
            let desc = Bool.random()
            let line: String
            let clue: String
            if !teen {
                let low = a * (x - 1), high = a * (x + 1)
                line = desc ? "\(high) > \(a) × x > \(low)" : "\(low) < \(a) × x < \(high)"
                clue = "חלקו את שני הגבולות ב־\(a)"
            } else if i.isMultiple(of: 2) {
                let low = b * (x - 1), high = b * (x + 1)
                let fmt: (Int) -> String = { $0 >= 0 ? "+ \($0)" : "− \(-$0)" }
                line = desc
                    ? "\(a)×x \(fmt(high)) > \(a + b)×x > \(a)×x \(fmt(low))"
                    : "\(a)×x \(fmt(low)) < \(a + b)×x < \(a)×x \(fmt(high))"
                clue = "חסרו מכל שלושת האגפים את הביטוי \(a)x"
            } else {
                let top = a * (x + b)
                let low = a * (b - 1), high = a * (b + 1)
                line = desc ? "\(high) > \(top) − \(a) × x > \(low)" : "\(low) < \(top) − \(a) × x < \(high)"
                clue = "כשמחלקים במספר שלילי הופכים את סימני האי־שוויון"
            }
            return numbers(x, "מצאו ערך שלם של x שמקיים את שני התנאים", clue,
                           lines: [line], prompt: .integer, blank: "x", extraWrong: [x - 1, x + 1, -x])
        }.shuffled()
    }
}
