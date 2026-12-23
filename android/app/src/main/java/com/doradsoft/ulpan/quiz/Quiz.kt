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
        "after_blessing" -> Reading("מה ה|בר|כה ה|א|ח|רו|נה?", "mˈa ha|bʁa|χˈa ha|ʔa|χa|ʁo|nˈa")
        "kosher_kitchen" -> Reading("מה ה|דין ב|מט|בח ה|כ|שר?", "mˈa ha|dˈin ba|mit|bˈaχ ha|ka|ʃˈeʁ")
        "kosher_signs" -> Reading("מה דין ה|כש|רות ל|פי ה|סי|מ|נים?", "mˈa dˈin ha|kaʃ|ʁˈut le|fˈi ha|si|ma|nˈim")
        "creation" -> Reading("ע|נו על מ|ע|שה ב|רא|שית", "ʔa|nˈu ʔˈal ma|ʔa|sˈe be|ʁe|ʃˈit")
        "animal_diet" -> Reading("מה או|כל ב|על ה|ח|יים?", "mˈa ʔo|χˈel bˈa|ʔal ha|χa|jˈim")
        "animal_homes" -> Reading("הי|כן גר ב|על ה|ח|יים?", "hej|χˈan ɡˈaʁ bˈa|ʔal ha|χa|jˈim")
        "recycling" -> Reading("ל|אי|זה פח או מ|קום ש|ייך ה|פריט?", "le|ʔˈej|ze pˈaχ ʔˈo ma|kˈom ʃa|jˈaχ ha|pʁˈit")
        "road_safety" -> Reading("מה ע|לי|נו ל|ע|שות ב|ד|רך?", "mˈa ʔa|lˈej|nu la|ʔa|sˈot ba|dˈe|ʁeχ")
        "emergency" -> Reading("כי|צד פו|ע|לים ב|חי|רום?", "kej|tsˈad po|ʔa|lˈim be|χe|ʁˈum")
        "prayer_order" -> Reading("מה אומ|רים ב|סי|דור ו|בת|פי|לה?", "mˈa ʔom|ʁˈim ba|si|dˈuʁ u|vat|fi|lˈa")
        "shabbat_havdalah" -> Reading("מה ה|ס|דר ב|ש|בת ו|ב|הב|ד|לה?", "mˈa ha|sˈe|deʁ be|ʃa|bˈat u|ve|hav|da|lˈa")
        "shabbat_melachot" -> Reading("מה ה|דין בש|מי|רת ש|בת?", "mˈa ha|dˈin biʃ|mi|ʁˈat ʃa|bˈat")
        "terumot" -> Reading("מה ה|דין בת|רו|מות ו|מ|עש|רות?", "mˈa ha|dˈin bit|ʁu|mˈot u|ma|ʔas|ʁˈot")
        "hanukkiah" -> Reading("כי|צד מד|לי|קים ח|נו|כי|יה?", "kej|tsˈad mad|li|kˈim χa|nu|ki|jˈa")
        "bein_adam" -> Reading("כי|צד נו|ה|גים בין א|דם ל|ח|ב|רו?", "kej|tsˈad no|ha|ɡˈim bˈejn ʔa|dˈam la|χa|ve|ʁˈo")
        "gender_numbers" -> Reading("מה ה|צו|רה ה|תק|נית ב|עב|רית?", "mˈa ha|tsu|ʁˈa ha|tik|nˈit be|ʔiv|ʁˈit")
        "word_roots" -> Reading("מה ה|שו|רש או ה|בנ|יין?", "mˈa ha|ʃˈo|ʁeʃ ʔˈo ha|bin|jˈan")
        "phonemes" -> Reading("מה ה|צליל ב|ראש או ב|סוף ה|מי|לה?", "mˈa ha|tslˈil be|ʁˈoʃ ʔˈo be|sˈof ha|mi|lˈa")
        "weekdays" -> Reading("אי|זה יום ב|ש|בו|ע?", "ʔˈej|ze jˈom ba|ʃa|vˈu|a")
        "weather" -> Reading("מה מ|צב מ|זג ה|א|וויר?", "mˈa ma|tsˈav mˈe|zeɡ ha|ʔa|vˈiʁ")
        "moon_phases" -> Reading("מה מו|פע ה|י|ר|ח?", "mˈa mo|fˈa ha|ja|ʁˈe|aχ")
        "shekels" -> Reading("כ|מה מ|של|מים או מח|זי|רים?", "kˈa|ma me|ʃal|mˈim ʔˈo maχ|zi|ʁˈim")
        "shopping" -> Reading("מה ה|ב|חי|רה ה|צר|כ|נית ה|נ|בו|נה?", "mˈa ha|be|χi|ʁˈa ha|tsaʁ|χa|nˈit ha|ne|vo|nˈa")
        "currency" -> Reading("אי|זו ה|מ|רה או ת|שו|בה נ|כו|נה?", "ʔˈej|zo ha|ma|ʁˈa ʔˈo te|ʃu|vˈa ne|χo|nˈa")
        "digital_clock" -> Reading("מה ה|ש|עה ב|ש|עון ה|די|גי|ט|לי?", "mˈa ha|ʃa|ʔˈa ba|ʃa|ʔˈon ha|di|ɡi|tˈa|li")
        "digital_duration" -> Reading("מ|תי מת|חי|לים, מ|סיי|מים או כ|מה זמן ע|בר?", "ma|tˈaj mat|χi|lˈim, me|saj|mˈim ʔˈo kˈa|ma zmˈan ʔa|vˈaʁ")
        "analog_duration" -> Reading("מה מר|אים מ|חו|גי ה|ש|עון?", "mˈa maʁ|ʔˈim me|χo|ɡˈej ha|ʃa|ʔˈon")
        "length_measure" -> Reading("מה ה|או|רך או ה|מי|דה ה|נ|כו|נה?", "mˈa ha|ʔˈo|ʁeχ ʔˈo ha|mi|dˈa ha|ne|χo|nˈa")
        "kitchen_measure" -> Reading("כ|מה מו|ד|דים או מו|סי|פים ל|מת|כון?", "kˈa|ma mo|de|dˈim ʔˈo mo|si|fˈim la|mat|kˈon")
        "emotions" -> Reading("מה מר|גיש ה|ח|בר?", "mˈa maʁ|ɡˈiʃ ha|χa|vˈeʁ")
        "river_crossing" -> Reading("כי|צד חו|צים את ה|נ|הר?", "kej|tsˈad χo|tsˈim ʔˈet ha|na|hˈaʁ")
        "tower_of_hanoi" -> Reading("מה ה|צ|עד ב|מג|ד|לי הא|נוי?", "mˈa ha|tsˈa|ʔad be|miɡ|de|lˈej ha|nˈoj")
        "magic_squares" -> Reading("אי|זה מס|פר מש|לים את רי|בו|ע ה|ק|סם?", "ʔˈej|ze mis|pˈaʁ maʃ|lˈim ʔˈet ʁi|bˈu|a ha|kˈe|sem")
        "matchsticks" -> Reading("אי|זה מ|קל מ|זי|זים או מ|סי|רים?", "ʔˈej|ze ma|kˈel me|zi|zˈim ʔˈo me|si|ʁˈim")
        "symmetry" -> Reading("מה ה|סי|מט|רי|יה ה|נ|כו|נה?", "mˈa ha|si|mˈet|ʁi|ja ha|ne|χo|nˈa")
        "rhymes" -> Reading("אי|זו מי|לה מת|ח|ר|זת?", "ʔˈej|zo mi|lˈa mit|χa|ʁˈe|zet")
        else -> error(key)
    }
    val counters = if (extra == "dots") text.split(' ').map(String::toInt) else emptyList()
    val point = if (',' in extra) extra.split(',').take(2).map(String::toFloat) else emptyList()
    val mapArt = if (point.isEmpty()) null else "world_" + extra.substringAfterLast(',')
    val art = extra.removePrefix("art:").takeIf { extra.startsWith("art:") }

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
