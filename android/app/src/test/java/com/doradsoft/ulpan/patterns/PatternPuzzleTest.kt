package com.doradsoft.ulpan.patterns

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class PatternPuzzleTest {
    private val lessons = listOf(Game.ODD_ONE, Game.MOTION_PATTERNS, Game.VISUAL_MATRIX,
        Game.SHAPE_ANALOGY, Game.PATTERN_PATCH, Game.PAPER_FOLDING)

    @Test fun differentLayoutsSingleCorrectAnswerAndReproducibleRestoration() {
        for (game in lessons) for (level in game.levels) {
            val stem = "src/main/assets/pattern_" + game.name.lowercase()
            val deck = File("$stem.txt").useLines { PatternDeck(it, level) }
            val drawings = mutableSetOf<Int>()
            val starts = mutableSetOf<List<Int>>()
            val positions = mutableSetOf<Int>()
            val count = if (level == Difficulty.LITTLE && game != Game.ODD_ONE) 3 else 4
            repeat(48) { seed ->
                val deal = deck.deal(Random(seed))
                assertEquals(deal, deck.deal(Random(seed)))
                assertEquals(5, deal.size)
                assertEquals(5, deal.distinctBy { it.layout }.size)
                starts += deal.first().layout
                for (p in deal) {
                    assertEquals(count, p.choices.size)
                    assertEquals(count, p.choices.distinct().size)
                    assertNull(p.matches(-1))
                    assertNull(p.matches(count))
                    positions += p.choices.indices.single { p.matches(it) == true }
                    assertTrue(p.source.isNotBlank() && p.clue.isNotBlank())
                    if (p.odd) assertEquals(Game.ODD_ONE, game)
                    else assertEquals(p.rows * p.columns, p.cells.size)
                    if (game == Game.PAPER_FOLDING) {
                        assertEquals(level.ordinal + 2, p.columns)
                        assertEquals(p.cells.lastIndex, p.hole)
                    }
                    if (game == Game.PATTERN_PATCH || game == Game.VISUAL_MATRIX) {
                        assertEquals(3, p.columns)
                        assertEquals(3, p.rows)
                    }
                    drawings.addAll(p.cells + p.choices)
                }
            }
            assertTrue(starts.size >= 8)
            assertEquals(count, positions.size)
            for (page in drawings.map { it / 64 }.distinct()) {
                assertTrue(File(stem + "_$page.webp").isFile)
            }
        }
    }

    @Test fun singleFamilyIsNotRepeatedBeforeTryingEachAvailableRule() {
        for (game in lessons) for (level in game.levels) {
            val path = "src/main/assets/pattern_" + game.name.lowercase() + ".txt"
            val lines = File(path).readLines()
            val families = lines.filter { it.startsWith('@') }
                .map { it.split('|') }.filter { level.ordinal.toString() in it[1] }.map { it[0] }.toSet()
            if (game == Game.ODD_ONE) assertTrue("$level should have >=5 families", families.size >= 5)
            val deck = PatternDeck(lines.asSequence(), level)
            repeat(24) { seed ->
                val first = deck.deal(Random(seed)).take(families.size)
                assertEquals(minOf(families.size, 5), first.distinctBy { it.family }.size)
            }
        }
    }
}
