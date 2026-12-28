package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random

internal data class TriangleHint(val number: Int, val slot: Int, val compatible: Boolean)

/** Indices go clockwise from the apex. Each corner is both the end and the start of a side. */
internal class MagicTriangle(val span: Int, val scale: Int = 1, val shift: Int = 0) {
    val count = 3 * span
    val numbers = (1..count).map { it * scale + shift }
    val sides = List(3) { side -> (0..span).map { (side * span + it) % count } }
    val witness = when (span) {
        2 -> listOf(1, 5, 3, 4, 2, 6)
        3 -> listOf(1, 4, 9, 3, 5, 7, 2, 6, 8)
        else -> error("Unsupported side length")
    }.map { numbers[it - 1] }

    init {
        require(scale in 1..3 && shift in 0..5 && solved(witness))
    }

    fun totals(slots: List<Int>) = sides.map { side -> side.sumOf { slots[it] } }

    fun solved(slots: List<Int>) = slots.size == count && slots.sorted() == numbers &&
        totals(slots).distinct().size == 1

    /** Search the corners first. They contribute twice, fixing the common total
     * before we try the middle positions. A zero represents an empty socket. */
    fun completion(slots: List<Int>): List<Int>? {
        val used = slots.filter { it != 0 }
        if (slots.size != count || used.any { it !in numbers } || used.distinct().size != used.size) return null
        if (slots.indices.all { slots[it] == 0 || slots[it] == witness[it] }) return witness
        val work = slots.toIntArray()
        val corners = sides.map { it.first() }
        val order = corners + sides.flatMap { it.drop(1).dropLast(1) }
        val total = numbers.sum()
        fun search(depth: Int): Boolean {
            if (depth >= 3) {
                val combined = total + corners.sumOf { work[it] }
                if (combined % 3 != 0) return false
                val target = combined / 3
                for (side in sides) {
                    val sum = side.sumOf { work[it] }
                    if (side.all { work[it] != 0 }) {
                        if (sum != target) return false
                    } else if (sum >= target) return false
                }
            }
            if (depth == count) return true
            val index = order[depth]
            if (work[index] != 0) return search(depth + 1)
            for (value in numbers) if (value !in work) {
                work[index] = value
                if (search(depth + 1)) return true
                work[index] = 0
            }
            return false
        }
        return if (search(0)) work.toList() else null
    }

    fun hint(slots: List<Int>, selected: Int?): TriangleHint? {
        val fit = completion(slots)
        val example = fit ?: witness
        val different = slots.indices.filter { slots[it] != example[it] }
        val target = different.firstOrNull { example[it] == selected }
            ?: different.firstOrNull { slots[it] == 0 } ?: different.firstOrNull() ?: return null
        return TriangleHint(example[target], target, fit != null)
    }
}

internal fun magicTriangleRounds(level: Difficulty, random: Random): List<Challenge> {
    val span = if (level == Difficulty.TEEN) 3 else 2
    val original = 1 to 0
    val choices = (1..3).flatMap { scale -> (0..5).map { shift -> scale to shift } } - original
    return (listOf(original) + choices.shuffled(random).take(3)).map { (scale, shift) ->
        val triangle = MagicTriangle(span, scale, shift)
        MagicTriangleRound(triangle, triangle.numbers.shuffled(random))
    }
}
