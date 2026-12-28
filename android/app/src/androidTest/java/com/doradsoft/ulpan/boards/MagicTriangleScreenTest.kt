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

class MagicTriangleScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun dragSwapReturnAndCheckAnAlternateSolution() {
        val round = MagicTriangleRound(MagicTriangle(2), listOf(6, 4, 1, 3, 5, 2))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.MAGIC_TRIANGLE, {}, Difficulty.BIG) { _, _ -> listOf(round) }
                }
            }
        }
        fun node(tag: String) = ui.onNodeWithTag("triangle-$tag")
        fun tap(tag: String) = node(tag).performScrollTo().performClick()
        fun center(tag: String) = node(tag).fetchSemanticsNode().boundsInRoot.center
        fun place(value: Int, slot: Int) {
            tap("number-$value")
            tap("slot-$slot")
        }
        node("check").assertIsNotEnabled()
        node("stage").performScrollTo()
        val start = center("number-4")
        val apex = center("slot-0")
        val right = center("slot-1")
        assertTrue(apex.x < right.x && apex.y < right.y)
        ui.onRoot().performTouchInput { swipe(start, apex, 350) }
        ui.waitForIdle()
        assertEquals(4, round.slots[0])
        node("total-0").assertTextEquals("4")
        node("total-2").assertTextEquals("4")
        ui.onRoot().performMouseInput {
            moveTo(apex)
            press()
            moveTo(right)
            release()
        }
        ui.waitForIdle()
        assertEquals(4, round.slots[1])
        tap("undo")
        assertEquals(4, round.slots[0])
        place(2, 1)
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        assertTrue(requireNotNull(round.guide).compatible)
        node("stage").performScrollTo()
        val from = center("slot-1")
        val tray = center("tray")
        ui.onRoot().performTouchInput { swipe(from, tray, 280) }
        ui.waitForIdle()
        assertNull(round.guide)
        assertEquals(0, round.slots[1])
        node("number-2").assertExists()
        tap("slot-0")
        tap("tray")
        assertEquals(List(6) { 0 }, round.slots)
        tap("reset")
        node("undo").assertIsNotEnabled()

        for ((index, number) in listOf(2, 4, 6, 1, 5, 3).withIndex()) place(number, index)
        node("check").assertIsEnabled()
        tap("check")
        ui.onNodeWithText("נסו שוב").assertExists()
        assertTrue(round.rejected)
        tap("slot-0")
        tap("slot-1")
        assertEquals(listOf(12, 12, 12), round.totals)
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        if (InstrumentationRegistry.getArguments().getString("captureTriangle") == "true") {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("triangle-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        tap("check")
        assertTrue(round.complete)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
