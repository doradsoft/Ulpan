package com.doradsoft.ulpan

import com.doradsoft.ulpan.clock.JourneyRound
import com.doradsoft.ulpan.clock.Missing
import com.doradsoft.ulpan.clock.Story
import com.doradsoft.ulpan.clock.journeyRounds
import com.doradsoft.ulpan.clock.lengthOfTime
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyTest {
    @Test fun everyJourneyCanBeFinished() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) for (seed in 0..200) {
            for (round in journeyRounds(level, Random(seed)).map { it as JourneyRound }) {
                assertTrue(round.passing.isNotEmpty() && round.completionReading.text.isNotEmpty())
                assertEquals(round.story.lengths.size, round.lengths.size)
                assertTrue(round.from <= round.start && round.end <= round.to)
                // The marks of the line stay far enough from each other for a finger.
                assertTrue("${round.to - round.from}", (round.to - round.from) / round.step <= if (level == Difficulty.TEEN) 36 else 20)
                if (round.missing == Missing.LENGTH) {
                    var done: Boolean? = null
                    // The arrows of the hint lead to the length.
                    while (done == null) done = if (round.way(hours = true) != 0) round.turn(true, round.way(hours = true)) else round.turn(false, round.way(hours = false))
                    assertEquals(true, done)
                } else {
                    assertNull(round.drop())
                    round.hold((if (round.missing == Missing.START) round.start else round.end) + 1f)
                    assertEquals(true, round.drop())
                }
            }
        }
    }

    @Test fun theStoryIsToldInShortSentences() {
        val round = JourneyRound(Missing.END, Story.TRAIN, 8 * 60 + 45, listOf(30), 15, false)
        assertEquals("מתי הרכבת תגיע?", round.question.text)
        assertEquals(listOf("הרכבת יוצאת ברבע לתשע", "נוסעת חצי שעה"), round.autoReadings.map { it.text })
        // ב takes a hirik before a silent syllable.
        assertTrue(JourneyRound(Missing.END, Story.TRAIN, 8 * 60, listOf(30), 15, false).autoReadings[0].ipa.contains(" biʃmˈone"))
    }

    @Test fun midnightAndLengthsAreSpoken() {
        val night = JourneyRound(Missing.END, Story.TRAIN, 23 * 60 + 40, listOf(35), 5, true)
        assertEquals("שתים עשרה ורבע בלילה", night.completionReading.text)
        assertEquals("שעתיים", lengthOfTime(120).text)
        assertEquals("עשרים וחמש דקות", lengthOfTime(25).text)
        for (minutes in 5..175 step 5) lengthOfTime(minutes)
    }

    @Test fun timerGoesRoundInBothParts() {
        val round = JourneyRound(Missing.LENGTH, Story.BREAD, 14 * 60, listOf(90), 30, false)
        assertNull(round.turn(true, -1))
        assertEquals(180, round.timer)
        assertNull(round.turn(false, -1))
        assertEquals(210, round.timer)
        assertNull(round.turn(true, 1))
        assertEquals(true, round.turn(true, 1))
        // The picture waits at the start until the timer is right.
        assertEquals(round.start, round.at)
    }

    @Test fun onlyTrainsOfTheOlderPlayersLeaveFromAStation() {
        assertEquals("רכבת לחיפה", JourneyRound(Missing.LENGTH, Story.WAIT, 955, listOf(25), 5, true).sign?.text)
        assertNull(JourneyRound(Missing.END, Story.TRAIN, 540, listOf(60), 30, false).sign)
        assertNull(JourneyRound(Missing.END, Story.BREAD, 540, listOf(60), 5, true).sign)
    }
}
