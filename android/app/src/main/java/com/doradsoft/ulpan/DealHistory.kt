package com.doradsoft.ulpan

import kotlin.random.Random

/** Keeps recent deal signatures per game/level so relaunches and replays feel fresh. */
internal object DealHistory {
    private const val MAX_RECENT = 3
    private data class Signature(val opening: String, val deal: String)
    private val recent = HashMap<String, ArrayDeque<Signature>>()
    private val recentGames = ArrayDeque<Game>()

    @Synchronized
    fun <T> dealFresh(
        key: String,
        attempts: Int = 12,
        signature: (T) -> String,
        opening: ((T) -> String)? = null,
        build: (Int) -> T,
    ): Pair<Int, T> {
        val history = recent.getOrPut(key) { ArrayDeque() }
        fun identify(candidate: T): Signature {
            val deal = signature(candidate)
            return Signature(opening?.invoke(candidate) ?: deal, deal)
        }
        // First choose a new opener, then the least recently seen one. If the start
        // is fixed, the rest of the deal breaks ties. Zero is an entirely new deal.
        fun rank(sig: Signature): Int {
            val start = history.indexOfLast { it.opening == sig.opening } + 1
            val full = history.indexOfLast { it.deal == sig.deal } + 1
            return start * (MAX_RECENT + 1) + full
        }
        var bestSeed = Random.nextInt()
        var best = build(bestSeed)
        var bestSig = identify(best)
        var bestRank = rank(bestSig)
        for (attempt in 1 until attempts) {
            if (bestRank == 0) break
            val seed = Random.nextInt()
            val candidate = build(seed)
            val sig = identify(candidate)
            val priority = rank(sig)
            if (priority < bestRank) {
                bestRank = priority
                bestSeed = seed
                best = candidate
                bestSig = sig
            }
        }
        history.remove(bestSig)
        history.addLast(bestSig)
        while (history.size > MAX_RECENT) history.removeFirst()
        return bestSeed to best
    }

    @Synchronized
    fun pickGame(games: List<Game>, random: Random = Random.Default): Game? {
        if (games.isEmpty()) return null
        val fresh = games.filter { it !in recentGames }
        val chosen = (if (fresh.isNotEmpty()) fresh else games).random(random)
        recentGames.remove(chosen)
        recentGames.addLast(chosen)
        val cap = minOf(maxOf(1, games.size - 1), 6)
        while (recentGames.size > cap) recentGames.removeFirst()
        return chosen
    }

    @Synchronized
    fun clear() {
        recent.clear()
        recentGames.clear()
    }
}
