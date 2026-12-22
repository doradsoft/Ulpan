package com.doradsoft.ulpan.clock

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ClockTimeTest {
    @Test
    fun aTurnMovesBothHandsAndWrapsAtTwelve() {
        assertThrows(IllegalArgumentException::class.java) { ClockTime(-1) }
        assertThrows(IllegalArgumentException::class.java) { ClockTime(720) }
        assertThrows(IllegalArgumentException::class.java) { ClockTime(3) }
        val noon = ClockTime(0)
        assertEquals("12:00", noon.digital)
        val before = noon.turn(-30f, Hand.MINUTE, 5)
        assertEquals("11:55", before.digital)
        assertEquals(357.5f, before.hourAngle, .0001f)
        assertEquals(330f, before.minuteAngle, .0001f)
        assertEquals(noon, before.turn(29f, Hand.MINUTE, 5))
        assertEquals("1:00", noon.turn(360f, Hand.MINUTE, 5).digital)
        val half = ClockTime(210)
        assertEquals(105f, half.hourAngle, .0001f)
        assertEquals(180f, half.minuteAngle, .0001f)
        assertEquals("2:30", half.turn(-30f, Hand.HOUR, 15).digital)
        assertEquals("3:45", half.atMark(-87f, Hand.MINUTE, 15).digital)
        assertEquals("12:30", half.atMark(356f, Hand.HOUR, 15).digital)
        assertEquals("9:30", half.atMark(-93f, Hand.HOUR, 15).digital)
        assertEquals("3:30", half.turn(14f, Hand.MINUTE, 15).digital)
        assertEquals("3:35", half.turn(31f, Hand.MINUTE, 5).digital)
        assertEquals("3:05", half.atMark(29f, Hand.MINUTE, 5).digital)
    }

    @Test
    fun readHebrewHoursAndMinutesAcrossTwelve() {
        fun spoken(h: Int, m: Int) = ClockTime(h % 12 * 60 + m).reading().text
        assertEquals("אחת בדיוק", spoken(1, 0))
        assertEquals("שתיים ורבע", spoken(2, 15))
        assertEquals("אחת עשרה וחצי", spoken(11, 30))
        assertEquals("רבע לשתים עשרה", spoken(11, 45))
        assertEquals("רבע לאחת", spoken(12, 45))
        assertEquals("שלוש וחמש דקות", spoken(3, 5))
        assertEquals("עשרים וחמש דקות לשבע", spoken(6, 35))
        assertEquals("חמש דקות לשתיים", spoken(1, 55))
        for (n in 0 until 720 step 5) {
            val voice = ClockTime(n).reading()
            assertEquals(voice.syllables.size, voice.sounds.size)
            assertEquals(voice.text.lastIndex, voice.syllables.last().last)
            assertEquals(voice.ipa.lastIndex, voice.sounds.last().last)
        }
    }

    @Test
    fun eachDealAlternatesReadingAndSettingWithUniqueHoursAndPlausibleChoices() {
        assertThrows(IllegalStateException::class.java) { clockRounds(Difficulty.BABY, Random(0)) }
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            fun deal(seed: Int) = clockRounds(level, Random(seed))
            fun pairs(seed: Int) = deal(seed).map { Triple(it.target, it.start, it.choices) }
            assertEquals(pairs(18), pairs(18))
            assertNotEquals(pairs(18), pairs(19))
            val step = when (level) {
                Difficulty.LITTLE -> 60
                Difficulty.BIG -> 15
                else -> 5
            }
            repeat(24) { seed ->
                val rounds = deal(seed)
                assertEquals(8, rounds.size)
                assertEquals(8, rounds.distinctBy { it.target.hour }.size)
                if (step == 15) {
                    for (phase in listOf(true, false)) {
                        assertEquals(setOf(0, 15, 30, 45), rounds.filter { it.setting == phase }
                            .map { it.target.minute }.toSet())
                    }
                }
                if (step == 5) {
                    val minutes = rounds.map { it.target.minute }
                    assertEquals(8, minutes.distinct().size)
                    assertTrue(minutes.all { it % 5 == 0 })
                    assertTrue(minutes.count { it % 15 == 0 } in 0..2)
                }
                for ((i, round) in rounds.withIndex()) {
                    assertEquals(step, round.step)
                    assertEquals(0, round.target.minute % step)
                    assertEquals(0, round.start.minute % step)
                    assertEquals(i % 2 == 1, round.setting)
                    assertEquals(round.target.reading().text, round.requested.text)
                    assertNull(round.onNumber(-1))
                    assertNull(round.onNumber(5))
                    if (round.setting) {
                        assertNotEquals(round.target.hour, round.start.hour)
                        if (step < 60) assertNotEquals(round.target.minute, round.start.minute)
                        assertSame(round.requested, round.autoReadings.single())
                        assertNull(round.onNumber(0))
                    } else {
                        assertEquals(round.target, round.start)
                        assertTrue(round.autoReadings.isEmpty())
                        assertEquals(if (step == 60) 3 else 4, round.choices.distinct().size)
                        assertEquals(round.choices.size, round.readings.size)
                        assertEquals(1, round.choices.count { it == round.target })
                        for ((slot, choice) in round.choices.withIndex()) {
                            assertEquals(0, choice.minute % step)
                            assertEquals(choice == round.target, round.onNumber(slot))
                        }
                    }
                }
            }
        }
    }
}
