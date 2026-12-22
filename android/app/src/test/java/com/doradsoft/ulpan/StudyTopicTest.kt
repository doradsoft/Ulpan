package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyTopicTest {
    private fun verify(topic: StudyTopic) {
        val source = topic.source
        assertEquals(source, 14, topic.words.distinct().size)
        assertEquals(source, 7, topic.words.count { it.length <= 4 })
        assertEquals(source, 7, topic.words.count { it.length >= 5 })
        for (word in topic.words) {
            assertTrue("$source / $word", word.matches(Regex("[א-ת]{2,}")))
        }
        assertEquals(source, 5, topic.items.size)
        assertEquals(source, 5, topic.items.map { it.symbol }.distinct().size)
        assertEquals(source, 5, topic.items.map { it.item }.distinct().size)
        for (obj in topic.items) {
            assertTrue("$source / ${obj.item}", obj.item.matches(Regex("[א-ת]+( [א-ת]+)*")))
            // Each picture must be one countable object, optionally requesting emoji presentation.
            assertTrue("$source / ${obj.symbol}", obj.symbol.matches(Regex("\\p{So}\uFE0F?")))
        }
    }

    @Test
    fun everyReadingHasItsOwnVocabularyAndIllustratedItem() {
        for (portion in Parasha.entries) {
            val topic = studyTopics(HebrewDay(HESHVAN, 1, setOf(portion))).single()
            assertEquals("פרשת ${portion.label}", topic.source)
            verify(topic)
        }
        val bereshit = studyTopics(HebrewDay.inYear(5785, TISHRI, 23)).single()
        assertTrue("אור" in bereshit.words)
        assertEquals("כוכבים", bereshit.item)
        assertEquals("⭐", bereshit.symbol)
    }

    @Test
    fun everySeasonHasWordsEvenWithoutAWeeklyReading() {
        val dates = listOf(
            HebrewDay(ELUL, 1), HebrewDay(TISHRI, 10), HebrewDay(TISHRI, 16),
            HebrewDay(TISHRI, 22), HebrewDay(KISLEV, 25), HebrewDay(TEVET, 10),
            HebrewDay(ADAR, 14), HebrewDay(NISAN, 15), HebrewDay(IYAR, 28),
            HebrewDay(SIVAN, 6), HebrewDay(AV, 9),
        )
        assertEquals(Occasion.entries.toSet(), dates.flatMap { day -> Occasion.entries.filter { day in it } }.toSet())
        for (day in dates) verify(studyTopics(day).single())
    }

    @Test
    fun holidayComesBeforeBothPortionsOfTheComingShabbat() {
        val topics = studyTopics(HebrewDay.inYear(5786, ADAR, 25))
        assertEquals(listOf("פורים", "פרשת ויקהל", "פרשת פקודי"), topics.map { it.source })
        assertEquals(listOf("מתנות", "טבעות", "אבני חן"), topics.map { it.item })
    }

    @Test
    fun theLastCandleCanOverlapTheWeekBeforeTheFast() {
        // https://www.hebcal.com/holidays/chanukah-2023
        fun dates(year: Int) = studyTopics(HebrewDay.inYear(year, TEVET, 3))
            .map { it.source }.filterNot { it.startsWith("פרשת ") }
        assertEquals(listOf("חנוכה", "עשרה בטבת"), dates(5784))
        assertEquals(listOf("עשרה בטבת"), dates(5785))
    }

    @Test
    fun festivalReadingsIncludeTheDaysLeadingUpToShabbat() {
        fun sources(year: Int, month: Int, day: Int) = studyTopics(HebrewDay.inYear(year, month, day)).map { it.source }
        assertEquals(listOf("פסח"), sources(5778, NISAN, 9))
        assertEquals(listOf("סוכות"), sources(5785, TISHRI, 11))
        assertEquals(listOf("שמחת תורה", "פרשת וזאת הברכה"), sources(5785, TISHRI, 22))
        assertEquals(listOf("ימים נוראים"), sources(5786, ELUL, 29))
    }

    @Test
    fun aMissingReadingOnAnOrdinaryDateStillProvidesAPlayableTopic() {
        val fallback = studyTopics(HebrewDay(HESHVAN, 1)).single()
        assertEquals("שבעת המינים", fallback.source)
        verify(fallback)
    }
}
