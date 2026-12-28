package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random

internal data class PyramidStep(val target: Int, val first: Int, val second: Int, val subtract: Boolean) {
    fun derive(a: Int, b: Int) = if (subtract) a - b else a + b
}

internal data class Bricks(val top: Int, val left: Int, val right: Int) {
    fun step(known: Set<Int>): PyramidStep? = when {
        top !in known && left in known && right in known -> PyramidStep(top, left, right, false)
        top in known && left !in known && right in known -> PyramidStep(left, top, right, true)
        top in known && left in known && right !in known -> PyramidStep(right, top, left, true)
        else -> null
    }
}

internal fun pyramidOffset(row: Int) = row * (row + 1) / 2

internal class PyramidShape(val rows: Int) {
    val size = pyramidOffset(rows)
    val base = pyramidOffset(rows - 1)
    val triples = buildList {
        for (row in rows - 2 downTo 0) for (x in 0..row) {
            val left = pyramidOffset(row + 1) + x
            add(Bricks(pyramidOffset(row) + x, left, left + 1))
        }
    }

    fun next(known: Set<Int>, preferred: Int? = null): PyramidStep? {
        var first: PyramidStep? = null
        for (triple in triples) {
            val step = triple.step(known) ?: continue
            if (preferred == null || preferred == step.target) return step
            if (first == null) first = step
        }
        return first
    }

    fun recoverable(given: Set<Int>): Boolean {
        val known = given.toMutableSet()
        while (known.size < size) known.add(next(known)?.target ?: return false)
        return true
    }

    fun givens(random: Random): Set<Int> {
        val bottom = (base until size).toSet()
        if (rows == 3) return bottom
        // A hidden bottom cell can only be deduced by subtraction. Also reserve
        // a hidden middle brick, independently of the shuffle.
        val missing = bottom.random(random)
        val middle = random.nextInt(1, pyramidOffset(rows - 2))
        val eligible = (0 until size).filter { it != missing && it != middle }
        repeat(20) {
            val candidate = eligible.shuffled(random).take(rows).toSet()
            if (recoverable(candidate)) return candidate
        }
        // One parent of the missing bottom brick and the rest of the base always suffice.
        val parent = pyramidOffset(rows - 2) + minOf(missing - base, rows - 2)
        return bottom - missing + parent
    }
}

internal fun sumPyramidRounds(level: Difficulty, random: Random): List<Challenge> {
    val (rows, limit) = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> 3 to 4
        Difficulty.BIG -> 4 to 9
        Difficulty.TEEN -> 5 to 15
    }
    val shape = PyramidShape(rows)
    val used = sortedSetOf<Int>()
    val capacity = (1..rows).fold(1) { total, _ -> total * limit }
    return List(4) {
        // Draw without replacement from all possible bases without building a 15^5 list.
        var rank = random.nextInt(capacity - used.size)
        for (taken in used) if (rank >= taken) rank++
        used.add(rank)
        val values = MutableList(shape.size) { 0 }
        for (cell in shape.base until shape.size) {
            values[cell] = rank % limit + 1
            rank /= limit
        }
        for ((top, left, right) in shape.triples) values[top] = values[left] + values[right]
        SumPyramidRound(shape, values, shape.givens(random))
    }
}
