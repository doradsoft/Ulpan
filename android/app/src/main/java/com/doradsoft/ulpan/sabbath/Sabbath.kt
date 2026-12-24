package com.doradsoft.ulpan.sabbath

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** A place on the table, and how wide it is. [idle] is what lies there from the beginning, and [done] is what it turns to. */
internal enum class Spot(val wide: Float, val idle: String?, val done: String) {
    CANDLES(1.05f, "candles", "candles_lit"),
    CUP(0.75f, "kiddush_cup", "kiddush_cup"),
    CHALLOT(1.7f, "challah", "challah_cut"),
    NATLA(0.95f, "natla", "natla"),
    SPICES(0.75f, "spice_box", "spice_box"),
    BRAID(0.42f, "havdalah_candle", "havdalah_candle_lit"),
    BOOK(0.9f, "siddur", "siddur"),
    LADY(1.2f, null, "cover_eyes"),
    HOLIDAY_CANDLES(1.05f, "candles_lit", "candles_lit"),
}

/** What a child puts on the table. */
internal enum class Thing(val picture: String, val reading: Reading, val spot: Spot) {
    CANDLES("candles", Reading("נ|רות ש|בת", "ne|ʁˈot ʃa|bˈat"), Spot.CANDLES),
    CUP("kiddush_cup", Reading("ג|בי|ע", "ɡa|vˈi|a"), Spot.CUP),
    CHALLOT("challah", Reading("שתי ח|לות", "ʃtˈej χa|lˈot"), Spot.CHALLOT),
    COVER("challah_cover", Reading("כי|סוי ח|לות", "ki|sˈuj χa|lˈot"), Spot.CHALLOT),
    SPICES("spice_box", Reading("ב|ש|מים", "be|sa|mˈim"), Spot.SPICES),
    BRAID("havdalah_candle", Reading("נר הב|ד|לה", "nˈeʁ hav|da|lˈa"), Spot.BRAID),
}

/** What is done at the table. An act without a [spot] changes the sky. The [words] are how its blessing is known. */
internal enum class Act(val picture: String, val reading: Reading, val spot: Spot?, val words: Reading = reading) {
    CANDLES("match", Reading("הד|ל|קת נ|רות", "had|la|kˈat ne|ʁˈot"), Spot.CANDLES),
    COVER("challah_cover", Reading("כי|סוי ה|ח|לות", "ki|sˈuj ha|χa|lˈot"), Spot.CHALLOT),
    KIDDUSH("kiddush_cup", Reading("קי|דוש", "ki|dˈuʃ"), Spot.CUP),
    WASH("natla", Reading("נ|טי|לת י|ד|יים", "ne|ti|lˈat ja|dˈa|jim"), Spot.NATLA),
    BREAD("challah", Reading("ה|מו|ציא", "ha|mo|tsˈi"), Spot.CHALLOT),
    STARS("sparkles", Reading("צאת ה|כו|כ|בים", "tsˈet ha|ko|χa|vˈim"), null),
    WINE("kiddush_cup", Reading("י|ין", "jˈa|jin"), Spot.CUP, Reading("בו|רא פרי ה|ג|פן", "bo|ʁˈe pʁˈi ha|ɡˈa|fen")),
    SPICES("spice_box", Reading("ב|ש|מים", "be|sa|mˈim"), Spot.SPICES, Reading("בו|רא מי|ני ב|ש|מים", "bo|ʁˈe mi|nˈej ve|sa|mˈim")),
    FIRE("match", Reading("נר", "nˈeʁ"), Spot.BRAID, Reading("בו|רא מ|או|רי ה|אש", "bo|ʁˈe me|ʔo|ʁˈej ha|ʔˈeʃ")),
    PART("siddur", Reading("הב|ד|לה", "hav|da|lˈa"), Spot.BOOK, Reading("המ|ב|דיל בין קו|דש ל|חול", "ha|mav|dˈil bˈejn kˈo|deʃ le|χˈol")),
    HOLIDAY_WINE("wine", Reading("י|ין", "jˈa|jin"), Spot.CUP),
    HOLIDAY_KIDDUSH("kiddush_cup", Reading("קי|דוש", "ki|dˈuʃ"), Spot.BOOK),
    HOLIDAY_FIRE("candles_lit", Reading("נר", "nˈeʁ"), Spot.HOLIDAY_CANDLES),
    TIME("clock", Reading("זמן", "zmˈan"), Spot.BOOK),
    BLESS("siddur", Reading("ב|ר|כה", "be|ʁa|χˈa"), Spot.BOOK),
    LIGHT("match", Reading("הד|ל|קה", "had|la|kˈa"), Spot.CANDLES),
    EYES("cover_eyes", Reading("כי|סוי עי|נ|יים", "ki|sˈuj ʔej|nˈa|jim"), Spot.LADY),
}

private val noSpices = Reading("ב|יום טוב בלי ב|ש|מים", "be|jˈom tˈov blˈi be|sa|mˈim")
private val noNeed = Reading("כאן אין צו|רך", "kˈan ʔˈejn tsˈo|ʁeχ")

/** An evening with its acts in their order. An [extra] act does not belong to it, for the [reason]. */
internal enum class Evening(val title: Reading, val spots: List<Spot>, val acts: List<Act>, val night: Boolean = false, val extra: Act? = null, val reason: Reading? = null, val source: String) {
    FRIDAY(Reading("ליל ש|בת", "lˈejl ʃa|bˈat"), listOf(Spot.CANDLES, Spot.CUP, Spot.CHALLOT, Spot.NATLA), listOf(Act.CANDLES, Act.KIDDUSH, Act.WASH, Act.BREAD), source = "מהשקיעה ועד הסעודה"),
    FRIDAY_COVERED(FRIDAY.title, FRIDAY.spots, listOf(Act.CANDLES, Act.COVER, Act.KIDDUSH, Act.WASH, Act.BREAD), source = "החלות מכוסות, כדי שלא יתביישו כשהיין קודם להן"),
    HAVDALAH(Reading("מו|צ|אי ש|בת", "mo|tsa|ʔˈej ʃa|bˈat"), listOf(Spot.CUP, Spot.SPICES, Spot.BRAID, Spot.BOOK), listOf(Act.STARS, Act.WINE, Act.SPICES, Act.FIRE, Act.PART), source = "מחכים לשלושה כוכבים"),
    YAVNEH(Reading("סי|מן יב|נ״ה", "si|mˈan jav|nˈe"), HAVDALAH.spots, listOf(Act.WINE, Act.SPICES, Act.FIRE, Act.PART), true, source = "יבנ״ה: יין, בשמים, נר, הבדלה"),
    YAKNEHAZ(Reading("ליל יום טוב ב|מו|צ|אי ש|בת", "lˈejl jˈom tˈov be|mo|tsa|ʔˈej ʃa|bˈat"), listOf(Spot.CUP, Spot.HOLIDAY_CANDLES, Spot.BOOK),
        listOf(Act.HOLIDAY_WINE, Act.HOLIDAY_KIDDUSH, Act.HOLIDAY_FIRE, Act.PART, Act.TIME), true, Act.SPICES, noSpices, "סימן יקנה״ז. חמישה סימנים, וקלף אחד מיותר"),
    SEPHARAD(Reading("הד|ל|קת נ|רות, מנ|הג ספ|רד", "had|la|kˈat ne|ʁˈot min|hˈaɡ sfa|ʁˈad"), listOf(Spot.CANDLES, Spot.BOOK, Spot.LADY), listOf(Act.BLESS, Act.LIGHT), extra = Act.EYES, reason = noNeed,
        source = "לדעה שמברכים לפני עשיית המצווה. לא כל הקלפים נחוצים"),
    ASHKENAZ(Reading("הד|ל|קת נ|רות, מנ|הג אש|כ|נז", "had|la|kˈat ne|ʁˈot min|hˈaɡ ʔaʃ|ke|nˈaz"), SEPHARAD.spots, listOf(Act.LIGHT, Act.EYES, Act.BLESS), source = "מכסים את העיניים כדי לא ליהנות מהאור לפני הברכה"),
}

/** The three meals of Shabbat, each with its sky. */
internal enum class Meal(val reading: Reading, val picture: String, val sky: Long) {
    NIGHT(Reading("ליל ש|בת", "lˈejl ʃa|bˈat"), "moon", 0xFF2B3566),
    MORNING(Reading("ש|בת ב|בו|קר", "ʃa|bˈat ba|bˈo|keʁ"), "sun", 0xFF8FD3F4),
    THIRD(Reading("ס|עו|דה שלי|שית", "se|ʔu|dˈa ʃli|ʃˈit"), "house", 0xFFF2A65E),
}

/** A smell and its blessing. */
internal enum class Spice(val picture: String, val reading: Reading) {
    TREE("myrtle", Reading("ה|דס", "ha|dˈas")),
    HERB("mint", Reading("נע|נע", "nˈaʔ|na")),
    MIXTURE("spice_mix", Reading("ת|ע|רו|בת", "ta|ʔa|ʁˈo|vet")),
}

/** The blessing on each of the [Spice]s, in the same order. */
internal val smells = listOf(Reading("ע|צי ב|ש|מים", "ʔa|tsˈej ve|sa|mˈim"), Reading("עש|בי ב|ש|מים", "ʔis|vˈej ve|sa|mˈim"), Reading("מי|ני ב|ש|מים", "mi|nˈej ve|sa|mˈim"))

internal fun sabbathRounds(level: Difficulty, random: Random): List<Challenge> {
    fun table(vararg things: Thing) = SetRound(things.toList().shuffled(random))
    fun acts(evening: Evening, words: Boolean = false) = ActsRound(evening, words, random)
    return when (level) {
        Difficulty.BABY -> listOf(table(Thing.CANDLES, Thing.CUP), table(Thing.CHALLOT, Thing.COVER, Thing.CUP), table(Thing.CUP, Thing.SPICES, Thing.BRAID),
            table(Thing.CANDLES, Thing.CUP, Thing.CHALLOT, Thing.COVER))
        Difficulty.LITTLE -> listOf(table(Thing.CANDLES, Thing.CUP, Thing.CHALLOT, Thing.COVER), acts(Evening.FRIDAY), table(Thing.CUP, Thing.SPICES, Thing.BRAID), acts(Evening.HAVDALAH))
        Difficulty.BIG -> listOf(acts(Evening.FRIDAY_COVERED), MealsRound(random), acts(Evening.YAVNEH, true))
        Difficulty.TEEN -> {
            val customs = listOf(false, true).shuffled(random)
            fun candles(ashkenaz: Boolean) = acts(if (ashkenaz) Evening.ASHKENAZ else Evening.SEPHARAD)
            listOf(candles(customs[0]), SpiceRound(customs[1], random), PlaceRound(random), acts(Evening.YAKNEHAZ), candles(customs[1]), SpiceRound(customs[0], random))
        }
    }
}
