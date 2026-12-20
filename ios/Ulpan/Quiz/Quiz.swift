import Foundation

struct Quiz {
    let group, key, text: String
    let voice: Reading?
    let clue, answer: String
    let choices: [String]
    let counters: [Int]
    let point: [CGFloat]

    var question: String {
        switch key {
        case "where": "באיזו יבשת נמצאת המדינה?"
        case "city": "מה עיר הבירה?"
        case "country": "של איזו מדינה זו עיר הבירה?"
        case "region": "איזו מדינה נמצאת ביבשת?"
        case "word": "מה המילה החסרה?"
        case "pair": "באיזה זוג הקשר דומה?"
        case "fill": "אילו מילים חסרות?"
        case "next": "מה ההמשך המתאים?"
        case "read": "ענו לפי הקטע"
        case "count": "כמה נקודות חסרות?"
        default: preconditionFailure(key)
        }
    }

    var revealed: String {
        if key == "word" { return text.replacingOccurrences(of: "?", with: answer) }
        guard key == "fill" else { return text }
        return answer.components(separatedBy: ", ").reduce(text) { line, word in
            guard let range = line.range(of: "___") else { return line }
            return line.replacingCharacters(in: range, with: word)
        }
    }

    func matches(_ index: Int) -> Bool? {
        choices.indices.contains(index) ? choices[index] == answer : nil
    }

    static func deal(_ id: String, _ level: Level) -> [Self] {
        let file = "quiz_" + id.lowercased()
        guard let url = Bundle.main.url(forResource: file, withExtension: "tsv"),
              let content = try? String(contentsOf: url, encoding: .utf8) else {
            preconditionFailure("Missing question bank " + file)
        }
        let rows = content.split(whereSeparator: \.isNewline).map { $0.components(separatedBy: "\t") }
            .filter { $0[0].contains(String(level.rawValue)) }
        let groups = Dictionary(grouping: rows, by: { $0[1] })
        var seen = Set<String>()
        var result = [Self]()
        for group in groups.values.shuffled() {
            guard let row = group.shuffled().first(where: { seen.insert($0[3]).inserted }) else { continue }
            let text = row[3].replacingOccurrences(of: "~", with: "\n")
            let voice = row[4] == "-" ? nil : Reading(text.replacingOccurrences(of: "\n", with: " "), row[4])
            let wrong = row[7].components(separatedBy: "|").shuffled().prefix(min(3, level.rawValue + 1))
            let counters = row[8] == "dots" ? text.components(separatedBy: " ").compactMap(Int.init) : []
            let point = row[8].components(separatedBy: ",").compactMap { Double($0).map { CGFloat($0) } }
            result.append(Quiz(group: row[1], key: row[2], text: text, voice: voice, clue: row[5], answer: row[6],
                               choices: (Array(wrong) + [row[6]]).shuffled(), counters: counters, point: point))
            if result.count == 5 { break }
        }
        return result
    }
}
