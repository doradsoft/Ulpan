package com.doradsoft.ulpan.sticks

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** A place for a stick, in units of one stick. */
internal data class Seg(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

/** The places on which sticks can lie, and what makes a set of sticks right. A set is a number with a bit for every place. */
internal interface Field {
    val places: Int

    /** Where every place is. In a tall room a long exercise takes two lines. */
    fun shape(tall: Boolean): List<Seg>

    /** Sticks that are always there. */
    fun fixed(tall: Boolean): List<Seg> = emptyList()
    fun right(sticks: Long): Boolean
}

internal fun bits(vararg places: Int) = places.fold(0L) { sum, place -> sum or (1L shl place) }

/** Places of a digit: top, upper right, lower right, bottom, lower left, upper left, middle. */
private val digits = listOf(bits(0, 1, 2, 3, 4, 5), bits(1, 2), bits(0, 1, 6, 4, 3), bits(0, 1, 6, 2, 3), bits(5, 6, 1, 2), bits(0, 5, 6, 2, 3), bits(0, 5, 6, 4, 3, 2), bits(0, 1, 2), bits(0, 1, 2, 3, 4, 5, 6), bits(0, 1, 2, 3, 5, 6))

/** Some write 6 without its top and 9 without its bottom. */
private val others = mapOf(bits(5, 6, 4, 3, 2) to 6, bits(0, 1, 2, 5, 6) to 9)
private val digitSegs = listOf(Seg(0f, 0f, 1f, 0f), Seg(1f, 0f, 1f, 1f), Seg(1f, 1f, 1f, 2f), Seg(0f, 2f, 1f, 2f), Seg(0f, 1f, 0f, 2f), Seg(0f, 0f, 0f, 1f), Seg(0f, 1f, 1f, 1f))
private const val GAP = 0.5f

/** An exercise with [lengths] digits in its two numbers and its result. The sign of a sum can lose a stick or get one. */
internal class Exercise(private val lengths: List<Int>, private val times: Boolean) : Field {
    private val all = lengths.sum()
    override val places = all * 7 + if (times) 0 else 2

    fun write(numbers: List<Int>, minus: Boolean): Long {
        val text = numbers.joinToString("")
        val sticks = text.foldIndexed(0L) { i, sum, digit -> sum or (digits[digit - '0'] shl i * 7) }
        return if (times) sticks else sticks or bits(all * 7) or if (minus) 0 else bits(all * 7 + 1)
    }

    /** The numbers that are written, or null when something else is there. */
    fun numbers(sticks: Long): List<Int>? {
        var from = 0
        return lengths.map { length ->
            val written = List(length) {
                val one = sticks shr (from + it) * 7 and 127L
                digits.indexOf(one).takeIf { it >= 0 } ?: others[one] ?: return null
            }
            from += length
            if (length > 1 && written[0] == 0) return null
            written.fold(0) { sum, digit -> sum * 10 + digit }
        }
    }

    /** Whether it can be read as an exercise, true or not. */
    fun legible(sticks: Long) = numbers(sticks) != null && (times || sticks shr all * 7 and 1 == 1L)

    override fun right(sticks: Long): Boolean {
        val (a, b, c) = numbers(sticks) ?: return false
        return legible(sticks) && c == if (times) a * b else if (sticks shr all * 7 + 1 and 1 == 1L) a + b else a - b
    }

    /** Where every digit begins, and then the sign and the equals sign. */
    private fun corners(tall: Boolean): List<Pair<Float, Float>> {
        val found = mutableListOf<Pair<Float, Float>>()
        var x = 0f
        fun number(length: Int, y: Float) = repeat(length) {
            found += x to y
            x += 1 + GAP
        }
        number(lengths[0], 0f)
        val sign = x to 0f
        x += 1 + GAP
        number(lengths[1], 0f)
        if (tall) x = (x - (lengths[2] + 1) * (1 + GAP)) / 2
        val line = if (tall) 2.9f else 0f
        val equals = x to line
        x += 1 + GAP
        number(lengths[2], line)
        return found + sign + equals
    }

    private fun Seg.at(corner: Pair<Float, Float>) = Seg(x1 + corner.first, y1 + corner.second, x2 + corner.first, y2 + corner.second)

    override fun shape(tall: Boolean): List<Seg> {
        val corners = corners(tall)
        return corners.take(all).flatMap { corner -> digitSegs.map { it.at(corner) } } + if (times) emptyList() else listOf(Seg(0f, 1f, 1f, 1f), Seg(0.5f, 0.5f, 0.5f, 1.5f)).map { it.at(corners[all]) }
    }

    override fun fixed(tall: Boolean): List<Seg> {
        val corners = corners(tall)
        val equals = listOf(Seg(0f, 0.8f, 1f, 0.8f), Seg(0f, 1.25f, 1f, 1.25f)).map { it.at(corners[all + 1]) }
        return equals + if (times) listOf(Seg(0.12f, 0.62f, 0.88f, 1.38f), Seg(0.88f, 0.62f, 0.12f, 1.38f)).map { it.at(corners[all]) } else emptyList()
    }
}

/** A net of squares or of triangles. It is right when there are exactly [want] of them, large and small, and no stick is left over. */
internal class Net(val triangles: Boolean, val want: Int, private val segs: List<Seg>, val faces: List<Long>, val outlines: List<List<Pair<Float, Float>>>) : Field {
    override val places = segs.size
    override fun shape(tall: Boolean) = segs
    override fun right(sticks: Long) = clean(sticks) == want
    fun whole(sticks: Long) = faces.filter { it and sticks == it }

    /** How many there are, or zero when a stick belongs to none of them. */
    fun clean(sticks: Long) = whole(sticks).let { found -> if (found.fold(0L, Long::or) == sticks) found.size else 0 }
    fun wanting(count: Int) = Net(triangles, count, segs, faces, outlines)
}

private class Weaver {
    val segs = mutableListOf<Seg>()
    private val known = mutableMapOf<Set<Pair<Float, Float>>, Int>()

    fun place(a: Pair<Float, Float>, b: Pair<Float, Float>) = known.getOrPut(setOf(a, b)) {
        segs += Seg(a.first, a.second, b.first, b.second)
        segs.size - 1
    }

    /** The sticks along a closed way. */
    fun around(points: List<Pair<Float, Float>>) = points.indices.fold(0L) { sum, i -> sum or bits(place(points[i], points[(i + 1) % points.size])) }
}

internal fun squares(wide: Int, high: Int): Net {
    val weaver = Weaver()
    val ways = (1..minOf(wide, high)).flatMap { side -> (0..high - side).flatMap { y -> (0..wide - side).map { x ->
        fun at(right: Int, down: Int) = (x + right).toFloat() to (y + down).toFloat()
        List(side) { at(it, 0) } + List(side) { at(side, it) } + List(side) { at(side - it, side) } + List(side) { at(0, side - it) }
    } } }
    val faces = ways.map(weaver::around)
    return Net(false, 0, weaver.segs, faces, ways)
}

internal fun triangles(rows: Int): Net {
    val weaver = Weaver()
    fun at(row: Int, place: Int) = (rows - row) / 2f + place to row * 0.866f
    val up = (1..rows).flatMap { side -> (0..rows - side).flatMap { row -> (0..row).map { place ->
        List(side) { at(row + it, place + it) } + List(side) { at(row + side, place + side - it) } + List(side) { at(row + side - it, place) }
    } } }
    val down = (1 until rows).flatMap { row -> (0 until row).map { place -> listOf(at(row, place), at(row, place + 1), at(row + 1, place + 1)) } }
    val faces = (up + down).map(weaver::around)
    return Net(true, 0, weaver.segs, faces, up + down)
}

/** A fish of eight sticks that swims to the left, on a net that stands on its corner. It is right when it swims to the right. */
internal class Fish : Field {
    private val edges = (-1..2).flatMap { y -> (-1..2).flatMap { x -> listOfNotNull(if (x < 2) listOf(x to y, x + 1 to y) else null, if (y < 2) listOf(x to y, x to y + 1) else null) } }
    override val places = edges.size
    private val body = listOf(listOf(0 to 0, 1 to 0), listOf(0 to 0, 0 to 1), listOf(1 to 0, 1 to 1), listOf(0 to 1, 1 to 1), listOf(1 to 1, 2 to 1), listOf(1 to 1, 1 to 2), listOf(1 to 0, 2 to 0), listOf(0 to 1, 0 to 2))
    val start = sticks(body)

    /** The nose of the turned fish, and its sticks. */
    private val turned = (-1..3).flatMap { x -> (-1..3).map { y -> (x to y) to body.map { edge -> edge.map { x - it.first to y - it.second } } } }
        .filter { (_, fish) -> fish.all { edge -> edges.any { it.toSet() == edge.toSet() } } }.associate { (nose, fish) -> sticks(fish) to nose }
    val goal = turned.keys.minBy { (start and it.inv()).countOneBits() }

    private fun sticks(fish: List<List<Pair<Int, Int>>>) = fish.fold(0L) { sum, edge -> sum or bits(edges.indexOfFirst { it.toSet() == edge.toSet() }) }
    private fun at(point: Pair<Float, Float>) = (point.first + point.second) * 0.7071f to (point.first - point.second) * 0.7071f

    override fun shape(tall: Boolean) = edges.map { (a, b) ->
        val from = at(a.first.toFloat() to a.second.toFloat())
        val to = at(b.first.toFloat() to b.second.toFloat())
        Seg(from.first, from.second, to.first, to.second)
    }

    override fun right(sticks: Long) = sticks in turned

    /** The corners of its body, from the nose, for a fish that is ready. */
    fun scales(sticks: Long) = turned[sticks]?.let { (x, y) -> listOf(x to y, x - 1 to y, x - 1 to y - 1, x to y - 1).map { at(it.first.toFloat() to it.second.toFloat()) } }
}

/** What to do with [moves] sticks, and one way to do it. */
internal class Task(val field: Field, val start: Long, val goal: Long, val moves: Int, val removes: Boolean = false)

internal fun stickRounds(level: Difficulty, random: Random): List<Challenge> {
    /** A true exercise from which sticks were moved, so that it can still be read and is not true any more. */
    fun exercise(moves: Int, times: Boolean, signs: Boolean, draw: () -> Triple<Int, Int, Int>): Task = generateSequence { }.firstNotNullOf {
        val (a, b, c) = draw()
        val field = Exercise(listOf(a, b, c).map { "$it".length }, times)
        val goal = field.write(listOf(a, b, c), !times && a + b != c)
        val last = if (signs) field.places else field.places - if (times) 0 else 2
        fun next(sticks: Long) = (0 until last).filter { sticks shr it and 1 == 1L }.flatMap { from -> (0 until last).filter { sticks shr it and 1 == 0L }.map { sticks xor bits(from, it) } }
        val near = next(goal)
        val far = if (moves == 1) near else near.shuffled(random).take(12).flatMap(::next).filter { (goal and it.inv()).countOneBits() == 2 }
        far.filter { field.legible(it) && !field.right(it) && (moves == 1 || next(it).none(field::right)) }.randomOrNull(random)?.let { Task(field, it, goal, moves) }
    }

    fun sum(top: Int, minus: Boolean): Triple<Int, Int, Int> {
        val b = random.nextInt(1, top)
        val c = random.nextInt(if (minus) 0 else b, top + 1)
        return if (minus) Triple(b + c, b, c).takeIf { it.first <= top } ?: sum(top, true) else Triple(c - b, b, c)
    }

    /** Two nets without spare sticks, one of which becomes the other. */
    fun nets(net: Net, moves: Int, removes: Boolean, from: IntRange, to: IntRange): Task {
        val small = net.faces.filter { it.countOneBits() == if (net.triangles) 3 else 4 }
        val drawn = List(500) { small.shuffled(random).take(random.nextInt(2, 8)).fold(0L, Long::or) }.distinct()
        val starts = drawn.filter { net.clean(it) in from }
        val goals = drawn.filter { net.clean(it) in to }
        for (start in starts) for (goal in goals) {
            val away = (start and goal.inv()).countOneBits()
            if (away == moves && goal and start.inv() == 0L == removes && (removes || goal.countOneBits() == start.countOneBits()) && net.clean(start) != net.clean(goal)) return Task(net.wanting(net.clean(goal)), start, goal, moves, removes)
        }
        return nets(net, moves, removes, from, to)
    }

    /** Whole squares, one stick of which went astray. */
    fun astray(): Task = generateSequence { }.firstNotNullOf {
        val net = squares(3, 2)
        val goal = net.faces.filter { it.countOneBits() == 4 }.shuffled(random).take(2).fold(0L, Long::or)
        val from = (0 until net.places).filter { goal shr it and 1 == 1L }.random(random)
        val to = (0 until net.places).filter { goal shr it and 1 == 0L }.random(random)
        Task(net.wanting(net.clean(goal)), goal xor bits(from, to), goal, 1).takeIf { net.clean(goal) == 2 && !it.field.right(it.start) }
    }

    return when (level) {
        Difficulty.BIG -> listOf(
            exercise(1, false, true) { sum(9, random.nextBoolean()) }, nets(squares(3, 3), 2, true, 4..6, 2..5),
            exercise(1, false, true) { sum(29, random.nextBoolean()) }, nets(triangles(3), 2, false, 3..6, 3..6),
        )
        Difficulty.TEEN -> listOf(
            exercise(2, false, true) { sum(49, random.nextBoolean()) }, nets(squares(3, 3), 3, false, 3..6, 3..6),
            exercise(2, true, true) { random.nextInt(2, 10).let { a -> random.nextInt(2, 10).let { b -> Triple(a, b, a * b) } } }, Fish().let { Task(it, it.start, it.goal, 3) },
        )
        else -> listOf(exercise(1, false, false) { sum(9, false) }, astray(), exercise(1, false, false) { sum(9, true) })
    }.map(::StickRound)
}
