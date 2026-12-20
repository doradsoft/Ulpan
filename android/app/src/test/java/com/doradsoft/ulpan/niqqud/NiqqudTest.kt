package com.doradsoft.ulpan.niqqud

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.matching.MatchState
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class NiqqudTest {
    @Test
    fun matchingCoversEveryMarkExactlyOnceAndFiveDifferentRequestsAreDrawn() {
        for ((index, level) in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN).withIndex()) {
            val game = NiqqudNames(level)
            assertEquals(3, game.pages)
            assertEquals(index + 2, game.boardSize)
            val seen = (0 until game.pages).flatMap { p ->
                val state = MatchState(6, p)
                assertEquals(game.first(state).toSet(), game.second(state).toSet())
                game.first(state)
            }
            assertEquals(niqqudMarks(level).toSet(), seen.toSet())
            assertEquals(seen.size, seen.map { it.label.text }.distinct().size)
            val requests = niqqudDrawingRounds(level, Random(12)).map { (it as NiqqudDrawing).mark }
            assertEquals(5, requests.distinct().size)
            assertTrue(requests.all { it in seen })
        }
    }

    @Test
    fun traceGuidesReturnAfterTheHintAndDisappearAfterSuccess() {
        for ((level, guide) in listOf(Difficulty.LITTLE to NiqqudGuide.TRACE,
            Difficulty.BIG to NiqqudGuide.FAINT, Difficulty.TEEN to NiqqudGuide.NONE)) {
            for (round in niqqudDrawingRounds(level, Random(12))) {
                val drawing = round as NiqqudDrawing
                assertEquals(guide, drawing.guide(solved = false))
                drawing.hint.toggle()
                assertEquals(NiqqudGuide.HINT, drawing.guide(solved = false))
                assertEquals(NiqqudGuide.NONE, drawing.guide(solved = true))
                drawing.hint.dismiss()
                assertEquals(guide, drawing.guide(solved = false))
                assertEquals(NiqqudGuide.NONE, drawing.guide(solved = true))
            }
        }
    }

    @Test
    fun allTwelveModelsScoreOnlyAsThemselvesInAnyStrokeOrderAndDirection() {
        for (expected in Mark.entries) {
            for (drawn in Mark.entries) {
                val ink = drawn.model.reversed().map { stroke ->
                    stroke.reversed().map { Point(it.x + 3, it.y + 2) }
                }
                assertEquals("$expected judging $drawn", expected == drawn, expected.accepts(ink))
            }
            assertFalse(expected.accepts(emptyList()))
        }
        assertTrue(Mark.QAMATS.accepts(listOf(listOf(
            Point(34f, 67f), Point(66f, 67f), Point(51f, 67f), Point(51f, 83f)))))
        assertFalse(Mark.QAMATS.accepts(listOf(listOf(Point(34f, 67f), Point(51f, 83f), Point(66f, 67f)))))
        assertFalse(Mark.PATAH.accepts(listOf(List(16) { Point(if (it % 2 == 0) 33f else 67f, 70f) })))
        assertFalse(Mark.QUBUTS.accepts(Mark.QUBUTS.model.map { it.map { p -> Point(100f - p.x, p.y) } }))
        assertFalse(Mark.HATAF_PATAH.accepts(Mark.HATAF_PATAH.model.map { it.map { p -> Point(100f - p.x, p.y) } }))
        assertFalse(Mark.HIRIQ.accepts(Mark.HIRIQ.model + Mark.HIRIQ.model))
    }

    @Test
    fun eachDropIsUniquelyGradableAndHeldLettersCannotBeOverwritten() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val deals = List(20) { niqqudBoards(level, Random(it)) }
            assertEquals(deals.first(), niqqudBoards(level, Random(0)))
            assertTrue(deals.distinct().size > 1)
            for (boards in deals) {
                assertEquals(5, boards.map { it.example }.distinct().size)
                for (board in boards) {
                    assertEquals(level == Difficulty.TEEN, ' ' in board.example.reading.text)
                    assertEquals(level.ordinal, board.holes.size)
                    assertEquals(level.ordinal + 1, board.cards.distinct().size)
                    assertTrue(board.cards.all { it in niqqudMarks(level) })
                    assertNull(board.check(emptySet(), -1, board.cards.first()))
                    for ((i, target) in board.holes) {
                        assertEquals(target, board.cards.single { board.check(emptySet(), i, it) == true })
                        assertEquals(board.example.letters[i].mark, target)
                        assertTrue(board.cards.any { board.check(emptySet(), i, it) == false })
                        assertNull(board.check(setOf(i), i, target))
                    }
                }
            }
        }
    }

    @Test
    fun restoreTheVersePointingIncludingDageshSinAndShin() {
        val first = words.single { it.verse == "א" }.letters
        assertEquals("בּ", first.first().incomplete)
        assertEquals(Mark.QAMATS, first.first().mark)
        assertEquals(Mark.SHURUK, words.single { it.verse == "ב" }.letters.last().mark)
        assertEquals("שׁ", words.single { it.reading.text == "דֶּשֶׁא" }.letters[1].incomplete)
        assertEquals("שׂ", words.single { it.reading.text == "עֵשֶׂב" }.letters[1].incomplete)
        assertEquals(Mark.HATAF_PATAH, phrases.single { it.verse == "ז" }.letters.first().mark)
    }
}
