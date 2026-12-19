package com.doradsoft.ulpan.writing

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.studyTopics
import kotlin.random.Random

/** The same word and spelling can be read aloud for handwriting or typing. */
internal class WritingWord(val word: String, val source: String) {
    val wholeWord = wordReading(word)
    val letters = word.map(::letterName)
    // One playback span per letter, including the full name of a final letter.
    val spelling = Reading(word.toList().joinToString("|"),
        letters.joinToString(",|") { it.ipa.replace(' ', ',') })
    val autoReadings = listOf(wholeWord, spelling)
    val readings = autoReadings + letters.distinct()
}

internal fun writingWords(level: Difficulty, random: Random, today: HebrewDay): List<WritingWord> {
    // Interleave sources so both halves of a double reading and nearby holidays get a turn.
    val decks = studyTopics(today).map { topic ->
        val words = topic.words.filter {
            when (level) {
                Difficulty.BABY, Difficulty.LITTLE -> it.length <= 4
                Difficulty.BIG -> true
                Difficulty.TEEN -> it.length >= 5
            }
        }.shuffled(random)
        // Start with the shortest words for beginners. Ties keep their shuffled order.
        val ordered = if (level == Difficulty.BABY) words.sortedBy { it.length } else words
        ordered.map { it to topic.source }
    }
    val chosen = linkedMapOf<String, String>()
    repeat(5) {
        for (deck in decks) {
            val (word, source) = deck.firstOrNull { it.first !in chosen } ?: continue
            chosen[word] = source
            if (chosen.size == 5) return chosen.map { WritingWord(it.key, it.value) }
        }
    }
    error("Each reading must supply at least five distinct words for $level")
}
