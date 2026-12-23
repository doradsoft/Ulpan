package com.doradsoft.ulpan

import com.doradsoft.ulpan.patterns.MazeDir
import com.doradsoft.ulpan.patterns.MazeGrid
import com.doradsoft.ulpan.patterns.gyroMazeRounds
import com.doradsoft.ulpan.patterns.mazeRounds
import com.doradsoft.ulpan.writing.CursiveMatchGame
import com.doradsoft.ulpan.writing.cursiveLetters
import com.doradsoft.ulpan.writing.cursivePool
import com.doradsoft.ulpan.writing.traceLetters
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CursiveAndMazeTest {
    @Test
    fun cursiveLettersCoverAllTwentySevenFormsAndBuildUniqueMatchBoards() {
        assertEquals(27, cursiveLetters.size)
        assertEquals(traceLetters.map { it.letter }.toSet(), cursiveLetters.map { it.letter }.toSet())
        for (letter in cursiveLetters) {
            assertTrue(letter.strokes.isNotEmpty())
            assertTrue(letter.strokes.all { it.size >= 2 })
            assertTrue(letter.reading.text.isNotBlank())
        }
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val pool = cursivePool(level)
            assertEquals(pool.size, pool.map { it.letter }.toSet().size)
            val game = CursiveMatchGame(level)
            assertEquals(if (level == Difficulty.LITTLE) 3 else 4, game.boardSize)
            assertTrue(pool.size >= game.boardSize * 3)
        }
        assertTrue(cursivePool(Difficulty.TEEN).any { it.letter == 'ם' })
        assertTrue(cursivePool(Difficulty.LITTLE).none { it.letter == 'ם' })
    }

    @Test
    fun generatedMazesAreAlwaysSolvableAndRespectWalls() {
        for (level in Difficulty.entries) {
            val rounds = mazeRounds(level, Random(level.ordinal + 30))
            assertEquals(3, rounds.size)
            for (round in rounds) {
                val grid = round.grid
                val path = grid.shortestPath(grid.start)
                assertEquals(grid.start, path.first())
                assertEquals(grid.goal, path.last())
                assertTrue(path.size >= grid.cols)
                // Follow shortest path step by step; must reach goal on final move.
                var solved: Boolean? = null
                for (i in 0 until path.lastIndex) {
                    val cur = path[i]
                    val next = path[i + 1]
                    val dir = MazeDir.entries.single { cur.col + it.dc == next.col && cur.row + it.dr == next.row }
                    assertTrue(grid.isOpen(cur.col, cur.row, dir))
                    solved = round.move(dir)
                    assertEquals(next, round.currentCell())
                }
                assertEquals(true, solved)
            }
        }
    }

    @Test
    fun gyroMazeClampsBallAgainstClosedWallsAndSolvesAlongOpenPath() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val round = gyroMazeRounds(level, Random(level.ordinal + 40)).first()
            val grid = round.grid
            // Find a closed wall at start and push strongly toward it — ball must stay inside start cell.
            val closedDir = MazeDir.entries.first { !grid.isOpen(grid.start.col, grid.start.row, it) }
            repeat(20) {
                round.tick(0.032f, closedDir.dc * 12f, closedDir.dr * 12f)
            }
            assertEquals(grid.start, round.ballCell())
            // Nudging along the shortest path reaches the goal cleanly.
            val path = grid.shortestPath(grid.start)
            var solved: Boolean? = null
            for (i in 0 until path.lastIndex) {
                val cur = path[i]
                val next = path[i + 1]
                val dir = MazeDir.entries.single { cur.col + it.dc == next.col && cur.row + it.dr == next.row }
                solved = round.nudge(dir)
            }
            assertEquals(true, solved)
        }
        // Straight-line corridor path stops at walls.
        val g = MazeGrid.generate(5, 5, Random(99))
        assertNull(g.straightLinePath(g.start, g.start))
    }
}
