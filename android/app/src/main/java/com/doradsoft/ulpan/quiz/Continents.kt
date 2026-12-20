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
        return List(3) { stage ->
            // Rotate continents so even the shortest game includes every region.
            val chosen = List(n) { decks[(stage * n + it) % decks.size] }
            val cards = chosen.map { it.removeFirst() }
            // Teen uses every continent every time. Reserve one country per future round.
            val extra = if (level == Difficulty.TEEN) {
                chosen.filter { it.size > 2 - stage }.shuffled(random).take(4)
            } else chosen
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
