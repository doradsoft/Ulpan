package com.doradsoft.ulpan.science

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

class CircuitScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun pin(i: Int) = ui.onNodeWithTag("circuit-pin-$i")

    @Test fun dragRetryDisconnectRestoreAndOperateTheSwitch() {
        val restore = StateRestorationTester(ui)
        val board = Circuit.deal(Difficulty.BIG, Random(12)).first()
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(Game.CIRCUIT, {}, Difficulty.BIG) { _, _ -> listOf(CircuitRound(board)) }
            }
        }
        val a = pin(0).fetchSemanticsNode().boundsInRoot.center
        val b = pin(2).fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(a, b, 260) }
        pin(0).assert(hasStateDescription("מחובר"))
        pin(1).performClick()
        pin(3).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        pin(0).performClick()
        pin(2).assert(hasStateDescription("פנוי"))
        ui.onNodeWithTag("hint").performClick()
        pin(0).performClick()
        pin(2).performClick()
        restore.emulateSavedInstanceStateRestore()
        pin(2).assert(hasStateDescription("מחובר"))
        pin(1).performClick()
        pin(4).performClick()
        pin(3).performClick()
        pin(5).performClick()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.onNodeWithTag("circuit-switch").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
