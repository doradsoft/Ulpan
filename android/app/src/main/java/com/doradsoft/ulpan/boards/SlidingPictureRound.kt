package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.pictures.IllustrationCaption
import com.doradsoft.ulpan.pictures.PictureScene
import com.doradsoft.ulpan.pictures.dealScenes
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.random.Random

internal fun slidingPictureRounds(level: Difficulty, random: Random, today: HebrewDay = HebrewDay.today()): List<Challenge> =
    dealScenes(random, today).map { SlidingPictureRound(it, SlidingDeal(level, random)) }

// Both slots and tile IDs count from the physical top left. The last ID is the hidden tile.
internal class SlidingDeal(level: Difficulty, random: Random) {
    val side = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> 3
        Difficulty.BIG -> 4
        Difficulty.TEEN -> 5
    }
    val hidden = side * side - 1
    val initial: List<Int>
    val solution: List<Int>

    fun neighbors(a: Int, b: Int): Boolean = a in 0..hidden && b in 0..hidden &&
        abs(a / side - b / side) + abs(a % side - b % side) == 1

    init {
        val steps = when (side) { 3 -> 8; 4 -> 32; else -> 80 }
        val tiles = MutableList(hidden + 1) { it }
        val path = mutableListOf<Int>()
        var blank = hidden
        repeat(steps) {
            // Avoid returning to the solved position even mid-walk so the inverse path
            // is playable to its end. Only a move from the bottom right could solve it.
            val next = tiles.indices.filter { slot ->
                slot != path.lastOrNull() && neighbors(slot, blank) &&
                    !(slot == hidden && tiles.indices.all { it == blank || it == slot || tiles[it] == it })
            }.random(random)
            path.add(blank)
            tiles[blank] = tiles[next]
            tiles[next] = hidden
            blank = next
        }
        // A legal slide changes the checkerboard color of the blank. Every deal uses
        // an even number of slides, so it cannot end one move away.
        check(!neighbors(blank, hidden) && tiles.indices.any { tiles[it] != it })
        initial = tiles
        solution = path.asReversed()
    }
}

internal class SlidingPosition(val deal: SlidingDeal) {
    private val moves = mutableStateListOf<Int>()
    var tiles by mutableStateOf(deal.initial)
        private set
    val blank get() = tiles.indexOf(deal.hidden)
    val complete get() = tiles.indices.all { tiles[it] == it }
    val canUndo get() = moves.isNotEmpty()
    fun canSlide(slot: Int) = !complete && deal.neighbors(slot, blank)

    private fun swap(slot: Int) {
        val gap = blank
        tiles = tiles.toMutableList().apply {
            this[gap] = this[slot]
            this[slot] = deal.hidden
        }
    }

    fun slide(slot: Int) {
        if (!canSlide(slot)) return
        moves.add(slot)
        swap(slot)
    }

    fun undo() {
        if (!canUndo) return
        moves.removeAt(moves.lastIndex)
        swap(moves.lastOrNull() ?: deal.initial.indexOf(deal.hidden))
    }

    fun restart() {
        moves.clear()
        tiles = deal.initial
    }

    companion object {
        fun saver(deal: SlidingDeal) = Saver<SlidingPosition, IntArray>(
            save = { it.moves.toIntArray() },
            restore = { slots -> SlidingPosition(deal).apply { slots.forEach(::slide) } },
        )
    }
}

internal class SlidingPictureRound(val scene: PictureScene, val deal: SlidingDeal) : Challenge {
    override val question = Reading("הש|לי|מו את ה|תמו|נה", "haʃ|lˈi|mu ʔˈet ha|tmu|nˈa")
    override val source = scene.story
    override val caption: @Composable () -> Unit = { IllustrationCaption(scene) }
    override val varietyKey = "${scene.name}:${deal.initial.joinToString(",")}"
    override val hint = TimedHint(5000)
    override val minimumHeight = 510.dp

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val position = rememberSaveable(deal, saver = SlidingPosition.saver(deal)) { SlidingPosition(deal) }
        SlidingPictureBoard(scene, position, hint, solved) { answer(true) }
    }
}
