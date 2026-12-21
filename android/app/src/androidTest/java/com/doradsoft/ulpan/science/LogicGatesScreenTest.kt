package com.doradsoft.ulpan.science

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LogicGatesScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun input(i: Int) = ui.onNodeWithTag("logic-switch-$i")
    private fun lamp(i: Int) = ui.onNodeWithTag("logic-lamp-$i")

    @Test fun inputsDriveBothLampsAndOnlyMatchingBothGoalsFinishesTheBoard() {
        val restore = StateRestorationTester(ui)
        val puzzle = LogicExercise(LogicCircuit(LogicGate.AND, LogicGate.XOR), 0, listOf(true, false))
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, false, {})) {
                ChallengeRounds(Game.LOGIC_GATES, {}, Difficulty.TEEN) { _, _ -> listOf(LogicRound(puzzle)) }
            }
        }
        assertTrue(input(0).fetchSemanticsNode().boundsInRoot.right < lamp(0).fetchSemanticsNode().boundsInRoot.left)
        lamp(0).assertContentDescriptionEquals("פלט AND · 0 · יעד 1")
        lamp(1).assertContentDescriptionEquals("פלט XOR · 0 · יעד 0")
        ui.onNodeWithTag("logic-gate-1").performClick()
        ui.onNodeWithTag("hint").performClick()
        input(0).assert(hasStateDescription("0, רמז")).performTouchInput { click() }
        restore.emulateSavedInstanceStateRestore()
        input(0).assertIsOn()
        input(1).performMouseInput { click() }
        lamp(0).assertContentDescriptionEquals("פלט AND · 1 · יעד 1")
        lamp(1).assertContentDescriptionEquals("פלט XOR · 1 · יעד 0")
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        input(2).performTouchInput { longClick() }.assertIsOff()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        input(2).performClick()
        lamp(1).assertContentDescriptionEquals("פלט XOR · 0 · יעד 0")
        input(0).assertIsNotEnabled()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
