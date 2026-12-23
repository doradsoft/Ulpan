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
        "city" -> Reading("מ|הי עיר ה|בי|רה של $text?", "ma|hˈi ʔˈiʁ ha|bi|ʁˈa ʃˈel " + requireNotNull(body).ipa)
        "country" -> Reading("$text היא עיר ה|בי|רה של אי|זו מ|די|נה?",
            requireNotNull(body).ipa + " hˈi ʔˈiʁ ha|bi|ʁˈa ʃˈel ʔˈej|zo me|di|nˈa")
        "word" -> Reading("מה ה|מי|לה ה|ח|ס|רה?", "mˈa ha|mi|lˈa ha|χa|se|ʁˈa")
        "pair" -> Reading("ב|אי|זה זוג ה|ק|שר דו|מה?", "be|ʔˈej|ze zˈuɡ ha|kˈe|ʃeʁ do|mˈe")
        "fill" -> Reading("אי|לו מי|לים ח|ס|רות?", "ʔˈej|lu mi|lˈim χa|se|ʁˈot")
        "next" -> Reading("מה ה|המ|שך ה|מת|אים?", "mˈa ha|hem|ʃˈeχ ha|mat|ʔˈim")
        "read" -> Reading("ע|נו ל|פי ה|ק|טע", "ʔa|nˈu le|fˈi ha|kˈe|ta")
        "count" -> Reading("כ|מה נ|קו|דות ח|ס|רות?", "kˈa|ma ne|ku|dˈot χa|se|ʁˈot")
        "opposite" -> Reading("מה ה|ה|פך?", "mˈa ha|hˈe|feχ")
        "synonym" -> Reading("אי|זו מי|לה נר|ד|פת?", "ʔˈej|zo mi|lˈa niʁ|dˈe|fet")
        "plural" -> Reading("מה צו|רת ה|רי|בוי או ה|זו|גי?", "mˈa tsu|ʁˈat ha|ʁi|bˈuj ʔo ha|zu|ɡˈi")
        "mezuzah" -> Reading("כי|צד קוב|עים מ|זו|זה?", "kej|tsˈad kov|ʔˈim me|zu|zˈa")
        "tzitzit" -> Reading("מה ה|דין ב|מצ|וות צי|צית?", "mˈa ha|dˈin be|mits|vˈat tsi|tsˈit")
        "tefillin" -> Reading("כי|צד מ|ני|חים ת|פי|לין?", "kej|tsˈad me|ni|χˈim te|fi|lˈin")
        "shekels" -> Reading("כ|מה מ|של|מים או מח|זי|רים?", "kˈa|ma me|ʃal|mˈim ʔˈo maχ|zi|ʁˈim")
        "shopping" -> Reading("מה ה|ב|חי|רה ה|צר|כ|נית ה|נ|בו|נה?", "mˈa ha|be|χi|ʁˈa ha|tsaʁ|χa|nˈit ha|ne|vo|nˈa")
        "currency" -> Reading("אי|זו ה|מ|רה או ת|שו|בה נ|כו|נה?", "ʔˈej|zo ha|ma|ʁˈa ʔˈo te|ʃu|vˈa ne|χo|nˈa")
        else -> error(key)
    }
    val counters = if (extra == "dots") text.split(' ').map(String::toInt) else emptyList()
    val point = if (',' in extra) extra.split(',').take(2).map(String::toFloat) else emptyList()
    val mapArt = if (point.isEmpty()) null else "world_" + extra.substringAfterLast(',')

    fun revealed(): String = when (key) {
        "fill" -> answer.split(", ").fold(text) { t, w -> t.replaceFirst("___", w) }
        "word" -> text.replace("?", answer)
        "opposite", "synonym" -> "$text ↔ $answer"
        "plural" -> "$text ← $answer"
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
