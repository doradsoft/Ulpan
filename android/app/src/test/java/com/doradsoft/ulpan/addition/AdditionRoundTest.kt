package com.doradsoft.ulpan.addition

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class AdditionRoundTest {
    private val week = HebrewDay(HebrewCalendar.HESHVAN, 5, setOf(Parasha.NOACH))

    @Test
    fun fiveDifferentPairsHaveOneCorrectAnswerAndAgeAppropriateSizes() {
        for (mode in AdditionMode.entries) for (level in Difficulty.entries) {
            val items = mode == AdditionMode.ITEMS
            val range = when (level) {
                Difficulty.BABY -> 2..5
                Difficulty.LITTLE -> 4..10
                Difficulty.BIG -> if (items) 11..18 else 20..99
                Difficulty.TEEN -> if (items) 19..30 else 200..999
            }
            val count = minOf(4, level.ordinal + 2)
            repeat(40) { seed ->
                val rounds = additionRounds(level, Random(seed), week, mode)
                assertEquals(5, rounds.size)
                assertEquals(5, rounds.map { setOf(it.left, it.right) }.distinct().size)
                for (round in rounds) {
                    assertEquals(mode, round.mode)
                    assertTrue(round.left > 0 && round.right > 0)
                    if (items) assertTrue(maxOf(round.left, round.right) <= 15)
                    assertTrue(round.left + round.right in range)
                    assertEquals(count, round.choices.size)
                    assertEquals(count, round.choices.distinct().size)
                    assertTrue(round.choices.all { it in 1..range.last })
                    assertEquals(1, round.choices.count { it == round.left + round.right })
                    round.choices.forEachIndexed { index, answer ->
                        assertEquals(answer == round.left + round.right, round.onNumber(index))
                    }
                    assertNull(round.onNumber(count))
                }
            }
        }
    }

    @Test
    fun restoringTheSeedRepeatsTheSumsAndAnswerOrder() {
        fun deal(seed: Int) = additionRounds(Difficulty.BIG, Random(seed), week)
            .map { Triple(it.left, it.right, it.choices) }
        assertEquals(deal(7), deal(7))
        assertTrue((1..8).map(::deal).distinct().size > 1)
    }

    @Test
    fun countsRealObjectsFromBothTheFestivalAndTheWeeklyReading() {
        val day = HebrewDay(HebrewCalendar.KISLEV, 27, setOf(Parasha.MIKETZ))
        val rounds = additionRounds(Difficulty.BIG, Random(1), day)
        val topics = rounds.map { requireNotNull(it.topic) }
        assertTrue(topics.any { "חנוכה" in it.source })
        assertTrue(topics.any { "מקץ" in it.source })
        assertEquals(5, rounds.map { requireNotNull(it.counted).symbol }.distinct().size)
        for ((round, topic) in rounds.zip(topics)) {
            val counted = requireNotNull(round.counted)
            assertTrue(counted in topic.items)
            assertTrue(counted.item in round.source && counted.symbol.isNotBlank())
        }
        // Even on a single-parasha week, all five rounds use five distinct Torah-sourced objects.
        val vayechi = HebrewDay(HebrewCalendar.TEVET, 12, setOf(Parasha.VAYECHI))
        val singleRounds = additionRounds(Difficulty.BIG, Random(3), vayechi)
        assertEquals(5, singleRounds.map { requireNotNull(it.counted).symbol }.distinct().size)
    }

    @Test
    fun spokenNumeralsIncludeTheTeensAndJoinTheFinalComponent() {
        for (n in 1..999) assertTrue(numberReading(n).text.isNotBlank())
        assertEquals("שתים עשרה", numberReading(12).text)
        assertEquals("שלושים ושש", numberReading(36).text)
        assertEquals("מאה ועשר", numberReading(110).text)
        assertEquals("מאתיים ואחת עשרה", numberReading(211).text)
        assertEquals("שלוש מאות", numberReading(300).text)
        assertEquals("תשע מאות תשעים ותשע", numberReading(999).text)
    }
}
