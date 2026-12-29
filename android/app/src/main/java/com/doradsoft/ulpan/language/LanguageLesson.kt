package com.doradsoft.ulpan.language

import android.content.res.AssetManager
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.preferMatching
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable
import kotlin.random.Random
import org.json.JSONObject

internal data class Entry(
    val he: String, val text: String, val art: String,
    val source: String = "", val portion: Parasha? = null,
    val meanings: Map<String, String> = emptyMap(),
)

internal enum class Mode { PICTURE, SPELL, SENTENCE }
internal enum class Deck { DAILY, CONVERSATION, PARASHA }

internal data class LanguagePack(
    val label: String, val locale: String, val rtl: Boolean, val deck: Deck,
    val entries: List<Entry>, val readings: Map<String, Reading>, val instructions: Map<Mode, Reading>,
    val pronunciations: Map<String, Reading>,
    val spellingWords: Map<String, String> = emptyMap(),
) {
    fun spellingMeaning(input: String): Reading? = spellingWords[input.trim().lowercase()]?.let(readings::get)

    fun tileReadings(sentence: Entry, tile: String): List<Reading> =
        listOfNotNull(pronunciations[tile], sentence.meanings[tile]?.let(readings::get))
}

internal fun loadLanguagePack(assets: AssetManager, game: Game): LanguagePack {
    val root = assets.open("languages.json").bufferedReader().use { JSONObject(it.readText()) }
    return parseLanguagePack(root, requireNotNull(game.studyLanguage).name, game.name)
}

internal fun JSONObject.language(id: String): JSONObject {
    val languages = getJSONArray("languages")
    return (0 until languages.length()).map { languages.getJSONObject(it) }.single { it.getString("id") == id }
}

internal fun JSONObject.pronunciations(): Map<String, Reading> {
    val speaker = optString("speaker").ifEmpty { return emptyMap() }
    val dictionary = getJSONObject("pronunciations")
    return dictionary.keys().asSequence().associateWith { text ->
        Reading(text, dictionary.getString(text), speaker = speaker)
    }
}

internal fun JSONObject.hebrewReadings(): Map<String, Reading> {
    val readings = getJSONArray("readings")
    return List(readings.length()) { index ->
        val item = readings.getJSONObject(index)
        Reading(item.getString("marked"), item.getString("ipa"))
    }.associateBy { it.text }
}

internal fun parseLanguagePack(root: JSONObject, id: String, card: String): LanguagePack {
    val language = root.language(id)
    val cards = language.getJSONObject("cards")
    val type = Deck.entries.single { cards.optString(it.name.lowercase()) == card }
    val deck = language.getJSONArray(type.name.lowercase())
    val entries = List(deck.length()) { index ->
        val entry = deck.getJSONObject(index)
        val meanings = entry.optJSONObject("meanings")
        Entry(entry.getString("he"), entry.getString("text"), entry.getString("art"),
            entry.optString("source"), entry.optString("portion").takeIf { it.isNotBlank() }?.let(Parasha::valueOf),
            meanings?.keys()?.asSequence()?.associateWith { meanings.getString(it) }.orEmpty())
    }
    val hebrew = root.hebrewReadings()
    // A known word can be an incorrect spelling answer. Prefer this deck's meaning for a homograph.
    val spelling = if (id == "ENGLISH" && type != Deck.CONVERSATION) buildMap {
        val other = language.getJSONArray(if (type == Deck.DAILY) "parasha" else "daily")
        for (i in 0 until other.length()) {
            val word = other.getJSONObject(i)
            put(word.getString("text").lowercase(), word.getString("he"))
        }
        for (entry in entries) put(entry.text.lowercase(), entry.he)
    } else emptyMap()
    val instructions = language.getJSONObject("instructions")
    val prompts = Mode.entries.associateWith { hebrew.getValue(instructions.getString(it.name.lowercase())) }
    return LanguagePack(language.getString("label"), language.getString("locale"), language.getBoolean("rtl"),
        type, entries, hebrew, prompts, language.pronunciations(), spelling)
}

internal data class Exercise(
    val mode: Mode, val target: Entry,
    val pictures: List<Entry> = emptyList(), val tiles: List<String> = emptyList(),
) {
    fun matches(input: String): Boolean = input.trim().equals(target.text, ignoreCase = true)

    // The tray stores physical tile IDs, while the answer depends only on their printed words.
    fun matches(order: List<Int>): Boolean = order.size == tiles.size && order.toSet().size == tiles.size &&
        order.all { it in tiles.indices } && order.joinToString(" ") { tiles[it] } == target.text
}

internal fun <T> List<T>.reshuffled(random: Random): List<T> {
    val mixed = shuffled(random)
    return if (mixed == this && size > 1) drop(1) + first() else mixed
}

private fun Exercise.redeal(pool: List<Entry>, choices: Int, random: Random): Exercise = when (mode) {
    Mode.PICTURE -> {
        val others = pool.filter { it.text != target.text && it.he != target.he && it.art != target.art }
            .shuffled(random).distinctBy { it.art }.distinctBy { it.he }.take(choices - 1)
        check(others.size == choices - 1)
        copy(pictures = (others + target).shuffled(random))
    }
    Mode.SENTENCE -> copy(tiles = target.text.split(' ').reshuffled(random))
    Mode.SPELL -> this
}

internal fun dealLesson(
    deck: Deck, level: Difficulty, entries: List<Entry>, today: HebrewDay, seed: Int,
): List<Exercise> {
    require(level != Difficulty.BABY && (deck != Deck.CONVERSATION || level != Difficulty.LITTLE))
    val random = Random(seed)
    val count = level.ordinal + 2
    val words = entries.preferMatching(today, random) { item, day -> item.portion in day.parashot }
        .distinctBy { it.text }.take(count)
    check(words.size == count)
    if (deck == Deck.CONVERSATION) {
        return words.map { Exercise(Mode.SENTENCE, it).redeal(entries, count - 1, random) }
    }
    val pictures = words.map { Exercise(Mode.PICTURE, it).redeal(entries, count - 1, random) }
    if (level == Difficulty.LITTLE) return pictures
    return pictures + words.reshuffled(random).map { Exercise(Mode.SPELL, it) }
}

/** Retain only the original exercise numbers. Review can't grow the queue or change its own order. */
internal data class LessonProgress(
    val index: Int = 0, val missed: List<Int> = emptyList(), val solved: Boolean = false,
) : Serializable {
    fun answer(correct: Boolean, mainCount: Int): LessonProgress = when {
        solved -> this
        correct -> copy(solved = true)
        index >= mainCount || index in missed -> this
        else -> copy(missed = missed + index)
    }

    fun review(main: List<Exercise>, pool: List<Entry>, seed: Int): List<Exercise> {
        val random = Random(seed.inv())
        return missed.reshuffled(random).map { index ->
            val original = main[index]
            original.redeal(pool, original.pictures.size, random)
        }
    }
}
