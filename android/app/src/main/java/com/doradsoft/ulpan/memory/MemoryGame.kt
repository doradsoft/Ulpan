package com.doradsoft.ulpan.memory

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.pictures.PictureScene
import java.io.Serializable
import kotlin.random.Random

/** Matched positions stay face up. A second pending position means a mismatch is on display. */
internal data class MemoryState(
    val matched: Set<Int> = emptySet(),
    val first: Int? = null,
    val second: Int? = null,
    val moves: Int = 0,
) : Serializable {
    fun revealed(index: Int) = index in matched || index == first || index == second

    fun conceal() = if (second == null) this else copy(first = null, second = null)
}

internal class MemoryGame(
    deck: List<PictureScene>,
    val boardId: Long = 0L,
    val subjects: Map<PictureScene, MemorySubject> = deck.distinct().associateWith { it.memorySubject },
) {
    val deck = deck.toList()
    val pairCount = deck.size / 2
    fun subjectOf(scene: PictureScene): MemorySubject = subjects[scene] ?: scene.memorySubject

    init {
        require(deck.isNotEmpty() && deck.groupingBy { it }.eachCount().values.all { it == 2 }) {
            "A memory board needs exactly two cards for each picture"
        }
    }

    fun flip(state: MemoryState, index: Int): MemoryState {
        if (index !in deck.indices || state.second != null || state.revealed(index)) return state
        val first = state.first ?: return state.copy(first = index)
        return if (deck[first] == deck[index]) {
            state.copy(matched = state.matched + first + index, first = null, moves = state.moves + 1)
        } else {
            state.copy(second = index, moves = state.moves + 1)
        }
    }
}

internal fun dealMemoryGames(level: Difficulty, random: Random, today: HebrewDay): List<MemoryGame> {
    val pairs = when (level) {
        Difficulty.BABY -> 2
        Difficulty.LITTLE -> 4
        Difficulty.BIG -> 6
        Difficulty.TEEN -> 10
    }
    val scenes = PictureScene.entries.shuffled(random).toMutableList()
    val usedNames = mutableSetOf<String>()
    return List(3) { boardIndex ->
        // Prioritize today's seasonal/parasha paintings on the opening board, then rotate unseen paintings.
        val featured = if (boardIndex == 0) scenes.filter { it.matches(today) }.take(pairs - 1)
            else emptyList()
        val rest = scenes.filterNot { it in featured }
        val fill = if (boardIndex == 0) rest.sortedBy { it.matches(today) } else rest
        val chosen = featured + fill.take(pairs - featured.size)
        scenes.removeAll(chosen)
        scenes.addAll(chosen)
        val boardNames = mutableSetOf<String>()
        // An extra clue from one painting can be another painting's primary object.
        val reserved = chosen.map { it.memorySubject.name.text }.toSet()
        val pickedSubjects = chosen.associateWith { scene ->
            val primary = scene.memorySubject
            val candidates = scene.memorySubjects().filter {
                it.name.text == primary.name.text || it.name.text !in reserved
            }.shuffled(random)
            val pick = candidates.firstOrNull { it.name.text !in boardNames && it.name.text !in usedNames }
                ?: candidates.firstOrNull { it.name.text !in boardNames }
                ?: primary
            boardNames += pick.name.text
            usedNames += pick.name.text
            pick
        }
        MemoryGame((chosen + chosen).shuffled(random), boardId = random.nextLong(), subjects = pickedSubjects)
    }
}
