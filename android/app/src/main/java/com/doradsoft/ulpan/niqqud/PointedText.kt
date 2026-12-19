package com.doradsoft.ulpan.niqqud

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Letter indices stay in reading order. A space is a word boundary with no drop target. */
internal class PointedLetter(val text: String, val start: Int) {
    val mark = Mark.entries.firstOrNull {
        it.code in text && (it != Mark.SHURUK || text.first() == 'ו')
    }
    val incomplete = mark?.let { text.replace(it.code.toString(), "") } ?: text
}

internal class PointedText(val verse: String, spelling: String, ipa: String) {
    val reading = Reading(spelling, ipa)
    val letters = Regex("[א-ת][\\u05B0-\\u05BC\\u05C1\\u05C2]*| ").findAll(reading.text).map {
        PointedLetter(it.value, it.range.first)
    }.toList()

    init {
        require(letters.joinToString("") { it.text } == reading.text)
    }
}

// Masoretic spelling and pointing as in Genesis 1. The complete forms are also the answer keys.
internal val words = listOf(
    PointedText("א", "בָּ|רָא", "ba|ʁˈa"),
    PointedText("ב", "תֹ|הוּ", "tˈo|hu"),
    PointedText("ג", "אוֹר", "ʔˈoʁ"),
    PointedText("ד", "טוֹב", "tˈov"),
    PointedText("ה", "אֶ|חָד", "ʔe|χˈad"),
    PointedText("ה", "לָיְ|לָה", "lˈaj|la"),
    PointedText("ו", "מַ|יִם", "mˈa|jim"),
    PointedText("ח", "שָׁ|מָ|יִם", "ʃa|mˈa|jim"),
    PointedText("ט", "מָ|קוֹם", "ma|kˈom"),
    PointedText("י", "אֶ|רֶץ", "ʔˈe|ʁets"),
    PointedText("יא", "דֶּ|שֶׁא", "dˈe|ʃe"),
    PointedText("יא", "עֵ|שֶׂב", "ʔˈe|sev"),
    PointedText("יא", "זֶ|רַע", "zˈe|ʁa"),
    PointedText("יא", "עֵץ", "ʔˈets"),
)
internal val phrases = listOf(
    PointedText("ג", "יְ|הִי אוֹר", "je|hˈi ʔˈoʁ"),
    PointedText("ה", "יוֹם אֶ|חָד", "jˈom ʔe|χˈad"),
    PointedText("ז", "אֲ|שֶׁר מֵ|עַל", "ʔa|ʃˈeʁ me|ʔˈal"),
    PointedText("ח", "יוֹם שֵׁ|נִי", "jˈom ʃe|nˈi"),
    PointedText("ט", "מָ|קוֹם אֶ|חָד", "ma|kˈom ʔe|χˈad"),
    PointedText("יא", "עֵץ פְּ|רִי", "ʔˈets pe|ʁˈi"),
    PointedText("כ", "נֶ|פֶשׁ חַ|יָּה", "nˈe|feʃ χa|jˈa"),
    PointedText("כו", "נַ|עֲ|שֶׂה אָ|דָם", "na|ʔa|sˈe ʔa|dˈam"),
)

internal data class WordBoard(val example: PointedText, val holes: Map<Int, Mark>, val cards: List<Mark>) {
    // Return null for a cancelled drop or a card already completed, false for an actual mistake.
    fun check(filled: Set<Int>, target: Int, sign: Mark): Boolean? {
        if (target in filled || sign !in cards) return null
        return holes[target]?.let { it == sign }
    }
}

internal fun niqqudBoards(level: Difficulty, random: Random): List<WordBoard> {
    val pool = niqqudMarks(level)
    val count = pool.size / 3 - 1
    val examples = if (level == Difficulty.TEEN) phrases else words
    return examples.mapNotNull { example ->
        val indices = example.letters.indices.filter { example.letters[it].mark in pool }
        if (indices.size < count) return@mapNotNull null
        val missing = indices.shuffled(random).take(count).associateWith { example.letters[it].mark!! }
        val cards = (missing.values + pool.shuffled(random)).distinct().take(count + 1).shuffled(random)
        WordBoard(example, missing, cards)
    }.shuffled(random).take(5)
}
