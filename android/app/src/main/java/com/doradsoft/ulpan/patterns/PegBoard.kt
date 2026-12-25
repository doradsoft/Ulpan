package com.doradsoft.ulpan.patterns

import kotlin.random.Random

internal data class Square(val col: Int, val row: Int) {
    fun inBounds(): Boolean = col in 0..7 && row in 0..7
}

/** מחשבת: a classic board of 33 holes. A deal is made by jumping backwards, so that it can always be solved. */
internal data class PegJump(val from: Square, val over: Square, val to: Square)

internal object PegBoard {
    fun isValidHole(col: Int, row: Int): Boolean {
        if (col !in 0..6 || row !in 0..6) return false
        val inCorner = (col < 2 || col > 4) && (row < 2 || row > 4)
        return !inCorner
    }

    val allHoles: List<Square> = buildList {
        for (r in 0..6) for (c in 0..6) if (isValidHole(c, r)) add(Square(c, r))
    }

    fun validJumps(pegs: Set<Square>): List<PegJump> {
        val result = mutableListOf<PegJump>()
        for (from in pegs) {
            for ((dc, dr) in listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)) {
                val over = Square(from.col + dc, from.row + dr)
                val to = Square(from.col + dc * 2, from.row + dr * 2)
                if (isValidHole(to.col, to.row) && over in pegs && to !in pegs) {
                    result += PegJump(from, over, to)
                }
            }
        }
        return result
    }

    /** Generates a guaranteed-solvable Peg Solitaire puzzle by reverse-jumping from 1 peg. */
    fun generate(targetPegs: Int, random: Random): Pair<Set<Square>, List<PegJump>> {
        val pegs = linkedSetOf(Square(3, 3))
        val solutionReverse = mutableListOf<PegJump>()
        var attempts = 0
        while (pegs.size < targetPegs && attempts < 200) {
            attempts++
            val candidates = mutableListOf<PegJump>()
            for (land in pegs) {
                for ((dc, dr) in listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)) {
                    val over = Square(land.col + dc, land.row + dr)
                    val from = Square(land.col + dc * 2, land.row + dr * 2)
                    if (isValidHole(over.col, over.row) && isValidHole(from.col, from.row) &&
                        over !in pegs && from !in pegs
                    ) {
                        candidates += PegJump(from, over, land)
                    }
                }
            }
            if (candidates.isEmpty()) break
            val chosen = candidates[random.nextInt(candidates.size)]
            pegs.remove(chosen.to)
            pegs.add(chosen.from)
            pegs.add(chosen.over)
            solutionReverse += chosen
        }
        return pegs.toSet() to solutionReverse.reversed()
    }
}
