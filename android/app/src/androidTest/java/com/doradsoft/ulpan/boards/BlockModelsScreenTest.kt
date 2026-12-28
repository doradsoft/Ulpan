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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class BlockModelsScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun dragRotateAndPlaceFromAnyTraySlot() {
        val board = blockModel("AAABB/ACDBB/CCDEE/FDDGE/FFFGG", Random(150))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.BLOCK_MODELS, {}, Difficulty.TEEN) { _, _ -> listOf(board) }
                }
            }
        }
        fun block(id: Int) = ui.onNodeWithTag("block-$id")
        fun cell(at: IntOffset) = ui.onNodeWithTag("block-cell-${at.x}-${at.y}")
        fun tap(tag: String) = ui.onNodeWithTag(tag).performScrollTo().performClick()
        fun turnUntilReady(id: Int) {
            repeat(3) { if (board.shapes[id] != board.blocks[id].solution) tap("blocks-turn") }
            assertEquals(board.blocks[id].solution, board.shapes[id])
        }

        ui.onNodeWithTag("blocks-model").assertIsDisplayed()
        ui.onNodeWithTag("blocks-turn").assertIsNotEnabled()
        val first = board.tray.first { board.shapes[it] != board.blocks[it].solution }
        block(first).performScrollTo().performClick().assertIsSelected()
        val destination = cell(board.blocks[first].target.last())
        destination.performScrollTo().performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        block(first).assertIsSelected()
        assertTrue(board.placed.isEmpty())
        turnUntilReady(first)
        block(first).performScrollTo()
        destination.performScrollTo()
        val from = block(first).fetchSemanticsNode().boundsInRoot.center
        val to = destination.fetchSemanticsNode().boundsInRoot.center
        block(first).performTouchInput { swipe(center, center + (to - from), 360) }
        block(first).assertDoesNotExist()
        assertEquals(setOf(first), board.placed)
        ui.onNodeWithTag("blocks-count").assertTextEquals("1 מתוך 7")
        for ((index, id) in board.tray.reversed().filter { it != first }.withIndex()) {
            ui.onNodeWithTag("blocks-model").assertExists()
            block(id).performScrollTo().performClick()
            if (index == 1) {
                tap("hint")
                assertEquals(id, board.guide)
                if (InstrumentationRegistry.getArguments().getString("captureBlocks") == "true") {
                    val context = InstrumentationRegistry.getInstrumentation().targetContext
                    val image = ui.onRoot().captureToImage().asAndroidBitmap()
                    context.openFileOutput("blocks-board.png", Context.MODE_PRIVATE).use {
                        check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                }
            }
            turnUntilReady(id)
            cell(board.blocks[id].target.last()).performScrollTo().performClick()
            block(id).assertDoesNotExist()
        }
        ui.onNodeWithTag("blocks-model").assertExists()
        ui.onNodeWithTag("blocks-board").assertExists()
        ui.onNodeWithTag("blocks-count").assertTextEquals("7 מתוך 7")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
