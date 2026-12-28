package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import org.json.JSONObject
import kotlin.random.Random

internal data class SearchTerm(val reading: Reading, val art: String) {
    val text get() = reading.text
}

internal class SearchSquare(
    val side: Int, val terms: List<SearchTerm>, val letters: String, val placements: List<List<Int>>,
) {
    /** Coordinates are physical. The first Hebrew letter is on the right or above the last. */
    fun run(first: Int, last: Int): List<Int>? {
        if (first !in letters.indices || last !in letters.indices) return null
        val left = first % side - last % side
        val down = last / side - first / side
        val stride = when {
            down == 0 && left > 0 -> -1
            left == 0 && down > 0 -> side
            side == 9 && left > 0 && down == left -> side - 1
            else -> return null
        }
        return List(maxOf(left, down) + 1) { first + it * stride }
    }

    fun match(path: List<Int>): Int? {
        if (path.size < 2 || run(path.first(), path.last()) != path) return null
        val value = buildString { path.forEach { append(letters[it]) } }
        return terms.indexOfFirst { it.text == value }.takeIf { it >= 0 }
    }
}

internal class SearchTopic(val title: String, val words: List<SearchTerm>) {
    fun generate(level: Difficulty, random: Random): SearchSquare {
        val side = when (level) {
            Difficulty.BABY, Difficulty.LITTLE -> 5
            Difficulty.BIG -> 7
            Difficulty.TEEN -> 9
        }
        val count = (side + 1) / 2
        val terms = words.distinctBy { it.text }.filter { it.text.length in 2..side }.shuffled(random).take(count)
        require(terms.size == count)
        val placements = MutableList(count) { emptyList<Int>() }
        val order = terms.indices.sortedByDescending { terms[it].text.length }
        val letters = CharArray(side * side) { ' ' }

        // Place longer words first. A teen board always includes a down-left diagonal.
        fun place(depth: Int): Boolean {
            if (depth == count) return true
            val id = order[depth]
            val text = terms[id].text
            val steps = when {
                side != 9 -> listOf(-1, side)
                depth == 0 -> listOf(side - 1)
                else -> listOf(-1, side, side - 1)
            }
            val choices = buildList {
                for (step in steps) for (start in letters.indices) {
                    if (step != side && start % side < text.lastIndex) continue
                    if (step > 0 && start / side + text.length > side) continue
                    val path = text.indices.map { start + it * step }
                    if (text.indices.all { letters[path[it]] == ' ' || letters[path[it]] == text[it] }) add(path)
                }
            }.shuffled(random)
            for (path in choices) {
                val blanks = path.filter { letters[it] == ' ' }
                for (i in text.indices) letters[path[i]] = text[i]
                placements[id] = path
                if (place(depth + 1)) return true
                for (cell in blanks) letters[cell] = ' '
            }
            return false
        }

        check(place(0))
        val alphabet = "אבגדהוזחטיכלמנסעפצקרשתךםןףץ"
        for (cell in letters.indices) if (letters[cell] == ' ') letters[cell] = alphabet.random(random)
        return SearchSquare(side, terms, letters.concatToString(), placements)
    }
}

internal class WordSearchBook(val topics: List<SearchTopic>) {
    fun deal(level: Difficulty, random: Random): List<WordSearchRound> =
        topics.shuffled(random).take(3).map { WordSearchRound(it.title, it.generate(level, random)) }

    companion object {
        fun parse(json: String): WordSearchBook {
            val topics = JSONObject(json).getJSONArray("themes")
            return WordSearchBook(List(topics.length()) { index ->
                val topic = topics.getJSONObject(index)
                val words = topic.getJSONArray("words")
                SearchTopic(topic.getString("theme"), List(words.length()) { i ->
                    val item = words.getJSONObject(i)
                    val reading = Reading(item.getString("spelling"), item.getString("ipa"))
                    require(reading.text == item.getString("word"))
                    SearchTerm(reading, item.getString("art"))
                })
            })
        }
    }
}
