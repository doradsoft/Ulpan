package com.doradsoft.ulpan.language

import android.content.res.AssetManager
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable
import kotlin.random.Random
import org.json.JSONObject

internal enum class Adventure { ROOM, STORY, SHOP }
internal enum class Position(val spoken: String) { ON("on"), UNDER("under"), NEXT("next to") }

internal data class Instruction(val item: String, val place: Position, val text: String, val he: String)
internal data class Request(val item: String, val count: Int, val text: String, val he: String,
                            val which: String, val howMany: String)
internal data class Story(val id: String, val title: String, val he: String, val question: String, val questionHe: String,
                          val answer: String, val scenes: Map<String, Entry>)

internal data class AdventurePack(
    val activity: Adventure, val rtl: Boolean, val pronunciations: Map<String, Reading>,
    val words: Map<String, Entry>, val room: List<Instruction>, val shop: List<Request>, val stories: List<Story>,
    val readings: Map<String, Reading> = emptyMap(),
) {
    fun selection(board: AdventureBoard, item: String): List<Reading> {
        val entry = if (board is StoryBoard) board.story.scenes.getValue(item) else words.getValue(item)
        val english = if (board is StoryBoard) null else pronunciations[entry.text]
        return listOfNotNull(english, readings[entry.he])
    }

    /** A preceding tap announced this item. Direct drops and destination-first taps only heard English. */
    fun placement(play: AdventurePlay, item: String): List<Reading> =
        if (item in play.picks && !play.wrong) emptyList() else listOfNotNull(readings[words.getValue(item).he])
}

private fun <T> JSONObject.rows(key: String, parse: (JSONObject) -> T): List<T> {
    val array = getJSONArray(key)
    return List(array.length()) { parse(array.getJSONObject(it)) }
}

private fun JSONObject.picture() = Entry(getString("he"), getString("text"), getString("art"))

internal fun loadAdventurePack(assets: AssetManager, game: Game): AdventurePack {
    val language = assets.open("adventures.json").bufferedReader().use {
        JSONObject(it.readText()).language(requireNotNull(game.studyLanguage).name)
    }
    val cards = language.getJSONObject("cards")
    val activity = Adventure.entries.single { cards.optString(it.name.lowercase()) == game.name }
    return AdventurePack(
        activity, language.getBoolean("rtl"), language.pronunciations(),
        language.rows("words") { it.getString("id") to it.picture() }.toMap(),
        language.rows("room") {
            Instruction(it.getString("item"), Position.valueOf(it.getString("place").uppercase()),
                it.getString("text"), it.getString("he"))
        },
        language.rows("shop") {
            Request(it.getString("item"), it.getInt("count"), it.getString("text"), it.getString("he"),
                it.getString("which"), it.getString("howMany"))
        },
        language.rows("stories") { story ->
            Story(story.getString("id"), story.getString("title"), story.getString("he"), story.getString("question"),
                story.getString("questionHe"), story.getString("answer"),
                story.rows("scenes") { it.getString("item") to it.picture() }.toMap())
        },
        assets.open("languages.json").bufferedReader().use { JSONObject(it.readText()).hebrewReadings() },
    )
}

/** Slot and item IDs stay separate: the shelf may be shuffled and an item may be bought more than once. */
internal sealed interface AdventureBoard {
    val opening: String
    val choices: List<String>
    fun prompt(step: Int): List<String>
    fun meaning(step: Int): String
}

internal data class RoomBoard(
    val instructions: List<Instruction>, val places: List<Position>, override val choices: List<String>,
) : AdventureBoard {
    override val opening get() = instructions.first().text
    override fun prompt(step: Int) = listOf(instructions[step].text)
    override fun meaning(step: Int) = instructions[step].he
}

internal data class StoryBoard(
    val story: Story, override val choices: List<String>, val sequence: List<String>,
) : AdventureBoard {
    override val opening get() = story.id
    // One sentence at a time gives the speaker natural pauses and lets previews reuse the same clips.
    override fun prompt(step: Int) = story.scenes.values.map { it.text } + if (step == 0) listOf(story.question) else emptyList()
    override fun meaning(step: Int) = if (step == 0) story.he + "\n" + story.questionHe else story.he
}

internal data class ShopBoard(val requests: List<Request>, override val choices: List<String>) : AdventureBoard {
    override val opening get() = requests.first().text
    override fun prompt(step: Int) = requests.map { it.text }
    override fun meaning(step: Int) = requests.joinToString("\n") { it.he }
}

internal fun AdventurePack.deal(level: Difficulty, seed: Int): List<AdventureBoard> {
    require(level != Difficulty.BABY)
    val random = Random(seed)
    val slots = level.ordinal + 1
    val boards = slots + 1
    val double = level == Difficulty.TEEN
    fun tray(pool: Collection<String>, required: List<String>): List<String> {
        val rest = (pool - required.toSet()).shuffled(random).take(slots - required.size)
        return (required + rest).shuffled(random).also { check(it.size == slots) }
    }
    return when (activity) {
        Adventure.ROOM -> {
            val places = Position.entries.take(if (level == Difficulty.LITTLE) 2 else 3)
            val bank = room.filter { it.place in places }.shuffled(random).toMutableList()
            List(boards) {
                val first = bank.removeAt(0)
                val lines = if (!double) listOf(first) else listOf(first, bank.removeAt(
                    bank.indexOfFirst { it.item != first.item && it.place != first.place }))
                RoomBoard(lines, places, tray(words.keys, lines.map { it.item }))
            }
        }
        Adventure.SHOP -> {
            val bank = shop.filter { it.count in 1..slots }.shuffled(random).toMutableList()
            val products = bank.map { it.item }.distinct()
            List(boards) {
                val first = bank.removeAt(0)
                val lines = if (!double) listOf(first) else
                    listOf(first, bank.removeAt(bank.indexOfFirst { it.item != first.item }))
                ShopBoard(lines, tray(products, lines.map { it.item }))
            }
        }
        Adventure.STORY -> stories.shuffled(random).take(slots).map { story ->
            val timeline = story.scenes.keys.toList()
            val pictures = timeline.reshuffled(random)
            val sequence = if (level == Difficulty.LITTLE) emptyList() else {
                val mix = timeline.reshuffled(random)
                if (mix != pictures) mix else timeline.reversed().takeUnless { it == pictures }
                    ?: timeline.drop(1) + timeline.first()
            }
            StoryBoard(story, pictures, sequence)
        }.also { check(it.size == slots) }
    }
}

/** Only the current board's IDs are saved. A new board starts with a fresh state. */
internal data class AdventurePlay(
    val step: Int = 0, val picks: List<String> = emptyList(), val wrong: Boolean = false, val solved: Boolean = false,
) : Serializable {
    fun available(board: AdventureBoard) = when {
        board is StoryBoard && step > 0 -> board.sequence
        else -> board.choices
    }

    fun choose(board: AdventureBoard, item: String): AdventurePlay {
        if (solved || item !in available(board)) return this
        return when (board) {
            is RoomBoard -> if (board.instructions.take(step).any { it.item == item }) this
                else copy(picks = if (item in picks) emptyList() else listOf(item), wrong = false)
            is StoryBoard -> when {
                step == 0 && item != board.story.answer -> copy(picks = listOf(item), wrong = true)
                step == 0 && board.sequence.isEmpty() -> copy(picks = listOf(item), solved = true, wrong = false)
                step == 0 -> AdventurePlay(step = 1)
                item in picks -> this
                else -> {
                    val order = picks + item
                    copy(picks = order, wrong = false, solved = order == board.story.scenes.keys.toList())
                }
            }
            // The largest order is 2 × 4. Allow an extra unit and grade only on Serve.
            is ShopBoard -> if (picks.size >= 9) this else copy(picks = picks + item, wrong = false)
        }
    }

    fun place(board: RoomBoard, item: String, place: Position): AdventurePlay {
        if (solved || item !in board.choices || place !in board.places ||
            board.instructions.take(step).any { it.item == item || it.place == place }) return this
        val target = board.instructions[step]
        return when {
            target.item != item || target.place != place -> copy(picks = listOf(item), wrong = true)
            step < board.instructions.lastIndex -> AdventurePlay(step = step + 1)
            else -> copy(picks = emptyList(), solved = true, wrong = false)
        }
    }

    fun undo(clear: Boolean = false) = if (solved) this
        else copy(picks = if (clear) emptyList() else picks.dropLast(1), wrong = false)

    fun canCheck(board: AdventureBoard) = !solved && when (board) {
        is RoomBoard -> false
        is StoryBoard -> step > 0 && picks.size == board.story.scenes.size
        is ShopBoard -> picks.isNotEmpty()
    }

    fun check(board: AdventureBoard): AdventurePlay {
        if (!canCheck(board)) return this
        val correct = when (board) {
            is RoomBoard -> return this
            is StoryBoard -> picks == board.story.scenes.keys.toList()
            is ShopBoard -> picks.groupingBy { it }.eachCount() == board.requests.associate { it.item to it.count }
        }
        return copy(solved = correct, wrong = !correct)
    }
}
