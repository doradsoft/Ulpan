package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SumPyramidScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun hintsHardwareKeysCorrectionAndImmediateAcceptanceUntilThePeak() {
        val round = SumPyramidRound(PyramidShape(4), listOf(20, 8, 12, 3, 5, 7, 1, 2, 3, 4), setOf(3, 7, 8, 9))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.SUM_PYRAMID, {}, Difficulty.BIG) { _, _ -> listOf(round) }
                }
            }
        }
        fun node(tag: String) = ui.onNodeWithTag("pyramid-$tag")
        fun tap(tag: String) = node(tag).performScrollTo().performClick()
        fun key(key: Key) = ui.onRoot().performKeyInput { pressKey(key) }

        node("check").assertIsNotEnabled()
        node("brick-7").assertIsNotEnabled()
        node("brick-6").assertIsSelected()
        assertTrue(node("brick-6").fetchSemanticsNode().boundsInRoot.center.x <
            node("brick-7").fetchSemanticsNode().boundsInRoot.center.x)
        key(Key.Nine)
        node("brick-6").assertTextEquals("9")
        assertTrue(round.errors.isEmpty())
        key(Key.Enter)
        ui.onNodeWithText("נסו שוב").assertExists()
        assertEquals(setOf(6), round.errors)
        key(Key.Backspace)
        node("check").assertIsNotEnabled()
        tap("brick-0")
        node("brick-0").assertIsSelected()
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        ui.onNodeWithText("3 − 2 = ?").assertExists()
        node("brick-6").assertIsSelected()
        if (InstrumentationRegistry.getArguments().getString("capturePyramid") == "true") {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("pyramid-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        tap("key-1")
        assertFalse(round.hint.visible)
        node("brick-6").assertIsNotEnabled().assertTextEquals("1")
        for (value in listOf("5", "7", "8", "12", "20")) {
            ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
            val id = requireNotNull(round.focus)
            for ((index, digit) in value.withIndex()) {
                tap("key-$digit")
                if (index < value.lastIndex) {
                    node("check").assertIsEnabled()
                    node("brick-$id").assertIsSelected()
                    ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
                }
            }
            node("brick-$id").assertIsNotEnabled().assertTextEquals(value)
            node("check").assertIsNotEnabled()
        }
        node("brick-0").assertIsNotEnabled().assertTextEquals("20")
        ui.onNodeWithTag("replay-rounds").assertExists()
        assertEquals(6, round.progressValue)
    }
}
