package com.doradsoft.ulpan.niqqud

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NiqqudScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun qamatsGuidesAreDashedWhereTheChildCanTraceBothStrokes() {
        ui.setContent {
            ChallengeRounds(Game.NIQQUD_DRAW, {}, Difficulty.LITTLE) { level, _ ->
                listOf(NiqqudDrawing(Mark.QAMATS, level))
            }
        }
        val pad = ui.onNodeWithTag("niqqud-paper")
        val submit = ui.onNodeWithTag("niqqud-check")
        submit.assertIsNotEnabled().assertHeightIsAtLeast(47.dp)
        val pixels = pad.captureToImage().toPixelMap()
        val y = (pixels.height * .69f).toInt()
        val bar = (pixels.width * 33 / 100..pixels.width * 67 / 100).map { x -> pixels[x, y].red < .8f }
        assertTrue("Separate dashes along the bar", bar.zipWithNext().count { (a, b) -> a && !b } >= 3)
        assertTrue("Stem below the bar", pixels[pixels.width / 2, (pixels.height * .78f).toInt()].red < .8f)
        pad.performTouchInput {
            swipe(Offset(width * .33f, height * .69f), Offset(width * .67f, height * .69f), 300)
            swipe(Offset(width * .50f, height * .69f), Offset(width * .50f, height * .85f), 300)
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun drawFreelyRetryUndoAndRestoreThePage() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.NIQQUD_DRAW, {}, Difficulty.LITTLE) { level, _ ->
                listOf(NiqqudDrawing(Mark.HIRIQ, level))
            }
        }
        val pad = ui.onNodeWithTag("niqqud-paper")
        val submit = ui.onNodeWithTag("niqqud-check")
        submit.assertIsNotEnabled().assertHeightIsAtLeast(47.dp)
        val pixels = pad.captureToImage().toPixelMap()
        val y = (pixels.height * .73f).toInt()
        assertTrue("Tap target center is hollow", pixels[pixels.width / 2, y].red > .95f)
        assertTrue("Ring around the dot", pixels[(pixels.width * .534f).toInt(), y].red < .8f)
        pad.performTouchInput { click(Offset(.3f * width, .1f * height)) }
        submit.performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("niqqud-undo").performClick()
        submit.assertIsNotEnabled()
        pad.performTouchInput { click(Offset(.5f * width, .75f * height)) }
        ui.onNodeWithTag("replay-rounds").assertExists()
        restore.emulateSavedInstanceStateRestore()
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
        val other = ui.onNodeWithTag("mark-PATAH")
        other.performClick()
        val from = card.fetchSemanticsNode().boundsInRoot.center
        val to = first.fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput {
            down(from)
            moveTo(to)
            cancel()
        }
        other.assertIsSelected()
        card.assertIsNotSelected()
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
