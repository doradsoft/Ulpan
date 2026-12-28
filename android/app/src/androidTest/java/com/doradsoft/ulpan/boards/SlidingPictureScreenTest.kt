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
import com.doradsoft.ulpan.pictures.PictureScene
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class SlidingPictureScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun swipeUndoRestartAndSolveThePainting() {
        val level = Difficulty.LITTLE
        val deal = SlidingDeal(level, Random(152))
        val round = SlidingPictureRound(PictureScene.ARK, deal)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.SLIDING_PICTURE, {}, level) { _, _ -> listOf(round) }
                }
            }
        }
        fun control(tag: String) = ui.onNodeWithTag("sliding-$tag")
        fun tile(slot: Int) = control(slot.toString())
        fun verifyGap(slot: Int) = tile(slot).assert(hasContentDescription("מקום פנוי", substring = true))
        fun center(slot: Int) = tile(slot).fetchSemanticsNode().boundsInRoot.center

        val gap = deal.initial.indexOf(deal.hidden)
        val first = deal.solution.first()
        verifyGap(gap)
        tile(first).assertIsEnabled()
        tile(deal.initial.indices.first { it != gap && !deal.neighbors(it, gap) }).assertIsNotEnabled()
        control("undo").assertIsNotEnabled()
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        assertTrue(round.hint.visible)
        control("reference").performScrollTo().performClick()
        verifyGap(gap)

        control("board").performScrollTo()
        val from = center(first)
        val to = center(gap)
        val other = deal.initial.indices.first { it != gap && deal.neighbors(first, it) }
        val wrong = center(other)
        ui.onRoot().performTouchInput { swipe(from, wrong, 250) }
        verifyGap(gap)
        control("undo").assertIsNotEnabled()
        ui.onRoot().performTouchInput { swipe(from, to, 300) }
        verifyGap(first)
        if (InstrumentationRegistry.getArguments().getString("captureSliding") == "true") {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("sliding-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        control("undo").performScrollTo().performClick()
        verifyGap(gap)
        control("board").performScrollTo()
        val mouseStart = center(first)
        val mouseEnd = center(gap)
        ui.onRoot().performMouseInput {
            moveTo(mouseStart)
            press()
            moveTo(mouseEnd)
            release()
        }
        verifyGap(first)
        tile(deal.solution[1]).performClick()
        verifyGap(deal.solution[1])
        control("restart").performScrollTo().performClick()
        verifyGap(gap)
        control("undo").assertIsNotEnabled()
        for (slot in deal.solution) tile(slot).performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(500)
        control("complete").assertExists()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
