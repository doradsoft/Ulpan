package com.doradsoft.ulpan.fractions

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BasketTest {
    private fun draw(level: Difficulty, seed: Int) =
        basketRounds(level, Random(seed)).map { it as BasketChallenge }

    @Test
    fun everyQuestionHasExactlyOneWholeFruitCountAndSpeaksItsTarget() {
        val sizes = mapOf(Difficulty.LITTLE to 3..8, Difficulty.BIG to 6..12, Difficulty.TEEN to 10..16)
        for ((level, range) in sizes) {
            repeat(32) { seed ->
                val rounds = draw(level, seed)
                assertEquals(5, rounds.size)
                assertEquals(5, rounds.map { it.total to it.part.key }.distinct().size)
                for (round in rounds) {
                    val part = round.part
                    assertTrue(round.total in range)
                    assertEquals(0, round.total % part.denominator)
                    val needed = round.total / part.denominator * part.numerator
                    assertTrue(needed in 1 until round.total)
                    assertEquals(listOf(needed), (0..round.total).filter(round::correct))
                    assertEquals("בחרו ${part.reading.text} מהרימונים", round.question.text)
                }
            }
        }
    }

    @Test
    fun aThirdOfSixIsTwoAndTheSameSeedRestoresTheDeck() {
        fun order(seed: Int) = draw(Difficulty.BIG, seed).map { it.total to it.part.key }
        assertEquals(order(73), order(73))
        assertTrue((0..20).map(::order).distinct().size > 5)
        val third = BasketChallenge(6, fractionsFor(Difficulty.LITTLE).first { it.key == "1-3" })
        assertTrue(third.correct(2))
    }

    @Test(expected = IllegalArgumentException::class)
    fun fractionalFruitIsNeverRequired() {
        BasketChallenge(5, fractionsFor(Difficulty.LITTLE).first { it.key == "1-3" })
    }
}
