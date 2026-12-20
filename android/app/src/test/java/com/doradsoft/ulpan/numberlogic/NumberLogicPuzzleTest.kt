package com.doradsoft.ulpan.numberlogic

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class NumberLogicPuzzleTest {
    @Test fun youngerPlayersOnlyGetDirectComparisons() {
        for (game in listOf(Game.NUMBER_FIGURES, Game.HIDDEN_DIGIT, Game.PICTURE_EQUATIONS)) {
            assertFalse(Difficulty.LITTLE in game.levels)
            assertThrows(IllegalArgumentException::class.java) {
                numberLogicDeal(game, Difficulty.LITTLE, Random(0))
            }
        }
        assertTrue(Difficulty.LITTLE in Game.INEQUALITIES.levels)
    }

    @Test fun fiveRandomBoardsPerDealWithOneValidChoiceAndConsistentSpeech() {
        for (game in listOf(Game.NUMBER_FIGURES, Game.PICTURE_EQUATIONS, Game.HIDDEN_DIGIT, Game.INEQUALITIES)) {
            for (level in game.levels) {
                val deals = (1..40).map { seed ->
                    val deal = numberLogicDeal(game, level, Random(seed))
                    assertEquals(deal, numberLogicDeal(game, level, Random(seed)))
                    assertEquals(5, deal.size)
                    for (p in deal) {
                        assertEquals(p.choices.size, p.choices.distinct().size)
                        assertEquals(1, p.choices.indices.count { p.matches(it) == true })
                        assertNull(p.matches(-1))
                        assertNull(p.matches(p.choices.size))
                        assertEquals(p.prompt.reading.syllables.size, p.prompt.reading.sounds.size)
                        assertTrue(p.clue.isNotBlank())
                        if (p.diagram != null) assertDiagram(p.diagram, p.answer, level)
                        else assertPuzzle(p)
                    }
                    if (game == Game.NUMBER_FIGURES) {
                        assertEquals(NumberFigure.entries.toSet(), deal.map { it.diagram!!.figure }.toSet())
                    }
                    if (game == Game.HIDDEN_DIGIT) assertEquals(5, deal.map { it.answer }.distinct().size)
                    if (game == Game.PICTURE_EQUATIONS) assertEquals(2, deal.count { !it.lines.last().endsWith("?") })
                    if (game == Game.INEQUALITIES && level == Difficulty.LITTLE) {
                        assertEquals(listOf("<", "<", "=", ">", ">"), deal.map { it.answer }.sorted())
                        assertEquals(5, deal.map { it.quantities!!.toList().sorted() }.distinct().size)
                        for (p in deal) {
                            val (left, right) = requireNotNull(p.quantities)
                            assertEquals(NumberPrompt.SIGN, p.prompt)
                            assertEquals(setOf("<", "=", ">"), p.choices.toSet())
                            assertTrue(left in 1..9 && right in 1..9)
                            assertEquals("$left ? $right", p.lines.single())
                        }
                    } else assertTrue(deal.all { it.quantities == null })
                    deal.map { it.lines to it.diagram }
                }
                assertTrue(deals.distinct().size > 30)
            }
        }
    }

    private fun assertDiagram(d: NumberDiagram, answer: String, level: Difficulty) {
        assertEquals(d.rows[d.missingRow][d.missing].toString(), answer)
        val rows = d.rows
        when (d.figure) {
            NumberFigure.STEPS, NumberFigure.MACHINE -> {
                val delta = rows[1][0] - rows[0][0]
                val k = (rows[1][1] - rows[0][1]) / delta
                val offset = rows[0][1] - k * rows[0][0]
                assertTrue(k > 0)
                rows.forEach { assertEquals(it[1], k * it[0] + offset) }
            }
            NumberFigure.HOUSES -> rows.forEach { assertEquals(it.last(), it.dropLast(1).sum()) }
            NumberFigure.PAIRS, NumberFigure.TRIANGLES -> {
                val offsets = rows.map { (a, b, result) -> a * b - result }
                assertEquals(1, offsets.distinct().size)
                assertTrue(offsets.first() in 0..4)
                if (d.figure == NumberFigure.PAIRS || level != Difficulty.TEEN) assertEquals(0, offsets.first())
            }
        }
    }

    private fun assertPuzzle(p: NumberLogicPuzzle) {
        val candidates = when (p.prompt) {
            NumberPrompt.DIGIT -> (0..9).map(Int::toString)
            NumberPrompt.INTEGER -> (-5..20).map(Int::toString)
            else -> p.choices
        }
        val values = if (p.lines.size == 1) emptyList() else Regex("""(\S+) = (\d+)""").findAll(p.clue)
            .map { it.groupValues[1] to it.groupValues[2] }.toList()
        if (p.lines.size > 1) assertEquals(p.lines.size - 1, values.size)
        val valid = candidates.filter { candidate ->
            p.lines.all { line ->
                val expression = values.fold(line.replace(p.blank, candidate)) { text, (icon, number) ->
                    text.replace(icon, number)
                }
                if (expression.split(' ').any { it.length > 1 && it.startsWith("0") }) return@all false
                val sides = expression.split('=', '<', '>').map(::evaluate)
                when {
                    expression.contains('=') -> sides[0] == sides[1]
                    expression.contains('>') -> sides[0] > sides[1]
                    else -> sides.zipWithNext().all { (a, b) -> a < b }
                }
            }
        }
        assertEquals(p.lines.toString(), listOf(p.answer), valid)
    }

    // Evaluate the printed rows independently, with multiplication before addition.
    private fun evaluate(text: String): Int {
        for (op in "+−×÷") {
            val i = text.indexOf(op)
            if (i == -1) continue
            val a = evaluate(text.take(i))
            val b = evaluate(text.drop(i + 1))
            return when (op) {
                '+' -> a + b
                '−' -> a - b
                '×' -> a * b
                else -> {
                    assertEquals(0, a % b)
                    a / b
                }
            }
        }
        return text.trim().toInt()
    }
}
