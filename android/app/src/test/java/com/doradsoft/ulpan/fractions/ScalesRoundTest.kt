package com.doradsoft.ulpan.fractions

import com.doradsoft.ulpan.Difficulty
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScalesRoundTest {
    private fun deal(level: Difficulty, seed: Int) = scalesRounds(level, Random(seed)).map { it as ScalesRound }

    @Test
    fun everyRoundIncludesBothDirectionsAndEquivalentFractionsInDifferentForms() {
        val limits = mapOf(Difficulty.LITTLE to 4, Difficulty.BIG to 6, Difficulty.TEEN to 10)
        for ((level, limit) in limits) repeat(60) { seed ->
            val rounds = deal(level, seed)
            assertEquals(5, rounds.size)
            assertEquals(5, rounds.map { setOf(it.left.key, it.right.key) }.distinct().size)
            if (level == Difficulty.LITTLE) {
                assertEquals(2, rounds.count { it.correct == ScalesChoice.LEFT })
                assertEquals(2, rounds.count { it.correct == ScalesChoice.RIGHT })
                assertEquals(1, rounds.count { it.correct == ScalesChoice.EQUAL })
            } else {
                assertTrue(rounds.count { it.correct == ScalesChoice.LEFT } in 1..3)
                assertTrue(rounds.count { it.correct == ScalesChoice.RIGHT } in 1..3)
                assertTrue(rounds.count { it.correct == ScalesChoice.EQUAL } in 1..2)
            }
            for (round in rounds) {
                val a = round.left
                val b = round.right
                assertNotEquals(a.key, b.key)
                assertTrue(maxOf(a.denominator, b.denominator) <= limit)
                assertEquals(listOf(a.reading, b.reading), round.readings)
                val left = a.numerator.toDouble() / a.denominator
                val right = b.numerator.toDouble() / b.denominator
                val expected = when {
                    left > right -> ScalesChoice.LEFT
                    right > left -> ScalesChoice.RIGHT
                    else -> ScalesChoice.EQUAL
                }
                assertEquals(expected, round.correct)
                if (level == Difficulty.TEEN) {
                    assertNotEquals(a.denominator, b.denominator)
                    assertTrue(abs(left - right) <= 1.0 / 6 + 1e-12)
                }
            }
        }
    }

    @Test
    fun replayChangesTheActualValuesRatherThanJustTheirOrder() {
        for (level in Difficulty.entries.drop(1)) {
            val hands = (1..50).map { seed ->
                deal(level, seed).map { setOf(it.left.key, it.right.key) }.toSet()
            }
            assertTrue(hands.distinct().size > 10)
            assertEquals(listOf(0, 6, 15, 45)[level.ordinal], hands.flatten().flatten().toSet().size)
        }
    }

    @Test
    fun restoringASeedReproducesTheOrderAndSideOfEveryWeight() {
        fun order(seed: Int) = deal(Difficulty.BIG, seed).map { it.left.key to it.right.key }
        assertEquals(order(42), order(42))
        assertTrue((1..10).map(::order).distinct().size > 1)
    }
}
