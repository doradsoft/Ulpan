package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random

/** Rows, columns and boxes of [wide] by [high] cells have every number from 1 to [size] once. An empty cell is 0. Keep in sync with SwiftUI. */
internal class SudokuGrid(val wide: Int, val high: Int) {
    val size = wide * high
    val cells = 0 until size * size

    /** The cells of every row, column and box. */
    val groups: List<List<Int>> = (0 until size).flatMap { i ->
        listOf(
            List(size) { i * size + it }, List(size) { it * size + i },
            List(size) { (i / high * high + it / wide) * size + i % high * wide + it % wide },
        )
    }
    private val around: List<IntArray> = cells.map { cell -> groups.filter { cell in it }.flatten().filter { it != cell }.distinct().toIntArray() }

    fun near(cell: Int): IntArray = around[cell]

    /** The numbers that can still stand in a cell, a bit for each. */
    fun open(values: List<Int>, cell: Int): Int = near(cell).fold((2 shl size) - 2) { bits, other -> bits and (1 shl values[other]).inv() }

    /** How many ways there are to fill the board, up to [most]. */
    fun ways(values: List<Int>, most: Int = 2): Int {
        val board = values.toMutableList()
        fun count(left: Int): Int {
            var best = -1
            var bits = 0
            for (cell in cells) if (board[cell] == 0) {
                val now = open(board, cell)
                if (best < 0 || now.countOneBits() < bits.countOneBits()) {
                    best = cell
                    bits = now
                }
                if (now.countOneBits() < 2) break
            }
            if (best < 0) return 1
            var sum = 0
            for (number in 1..size) if (bits shr number and 1 == 1 && sum < left) {
                board[best] = number
                sum += count(left - sum)
            }
            board[best] = 0
            return sum
        }
        return count(most)
    }

    /** A full board, mixed in every way that keeps it right. */
    fun full(random: Random): List<Int> {
        val numbers = (1..size).shuffled(random)
        fun order(groups: Int, inside: Int) = (0 until groups).shuffled(random).flatMap { group -> (0 until inside).shuffled(random).map { group * inside + it } }
        val rows = order(wide, high)
        val columns = order(high, wide)
        return cells.map { cell ->
            val y = rows[cell / size]
            numbers[(y % high * wide + y / high + columns[cell % size]) % size]
        }
    }

    /** Takes numbers out as long as there is only one way to fill the board, until [blanks] are empty. */
    fun clues(full: List<Int>, blanks: Int, random: Random): List<Int> {
        var board = full
        for (cell in cells.shuffled(random)) {
            if (board.count { it == 0 } == blanks) break
            val next = board.toMutableList().also { it[cell] = 0 }
            if (ways(next) == 1) board = next
        }
        return board
    }
}

internal fun sudokuRounds(level: Difficulty, random: Random): List<SudokuRound> {
    fun round(wide: Int, high: Int, blanks: Int, pictures: Boolean = false): SudokuRound {
        val grid = SudokuGrid(wide, high)
        val full = grid.full(random)
        return SudokuRound(grid, full, grid.clues(full, blanks, random), pictures)
    }
    return when (level) {
        Difficulty.BIG -> listOf(round(2, 2, 10), round(3, 2, 20))
        Difficulty.TEEN -> listOf(round(3, 2, 24), round(3, 3, 48))
        else -> listOf(round(2, 2, 6, true), round(2, 2, 8, true), round(2, 2, 8))
    }
}
