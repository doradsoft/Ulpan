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
    fun everyCardRestoresItsThreePhasesWithLongerShelvesAndVariedQuestions() {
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
                assertEquals(12, games.size)
                assertTrue(games.all { it.mode == mode })
                assertTrue(games.zipWithNext().all { (a, b) -> a.prompt.text != b.prompt.text })
                val sizes = listOf(listOf(8, 8, 10), listOf(8, 10, 12), listOf(10, 10, 12), listOf(10, 12, 12))
                for ((index, game) in games.withIndex()) {
                    assertEquals(index / 4, game.phase)
                    assertEquals(index % 4, game.step)
                    assertEquals(sizes[level.ordinal][game.phase], game.choices.size)
                    assertEquals(if (mode == COLOR) 2 else 2 + game.phase, game.targets.size)
                    assertNotEquals(game.question.text, game.prompt.text)
                }
                for (phase in games.chunked(4)) assertEquals(4, phase.distinctBy { it.prompt.text }.size)
            }
        }
    }

    @Test
    fun everyPackageOfTheRequestedQuantityMatchesAndAdjacentCountsDoNot() {
        for (mode in ShelfMode.entries.filter { it == NUMBER || it.arithmetic }) {
            for (level in mode.levels) repeat(12) { seed ->
                val games = shelfGames(level, Random(seed), mode)
                if (mode == POWER) for (phase in games.chunked(4)) {
                    assertEquals(setOf(2, 3), phase.map { it.expression!!.right }.toSet())
                }
                for (game in games) {
                    val answer = if (mode == NUMBER) game.prompt.text.toInt() else calculate(game, level)
                    val limit = listOf(5, 9, 12, 12)[level.ordinal]
                    val amounts = game.choices.map { it.count }
                    assertEquals(setOf(ShelfKind.BANANAS, ShelfKind.YOGURTS, ShelfKind.EGGS),
                        game.choices.map { it.kind }.toSet())
                    assertTrue(game.choices.all { it.count in 1..limit })
                    assertTrue(game.choices.none { it.kind == ShelfKind.EGGS && it.count == 12 })
                    assertTrue(game.targets.map { game.choices[it].kind }.distinct().size >= 2)
                    if (answer > 1) assertTrue(answer - 1 in amounts)
                    if (answer < limit) assertTrue(answer + 1 in amounts)
                    if (mode == MULTIPLY && level == Difficulty.BIG) {
                        val expression = checkNotNull(game.expression)
                        assertTrue(expression.left + expression.right in amounts)
                    }
                    checkTargets(game) { it.count == answer }
                }
            }
        }
    }

    private fun calculate(game: ShelfGame, level: Difficulty): Int {
        val (mode, left, right, missing, missingFirst) = checkNotNull(game.expression)
        assertEquals(game.mode, mode)
        if (level == Difficulty.TEEN) {
            if (mode != SUBTRACT) assertTrue(missing)
        } else {
            assertFalse(missing)
        }
        assertFalse(game.question.text.any { it.isDigit() })
        val (prompt, answer) = when (mode) {
            ADD -> when {
                missing && missingFirst -> "? + $right = ${left + right}" to left
                missing -> "$left + ? = ${left + right}" to right
                else -> "$left + $right" to (left + right)
            }
            SUBTRACT -> if (missing) "$left − ? = ${left - right}" to right
                else "$left − $right" to (left - right)
            MULTIPLY -> when {
                missing && missingFirst -> "? × $right = ${left * right}" to left
                missing -> "$left × ? = ${left * right}" to right
                else -> "$left × $right" to (left * right)
            }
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
            ADD -> {
                val known = if (missingFirst) right else left
                assertTrue(known >= 20 && left % 10 + right % 10 >= 10)
            }
            SUBTRACT -> {
                val known = if (missing) left - right else right
                assertTrue(known >= 20 && left % 10 < right % 10)
            }
            MULTIPLY -> {
                val known = if (missingFirst) right else left
                val ans = if (missingFirst) left else right
                assertTrue(known >= 4 && ans >= 5)
            }
            POWER -> assertTrue(left in 2..12 && left.toDouble().pow(right) <= 999)
            else -> error("Expected arithmetic")
        }
        return answer
    }

    @Test
    fun rotatedCookiesOfOneShapeAllMatchWhileSimilarShapesAndFruitDoNot() {
        for (level in GEOMETRY.levels) repeat(8) { seed ->
            for (game in shelfGames(level, Random(seed), GEOMETRY)) {
                val shapes = game.choices.map { it.shape }
                assertTrue(game.choices.any { it.kind == ShelfKind.COLOR })
                checkTargets(game) { it.kind == ShelfKind.COOKIE && it.shape?.label?.text == game.prompt.text }
                val turns = game.targets.map { game.choices[it].rotation }
                assertEquals(turns.size, turns.distinct().size)
                val limit = listOf(7, 20, 55, 179)[level.ordinal]
                assertTrue(turns.all { it in -limit.toFloat()..limit.toFloat() })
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
    fun eachColorRequestsTwoDifferentNamedFruitsEvenAmongSimilarHues() {
        val names = mapOf(Paint.RED to setOf("רימון", "תות"), Paint.GREEN to setOf("תפוח", "אגס"),
            Paint.YELLOW to setOf("לימון", "בננה"), Paint.ORANGE to setOf("תפוז", "משמש"),
            Paint.PURPLE to setOf("ענבים", "שזיף"), Paint.PINK to setOf("אשכולית", "גויאבה"))
        for (level in COLOR.levels) repeat(8) { seed ->
            val games = shelfGames(level, Random(seed), COLOR)
            assertEquals(names.keys, games.map { it.answer.paint }.toSet())
            for (game in games) {
                val paints = game.choices.map { it.paint }
                assertTrue(game.choices.all { it.kind == ShelfKind.COLOR })
                checkTargets(game) { it.paint?.label?.text == game.prompt.text }
                val hits = game.targets.map { game.choices[it] }
                assertEquals(setOf(0, 1), hits.map { it.variant }.toSet())
                assertEquals(names.getValue(checkNotNull(game.answer.paint)), hits.map { it.reading.text }.toSet())
                assertEquals(game.choices.size, game.choices.distinctBy { it.reading.text }.size)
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

    private fun checkTargets(game: MovingChallenge<ShelfItem>, matches: (ShelfItem) -> Boolean) {
        val expected = game.choices.indices.filter { matches(game.choices[it]) }.toSet()
        assertTrue(expected.size in 2..4)
        assertEquals(expected, game.targets)
        assertEquals(expected, (-1..game.choices.size).filter(game::accepts).toSet())
        assertEquals(game.choices[game.targets.first()], game.answer)
        val split = game.choices.size / 2
        assertTrue(expected.any { it < split } && expected.any { it >= split })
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
