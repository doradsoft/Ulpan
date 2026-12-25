private let male = ["", "ʔeχˈad", "ʃnˈej", "ʃloʃˈa", "ʔaʁbaʔˈa", "χamiʃˈa", "ʃiʃˈa", "ʃivʔˈa", "ʃmonˈa", "tiʃʔˈa", "ʔasaʁˈa"]
private let hundreds = ["", "meʔˈa", "matˈajim"] + ["ʃlˈoʃ", "ʔaʁbˈa", "χamˈeʃ", "ʃˈeʃ", "ʃvˈa", "ʃmˈone", "tʃˈa"].map { "\($0),meʔˈot" } + ["ʔˈelef"]
private let teens = ["ʔaχˈad", "ʃnˈejm"] + Array(male[3...9])
/// Ten is feminine, for ten agorot.
let spokenTens = ["", "ʔˈeseʁ", "ʔesʁˈim", "ʃloʃˈim", "ʔaʁbaʔˈim", "χamiʃˈim", "ʃiʃˈim", "ʃivʔˈim", "ʃmonˈim", "tiʃʔˈim"]

/// The IPA of 1 to 1000 masculine units, such as shekels or centimeters. Words are joined by commas,
/// so that the whole amount is spoken as one unit. Keep in sync with Kotlin.
func maleCount(_ n: Int, one: String, many: String) -> String {
    if n == 1 { return "\(one),ʔeχˈad" }
    var parts = [String]()
    if n >= 100 { parts.append(hundreds[n / 100]) }
    let rest = n % 100, and = parts.isEmpty ? "" : "ve"
    if rest > 20 && rest % 10 != 0 {
        parts.append("\(spokenTens[rest / 10]),ve\(rest % 10 == 2 ? "ʃnˈajim" : male[rest % 10])")
    } else if rest >= 20 {
        parts.append(and + spokenTens[rest / 10])
    } else if rest > 10 {
        parts.append("\(and)\(teens[rest - 11]),ʔasˈaʁ")
    } else if rest > 0 {
        // "Two" is said in full after a hundred: מאה ושניים שקלים.
        parts.append(and + (rest == 2 && !parts.isEmpty ? "ʃnˈajim" : male[rest]))
    }
    return parts.joined(separator: ",") + ",\(many)"
}

extension Reading {
    /// The phrase with one more syllable at its start, such as ב before a time.
    func after(_ letter: String, _ sound: String) -> Reading { Reading("\(letter)|\(spelling)", "\(sound)|\(pronunciation)") }
}

/// One phrase after another, as a single line that is read together.
func + (first: Reading, next: Reading) -> Reading {
    Reading("\(first.spelling) \(next.spelling)", "\(first.pronunciation) \(next.pronunciation)")
}
