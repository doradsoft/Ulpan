package com.doradsoft.ulpan.boards

import kotlin.math.abs
import kotlin.random.Random

private val slanted = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)

/**
 * Checkers as it is played in Israel. A man goes one step ahead, and jumps ahead, and in the same turn it may go on and jump back. A queen flies
 * over a whole diagonal and lands anywhere behind the piece that it takes. Whoever can take must take. 1 is a man and 2 is a queen, and [chain] is
 * a piece in the middle of its turn. Source for the rules: https://danielzak555.github.io. Keep in sync with SwiftUI.
 */
internal class Checkers(override val side: Int, override val cells: IntArray, override val player: Boolean = true, val chain: Int = -1, val quiet: Int = 0) : Position {
    override val mustTake get() = true
    private val own = if (player) 1 else -1

    private fun takes(from: Int): List<Move> = buildList {
        val x = from % side
        val y = from / side
        val queen = abs(cells[from]) == 2
        for ((a, b) in slanted) {
            if (!queen && chain != from && b != -own) continue
            var over = -1
            for (step in 1..side) {
                val c = x + a * step
                val d = y + b * step
                if (c !in 0 until side || d !in 0 until side) break
                val here = d * side + c
                val piece = cells[here] * own
                if (piece > 0 || piece < 0 && over >= 0) break
                if (piece < 0) over = here else if (over >= 0) add(Move(from, here, over, crown(from, here)))
                if (!queen && (over < 0 || step == 2)) break
            }
        }
    }

    /** What a man becomes on the last row. */
    private fun crown(from: Int, to: Int) = if (abs(cells[from]) == 1 && to / side == (if (player) 0 else side - 1)) 2 * own else 0

    override val moves: List<Move> by lazy {
        val mine = cells.indices.filter { cells[it] * own > 0 }
        if (chain >= 0) takes(chain) else mine.flatMap(::takes).ifEmpty {
            mine.flatMap { from ->
                val queen = abs(cells[from]) == 2
                slanted.filter { queen || it.second == -own }.flatMap { (a, b) ->
                    (1..if (queen) side else 1).map { from % side + a * it to from / side + b * it }.takeWhile { (x, y) -> x in 0 until side && y in 0 until side && cells[y * side + x] == 0 }
                        .map { (x, y) -> Move(from, y * side + x, becomes = crown(from, y * side + x)) }
                }
            }
        }
    }

    override fun after(move: Move): Checkers {
        val next = cells.copyOf()
        val man = abs(next[move.from]) == 1
        if (move.taken >= 0) next[move.taken] = 0
        next[move.to] = if (move.becomes != 0) move.becomes else next[move.from]
        next[move.from] = 0
        val calm = if (man || move.taken >= 0) 0 else quiet + 1
        if (move.taken >= 0 && move.becomes == 0) Checkers(side, next, player, move.to, calm).let { if (it.moves.isNotEmpty()) return it }
        return Checkers(side, next, !player, -1, calm)
    }

    override val verdict: Int? get() = if (moves.isEmpty()) -own else if (quiet >= 30) 0 else null

    override fun worth(): Int = cells.indices.sumOf { square ->
        val far = if (cells[square] > 0) side - 1 - square / side else square / side
        when (cells[square]) {
            1 -> 100 + far * 4
            -1 -> -100 - far * 4
            else -> cells[square] * 160
        }
    }

    companion object {
        fun start(side: Int): Checkers {
            val rows = side / 2 - 1
            return Checkers(side, IntArray(side * side) { square ->
                val y = square / side
                if ((square % side + y) % 2 == 0) 0 else if (y < rows) -1 else if (y >= side - rows) 1 else 0
            })
        }

        /** A board on which one piece can take all [count] others in one turn, but also goes astray. */
        fun feast(count: Int, random: Random): Checkers = generateSequence {
            val dark = (0 until 64).filter { (it % 8 + it / 8) % 2 == 1 }
            val cells = IntArray(64)
            val queen = count > 2 && random.nextBoolean()
            cells[dark.filter { queen || it / 8 >= 4 }.random(random)] = if (queen) 2 else 1
            for (square in dark.filter { cells[it] == 0 && it % 8 in 1..6 && it / 8 in 1..6 }.shuffled(random).take(count)) cells[square] = -1
            Checkers(8, cells)
        }.first { board -> feasting(board) != null && (count < 3 || board.astray()) }

        /** The next jump of a turn that takes everyone. */
        fun feasting(board: Checkers): Move? = board.moves.firstOrNull { move ->
            move.taken >= 0 && board.after(move).let { after -> after.cells.none { it < 0 } || after.player && feasting(after) != null }
        }
    }

    /** Whether a wrong jump can end the turn too early. */
    private fun astray(): Boolean = moves.any { move -> after(move).let { next -> next.cells.any { it < 0 } && (!next.player || next.astray()) } }
}
