package com.doradsoft.ulpan.moving

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.moving.ShelfMode.*
import com.doradsoft.ulpan.moving.ShelfShape.*
import kotlin.math.pow
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ShelfGameTest {
    @Test
    fun everyCardSupportsItsOwnAgesAndRestoresTheSameFiveRounds() {
        val early = listOf(NUMBER, COLOR, GEOMETRY)
        val middle = early + listOf(ADD, SUBTRACT, MULTIPLY)
        val cards = listOf(early, early + ADD, middle, middle - COLOR + POWER)
        for (level in Difficulty.entries) {
            assertEquals(cards[level.ordinal], ShelfMode.entries.filter { level in it.levels })
            for (mode in ShelfMode.entries) {
                if (level !in mode.levels) {
                    assertThrows(IllegalArgumentException::class.java) { shelfGames(level, Random(0), mode) }
                    continue
                }
                val games = shelfGames(level, Random(0), mode)
                assertEquals(games, shelfGames(level, Random(0), mode))
                assertNotEquals(games, shelfGames(level, Random(1), mode))
                assertEquals(5, games.size)
                assertTrue(games.all { it.mode == mode })
                assertEquals(5, games.distinctBy { it.prompt.text }.size)
                for (game in games) {
                    assertEquals(listOf(2, 4, 6, 6)[level.ordinal], game.choices.size)
                    assertEquals(game.choices.size, game.choices.distinctBy { it.reading.text }.size)
                    assertNotEquals(game.question.text, game.prompt.text)
                }
            }
        }
    }

    @Test
    fun onlyOneQuantityMatchesEvenWithIdenticalPackagesAndAdjacentCounts() {
        for (mode in ShelfMode.entries.filter { it == NUMBER || it.arithmetic }) {
            for (level in mode.levels) repeat(12) { seed ->
                val games = shelfGames(level, Random(seed), mode)
                assertEquals(setOf(ShelfKind.BANANAS, ShelfKind.YOGURTS, ShelfKind.EGGS),
                    games.map { it.answer.kind }.toSet())
                if (mode == POWER) assertEquals(setOf(2, 3), games.map { it.expression!!.right }.toSet())
                for (game in games) {
                    val answer = if (mode == NUMBER) game.prompt.text.toInt() else calculate(game, level)
                    val limit = listOf(5, 9, 12, 12)[level.ordinal]
                    val amounts = game.choices.map { it.count }
                    assertTrue(game.choices.all { it.kind == game.answer.kind && it.count in 1..limit })
                    if (game.answer.kind == ShelfKind.EGGS) assertFalse(12 in amounts)
                    assertEquals(amounts.size, amounts.distinct().size)
                    if (level >= Difficulty.LITTLE) {
                        assertTrue(answer - 1 in amounts)
                        if (answer < limit) assertTrue(answer + 1 in amounts)
                    }
                    if (mode == MULTIPLY && level == Difficulty.BIG) {
                        val expression = checkNotNull(game.expression)
                        assertTrue(expression.left + expression.right in amounts)
                    }
                    checkTarget(game, game.choices.single { it.count == answer })
                }
            }
        }
    }

    private fun calculate(game: ShelfGame, level: Difficulty): Int {
        val (mode, left, right, missing) = checkNotNull(game.expression)
        assertEquals(game.mode, mode)
        assertEquals(level == Difficulty.TEEN && mode != SUBTRACT, missing)
        assertFalse(game.question.text.any { it.isDigit() })
        val (prompt, answer) = when (mode) {
            ADD -> if (missing) "$left + ? = ${left + right}" to right else "$left + $right" to (left + right)
            SUBTRACT -> "$left − $right" to (left - right)
            MULTIPLY -> if (missing) "$left × ? = ${left * right}" to right else "$left × $right" to (left * right)
            POWER -> "?${if (right == 2) '²' else '³'} = ${left.toDouble().pow(right).toInt()}" to left
            else -> error("Expected arithmetic")
        }
        assertEquals(prompt, game.prompt.text)
        val spans = when {
            mode == POWER -> 4
            missing -> 5
            else -> 3
        }
        assertEquals(spans, game.prompt.syllables.size)
        if (level == Difficulty.TEEN) when (mode) {
            ADD -> assertTrue(left >= 20 && left % 10 + right % 10 >= 10)
            SUBTRACT -> assertTrue(right >= 20 && left % 10 < right % 10)
            MULTIPLY -> assertTrue(left >= 4 && right >= 5)
            POWER -> assertTrue(left in 3..12 && left.toDouble().pow(right) <= 999)
            else -> error("Expected arithmetic")
        }
        return answer
    }

    @Test
    fun rotateCookiesAndIncludeRelatedShapesWithoutTwoValidAnswers() {
        for (level in GEOMETRY.levels) repeat(8) { seed ->
            for (game in shelfGames(level, Random(seed), GEOMETRY)) {
                val shapes = game.choices.map { it.shape }
                assertTrue(game.choices.all { it.kind == ShelfKind.COOKIE })
                checkTarget(game, game.choices.single { it.shape?.label?.text == game.prompt.text })
                for (item in game.choices) {
                    assertEquals(level == Difficulty.BABY || item.shape == CIRCLE, item.rotation == 0f)
                }
                if (level == Difficulty.BABY) continue
                when (game.answer.shape) {
                    RECTANGLE, DIAMOND -> assertFalse(SQUARE in shapes)
                    PENTAGON, HEXAGON -> assertTrue(shapes.containsAll(listOf(PENTAGON, HEXAGON)))
                    CIRCLE, OVAL -> assertTrue(shapes.containsAll(listOf(CIRCLE, OVAL)))
                    SQUARE -> assertTrue(shapes.containsAll(listOf(RECTANGLE, DIAMOND)))
                    else -> assertNotEquals(Difficulty.TEEN, level)
                }
            }
        }
    }

    @Test
    fun similarFruitColorsAndPinkGrapefruitHaveOneSpokenMatch() {
        for (level in COLOR.levels) repeat(8) { seed ->
            for (game in shelfGames(level, Random(seed), COLOR)) {
                val paints = game.choices.map { it.paint }
                assertTrue(game.choices.all { it.kind == ShelfKind.COLOR })
                checkTarget(game, game.choices.single { it.paint?.label?.text == game.prompt.text })
                if (Paint.PINK in paints) {
                    assertEquals("אשכולית", game.choices.single { it.paint == Paint.PINK }.reading.text)
                }
                if (level == Difficulty.BIG) assertEquals(setOf(Paint.RED, Paint.YELLOW, Paint.GREEN,
                    Paint.PURPLE, Paint.ORANGE, Paint.PINK), paints.toSet())
                if (level == Difficulty.LITTLE) {
                    val warm = listOf(Paint.RED, Paint.ORANGE, Paint.YELLOW)
                    if (checkNotNull(game.answer.paint) in warm) assertTrue(paints.containsAll(warm))
                    else assertTrue(Paint.PINK in paints || Paint.YELLOW in paints)
                }
            }
        }
    }

    private fun checkTarget(game: MovingChallenge<ShelfItem>, expected: ShelfItem) {
        assertEquals(expected, game.answer)
        assertEquals(listOf(game.target), (-1..game.choices.size).filter(game::accepts))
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
