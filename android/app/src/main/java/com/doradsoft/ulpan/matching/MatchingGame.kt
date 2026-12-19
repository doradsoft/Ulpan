package com.doradsoft.ulpan.matching

import java.io.Serializable
import kotlin.random.Random

/** Selections are local to each side. A completed pair is recorded by its first-side slot. */
data class MatchState(
    val seed: Int = Random.nextInt(),
    val page: Int = 0,
    val matched: Set<Int> = emptySet(),
    val first: Int? = null,
    val second: Int? = null,
) : Serializable {
    // Correct pairs are cleared immediately.
    val mismatch get() = first != null && second != null
}

/** Each distinct item identifies one pair. The two sides can display it differently. */
abstract class MatchingGame<T> private constructor(
    items: List<T>, val boardSize: Int, private val boards: List<List<T>>?,
) {
    constructor(items: List<T>, boardSize: Int) : this(items, boardSize, null)

    // Keep questions with different interpretations on separate boards. For example,
    // two different counting questions can have the same answer on different pages.
    constructor(boards: List<List<T>>) : this(boards.flatten(), boards.maxOfOrNull { it.size } ?: 0,
        boards.map { it.toList() })

    private val items = items.toList()
    val total = items.size

    init {
        require(boardSize > 0) { "Board size must be positive" }
        require(items.isNotEmpty()) { "At least one pair is required" }
        require((boards ?: listOf(items)).all { it.isNotEmpty() && it.distinct().size == it.size }) {
            "Every board needs distinct pairs"
        }
    }

    val pages = boards?.size ?: (1 + (total - 1) / boardSize)

    private fun offset(state: MatchState): Int {
        require(state.page in 0 until pages)
        return boards?.take(state.page)?.sumOf { it.size } ?: (state.page * boardSize)
    }

    private fun size(state: MatchState) = boards?.get(state.page)?.size ?: minOf(boardSize, total - offset(state))

    // Deal every page from one shuffled deck, including after activity recreation.
    fun first(state: MatchState): List<T> =
        boards?.get(state.page)?.shuffled(Random(state.seed + state.page))
            ?: items.shuffled(Random(state.seed)).drop(offset(state)).take(boardSize)

    // Map each second-side slot back to its partner on the first side.
    private fun secondOrder(state: MatchState): List<Int> {
        val slots = List(size(state)) { it }
        // With two choices, always crossing the lines gives away the answer.
        if (slots.size <= 2) return slots.shuffled(Random(state.seed.inv() + state.page))

        // Recreate each page's pattern from a separate stream, skipping the identity and repeats.
        val random = Random(state.seed.inv())
        var previous = emptyList<Int>()
        repeat(state.page + 1) {
            var order: List<Int>
            do {
                order = slots.shuffled(random)
            } while (order == slots || order == previous)
            previous = order
        }
        return previous
    }

    fun second(state: MatchState): List<T> {
        val board = first(state)
        return secondOrder(state).map { board[it] }
    }

    fun pickFirst(state: MatchState, slot: Int) = pick(state, slot, isFirst = true)
    fun pickSecond(state: MatchState, slot: Int) = pick(state, slot, isFirst = false)

    private fun pick(state: MatchState, slot: Int, isFirst: Boolean): MatchState {
        val order = secondOrder(state)
        if (slot !in order.indices) return state
        val pair = if (isFirst) slot else order[slot]
        if (pair in state.matched) return state

        val attempt = if (state.mismatch) state.copy(first = null, second = null) else state
        val next = if (isFirst) attempt.copy(first = slot) else attempt.copy(second = slot)
        return if (next.first != null && next.second != null && next.first == order[next.second]) {
            state.copy(matched = state.matched + pair, first = null, second = null)
        } else next
    }

    fun matchedCount(state: MatchState) = offset(state) + state.matched.size
    fun solved(state: MatchState) = state.matched.size == size(state)

    fun advance(state: MatchState) = when {
        !solved(state) -> state
        state.page + 1 < pages -> MatchState(seed = state.seed, page = state.page + 1)
        else -> replay(state)
    }

    private fun replay(state: MatchState): MatchState {
        if (total == 1) return MatchState()
        val opening = first(MatchState(seed = state.seed))
        val last = first(state).toSet()
        val pattern = secondOrder(state)
        return generateSequence { MatchState() }.first { next ->
            if (pattern.size > 2 && secondOrder(next) == pattern) return@first false
            val board = first(next)
            when {
                boards != null -> opening.size == 1 || board != opening
                pages == 1 -> board != opening && second(next) != second(state)
                boardSize == 1 -> board != opening
                else -> board.toSet() != opening.toSet() && board.toSet() != last
            }
        }
    }
}
