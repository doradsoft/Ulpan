package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs

/** The pieces, in the order of their numbers on the board, which begin with 1. */
internal enum class Man(val picture: String, val reading: Reading, val price: Int) {
    PAWN("pawn", Reading("ה|רג|לי: צ|עד ק|די|מה, ו|או|כל ב|א|לכ|סון", "ha|ʁaɡ|lˈi tsˈa|ʔad ka|dˈi|ma ve|ʔo|χˈel ba|ʔa|laχ|sˈon"), 100),
    KNIGHT("knight", Reading("ה|פ|רש: שנ|יים י|שר ו|א|חד ה|צי|דה, ב|קפי|צה", "ha|pa|ʁˈaʃ ʃnˈa|jim ja|ʃˈaʁ ve|ʔe|χˈad ha|tsˈi|da bi|kfi|tsˈa"), 320),
    BISHOP("bishop", Reading("ה|רץ: ב|א|לכ|סון, כ|מה ש|רו|צים", "ha|ʁˈats ba|ʔa|laχ|sˈon kˈa|ma ʃe|ʁo|tsˈim"), 330),
    ROOK("rook", Reading("ה|צ|רי|ח: י|שר, כ|מה ש|רו|צים", "ha|tsa|ʁˈi|aχ ja|ʃˈaʁ kˈa|ma ʃe|ʁo|tsˈim"), 500),
    QUEEN("queen", Reading("ה|מל|כה: י|שר או ב|א|לכ|סון, כ|מה ש|רו|צים", "ha|mal|kˈa ja|ʃˈaʁ ʔˈo ba|ʔa|laχ|sˈon kˈa|ma ʃe|ʁo|tsˈim"), 900),
    KING("king", Reading("ה|מ|לך: צ|עד א|חד ל|כל כי|וון", "ha|mˈe|leχ tsˈa|ʔad ʔe|χˈad le|χˈol ki|vˈun"), 0),
    ;

    val number get() = ordinal + 1
}

private val straight = listOf(0 to 1, 1 to 0, 0 to -1, -1 to 0)
private val slanted = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
private val jumps = listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)

/**
 * Chess with all its rules: castling, a pawn that is taken while it passes, promotion, check, mate and draws. [rights] has a bit for every castling
 * that is still allowed: of the player to the right and to the left, and then of the other side. A pawn can be taken on [passing]. [quiet] counts
 * moves without a pawn and without a capture. In a [race] there are only pawns, and the first one at the end wins. Keep in sync with SwiftUI.
 */
internal class Chess(override val cells: IntArray, override val player: Boolean = true, val rights: Int = 0, val passing: Int = -1, val quiet: Int = 0, val race: Boolean = false) : Position {
    override val side get() = 8
    override val mustTake get() = false
    private val own = if (player) 1 else -1

    private fun find(piece: Int) = cells.indexOf(piece)

    /** Whether the pieces of [by], 1 or -1, reach a square. */
    private fun reached(square: Int, by: Int): Boolean {
        val x = square % 8
        val y = square / 8
        fun at(a: Int, b: Int) = if (a in 0..7 && b in 0..7) cells[b * 8 + a] * by else 0
        // A pawn comes from below when it goes up.
        if (at(x - 1, y + by) == 1 || at(x + 1, y + by) == 1) return true
        if (jumps.any { (a, b) -> at(x + a, y + b) == Man.KNIGHT.number }) return true
        for ((i, way) in (straight + slanted).withIndex()) {
            var step = 1
            while (true) {
                val a = x + way.first * step
                val b = y + way.second * step
                if (a !in 0..7 || b !in 0..7) break
                val piece = at(a, b)
                if (piece != 0) {
                    if (piece == Man.QUEEN.number || piece == (if (i < 4) Man.ROOK else Man.BISHOP).number || step == 1 && piece == Man.KING.number) return true
                    break
                }
                step++
            }
        }
        return false
    }

    /** The square of the king whose turn it is, when it is attacked. */
    val check: Int? get() = find(Man.KING.number * own).takeIf { it >= 0 && reached(it, -own) }

    private fun steps(): List<Move> = buildList {
        for (from in cells.indices) {
            val piece = cells[from] * own
            if (piece <= 0) continue
            val x = from % 8
            val y = from / 8
            fun go(a: Int, b: Int): Boolean {
                if (a !in 0..7 || b !in 0..7) return false
                val to = b * 8 + a
                val there = cells[to] * own
                if (there <= 0) add(Move(from, to, if (there < 0) to else -1))
                return there == 0
            }
            when (Man.entries[piece - 1]) {
                Man.PAWN -> {
                    val last = if (player) 0 else 7
                    fun walk(to: Int, taken: Int) {
                        if (to / 8 != last) add(Move(from, to, taken)) else for (man in if (race) listOf(Man.QUEEN) else listOf(Man.QUEEN, Man.ROOK, Man.BISHOP, Man.KNIGHT)) add(Move(from, to, taken, man.number * own))
                    }
                    val ahead = from - 8 * own
                    if (ahead in 0..63 && cells[ahead] == 0) {
                        walk(ahead, -1)
                        if (y == (if (player) 6 else 1) && cells[ahead - 8 * own] == 0) add(Move(from, ahead - 8 * own))
                    }
                    for (a in listOf(x - 1, x + 1)) if (a in 0..7 && ahead in 0..63) {
                        val to = ahead - x + a
                        if (cells[to] * own < 0) walk(to, to) else if (to == passing) add(Move(from, to, to + 8 * own))
                    }
                }
                Man.KNIGHT -> for ((a, b) in jumps) go(x + a, y + b)
                Man.KING -> {
                    for ((a, b) in straight + slanted) go(x + a, y + b)
                    val shift = if (player) 0 else 2
                    val home = if (player) 60 else 4
                    if (from == home && !reached(home, -own)) {
                        if (rights shr shift and 1 == 1 && cells[home + 1] == 0 && cells[home + 2] == 0 && !reached(home + 1, -own)) add(Move(home, home + 2))
                        if (rights shr shift and 2 == 2 && cells[home - 1] == 0 && cells[home - 2] == 0 && cells[home - 3] == 0 && !reached(home - 1, -own)) add(Move(home, home - 2))
                    }
                }
                else -> for ((a, b) in if (piece == Man.ROOK.number) straight else if (piece == Man.BISHOP.number) slanted else straight + slanted) {
                    var step = 1
                    while (go(x + a * step, y + b * step)) step++
                }
            }
        }
    }

    private fun apply(move: Move): Chess {
        val next = cells.copyOf()
        val piece = next[move.from]
        if (move.taken >= 0) next[move.taken] = 0
        next[move.from] = 0
        next[move.to] = if (move.becomes != 0) move.becomes else piece
        if (abs(piece) == Man.KING.number && abs(move.to - move.from) == 2) {
            val right = move.to > move.from
            next[if (right) move.to - 1 else move.to + 1] = next[if (right) move.to + 1 else move.to - 2]
            next[if (right) move.to + 1 else move.to - 2] = 0
        }
        var left = rights
        for (square in listOf(move.from, move.to)) left = left and when (square) {
            60 -> 12
            63 -> 14
            56 -> 13
            4 -> 3
            7 -> 11
            0 -> 7
            else -> 15
        }
        val pawn = abs(piece) == 1
        return Chess(next, !player, left, if (pawn && abs(move.to - move.from) == 16) (move.to + move.from) / 2 else -1, if (pawn || move.taken >= 0) 0 else quiet + 1, race)
    }

    override val moves: List<Move> by lazy { if (find(Man.KING.number * own) < 0) steps() else steps().filter { move -> apply(move).let { !it.reached(it.find(Man.KING.number * own), -own) } } }

    override fun after(move: Move): Chess {
        val next = apply(move)
        // In a race, a side that cannot move lets the other one go on.
        return if (race && next.moves.isEmpty()) Chess(next.cells, player, race = true) else next
    }

    override val verdict: Int? get() {
        if (race) return if ((0..7).any { cells[it] > 0 }) 1 else if ((56..63).any { cells[it] < 0 }) -1 else if (moves.isEmpty()) 0 else null
        if (moves.isEmpty()) return if (check == null) 0 else -own
        val men = cells.filter { it != 0 && abs(it) != Man.KING.number }
        return if (quiet >= 100 || men.isEmpty() || men.size == 1 && abs(men[0]) in 2..3) 0 else null
    }

    override fun worth(): Int {
        var sum = 0
        for ((square, piece) in cells.withIndex()) if (piece != 0) {
            val sign = if (piece > 0) 1 else -1
            val x = square % 8
            // How far it went from its own side.
            val y = if (piece > 0) 7 - square / 8 else square / 8
            val middle = 7 - abs(2 * x - 7) + 7 - abs(2 * y - 7)
            sum += sign * when (abs(piece)) {
                1 -> 100 + if (race) y * y * 8 else y * 5 + (7 - abs(2 * x - 7)) * 2
                2, 3 -> Man.entries[abs(piece) - 1].price + middle * 4
                6 -> -y * 12
                else -> Man.entries[abs(piece) - 1].price + middle
            }
        }
        return sum
    }

    companion object {
        /** From the notation that chess players use, with capitals for the player. */
        fun of(text: String, player: Boolean = true, rights: Int = 0, race: Boolean = false): Chess {
            val cells = text.filter { it != '/' }.flatMap { sign ->
                if (sign.isDigit()) List(sign.digitToInt()) { 0 } else listOf(("PNBRQK".indexOf(sign.uppercaseChar()) + 1) * if (sign.isUpperCase()) 1 else -1)
            }
            return Chess(cells.toIntArray(), player, rights, race = race)
        }
    }
}

internal const val CHESS_START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR"

/** Boards with exactly one mate in one move. */
internal val matesInOne = listOf(
    "8/8/8/1p6/4Q3/8/k1K5/8", "8/8/8/1R6/1p6/4K2k/8/6R1", "8/5p2/8/8/1Q6/1K4B1/p7/3k4", "8/5p1K/2p5/8/8/8/2Q5/3N1k2", "5k2/5p2/8/4KN2/R7/8/5p2/8", "5K2/7R/8/1p6/8/5Q2/1r6/6k1",
    "5k2/R4p2/5P2/8/K7/4p3/8/8", "8/5K1k/3Q2p1/8/8/8/8/8", "7k/K4R2/8/5p2/8/2R5/8/8", "Q7/8/7p/8/6B1/2K1k3/3p4/8", "8/8/8/k1Kp4/2p5/8/2Q2N2/8", "8/1p6/8/7K/2R5/7k/6p1/4B3", "5k2/8/1p2K3/8/8/7Q/R2r4/8",
)

/** Boards with exactly one move that mates in two. */
internal val matesInTwo = listOf(
    "8/8/8/k7/3KQ3/8/8/8", "8/8/6k1/1K6/8/8/5R2/4R3", "8/7K/3B4/7k/2Q5/8/p7/8", "8/7K/4Q3/7k/8/2p5/8/5N2", "r7/3K4/5k2/1R1Q3p/8/8/8/8", "5k2/8/8/R2p4/2R5/8/K5Pp/8",
    "k7/8/7Q/K7/8/8/8/8", "3RR3/8/1K6/8/2k5/8/8/8", "8/8/4Q3/k2K4/2B5/8/p7/8", "4Q3/8/k7/8/1K6/2N3p1/8/8", "8/2K3p1/8/5rk1/8/5R2/2Q5/8",
)
