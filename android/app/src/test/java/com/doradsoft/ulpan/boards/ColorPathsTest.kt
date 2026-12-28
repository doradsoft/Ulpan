package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ColorPathsTest {
    private val snake = listOf(0, 1, 2, 3, 7, 6, 5, 4, 8, 9, 10, 11)
    private val other = listOf(0, 4, 8, 9, 5, 1, 2, 3, 7, 6, 10, 11)
    private val short = listOf(0, 1, 2, 3, 7, 11)
    private val grid = ColorGrid(4, listOf(snake, listOf(12, 13), listOf(14, 15)))

    @Test
    fun acceptsAlternateAndReversedPartitionsButRejectsHolesOverlapsAndTeleportation() {
        fun partition(first: List<Int>) = ColorLines(listOf(first, listOf(13, 12), listOf(14, 15)))
        assertTrue(grid.solved(partition(other.asReversed())))
        assertTrue(grid.solved(partition(snake)))
        assertFalse(grid.solved(partition(short)))
        assertEquals(setOf(4, 5, 6, 8, 9, 10), grid.gaps(partition(short)))
        assertFalse(grid.solved(partition(snake + listOf(15, 11))))
        assertFalse(grid.solved(partition(snake.toMutableList().apply { set(1, 4); set(7, 1) })))
        assertFalse(grid.solved(partition(snake.toMutableList().apply { addAll(2, listOf(0, 1)) })))
    }

    @Test
    fun interpolateStraightSegmentsOnlyAndNeverCrossAnotherLineOrEndpoint() {
        val round = ColorPathsRound(grid, Random(156))
        round.begin(0)
        round.visit(5)
        assertEquals(listOf(0), round.lines.routes[0])
        round.visit(3)
        assertEquals(listOf(0, 1, 2, 3), round.lines.routes[0])
        round.visit(4) // Across a row boundary, not a neighbor.
        assertEquals(3, round.lines.routes[0].last())
        round.visit(1)
        assertEquals(listOf(0, 1), round.lines.routes[0])
        round.visit(13) // 13 belongs to the next pair.
        assertEquals(listOf(0, 1, 5, 9), round.lines.routes[0])
        round.end()
        round.begin(12)
        round.visit(8)
        round.visit(10) // The other path already uses 9.
        assertEquals(listOf(12, 8), round.lines.routes[1])
        round.cancel()
        assertTrue(round.lines.routes[1].isEmpty())
        round.undo()
        assertEquals(grid.blank, round.lines)
        assertFalse(round.canUndo)
    }

    @Test
    fun finishingEveryPairWithGapsStillLetsTheChildEditRedrawAndSolve() {
        val round = ColorPathsRound(grid, Random(10))
        for (cell in short + listOf(12, 13, 14, 15)) assertFalse(round.tap(cell))
        assertEquals(3, round.count)
        assertEquals(6, round.gaps.size)
        round.hint.toggle()
        assertEquals(0, round.guide)
        round.tap(2)
        assertNull(round.guide)
        assertEquals(listOf(0, 1, 2), round.lines.routes[0])
        assertEquals(2, round.count)
        round.undo()
        assertEquals(3, round.count)
        round.begin(11)
        for (cell in other.asReversed().drop(1)) round.visit(cell)
        assertTrue(round.end())
        assertTrue(round.gaps.isEmpty())
        assertTrue(grid.solved(round.lines))
        round.reset()
        assertEquals(grid.blank, round.lines)
    }

    @Test
    fun hitTestingAlwaysRunsFromThePhysicalTopLeft() {
        val layout = PipeLayout(4, 320f)
        assertEquals(0, layout.index(Offset(0f, 0f)))
        assertEquals(3, layout.index(Offset(319f, 20f)))
        assertNull(layout.index(Offset(-.5f, 3f)))
        assertNull(layout.index(Offset(2f, 320f)))
        for (cell in grid.cells) assertEquals(cell, layout.index(layout.cell(cell).center))
    }
}
