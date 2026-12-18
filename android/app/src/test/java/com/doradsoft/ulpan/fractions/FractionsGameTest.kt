package com.doradsoft.ulpan.fractions

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.matching.MatchState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FractionsGameTest {
    @Test
    fun everyDeckUsesDistinctValuesEvenAfterReducingFractions() {
        val levels = mapOf(Difficulty.LITTLE to 4, Difficulty.BIG to 6, Difficulty.TEEN to 10)
        for ((level, largestDenominator) in levels) {
            val deck = fractionsFor(level)
            assertEquals(largestDenominator, deck.maxOf { it.denominator })
            for (a in deck) {
                assertTrue(a.numerator in 1 until a.denominator)
                // One and only one cake can match the value, regardless of notation.
                assertEquals(a.key, 1, deck.count { b ->
                    a.numerator * b.denominator == b.numerator * a.denominator
                })
                assertTrue(a.reading.text.isNotBlank())
            }
        }
    }

    @Test
    fun eachLevelDealsTwoShuffledBoardsAndReplaysWithNewGroups() {
        for ((level, size) in mapOf(Difficulty.LITTLE to 2, Difficulty.BIG to 3, Difficulty.TEEN to 4)) {
            val game = FractionsGame(level)
            assertEquals(2, game.pages)
            var state = MatchState(seed = 24)
            repeat(10) {
                val groups = mutableListOf<Set<Fraction>>()
                repeat(game.pages) { page ->
                    val cakes = game.first(state)
                    val numbers = game.second(state)
                    groups += cakes.toSet()
                    assertEquals(page, state.page)
                    assertEquals(size, cakes.size)
                    assertEquals(cakes.toSet(), numbers.toSet())
                    for ((i, cake) in cakes.withIndex()) {
                        state = game.pickSecond(game.pickFirst(state, i), numbers.indexOf(cake))
                    }
                    assertTrue(game.solved(state))
                    state = game.advance(state)
                }
                assertEquals(size * 2, groups.flatten().toSet().size)
                assertFalse(game.solved(state))
                assertNotEquals(groups.first(), game.first(state).toSet())
                assertNotEquals(groups.last(), game.first(state).toSet())
            }
        }
    }
}
