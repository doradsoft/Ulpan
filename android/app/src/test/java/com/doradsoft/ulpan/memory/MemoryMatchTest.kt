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
    fun cumulativeLeaderStartsEvenWhenAnotherSeatIsDueToOpen() {
        val roster = List(4) { Player(it + 1) }
        var scores = roster
        for (round in 0..2) {
            val board = MemoryGame(game.deck, round.toLong())
            val initial = board.start(scores, round)
            assertEquals(1, initial.turns.turn.playerId)
            val end = listOf(0, 2, 1, 3).fold(initial) { state, index ->
                board.reduce(state, Flip(state.turns.turn, index))
            }
            scores = end.turns.players
            assertEquals(listOf(Player(1, (round + 1) * 2)), end.turns.leaders)
        }
        assertEquals(listOf(6, 0, 0, 0), scores.map { it.score })
        val carried = listOf(Player(17, 1), Player(31, 5), Player(52, 2))
        assertEquals(31, game.start(carried, 2).turns.turn.playerId)
    }

    @Test
    fun tiedLeadersShareResultAndRotationSkipsLowerScoresAndWrapsAround() {
        val tied = listOf(Player(17, 2), Player(31, 1), Player(52, 2), Player(7, 1))
        val turn = game.start(tied, 1).turns
        assertEquals(listOf(tied[0], tied[2]), turn.leaders)
        assertEquals(52, turn.turn.playerId)
        assertEquals(52, game.start(tied, 2).turns.turn.playerId)
        assertEquals(17, game.start(tied, 3).turns.turn.playerId)
        assertEquals(31, game.start(players, 1).turns.turn.playerId)
    }

    @Test
    fun renamingPreservesPendingMovesAndScoresAndReplayKeepsOnlyNames() {
        val first = game.reduce(start, Flip(start.turns.turn, 0))
        val miss = game.reduce(first, Flip(first.turns.turn, 1))
        val pending = Conceal(miss.turns.turn)
        val renamed = miss.copy(turns = miss.turns.rename(31, "  דוד\nמשה  "))
        assertEquals("דוד משה", renamed.turns.players.last().label)
        assertEquals("שחקן 17", renamed.turns.players.first().label)
        val hidden = game.reduce(restored(renamed) as MemoryMatch, pending)
        assertEquals(game.reduce(miss, pending).cards, hidden.cards)
        val point = listOf(0, 2).fold(hidden) { state, index ->
            game.reduce(state, Flip(state.turns.turn, index))
        }
        assertEquals(Player(31, 1, "דוד משה"), point.turns.leaders.single())
        val changed = point.turns.rename(31, "אבגדהוזחטיכלמ")
        assertEquals("אבגדהוזחטיכל", changed.leaders.single().label)
        val replay = game.start(changed.players, 0)
        assertEquals(17, replay.turns.turn.playerId)
        assertEquals(Player(31, 0, "אבגדהוזחטיכל"), replay.turns.players.last())
        assertEquals(players, replay.turns.rename(31, "  ").players)
    }

    @Test
    fun namesAreOneLineAndLengthCountsLettersWithTheirNiqqud() {
        val name = "א\u2028בגדהוזחטיכּל"
        val named = start.turns.rename(17, "  $name  ")
        assertEquals("א בגדהוזחטיכּ", named.players.first().label)
        assertEquals("שחקן 31", named.players.last().label)
    }

    private fun restored(value: Serializable): Any {
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(value) }
        return ObjectInputStream(bytes.toByteArray().inputStream()).use { it.readObject() }
    }
}
