package com.doradsoft.ulpan

import com.doradsoft.ulpan.clock.DayTime
import com.doradsoft.ulpan.clock.FixClockRound
import com.doradsoft.ulpan.clock.Segments
import com.doradsoft.ulpan.clock.SetClockRound
import com.doradsoft.ulpan.clock.digitalRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DigitalClockTest {
    @Test fun everyClockCanBeSetAndRepaired() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) for (seed in 0..200) {
            for (round in digitalRounds(level, Random(seed))) {
                if (round is SetClockRound) {
                    assertFalse(round.time == round.target)
                    assertEquals(level == Difficulty.TEEN && !round.sign, round.target.full)
                    val last = generateSequence { if (round.time.hour != round.target.hour) round.turn(true, 1) ?: false
                        else round.turn(false, 1) ?: false }.take(60).first { it }
                    assertTrue(last)
                } else if (round is FixClockRound) {
                    val taps = round.dead.flatMap { slot -> round.target.digits[slot]?.let(Segments::of).orEmpty().map { slot to it } }
                    assertTrue(taps.isNotEmpty())
                    assertTrue(taps.map { (slot, segment) -> round.tap(slot, segment) }.contains(true))
                }
            }
        }
    }

    @Test fun stationSignSpeaksThePrintedHourWithoutGivingAwayTheConversion() {
        fun station(minutes: Int) = SetClockRound(DayTime(minutes, false), DayTime(540, false), 5, 0, sign = true)
        val round = station(16 * 60 + 30)
        assertEquals("שש עשרה ושלושים דקות", round.cardReading.text)
        assertEquals(round.cardReading, round.autoReadings.single())
        assertEquals("ארבע וחצי", round.completionReading.text)
        assertEquals("עשרים ושלוש בדיוק", station(11 * 60).cardReading.text)
    }

    @Test fun timesAreShownAndSpoken() {
        assertEquals("4:30", DayTime(16 * 60 + 30, false).text)
        assertEquals("16:30", DayTime(16 * 60 + 30, true).text)
        assertEquals("00:15", DayTime(15, true).text)
        assertEquals("ארבע וחצי אחר הצהריים", DayTime(16 * 60 + 30, true).reading().text)
        assertEquals("שתים עשרה ורבע בלילה", DayTime(15, true).reading().text)
        assertEquals("רבע לחמש", DayTime(16 * 60 + 45, false).reading().text)
        for (minutes in 0 until 1440 step 5) DayTime(minutes, true).reading()
    }

    @Test fun hoursAndMinutesTurnApart() {
        val time = DayTime(6 * 60 + 55, false)
        assertEquals("6:00", time.turnMinute(5).text)
        // Twelve hours go around from six in the morning.
        assertEquals("5:55", time.turnHour(-1).text)
        assertEquals("23:00", DayTime(0, true).turnHour(-1).text)
    }

    @Test fun otherShapesOfADigitCount() {
        val seven = FixClockRound(DayTime(7 * 60, false), setOf(1), 0)
        assertNull(seven.tap(1, 'f'))
        assertNull(seven.tap(1, 'a'))
        assertNull(seven.tap(1, 'b'))
        assertEquals(true, seven.tap(1, 'c'))
        assertTrue(Segments.shows("cdefg".toSet(), 6))
        assertFalse(Segments.shows("bc".toSet(), 7))
    }
}
