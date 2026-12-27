package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.Ulpan
import com.doradsoft.ulpan.libraryCard
import com.doradsoft.ulpan.perception.animalSilhouetteRounds
import org.junit.Rule
import org.junit.Test

class SilhouetteScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun piece(i: Int) = ui.onNodeWithTag("shadow-piece-$i")
    private fun shadow(i: Int) = ui.onNodeWithTag("shadow-place-$i")

    @Test fun dragWithoutTappingCancelAndDropDirectlyOnTheShadow() {
        ui.setContent {
            ChallengeRounds(Game.ANIMAL_SILHOUETTES, {}, Difficulty.BABY) { level, random ->
                animalSilhouetteRounds(level, random)
            }
        }
        val start = piece(0).fetchSemanticsNode().boundsInRoot.center
        val end = shadow(0).fetchSemanticsNode().boundsInRoot.center
        val other = piece(1).fetchSemanticsNode().boundsInRoot.center
        val cutout = ui.onNodeWithTag("shadow-cutout", useUnmergedTree = true)
        ui.onRoot().performTouchInput {
            down(start)
            moveTo(end)
        }
        cutout.assertExists()
        ui.onRoot().performTouchInput { cancel() }
        cutout.assertDoesNotExist()
        piece(0).assertIsNotSelected()
        ui.onNodeWithTag("shadow-count").assertTextEquals("0 מתוך 2")

        ui.onRoot().performTouchInput { swipe(start, end, 280) }
        piece(0).assertDoesNotExist()
        piece(1).assertIsNotSelected()
        ui.onNodeWithTag("shadow-count").assertTextEquals("1 מתוך 2")

        // Dropping back into the empty tray pocket must not select or score the other animal.
        ui.onRoot().performTouchInput { swipe(other, start, 280) }
        piece(1).assertIsNotSelected()
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        ui.onNodeWithTag("shadow-count").assertTextEquals("1 מתוך 2")
    }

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
