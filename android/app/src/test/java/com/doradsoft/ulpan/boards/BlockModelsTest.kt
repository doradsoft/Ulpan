package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class BlockModelsTest {
    /** Flood the shape itself, then the empty space around it from outside the board. */
    private fun reachable(from: IntOffset, allowed: Set<IntOffset>): Set<IntOffset> {
        val reached = mutableSetOf(from)
        val queue = ArrayDeque(listOf(from))
        val steps = listOf(IntOffset(1, 0), IntOffset(0, 1), IntOffset(-1, 0), IntOffset(0, -1))
        while (queue.isNotEmpty()) {
            val cell = queue.removeFirst()
            for (step in steps) {
                val next = cell + step
                if (next in allowed && reached.add(next)) queue.addLast(next)
            }
        }
        return reached
    }

    @Test
    fun everyTemplateTilesASquareWithConnectedHoleFreePiecesAndRealRotations() {
        val rules = mapOf(Difficulty.LITTLE to (3 to 3), Difficulty.BIG to (4 to 5), Difficulty.TEEN to (5 to 7))
        assertEquals(rules.keys, Game.BLOCK_MODELS.levels)
        for ((level, sizes) in rules) for (template in blockTemplates(level)) {
            val (side, count) = sizes
            val board = blockModel(template, Random(150))
            assertEquals(side, board.side)
            assertEquals(count, board.blocks.size)
            assertEquals(count, board.colors.values.distinct().size)
            assertEquals((0 until count).toSet(), board.tray.toSet())
            assertEquals(side * side, board.colors.size)
            val space = (-1..side).flatMap { x -> (-1..side).map { y -> IntOffset(x, y) } }.toSet()
            for (block in board.blocks) {
                val target = block.target
                assertEquals(template, target, reachable(target.first(), target))
                assertEquals(template, space - target, reachable(IntOffset(-1, -1), space - target))
                assertTrue(generateSequence(block.initial) { it.quarterTurn() }.take(4).any { it == block.solution })
            }
            if (level == Difficulty.LITTLE) assertTrue(board.blocks.all { it.initial == it.solution })
            else assertTrue(template, board.blocks.any {
                it.initial.quarterTurn() == it.solution && it.initial.quarterTurn().quarterTurn() != it.initial
            })
        }
    }

    @Test
    fun distinctSeededDealsCanBeSolvedInAnyOrderByTouchingAnyCoveredSquare() {
        for (level in Game.BLOCK_MODELS.levels) {
            val palettes = mutableSetOf<List<BlockShade>>()
            val layouts = mutableSetOf<Set<Set<IntOffset>>>()
            for (seed in 0..10) {
                val boards = blockModelsRounds(level, Random(seed)).map { it as BlockModelsRound }
                assertEquals(4, boards.size)
                assertEquals(4, boards.map { board -> board.blocks.map { it.target }.toSet() }.distinct().size)
                assertEquals(boards.map { it.varietyKey }, blockModelsRounds(level, Random(seed)).map { it.varietyKey })
                for (board in boards) {
                    palettes += board.blocks.map { it.shade }
                    layouts.add(board.blocks.map { it.target }.toSet())
                    for ((step, id) in board.tray.shuffled(Random(seed)).withIndex()) {
                        val block = board.blocks[id]
                        board.select(id)
                        repeat(3) { if (board.shapes[id] != block.solution) board.turn() }
                        for (at in block.target) for (handle in board.shapes[id]) {
                            val cells = board.footprint(id, at, handle)
                            assertEquals(block.target, cells)
                            assertTrue(board.fits(id, cells))
                        }
                        val result = board.place(id, block.target.last())
                        if (step == board.tray.lastIndex) assertEquals(true, result) else assertNull(result)
                        assertNull(board.place(id, block.target.first()))
                        assertEquals(step + 1, board.progressValue)
                    }
                }
            }
            assertTrue(layouts.size > blockTemplates(level).size)
            assertTrue(palettes.size > 1)
        }
    }

    @Test
    fun sameShapeWrongColorAndRightColorWrongOrientationStayAvailable() {
        val stripes = blockModel("AAA/BBB/CCC", Random(3))
        assertFalse(stripes.fits(0, stripes.blocks[1].target))
        assertEquals(false, stripes.place(0, stripes.blocks[1].target.first()))
        assertEquals(0, stripes.chosen)
        assertTrue(stripes.placed.isEmpty())
        val board = blockModel("AABB/ACBB/DCCE/DDDE", Random(5))
        val id = board.blocks.indexOfFirst { it.initial != it.solution }
        val target = board.blocks[id].target
        board.onNumber(board.tray.indexOf(id))
        board.hint.toggle()
        assertEquals(id, board.guide)
        assertTrue(board.needsTurn)
        assertNull(board.place(id, IntOffset(-1, 0)))
        assertEquals(false, board.place(id, target.first()))
        assertEquals(id, board.chosen)
        assertEquals(0, board.progressValue)
        board.turn()
        assertFalse(board.needsTurn)
        assertNull(board.place(id, target.last()))
        assertNull(board.chosen)
        assertFalse(board.hint.visible)
        assertEquals(setOf(id), board.placed)
    }

    @Test
    fun hitTestingUsesPhysicalCellsAndAHandleInsideTheBlock() {
        val board = blockModel("AAABB/ACDBB/CCDEE/FDDGE/FFFGG", Random(9))
        for ((width, height) in listOf(310f to 415f, 920f to 340f)) {
            val layout = BlockLayout(width, height, 1f, board.side, board.blocks.size)
            assertTrue(layout.board.right < layout.sample.left && layout.sample.right < width)
            assertNull(layout.cellAt(layout.sample.center))
            assertNull(layout.cellAt(Offset.Zero))
            for (cell in board.colors.keys) assertEquals(cell, layout.cellAt(layout.cellRect(cell).center))
            for ((slot, id) in board.tray.withIndex()) {
                val pocket = layout.slots[slot]
                assertTrue(pocket.top > layout.board.bottom && pocket.left >= 0f && pocket.right <= width)
                val shape = board.shapes[id]
                assertTrue(BlockIcon(pocket, shape).handle(shape, pocket.center) in shape)
            }
        }
    }
}
