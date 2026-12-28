package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class TangramScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun assets() = context.assets.open("tangram.json").bufferedReader().use { Tangrams.parse(it.readText()) }

    @Test
    fun everyBundledSilhouetteCanBeBuiltAtBothLevels() {
        val kit = assets()
        assertEquals(listOf(32, 32, 16, 8, 8, 16, 16), (0..6).map { kit.form(it, 0).regions.size })
        for (level in Game.TANGRAM.levels) {
            val deal = kit.deal(level, Random(151))
            assertEquals(if (level == Difficulty.BIG) 3 else 4, deal.map { it.target.name }.distinct().size)
            for (target in kit.targets) {
                assertEquals(128, target.outline.regions.size)
                assertTrue(target.name, kit.covers(target, target.example))
                val run = TangramRound(kit, target, level, Random(91))
                for ((step, id) in run.tray.withIndex()) {
                    val pose = target.example[id]
                    run.select(id)
                    if (level == Difficulty.BIG) assertEquals(pose.orientation, run.poses[id].orientation)
                    else {
                        if (id == PARALLELOGRAM) {
                            assertNotEquals(pose.orientation and 4, run.poses[id].orientation and 4)
                            run.flip()
                        }
                        repeat(3) { if (run.poses[id].orientation != pose.orientation) run.turn() }
                    }
                    assertEquals(pose.orientation, run.poses[id].orientation)
                    val result = run.place(TanMove(id, pose.origin!!))
                    if (step == 6) assertEquals(target.name, true, result) else assertNull(target.name, result)
                }
            }
        }
    }

    @Test
    fun touchDragMouseMoveUndoFlipAndTapToFillTheHouse() {
        val kit = assets()
        val house = kit.targets.first { it.name == "בית" }
        val run = TangramRound(kit, house, Difficulty.TEEN, Random(151))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.TANGRAM, {}, Difficulty.TEEN) { _, _ -> listOf(run) }
                }
            }
        }
        fun tap(tag: String) = ui.onNodeWithTag("tangram-$tag").performScrollTo().performClick()
        fun count(n: Int) = ui.onNodeWithTag("tangram-count").assertTextEquals("$n מתוך 7")
        fun align(id: Int) {
            tap("piece-$id")
            if (id == PARALLELOGRAM) tap("flip")
            repeat(3) { if (run.poses[id].orientation != house.example[id].orientation) tap("turn") }
            assertEquals(house.example[id].orientation, run.poses[id].orientation)
        }
        fun place(id: Int) {
            val at = house.example[id].origin!!
            tap("at-${at.x}-${at.y}")
        }
        val board = ui.onNodeWithTag("tangram-board")
        ui.onNodeWithTag("tangram-flip").assertIsNotEnabled()
        val start = ui.onNodeWithTag("tangram-piece-5").performScrollTo().fetchSemanticsNode().boundsInRoot.center
        val surface = board.fetchSemanticsNode()
        val unit = surface.size.width.toFloat() / house.outline.width
        val first = surface.positionInRoot + Offset(3f, 5f) * unit
        ui.onRoot().performTouchInput { swipe(start, first, 350) }
        count(1)
        assertEquals(IntOffset(2, 4), run.poses[5].origin)
        ui.onRoot().performMouseInput {
            moveTo(first)
            press()
            moveTo(first + Offset(2 * unit, 0f))
            release()
        }
        assertEquals(IntOffset(4, 4), run.poses[5].origin)
        tap("undo")
        assertEquals(IntOffset(2, 4), run.poses[5].origin)
        tap("reset")
        count(0)

        align(PARALLELOGRAM)
        place(PARALLELOGRAM)
        count(1)
        align(5)
        tap("at-4-4") // The square would overlap the parallelogram.
        ui.onNodeWithText("נסו שוב").assertExists()
        count(1)
        place(5)
        count(2)
        align(0)
        place(0)
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        assertTrue(run.hint.visible)
        ui.onNodeWithTag("hint").performClick()
        assertFalse(run.hint.visible)
        align(1)
        if (InstrumentationRegistry.getArguments().getString("captureTangram") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("tangram-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        place(1)
        for (id in 2..4) {
            align(id)
            place(id)
        }
        count(7)
        ui.onNodeWithTag("replay-rounds").assertExists()
        assertTrue(kit.covers(house, run.poses))
    }
}
