package com.doradsoft.ulpan.memory

import com.doradsoft.ulpan.memory.MemoryMove.Conceal
import com.doradsoft.ulpan.memory.MemoryMove.Flip
import com.doradsoft.ulpan.multiplayer.Player
import com.doradsoft.ulpan.multiplayer.Turn
import com.doradsoft.ulpan.pictures.PictureScene.ARK
import com.doradsoft.ulpan.pictures.PictureScene.EDEN
import java.io.*
import org.junit.Assert.*
import org.junit.Test

class MemoryMatchTest {
    private val game = MemoryGame(listOf(EDEN, ARK, EDEN, ARK), boardId = 123L)
    private val players = listOf(Player(17), Player(31))
    private val start = game.start(players, 0)

    @Test
    fun rejectDuplicatePlayersAndOutOfTurnStaleFutureAndInvalidMoves() {
        assertThrows(IllegalArgumentException::class.java) { game.start(emptyList(), 0) }
        assertThrows(IllegalArgumentException::class.java) { game.start(List(5) { Player(it) }, 0) }
        assertThrows(IllegalArgumentException::class.java) { game.start(List(2) { Player(17) }, 0) }
        val turn = start.turns.turn
        for (other in listOf(turn.copy(boardId = 124), turn.copy(playerId = 31), turn.copy(playerId = 99),
            turn.copy(revision = -1), turn.copy(revision = 1))) {
            assertSame(start, game.reduce(start, Flip(other, 0)))
        }
        assertSame(start, game.reduce(start, Conceal(turn)))
        assertSame(start, game.reduce(start, Flip(turn, -1)))
        val first = game.reduce(start, Flip(turn, 0))
        assertEquals(Turn(123, 17, 1), first.turns.turn)
        assertSame(first, game.reduce(first, Flip(turn, 2)))
        assertSame(first, game.reduce(first, Flip(first.turns.turn, 0)))
        val nextGame = MemoryGame(game.deck, 124)
        assertSame(first, nextGame.reduce(first, Flip(first.turns.turn, 2)))
    }

    @Test
    fun serializedMovesReproduceTheSameTurnScoreAndBoardAfterAMiss() {
        val history = listOf(Flip(Turn(123, 17, 0), 0), Flip(Turn(123, 17, 1), 1),
            Conceal(Turn(123, 31, 2)), Flip(Turn(123, 31, 3), 2), Flip(Turn(123, 31, 4), 0))
        val miss = history.take(2).fold(start, game::reduce)
        assertEquals(Turn(123, 31, 2), miss.turns.turn)
        assertEquals(players, miss.turns.players)
        assertSame(miss, game.reduce(miss, Flip(miss.turns.turn, 3)))
        val point = history.fold(start, game::reduce)
        assertEquals(point, history.drop(2).fold(restored(miss) as MemoryMatch) { state, action ->
            game.reduce(state, restored(action) as MemoryMove)
        })
        assertEquals(Turn(123, 31, 5), point.turns.turn)
        assertEquals(listOf(Player(17), Player(31, 1)), point.turns.players)
        assertEquals(setOf(0, 2), point.cards.matched)
        assertSame(point, game.reduce(point, history.last()))
        assertSame(point, game.reduce(point, Flip(point.turns.turn, 0)))
        val last = game.reduce(game.reduce(point, Flip(point.turns.turn, 1)), Flip(Turn(123, 31, 6), 3))
        assertEquals(listOf(Player(31, 2)), last.turns.leaders)
        assertSame(last, game.reduce(last, Flip(last.turns.turn, 1)))
    }

    @Test
    fun rotateStarterCarryScoresAndRecogniseAllTiedLeaders() {
        val roster = List(4) { Player(it + 1) }
        var scores = roster
        for (round in 0..2) {
            val board = MemoryGame(game.deck, round.toLong())
            val initial = board.start(scores, round)
            assertEquals(round + 1, initial.turns.turn.playerId)
            val end = listOf(0, 2, 1, 3).fold(initial) { state, index ->
                board.reduce(state, Flip(state.turns.turn, index))
            }
            scores = end.turns.players
            assertEquals(List(round + 1) { Player(it + 1, 2) }, end.turns.leaders)
        }
        assertEquals(listOf(2, 2, 2, 0), scores.map { it.score })
    }

    private fun restored(value: Serializable): Any {
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(value) }
        return ObjectInputStream(bytes.toByteArray().inputStream()).use { it.readObject() }
    }
}
