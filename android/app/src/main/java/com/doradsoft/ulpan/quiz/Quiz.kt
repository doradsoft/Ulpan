package com.doradsoft.ulpan.quiz

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** A group is one passage, country or relationship. Never deal two variants of it together. */
internal data class Quiz(
    val group: String, val key: String, val text: String, val body: Reading?,
    val clue: String, val answer: String, val choices: List<String>, val extra: String,
) {
    val question = when (key) {
        "where" -> Reading("ב|אי|זו י|ב|שת נמ|צאת ה|מ|די|נה?", "be|ʔˈej|zo ja|bˈe|ʃet nim|tsˈet ha|me|di|nˈa")
        "city" -> Reading("מה עיר ה|בי|רה?", "mˈa ʔˈiʁ ha|bi|ʁˈa")
        "country" -> Reading("של אי|זו מ|די|נה זו עיר ה|בי|רה?", "ʃˈel ʔˈej|zo me|di|nˈa zˈo ʔˈiʁ ha|bi|ʁˈa")
        "region" -> Reading("אי|זו מ|די|נה נמ|צאת ב|י|ב|שת?", "ʔˈej|zo me|di|nˈa nim|tsˈet ba|ja|bˈe|ʃet")
        "word" -> Reading("מה ה|מי|לה ה|ח|ס|רה?", "mˈa ha|mi|lˈa ha|χa|se|ʁˈa")
        "pair" -> Reading("ב|אי|זה זוג ה|ק|שר דו|מה?", "be|ʔˈej|ze zˈuɡ ha|kˈe|ʃeʁ do|mˈe")
        "fill" -> Reading("אי|לו מי|לים ח|ס|רות?", "ʔˈej|lu mi|lˈim χa|se|ʁˈot")
        "next" -> Reading("מה ה|המ|שך ה|מת|אים?", "mˈa ha|hem|ʃˈeχ ha|mat|ʔˈim")
        "read" -> Reading("ע|נו ל|פי ה|ק|טע", "ʔa|nˈu le|fˈi ha|kˈe|ta")
        "count" -> Reading("כ|מה נ|קו|דות ח|ס|רות?", "kˈa|ma ne|ku|dˈot χa|se|ʁˈot")
        else -> error(key)
    }
    val counters = if (extra == "dots") text.split(' ').map(String::toInt) else emptyList()
    val point = if (',' in extra) extra.split(',').map(String::toFloat) else emptyList()

    fun revealed(): String = when (key) {
        "fill" -> answer.split(", ").fold(text) { t, w -> t.replaceFirst("___", w) }
        "word" -> text.replace("?", answer)
        else -> text
    }

    fun matches(index: Int) = choices.getOrNull(index)?.let { it == answer }
}

internal fun quizDeal(rows: List<List<String>>, level: Difficulty, random: Random): List<Quiz> {
    val size = minOf(4, level.ordinal + 2)
    val groups = rows.filter { level.ordinal.toString() in it[0] }.groupBy { it[1] }
    val seen = mutableSetOf<String>()
    return groups.values.shuffled(random).asSequence().mapNotNull { variants ->
        val row = variants.shuffled(random).firstOrNull { seen.add(it[3]) } ?: return@mapNotNull null
        val text = row[3].replace('~', '\n')
        val voice = if (row[4] == "-") null else Reading(text.replace('\n', ' '), row[4])
        val wrong = row[7].split('|').shuffled(random).take(size - 1)
        Quiz(row[1], row[2], text, voice, row[5], row[6], (wrong + row[6]).shuffled(random), row[8])
    }.take(5).toList()
}
