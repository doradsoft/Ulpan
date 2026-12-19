package com.doradsoft.ulpan.memory

import com.doradsoft.ulpan.multiplayer.Player
import com.doradsoft.ulpan.multiplayer.Turn
import com.doradsoft.ulpan.multiplayer.Turns
import java.io.Serializable

internal data class MemoryMatch(val turns: Turns, val cards: MemoryState = MemoryState()) : Serializable

internal sealed interface MemoryMove : Serializable {
    val turn: Turn
    data class Flip(override val turn: Turn, val index: Int) : MemoryMove
    data class Conceal(override val turn: Turn) : MemoryMove
}

internal fun MemoryGame.start(players: List<Player>, boardIndex: Int): MemoryMatch {
    require(players.size in 1..4 && boardIndex >= 0)
    // Rotate the opening player between boards while carrying forward all the points.
    val starter = players[boardIndex % players.size]
    return MemoryMatch(Turns(players.toList(), Turn(boardId, starter.id)))
}

/** The caller supplies an ordered move and the same deal on every device. No clocks or I/O here. */
internal fun MemoryGame.reduce(match: MemoryMatch, move: MemoryMove): MemoryMatch {
    if (move.turn.boardId != boardId || move.turn != match.turns.turn) return match
    val before = match.cards
    val after = when (move) {
        is MemoryMove.Flip -> flip(before, move.index)
        is MemoryMove.Conceal -> before.conceal()
    }
    if (after === before) return match
    val scored = after.matched.size > before.matched.size
    val turns = match.turns.advance(points = if (scored) 1 else 0, pass = after.second != null)
    return MemoryMatch(turns, after)
}
