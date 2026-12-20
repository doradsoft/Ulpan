package com.doradsoft.ulpan.multiplayer

import java.io.Serializable
import java.text.BreakIterator
import java.util.Locale

internal data class Player(val id: Int, val score: Int = 0, val name: String = "") : Serializable {
    val defaultLabel get() = "שחקן $id"
    val label get() = name.ifEmpty { defaultLabel }
}

private val lineBreak = Regex("[\n\r\u000B\u000C\u0085\u2028\u2029]")

/** Keep a trailing space while typing a second name. Don't split niqqud or surrogate pairs. */
internal fun playerNameInput(value: String): String {
    val line = value.replace(lineBreak, " ").trimStart()
    if (line.length <= 12) return line
    val boundary = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(line) }.next(12)
    return if (boundary == BreakIterator.DONE) line else line.substring(0, boundary)
}

/** Include this snapshot with each move so a delayed action cannot play for the next person. */
internal data class Turn(val boardId: Long, val playerId: Int, val revision: Long = 0) : Serializable

/** The host owns the roster and order. Player IDs need not be consecutive or tied to a device. */
internal data class Turns(val players: List<Player>, val turn: Turn) : Serializable {
    init {
        require(players.map { it.id }.distinct().size == players.size)
        require(players.any { it.id == turn.playerId })
    }

    val leaders: List<Player> get() {
        val high = players.maxOf { it.score }
        return players.filter { it.score == high }
    }

    fun rename(id: Int, name: String): Turns = copy(players = players.map {
        if (it.id == id) it.copy(name = playerNameInput(name).trimEnd()) else it
    })

    fun advance(points: Int = 0, pass: Boolean = false): Turns {
        val current = players.indexOfFirst { it.id == turn.playerId }
        val next = if (pass) (current + 1) % players.size else current
        val scores = if (points == 0) players else players.mapIndexed { i, player ->
            if (i == current) player.copy(score = player.score + points) else player
        }
        return Turns(scores, turn.copy(playerId = players[next].id, revision = turn.revision + 1))
    }
}
