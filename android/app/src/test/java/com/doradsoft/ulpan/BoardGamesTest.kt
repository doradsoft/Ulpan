package com.doradsoft.ulpan

import com.doradsoft.ulpan.patterns.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class BoardGamesTest {
    @Test
    fun pegSolitairePuzzlesAlwaysSolveToOnePegWithUndoAndReset() {
        assertEquals(33, PegBoard.allHoles.size)
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val rounds = pegSolitaireRounds(level, Random(level.ordinal + 60))
            assertEquals(3, rounds.size)
            for (round in rounds) {
                assertTrue(round.initialPegs.size >= 4)
                val first = round.solution.first()
                assertNull(round.tapHole(first.from))
                round.tapHole(first.to)
                assertEquals(round.initialPegs.size - 1, round.currentPegs().size)
                round.undo()
                assertEquals(round.initialPegs, round.currentPegs())
                var solved: Boolean? = null
                for (jump in round.solution) {
                    round.tapHole(jump.from)
                    solved = round.tapHole(jump.to)
                }
                assertEquals(true, solved)
                assertEquals(1, round.currentPegs().size)
                round.reset()
                assertEquals(round.initialPegs, round.currentPegs())
            }
        }
    }
}
