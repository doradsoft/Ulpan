package com.doradsoft.ulpan.washing

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HandWashingScreenTest {
    @get:Rule val ui = createComposeRule()
    private val round = handWashingRounds(Difficulty.BABY, Random(2)).first()

    private fun show() = ui.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ChallengeRounds(Game.HAND_WASHING, {}, Difficulty.BABY) { _, _ -> listOf(round) }
        }
    }

    private fun tap(hand: Hand) {
        ui.onNodeWithTag("hand-${hand.name}").performClick()
        ui.waitUntil(5_000) { round.stream == null }
    }

    @Test fun tapsAlternateAndTheSameHandTwiceStartsOver() {
        show()
        ui.onNodeWithTag("washing-board").assertIsDisplayed()
        assertTrue(ui.onNodeWithTag("hand-RIGHT").getUnclippedBoundsInRoot().left > ui.onNodeWithTag("hand-LEFT").getUnclippedBoundsInRoot().left)
        tap(Hand.RIGHT)
        tap(Hand.LEFT)
        assertEquals(2, round.poured)
        tap(Hand.LEFT)
        assertEquals(0, round.poured)
        ui.onNodeWithText("נסו שוב").assertExists()
        repeat(POURS) { tap(nextHand(it)) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun oneDragWashesBothHands() {
        show()
        val cup = ui.onNodeWithTag("washing-cup")
        cup.performTouchInput { down(center) }
        repeat(POURS) { step ->
            cup.performTouchInput {
                val side = if (nextHand(step) == Hand.RIGHT) 1 else -1
                for (part in 1..4) moveTo(center + Offset(width * 0.75f * side * (part / 2f - 1), height * 0.3f))
            }
            ui.waitUntil(5_000) { round.stream == null && round.poured == step + 1 }
        }
        // The cup stays with the finished picture, so it can no longer be held.
        ui.onRoot().performTouchInput { up() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
