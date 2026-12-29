package com.doradsoft.ulpan.shofar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ShofarScreenTest {
    @get:Rule val ui = createComposeRule()
    private val focused = mutableStateOf(true)
    private var time = 0L

    private fun open(set: ShofarSet, mode: ShofarMode, level: Difficulty): ShofarRound {
        val round = ShofarRound(set, mode, level, first = true) { time }
        ui.setContent {
            FocusedWindow(focused) {
                val options = GameOptions(level, {}, false, {})
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalGameOptions provides options) {
                    Box(Modifier.background(Paper)) { ChallengeRounds(Game.SHOFAR, {}, level) { _, _ -> listOf(round) } }
                }
            }
        }
        ui.waitForIdle()
        return round
    }

    private fun blow(length: Long) {
        time += 400
        ui.onNodeWithTag("shofar").performTouchInput { down(center) }
        time += length
        ui.onNodeWithTag("shofar").performTouchInput { up() }
        ui.waitForIdle()
    }

    private fun says(text: String) = ui.onNode(hasText(text) and hasAnyAncestor(hasTestTag("shofar-status"))).assertExists()

    @Test
    fun aLongGroanStartsTheMiddleAgainAndTheSetEndsWithALongTekiah() {
        val run = open(ShofarSet.TASHRAT, ShofarMode.GUIDED, Difficulty.BIG).run
        blow(run.target - 200)
        says("קצרה מדי. תוקעים עד הקו")
        blow(run.target)
        blow(500)
        blow(run.unit * 3 + 200)
        says("ארוך מדי! השברים־תרועה מההתחלה")
        assertEquals(listOf(1, 0, 0, 0), run.notes.map { it.size })
        repeat(3) { blow(500) }
        repeat(9) { blow(100) }
        assertEquals(3, run.part)
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        blow(run.target)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun losingFocusCancelsTheBreathAndIgnoresBlowsUntilFocusReturns() {
        val run = open(ShofarSet.TARAT, ShofarMode.GUIDED, Difficulty.BIG).run
        val horn = ui.onNodeWithTag("shofar")
        horn.performTouchInput { down(center) }
        ui.runOnIdle { assertTrue(run.blowing) }
        focused.value = false
        ui.runOnIdle { assertFalse(run.blowing) }
        time += run.target
        horn.performTouchInput { up() }
        blow(run.target)
        assertEquals(0, run.part)
        assertTrue(run.notes.all { it.isEmpty() })
        focused.value = true
        ui.waitForIdle()
        blow(run.target)
        assertEquals(1, run.part)
    }

    @Test
    fun theSpaceBarBlowsAndHoldingItDoesNotRepeat() {
        val run = open(ShofarSet.TARAT, ShofarMode.MEMORY, Difficulty.TEEN).run
        fun space(length: Long) {
            time += 300
            ui.onRoot().performKeyInput { keyDown(Key.Spacebar) }
            time += length
            ui.onRoot().performKeyInput { keyUp(Key.Spacebar) }
            ui.waitForIdle()
        }
        space(run.target)
        assertEquals(1, run.part)
        says("ומה עכשיו?")
        repeat(9) { space(90) }
        assertEquals(2, run.part)
        space(run.target)
        assertTrue(run.done)
    }

    @Test
    fun anEchoWaitsForItsExample() {
        val round = open(ShofarSet.TASHAT, ShofarMode.ECHO, Difficulty.LITTLE)
        says("מקשיבים")
        blow(round.run.target)
        assertEquals(0, round.run.part)
        ui.onNodeWithTag("shofar-listen").performClick()
        ui.waitForIdle()
        ui.waitUntil(8_000) {
            time += 1_000
            ui.onAllNodes(hasText("▶ שוב"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        blow(round.run.target)
        assertEquals(1, round.run.part)
    }
}
