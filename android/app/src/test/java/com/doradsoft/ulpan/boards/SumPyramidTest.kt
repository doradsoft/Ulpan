package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SumPyramidTest {
    @Test
    fun everyDealReconstructsExactlyFromItsGivensWithoutUsingHiddenNumbers() {
        val levels = mapOf(Difficulty.LITTLE to (3 to 4), Difficulty.BIG to (4 to 9), Difficulty.TEEN to (5 to 15))
        assertEquals(levels.keys, Game.SUM_PYRAMID.levels)
        for ((level, settings) in levels) {
            val (rows, limit) = settings
            val layouts = mutableSetOf<Set<Int>>()
            repeat(100) { seed ->
                val deal = sumPyramidRounds(level, Random(seed)).map { it as SumPyramidRound }
                assertEquals(4, deal.map { it.values.takeLast(rows) }.distinct().size)
                for (round in deal) {
                    val shape = round.shape
                    assertEquals(rows, shape.rows)
                    assertEquals(rows, round.given.size)
                    assertTrue(round.values.takeLast(rows).all { it in 1..limit })
                    for ((top, left, right) in shape.triples) {
                        assertEquals(round.values[left] + round.values[right], round.values[top])
                    }
                    if (level == Difficulty.LITTLE) {
                        assertEquals((shape.base until shape.size).toSet(), round.given)
                    } else {
                        assertTrue((shape.base until shape.size).any { it !in round.given })
                        assertTrue((1 until shape.base).any { it !in round.given })
                    }
                    layouts.add(round.given)
                    val known = round.given.associateWith { round.values[it] }.toMutableMap()
                    var subtracted = false
                    repeat(shape.size - rows) {
                        val fact = checkNotNull(shape.next(known.keys))
                        assertFalse(fact.target in known)
                        val a = known.getValue(fact.first)
                        val b = known.getValue(fact.second)
                        known[fact.target] = fact.derive(a, b)
                        subtracted = subtracted || fact.subtract
                    }
                    assertNull(shape.next(known.keys))
                    assertEquals(round.values, round.values.indices.map(known::getValue))
                    assertEquals(level != Difficulty.LITTLE, subtracted)
                }
            }
            if (level != Difficulty.LITTLE) assertTrue(layouts.size > 8)
        }
    }

    @Test
    fun hintUsesTwoKnownBricksAndCanRedirectToAnAvailableSubtraction() {
        val round = SumPyramidRound(PyramidShape(4), listOf(20, 8, 12, 3, 5, 7, 1, 2, 3, 4), setOf(3, 7, 8, 9))
        round.select(0)
        round.hint.toggle()
        assertEquals(PyramidStep(6, 3, 7, true), round.guide)
        assertEquals(6, round.focus)
        round.edit('1')
        assertNull(round.guide)
        assertNull(round.check())
        assertTrue(6 in round.known)
        round.select(5)
        round.hint.toggle()
        assertEquals(PyramidStep(5, 8, 9, false), round.guide)
        round.hint.dismiss()
        assertEquals(5, round.focus)
    }

    @Test
    fun aMatchingPrefixDoesNotCommitAMultiDigitBrick() {
        val round = SumPyramidRound(PyramidShape(3), listOf(13, 6, 7, 3, 3, 4), setOf(3, 4, 5))
        round.select(0)
        assertNull(round.edit('1'))
        assertEquals(0, round.focus)
        assertFalse(0 in round.known)
        assertTrue(round.canCheck)
        assertNull(round.edit('3'))
        assertTrue(0 in round.known)
        assertEquals(1, round.focus)
    }

    @Test
    fun independentDraftsAllowCorrectionsAndCorrectNumbersLockOnEntry() {
        val round = SumPyramidRound(PyramidShape(3), listOf(7, 3, 4, 1, 2, 2), setOf(3, 4, 5))
        assertFalse(round.canCheck)
        assertNull(round.check())
        round.select(0)
        round.edit('7')
        round.select(1)
        "01234".forEach { round.edit(it) }
        assertEquals("123", round.text(1))
        round.edit('⌫')
        assertEquals("12", round.text(1))
        round.edit('×')
        assertFalse(round.canCheck)
        round.edit('8')
        assertEquals(false, round.check())
        assertTrue(1 in round.errors)
        round.edit('3')
        assertEquals("3", round.text(1))
        assertTrue(round.errors.isEmpty())
        assertTrue(1 in round.known)
        assertNull(round.check())
        round.select(1)
        assertEquals(2, round.focus)
        assertEquals(true, round.edit('4'))
        assertEquals("3", round.text(1))
        assertNull(round.check())
        assertEquals("7", round.text(0))
        assertNull(round.check())
        assertNull(round.focus)
        assertNull(round.check())
    }
}
