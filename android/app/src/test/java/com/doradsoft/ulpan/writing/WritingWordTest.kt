package com.doradsoft.ulpan.writing

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.studyTopics
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class WritingWordTest {
    @Test
    fun weeklyWordsMatchTheReadingsForNasoAndBalak() {
        fun vocabulary(portion: Parasha) =
            studyTopics(HebrewDay(HebrewCalendar.HESHVAN, 1, setOf(portion))).single().words
        assertTrue("אתון" in vocabulary(Parasha.BALAK))
        assertTrue("גפן" in vocabulary(Parasha.NASO))
        assertEquals("ʔatˈon", wordReading("אתון").ipa)
        assertEquals("ɡˈefen", wordReading("גפן").ipa)
    }

    @Test
    fun beginnerHandwritingStartsWithShortWordsInEveryPortion() {
        for (portion in Parasha.entries) {
            val day = HebrewDay(HebrewCalendar.HESHVAN, 1, setOf(portion))
            val topic = studyTopics(day).single()
            val deck = writingWords(Difficulty.BABY, Random(13), day)
            assertEquals(5, deck.map { it.word }.distinct().size)
            assertTrue(deck.all { it.source == topic.source && it.word in topic.words && it.word.length <= 4 })
            assertEquals(topic.words.map { it.length }.sorted().take(5), deck.map { it.word.length })
            for (entry in deck) {
                assertEquals(entry.word, entry.wholeWord.text)
                assertEquals(entry.word.indices.map { it..it }, entry.spelling.syllables)
                assertEquals(entry.word.map(::letterName), entry.letters)
            }
        }
    }

    @Test
    fun beginnerDeckMixesTheHolidayAndDoublePortionAndShufflesTies() {
        val day = HebrewDay.inYear(5786, HebrewCalendar.ADAR, 25)
        fun deal(seed: Int) = writingWords(Difficulty.BABY, Random(seed), day)
        val deck = deal(42)
        assertEquals(listOf("פורים", "פרשת ויקהל", "פרשת פקודי"), deck.take(3).map { it.source })
        assertEquals(5, deck.map { it.word }.distinct().size)
        assertEquals(deck.map { it.word }, deal(42).map { it.word })
        assertTrue((0..20).map { deal(it).first().word }.distinct().size > 1)
    }
}
