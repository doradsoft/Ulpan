package com.doradsoft.ulpan.prayer

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** A part of the day at [at], from 0 at sunrise to 1 in the middle of the night. */
internal enum class DayPart(val reading: Reading, val at: Float) {
    MORNING(Reading("בו|קר", "bˈo|keʁ"), 0.16f),
    AFTERNOON(Reading("א|חר ה|צ|ה|ר|יים", "ʔa|χˈaʁ ha|tso|ho|ʁˈa|jim"), 0.55f),
    NIGHT(Reading("לי|לה", "lˈaj|la"), 0.86f),
}

/** What a Jew says and does through the day. */
internal enum class Deed(val reading: Reading, val picture: String, val time: DayPart) {
    MODEH(Reading("מו|דה א|ני", "mo|dˈe ʔa|nˈi"), "wake_up", DayPart.MORNING),
    WASHING(Reading("נ|טי|לת י|ד|יים", "ne|ti|lˈat ja|dˈa|jim"), "hand_washing", DayPart.MORNING),
    DAWN(Reading("בר|כות ה|ש|חר", "biʁ|χˈot ha|ʃˈa|χaʁ"), "siddur", DayPart.MORNING),
    SHACHARIT(Reading("ש|ח|רית", "ʃa|χa|ʁˈit"), "synagogue", DayPart.MORNING),
    MINCHA(Reading("מנ|חה", "min|χˈa"), "synagogue", DayPart.AFTERNOON),
    ARVIT(Reading("ער|בית", "ʔaʁ|vˈit"), "synagogue", DayPart.NIGHT),
    SHEMA(Reading("קרי|את שמע על ה|מי|טה", "kʁi|ʔˈat ʃmˈa ʔˈal ha|mi|tˈa"), "bed_prayer", DayPart.NIGHT),
}

/** A page or a slip that is added to the siddur. */
internal enum class Extra(val reading: Reading) {
    HALLEL(Reading("ה|לל", "ha|lˈel")),
    MUSAF(Reading("מו|סף", "mu|sˈaf")),
    TORAH(Reading("קרי|את ה|תו|רה", "kʁi|ʔˈat ha|to|ʁˈa")),
    HAVDALAH(Reading("הב|ד|לה", "hav|da|lˈa")),
    MEGILLAH(Reading("מ|גי|לת אס|תר", "me|ɡi|lˈat ʔes|tˈeʁ")),
    NEILAH(Reading("נ|עי|לה", "ne|ʔi|lˈa")),
}

/** A day with the parts that it adds to the prayer. */
internal enum class SpecialDay(val reading: Reading, val picture: String, val extras: Set<Extra>) {
    NEW_MONTH(Reading("ראש חו|דש", "ʁˈoʃ χˈo|deʃ"), "moon", setOf(Extra.HALLEL, Extra.TORAH, Extra.MUSAF)),
    PASSOVER(Reading("יום רא|שון של פ|סח", "jˈom ʁi|ʃˈon ʃˈel pˈe|saχ"), "wine", setOf(Extra.HALLEL, Extra.TORAH, Extra.MUSAF)),
    SHABBAT(Reading("ש|בת ב|בו|קר", "ʃa|bˈat ba|bˈo|keʁ"), "synagogue", setOf(Extra.TORAH, Extra.MUSAF)),
    SHABBAT_ENDS(Reading("מו|צ|אי ש|בת", "mo|tsa|ʔˈej ʃa|bˈat"), "candle", setOf(Extra.HAVDALAH)),
    PURIM(Reading("פו|רים ב|בו|קר", "pu|ʁˈim ba|bˈo|keʁ"), "crown", setOf(Extra.TORAH, Extra.MEGILLAH)),
    HANUKKAH(Reading("ח|נו|כה ב|בו|קר", "χa|nu|kˈa ba|bˈo|keʁ"), "candle", setOf(Extra.HALLEL, Extra.TORAH)),
    KIPPUR(Reading("יום ה|כי|פו|רים", "jˈom ha|ki|pu|ʁˈim"), "book", setOf(Extra.TORAH, Extra.MUSAF, Extra.NEILAH)),
    MONDAY(Reading("יום ש|ני ב|בו|קר", "jˈom ʃe|nˈi ba|bˈo|keʁ"), "sun", setOf(Extra.TORAH)),
}

/** The nineteen blessings of the weekday Amidah, in their order. */
internal val amidah = listOf(
    Reading("א|בות", "ʔa|vˈot"),
    Reading("גבו|רות", "ɡvu|ʁˈot"),
    Reading("קדו|שת ה|שם", "kdu|ʃˈat ha|ʃˈem"),
    Reading("ד|עת", "dˈa|ʔat"),
    Reading("תשו|בה", "tʃu|vˈa"),
    Reading("סלי|חה", "sli|χˈa"),
    Reading("ג|או|לה", "ɡe|ʔu|lˈa"),
    Reading("ר|פו|אה", "ʁe|fu|ʔˈa"),
    Reading("בר|כת ה|ש|נים", "biʁ|kˈat ha|ʃa|nˈim"),
    Reading("קי|בוץ ג|לו|יות", "ki|bˈuts ɡa|lu|jˈot"),
    Reading("דין", "dˈin"),
    Reading("בר|כת ה|מי|נים", "biʁ|kˈat ha|mi|nˈim"),
    Reading("צ|די|קים", "tsa|di|kˈim"),
    Reading("בנ|יין י|רו|ש|ל|ים", "bin|jˈan je|ʁu|ʃa|lˈa|jim"),
    Reading("צ|מח ד|וד", "tsˈe|maχ da|vˈid"),
    Reading("שו|מ|ע תפי|לה", "ʃo|mˈe|a tfi|lˈa"),
    Reading("ע|בו|דה: ר|צה", "ʔa|vo|dˈa ʁe|tsˈe"),
    Reading("הו|ד|אה: מו|דים", "ho|da|ʔˈa mo|dˈim"),
    Reading("ש|לום", "ʃa|lˈom"),
)

/** An addition inside the Amidah, and the number of its blessing. The leader says עננו as a blessing of its own, after גאולה and before רפואה. */
internal enum class Slip(val reading: Reading, val blessings: Set<Int>) {
    RAIN(Reading("מ|שיב ה|רו|ח ו|מו|ריד ה|ג|שם", "ma|ʃˈiv ha|ʁˈu|aχ u|mo|ʁˈid ha|ɡˈe|ʃem"), setOf(2)),
    DEW(Reading("ו|תן טל ו|מ|טר", "ve|tˈen tˈal u|ma|tˈaʁ"), setOf(9)),
    SHABBAT_ENDS(Reading("א|תה חו|ננ|ת|נו", "ʔa|tˈa χo|nan|tˈa|nu"), setOf(4)),
    COME(Reading("י|ע|לה ו|י|בוא", "ja|ʔa|lˈe ve|ja|vˈo"), setOf(17)),
    MIRACLES(Reading("על ה|ני|סים", "ʔˈal ha|ni|sˈim"), setOf(18)),
    FAST(Reading("ע|נ|נו: י|חיד ב|מנ|חה", "ʔa|nˈe|nu ja|χˈid ba|min|χˈa"), setOf(16)),
    LEADER(Reading("ע|נ|נו: שלי|ח צי|בור", "ʔa|nˈe|nu ʃlˈi|aχ tsi|bˈuʁ"), setOf(7, 8)),
}

private val winter = setOf(Slip.RAIN, Slip.DEW)

/** A weekday prayer in the Land of Israel, and what it adds. */
internal enum class AmidahDay(val reading: Reading, val slips: Set<Slip>) {
    TEVET(Reading("ח|נו|כה ו|ראש חו|דש ט|בת", "χa|nu|kˈa ve|ʁˈoʃ χˈo|deʃ te|vˈet"), winter + Slip.COME + Slip.MIRACLES),
    SHEVAT(Reading("מו|צ|אי ש|בת בש|בט", "mo|tsa|ʔˈej ʃa|bˈat biʃ|vˈat"), winter + Slip.SHABBAT_ENDS),
    SUKKOT(Reading("חול ה|מו|עד סו|כות", "χˈol ha|mo|ʔˈed su|kˈot"), setOf(Slip.COME)),
    PURIM(Reading("פו|רים", "pu|ʁˈim"), winter + Slip.MIRACLES),
    ELUL(Reading("ראש חו|דש א|לול", "ʁˈoʃ χˈo|deʃ ʔe|lˈul"), setOf(Slip.COME)),
    TENTH(Reading("ע|ש|רה ב|ט|בת, מנ|חה", "ʔa|sa|ʁˈa be|te|vˈet min|χˈa"), winter + Slip.FAST),
}

private val steps = listOf(Deed.MODEH, Deed.WASHING, Deed.DAWN, Deed.SHACHARIT).map { Step(it.reading, it.picture) }
private val day = listOf(Deed.MODEH, Deed.SHACHARIT, Deed.MINCHA, Deed.ARVIT, Deed.SHEMA).map { Step(it.reading, it.picture) }

/** The parts that all the customs share, in the order that they share. */
internal val shacharit = listOf(
    Step(Deed.DAWN.reading, words = Reading("ה|נו|תן ל|שכ|וי בי|נה", "ha|no|tˈen la|sˈeχ|vi bi|nˈa")),
    Step(Reading("פסו|קי ד|זמ|רה", "psu|kˈej de|zim|ʁˈa"), words = Reading("אש|רי יוש|בי בי|ת|ך", "ʔaʃ|ʁˈej joʃ|vˈej vej|tˈe|χa")),
    Step(Reading("קרי|את שמע ו|בר|כו|ת|יה", "kʁi|ʔˈat ʃmˈa u|viʁ|χo|tˈe|ha"), words = Reading("שמע יש|ר|אל", "ʃmˈa jis|ʁa|ʔˈel")),
    Step(Reading("תפי|לת ה|ע|מי|דה", "tfi|lˈat ha|ʔa|mi|dˈa"), words = Reading("מ|גן אב|ר|הם", "ma|ɡˈen ʔav|ʁa|hˈam")),
    Step(Reading("ע|לי|נו ל|ש|ב|ח", "ʔa|lˈej|nu le|ʃa|bˈe|aχ")),
)

internal fun prayerRounds(level: Difficulty, random: Random): List<Challenge> {
    fun deeds(time: DayPart) = Deed.entries.filter { it.time == time }.shuffled(random)
    return when (level) {
        Difficulty.BABY -> {
            val mornings = deeds(DayPart.MORNING)
            val nights = deeds(DayPart.NIGHT)
            List(4) { i -> SkyRound(listOf(mornings[i], nights[i % 2]).let { if (random.nextBoolean()) it else it.reversed() }, listOf(DayPart.MORNING, DayPart.NIGHT)) }
        }
        Difficulty.LITTLE -> {
            fun sky(first: List<Deed>) = SkyRound(first, DayPart.entries)
            val prayers = listOf(Deed.SHACHARIT, Deed.MINCHA, Deed.ARVIT).shuffled(random)
            listOf(sky(prayers), OrderRound(steps, false, random), sky(listOf(Deed.SHEMA, Deed.MINCHA, Deed.WASHING).shuffled(random)), OrderRound(day, false, random))
        }
        Difficulty.BIG -> {
            val days = listOf(listOf(SpecialDay.NEW_MONTH, SpecialDay.PASSOVER), listOf(SpecialDay.SHABBAT, SpecialDay.SHABBAT_ENDS),
                listOf(SpecialDay.PURIM, SpecialDay.HANUKKAH, SpecialDay.KIPPUR, SpecialDay.MONDAY)).map { it.random(random) }.shuffled(random)
            listOf(OrderRound(shacharit, true, random)) + days.map { PackRound(it, random) }
        }
        Difficulty.TEEN -> {
            val fast = listOf(Slip.FAST, Slip.LEADER).shuffled(random)
            val rest = (Slip.entries - fast.toSet()).shuffled(random)
            val days = listOf(listOf(AmidahDay.TEVET, AmidahDay.SHEVAT, AmidahDay.PURIM), listOf(AmidahDay.SUKKOT, AmidahDay.ELUL)).map { it.random(random) }
            listOf(AmidahRound(null, (rest.take(2) + fast[0]).shuffled(random)), AmidahRound(days[0], slips(random)),
                AmidahRound(null, (rest.drop(2).take(2) + fast[1]).shuffled(random)), AmidahRound(days[1], slips(random)), AmidahRound(AmidahDay.TENTH, slips(random)))
        }
    }
}

private fun slips(random: Random) = (Slip.entries - Slip.LEADER).shuffled(random)
