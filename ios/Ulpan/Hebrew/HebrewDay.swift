import Foundation

struct CountableObject: Decodable, Hashable {
    let symbol: String
    let item: String
}

struct StudyTopic: Decodable {
    let source: String
    let words: [String]
    let item: String
    let symbol: String
    let items: [CountableObject]
}

struct TraceLetter: Decodable {
    let name: String
    let ipa: String
    let strokes: [[Int]]
    var reading: Reading { Reading(name, ipa) }
}

struct HebrewLessons: Decodable {
    let portions: [String]
    let occasions: [String]
    let labels: [String: String]
    let topics: [String: StudyTopic]
    let letters: [String: TraceLetter]
    let signs: [String: [String]]
    let examples: [[String]]
    let readings: [String: [String]]
    let answers: [String: [String]]
    let articulation: [ArticulationGroup]
    let twilight: TwilightLesson

    static let shared: HebrewLessons = {
        guard let url = Bundle.main.url(forResource: "hebrew", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let lessons = try? JSONDecoder().decode(HebrewLessons.self, from: data)
        else { preconditionFailure("Missing Hebrew curriculum") }
        return lessons
    }()
}

struct HebrewDay: Equatable {
    let year: Int
    // Month zero is Tishri. Leave slot 5 empty in a common year, like Android ICU.
    let month: Int
    let day: Int
    let parashot: [String]
    let occasions: Set<String>

    static func today(_ date: Date = Date()) -> HebrewDay {
        var calendar = Calendar(identifier: .hebrew)
        calendar.timeZone = .autoupdatingCurrent
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        return HebrewDay(year: c.year!, month: c.month! - 1, day: c.day!)!
    }

    init?(year: Int, month: Int, day: Int) {
        guard (1...99999).contains(year) else { return nil }
        let start = Self.newYear(year), next = Self.newYear(year + 1)
        let length = next - start
        let short = length % 10 == 3
        let months = [30, length % 10 == 5 ? 30 : 29, short ? 29 : 30, 29, 30,
                      length > 355 ? 30 : 0, 29, 30, 29, 30, 29, 30, 29]
        guard months.indices.contains(month), day > 0, day <= months[month] else { return nil }
        self.year = year
        self.month = month
        self.day = day
        self.parashot = Self.readings(month: month, day: day, months: months, start: start, next: next)
        var dates = Set<String>()
        if month == 0 && (11...21).contains(day) { dates.insert("SUKKOT") }
        if month == 0 && day == 22 { dates.insert("SIMCHAT_TORAH") }
        if month == 2 && day >= 25 || month == 3 && day <= (short ? 3 : 2) { dates.insert("HANUKKAH") }
        if month == 7 && (9...21).contains(day) { dates.insert("PESACH") }
        if month == 3 && (3...10).contains(day) { dates.insert("TEVET") }
        if month == 4 && day == 30 || month == 5 || month == 6 { dates.insert("ADAR") }
        if month == 8 && day == 28 { dates.insert("JERUSALEM_DAY") }
        if month == 9 && day == 6 { dates.insert("SHAVUOT") }
        if month == 10 && day >= 17 || month == 11 && day <= 9 { dates.insert("THREE_WEEKS") }
        if month == 11 && day == 30 || month == 12 || month == 0 && day <= 10 { dates.insert("HIGH_HOLIDAYS") }
        occasions = dates
    }

    var weeklyLabel: String {
        let names = parashot.compactMap { HebrewLessons.shared.labels[$0] }
        return names.isEmpty ? "" : "פרשת " + names.joined(separator: "־")
    }

    var label: String {
        let months = ["תשרי", "חשוון", "כסלו", "טבת", "שבט", "אדר א׳", Self.leap(year) ? "אדר ב׳" : "אדר",
                      "ניסן", "אייר", "סיוון", "תמוז", "אב", "אלול"]
        let days = ["", "א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ז׳", "ח׳", "ט׳", "י׳", "י״א", "י״ב",
                    "י״ג", "י״ד", "ט״ו", "ט״ז", "י״ז", "י״ח", "י״ט", "כ׳", "כ״א", "כ״ב", "כ״ג", "כ״ד",
                    "כ״ה", "כ״ו", "כ״ז", "כ״ח", "כ״ט", "ל׳"]
        var parts = ["\(days[day]) ב\(months[month])"]
        let lessons = HebrewLessons.shared
        if let id = lessons.occasions.first(where: { occasions.contains($0) }), let title = lessons.labels[id] {
            if id == "ADAR" {
                if day == 30 { parts.append("ראש חודש אדר") }
            } else {
                let early = id == "TEVET" && day < 10 || (id == "PESACH" || id == "SUKKOT") && day < 15
                parts.append(early ? "לקראת " + title : title)
            }
        }
        if !weeklyLabel.isEmpty { parts.append(weeklyLabel) }
        return parts.joined(separator: "  ·  ")
    }

    private static func leap(_ year: Int) -> Bool { (7 * year + 1) % 19 < 7 }

    // Elapsed days from the Sunday before the first molad, with 1,080 parts per hour.
    private static func newYear(_ year: Int) -> Int {
        let months = (235 * year - 234) / 19, hour = 1080
        let molad = 5 * hour + 204 + months * (708 * hour + 793)
        var date = 1 + molad / (24 * hour)
        let time = molad % (24 * hour)
        if time >= 18 * hour ||
            date % 7 == 2 && !leap(year) && time >= 9 * hour + 204 ||
            date % 7 == 1 && leap(year - 1) && time >= 15 * hour + 589 { date += 1 }
        return [0, 3, 5].contains(date % 7) ? date + 1 : date
    }

    private static func readings(month: Int, day: Int, months: [Int], start: Int, next: Int) -> [String] {
        if month == 0 && day == 22 { return ["VEZOT_HABERACHA"] }
        let today = start + months.prefix(month).reduce(0, +) + day - 1
        let shabbat = today + 6 - today % 7
        let ordinal = shabbat - (shabbat >= next ? next : start) + 1
        if ordinal <= 22 {
            switch ordinal {
            case 1, 2, 10, 15...21: return []
            case 22: return ["VEZOT_HABERACHA"]
            case 5, 6: return ["VAYELECH"]
            default: return ["HAAZINU"]
            }
        }
        let pesach = start + months.prefix(7).reduce(0, +) + 14
        if (pesach...pesach + 6).contains(shabbat) { return [] }
        var index = (ordinal - 23) / 7 - (shabbat > pesach ? 1 : 0)
        let portions = HebrewLessons.shared.portions
        var pairs = [String]()
        if months[5] == 0 {
            if start % 7 != 4 || pesach % 7 != 0 { pairs.append("VAYAKHEL") }
            pairs += ["TAZRIA", "ACHAREI_MOT"]
            if pesach % 7 != 6 { pairs.append("BEHAR") }
        }
        if months[5] == 0 || start % 7 == 6 || pesach % 7 == 4 { pairs.append("MATOT") }
        if next % 7 == 4 || next % 7 == 6 { pairs.append("NITZAVIM") }
        for first in pairs {
            guard let at = portions.firstIndex(of: first), index >= at else { break }
            if index == at { return [first, portions[index + 1]] }
            index += 1
        }
        return [portions[index]]
    }
}

func studyTopics(_ today: HebrewDay) -> [StudyTopic] {
    let lessons = HebrewLessons.shared
    var keys = lessons.occasions.filter { today.occasions.contains($0) } + today.parashot
    if keys.isEmpty { keys = ["FALLBACK"] }
    return keys.compactMap { key in
        let repentance = key == "HIGH_HOLIDAYS" && today.month == 0 && today.day > 2
        return lessons.topics[repentance ? "TESHUVA" : key]
    }
}

extension HebrewDay {
    func matches(dates: [String], portions: [String]) -> Bool {
        dates.contains(where: occasions.contains) || portions.contains(where: parashot.contains)
    }
}

extension Collection {
    func preferMatching(_ day: HebrewDay?, where matches: (Element, HebrewDay) -> Bool) -> [Element] {
        let mixed = shuffled()
        guard let day else { return mixed }
        return mixed.filter { matches($0, day) } + mixed.filter { !matches($0, day) }
    }
}
