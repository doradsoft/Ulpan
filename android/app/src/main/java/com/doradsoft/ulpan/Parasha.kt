package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.Parasha.*
import java.time.DayOfWeek.*

/** In reading order. A double portion consists of two consecutive entries. */
enum class Parasha(val label: String) {
    BERESHIT("בראשית"), NOACH("נח"), LECH_LECHA("לך לך"), VAYERA("וירא"),
    CHAYEI_SARA("חיי שרה"), TOLDOT("תולדות"), VAYETZEI("ויצא"), VAYISHLACH("וישלח"),
    VAYESHEV("וישב"), MIKETZ("מקץ"), VAYIGASH("ויגש"), VAYECHI("ויחי"),

    SHEMOT("שמות"), VAERA("וארא"), BO("בא"), BESHALACH("בשלח"), YITRO("יתרו"),
    MISHPATIM("משפטים"), TERUMAH("תרומה"), TETZAVEH("תצווה"), KI_TISA("כי תשא"),
    VAYAKHEL("ויקהל"), PEKUDEI("פקודי"),

    VAYIKRA("ויקרא"), TZAV("צו"), SHEMINI("שמיני"), TAZRIA("תזריע"), METZORA("מצורע"),
    ACHAREI_MOT("אחרי מות"), KEDOSHIM("קדושים"), EMOR("אמור"), BEHAR("בהר"), BECHUKOTAI("בחוקותי"),

    BAMIDBAR("במדבר"), NASO("נשא"), BEHAALOTCHA("בהעלותך"), SHLACH("שלח לך"),
    KORACH("קורח"), CHUKAT("חוקת"), BALAK("בלק"), PINCHAS("פינחס"), MATOT("מטות"), MASEI("מסעי"),

    DEVARIM("דברים"), VAETCHANAN("ואתחנן"), EIKEV("עקב"), REEH("ראה"), SHOFTIM("שופטים"),
    KI_TETZE("כי תצא"), KI_TAVO("כי תבוא"), NITZAVIM("ניצבים"), VAYELECH("וילך"),
    HAAZINU("האזינו"), VEZOT_HABERACHA("וזאת הברכה"),
}

object IsraelParasha {
    internal fun shortKislev(year: Int) = (roshHashana(year + 1L) - roshHashana(year.toLong())) % 10 == 3L

    /**
     * Upcoming Shabbat, including today. Use the Hebrew year and ICU's zero-based month.
     * Festival readings have no weekly portion, except Simchat Torah (even on a weekday).
     */
    fun forWeek(year: Int, month: Int, day: Int): Set<Parasha> {
        require(year > 0)
        val start = roshHashana(year.toLong())
        val next = roshHashana(year + 1L)
        val length = (next - start).toInt()
        val leap = length > 355
        val months = intArrayOf(
            30, if (length % 10 == 5) 30 else 29, if (length % 10 == 3) 29 else 30, 29, 30,
            if (leap) 30 else 0, 29, 30, 29, 30, 29, 30, 29,
        )
        require(month in months.indices && day in 1..months[month]) { "Invalid Hebrew date" }
        if (month == HebrewCalendar.TISHRI && day == 22) return setOf(VEZOT_HABERACHA)

        val today = start + months.take(month).sum() + day - 1
        val shabbat = today + (6 - today % 7)
        // Late Elul can already point to a Shabbat in the following year.
        val dayOfYear = (shabbat - if (shabbat >= next) next else start).toInt() + 1
        if (dayOfYear <= 22) return when (dayOfYear) {
            1, 2, 10, in 15..21 -> emptySet()
            22 -> setOf(VEZOT_HABERACHA)
            5, 6 -> setOf(VAYELECH)
            else -> setOf(HAAZINU)
        }

        // Bereshit starts on the first Shabbat after 22 Tishri. Only Pesach interrupts
        // the rest of the cycle in Israel, as 6 Sivan never falls on Shabbat.
        val pesach = start + months.take(HebrewCalendar.NISAN).sum() + 14
        if (shabbat in pesach..pesach + 6) return emptySet()
        var index = (dayOfYear - 23) / 7
        if (shabbat > pesach) index--

        // The six possible Israeli pairings, in order. Chukat and Balak stay separate.
        // https://www.shoresh.org.il/spages/articles/parashathibur.htm
        val pairs = buildList {
            if (!leap) {
                if (weekday(start) != THURSDAY || weekday(pesach) != SUNDAY) add(VAYAKHEL)
                add(TAZRIA)
                add(ACHAREI_MOT)
                if (weekday(pesach) != SATURDAY) add(BEHAR)
            }
            if (!leap || weekday(start) == SATURDAY || weekday(pesach) == THURSDAY) add(MATOT)
            if (weekday(next) == THURSDAY || weekday(next) == SATURDAY) add(NITZAVIM)
        }
        for (first in pairs) {
            if (index < first.ordinal) break
            if (index == first.ordinal) return setOf(first, Parasha.entries[index + 1])
            index++
        }
        return setOf(Parasha.entries[index])
    }

    private fun weekday(day: Long) = SUNDAY.plus(day)
    private fun isLeap(year: Long) = (7 * year + 1) % 19 < 7

    // Count days from the Sunday preceding the first molad, using 1080 parts per hour.
    // Molad and postponement rules: https://eclipse.gsfc.nasa.gov/SEhelp/calendars.html §3.1.1
    private fun roshHashana(year: Long): Long {
        val months = (235 * year - 234) / 19
        val hour = 1080
        val molad = 5 * hour + 204 + months * ((29 * 24 + 12) * hour + 793)
        var day = 1 + molad / (24 * hour)
        val time = molad % (24 * hour)
        if (time >= 18 * hour ||
            weekday(day) == TUESDAY && !isLeap(year) && time >= 9 * hour + 204 ||
            weekday(day) == MONDAY && isLeap(year - 1) && time >= 15 * hour + 589
        ) day++
        return when (weekday(day)) {
            SUNDAY, WEDNESDAY, FRIDAY -> day + 1
            else -> day
        }
    }
}
