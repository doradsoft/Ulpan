package com.doradsoft.ulpan

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.prayer.Guide
import com.doradsoft.ulpan.prayer.OsehPhase
import com.doradsoft.ulpan.prayer.OsehRound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OsehShalomScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun pull(tag: String, x: Int, y: Int) = ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + Offset(x.dp.toPx(), y.dp.toPx()), 300) }
    private fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }

    @Test fun theFeetArePulledBackAndTheBodyBowsToEverySide() {
        val round = OsehRound(false, Guide.GLOW)
        ui.setContent { ChallengeRounds(Game.OSEH_SHALOM, {}, Difficulty.LITTLE) { _, _ -> listOf(round) } }
        pull("oseh-foot-RIGHT", 0, 40)
        ui.runOnIdle { assertEquals(0.25f, round.walk.right) }
        // Pulling forward is not a step.
        pull("oseh-foot-LEFT", 0, -40)
        ui.runOnIdle { assertEquals(1, round.walk.count) }
        pull("oseh-foot-LEFT", 0, 60)
        tap("oseh-foot-RIGHT")
        tap("oseh-foot-LEFT")
        ui.runOnIdle { assertEquals(OsehPhase.BOW, round.walk.phase) }
        pull("oseh-bow-MIDDLE", -60, 4)
        ui.onNodeWithTag("oseh-words").assertExists()
        tap("oseh-bow-RIGHT")
        pull("oseh-bow-MIDDLE", 0, -60)
        ui.waitUntil(5_000) { round.walk.phase == OsehPhase.RETURN }
        pull("oseh-foot-LEFT", 0, -60)
        tap("oseh-foot-RIGHT")
        ui.mainClock.advanceTimeBy(400)
        tap("oseh-foot-LEFT")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun fromTheFrontTheSidesChangeAndAMistakeStartsAgain() {
        val round = OsehRound(true, Guide.NONE)
        ui.setContent { ChallengeRounds(Game.OSEH_SHALOM, {}, Difficulty.BIG) { _, _ -> listOf(round) } }
        fun x(tag: String) = ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(x("oseh-foot-LEFT") > x("oseh-foot-RIGHT"))
        // He walks away from the player.
        pull("oseh-foot-LEFT", 0, -60)
        tap("oseh-foot-RIGHT")
        ui.runOnIdle { assertEquals(3, round.walk.count) }
        tap("oseh-foot-LEFT")
        assertTrue(x("oseh-bow-LEFT") > x("oseh-bow-RIGHT"))
        tap("oseh-bow-RIGHT")
        ui.runOnIdle {
            assertEquals(OsehPhase.BACK, round.walk.phase)
            assertEquals(1, round.walk.mistakes)
        }
    }
}
