package com.doradsoft.ulpan.jigsaw

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.pictures.IllustratedRound
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.pictures.PictureScene
import com.doradsoft.ulpan.pictures.dealScenes
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun jigsawRounds(level: Difficulty, random: Random, today: HebrewDay) =
    dealScenes(random, today).map { JigsawRound(it, level, random) }

// An edge is flat (0), a tab (+1) or a socket (-1). Neighbours share a single cut.
internal data class Edges(val top: Int, val right: Int, val bottom: Int, val left: Int)

internal class JigsawRound(scene: PictureScene, level: Difficulty, random: Random) :
    IllustratedRound(scene, hintMillis = 3200) {
    override val question = Reading("הר|כי|בו את ה|תמו|נה", "haʁ|ki|vˈu ʔˈet ha|tmu|nˈa")
    override val boardWidth = 1280.dp
    val columns = 2 + level.ordinal
    val rows = maxOf(2, columns - 1)
    val count = columns * rows
    val guideOpacity = when (level) {
        Difficulty.BABY -> .50f
        Difficulty.LITTLE -> .32f
        Difficulty.BIG -> .15f
        Difficulty.TEEN -> 0f
    }

    // Positions in the painting always count from the physical top left, even in Hebrew.
    val pieces = buildList<Edges>(count) {
        fun cut() = if (random.nextBoolean()) 1 else -1
        repeat(count) { id ->
            val col = id % columns
            add(Edges(
                top = if (id < columns) 0 else -get(id - columns).bottom,
                right = if (col == columns - 1) 0 else cut(),
                bottom = if (id >= count - columns) 0 else cut(),
                left = if (col == 0) 0 else -last().right,
            ))
        }
    }
    val tray = pieces.indices.shuffled(random).let { order ->
        if (order.indices.all { order[it] == it }) order.reversed() else order
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        JigsawBoard(this, solved, answer)
    }
}
