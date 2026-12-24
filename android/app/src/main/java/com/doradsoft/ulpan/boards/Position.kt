package com.doradsoft.ulpan.boards

import kotlin.math.abs
import kotlin.random.Random

/** One step of a piece. [taken] is the square of a piece that leaves the board, or -1. A piece that [becomes] another one is changed. */
internal data class Move(val from: Int, val to: Int, val taken: Int = -1, val becomes: Int = 0)

/** A board in the middle of a game. The pieces of the player are positive, and they go up. The other ones are negative. */
internal interface Position {
    val side: Int
    val cells: IntArray

    /** Whether it is the turn of the player. */
    val player: Boolean
    val moves: List<Move>
    fun after(move: Move): Position

    /** 1 when the player won, -1 when the player lost, 0 for a draw, and null when the game goes on. */
    val verdict: Int?

    /** How good it is for the player. */
    fun worth(): Int

    /** Whether a piece that can be taken must be taken. */
    val mustTake: Boolean
}

private const val WIN = 100_000

/** The best move, as far as [depth] turns are seen before [late]. */
internal fun think(position: Position, depth: Int, random: Random, late: () -> Boolean = { false }): Move? {
    var order = position.moves.shuffled(random)
    var best = order.firstOrNull() ?: return null
    for (deep in 1..depth) {
        var low = -WIN * 2
        var high = WIN * 2
        val scores = HashMap<Move, Int>()
        for (move in order) {
            val score = search(position.after(move), deep - 1, low, high, late)
            if (late() && deep > 1) return best
            scores[move] = score
            if (position.player) low = maxOf(low, score) else high = minOf(high, score)
        }
        order = order.sortedBy { if (position.player) -scores.getValue(it) else scores.getValue(it) }
        best = order.first()
        if (abs(scores.getValue(best)) > WIN / 2) break
    }
    return best
}

/** Looks on after the last turn while pieces are taken, so that a trade is not stopped in its middle. */
private fun search(position: Position, depth: Int, low: Int, high: Int, late: () -> Boolean): Int {
    position.verdict?.let { return it * (WIN + depth) }
    val all = position.moves
    val takes = all.filter { it.taken >= 0 }
    val quiet = depth <= 0 && (!position.mustTake || takes.isEmpty())
    var a = low
    var b = high
    var best = if (position.player) -WIN * 2 else WIN * 2
    if (quiet) {
        best = position.worth()
        if (depth <= -4 || takes.isEmpty() || late()) return best
        if (position.player) a = maxOf(a, best) else b = minOf(b, best)
    }
    val order = if (quiet) takes.sortedByDescending { abs(position.cells[it.taken]) } else takes + (all - takes.toSet())
    for (move in order) {
        if (a >= b) break
        val score = search(position.after(move), depth - 1, a, b, late)
        if (position.player) {
            best = maxOf(best, score)
            a = maxOf(a, score)
        } else {
            best = minOf(best, score)
            b = minOf(b, score)
        }
        if (late()) break
    }
    return best
}

/** A move that wins by force within [turns] turns of the player. */
internal fun mating(position: Position, turns: Int): Move? = position.moves.firstOrNull { move ->
    val after = position.after(move)
    after.verdict == 1 || turns > 1 && after.verdict == null && after.moves.all { reply -> after.after(reply).let { it.verdict == null && mating(it, turns - 1) != null } }
}
