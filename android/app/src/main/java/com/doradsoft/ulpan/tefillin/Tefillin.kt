package com.doradsoft.ulpan.tefillin

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** What is put on, in this order. Keep everything here in sync with SwiftUI. */
internal enum class Piece(val reading: Reading, val before: Reading, val picture: String) {
    TALLIT(Reading("ט|לית", "ta|lˈit"), Reading("קו|דם ט|לית", "kˈo|dem ta|lˈit"), "garment_gadol"),
    YAD(Reading("של יד", "ʃˈel jˈad"), Reading("קו|דם של יד", "kˈo|dem ʃˈel jˈad"), "tefillin_yad"),
    ROSH(Reading("של ראש", "ʃˈel ʁˈoʃ"), Reading("קו|דם של ראש", "kˈo|dem ʃˈel ʁˈoʃ"), "tefillin_rosh"),
}

/** A place on the body. The writing hand is the strong one. The places are parts of the picture, from its top left. */
internal enum class Spot(val x: Float, val y: Float, val width: Float, val height: Float, val reading: Reading) {
    HAIR(0.5f, 0.13f, 0.4f, 0.15f, Reading("ש|יער", "se|ʔˈaʁ")),
    BROW(0.5f, 0.27f, 0.4f, 0.13f, Reading("מ|צח", "mˈe|tsaχ")),
    CHEST(0.5f, 0.7f, 0.42f, 0.5f, Reading("גוף", "ɡˈuf")),
    STRONG_ARM(0.2f, 0.58f, 0.2f, 0.24f, Reading("ה|יד ש|כו|ת|בת", "ha|jˈad ʃe|ko|tˈe|vet")),
    STRONG_HAND(0.17f, 0.86f, 0.24f, 0.28f, Reading("ה|יד ש|כו|ת|בת", "ha|jˈad ʃe|ko|tˈe|vet")),
    WEAK_ARM(0.8f, 0.58f, 0.2f, 0.24f, Reading("ה|יד הש|ני|יה", "ha|jˈad haʃ|ni|jˈa")),
    WEAK_HAND(0.83f, 0.86f, 0.24f, 0.28f, Reading("ה|יד הש|ני|יה", "ha|jˈad haʃ|ni|jˈa")),
}

/** A set of cards and places. [right] gives for every card the places it may go to, and a card without places stays in the hand. */
internal enum class Match(val question: Reading, val source: String, val title: Reading?, val cards: List<Reading>, val slots: Int, val right: List<Set<Int>>, val done: Reading) {
    /** One strip with all four passages for the arm (place 4), and four strips for the head. */
    ROOMS(whichStrip, "ארבעה בתים בשל ראש, בית אחד בשל יד", null, listOf(oneStrip) + List(4) { smallStrip }, 5, listOf(setOf(4)) + List(4) { setOf(0, 1, 2, 3) }, Reading("ה|כול ב|פנים!", "ha|kˈol bi|fnˈim")),
    RASHI(whichOrder, "הסדר מימין לשמאל, למי שעומד מול המניח", Reading("ל|פי ר|ש״י", "le|fˈi ʁˈa|ʃi"), passages, 4, listOf(setOf(0), setOf(1), setOf(2), setOf(3)), inOrder),
    TAM(whichOrder, "הסדר מימין לשמאל, למי שעומד מול המניח", Reading("ל|פי ר|בי|נו תם", "le|fˈi ʁa|bˈe|nu tˈam"), passages, 4, listOf(setOf(0), setOf(1), setOf(3), setOf(2)), inOrder),
    ASHKENAZ(whichBlessing, "הרמ״א: ואחר כך אומרים ברוך שם", Reading("מנ|הג אש|כ|נז", "min|hˈaɡ ʔaʃ|ke|nˈaz"), blessings, 2, listOf(setOf(0), setOf(1), emptySet()), amen),
    SEPHARAD(whichBlessing, "השולחן ערוך, כשלא מפסיקים בין של יד לשל ראש", Reading("מנ|הג ספ|רד", "min|hˈaɡ sfa|ʁˈad"), blessings, 2, listOf(setOf(0), emptySet(), setOf(1)), amen),
    SHIN(Reading("אי|זו שין ב|כל צד?", "ʔˈej|zo ʃˈin be|χˈol tsˈad"), "ימין ושמאל של מי שמניח", null, listOf(Reading("של|שה רא|שים", "ʃlo|ʃˈa ʁa|ʃˈim"), Reading("אר|ב|עה רא|שים", "ʔaʁ|ba|ʔˈa ʁa|ʃˈim")), 2, listOf(setOf(0), setOf(1)), Reading("י|פה מ|אוד!", "ja|fˈe me|ʔˈod"));

    val needed = right.count { it.isNotEmpty() }
}

private val oneStrip get() = Reading("אר|בע פר|שי|ות", "ʔaʁ|bˈa paʁ|ʃi|jˈot")
private val smallStrip get() = Reading("פר|שי|יה א|חת", "paʁ|ʃi|jˈa ʔa|χˈat")
private val whichStrip get() = Reading("אי|זה קלף ל|אן?", "ʔˈej|ze klˈaf le|ʔˈan")
private val whichOrder get() = Reading("מה ס|דר ה|פר|שי|ות?", "mˈa sˈe|deʁ ha|paʁ|ʃi|jˈot")
private val inOrder get() = Reading("ה|ס|דר נ|כון!", "ha|sˈe|deʁ na|χˈon")
private val whichBlessing get() = Reading("מה מ|בר|כים?", "mˈa me|vaʁ|χˈim")
private val amen get() = Reading("א|מן!", "ʔa|mˈen")
private val passages get() = listOf(
    Reading("ק|דש", "ka|dˈeʃ"), Reading("ו|ה|יה כי י|בי|א|ך", "ve|ha|jˈa kˈi je|vi|ʔa|χˈa"), Reading("שמע", "ʃmˈa"), Reading("ו|ה|יה אם ש|מו|ע", "ve|ha|jˈa ʔˈim ʃa|mˈo|ʔa"),
)
private val blessings get() = listOf(
    Reading("ל|ה|ני|ח תפי|לין", "le|ha|nˈi|aχ tfi|lˈin"), Reading("על מצ|וות תפי|לין", "ʔˈal mits|vˈat tfi|lˈin"), Reading("בלי ב|ר|כה נו|ס|פת", "blˈi be|ʁa|χˈa no|sˈe|fet"),
)

/** A day of the year. On a day that is a sign by itself there are no תפילין. */
internal enum class Day(val reading: Reading, val worn: Boolean) {
    TUESDAY(Reading("יום שלי|שי", "jˈom ʃli|ʃˈi"), true),
    NEW_MONTH(Reading("ראש חו|דש", "ʁˈoʃ χˈo|deʃ"), true),
    HANUKKAH(Reading("ח|נו|כה", "χa|nu|kˈa"), true),
    PURIM(Reading("פו|רים", "pu|ʁˈim"), true),
    NINTH_OF_AV(Reading("תש|עה ב|אב ב|מנ|חה", "tiʃ|ʔˈa be|ʔˈav be|min|χˈa"), true),
    SHABBAT(Reading("ש|בת", "ʃa|bˈat"), false),
    NEW_YEAR(Reading("ראש ה|ש|נה", "ʁˈoʃ ha|ʃa|nˈa"), false),
    KIPPUR(Reading("יום כי|פור", "jˈom ki|pˈuʁ"), false),
    SHAVUOT(Reading("ש|בו|עות", "ʃa|vu|ʔˈot"), false),
}

internal fun tefillinRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG -> {
        val lefty = random.nextBoolean()
        listOf(DressRound(lefty, tallit = false), HeadRound(random), MatchRound(Match.ROOMS, random), UndressRound(!lefty, tallit = false))
    }
    Difficulty.TEEN -> {
        val orders = listOf(Match.RASHI, Match.TAM).shuffled(random)
        listOf(DressRound(random.nextInt(3) > 0, tallit = true), MatchRound(orders[0], random), MatchRound(if (random.nextBoolean()) Match.ASHKENAZ else Match.SEPHARAD, random),
            if (random.nextBoolean()) MatchRound(Match.SHIN, random) else DaysRound.deal(random), MatchRound(orders[1], random))
    }
}

internal val putOn = Reading("מ|ני|חים תפי|לין", "me|ni|χˈim tfi|lˈin")
internal val takeOff = Reading("חול|צים תפי|לין", "χol|tsˈim tfi|lˈin")
