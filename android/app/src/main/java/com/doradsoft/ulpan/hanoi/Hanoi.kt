package com.doradsoft.ulpan.hanoi

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.puzzles.back
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import kotlin.math.abs
import kotlin.random.Random

/** From the smallest to the largest. */
internal enum class Ring(val reading: Reading, val color: Color) {
    RED(Reading("ט|ב|עת א|דו|מה", "ta|bˈa|ʔat ʔa|du|mˈa"), Color(0xFFE5533D)),
    YELLOW(Reading("ט|ב|עת צ|הו|בה", "ta|bˈa|ʔat tse|hu|bˈa"), Color(0xFFF5B833)),
    GREEN(Reading("ט|ב|עת י|רו|קה", "ta|bˈa|ʔat je|ʁu|kˈa"), Color(0xFF55B56A)),
    BLUE(Reading("ט|ב|עת כחו|לה", "ta|bˈa|ʔat kχu|lˈa"), Color(0xFF3F8FD6)),
    PURPLE(Reading("ט|ב|עת סגו|לה", "ta|bˈa|ʔat sɡu|lˈa"), Color(0xFF9566C9)),
}

internal const val PEGS = 3

/**
 * Rings on three pegs, and the peg on which the whole tower should stand. [start] says on which peg each ring is, from the smallest.
 * With [neighbors] a ring moves only to the next peg. Keep everything here in sync with SwiftUI.
 */
internal class Towers(val start: List<Int>, val goal: Int, val neighbors: Boolean = false) {
    private val left = distances()

    /** The fewest moves from the start. */
    val best get() = left(start)

    private fun code(at: List<Int>) = at.fold(0) { sum, peg -> sum * PEGS + peg }
    fun left(at: List<Int>) = left[code(at)]
    fun top(at: List<Int>, peg: Int) = at.indexOf(peg).takeIf { it >= 0 }

    /** Every place that is one move away: the ring, and where everything is after it. */
    fun moves(at: List<Int>) = (0 until PEGS).mapNotNull { top(at, it) }.flatMap { ring ->
        (0 until PEGS).filter { may(at, ring, it) }.map { peg -> ring to at.toMutableList().also { it[ring] = peg } }
    }

    fun may(at: List<Int>, ring: Int, peg: Int) = peg != at[ring] && (top(at, peg) ?: Int.MAX_VALUE) > ring && near(at[ring], peg)
    fun near(from: Int, to: Int) = !neighbors || abs(from - to) <= 1

    /** Every move can be made back, so the way is counted from the finished tower. */
    private fun distances(): IntArray {
        var size = 1
        repeat(start.size) { size *= PEGS }
        val found = IntArray(size) { -1 }
        var edge = listOf(List(start.size) { goal })
        var steps = 0
        found[code(edge[0])] = 0
        while (edge.isNotEmpty()) {
            steps++
            edge = edge.flatMap(::moves).map { it.second }.filter { place -> (found[code(place)] < 0).also { if (it) found[code(place)] = steps } }
        }
        return found
    }
}

internal fun hanoiRounds(level: Difficulty, random: Random): List<Challenge> {
    /** Rings that are scattered, so that the way is as long as it should be. */
    fun scattered(rings: Int, way: IntRange, neighbors: Boolean = false) =
        generateSequence { Towers(List(rings) { random.nextInt(PEGS) }, random.nextInt(PEGS), neighbors) }.first { it.best in way }

    fun tower(rings: Int): Towers {
        val pegs = (0 until PEGS).shuffled(random)
        return Towers(List(rings) { pegs[0] }, pegs[1])
    }
    return when (level) {
        Difficulty.BABY -> listOf(scattered(2, 2..3), scattered(3, 2..4), scattered(3, 4..6))
        Difficulty.LITTLE -> listOf(scattered(3, 4..6), tower(3), scattered(4, 6..8))
        Difficulty.BIG -> listOf(scattered(4, 8..12), tower(4), scattered(5, 9..14))
        Difficulty.TEEN -> listOf(scattered(3, 12..20, true), tower(5), scattered(5, 18..28))
    }.map(::HanoiRound)
}
