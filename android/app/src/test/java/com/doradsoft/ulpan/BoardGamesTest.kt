package com.doradsoft.ulpan

import com.doradsoft.ulpan.patterns.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class BoardGamesTest {
    @Test
    fun chessPuzzlesHaveLegalSolutionsAcrossAllLevels() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            repeat(8) { seed ->
                val rounds = chessRounds(level, Random(seed))
                assertEquals(5, rounds.size)
                for (round in rounds) {
                    val p = round.puzzle
                    val legal = p.legalMovesFrom(p.solutionFrom)
                    assertTrue("$level ${p.clue}", p.solutionTo in legal)
                    if (level > Difficulty.LITTLE) assertNull(round.tapSquare(p.solutionFrom))
                    assertEquals(true, round.tapSquare(p.solutionTo))
                }
            }
        }
    }

    @Test
    fun checkersPuzzlesCaptureAllOpponentPiecesInLegalChains() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val rounds = checkersRounds(level, Random(level.ordinal + 50))
            assertEquals(5, rounds.size)
            for (round in rounds) {
                var solved: Boolean? = null
                var steps = 0
                while (solved != true && steps < 10) {
                    steps++
                    val white = round.currentPieces().first { it.white }.at
                    val caps = checkerCapturesFrom(round.currentPieces(), white)
                    assertTrue("$level must have capture", caps.isNotEmpty())
                    round.tapSquare(white)
                    solved = round.tapSquare(caps.first().first)
                }
                assertEquals(true, solved)
                assertTrue(round.currentPieces().none { !it.white })
            }
        }
    }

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

    @Test
    fun sudokuSolutionsSatisfyRowColumnAndBoxUniqueness() {
        for ((level, expectedSize) in listOf(Difficulty.LITTLE to 4, Difficulty.BIG to 6, Difficulty.TEEN to 9)) {
            val rounds = sudokuRounds(level, Random(level.ordinal + 70))
            assertEquals(2, rounds.size)
            for (round in rounds) {
                val p = round.puzzle
                assertEquals(expectedSize, p.size)
                val full = (1..p.size).toSet()
                for (r in 0 until p.size) {
                    assertEquals(full, (0 until p.size).map { p.valueAt(it, r) }.toSet())
                }
                for (c in 0 until p.size) {
                    assertEquals(full, (0 until p.size).map { p.valueAt(c, it) }.toSet())
                }
                for (br in 0 until p.size step p.boxRows) {
                    for (bc in 0 until p.size step p.boxCols) {
                        val box = buildSet {
                            for (dr in 0 until p.boxRows) for (dc in 0 until p.boxCols) {
                                add(p.valueAt(bc + dc, br + dr))
                            }
                        }
                        assertEquals(full, box)
                    }
                }
                // Solve all blanks sequentially
                var solved: Boolean? = null
                while (solved != true) {
                    val idx = round.activeCell()
                    solved = round.pickDigit(p.solution[idx])
                }
                assertEquals(p.solution.toList(), round.currentValues())
            }
        }
    }
}
