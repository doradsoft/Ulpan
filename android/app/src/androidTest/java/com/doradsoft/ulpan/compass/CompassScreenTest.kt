package com.doradsoft.ulpan.compass

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.Ulpan
import com.doradsoft.ulpan.libraryCard
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CompassScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun piece(id: Int) = ui.onNodeWithTag("compass-piece-$id")
    private fun place(id: Int) = ui.onNodeWithTag("compass-place-$id")

    @Test fun northUpInHebrewAllowsDragHintRetryAndRestoration() {
        val restore = StateRestorationTester(ui)
        restore.setContent { Ulpan() }
        ui.libraryCard(Subcategory.DIRECTIONS, Game.COMPASS).performClick()
        ui.onNodeWithText("רוחות השמים").assertIsDisplayed()
        ui.onNodeWithTag("question-replay").assertTextContains("איפה כל כיוון במצפן?")
        val east = place(1).assertContentDescriptionEquals("מימין").fetchSemanticsNode().boundsInRoot.center
        val west = place(3).assertContentDescriptionEquals("משמאל").fetchSemanticsNode().boundsInRoot.center
        assertTrue(east.x > west.x)
        piece(1).assertContentDescriptionEquals("מזרח").performClick()
        place(3).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        val start = piece(1).fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(start, east, 260) }
        restore.emulateSavedInstanceStateRestore()
        piece(1).assertDoesNotExist()
        ui.onNodeWithTag("compass-count").assertTextEquals("1 מתוך 4")
        ui.onNodeWithTag("hint").performClick()
        ui.onAllNodesWithText("צפון").assertCountEquals(2)
        for (id in listOf(0, 2, 3)) {
            piece(id).performClick()
            place(id).performClick()
        }
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithText("מזרח").assertIsDisplayed()
        ui.onNodeWithText("צפון מזרח").assertIsDisplayed()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-TEEN").performClick()
        repeat(4) { round ->
            ui.onNodeWithTag("compass-count").assertTextEquals("0 מתוך 8")
            ui.onNodeWithContentDescription("החוד האדום למעלה").assertDoesNotExist()
            repeat(8) { id ->
                piece(id).performClick()
                place(id).performClick()
            }
            ui.onNodeWithTag(if (round == 3) "replay-rounds" else "next-round").performClick()
        }
        ui.onNodeWithTag("compass-count").assertTextEquals("0 מתוך 8")
    }
}
