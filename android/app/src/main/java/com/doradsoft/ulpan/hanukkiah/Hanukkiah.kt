package com.doradsoft.ulpan.hanukkiah

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** The eight nights. Keep in sync with SwiftUI. */
internal val nights = listOf(Reading("לי|לה רא|שון", "lˈaj|la ʁi|ʃˈon"), Reading("לי|לה ש|ני", "lˈaj|la ʃe|nˈi"), Reading("לי|לה שלי|שי", "lˈaj|la ʃli|ʃˈi"), Reading("לי|לה ר|בי|עי", "lˈaj|la ʁe|vi|ʔˈi"),
    Reading("לי|לה ח|מי|שי", "lˈaj|la χa|mi|ʃˈi"), Reading("לי|לה שי|שי", "lˈaj|la ʃi|ʃˈi"), Reading("לי|לה שבי|עי", "lˈaj|la ʃvi|ʔˈi"), Reading("לי|לה שמי|ני", "lˈaj|la ʃmi|nˈi"))

/** The blessings before the lighting in their order, known by their last words. The last is said on the first night only. */
internal enum class Blessing(val reading: Reading) {
    LIGHT(Reading("ל|הד|ליק נר", "le|had|lˈik nˈeʁ")),
    MIRACLES(Reading("ש|ע|שה ני|סים", "ʃe|ʔa|sˈa ni|sˈim")),
    TIME(Reading("ש|ה|ח|יי|נו", "ʃe|he|χe|jˈa|nu")),
}

/** A height beside the door in טפחים: under three, up to ten, and above ten. */
internal enum class Level(val part: Float, val reading: Reading) {
    HIGH(0.45f, Reading("מ|על ע|ש|רה טפ|חים", "me|ʔˈal ʔa|sa|ʁˈa tfa|χˈim")), LOW(0.36f, Reading("בין שלו|שה ל|ע|ש|רה טפ|חים", "bˈejn ʃlo|ʃˈa la|ʔa|sa|ʁˈa tfa|χˈim")), FLOOR(0.19f, Reading("ל|מ|טה משלו|שה טפ|חים", "le|mˈa|ta miʃlo|ʃˈa tfa|χˈim"))
}

/** A place beside the door, as whoever comes in sees it. */
internal data class Spot(val right: Boolean, val level: Level)

internal enum class Flame(val picture: String, val reading: Reading) {
    HANUKKIAH("hanukkiah", Reading("ח|נו|כי|יה", "χa|nu|ki|jˈa")),
    SHABBAT("candles_lit", Reading("נ|רות ש|בת", "ne|ʁˈot ʃa|bˈat")),
    KIDDUSH("kiddush_cup", Reading("קי|דוש", "ki|dˈuʃ")),
    HAVDALAH("havdalah_candle_lit", Reading("הב|ד|לה", "hav|da|lˈa")),
}

/** An evening when Hanukkah meets Shabbat, with what is done in its order. */
internal enum class Meeting(val title: Reading, val order: List<Flame>, val stars: Boolean, val source: String) {
    FRIDAY(Reading("ע|רב ש|בת", "ʔˈe|ʁev ʃa|bˈat"), listOf(Flame.HANUKKIAH, Flame.SHABBAT, Flame.KIDDUSH), false, "בנרות השבת מקבלים את השבת, ואחר כך לא מדליקים"),
    SYNAGOGUE(Reading("מו|צ|אי ש|בת ב|בית ה|כנ|סת", "mo|tsa|ʔˈej ʃa|bˈat be|vˈejt ha|knˈe|set"), listOf(Flame.HANUKKIAH, Flame.HAVDALAH), true, "בבית הכנסת מפרסמים את הנס קודם"),
    HOME(Reading("מו|צ|אי ש|בת ב|ב|ית: מנ|הג ספ|רד", "mo|tsa|ʔˈej ʃa|bˈat ba|bˈa|jit min|hˈaɡ sfa|ʁˈad"), listOf(Flame.HAVDALAH, Flame.HANUKKIAH), true, "תדיר קודם. באשכנז יש שני מנהגים"),
}

internal fun hanukkiahRounds(level: Difficulty, random: Random): List<Challenge> {
    fun light(nights: IntRange, ordered: Boolean = true, bless: Boolean = false) = LightRound(nights.random(random), ordered, bless)
    return when (level) {
        Difficulty.BABY -> listOf(light(1..2, false), light(3..4, false), light(5..8, false))
        Difficulty.LITTLE -> listOf(light(2..4), ForgeRound.deal(3, random), light(5..8))
        Difficulty.BIG -> listOf(ForgeRound.deal(7, random), light(1..1, bless = true), DoorRound(), light(4..8, bless = true))
        Difficulty.TEEN -> {
            val oil = listOf(OilRound(true, random.nextInt(2, 4)), OilRound(false, random.nextInt(3, 5))).shuffled(random)
            listOf(MeetingRound(Meeting.FRIDAY, random.nextBoolean()), oil[0], MeetingRound(if (random.nextBoolean()) Meeting.SYNAGOGUE else Meeting.HOME, random.nextBoolean()), oil[1])
        }
    }
}
