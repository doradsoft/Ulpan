package com.doradsoft.ulpan.sequences

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SeriesPuzzleTest {
    @Test fun fiveDifferentBoardsPerDealWithOneValidChoiceAndConsistentSpeech() {
        for (game in listOf(Game.SYMBOL_SERIES, Game.ARITHMETIC_SERIES)) for (level in game.levels) {
            val openings = mutableSetOf<List<Int>>()
            val placements = mutableSetOf<Int>()
            repeat(60) { seed ->
                val boards = seriesDeal(game, level, Random(seed))
                assertEquals(boards, seriesDeal(game, level, Random(seed)))
                assertEquals(5, boards.size)
                assertEquals(5, boards.distinctBy { it.terms }.size)
                openings.add(boards.first().terms)
                for (p in boards) {
                    assertEquals(minOf(4, 2 + level.ordinal), p.choices.distinct().size)
                    assertEquals(p.choices.size, p.choices.distinct().size)
                    assertNull(p.matches(-1))
                    assertNull(p.matches(p.choices.size))
                    val answerIndex = p.choices.indices.single { p.matches(it) == true }
                    placements.add(answerIndex)
                    assertEquals(p.terms[p.hole], p.choices[answerIndex])
                    (p.choices + p.terms).forEach { n ->
                        val name = p.reading(n)
                        assertTrue(name.text.isNotEmpty() && name.ipa.contains('ˈ'))
                        assertEquals(name.syllables.size, name.sounds.size)
                        assertEquals(n < 0, name.text.startsWith("מינוס "))
                    }
                }
            }
            if (game == Game.ARITHMETIC_SERIES && level == Difficulty.LITTLE) {
                // Six starting points for +1, two for +2.
                assertEquals(8, openings.size)
            } else assertTrue(openings.size > 12)
            assertEquals(minOf(4, 2 + level.ordinal), placements.size)
        }
    }

    @Test fun symbolSequencesShowTwoFullCyclesAndHaveNoShorterRepeatingPattern() {
        for (level in Game.SYMBOL_SERIES.levels) {
            val endings = mutableSetOf<Int>()
            repeat(80) { seed ->
                for (p in seriesDeal(Game.SYMBOL_SERIES, level, Random(seed))) {
                    val shown = p.terms.dropLast(1)
                    assertEquals(level.ordinal + 2, p.period)
                    assertTrue(shown.size >= 2 * p.period)
                    val shortest = (1..p.period).first { n -> shown.indices.all { shown[it] == shown[it % n] } }
                    assertEquals(p.period, shortest)
                    endings += shown.size % p.period
                    assertEquals(shown[shown.size % p.period], p.answer)
                    val clues = p.terms.indices.filter(p::clueAt)
                    assertEquals(listOf(shown.size - 2 * p.period, shown.size - p.period), clues)
                    assertTrue(clues.all { p.terms[it] == p.answer })
                }
            }
            assertEquals((0 until level.ordinal + 2).toSet(), endings)
        }
    }

    @Test fun numberSeriesUseASingleNonzeroStepAndCorrectRangeForEachLevel() {
        for (level in Game.ARITHMETIC_SERIES.levels) {
            var sawInteriorHole = false
            var sawSixTerms = false
            repeat(100) { seed ->
                val boards = seriesDeal(Game.ARITHMETIC_SERIES, level, Random(seed))
                if (level == Difficulty.LITTLE) {
                    assertEquals(setOf(1, 2), boards.map { it.difference }.toSet())
                    assertEquals(5, boards.map { it.answer }.distinct().size)
                } else {
                    assertEquals(5, boards.map { abs(it.difference) }.distinct().size)
                    assertTrue(boards.count { it.difference < 0 } in 2..3)
                }
                for (p in boards) {
                    assertTrue(p.terms.size in if (level == Difficulty.LITTLE) 5..5 else 5..6)
                    if (p.terms.size == 6) sawSixTerms = true
                    if (p.hole < p.terms.lastIndex) sawInteriorHole = true
                    val step = p.terms.zipWithNext { x, y -> y - x }.distinct().single()
                    assertNotEquals(0, step)
                    val shown = p.terms.filterIndexed { i, _ -> i != p.hole }
                    assertTrue(p.choices.none { it in shown })
                    when (level) {
                        Difficulty.LITTLE -> assertTrue(step in 1..2 && (p.terms + p.choices).all { it in 1..10 })
                        Difficulty.BIG -> assertTrue(abs(step) in 2..10 && p.terms.all { it in 1..99 })
                        Difficulty.TEEN -> assertTrue(abs(step) in 4..18 && p.terms.all { it in -99..99 } && p.terms.min() < 0)
                        Difficulty.BABY -> fail("Arithmetic series start at LITTLE")
                    }
                }
            }
            if (level >= Difficulty.BIG) {
                assertTrue(sawInteriorHole)
                assertTrue(sawSixTerms)
            }
        }
    }
}
