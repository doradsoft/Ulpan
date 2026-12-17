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
abstract class MatchingGame<T>(items: List<T>, val boardSize: Int) {
    private val items = items.toList()
    val total = items.size

    init {
        require(boardSize > 0) { "Board size must be positive" }
        require(items.isNotEmpty()) { "At least one pair is required" }
        require(items.toSet().size == total) { "Each pair needs a unique key" }
    }

    val pages = 1 + (total - 1) / boardSize

    private fun offset(state: MatchState): Int {
        require(state.page in 0 until pages)
        return state.page * boardSize
    }

    private fun size(state: MatchState) = minOf(boardSize, total - offset(state))

    fun first(state: MatchState): List<T> =
        items.shuffled(Random(state.seed)).drop(offset(state)).take(boardSize)

    // Map each second-side slot back to its partner on the first side.
    private fun secondOrder(state: MatchState): List<Int> {
        val slots = (0 until size(state)).toList()
        val shuffled = slots.shuffled(Random(state.seed + state.page + 1))
        return if (shuffled == slots) slots.reversed() else shuffled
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
        else -> MatchState()
    }
}
