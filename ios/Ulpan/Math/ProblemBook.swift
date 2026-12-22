import Foundation

struct ScratchTable {
    let rows, headers: [String]
}

struct StoryProblem {
    let lines: [Reading]
    let choices: [String]
    let answer, hint, source: String
    let table: ScratchTable?
    var startingCount: Int? = nil

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }
}

enum ProblemBook {
    private static let phrases: [String: Reading] = {
        let url = Bundle.main.url(forResource: "problem_lines", withExtension: "tsv")!
        let data = try! String(contentsOf: url, encoding: .utf8)
        var result = [String: Reading]()
        for row in data.split(whereSeparator: \.isNewline) {
            let parts = row.split(separator: "\t").map(String.init)
            result[parts[0]] = Reading(parts[1], parts[2])
        }
        return result
    }()

    private static func word(_ slot: String) -> Reading {
        if let phrase = phrases[slot] { return phrase }
        // Compound masculine numeral. The digits occupy one highlighted slot.
        let n = Int(slot.dropFirst())!
        let tens = phrases["m\(n / 10 * 10)"]!
        let ones = phrases["m\(n % 10)"]!
        return Reading(String(n), tens.ipa + ",ve" + ones.ipa)
    }

    private static func line(_ key: String, _ slots: String...) -> Reading {
        let phrase = phrases[key]!
        var spelling = phrase.spelling, ipa = phrase.pronunciation
        for slot in slots {
            let token = word(slot)
            spelling.replaceSubrange(spelling.range(of: "@")!, with: token.spelling)
            ipa.replaceSubrange(ipa.range(of: "@")!, with: token.pronunciation)
        }
        return Reading(spelling, ipa)
    }

    private static func options(_ result: Int, _ mistakes: Int...) -> [String] {
        let neighbours: [Int] = [1, 2, 3, 5, 10].flatMap { [result - $0, result + $0] }
        var choices = [result]
        for candidate in mistakes.shuffled() + neighbours.shuffled() where candidate > 0 {
            if !choices.contains(candidate) { choices.append(candidate) }
            if choices.count == 4 { break }
        }
        return choices.shuffled().map { String($0) }
    }

    static func deal(_ id: String, _ level: Level) -> [StoryProblem] {
        switch id {
        case "WORD_PROBLEMS":
            let items = ["cookies", "stickers", "marbles", "sweets", "bananas", "rolls", "notebooks", "cards"]
            let operations = [true, false, true, false, Bool.random()].shuffled()
            var remaining = Array(1...10)
            return zip(items.shuffled(), operations).map { item, add in
                guard level == .little else { return story(item, add, level) }
                let result = remaining.filter { add ? $0 > 1 : $0 < 10 }.randomElement()!
                remaining.removeAll { $0 == result }
                return littleStory(item, add, result)
            }
        case "TRAVEL":
            let riders = ["david", "uri", "yosef", "yaakov", "meir", "yoel", "noam", "amit", "itai", "alon"].shuffled()
            return (0..<5).map { travel(riders[2 * $0], riders[2 * $0 + 1], level == .teen) }
        case "ELECTRIC_POWER":
            let devices = ["motor", "fan", "screen", "speaker", "lamp", "fridge", "oven", "heater", "pump", "mixer"].shuffled()
            let order: [String]
            if level == .teen {
                let extra = ["currentGap", "voltageGap", "powerGap"].randomElement()!
                order = (["currentGap", "voltageGap", "powerGap", "currentGap", extra]).shuffled()
            } else {
                order = (["total", "powerGap", "total", "powerGap", Bool.random() ? "total" : "powerGap"]).shuffled()
            }
            return (0..<5).map { electric(devices[2 * $0], devices[2 * $0 + 1], order[$0]) }
        default:
            preconditionFailure("Unknown word problem game")
        }
    }

    private static func littleStory(_ item: String, _ add: Bool, _ result: Int) -> StoryProblem {
        let start = add ? Int.random(in: 1..<result) : Int.random(in: (result + 1)...10)
        func counted(_ key: String, _ amount: Int) -> Reading {
            amount == 1 ? line(key, "one_\(item)", "f1") : line(key, "f\(amount)", item)
        }
        let rows = [
            counted(start == 1 ? "initialOne" : "initial", start),
            counted(add ? "add" : "take", abs(result - start)),
            line("now", item)
        ]
        let wrong = (1...10).filter { (1...4).contains(abs($0 - result)) }.shuffled().prefix(2)
        let choices = (Array(wrong) + [result]).shuffled().map { String($0) }
        let hint = add ? "הוסיפו את הנקודות הזהובות לירוקות" : "ספרו את הנקודות שלא נמחקו"
        return StoryProblem(lines: rows, choices: choices, answer: String(result), hint: hint,
                            source: "הקשיבו לסיפור ובחרו תשובה", table: nil, startingCount: start)
    }

    private static func story(_ item: String, _ add: Bool, _ level: Level) -> StoryProblem {
        let bags = Int.random(in: 4...9)
        let count = Int.random(in: 5...9)
        let total = bags * count
        var rows = [line("pack", "f\(bags)", "f\(count)", item)]
        // Any seven consecutive amounts include a multiple of three.
        var valid = [(Int, Int)]()
        for delta in 3...9 {
            let remaining = total + (add ? delta : -delta)
            let divisors = level == .teen ? (3...9).filter { remaining % $0 == 0 } : [1]
            for divisor in divisors { valid.append((delta, divisor)) }
        }
        let (change, groups) = valid.randomElement()!
        let clue = "הכפילו את מספר השקיות בכמות שבכל אחת" +
            (add ? ", הוסיפו" : ", החסירו") + (groups > 1 ? " ואז חלקו" : "")
        rows.append(line(add ? "add" : "take", "f\(change)", item))
        if groups > 1 { rows.append(line(add ? "share" : "rest", "f\(groups)")) }
        rows.append(line(groups > 1 ? "each" : "now", item))
        let net = total + (add ? change : -change)
        let result = net / groups
        return StoryProblem(lines: rows, choices: options(result, total / groups, (2 * total - net) / groups),
                            answer: String(result), hint: clue, source: "קראו את הסיפור ובחרו את התשובה", table: nil)
    }

    private static func travel(_ a: String, _ b: String, _ delayStart: Bool) -> StoryProblem {
        let speeds = (delayStart ? [6, 10, 12, 15, 20, 30, 60] : [10, 12, 15, 20, 30]).shuffled()
        let delay = delayStart ? Int.random(in: 3...9) * (Bool.random() ? 1 : -1) : 0
        let km = Int.random(in: 3...12)
        let timeA = km * 60 / speeds[0]
        let other = (3...12).filter { k in
            let arrival = k * 60 / speeds[1] + delay
            return k != km && abs(timeA - arrival) >= 2
        }.randomElement()!
        let timeB = other * 60 / speeds[1] + delay
        let departure = delayStart
            ? line("later", delay > 0 ? b : a, "f\(abs(delay))", delay > 0 ? a : b)
            : line("together")
        let rows = [
            departure,
            line("ride", a, "m\(km)", "m\(speeds[0])"),
            line("ride", b, "m\(other)", "m\(speeds[1])"),
            line("first")
        ]
        let names = [word(a).text, word(b).text]
        let gap = abs(timeA - timeB)
        let withoutDelay = abs(timeA - (timeB - delay))
        let alternatives = (max(2, gap - 5)...(gap + 5)).filter { $0 != gap }
        let wrong = withoutDelay >= 2 && withoutDelay != gap ? withoutDelay : alternatives.randomElement()!
        func choice(_ name: String, _ minutes: Int) -> String { "\(name) · \(minutes) דק׳" }
        let choices = names.flatMap { [choice($0, gap), choice($0, wrong)] }.shuffled()
        let hint = "הכפילו את הדרך ב־60 וחלקו במהירות" + (delayStart ? ". הוסיפו את האיחור" : ". השוו זמנים")
        let table = ScratchTable(rows: names, headers: ["דרך\nק״מ", "מהירות\nקמ״ש", "זמן\nדקות"])
        return StoryProblem(lines: rows, choices: choices, answer: choice(names[timeA < timeB ? 0 : 1], gap),
                            hint: hint, source: "כל רוכב נע במהירות קבועה", table: table)
    }

    private static func electric(_ a: String, _ b: String, _ target: String) -> StoryProblem {
        let volts = [3, 4, 5, 6, 8, 9, 12, 15].shuffled()
        let amps = (3...9).shuffled()
        let i1 = amps[0], i2 = amps[1]
        let v1 = volts.first { $0 * i1 < 100 }!
        let v2 = volts.first { $0 != v1 && $0 * i2 < 100 && $0 * i2 != v1 * i1 }!
        let p1 = v1 * i1, p2 = v2 * i2
        func device(_ name: String, _ v: Int, _ i: Int) -> Reading {
            switch target {
            case "currentGap": return line("current", name, "m\(v * i)", "m\(v)")
            case "voltageGap": return line("voltage", name, "m\(v * i)", "m\(i)")
            default: return line("power", name, "m\(v)", "m\(i)")
            }
        }
        let result: Int
        let clue: String
        switch target {
        case "currentGap":
            result = abs(i1 - i2)
            clue = "חלקו כל הספק במתח והשוו את הזרמים"
        case "voltageGap":
            result = abs(v1 - v2)
            clue = "חלקו כל הספק בזרם והשוו את המתחים"
        case "powerGap":
            result = abs(p1 - p2)
            clue = "הכפילו מתח בזרם לכל מכשיר וחשבו את ההפרש"
        default:
            result = p1 + p2
            clue = "הכפילו מתח בזרם לכל מכשיר וחברו את ההספקים"
        }
        let choices: [String]
        switch target {
        case "currentGap": choices = options(result, i1 + i2, i1, i2)
        case "voltageGap": choices = options(result, v1 + v2, v1, v2)
        case "powerGap": choices = options(result, p1 + p2, Bool.random() ? p1 : p2, result + i1)
        default: choices = options(result, abs(p1 - p2), Bool.random() ? p1 : p2, result + i1)
        }
        let table = ScratchTable(rows: [word(a).text, word(b).text], headers: ["מתח\nוולט", "זרם\nאמפר", "הספק\nואט"])
        return StoryProblem(lines: [device(a, v1, i1), device(b, v2, i2), line(target)],
                            choices: choices, answer: String(result), hint: clue,
                            source: "שני המכשירים פועלים בזרם ישר קבוע", table: table)
    }
}
