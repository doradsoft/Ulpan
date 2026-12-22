package com.doradsoft.ulpan.clock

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

class ClockPlacementScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun node(tag: String) = ui.onNodeWithTag("clock-$tag")

    private fun drag(piece: String, place: String) {
        val from = node(piece).fetchSemanticsNode().boundsInRoot.center
        val to = node(place).fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(from, to, 300) }
    }

    @Test
    fun placeHourNumbersThenCountMinutesClockwiseFromZero() {
        val rounds = listOf(
            ClockDialRound(listOf(0, 3, 6), false, Random(5)),
            ClockDialRound(listOf(0, 1, 2, 3, 4, 5), true, Random(9)),
        )
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(Game.CLOCK, {}, Difficulty.BIG) { _, _ -> rounds }
            }
        }
        ui.onNodeWithTag("question-replay").assertTextContains(rounds[0].question.text)
        node("dial-piece-0").assertContentDescriptionEquals("שתים עשרה").performClick()
        node("dial-place-1").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("hint").performClick()
        node("dial-place-0").performClick()
        node("dial-count").assertTextEquals("1 מתוך 3")
        node("dial-piece-0").assertDoesNotExist()
        drag("dial-piece-1", "dial-place-1")
        node("dial-piece-2").performClick()
        node("dial-place-2").performClick()
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("question-replay").assertTextContains(rounds[1].question.text)
        node("dial-piece-0").assertContentDescriptionEquals("אפס")
        ui.onNodeWithText("00").assertExists()
        ui.onNodeWithText("05").assertExists()
        for (i in 0..5) {
            node("dial-piece-$i").performClick()
            node("dial-place-$i").performClick()
        }
        node("dial-count").assertTextEquals("6 מתוך 6")
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun looseHandsUseTheClockNumeralsAndKeepProgressOnRotation() {
        val round = ClockHandsRound(ClockTime(225), Random(3))
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, true, {})) {
                ChallengeRounds(Game.CLOCK, {}, Difficulty.BIG) { _, _ -> listOf(round) }
            }
        }
        node("request").assertTextContains("3:45").assertTextContains("רבע לארבע").performClick()
        node("hand-piece-0").assertContentDescriptionEquals("המחוג הקצר").performClick()
        node("hand-place-2").performClick()
        node("hand-count").assertTextEquals("0 מתוך 2")
        ui.onNodeWithTag("hint").performClick()
        node("hand-place-0").assertContentDescriptionEquals("המספר 3").performClick()
        node("hands").assert(hasStateDescription("מחוג השעות במקומו"))
        restore.emulateSavedInstanceStateRestore()
        node("hand-piece-0").assertDoesNotExist()
        node("hand-count").assertTextEquals("1 מתוך 2")
        node("hand-place-1").assertContentDescriptionEquals("המספר 9")
        drag("hand-piece-1", "hand-place-1")
        node("hands").assert(hasStateDescription("3:45"))
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun teenHandsHideDialNumeralsUntilHintAndStillAcceptPlacements() {
        val round = ClockHandsRound(ClockTime(225), Random(3), hideNumerals = true)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, false, {})) {
                ChallengeRounds(Game.CLOCK, {}, Difficulty.TEEN) { _, _ -> listOf(round) }
            }
        }
        ui.onNodeWithText("12").assertDoesNotExist()
        ui.onNodeWithText("3").assertDoesNotExist()
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithText("12").assertExists()
        ui.onNodeWithText("3").assertExists()
        node("hand-piece-0").performClick()
        node("hand-place-0").performClick()
        node("hand-piece-1").performClick()
        node("hand-place-1").performClick()
        node("hands").assert(hasStateDescription("3:45"))
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }
}
