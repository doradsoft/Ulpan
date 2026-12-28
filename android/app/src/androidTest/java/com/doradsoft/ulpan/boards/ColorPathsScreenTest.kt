package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class ColorPathsScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun bank() = context.assets.open("color_paths.json").bufferedReader().use { ColorGrids.parse(it.readText()) }

    @Test
    fun allThirtySixExamplesCanBeTracedFromEitherEnd() {
        val bank = bank()
        assertEquals(36, bank.grids.size)
        val sizes = mapOf(Difficulty.LITTLE to 4, Difficulty.BIG to 5, Difficulty.TEEN to 6)
        assertEquals(sizes.keys, Game.COLOR_PATHS.levels)
        for ((level, side) in sizes) {
            assertEquals(12, bank.grids.count { it.side == side })
            val orders = mutableSetOf<List<PipeMark>>()
            repeat(12) { seed ->
                val deal = bank.deal(level, Random(seed))
                assertEquals(4, deal.map { it.grid }.distinct().size)
                assertTrue(deal.all { it.grid.side == side })
                orders.add(deal.first().marks)
            }
            assertTrue(orders.size > 1)
        }
        for ((index, grid) in bank.grids.withIndex()) {
            assertEquals(grid.side - 1, grid.example.size)
            assertEquals(grid.cells.toList(), grid.example.flatten().sorted())
            for (reverse in listOf(false, true)) {
                val round = ColorPathsRound(grid, Random(index))
                assertEquals(grid.example.size, round.marks.distinct().size)
                for ((id, path) in grid.example.withIndex()) {
                    val route = if (reverse) path.asReversed() else path
                    for ((i, cell) in route.withIndex()) {
                        val final = id == grid.example.lastIndex && i == route.lastIndex
                        assertEquals("Board $index pair $id step $i", final, round.tap(cell))
                    }
                    assertEquals(route, round.lines.routes[id])
                }
                assertTrue(grid.solved(round.lines))
            }
        }
    }

    @Test
    fun fastTouchMouseAndTapsCanCompleteTheSameGrid() {
        val grid = bank().grids.first()
        val round = ColorPathsRound(grid, Random(156))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.COLOR_PATHS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
                }
            }
        }
        fun node(tag: String) = ui.onNodeWithTag("paths-$tag")
        fun tap(tag: String) = node(tag).performScrollTo().performClick()
        fun point(id: Int) = node("cell-$id").fetchSemanticsNode().boundsInRoot.center
        fun touch() {
            node("board").performScrollTo()
            val topLeft = point(0)
            val topRight = point(3)
            val end = point(11)
            assertTrue(topLeft.x < topRight.x)
            ui.onRoot().performTouchInput {
                down(topLeft)
                moveTo(topRight)
                moveTo(end)
                up()
            }
            node("count").assertTextEquals("1 מתוך 3")
            assertEquals(grid.example[0], round.lines.routes[0])
        }
        node("undo").assertIsNotEnabled()
        touch()
        tap("undo")
        assertEquals(grid.blank, round.lines)
        tap("cell-0")
        tap("cell-1")
        tap("reset")
        assertEquals(grid.blank, round.lines)
        touch()
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        assertEquals(1, round.guide)
        ui.onNodeWithTag("hint").performClick()
        node("board").performScrollTo()
        val bend = listOf(15, 14, 6, 4, 8).map(::point)
        ui.onRoot().performMouseInput {
            moveTo(bend.first())
            press()
            for (point in bend.drop(1)) moveTo(point)
            release()
        }
        node("count").assertTextEquals("2 מתוך 3")
        assertEquals(grid.example[1], round.lines.routes[1])
        if (InstrumentationRegistry.getArguments().getString("capturePaths") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("paths-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        for (id in listOf(9, 13, 12)) tap("cell-$id")
        node("count").assertTextEquals("3 מתוך 3")
        ui.onNodeWithTag("replay-rounds").assertExists()
        assertTrue(grid.solved(round.lines))
    }
}
