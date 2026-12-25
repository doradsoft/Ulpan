package com.doradsoft.ulpan

import com.doradsoft.ulpan.squares.Magic
import com.doradsoft.ulpan.squares.SquareRound
import com.doradsoft.ulpan.squares.findable
import com.doradsoft.ulpan.squares.squareRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SquaresTest {
    private fun fill(round: SquareRound, cell: Int): Boolean? {
        val number = round.magic.solution[cell]
        if (round.magic.tray.isNotEmpty()) return round.place(round.magic.tray.indexOf(number), cell)
        round.choose(cell)
        var last: Boolean? = null
        for (digit in "$number") last = round.type(digit - '0')
        return last
    }

    @Test fun theHintFillsEverySquare() {
        for (level in Game.MAGIC_SQUARES.levels) for (seed in 0..100) for (round in squareRounds(level, Random(seed)).filterIsInstance<SquareRound>()) {
            val magic = round.magic
            assertTrue("$level $seed", magic.lines.all { line -> line.sumOf { magic.solution[it] } == magic.sum })
            assertEquals(magic.solution.size, magic.solution.toSet().size)
            assertTrue(findable(magic.size, magic.blanks, magic.told))
            if (magic.tray.isEmpty()) assertTrue(magic.solution.all { it in 1..99 }) else assertEquals(magic.tray.size, magic.tray.toSet().size)
            var last: Boolean? = null
            repeat(magic.blanks.size) { last = fill(round, round.next()!!) }
            assertEquals("$level $seed ${magic.solution}", true, last)
        }
    }

    @Test fun aFullSquareThatIsWrongCanBeMended() {
        val round = SquareRound(Magic(3, listOf(2, 7, 6, 9, 5, 1, 4, 3, 8), listOf(0, 1), listOf(7, 2), told = true))
        assertNull(round.place(0, 0))
        assertEquals(false, round.place(1, 1))
        assertEquals(1, round.progressValue)
        assertEquals(0, round.next())
        // The stone that was there goes back to the tray.
        assertNull(round.place(1, 0))
        assertEquals(mapOf(0 to 1), round.put)
        assertEquals(true, round.place(0, 1))
    }

    @Test fun typedNumbersEndByThemselves() {
        val round = SquareRound(Magic(3, listOf(2, 7, 6, 9, 5, 1, 4, 3, 8).map { it + 9 }, listOf(0), emptyList()))
        assertNull(round.type(1))
        assertNull(round.type(2))
        assertNull(round.type(null))
        assertEquals(true, round.type(1))
    }
}
