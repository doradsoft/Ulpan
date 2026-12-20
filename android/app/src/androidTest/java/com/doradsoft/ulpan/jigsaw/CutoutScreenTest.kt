package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.anatomy.anatomyRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CutoutScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun trayLabelStaysWhileArtworkFollowsPointerAtBoardScale() {
        val round = anatomyRounds(Game.RESPIRATION, Difficulty.LITTLE, Random(17)).first()
        ui.setContent {
            ChallengeRounds(Game.RESPIRATION, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        val start = ui.onNodeWithTag("anatomy-piece-0").fetchSemanticsNode().boundsInRoot.center
        val target = ui.onNodeWithTag("anatomy-place-0").fetchSemanticsNode().boundsInRoot
        val label = ui.onNodeWithText(round.pieceReading(0).text)
        val before = label.fetchSemanticsNode().boundsInRoot
        ui.onRoot().performTouchInput {
            down(start)
            moveTo(target.center)
        }
        assertEquals(before, label.fetchSemanticsNode().boundsInRoot)
        val preview = ui.onNodeWithTag("anatomy-cutout").fetchSemanticsNode().boundsInRoot
        assertEquals(target.width, preview.width, 1f)
        assertEquals(target.height, preview.height, 1f)
        assertEquals(target.center.x, preview.center.x, 1f)
        assertEquals(target.center.y, preview.center.y, 1f)
        ui.onRoot().performTouchInput { up() }
        ui.onNodeWithTag("anatomy-cutout").assertDoesNotExist()
        ui.onNodeWithTag("anatomy-count").assertTextEquals("1 מתוך 2")
    }
}
