package com.doradsoft.ulpan.writing

import android.icu.util.HebrewCalendar.ELUL
import android.icu.util.HebrewCalendar.HESHVAN
import android.icu.util.HebrewCalendar.TISHRI
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.studyTopics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordReadingsTest {
    @Test
    fun everyLessonWordHasOneContinuousPronunciationAndAlignedSyllables() {
        // Empty weekly readings exercise the calendar variants and the seven-species fallback.
        val days = Parasha.entries.map { HebrewDay(HESHVAN, 1, setOf(it)) } +
            (TISHRI..ELUL).flatMap { month -> (1..30).map { day -> HebrewDay(month, day) } }
        val words = days.flatMap(::studyTopics).flatMap { it.words }.toSet()
        assertTrue(words.containsAll(listOf("סליחות", "סליחה", "מאורות", "חנוכייה", "שעורה")))
        for (word in words) {
            val reading = wordReading(word)
            assertEquals(word, reading.text)
            assertEquals(word, word.indices.toList(), reading.syllables.flatten())
            assertEquals(word, reading.ipa.indices.toList(), reading.sounds.flatten())
            assertEquals(word, reading.syllables.size, reading.sounds.size)
            assertEquals(word, 1, reading.ipa.count { it == 'ˈ' })
            assertTrue(word, reading.ipa.none { it == ',' || it.isWhitespace() })
            for (range in reading.sounds) {
                assertEquals(word, 1, reading.ipa.substring(range).count { it in "aeiou" })
            }
        }
    }

    @Test
    fun unpointedWordsUseTheirLessonMeaning() {
        assertEquals("ʁˈeaʔ", wordReading("רע").ipa) // רֵעַ in קדושים
        assertEquals("mˈan", wordReading("מן").ipa) // מָן in בשלח
        assertEquals("ʔˈajil", wordReading("איל").ipa) // אַיִל in וירא
        assertEquals("ʔajalˈim", wordReading("איילים").ipa) // אַיָּלִים in ראה
        assertEquals("nˈoaχ", wordReading("נח").ipa)
    }

    @Test
    fun highlightsFollowTheSpokenSyllablesOfJerusalem() {
        val word = wordReading("ירושלים")
        assertEquals(listOf("י", "רו", "ש", "ל", "ים"), word.syllables.map { word.text.substring(it) })
        assertEquals(listOf("je", "ʁu", "ʃa", "lˈa", "jim"), word.sounds.map { word.ipa.substring(it) })
    }
}
