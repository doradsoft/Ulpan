package com.doradsoft.ulpan.moon

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.melachot.Sorting
import com.doradsoft.ulpan.melachot.Thing
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.random.Random

/** The days from one molad to the next: 29 days, 12 hours and 793 parts of an hour. Keep everything here in sync with SwiftUI. */
internal const val MONTH = 29.53f

/** What else is seen when a wish comes true. [LAP] is a whole turn from molad to molad. */
internal enum class Sight { PLAIN, SOLAR, LUNAR, LAP }

/** Where the moon should be: [days] after the molad, give or take [slack]. The [note] shows when it is there. */
internal data class Wish(val name: Reading, val days: List<Float>, val slack: Float, val note: String = "", val sight: Sight = Sight.PLAIN) {
    fun fits(age: Float) = days.any { day -> abs((age - day + MONTH * 1.5f).mod(MONTH) - MONTH / 2) <= slack }
}

/** A date is the night on which it begins, for an observer in Israel. */
private fun date(name: Reading, day: Int, note: String) = Wish(name, listOf(day - 0.5f), 0.9f, note)

internal val shapes = listOf(
    Wish(Reading("י|ר|ח מ|לא", "ja|ʁˈe|aχ ma|lˈe"), listOf(14.75f), 1.3f),
    Wish(Reading("ח|צי י|ר|ח", "χa|tsˈi ja|ʁˈe|aχ"), listOf(7.4f, 22.1f), 1.2f),
    Wish(Reading("חר|מש דק", "χeʁ|mˈeʃ dˈak"), listOf(3f, 26.5f), 1.5f),
    Wish(Reading("ש|מ|ים בלי י|ר|ח", "ʃa|mˈa|jim blˈi ja|ʁˈe|aχ"), listOf(0f), 1f),
)
internal val thin = listOf(
    date(Reading("ראש חו|דש", "ʁˈoʃ χˈo|deʃ"), 1, "א׳ בחודש: חרמש דק מאוד"),
    date(Reading("ראש ה|ש|נה", "ʁˈoʃ ha|ʃa|nˈa"), 1, "א׳ בתשרי: בכסה ליום חגנו"),
)
internal val full = listOf(
    date(Reading("ליל ה|ס|דר", "lˈejl ha|sˈe|deʁ"), 15, "ט״ו בניסן: ירח מלא"),
    date(Reading("סו|כות", "su|kˈot"), 15, "ט״ו בתשרי: ירח מלא"),
    date(Reading("ט״ו בש|בט", "tˈu biʃ|vˈat"), 15, "ט״ו בשבט: ירח מלא"),
    date(Reading("ט״ו ב|אב", "tˈu be|ʔˈav"), 15, "ט״ו באב: ירח מלא"),
)
internal val quarters = listOf(
    Wish(Reading("מו|לד", "mo|lˈad"), listOf(0f), 0.9f, "הירח בין השמש לארץ, ולא רואים אותו"),
    Wish(Reading("ר|בע רא|שון", "ʁˈe|va ʁi|ʃˈon"), listOf(7.4f), 0.9f, "הצד הימני מואר"),
    Wish(Reading("י|ר|ח מ|לא", "ja|ʁˈe|aχ ma|lˈe"), listOf(14.75f), 0.9f, "הארץ בין השמש לירח"),
    Wish(Reading("ר|בע אח|רון", "ʁˈe|va ʔaχ|ʁˈon"), listOf(22.1f), 0.9f, "הצד השמאלי מואר"),
)
internal val dates = listOf(
    date(Reading("ראש ה|ש|נה", "ʁˈoʃ ha|ʃa|nˈa"), 1, "א׳ בתשרי"),
    date(Reading("יום ה|כי|פו|רים", "jˈom ha|ki|pu|ʁˈim"), 10, "י׳ בתשרי"),
    date(Reading("ליל ה|ס|דר", "lˈejl ha|sˈe|deʁ"), 15, "ט״ו בניסן"),
    date(Reading("ל״ג ב|עו|מר", "lˈaɡ ba|ʔˈo|meʁ"), 18, "י״ח באייר"),
    date(Reading("נר רא|שון של ח|נו|כה", "nˈeʁ ʁi|ʃˈon ʃˈel χa|nu|kˈa"), 25, "כ״ה בכסלו"),
    date(Reading("שבו|עות", "ʃavu|ʔˈot"), 6, "ו׳ בסיוון"),
)
internal val eclipses = listOf(
    Wish(Reading("לי|קוי ח|מה", "li|kˈuj χa|mˈa"), listOf(0f), 0.7f, "רק במולד, כשהירח בדיוק בין השמש לארץ", Sight.SOLAR),
    Wish(Reading("לי|קוי לב|נה", "li|kˈuj leva|nˈa"), listOf(14.75f), 0.7f, "רק בירח מלא, כשהארץ בדיוק בין השמש לירח", Sight.LUNAR),
)
internal val lap = Wish(Reading("סי|בוב ש|לם", "si|bˈuv ʃa|lˈem"), emptyList(), 0f, "כ״ט י״ב תשצ״ג: לכן בחודש 29 או 30 יום", Sight.LAP)

/** The start differs by custom, so every night on which the moon is seen and still fills is right (שולחן ערוך אורח חיים תכ״ו). */
internal val kiddush = Wish(Reading("קי|דוש לב|נה", "ki|dˈuʃ leva|nˈa"), listOf(7.8f), 6.8f, "כשהלבנה מתמלאת. ההתחלה לפי המנהג")

/** The days of the moons that are put in order, and their pictures. */
internal val moonDays = mapOf(3 to "ג׳", 7 to "ז׳", 11 to "י״א", 15 to "ט״ו", 18 to "י״ח", 22 to "כ״ב", 27 to "כ״ז")
/** How the days of [moonDays] are read. */
internal val moonDates = mapOf(
    3 to Reading("ג׳ בחודש", "ɡˈimel baχˈodeʃ"), 7 to Reading("ז׳ בחודש", "zˈajin baχˈodeʃ"), 11 to Reading("י״א בחודש", "judʔˈalef baχˈodeʃ"), 15 to Reading("ט״ו בחודש", "tetvˈav baχˈodeʃ"),
    18 to Reading("י״ח בחודש", "judχˈet baχˈodeʃ"), 22 to Reading("כ״ב בחודש", "kafbˈet baχˈodeʃ"), 27 to Reading("כ״ז בחודש", "kafzˈajin baχˈodeʃ"),
)
internal fun moonPicture(day: Int) = if (day == 15) "moon_full" else "moon_$day"
private val waxing = Reading("מת|מ|לא", "mit|ma|lˈe")
private val waning = Reading("מת|מ|עט", "mit|ma|ʔˈet")
internal fun moonName(day: Int) = when (day) {
    3, 27 -> shapes[2].name
    7, 22 -> shapes[1].name
    15 -> shapes[0].name
    else -> Reading("כמ|עט מ|לא", "kim|ʔˈat ma|lˈe")
}

private fun grows(random: Random) = SortRound(
    Sorting(Reading("מת|מ|לא או מת|מ|עט?", "mit|ma|lˈe ʔˈo mit|ma|ʔˈet"), "בארץ ישראל: צד ימין מואר כשהירח מתמלא", Reading("כל ה|כ|בוד!", "kˈol ha|ka|vˈod"), Reading("ב|צד ה|ש|ני", "ba|tsˈad ha|ʃe|nˈi")),
    listOf(Thing(waxing), Thing(waning)), moonDays.keys.filter { it != 15 }.map { Thing(moonName(it), moonPicture(it)) to if (it < 15) 0 else 1 }.shuffled(random),
)

internal fun moonRounds(level: Difficulty, random: Random): List<Challenge> {
    fun mixed(wishes: List<Wish>) = wishes.shuffled(random)

    /** The place of [kiddush] is wide, so the next wish must not be right there as well. */
    fun blessed(count: Int): List<Wish> {
        val next = mixed(dates).first { abs(it.days[0] - kiddush.days[0]) > it.slack + kiddush.slack }
        return listOf(kiddush, next) + mixed(dates - next).take(count)
    }
    return when (level) {
        Difficulty.BABY -> listOf(SkyRound(mixed(shapes).take(3), orbit = false, shown = true), SkyRound(mixed(shapes), orbit = false, shown = true), SkyRound(mixed(shapes), orbit = false, shown = true))
        Difficulty.LITTLE -> {
            val nights = mixed(full)
            val starts = mixed(thin)
            listOf(SkyRound(mixed(shapes), orbit = false), OrderRound(listOf(3, 7, 15, 22, 27), random), SkyRound(listOf(nights[0], starts[0], nights[1], starts[1]), orbit = false), OrderRound(moonDays.keys.toList(), random))
        }
        Difficulty.BIG -> listOf(SkyRound(mixed(quarters), orbit = true), grows(random), SkyRound(blessed(2), orbit = true), OrderRound(moonDays.keys.toList(), random))
        Difficulty.TEEN -> listOf(SkyRound(mixed(eclipses) + lap, orbit = true), grows(random), SkyRound(blessed(3), orbit = true), OrderRound(moonDays.keys.toList(), random))
    }
}
