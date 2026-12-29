package com.doradsoft.ulpan.lulav

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LulavScreenTest {
    @get:Rule val ui = createComposeRule()

    /** Pulls the species out and back without lifting the finger. */
    private fun shake(way: Way, times: Int) = ui.onNodeWithTag("lulav-stage").performTouchInput {
        val u = width / 900f
        val hands = Offset(470f, 480f) * u
        down(hands)
        repeat(times) {
            for (part in listOf(0.5f, 1f, 0.5f, 0f)) moveTo(hands + Offset(way.x, way.y) * (130 * u * part))
        }
        up()
    }

    @Test fun theSpeciesArePulledThreeTimesToEveryWay() {
        val round = LulavRound(Custom.ASHKENAZ, Guide.GLOW, false)
        ui.setContent { ChallengeRounds(Game.LULAV, {}, Difficulty.LITTLE) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("lulav-way-EAST").assertIsSelected()
        shake(Way.EAST, 3)
        ui.runOnIdle { assertEquals(1, round.run.step) }
        shake(Way.UP, 1)
        ui.runOnIdle { assertEquals(1, round.run.mistakes) }
        for (way in round.custom.order.drop(1)) shake(way, 3)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun inHallelNothingIsWavedAtTheName() {
        val round = LulavRound(Custom.SEPHARAD, Guide.NONE, true)
        ui.setContent { ChallengeRounds(Game.LULAV, {}, Difficulty.TEEN) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("lulav-name").assertExists()
        fun tap(way: Way) = ui.onNodeWithTag("lulav-way-$way").performTouchInput { click() }
        repeat(3) { tap(Way.SOUTH) }
        ui.waitUntil(5_000) { round.run.step == 1 && !round.run.resting }
        for (way in round.custom.order.drop(1)) repeat(3) { tap(way) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
