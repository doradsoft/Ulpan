package com.doradsoft.ulpan.writing

import android.icu.util.HebrewCalendar.*
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.studyTopics
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class TypingTest {
    @Test
    fun fiveDistinctWordsFromEveryPortionAndFestivalFitTheChosenAge() {
        val dates = Parasha.entries.map { HebrewDay(HESHVAN, 1, setOf(it)) } + listOf(
            HebrewDay(ELUL, 1), HebrewDay(TISHRI, 10), HebrewDay(TISHRI, 16),
            HebrewDay(TISHRI, 22), HebrewDay(KISLEV, 25), HebrewDay(TEVET, 10),
            HebrewDay(ADAR, 14), HebrewDay(NISAN, 15), HebrewDay(IYAR, 28),
            HebrewDay(SIVAN, 6), HebrewDay(AV, 9),
        )
        for (day in dates) {
            val topic = studyTopics(day).single()
            for (word in topic.words) {
                val spoken = wordReading(word)
                assertEquals(word, spoken.text)
                assertEquals(word.indices.toList(), spoken.syllables.flatMap { it.toList() })
            }
            for (level in Game.TYPING.levels) {
                val rounds = typingRounds(level, Random(17), day)
                val words = rounds.map { it.word }.toSet()
                assertEquals(topic.source, 5, rounds.size)
                assertEquals(topic.source, 5, words.size)
                assertTrue(rounds.all { it.source == topic.source && it.acceptsText })
                val eligible = topic.words.filter {
                    when (level) {
                        Difficulty.LITTLE -> it.length <= 4
                        Difficulty.TEEN -> it.length >= 5
                        else -> true
                    }
                }
                assertTrue("${topic.source} / $level", eligible.containsAll(words))
            }
        }
        assertThrows(IllegalStateException::class.java) {
            typingRounds(Difficulty.BABY, Random(17), dates.first())
        }
    }

    @Test
    fun seedRestoresTheDealButReplayCanChangeTheWordsAndOrder() {
        val day = HebrewDay.inYear(5785, TISHRI, 23)
        fun words(seed: Int) = typingRounds(Difficulty.BIG, Random(seed), day).map { it.word }
        assertEquals(words(8), words(8))
        val deals = (0..20).map(::words)
        assertTrue(deals.distinct().size > 1)
        assertEquals(setOf("ים", "יום", "אור", "עץ", "אדם", "שמיים", "כוכבים", "מאורות", "תנינים", "בראשית"),
            deals.flatten().toSet())
    }

    @Test
    fun purimAndBothReadingsGetATurnEvenWhenTheyShareWords() {
        val day = HebrewDay.inYear(5786, ADAR, 25)
        val topics = studyTopics(day).associate { it.source to it.words }
        for (level in Game.TYPING.levels) {
            repeat(32) { seed ->
                val rounds = typingRounds(level, Random(seed), day)
                assertEquals(5, rounds.map { it.word }.distinct().size)
                assertEquals("פורים", rounds.first().source)
                assertEquals("$level / $seed", setOf("פורים", "פרשת ויקהל", "פרשת פקודי"),
                    rounds.map { it.source }.toSet())
                for (round in rounds) assertTrue(round.word in topics.getValue(round.source))
            }
        }
    }

    @Test
    fun copyingIgnoresPointingCantillationAndOuterWhitespaceButPreservesSpelling() {
        assertEquals("שלום", unpointed("  שָׁל֖וֹם "))
        assertEquals("מים", unpointed("\u200f מַיִם \u200e"))
        assertEquals("", unpointed(" \u200f\u05b0\u05c7 "))
        for (different in listOf("שלומ", "של ם", "של־ום", "שלום!", "שלום1", "שלם")) {
            assertNotEquals("שלום", unpointed(different))
        }
    }

    @Test
    fun correctPrefixSurvivesDeletionAndReplacementsAndErrorsNeedManualDeletion() {
        val start = TypingProgress("שמיים", "שמי")
        assertEquals(3, start.locked)
        assertFalse(start.wrong)
        for (edit in listOf("שמ", "", "שמיים".drop(1), "שלום")) {
            assertEquals("שמי", start.edit(edit))
        }
        val mistake = TypingProgress("שמיים", start.edit("שמיאים"))
        assertEquals(3, mistake.locked)
        assertEquals("שמיא", mistake.typed)
        assertTrue(mistake.wrong)
        for (edit in listOf("שמיאי", "שמיים", "שמיX")) assertEquals("שמיא", mistake.edit(edit))
        for (edit in listOf("שמי", "שמ", "")) assertEquals("שמי", mistake.edit(edit))
        val fixed = TypingProgress("שמיים", mistake.edit("שמי"))
        assertEquals("שמיים", fixed.edit("שמיים"))
        assertEquals("שמיים", TypingProgress("שמיים", "שמיים").edit("שמיי"))
    }

    @Test
    fun keyboardEditsCompareUnpointedHebrewAndNeverSplitAPastedCharacter() {
        val blank = TypingProgress("שלום", "")
        assertEquals("🙂", blank.edit("🙂ב"))
        assertEquals("", TypingProgress("שלום", "🙂").edit(""))
        val first = TypingProgress("שלום", blank.edit("שָׁ"))
        assertEquals(1, first.locked)
        assertEquals("שָׁ", first.edit(""))
        assertEquals("ש🙂", first.edit("שָׁ🙂ו"))
        val suggestion = TypingProgress("שלום", first.edit("של "))
        assertEquals("של", suggestion.edit("של "))
        assertEquals("שלו", suggestion.edit("שלו"))
        assertEquals(" שָׁל֖וֹם ", first.edit(" שָׁל֖וֹם "))
        assertEquals("שלומ", first.edit("שלומ"))
        assertEquals("שָׁ", first.edit("ש".repeat(49)))
    }

    @Test
    fun spellingHighlightsOneLetterAtATimeIncludingItsEntireFinalName() {
        for (word in listOf("דרך", "מים", "ענן", "כסף", "ארץ")) {
            val round = TypingRound(word, "תרגול")
            assertEquals("הקלידו את המילה", round.question.text)
            val spelling = round.spelling
            assertEquals(listOf(round.wholeWord, spelling), round.autoReadings)
            assertTrue(round.readings.containsAll(round.autoReadings))
            assertEquals(word, round.wholeWord.text)
            assertNotEquals(round.wholeWord.ipa, spelling.ipa)
            assertEquals(word, spelling.text)
            assertEquals(word.indices.map { it..it }, spelling.syllables)
            val sounds = spelling.sounds.map { spelling.ipa.substring(it).trimEnd(',') }
            assertEquals(word.map { letterName(it).ipa.replace(' ', ',') }, sounds)
            assertTrue(sounds.last().endsWith("sofˈit"))
        }
    }

    @Test
    fun repeatedLettersShareSpeechButHaveTheirOwnPositions() {
        val round = TypingRound("שמיים", "פרשת בראשית")
        assertEquals(listOf("שין", "מם", "יוד", "יוד", "מם סופית"), round.letters.map { it.text })
        assertSame(round.letters[2], round.letters[3])
        assertEquals(1, round.readings.count { it === round.letters[2] })
        assertEquals(4..4, round.spelling.syllables.last())
    }
}
