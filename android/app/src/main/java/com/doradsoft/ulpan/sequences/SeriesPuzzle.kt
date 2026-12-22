package com.doradsoft.ulpan.sequences

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.random.Random

internal enum class SeriesSymbol(val image: Int, val nameReading: Reading) {
    CIRCLE(R.drawable.series_circle, Reading("עי|גול", "ʔi|ɡˈul")),
    TRIANGLE(R.drawable.series_triangle, Reading("מ|שו|לש", "me|ʃu|lˈaʃ")),
    STAR(R.drawable.series_star, Reading("כו|כב", "ko|χˈav")),
    SQUARE(R.drawable.series_square, Reading("רי|בו|ע", "ʁi|bˈu|a")),
    HEART(R.drawable.series_heart, Reading("לב", "lˈev")),
    DIAMOND(R.drawable.series_diamond, Reading("מ|עו|ין", "me|ʔu|jˈan")),
}

// A positive period denotes a repeating symbol pattern.
internal data class SeriesPuzzle(
    val terms: List<Int>,
    val choices: List<Int>,
    val period: Int = 0,
    val hole: Int = terms.lastIndex,
) {
    val symbols get() = period > 0
    val answer get() = terms[hole]
    val difference get() = terms[1] - terms[0]
    fun matches(index: Int) = choices.getOrNull(index)?.let { it == answer }
    fun clueAt(index: Int) = symbols && index != hole && abs(hole - index) % period == 0
    fun reading(value: Int): Reading {
        if (symbols) return SeriesSymbol.entries[value].nameReading
        if (value == 0) return Reading("א|פס", "ʔˈe|fes")
        val number = numberReading(abs(value))
        return if (value > 0) number else Reading("מי|נוס ${number.text}", "mˈi|nus ${number.ipa}")
    }

    val tip get() = if (symbols) "חפשו דגם שחוזר על עצמו"
        else "בכל צעד מוסיפים או מחסרים את אותו מספר"
    val rule get() = when {
        symbols -> "הדגם חוזר בכל $period סמלים"
        difference > 0 -> "בכל צעד מוסיפים $difference"
        else -> "בכל צעד מחסרים ${-difference}"
    }
}

internal fun seriesDeal(game: Game, level: Difficulty, random: Random): List<SeriesPuzzle> {
    require(level in game.levels)
    return when (game) {
        Game.SYMBOL_SERIES -> symbols(level, random)
        Game.ARITHMETIC_SERIES -> arithmetic(level, random)
        else -> error("Unknown sequence lesson $game")
    }
}

private fun symbols(level: Difficulty, random: Random): List<SeriesPuzzle> {
    // Each pattern has its stated minimal period, avoiding cyclic duplicates within a level.
    val motifs = when (level) {
        Difficulty.BABY -> listOf("01")
        Difficulty.LITTLE -> listOf("001", "011", "012", "021")
        Difficulty.BIG -> listOf("0011", "0102", "0120", "0112", "0123", "0012", "0122", "0213")
        Difficulty.TEEN -> listOf("00102", "01021", "01210", "01203", "01123", "01231", "01234", "00123", "02103")
    }.shuffled(random)
    val pool = SeriesSymbol.entries.indices.toList()
    val choiceCount = minOf(4, level.ordinal + 2)
    return pool.shuffled(random).take(5).mapIndexed { stage, first ->
        val palette = listOf(first) + (pool - first).shuffled(random)
        val pattern = motifs[stage % motifs.size].map { palette[it.digitToInt()] }
        val count = 2 * pattern.size + random.nextInt(pattern.size)
        val terms = List(count + 1) { pattern[it % pattern.size] }
        val used = pattern.distinct()
        val extra = (palette - used.toSet()).shuffled(random)
        val distractors = ((used - terms.last()).shuffled(random) + extra).take(choiceCount - 1)
        SeriesPuzzle(terms, (distractors + terms.last()).shuffled(random), pattern.size)
    }
}

private fun arithmetic(level: Difficulty, random: Random): List<SeriesPuzzle> {
    val starts = if (level == Difficulty.LITTLE) {
        // Any five of these totals include 9 or 10, so at least one board can count by twos.
        val totals = (5..10).shuffled(random).take(5)
        val byTwos = totals.filter { it >= 9 }.random(random)
        totals.map { end ->
            val step = if (end == byTwos || end >= 9 && random.nextBoolean()) 2 else 1
            (end - 4 * step) to step
        }
    } else {
        val teen = level == Difficulty.TEEN
        val steps = (if (teen) 4..18 else 2..10).shuffled(random).take(5)
        val signs = listOf(1, 1, -1, -1, if (random.nextBoolean()) 1 else -1).shuffled(random)
        steps.mapIndexed { index, magnitude ->
            val step = signs[index] * magnitude
            val first = if (teen) {
                // Mix zero-crossing sequences with occasional all-negative sequences.
                if (index == 0 && random.nextBoolean()) {
                    val span = 4 * magnitude
                    if (step > 0) random.nextInt(-95, -span - 1)
                    else random.nextInt(-95 + span, -1)
                } else {
                    random.nextInt(1 - magnitude, magnitude) - step * random.nextInt(1, 4)
                }
            } else {
                random.nextInt(1, 90 - 4 * magnitude + 1) + if (step < 0) 4 * magnitude else 0
            }
            first to step
        }
    }
    return starts.map { (first, step) ->
        val length = if (level == Difficulty.LITTLE) 5 else if (random.nextInt(3) == 0) 6 else 5
        val range = when (level) {
            Difficulty.LITTLE -> 1..10
            Difficulty.BIG -> 1..99
            else -> -99..99
        }
        val fitLength = if (first + (length - 1) * step in range) length else 5
        val terms = List(fitLength) { first + it * step }
        val hole = if (level == Difficulty.LITTLE || random.nextBoolean()) terms.lastIndex
            else random.nextInt(1, terms.lastIndex)
        val answer = terms[hole]
        val wrong = listOf(-1, 1, -2, 2, -3, 3, step, -step, 2 * step, -2 * step).map { answer + it }
            .distinct().filter { it in range && it !in terms }.shuffled(random)
        val count = if (level == Difficulty.LITTLE) 3 else 4
        // A series ending at an edge can leave just one nearby unused option.
        val extra = (range.toList() - terms.toSet() - wrong.toSet()).shuffled(random)
        SeriesPuzzle(terms, ((wrong + extra).take(count - 1) + answer).shuffled(random), hole = hole)
    }
}
