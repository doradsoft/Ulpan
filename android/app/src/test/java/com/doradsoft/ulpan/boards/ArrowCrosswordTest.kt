package com.doradsoft.ulpan.boards

import org.junit.Assert.*
import org.junit.Test

class ArrowCrosswordTest {
    private val entries = listOf(
        ArrowEntry(35, false, "ארון", "רהיט לבגדים", "object_closet"),
        ArrowEntry(1, true, "לימון", "הדר חמוץ", "object_lemon"),
        ArrowEntry(17, false, "דובי", "בובת דוב", "object_teddy"),
        ArrowEntry(3, true, "תוף", "כלי הקשה", "object_drum"),
    )
    private fun editor() = ArrowCrosswordRound(ArrowGrid(6, entries))

    @Test
    fun repeatedCrossingTapsSwitchDirectionAndEveryClueSharesTheSameEditableCell() {
        val round = editor()
        assertEquals(listOf(34, 33, 32, 31), round.cells)
        assertFalse(round.enter("ארונ"))
        assertEquals('ן', round.letters[31])
        round.selectClue(0)
        round.selectCell(31)
        assertEquals(0, round.chosen)
        round.selectCell(31)
        assertEquals(1, round.chosen)
        assertEquals(listOf(7, 13, 19, 25, 31), round.cells)
        round.backspace()
        assertFalse(round.letters.containsKey(31))
        assertEquals(0, round.progressValue)
        round.selectClue(0)
        assertEquals(31, round.focus)
        round.enter("נ")
        round.selectClue(2)
        round.enter("דובי")
        round.selectClue(1)
        round.enter("ל")
        assertEquals(19, round.focus)
        assertEquals('י', round.letters[13])
        round.enter("מו")
        assertEquals(3, round.progressValue)
        round.selectClue(3)
        round.enter("ת")
        assertEquals(21, round.focus)
        assertTrue(round.enter("פ"))
        assertEquals(round.grid.expected, round.letters.toMap())
    }

    @Test
    fun onlyNewCellValuesAreSpokenInReadingOrderIncludingFinals() {
        val round = editor()
        val heard = mutableListOf<Char>()
        round.enter("אא") { heard += it }
        round.enter("א") { heard += it }
        assertEquals("אא", heard.joinToString(""))
        round.backspace()
        round.enter("ארונ") { heard += it }
        assertEquals("אארון", heard.joinToString(""))
        round.selectClue(1)
        round.enter("לימון") { heard += it }
        assertEquals("אארוןלימו", heard.joinToString(""))
    }

    @Test
    fun wrongLetterRemainsEditableAndTimedHintNeverWritesTheAnswer() {
        val round = editor()
        assertFalse(round.enter("A 123"))
        assertTrue(round.letters.isEmpty())
        round.enter("א")
        assertEquals(33, round.focus)
        round.backspace(false)
        assertEquals('א', round.letters[34])
        round.backspace()
        assertEquals(34, round.focus)
        assertTrue(round.letters.isEmpty())
        round.enter("אכ")
        assertEquals(33, round.focus)
        assertEquals('כ', round.letters[33])
        round.hint.toggle()
        assertEquals(33, round.guide)
        assertEquals('כ', round.letters[33])
        round.enter("ר")
        assertFalse(round.hint.visible)
        assertEquals(32, round.focus)
        round.enter("ון")
        round.hint.toggle()
        assertEquals(7, round.guide)
        assertFalse(round.solved)
    }

    @Test
    fun ordinaryConsonantsOnlyConvertWhenTheirOwnFinalIsExpected() {
        for ((normal, final) in "כמנפצ".zip("ךםןףץ")) {
            val round = ArrowCrosswordRound(ArrowGrid(6, listOf(entries.first().copy(word = "$normal$final"))))
            assertFalse(round.enter(final.toString()))
            assertEquals(34, round.focus)
            assertEquals(final, round.letters[34])
            assertTrue(round.enter("$normal$normal"))
            assertEquals(normal, round.letters[34])
            assertEquals(final, round.letters[33])
        }
    }

    @Test
    fun invalidCluesWrappedRowsAndContradictoryCrossingsAreRejected() {
        fun reject(vararg clues: ArrowEntry) {
            assertTrue(runCatching { ArrowGrid(6, clues.toList()) }.exceptionOrNull() is IllegalArgumentException)
        }
        reject(entries[0], entries[0])
        reject(entries[0].copy(at = 31))
        reject(entries[1].copy(at = 7))
        reject(entries[0], entries[1].copy(word = "לימוד"))
        reject(entries[0], entries[0].copy(at = 34))
    }
}
