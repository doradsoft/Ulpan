package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class MagicTriangleTest {
    private val alternate = listOf(4, 2, 6, 1, 5, 3)

    @Test
    fun everyTransformAllowsBothWitnessAndDifferentCommonTotal() {
        for (span in 2..3) for (scale in 1..3) for (shift in 0..5) {
            val triangle = MagicTriangle(span, scale, shift)
            val other = if (span == 2) alternate else listOf(7, 1, 6, 9, 2, 4, 8, 3, 5)
            val transformed = other.map { it * scale + shift }
            val initial = if (span == 2) 9 else 17
            val second = if (span == 2) 12 else 23
            assertEquals(List(3) { initial * scale + (span + 1) * shift }, triangle.totals(triangle.witness))
            assertEquals(List(3) { second * scale + (span + 1) * shift }, triangle.totals(transformed))
            assertTrue(triangle.solved(triangle.witness))
            assertTrue(triangle.solved(transformed))
            assertFalse(triangle.solved(List(triangle.count) { 1 }))
            val partial = transformed.dropLast(1) + 0
            assertFalse(triangle.solved(partial))
            assertEquals(transformed, triangle.completion(partial))
            assertEquals(TriangleHint(transformed.last(), partial.lastIndex, true), triangle.hint(partial, null))
        }
    }

    @Test
    fun fourDistinctSetsStartUnchangedAndShuffleTheTray() {
        assertEquals(setOf(Difficulty.BIG, Difficulty.TEEN), Game.MAGIC_TRIANGLE.levels)
        for (level in Game.MAGIC_TRIANGLE.levels) {
            val orders = mutableSetOf<List<Int>>()
            repeat(24) { seed ->
                val rounds = magicTriangleRounds(level, Random(seed)).map { it as MagicTriangleRound }
                assertEquals(4, rounds.map { it.triangle.numbers }.distinct().size)
                assertEquals((1..if (level == Difficulty.BIG) 6 else 9).toList(), rounds.first().triangle.numbers)
                orders.add(rounds.first().tray)
                for (round in rounds) assertEquals(round.triangle.numbers, round.tray.sorted())
            }
            assertTrue(orders.size > 12)
        }
    }

    @Test
    fun sharedCornersContributeTwiceAndSwapsOrReplacementsNeverDuplicateNumbers() {
        val model = MagicTriangle(2)
        val round = MagicTriangleRound(model, model.numbers)
        assertNull(round.check())
        round.move(1, 0)
        assertEquals(listOf(1, 0, 1), round.totals)
        round.move(2, 2)
        round.move(3, 4)
        assertEquals(listOf(3, 5, 4), round.totals)
        round.move(1, 2)
        assertEquals(listOf(2, 0, 1, 0, 3, 0), round.slots)
        round.move(4, 0)
        assertFalse(2 in round.slots)
        round.undo()
        assertEquals(2, round.slots[0])
        round.tapSlot(0)
        round.tapSlot(0)
        assertFalse(2 in round.slots)
        round.reset()
        assertFalse(round.canUndo)
        assertEquals(List(6) { 0 }, round.slots)
    }

    @Test
    fun hintWorksWithAnAlternateOpeningAndFallsBackWhenNoSolutionRemains() {
        val model = MagicTriangle(2)
        val round = MagicTriangleRound(model, model.numbers)
        round.move(4, 0)
        round.move(2, 1)
        round.tapTray(3)
        round.hint.toggle()
        val guide = requireNotNull(round.guide)
        assertTrue(guide.compatible)
        assertEquals(3, guide.number)
        round.tapSlot(guide.slot)
        assertNull(round.guide)
        assertNotNull(model.completion(round.slots))
        round.reset()
        val wrong = listOf(2, 4, 6, 1, 5, 3)
        wrong.forEachIndexed { index, value -> round.move(value, index) }
        assertEquals(false, round.check())
        assertTrue(round.rejected)
        round.hint.toggle()
        val fallback = requireNotNull(round.guide)
        assertFalse(fallback.compatible)
        assertEquals(model.witness[fallback.slot], fallback.number)
        round.tapSlot(0)
        round.tapSlot(1)
        assertFalse(round.rejected)
        assertEquals(alternate, round.slots)
        assertFalse(round.complete)
        assertEquals(true, round.check())
        round.reset()
        assertEquals(alternate, round.slots)
    }
}
