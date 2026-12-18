package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar.*
import com.doradsoft.ulpan.Parasha.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

// Dates checked against Hebcal's Israel calendar, e.g. https://www.hebcal.com/sedrot/5786?i=on
class ParashaTest {
    private fun expect(year: Int, month: Int, day: Int, vararg readings: Parasha) {
        assertEquals("$year/$month/$day", readings.toList(), IsraelParasha.forWeek(year, month, day).toList())
    }

    @Test
    fun sundayThroughShabbatShareOneReading() {
        for (day in 11..17) expect(5786, HESHVAN, day, VAYERA)
        expect(5786, HESHVAN, 18, CHAYEI_SARA)
        expect(5786, AV, 18, EIKEV)
        expect(5786, AV, 25, REEH)
        expect(5786, ELUL, 2, SHOFTIM)
    }

    @Test
    fun allSixIsraeliPairsOccurIn5786() {
        expect(5786, ADAR, 25, VAYAKHEL, PEKUDEI)
        expect(5786, IYAR, 1, TAZRIA, METZORA)
        expect(5786, IYAR, 8, ACHAREI_MOT, KEDOSHIM)
        expect(5786, IYAR, 22, BEHAR, BECHUKOTAI)
        expect(5786, TAMUZ, 26, MATOT, MASEI)
        expect(5786, ELUL, 23, NITZAVIM, VAYELECH)
    }

    @Test
    fun leapYearHasTwoAdarsAndCanStillHavePairedReadings() {
        expect(5787, ADAR_1, 6, TERUMAH)
        expect(5787, ADAR_1, 27, VAYAKHEL)
        expect(5787, ADAR, 4, PEKUDEI)
        expect(5787, IYAR, 1, KEDOSHIM)
        expect(5787, TAMUZ, 26, MATOT, MASEI)
        assertThrows(IllegalArgumentException::class.java) { IsraelParasha.forWeek(5786, ADAR_1, 1) }
    }

    @Test
    fun israelResumesAfterSevenDaysOfPesachAndOneDayOfShavuot() {
        expect(5778, NISAN, 15)
        expect(5778, NISAN, 22, SHEMINI)
        expect(5778, IYAR, 20, BEHAR)
        expect(5778, IYAR, 27, BECHUKOTAI)
        expect(5782, NISAN, 22, ACHAREI_MOT)
        expect(5782, TAMUZ, 24, MATOT)
        expect(5782, AV, 2, MASEI)
        expect(5786, NISAN, 17)
        expect(5786, NISAN, 24, SHEMINI)
        expect(5786, SIVAN, 7, NASO)
        expect(5786, TAMUZ, 5, CHUKAT)
        expect(5786, TAMUZ, 12, BALAK)
    }

    @Test
    fun lateElulCanPointToHaazinuVayelechOrRoshHashana() {
        expect(5784, ELUL, 29, HAAZINU)
        expect(5785, TISHRI, 3, HAAZINU)
        expect(5785, ADAR, 22, VAYAKHEL)
        expect(5785, ADAR, 29, PEKUDEI)
        expect(5785, ELUL, 27, NITZAVIM)
        expect(5785, ELUL, 29, VAYELECH)
        expect(5786, TISHRI, 5, VAYELECH)
        expect(5786, TISHRI, 12, HAAZINU)
        expect(5786, ELUL, 29)
        expect(5787, TISHRI, 1)
        expect(5787, TISHRI, 8, HAAZINU)
    }

    @Test
    fun festivalsReplaceTheWeeklyPortionAndSimchatTorahClosesTheCycleEvenMidweek() {
        expect(5785, TISHRI, 10)
        expect(5785, TISHRI, 17)
        expect(5785, TISHRI, 22, VEZOT_HABERACHA)
        expect(5785, TISHRI, 23, BERESHIT)
        expect(5787, TISHRI, 15)
        expect(5787, TISHRI, 16, VEZOT_HABERACHA)
        expect(5787, TISHRI, 22, VEZOT_HABERACHA)
        expect(5787, TISHRI, 29, BERESHIT)
    }
}
