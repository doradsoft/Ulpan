package com.doradsoft.ulpan.squares

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** A magic square with [blanks]. The [tray] has numbers for them, and when it is empty they are typed. The sum may be [told]. */
internal class Magic(val size: Int, val solution: List<Int>, val blanks: List<Int>, val tray: List<Int>, val told: Boolean = false) {
    val sum = solution.take(size).sum()

    /** Rows, columns, and the two diagonals. */
    val lines = linesOf(size)
}

internal fun linesOf(size: Int): List<List<Int>> {
    val all = 0 until size
    return all.map { row -> all.map { row * size + it } } + all.map { column -> all.map { it * size + column } } + listOf(all.map { it * size + it }, all.map { it * size + size - 1 - it })
}

private val three = listOf(2, 7, 6, 9, 5, 1, 4, 3, 8)
private val four = listOf(
    listOf(16, 3, 2, 13, 5, 10, 11, 8, 9, 6, 7, 12, 4, 15, 14, 1),
    listOf(7, 12, 1, 14, 2, 13, 8, 11, 16, 3, 10, 5, 9, 6, 15, 4),
)

/** Turned and mirrored in one of eight ways, every number becomes `times * n + plus`. */
private fun changed(base: List<Int>, size: Int, times: Int, plus: Int, random: Random): List<Int> {
    var cells = base
    repeat(random.nextInt(4)) { cells = List(cells.size) { cells[(size - 1 - it % size) * size + it / size] } }
    if (random.nextBoolean()) cells = List(cells.size) { cells[it / size * size + size - 1 - it % size] }
    return cells.map { it * times + plus }
}

/**
 * Whether the blanks can be found one after the other, each from a line in which only it is missing.
 * The whole [sum] is known, because it is told or because some line is full.
 */
internal fun findable(size: Int, blanks: List<Int>, told: Boolean): Boolean {
    val lines = linesOf(size)
    val left = blanks.toMutableSet()
    if (!told && lines.none { line -> line.none { it in left } }) return false
    while (left.isNotEmpty()) left -= lines.firstNotNullOfOrNull { line -> line.filter { it in left }.singleOrNull() } ?: return false
    return true
}

internal fun squareRounds(level: Difficulty, random: Random): List<Challenge> {
    fun square(solution: List<Int>, missing: Int, told: Boolean = false, extra: Int = 0, tray: Boolean = true): SquareRound {
        val size = if (solution.size == 9) 3 else 4
        val blanks = generateSequence { solution.indices.shuffled(random).take(missing).sorted() }.first { findable(size, it, told) }
        // Numbers that do not belong, next to those that do.
        val others = (solution.min() - 2..solution.max() + 2).filter { it !in solution && (it > 0 || solution.min() < 0) }.shuffled(random).take(extra)
        return SquareRound(Magic(size, solution, blanks, if (tray) (blanks.map { solution[it] } + others).shuffled(random) else emptyList(), told))
    }

    fun small(times: Int, plus: Int) = changed(three, 3, times, plus, random)
    fun large() = changed(four.random(random), 4, 1, random.nextInt(6), random)
    return when (level) {
        Difficulty.BIG -> listOf(square(small(1, random.nextInt(1, 10)), 4), square(small(2, random.nextInt(-1, 4)), 5), square(small(random.nextInt(1, 4), random.nextInt(0, 6)), 5, extra = 2))
        Difficulty.TEEN -> listOf(square(large(), 5), square(small(random.nextInt(1, 3), 0).let { cells -> cells.map { it - cells[4] } }, 5, extra = 1), square(small(random.nextInt(1, 4), random.nextInt(0, 10)), 5, tray = false), square(large(), 8, told = true))
        else -> listOf(square(small(1, 0), 2, told = true, extra = 1), square(small(1, random.nextInt(0, 3)), 3, told = true), square(small(1, random.nextInt(1, 6)), 3, told = true, extra = 1))
    }
}
