package com.doradsoft.ulpan.counting

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Occasion
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.preferMatching
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

private const val LULAV_BUNDLE = "או״ח תרנ״א א׳, ט״ו"
private const val BREASTPLATE = "שמות כ״ח י״ז–כ״א"
private const val SHOWBREAD = "ויקרא כ״ד ה׳–ו׳"

internal enum class CountItem(
    val amount: Int,
    val clue: Reading,
    val source: String,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
) {
    TABLETS(2, Reading("לו|חות ה|ב|רית", "lu|χˈot ha|be|ʁˈit"), "שמות ל״א י״ח",
        dates = setOf(Occasion.SHAVUOT), parashot = setOf(Parasha.YITRO, Parasha.KI_TISA, Parasha.VAETCHANAN, Parasha.EIKEV)),
    CORNERS(4, Reading("כנ|פות ה|ט|לית", "kan|fˈot ha|ta|lˈit"), "דברים כ״ב י״ב",
        parashot = setOf(Parasha.SHLACH, Parasha.KI_TETZE)),
    SIDE_BRANCHES(6, Reading("ק|נים ב|צי|די ה|מ|נו|רה", "ka|nˈim be|tsi|dˈej ha|me|no|ʁˈa"), "שמות כ״ה ל״ב",
        dates = setOf(Occasion.HANUKKAH), parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL, Parasha.BEHAALOTCHA)),
    THREADS(8, Reading("קצות ה|חו|טים ב|צי|צית א|חת", "ktsˈot ha|χu|tˈim be|tsi|tsˈit ʔa|χˈat"), "או״ח י״א י״ב",
        parashot = setOf(Parasha.SHLACH, Parasha.KI_TETZE)),
    SHAMASH(1, Reading("ש|מש ב|ח|נו|כי|יה", "ʃa|mˈaʃ ba|χa|nu|ki|jˈa"), "רמ״א או״ח תרע״ג א׳",
        dates = setOf(Occasion.HANUKKAH)),
    BOOKS(5, Reading("חומ|שי תו|רה", "χum|ʃˈej to|ʁˈa"), "בראשית רבה ג׳ ה׳",
        dates = setOf(Occasion.SIMCHAT_TORAH, Occasion.SHAVUOT)),
    LAMPS(7, Reading("נ|רות ה|מ|נו|רה", "ne|ʁˈot ha|me|no|ʁˈa"), "שמות כ״ה ל״ז",
        dates = setOf(Occasion.HANUKKAH), parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL, Parasha.BEHAALOTCHA)),
    HANUKKAH(8, Reading("נ|רות ח|נו|כה ב|ליי|לה ה|א|ח|רון בלי ש|מש",
        "ne|ʁˈot χa|nu|kˈa ba|lˈaj|la ha|ʔa|χa|ʁˈon bli ʃa|mˈaʃ"), "או״ח תרע״א ב׳",
        dates = setOf(Occasion.HANUKKAH)),
    STONES(12, Reading("אב|ני ה|חו|שן", "ʔav|nˈej ha|χˈo|ʃen"), BREASTPLATE,
        parashot = setOf(Parasha.TETZAVEH, Parasha.PEKUDEI)),
    CUPS(4, Reading("כו|סות ב|ליל ה|ס|דר", "ko|sˈot be|lˈel ha|sˈe|deʁ"), "משנה פסחים י׳ א׳",
        dates = setOf(Occasion.PESACH), parashot = setOf(Parasha.VAERA, Parasha.BO)),
    HADAS(3, Reading("ה|ד|סים ב|לו|לב בלי תו|ס|פות", "ha|da|sˈim ba|lu|lˈav bli to|sa|fˈot"), LULAV_BUNDLE,
        dates = setOf(Occasion.SUKKOT), parashot = setOf(Parasha.EMOR)),
    WILLOWS(2, Reading("ע|ר|בות ב|לו|לב בלי תו|ס|פות", "ʔa|ʁa|vˈot ba|lu|lˈav bli to|sa|fˈot"), LULAV_BUNDLE,
        dates = setOf(Occasion.SUKKOT), parashot = setOf(Parasha.EMOR)),
    ETROG(1, Reading("את|רו|גים ל|נ|טי|לה", "ʔet|ʁo|ɡˈim li|ne|ti|lˈa"), LULAV_BUNDLE,
        dates = setOf(Occasion.SUKKOT), parashot = setOf(Parasha.EMOR)),
    LULAV(1, Reading("לו|ל|בים ל|נ|טי|לה", "lu|la|vˈim li|ne|ti|lˈa"), LULAV_BUNDLE,
        dates = setOf(Occasion.SUKKOT), parashot = setOf(Parasha.EMOR)),
    TRUMPETS(2, Reading("ח|צוצ|רות ה|כ|סף של מ|שה", "χa|tsots|ʁˈot ha|kˈe|sef ʃel mo|ʃˈe"), "במדבר י׳ ב׳",
        parashot = setOf(Parasha.BEHAALOTCHA)),
    SHAVUOT(2, Reading("לח|מי ה|ת|נו|פה ב|ש|בו|עות", "laχ|mˈej ha|te|nu|fˈa be|ʃa|vu|ʔˈot"), "ויקרא כ״ג י״ז",
        dates = setOf(Occasion.SHAVUOT), parashot = setOf(Parasha.EMOR)),
    EPHOD(2, Reading("אב|ני ה|שו|הם ב|אפ|וד", "ʔav|nˈej ha|ʃˈo|ham ba|ʔe|fˈod"), "שמות כ״ח ט׳–י״ב",
        parashot = setOf(Parasha.TETZAVEH, Parasha.PEKUDEI)),
    MATZOT(3, Reading("מ|צות ל|ס|דר ל|פי ה|שול|חן ע|רוך",
        "ma|tsˈot la|sˈe|deʁ le|fˈi ha|ʃul|χˈan ʔa|ʁˈuχ"), "או״ח תע״ג ד׳",
        dates = setOf(Occasion.PESACH), parashot = setOf(Parasha.BO)),
    ROW_STONES(3, Reading("א|ב|נים ב|טור ב|חו|שן", "ʔa|va|nˈim be|tˈuʁ ba|χˈo|ʃen"), BREASTPLATE,
        parashot = setOf(Parasha.TETZAVEH, Parasha.PEKUDEI)),
    ROWS(4, Reading("טו|רי א|ב|נים ב|חו|שן", "tu|ʁˈej ʔa|va|nˈim ba|χˈo|ʃen"), BREASTPLATE,
        parashot = setOf(Parasha.TETZAVEH, Parasha.PEKUDEI)),
    RINGS(4, Reading("טב|עות ה|ז|הב של ה|א|רון", "tab|ʔˈot ha|za|hˈav ʃel ha|ʔa|ʁˈon"), "שמות כ״ה י״ב",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    HORNS(4, Reading("קר|נות מז|בח ה|נ|חו|שת", "kaʁ|nˈot miz|bˈaχ ha|ne|χˈo|ʃet"), "שמות כ״ז ב׳",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    BARS(5, Reading("ב|רי|חים ב|צ|לע ה|מש|כן", "be|ʁi|χˈim be|tsˈe|la ha|miʃ|kˈan"), "רש״י שמות כ״ו כ״ו",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    PILLARS(5, Reading("ע|מו|די פ|תח ה|מש|כן", "ʔa|mu|dˈej pˈe|taχ ha|miʃ|kˈan"), "שמות כ״ו ל״ז",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    WAGONS(6, Reading("עג|לות ה|נ|שי|אים", "ʔeɡ|lˈot ha|ne|si|ʔˈim"), "במדבר ז׳ ג׳",
        dates = setOf(Occasion.HANUKKAH), parashot = setOf(Parasha.NASO)),
    STACK(6, Reading("ח|לות ב|מ|ע|ר|כת ל|חם ה|פ|נים", "χa|lˈot be|ma|ʔa|ʁˈe|χet lˈe|χem ha|pa|nˈim"), SHOWBREAD,
        parashot = setOf(Parasha.EMOR, Parasha.TERUMAH)),
    OMER(7, Reading("ש|בו|עות ספי|רת ה|עו|מר", "ʃa|vu|ʔˈot sfi|ʁˈat ha|ʔˈo|meʁ"), "ויקרא כ״ג ט״ו",
        dates = setOf(Occasion.PESACH, Occasion.SHAVUOT), parashot = setOf(Parasha.EMOR)),
    SHOFARS(7, Reading("שו|פ|רות ה|כו|ה|נים בי|רי|חו", "ʃo|fa|ʁˈot ha|ko|ha|nˈim bi|ʁi|χˈo"), "יהושע ו׳ ד׳",
        dates = setOf(Occasion.HIGH_HOLIDAYS)),
    BOARDS(8, Reading("קר|שי ה|מ|ע|רב עם ה|פי|נות", "kaʁ|ʃˈej ha|ma|ʔa|ʁˈav ʔim ha|pi|nˈot"), "שמות כ״ו כ״ב–כ״ה",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    CURTAINS(10, Reading("י|רי|עות ה|מש|כן ה|פני|מי|ות",
        "je|ʁi|ʔˈot ha|miʃ|kˈan ha|pni|mi|jˈot"), "שמות כ״ו א׳–ג׳",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    GOAT_CURTAINS(11, Reading("י|רי|עות ה|עי|זים", "je|ʁi|ʔˈot ha|ʔi|zˈim"), "שמות כ״ו ז׳–ט׳",
        parashot = setOf(Parasha.TERUMAH, Parasha.VAYAKHEL)),
    SHOWBREAD_LOAVES(12, Reading("כל ח|לות ל|חם ה|פ|נים", "kol χa|lˈot lˈe|χem ha|pa|nˈim"), SHOWBREAD,
        parashot = setOf(Parasha.EMOR, Parasha.TERUMAH)),
    GILGAL(12, Reading("א|ב|נים מ|ה|יר|דן ל|גל|גל", "ʔa|va|nˈim me|ha|jaʁ|dˈen la|ɡil|ɡˈal"), "יהושע ד׳ כ׳",
        dates = setOf(Occasion.PESACH));

    val spokenNumber = numberReading(amount)
    fun matches(today: HebrewDay) = dates.any { today in it } || parashot.any { it in today.parashot }
}

internal fun countingBoards(level: Difficulty, random: Random, today: HebrewDay? = null): List<List<CountItem>> {
    val pages = when (level) {
        Difficulty.BABY -> 4
        Difficulty.LITTLE, Difficulty.BIG -> 2
        Difficulty.TEEN -> 3
    }
    val width = when (level) {
        Difficulty.BABY -> 2
        Difficulty.LITTLE -> 3
        Difficulty.BIG, Difficulty.TEEN -> 4
    }
    val pool = CountItem.entries.filter { level >= Difficulty.BIG || it.amount <= 8 }.toMutableList()
    return List(pages) { page ->
        val board = mutableListOf<CountItem>()
        val usedAmounts = mutableSetOf<Int>()
        fun pickOne(predicate: (CountItem) -> Boolean): CountItem? {
            val eligible = pool.filter { it.amount !in usedAmounts && predicate(it) }
            if (eligible.isEmpty()) return null
            val preferred = if (today != null) eligible.filter { it.matches(today) } else emptyList()
            val source = preferred.ifEmpty { eligible }
            // Sample distinct amounts uniformly first so amounts with more illustrations aren't over-represented.
            val byAmount = source.groupBy { it.amount }
            val chosen = byAmount.getValue(byAmount.keys.random(random)).random(random)
            usedAmounts += chosen.amount
            return chosen
        }
        if (level == Difficulty.TEEN) pickOne { it.amount >= 10 }?.let { board += it }
        else if (level == Difficulty.BIG && page == 0) pickOne { it.amount >= 6 }?.let { board += it }
        while (board.size < width) {
            val next = pickOne { level != Difficulty.TEEN || it.amount < 10 } ?: pickOne { true } ?: break
            board += next
        }
        pool.removeAll(board)
        board.shuffled(random)
    }
}
