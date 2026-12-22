package com.doradsoft.ulpan.jigsaw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.pictures.IllustrationCaption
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

internal class JigsawRound(val scene: PictureScene, level: Difficulty, random: Random) :
    PuzzleRound<JigsawLayout>("jigsaw") {
    override val source = scene.story
    override val varietyKey get() = "${scene.name}:${tray.joinToString(",")}"
    override val caption: @Composable () -> Unit = { IllustrationCaption(scene) }
    override val question = Reading("הר|כי|בו את ה|תמו|נה", "haʁ|kˈi|vu ʔˈet ha|tmu|nˈa")
    override val boardWidth = 1280.dp
    val columns = 2 + level.ordinal
    val rows = maxOf(2, columns - 1)
    override val count = columns * rows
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
    override val tray = pieces.indices.shuffled(random).let { order ->
        if (order.indices.all { order[it] == it }) order.reversed() else order
    }

    override fun layout(width: Float, height: Float, dp: Float) = JigsawLayout(this, width, height, 9 * dp)
    override fun placeName(id: Int) = "שורה ${id / columns + 1}, עמודה ${columns - id % columns} מימין"

    @Composable
    override fun Art(layout: JigsawLayout, placed: Int, chosen: Int?, miss: Int?, drag: Drag?) {
        val image = ImageBitmap.imageResource(scene.background)
        val art = remember(layout) { JigsawArt(this, layout) }
        Canvas(Modifier.fillMaxSize()) {
            with(art) { draw(image, placed, chosen, hint.visible, miss, drag) }
        }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        if (solved) Image(ImageBitmap.imageResource(scene.background), scene.description,
            Modifier.aspectRatio(scene.aspect).testTag("jigsaw-complete"))
        else super.Play(false, reader, answer)
    }
}
