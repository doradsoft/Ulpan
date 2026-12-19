package com.doradsoft.ulpan.matching

import kotlin.random.Random

/** A destination can represent one partner (a plate) or a whole group of partners (an ark compartment). */
internal abstract class DropMatchingGame<T : Any, D : Any>(
    items: List<T>, random: Random, private val destination: (T) -> D,
) : MatchingGame<T>(items, items.size) {
    val start = MatchState(seed = random.nextInt())
    val pieces = first(start)
    private val partners = second(start)
    val targets = partners.map(destination).distinct()

    fun contents(state: MatchState, target: Int): List<T> =
        state.matched.map { pieces[it] }.filter { destination(it) == targets[target] }

    fun accepts(piece: Int, target: Int) =
        piece in pieces.indices && target in targets.indices && destination(pieces[piece]) == targets[target]

    fun drop(state: MatchState, piece: Int, target: Int): MatchState {
        if (piece in state.matched || !accepts(piece, target)) return state
        // Even a shared target consumes only the partner of the item just dropped.
        val selected = pickFirst(state, piece)
        return pickSecond(selected, partners.indexOf(pieces[piece]))
    }
}
