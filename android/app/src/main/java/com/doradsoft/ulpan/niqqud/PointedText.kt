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
    PointedText("ה", "עֶ|רֶב", "ʔˈe|ʁev"),
    PointedText("ה", "בֹ|קֶר", "bˈo|keʁ"),
    PointedText("ו", "מַ|יִם", "mˈa|jim"),
    PointedText("ו", "רָ|קִי|עַ", "ʁa|kˈi|aʔ"),
    PointedText("ח", "שָׁ|מָ|יִם", "ʃa|mˈa|jim"),
    PointedText("ט", "מָ|קוֹם", "ma|kˈom"),
    PointedText("ט", "יַ|בָּ|שָׁה", "ja|ba|ʃˈa"),
    PointedText("י", "אֶ|רֶץ", "ʔˈe|ʁets"),
    PointedText("יא", "דֶּ|שֶׁא", "dˈe|ʃe"),
    PointedText("יא", "עֵ|שֶׂב", "ʔˈe|sev"),
    PointedText("יא", "זֶ|רַע", "zˈe|ʁa"),
    PointedText("יא", "עֵץ", "ʔˈets"),
    PointedText("יא", "פְּ|רִי", "pe|ʁˈi"),
    PointedText("יד", "מְ|אֹ|רֹת", "me|ʔo|ʁˈot"),
    PointedText("טז", "כּוֹ|כָ|בִים", "ko|χa|vˈim"),
    PointedText("כא", "תַּ|נִּי|נִם", "ta|ni|nˈim"),
    PointedText("כב", "פְּ|רוּ", "pe|ʁˈu"),
    PointedText("כד", "בְּ|הֵ|מָה", "be|he|mˈa"),
    PointedText("כה", "אֲ|דָ|מָה", "ʔa|da|mˈa"),
    PointedText("כז", "זָ|כָר", "za|χˈaʁ"),
    PointedText("כז", "נְ|קֵ|בָה", "ne|ke|vˈa"),
    PointedText("כח", "וְ|כִבְ|שֻׁ|הָ", "ve|χiv|ʃˈu|ha"),
)
internal val phrases = listOf(
    PointedText("ב", "פְּ|נֵי תְ|הוֹם", "pe|nˈej te|hˈom"),
    PointedText("ב", "פְּ|נֵי הַ|מָּ|יִם", "pe|nˈej ha|mˈa|jim"),
    PointedText("ג", "יְ|הִי אוֹר", "je|hˈi ʔˈoʁ"),
    PointedText("ה", "יוֹם אֶ|חָד", "jˈom ʔe|χˈad"),
    PointedText("ו", "בְּ|תוֹךְ הַ|מָּ|יִם", "be|tˈoχ ha|mˈa|jim"),
    PointedText("ז", "אֲ|שֶׁר מֵ|עַל", "ʔa|ʃˈeʁ me|ʔˈal"),
    PointedText("ח", "יוֹם שֵׁ|נִי", "jˈom ʃe|nˈi"),
    PointedText("ט", "מָ|קוֹם אֶ|חָד", "ma|kˈom ʔe|χˈad"),
    PointedText("יא", "עֵץ פְּ|רִי", "ʔˈets pe|ʁˈi"),
    PointedText("יג", "יוֹם שְׁ|לִי|שִׁי", "jˈom ʃe|li|ʃˈi"),
    PointedText("טז", "שְׁ|נֵי הַ|מְּ|אֹ|רֹת", "ʃe|nˈej ha|me|ʔo|ʁˈot"),
    PointedText("יט", "יוֹם רְ|בִי|עִי", "jˈom ʁe|vi|ʔˈi"),
    PointedText("כ", "עוֹף יְ|עוֹ|פֵף", "ʔˈof je|ʔo|fˈef"),
    PointedText("כ", "נֶ|פֶשׁ חַ|יָּה", "nˈe|feʃ χa|jˈa"),
    PointedText("כג", "יוֹם חֲ|מִי|שִׁי", "jˈom χa|mi|ʃˈi"),
    PointedText("כד", "חַיְ|תוֹ אֶ|רֶץ", "χaj|tˈo ʔˈe|ʁets"),
    PointedText("כו", "נַ|עֲ|שֶׂה אָ|דָם", "na|ʔa|sˈe ʔa|dˈam"),
    PointedText("כז", "זָ|כָר וּ|נְ|קֵ|בָה", "za|χˈaʁ ʔu|ne|ke|vˈa"),
    PointedText("לא", "יוֹם הַ|שִּׁ|שִּׁי", "jˈom ha|ʃi|ʃˈi"),
    PointedText("לא", "טוֹב מְ|אֹד", "tˈov me|ʔˈod"),
)

private val confusableMarks = mapOf(
    Mark.PATAH to listOf(Mark.QAMATS, Mark.HATAF_PATAH),
    Mark.QAMATS to listOf(Mark.PATAH, Mark.HATAF_QAMATS),
    Mark.HIRIQ to listOf(Mark.TSERE, Mark.SEGOL, Mark.SHEVA),
    Mark.TSERE to listOf(Mark.SEGOL, Mark.HIRIQ, Mark.SHEVA),
    Mark.SEGOL to listOf(Mark.TSERE, Mark.HATAF_SEGOL, Mark.QUBUTS),
    Mark.HOLAM to listOf(Mark.SHURUK, Mark.HIRIQ),
    Mark.SHEVA to listOf(Mark.TSERE, Mark.HATAF_PATAH, Mark.HATAF_SEGOL, Mark.HATAF_QAMATS),
    Mark.QUBUTS to listOf(Mark.SEGOL, Mark.SHURUK),
    Mark.SHURUK to listOf(Mark.HOLAM, Mark.QUBUTS),
    Mark.HATAF_PATAH to listOf(Mark.PATAH, Mark.HATAF_QAMATS, Mark.SHEVA),
    Mark.HATAF_SEGOL to listOf(Mark.SEGOL, Mark.HATAF_PATAH, Mark.SHEVA),
    Mark.HATAF_QAMATS to listOf(Mark.QAMATS, Mark.HATAF_PATAH, Mark.SHEVA),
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
        val near = missing.values.flatMap { confusableMarks[it].orEmpty() }.filter { it in pool }.shuffled(random)
        val cards = (missing.values + near + pool.shuffled(random)).distinct().take(count + 1).shuffled(random)
        WordBoard(example, missing, cards)
    }.shuffled(random).take(5)
}
