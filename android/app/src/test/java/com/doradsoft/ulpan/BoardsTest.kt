package com.doradsoft.ulpan

import com.doradsoft.ulpan.boards.Aim
import com.doradsoft.ulpan.boards.BoardRound
import com.doradsoft.ulpan.boards.CHESS_START
import com.doradsoft.ulpan.boards.Checkers
import com.doradsoft.ulpan.boards.Chess
import com.doradsoft.ulpan.boards.Position
import com.doradsoft.ulpan.boards.Rival
import com.doradsoft.ulpan.boards.checkersRounds
import com.doradsoft.ulpan.boards.chessRounds
import com.doradsoft.ulpan.boards.matesInOne
import com.doradsoft.ulpan.boards.matesInTwo
import com.doradsoft.ulpan.boards.mating
import com.doradsoft.ulpan.boards.sudokuRounds
import com.doradsoft.ulpan.boards.think
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardsTest {
    private fun count(position: Position, depth: Int): Int = if (depth == 0) 1 else position.moves.sumOf { count(position.after(it), depth - 1) }

    /** The known numbers of games after some moves, on boards that have castling, passing pawns, promotion and pins. */
    @Test fun chessHasExactlyTheLegalMoves() {
        assertEquals(listOf(20, 400, 8902), (1..3).map { count(Chess.of(CHESS_START, rights = 15), it) })
        assertEquals(listOf(48, 2039), (1..2).map { count(Chess.of("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R", rights = 15), it) })
        assertEquals(listOf(14, 191, 2812, 43238), (1..4).map { count(Chess.of("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8"), it) })
        assertEquals(listOf(6, 264, 9467), (1..3).map { count(Chess.of("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1", rights = 12), it) })
    }

    @Test fun chessEndsWithMateAndWithDraws() {
        assertEquals(-1, Chess.of("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR", rights = 15).verdict)
        assertEquals(0, Chess.of("k7/2Q5/1K6/8/8/8/8/8", player = false).verdict)
        assertEquals(0, Chess.of("k7/8/1K6/8/8/8/8/6N1").verdict)
        assertNull(Chess.of(CHESS_START, rights = 15).verdict)
    }

    @Test fun everyMatePuzzleHasOneAnswer() {
        fun answers(text: String, turns: Int) = Chess.of(text).let { board ->
            board.moves.count { move ->
                val after = board.after(move)
                after.verdict == 1 || turns > 1 && after.verdict == null && after.moves.all { reply -> mating(after.after(reply), 1) != null }
            }
        }
        for (text in matesInOne) assertEquals(text, 1, answers(text, 1))
        for (text in matesInTwo) {
            assertNull(text, mating(Chess.of(text), 1))
            assertEquals(text, 1, answers(text, 2))
        }
    }

    @Test fun checkersFollowTheIsraeliRules() {
        fun board(vararg men: Pair<Int, Int>) = Checkers(8, IntArray(64).also { cells -> for ((square, kind) in men) cells[square] = kind })
        fun at(x: Int, y: Int) = y * 8 + x
        assertEquals(7, Checkers.start(8).moves.size)
        assertEquals(12, Checkers.start(8).cells.count { it > 0 })
        // Taking comes before anything else, and a man does not begin a turn by taking back.
        assertEquals(listOf(at(4, 3)), board(at(2, 5) to 1, at(3, 4) to -1, at(6, 5) to 1).moves.map { it.to })
        assertTrue(board(at(2, 3) to 1, at(3, 4) to -1).moves.none { it.taken >= 0 })
        // After the first jump it may go back.
        val second = board(at(2, 5) to 1, at(3, 4) to -1, at(5, 4) to -1).let { it.after(it.moves.single()) }
        assertTrue(second.player)
        assertEquals(at(6, 5), second.moves.single().to)
        // A queen flies, and lands anywhere behind.
        assertEquals(setOf(at(4, 3), at(5, 2), at(6, 1), at(7, 0)), board(at(1, 6) to 2, at(3, 4) to -1).moves.map { it.to }.toSet())
        assertEquals(2, board(at(2, 1) to 1).let { it.after(it.moves.first()) }.cells.max())
        assertEquals(-1, board(at(0, 1) to -1).verdict)
    }

    @Test fun hintsFinishEveryPuzzleAndLosingCanBeTakenBack() {
        for (level in Game.CHESS.levels) for (seed in 0..12) for (round in chessRounds(level, Random(seed)) + checkersRounds(level, Random(seed))) {
            if (round.aim == Aim.GAME || round.aim == Aim.RACE) continue
            var last: Boolean? = null
            while (last == null) last = round.make((if (round.now.player) round.advice() else round.reply())!!)
            assertEquals("$level $seed ${round.aim}", true, last)
        }
        val round = BoardRound(Aim.MATE_IN_ONE, Chess.of(matesInOne[0]))
        val wrong = round.now.moves.first { round.now.after(it).verdict != 1 }
        assertEquals(false, round.make(wrong))
        assertTrue(round.lost)
        assertEquals(0, round.progressValue)
        round.undo(true)
        assertFalse(round.lost)
        assertEquals(0, round.made)
    }

    @Test fun theComputerPlaysWholeGames() {
        for ((round, limit) in listOf(chessRounds(Difficulty.LITTLE, Random(3))[2] to 200, checkersRounds(Difficulty.LITTLE, Random(3))[2] to 200, checkersRounds(Difficulty.BIG, Random(4))[2] to 300)) {
            var last: Boolean? = null
            repeat(limit) { if (last == null) last = round.make((if (round.now.player) round.advice() else round.reply())!!) }
            assertNotNull("${round.aim}", last)
        }
        // It takes a queen that was left, and it does not leave its own.
        val board = Chess.of("4k3/8/8/3q4/4Q3/8/8/4K3", player = false)
        assertEquals(36, think(board, 2, Random(1))!!.to)
        val round = BoardRound(Aim.GAME, Chess.of(CHESS_START, rights = 15), rival = Rival(2, 0))
        round.make(round.now.moves[0])
        round.make(round.reply()!!)
        assertEquals(2, round.made)
        round.undo(false)
        assertEquals(0, round.made)
    }

    @Test fun sudokuHasOneAnswerAndMarksMistakes() {
        for (level in Game.SUDOKU.levels) for (seed in 0..4) for (round in sudokuRounds(level, Random(seed))) {
            val grid = round.grid
            assertTrue(grid.groups.all { group -> group.map { round.full[it] }.toSet() == (1..grid.size).toSet() })
            assertEquals(1, grid.ways(round.clues))
            assertTrue(round.clues.count { it == 0 } >= if (grid.size == 9) 44 else if (grid.size == 6) 18 else 6)
            assertTrue(round.clashing.isEmpty())
            var last: Boolean? = null
            while (last == null) {
                val cell = round.next()
                round.choose(cell)
                last = round.write(round.full[cell])
            }
            assertEquals(true, last)
        }
        val round = sudokuRounds(Difficulty.BIG, Random(1))[1]
        val cell = round.clues.indexOf(0)
        val clash = round.grid.near(cell).first { round.clues[it] != 0 }
        round.choose(cell)
        round.write(round.clues[clash])
        assertTrue(cell in round.clashing && clash in round.clashing)
        round.undo()
        assertTrue(round.clashing.isEmpty())
        round.writing = true
        round.write(2)
        round.write(5)
        assertEquals(setOf(2, 5), round.small[cell])
        assertEquals(0, round.values[cell])
    }
}
