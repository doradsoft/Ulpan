package com.doradsoft.ulpan.moving

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.moving.ShelfMode.*
import kotlin.math.pow
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ShelfGameTest {
    @Test
    fun mixedSetsUseSupportedSkillsAndEmphasizeCalculationForTeens() {
        val early = listOf(NUMBER, COLOR, GEOMETRY)
        val middle = early + listOf(ADD, SUBTRACT, MULTIPLY)
        assertEquals(early, shelfModes(Difficulty.BABY))
        assertEquals(early + ADD, shelfModes(Difficulty.LITTLE))
        assertEquals(middle, shelfModes(Difficulty.BIG))
        assertEquals(middle - COLOR + POWER, shelfModes(Difficulty.TEEN))
        for (level in Difficulty.entries) {
            for (mode in ShelfMode.entries - shelfModes(level).toSet()) {
                assertThrows(IllegalArgumentException::class.java) { shelfGames(level, Random(0), mode) }
            }
            val deals = List(10) { seed -> shelfGames(level, Random(seed)) }
            assertEquals(deals.first(), shelfGames(level, Random(0)))
            assertTrue(deals.distinct().size > 1)
            for (games in deals) {
                assertEquals(5, games.size)
                val modes = games.map { it.mode }
                assertTrue(shelfModes(level).containsAll(modes))
                assertEquals(minOf(5, shelfModes(level).size), modes.distinct().size)
                if (level == Difficulty.TEEN) assertTrue(modes.containsAll(listOf(ADD, SUBTRACT, MULTIPLY, POWER)))
                checkContainers(games)
            }
        }
    }

    @Test
    fun everyPracticeSetHasFiveDifferentPromptsAndExactlyOneMatchingItemPerRound() {
        val fruit = setOf(Paint.RED, Paint.YELLOW, Paint.GREEN, Paint.PURPLE, Paint.ORANGE)
        for (level in Difficulty.entries) for (mode in shelfModes(level)) repeat(8) { seed ->
            val games = shelfGames(level, Random(seed), mode)
            assertEquals(5, games.size)
            assertEquals(5, games.distinctBy { it.prompt.text }.size)
            if (mode == NUMBER || mode.arithmetic) checkContainers(games)
            for (game in games) {
                assertEquals(mode, game.mode)
                assertEquals(listOf(2, 3, 4, 4)[level.ordinal], game.choices.size)
                assertEquals(game.choices.size, game.choices.distinctBy { it.reading.text }.size)
                assertNotEquals(game.question.text, game.prompt.text)
                val expected = when (mode) {
                    COLOR -> {
                        assertTrue(game.choices.all { it.kind == ShelfKind.COLOR && it.paint != null && it.paint in fruit })
                        game.choices.single { it.paint?.label?.text == game.prompt.text }
                    }
                    GEOMETRY -> {
                        assertTrue(game.choices.all { it.kind == ShelfKind.COOKIE })
                        if (game.prompt.text == "מלבן") assertFalse(game.choices.any { it.shape == ShelfShape.SQUARE })
                        game.choices.single { it.shape?.label?.text == game.prompt.text }
                    }
                    else -> {
                        val limit = listOf(5, 7, 12, 12)[level.ordinal]
                        assertTrue(game.choices.all { it.count in 1..limit })
                        assertEquals(game.choices.size, game.choices.distinctBy { it.count }.size)
                        val count = if (mode == NUMBER) game.prompt.text.toInt() else calculate(game)
                        game.choices.single { it.count == count }
                    }
                }
                checkTarget(game, expected)
            }
        }
    }

    private fun checkTarget(game: MovingChallenge<ShelfItem>, expected: ShelfItem) {
        assertEquals(expected, game.answer)
        assertEquals(listOf(game.target), (-1..game.choices.size).filter(game::accepts))
    }

    private fun checkContainers(games: List<ShelfGame>) {
        val items = games.flatMap { it.choices }
        assertTrue(items.any { it.kind == ShelfKind.BANANAS })
        assertTrue(items.any { it.kind == ShelfKind.YOGURTS })
        assertTrue(items.any { it.kind == ShelfKind.EGGS })
        assertTrue(items.none { it.kind == ShelfKind.EGGS && it.count >= 12 })
    }

    private fun calculate(game: ShelfGame): Int {
        val (mode, left, right) = checkNotNull(game.expression)
        assertEquals(game.mode, mode)
        assertFalse(game.question.text.any { it.isDigit() })
        val (prompt, value) = when (mode) {
            ADD -> "$left + $right" to left + right
            SUBTRACT -> "$left − $right" to left - right
            MULTIPLY -> "$left × $right" to left * right
            POWER -> "$left${"⁰¹²³"[right]}" to left.toDouble().pow(right).toInt()
            else -> error("Expected arithmetic")
        }
        assertEquals(prompt, game.prompt.text)
        assertEquals(if (mode == POWER) 2 else 3, game.prompt.syllables.size)
        return value
    }

    @Test
    fun quantityReadingsRespectTheNounAndCount() {
        assertEquals("בננה אחת", ShelfItem(ShelfKind.BANANAS).reading.text)
        assertEquals("שתי ביצים", ShelfItem(ShelfKind.EGGS, 2).reading.text)
        assertEquals("שני גביעי יוגורט", ShelfItem(ShelfKind.YOGURTS, 2).reading.text)
        assertEquals("שלושה גביעי יוגורט", ShelfItem(ShelfKind.YOGURTS, 3).reading.text)
        assertEquals("שלוש בננות", ShelfItem(ShelfKind.BANANAS, 3).reading.text)
        assertEquals("שנים עשר גביעי יוגורט", ShelfItem(ShelfKind.YOGURTS, 12).reading.text)
    }
}
