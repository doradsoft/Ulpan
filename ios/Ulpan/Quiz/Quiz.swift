import Foundation

struct Quiz {
    let group, key, text: String
    let voice: Reading?
    let clue, answer: String
    let choices: [String]
    let counters: [Int]
    let point: [CGFloat]
    let mapArt: String?
    let art: String?

    var question: String {
        switch key {
        case "city": "מהי עיר הבירה של \(text)?"
        case "country": "\(text) היא עיר הבירה של איזו מדינה?"
        case "word": "מה המילה החסרה?"
        case "pair": "באיזה זוג הקשר דומה?"
        case "fill": "אילו מילים חסרות?"
        case "next": "מה ההמשך המתאים?"
        case "read": "ענו לפי הקטע"
        case "count": "כמה נקודות חסרות?"
        case "opposite": "מה ההפך?"
        case "synonym": "איזו מילה נרדפת?"
        case "plural": "מה צורת הריבוי או הזוגי?"
        case "mezuzah": "כיצד קובעים מזוזה?"
        case "tzitzit": "מה הדין במצוות ציצית?"
        case "tefillin": "כיצד מניחים תפילין?"
        case "after_blessing": "מה הברכה האחרונה?"
        case "kosher_kitchen": "מה הדין במטבח הכשר?"
        case "kosher_signs": "מה דין הכשרות לפי הסימנים?"
        case "creation": "ענו על מעשה בראשית"
        case "animal_diet": "מה אוכל בעל החיים?"
        case "animal_homes": "היכן גר בעל החיים?"
        case "recycling": "לאיזה פח או מקום שייך הפריט?"
        case "road_safety": "מה עלינו לעשות בדרך?"
        case "emergency": "כיצד פועלים בחירום?"
        case "prayer_order": "מה אומרים בסידור ובתפילה?"
        case "shabbat_havdalah": "מה הסדר בשבת ובהבדלה?"
        case "shabbat_melachot": "מה הדין בשמירת שבת?"
        case "terumot": "מה הדין בתרומות ומעשרות?"
        case "hanukkiah": "כיצד מדליקים חנוכייה?"
        case "bein_adam": "כיצד נוהגים בין אדם לחברו?"
        case "gender_numbers": "מה הצורה התקנית בעברית?"
        case "word_roots": "מה השורש או הבניין?"
        case "phonemes": "מה הצליל בראש או בסוף המילה?"
        case "weekdays": "איזה יום בשבוע?"
        case "weather": "מה מצב מזג האוויר?"
        case "moon_phases": "מה מופע הירח?"
        case "shekels": "כמה משלמים או מחזירים?"
        case "shopping": "מה הבחירה הצרכנית הנבונה?"
        case "currency": "איזו המרה או תשובה נכונה?"
        case "digital_clock": "מה השעה בשעון הדיגיטלי?"
        case "digital_duration": "מתי מתחילים, מסיימים או כמה זמן עבר?"
        case "analog_duration": "מה מראים מחוגי השעון?"
        case "length_measure": "מה האורך או המידה הנכונה?"
        case "kitchen_measure": "כמה מודדים או מוסיפים למתכון?"
        case "emotions": "מה מרגיש החבר?"
        case "river_crossing": "כיצד חוצים את הנהר?"
        case "tower_of_hanoi": "מה הצעד במגדלי האנוי?"
        case "magic_squares": "איזה מספר משלים את ריבוע הקסם?"
        case "matchsticks": "איזה מקל מזיזים או מסירים?"
        case "symmetry": "מה הסימטרייה הנכונה?"
        case "rhymes": "איזו מילה מתחרזת?"
        default: preconditionFailure(key)
        }
    }

    var revealed: String {
        if key == "word" { return text.replacingOccurrences(of: "?", with: answer) }
        if key == "opposite" || key == "synonym" { return "\(text) ↔ \(answer)" }
        if key == "plural" { return "\(text) ← \(answer)" }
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
            let coords = row[8].components(separatedBy: ",")
            let mapArt = coords.count == 3 ? "world_" + coords[2] : nil
            let point = coords.prefix(2).compactMap { Double($0).map { CGFloat($0) } }
            let art = row[8].hasPrefix("art:") ? String(row[8].dropFirst(4)) : nil
            result.append(Quiz(group: row[1], key: row[2], text: text, voice: voice, clue: row[5], answer: row[6],
                               choices: (Array(wrong) + [row[6]]).shuffled(), counters: counters, point: point, mapArt: mapArt, art: art))
            if result.count == 5 { break }
        }
        return result
    }
}
