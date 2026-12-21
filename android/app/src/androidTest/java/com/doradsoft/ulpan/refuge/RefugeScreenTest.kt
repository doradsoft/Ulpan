package com.doradsoft.ulpan.refuge

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RefugeScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun part(id: Int) = ui.onNodeWithTag("refuge-piece-$id")
    private fun place(id: Int) = ui.onNodeWithTag("refuge-place-$id")
    private fun progress(text: String) = ui.onNodeWithTag("refuge-count").assertTextEquals(text)

    @Test
    fun westStaysOnTheLeftAndSixCitiesCanBePlacedByTouchAndDrag() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.REFUGE, {}, Difficulty.TEEN, ::refugeRounds)
            }
        }
        progress("0 מתוך 6")
        ui.onNodeWithText("הים הגדול").assertIsDisplayed()
        val west = place(0).assertContentDescriptionEquals("צפון · ממערב לירדן")
            .fetchSemanticsNode().boundsInRoot.center
        val east = place(3).assertContentDescriptionEquals("צפון · ממזרח לירדן")
            .fetchSemanticsNode().boundsInRoot.center
        assertTrue(west.x < east.x)
        val start = part(0).assertContentDescriptionEquals("קדש").fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(start, east, 300) }
        ui.onNodeWithText("נסו שוב").assertExists()
        progress("0 מתוך 6")
        ui.onRoot().performTouchInput { swipe(start, west, 300) }
        progress("1 מתוך 6")
        part(0).assertDoesNotExist()
        ui.onNodeWithText("קדש").assertIsDisplayed()
        part(1).performClick()
        restore.emulateSavedInstanceStateRestore()
        progress("1 מתוך 6")
        part(1).assertIsSelected()
        val preview = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
        place(1).assert(!preview).performTouchInput { longClick() }
        progress("1 מתוך 6")
        ui.onNodeWithTag("hint").performClick()
        ui.onAllNodesWithText("שכם").assertCountEquals(2)
        place(1).assert(preview).performTouchInput { longClick() }
        progress("1 מתוך 6")
        ui.mainClock.advanceTimeBy(5_000)
        place(1).assert(!preview).performClick()
        progress("2 מתוך 6")
        for (i in 2..5) {
            part(i).performClick()
            place(i).performClick()
        }
        ui.onNodeWithTag("replay-rounds").performClick()
        progress("0 מתוך 6")
    }

    @Test
    fun smallBoardsCoverBothBanksThenOfferMixedPractice() {
        ui.setContent { ChallengeRounds(Game.REFUGE, {}, Difficulty.LITTLE, ::refugeRounds) }
        repeat(4) { stage ->
            progress("0 מתוך 3")
            part(3).assertDoesNotExist()
            repeat(3) { id ->
                part(id).assertIsDisplayed().performClick()
                place(id).assertIsDisplayed().performClick()
            }
            ui.onNodeWithTag(if (stage == 3) "replay-rounds" else "next-round").performClick()
        }
        progress("0 מתוך 3")
    }
}
