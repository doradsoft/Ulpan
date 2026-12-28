package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class WordSearchTest {
    private val vocabulary = listOf(
        SearchTerm(Reading("מ|לך", "mˈe|leχ"), "king"),
        SearchTerm(Reading("ל|בן", "la|vˈan"), "white"),
        SearchTerm(Reading("ים", "jˈam"), "sea"),
        SearchTerm(Reading("א|גס", "ʔa|ɡˈas"), "pear"),
        SearchTerm(Reading("פר|פר", "paʁ|pˈaʁ"), "butterfly"),
    )

    private fun crossing(): SearchSquare {
        val terms = vocabulary.take(3)
        val paths = listOf(listOf(4, 3, 2), listOf(3, 8, 13), listOf(18, 17))
        val letters = CharArray(25) { 'א' }
        for ((id, path) in paths.withIndex()) {
            for ((i, cell) in path.withIndex()) letters[cell] = terms[id].text[i]
        }
        for ((i, cell) in listOf(24, 23, 22).withIndex()) letters[cell] = terms[0].text[i]
        return SearchSquare(5, terms, letters.concatToString(), paths)
    }

    @Test
    fun matchingAnUnplannedCopyMarksTheSelectedCellsAndCannotScoreTwice() {
        val round = WordSearchRound("בדיקה", crossing())
        assertNull(round.choose(22, 24))
        assertEquals(listOf(24, 23, 22), round.found[0])
        assertNull(round.choose(2, 4))
        assertEquals(1, round.progressValue)
        assertEquals(listOf(24, 23, 22), round.found[0])
        assertEquals(false, round.choose(3, 13))
        assertEquals(1, round.progressValue)
        assertNull(round.choose(13, 3))
        assertEquals(true, round.choose(17, 18))
        assertEquals(3, round.progressValue)
    }

    @Test
    fun intersectingWordsKeepBothHighlightsAndTheFirstAndLastLetters() {
        val square = crossing()
        val round = WordSearchRound("בדיקה", square)
        assertNull(round.choose(4))
        assertEquals(4, round.anchor)
        assertNull(round.choose(2))
        assertNull(round.anchor)
        assertNull(round.choose(3))
        assertNull(round.choose(13))
        assertEquals(2, round.found.values.count { 3 in it })
        round.hint.toggle()
        assertEquals(2, round.guide)
        assertEquals(true, round.choose(17, 18))
        assertFalse(round.hint.visible)
        assertEquals('ך', square.letters[2])
        assertEquals('ן', square.letters[13])
        assertEquals('ם', square.letters[17])
    }

    @Test
    fun onlyStraightHebrewReadingDirectionsAndDownLeftForTeens() {
        val small = crossing()
        assertNull(small.run(4, 12))
        assertNull(small.run(0, 4))
        assertNull(small.run(5, 4))
        assertNull(small.run(4, 17))
        assertNull(small.run(13, 3))
        assertNull(small.match(listOf(4, 8, 2)))
        val teen = SearchTopic("בדיקה", vocabulary).generate(Difficulty.TEEN, Random(47))
        assertEquals(listOf(8, 16, 24, 32), teen.run(8, 32))
        assertNull(teen.run(0, 30))
        assertNull(teen.run(32, 8))
        assertNull(teen.run(8, 31))
        assertTrue(teen.placements.any { it[1] - it[0] == 8 })
    }

    @Test
    fun sameVocabularyStillChangesTheLetterGridAndPlacement() {
        val topic = SearchTopic("בדיקה", vocabulary)
        val samples = List(24) { topic.generate(Difficulty.TEEN, Random(it)) }
        assertTrue(samples.map { it.letters }.distinct().size > 20)
        assertTrue(samples.map { it.placements }.distinct().size > 20)
        for (grid in samples) {
            assertEquals(vocabulary.toSet(), grid.terms.toSet())
            for ((id, path) in grid.placements.withIndex()) assertEquals(id, grid.match(path))
        }
    }
}
