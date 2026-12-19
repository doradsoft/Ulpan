package com.doradsoft.ulpan.niqqud

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Rule
import org.junit.Test

class NiqqudScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun drawFreelyRetryUndoAndRestoreThePage() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.NIQQUD_DRAW, {}, Difficulty.LITTLE) { _, _ ->
                listOf(NiqqudDrawing(Mark.HIRIQ))
            }
        }
        val pad = ui.onNodeWithTag("niqqud-paper")
        val submit = ui.onNodeWithTag("niqqud-check")
        submit.assertIsNotEnabled()
        pad.performTouchInput { click(Offset(.3f * width, .1f * height)) }
        submit.performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("niqqud-undo").performClick()
        submit.assertIsNotEnabled()
        pad.performTouchInput { click(Offset(.5f * width, .75f * height)) }
        restore.emulateSavedInstanceStateRestore()
        submit.performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun repeatedPointsAllowBothDragAndTapWithTheSameReusableCard() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.NIQQUD_WORDS, {}, Difficulty.BIG) { _, _ ->
                listOf(NiqqudWord(WordBoard(words.first(), mapOf(0 to Mark.QAMATS, 1 to Mark.QAMATS),
                    listOf(Mark.PATAH, Mark.QAMATS, Mark.SEGOL))))
            }
        }
        val first = ui.onNodeWithTag("letter-0")
        val second = ui.onNodeWithTag("letter-1")
        val card = ui.onNodeWithTag("mark-QAMATS")
        ui.onNodeWithTag("mark-PATAH").performClick()
        first.performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        card.performClick()
        first.performClick()
        restore.emulateSavedInstanceStateRestore()
        val delta = second.fetchSemanticsNode().boundsInRoot.center - card.fetchSemanticsNode().boundsInRoot.center
        card.performTouchInput { swipe(center, center + delta, durationMillis = 340) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun namesCanBeMatchedInBothOrders() {
        ui.setContent { NiqqudNamesScreen({}, Difficulty.LITTLE) }
        val page = Mark.entries.filter {
            ui.onAllNodesWithTag("sign-${it.name}").fetchSemanticsNodes().isNotEmpty()
        }
        for ((i, sign) in page.withIndex()) {
            val tags = listOf("sign-${sign.name}", "name-${sign.name}")
            for (tag in if (i == 0) tags else tags.reversed()) ui.onNodeWithTag(tag).performClick()
        }
        ui.onNodeWithText("ללוח הבא").assertExists()
    }
}
