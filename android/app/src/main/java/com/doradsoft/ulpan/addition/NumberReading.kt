package com.doradsoft.ulpan.addition

import com.doradsoft.ulpan.speech.Reading

// We read the numeral on its own, independently of the gender of the pictured object.
private val units = listOf(
    "א|חת" to "ʔa|χˈat", "שת|יים" to "ʃtˈa|jim", "ש|לוש" to "ʃa|lˈoʃ",
    "אר|בע" to "ʔˈaʁ|ba", "ח|מש" to "χa|mˈeʃ", "שש" to "ʃˈeʃ",
    "ש|בע" to "ʃˈe|va", "שמו|נה" to "ʃmˈo|ne", "ת|שע" to "tˈe|ʃa",
)

private val tens = listOf(
    "ע|שר" to "ʔˈe|seʁ", "עש|רים" to "ʔes|ʁˈim", "שלו|שים" to "ʃlo|ʃˈim",
    "אר|ב|עים" to "ʔaʁ|ba|ʔˈim", "ח|מי|שים" to "χa|mi|ʃˈim", "שי|שים" to "ʃi|ʃˈim",
    "שב|עים" to "ʃiv|ʔˈim", "שמו|נים" to "ʃmo|nˈim", "תש|עים" to "tiʃ|ʔˈim",
)

private fun compoundUnit(digit: Int) = when (digit) {
    2 -> "שתים" to "ʃtˈejm"
    3 -> "שלוש" to "ʃlˈoʃ"
    else -> units[digit - 1]
}

internal fun numberReading(number: Int): Reading {
    require(number in 1..999)
    val words = mutableListOf<Pair<String, String>>()
    val hundreds = number / 100
    when (hundreds) {
        0 -> Unit
        1 -> words += "מ|אה" to "me|ʔˈa"
        2 -> words += "מא|ת|יים" to "ma|tˈa|jim"
        else -> {
            words += compoundUnit(hundreds)
            words += "מ|אות" to "me|ʔˈot"
        }
    }

    // Join the last component with ו. The teens form one component.
    fun append(word: Pair<String, String>, last: Boolean) {
        if (words.isEmpty() || !last) words += word
        else words += "ו|${word.first}" to "ve|${word.second}"
    }
    val rest = number % 100
    val digit = rest % 10
    if (rest in 11..19) {
        append(compoundUnit(digit), last = true)
        words += "עש|רה" to "ʔes|ʁˈe"
    } else {
        if (rest >= 10) append(tens[rest / 10 - 1], last = digit == 0)
        if (digit != 0) append(units[digit - 1], last = true)
    }
    return Reading(words.joinToString(" ") { it.first }, words.joinToString(" ") { it.second })
}
