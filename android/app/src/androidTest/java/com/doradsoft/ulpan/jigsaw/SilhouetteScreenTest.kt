package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.Ulpan
import com.doradsoft.ulpan.libraryCard
import org.junit.Rule
import org.junit.Test

class SilhouetteScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun piece(i: Int) = ui.onNodeWithTag("shadow-piece-$i")
    private fun shadow(i: Int) = ui.onNodeWithTag("shadow-place-$i")

    @Test fun placePicturesByDragOrTapRetryRestoreAndAdvance() {
        val restore = StateRestorationTester(ui)
        restore.setContent { Ulpan() }
        ui.libraryCard(Subcategory.VISUAL_PERCEPTION, Game.ANIMAL_SILHOUETTES).performClick()
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(hasText("חיות ובהמות")))
        ui.onNodeWithText("למי שייך הצל?").assertIsDisplayed()
        ui.onNodeWithTag("shadow-count").assertTextEquals("0 מתוך 6")
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BABY").performClick()
        piece(0).performClick()
        shadow(1).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("hint").performClick()
        val start = piece(0).fetchSemanticsNode().boundsInRoot.center
        val end = shadow(0).fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(start, end, 280) }
        ui.onNodeWithTag("shadow-count").assertTextEquals("1 מתוך 2")
        restore.emulateSavedInstanceStateRestore()
        piece(0).assertDoesNotExist()
        piece(1).performClick()
        shadow(1).performClick()
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("shadow-count").assertTextEquals("0 מתוך 2")
    }
}
