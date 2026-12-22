package com.doradsoft.ulpan

import kotlin.random.Random

/** Keeps recent deal signatures per game/level so relaunches and replays feel fresh. */
internal object DealHistory {
    private const val MAX_RECENT = 3
    private val recent = HashMap<String, ArrayDeque<String>>()
    private val recentGames = ArrayDeque<Game>()

    @Synchronized
    fun <T> dealFresh(
        key: String,
        attempts: Int = 12,
        signature: (T) -> String,
        build: (Int) -> T,
    ): Pair<Int, T> {
        val history = recent.getOrPut(key) { ArrayDeque() }
        var bestSeed = Random.nextInt()
        var best = build(bestSeed)
        var bestSig = signature(best)
        if (bestSig !in history) {
            record(history, bestSig)
            return bestSeed to best
        }
        var bestAge = history.indexOf(bestSig)
        repeat((attempts - 1).coerceAtLeast(0)) {
            val seed = Random.nextInt()
            val candidate = build(seed)
            val sig = signature(candidate)
            if (sig !in history) {
                record(history, sig)
                return seed to candidate
            }
            val age = history.indexOf(sig)
            if (age < bestAge) {
                bestAge = age
                bestSeed = seed
                best = candidate
                bestSig = sig
            }
        }
        record(history, bestSig)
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

    private fun record(history: ArrayDeque<String>, sig: String) {
        history.remove(sig)
        history.addLast(sig)
        while (history.size > MAX_RECENT) history.removeFirst()
    }
}
