package com.doradsoft.ulpan.quiz

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.matching.DropMatchingGame
import com.doradsoft.ulpan.matching.MatchState
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable
import kotlin.random.Random

internal data class Country(val name: Reading, val region: Reading, val map: String)

internal class Continents(lines: List<String>) {
    // The same Reading object serves all countries on one continent, including speech highlighting.
    private val regions = mutableMapOf<String, Reading>()
    val countries = lines.filter { it.isNotBlank() }.map { line ->
        val (country, ipa, region, sound, stem) = line.split('\t')
        val target = regions.getOrPut(region) { Reading(region, sound) }
        require(target.ipa == sound.replace("|", ""))
        Country(Reading(country, ipa), target, stem)
    }

    fun deal(level: Difficulty, random: Random): List<ContinentBoard> {
        val n = when (level) {
            Difficulty.LITTLE -> 3
            Difficulty.BIG -> 4
            Difficulty.TEEN -> 6
            else -> error("Unsupported level for continents")
        }
        val decks = countries.groupBy { it.region }.values.shuffled(random).map { ArrayDeque(it.shuffled(random)) }
        // Build the continent subsets for all three stages first so we know exact future demand per deck.
        val stageIndices = when (level) {
            Difficulty.LITTLE -> {
                val first = listOf(0, 1, 2)
                val second = listOf(3, 4, 5)
                val third = (first.shuffled(random).take(2) + second.shuffled(random).take(1)).let {
                    if (random.nextBoolean()) it else second.shuffled(random).take(2) + first.shuffled(random).take(1)
                }
                listOf(first, second, third).shuffled(random)
            }
            else -> List(3) { stage -> List(n) { (stage * n + it) % decks.size } }.shuffled(random)
        }
        return stageIndices.mapIndexed { stage, indices ->
            val chosen = indices.map(decks::get)
            val cards = chosen.map { it.removeFirst() }
            val futureUse = IntArray(decks.size) { d ->
                stageIndices.drop(stage + 1).count { d in it }
            }
            val extra = when (level) {
                Difficulty.TEEN -> chosen.filterIndexed { idx, deck ->
                    deck.size > futureUse[indices[idx]]
                }.shuffled(random).take(4)
                Difficulty.BIG -> if (random.nextBoolean()) {
                    // Asymmetric (3,2,2,1) distribution when spare countries allow it.
                    val spare = indices.filter { decks[it].size >= 2 + futureUse[it] * 2 }
                    if (spare.isNotEmpty()) {
                        val boost = spare.random(random)
                        val drop = indices.filter { it != boost }.random(random)
                        (indices.filter { it != drop } + boost).map(decks::get)
                    } else chosen
                } else chosen
                else -> chosen
            }
            ContinentBoard(cards + extra.map { it.removeFirst() }, random)
        }
    }
}

internal data class CountryTray(val progress: MatchState, val slots: List<Int?>) : Serializable

/** A slot stays in place while its country changes. Only exposed countries can score. */
internal class ContinentBoard(cards: List<Country>, random: Random) :
    DropMatchingGame<Country, Reading>(cards, random, Country::region) {
    val initial = CountryTray(start, listOf(0, 1, 2))

    fun place(tray: CountryTray, piece: Int, target: Int): CountryTray {
        val slot = tray.slots.indexOf(piece)
        if (slot < 0) return tray
        val next = drop(tray.progress, piece, target)
        if (next === tray.progress) return tray
        val replacement = tray.slots.size + tray.progress.matched.size
        return CountryTray(next, tray.slots.toMutableList().apply {
            this[slot] = replacement.takeIf { it < pieces.size }
        })
    }
}
