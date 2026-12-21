import Foundation

// Use the same standalone number forms as Android, including the construct forms
// for 12, 13 and 300. Only the last component takes the conjunction.
func spokenNumber(_ value: Int) -> Reading {
    precondition((-999...999).contains(value))
    if value < 0 {
        let positive = spokenNumber(-value)
        return Reading("מי|נוס \(positive.spelling)", "mˈi|nus \(positive.pronunciation)")
    }
    if value < 10 || (value < 100 && value.isMultiple(of: 10)) {
        return Reading.lookup(mathNumber(value))!
    }
    let ones = value % 10
    if value < 20 {
        let first = ones == 2 ? Reading("שתים", "ʃtˈejm") : ones == 3 ? Reading("שלוש", "ʃlˈoʃ") : spokenNumber(ones)
        return Reading("\(first.spelling) עש|רה", "\(first.pronunciation) ʔes|ʁˈe")
    }
    if value < 100 {
        let first = spokenNumber(value - ones), last = spokenNumber(ones)
        return Reading("\(first.spelling) ו|\(last.spelling)", "\(first.pronunciation) ve|\(last.pronunciation)")
    }
    let hundreds = value / 100, rest = value % 100
    let first: Reading
    if hundreds < 3 {
        first = Reading.lookup(mathNumber(hundreds * 100))!
    } else {
        let unit = hundreds == 3 ? Reading("שלוש", "ʃlˈoʃ") : spokenNumber(hundreds)
        first = Reading("\(unit.spelling) מ|אות", "\(unit.pronunciation) me|ʔˈot")
    }
    if rest == 0 { return first }
    let last = spokenNumber(rest)
    if rest < 20 || ones == 0 {
        return Reading("\(first.spelling) ו|\(last.spelling)", "\(first.pronunciation) ve|\(last.pronunciation)")
    }
    return Reading("\(first.spelling) \(last.spelling)", "\(first.pronunciation) \(last.pronunciation)")
}

func answerReading(_ text: String) -> Reading? {
    if let n = Int(text), (-999...999).contains(n) { return spokenNumber(n) }
    let lessons = HebrewLessons.shared
    if let pair = lessons.answers[text] { return Reading(pair[0], pair[1]) }
    if text.hasPrefix("דרגה "), let n = Int(text.dropFirst(5)), (1...10).contains(n) {
        let number = spokenNumber(n)
        return Reading("דרגה \(number.text)", "daʁɡˈa \(number.ipa)")
    }
    if text.hasSuffix(" דק׳") {
        let parts = text.dropLast(4).components(separatedBy: " · ")
        guard parts.count == 2, let rider = lessons.answers[parts[0]],
              let n = Int(parts[1]), (2...999).contains(n) else { return nil }
        let minutes = n == 2 ? Reading("שתי", "ʃtˈej") : spokenNumber(n)
        return Reading("\(rider[0]) \(minutes.spelling) ד|קות", "\(rider[1]) \(minutes.pronunciation) da|kˈot")
    }
    if text.contains("״") {
        let codes = text.filter { $0 != "״" }
        let letters = codes.compactMap { lessons.letters[$0 == "ם" ? "מ" : String($0)] }
        if !letters.isEmpty, letters.count == codes.count {
            return Reading(letters.map(\.name).joined(separator: " "), letters.map(\.ipa).joined(separator: " "))
        }
    }
    return Reading.lookup(text)
}
