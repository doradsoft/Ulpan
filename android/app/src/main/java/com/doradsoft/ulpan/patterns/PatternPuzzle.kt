package com.doradsoft.ulpan.patterns

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random

internal data class PatternPuzzle(
    val family: String,
    val columns: Int,
    val source: String,
    val clue: String,
    val cells: List<Int>,
    val hole: Int,
    val choices: List<Int>,
) {
    val answer get() = cells[hole]
    val odd get() = columns == 0
    val rows get() = if (odd) 0 else cells.size / columns
    val layout get() = if (odd) (choices + answer).sorted() else cells + hole

    fun matches(index: Int) = choices.getOrNull(index)?.let { it == answer }
}

internal class PatternDeck(lines: Sequence<String>, private val level: Difficulty) {
    private val byFamily = linkedMapOf<String, MutableList<PatternPuzzle>>()

    init {
        var header = emptyList<String>()
        for (line in lines) {
            if (line.startsWith('@')) {
                header = line.drop(1).split('|')
            } else if (line.isNotBlank() && level.ordinal.toString() in header[1]) {
                val (family, _, cols, source, clue) = header
                val (given, pool) = line.split('/')
                val slots = given.split(' ')
                val puzzle = PatternPuzzle(
                    family, cols.toInt(), source, clue, slots.map { it.removePrefix("?").toInt() },
                    slots.indexOfFirst { it.startsWith('?') }, pool.split(' ').map(String::toInt),
                )
                byFamily.getOrPut(family) { mutableListOf() }.add(puzzle)
            }
        }
    }

    fun deal(random: Random): List<PatternPuzzle> {
        // Sample distinct families first. Repeated families still draw without replacement.
        val decks = byFamily.mapValues { entry ->
            entry.value.shuffled(random).distinctBy { it.layout }.toMutableList()
        }
        val order = mutableListOf<String>()
        return List(5) {
            if (order.isEmpty()) order += decks.keys.shuffled(random)
            val deck = decks.getValue(order.removeAt(order.lastIndex))
            val row = deck.removeAt(deck.lastIndex)
            val count = if (level == Difficulty.LITTLE && !row.odd) 3 else 4
            val distractors = row.choices.shuffled(random).take(count - 1)
            row.copy(choices = (distractors + row.answer).shuffled(random))
        }
    }
}
