package com.doradsoft.ulpan.science

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class CircuitTest {
    @Test fun eachDealVariesPositionsAndHasTheRequestedParts() {
        for (level in Game.CIRCUIT.levels) {
            val decks = (0..20).map { seed -> Circuit.deal(level, Random(seed)) }
            assertTrue(decks.distinct().size > 5)
            for (deal in decks) {
                assertEquals(4, deal.distinct().size)
                assertEquals(2, deal.count { it.positiveLeft })
                assertEquals(2, deal.count { it.vertical })
                for ((i, board) in deal.withIndex()) {
                    assertEquals(1, board.parts.count { it == CircuitPart.CELL })
                    assertEquals(if (level == Difficulty.TEEN) 2 else 1, board.parts.count { it == CircuitPart.BULB })
                    assertEquals(level != Difficulty.LITTLE, board.hasSwitch)
                    assertEquals(level == Difficulty.LITTLE && i < 2, board.start.leads.isNotEmpty())
                    assertEquals(4, board.wireColors.distinct().size)
                    assertFalse(board.lit(board.start))
                    assertEquals(board.terminals.count(), board.terminals.map(board::name).distinct().size)
                }
            }
        }
    }

    @Test fun switchesBreakThePathAndIncompleteLoopsNeverReplaceExistingWires() {
        val board = Circuit.deal(Difficulty.BIG, Random(7))[0]
        val one = board.connect(board.start, 0, 2)!!
        assertNull(board.connect(one, 1, 3))
        assertNull(board.connect(one, 1, 0))
        assertNull(board.connect(one, 0, 4))
        assertEquals(board.start, one.unplug(2))
        val two = board.connect(one, 5, 1)!!
        val loop = board.connect(two, 3, 4)!!
        assertFalse(board.lit(loop))
        assertTrue(board.lit(loop.copy(closed = true)))
        assertEquals(two, loop.unplug(3))
        assertNull(board.suggest(loop, null))
    }

    @Test fun everyValidSeriesOrderCanBeFinishedWithTheHintFromAnyFreePin() {
        for (level in Game.CIRCUIT.levels) {
            val board = Circuit.deal(level, Random(2)).last()
            fun visit(state: Wiring): Int {
                val free = board.terminals.filter { state.at(it) == null }
                if (free.isEmpty()) {
                    assertTrue(board.lit(state.copy(closed = true)))
                    return 1
                }
                assertFalse(board.lit(state.copy(closed = true)))
                for (pin in free) {
                    val tip = board.suggest(state, pin)!!
                    assertEquals(pin, tip.a)
                    assertNotNull(board.connect(state, tip.a, tip.b))
                }
                return free.mapNotNull { board.connect(state, free.first(), it) }.sumOf { visit(it) }
            }
            // Number of undirected cycles through labelled parts with two distinguishable pins each.
            assertEquals(listOf(0, 2, 8, 48)[level.ordinal], visit(Wiring()))
        }
    }
}
