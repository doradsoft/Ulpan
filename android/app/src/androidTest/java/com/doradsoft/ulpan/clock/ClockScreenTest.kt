package com.doradsoft.ulpan.clock

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.NoaVoice
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClockScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun node(tag: String) = ui.onNodeWithTag("clock-$tag")
    private fun face(time: String) = node("face").assert(hasStateDescription(time))

    @Test
    fun matchByKeyThenDragBothHandsRetryAndRestoreTheClock() {
        val read = clockRounds(Difficulty.BIG, Random(8)).first { it.choices.isNotEmpty() }
        val set = ClockRound(ClockTime(195), 15, ClockTime(0), emptyList())
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(Game.CLOCK, {}, Difficulty.BIG) { _, _ -> listOf(read, set) }
            }
        }
        face(read.target.digital)
        ui.onNodeWithTag("question-replay").assertTextContains(read.question.text)
        val right = read.choices.indexOf(read.target)
        node("choice-${(right + 1) % 4}").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("hint").performClick()
        node("choice-$right").assert(hasStateDescription("רמז"))
        ui.onRoot().performKeyInput { pressKey(listOf(Key.One, Key.Two, Key.Three, Key.Four)[right]) }
        node("choice-$right").assert(hasStateDescription("נכון"))
        ui.onNodeWithTag("next-round").performClick()
        node("request").assertTextContains("3:15").assertTextContains("שלוש ורבע")
        node("check").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("hint").performClick()
        face("12:00").performTouchInput {
            swipe(center - Offset(0f, width * .23f), center + Offset(width * .23f, 0f), 300)
        }
        face("3:00")
        ui.onNodeWithTag("hint").assert(hasStateDescription("רמז מוסתר"))
        restore.emulateSavedInstanceStateRestore()
        face("3:00").performTouchInput {
            swipe(center - Offset(0f, width * .4f), center + Offset(width * .4f, 0f), 300)
        }
        face("3:15")
        // The right time needs no button once the hands rest on it.
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.mainClock.advanceTimeBy(1000)
        node("request").assert(hasStateDescription("נכון"))
        ui.onNodeWithTag("replay-rounds").performClick()
        face(read.target.digital)
    }

    @Test
    fun tapTheDialStepAcrossTwelveAndReplayTheRequestedTime() {
        val rounds = listOf(
            ClockRound(ClockTime(5), 5, ClockTime(715), emptyList()),
            ClockRound(ClockTime(540), 60, ClockTime(60), emptyList()),
            clockRounds(Difficulty.LITTLE, Random(12)).first(),
        )
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, true, {})) {
                ChallengeRounds(Game.CLOCK, {}, Difficulty.TEEN) { _, _ -> rounds }
            }
        }
        node("request").assertIsEnabled().performClick()
        ui.onNodeWithTag("question-replay").performClick()
        face("11:55")
        node("minute-plus").performClick()
        face("12:00")
        node("minute-minus").performClick()
        face("11:55")
        node("hour-plus").performClick()
        face("12:55")
        node("hour-minus").performClick()
        face("11:55").performTouchInput { click(center - Offset(0f, width * .315f)) }
        face("12:55").performTouchInput { click(center + Offset(width * .205f, -width * .355f)) }
        face("12:05")
        node("check").performClick()
        ui.onNodeWithTag("next-round").performClick()
        node("minute-plus").assertDoesNotExist()
        face("1:00").performTouchInput { click(center - Offset(width * .325f, 0f)) }
        face("9:00")
        node("check").performClick()
        ui.onNodeWithTag("next-round").performClick()
        node("listen-0").performClick()
        node("choice-${rounds.last().choices.indexOf(rounds.last().target)}").performClick()
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun voiceReadsHoursHalvesQuartersAndFiveMinuteSteps() {
        val questions = clockRounds(Difficulty.LITTLE, Random(0)).take(2).map { it.question }
        val values = listOf(0, 75, 150, 225, 365, 385, 715).map { ClockTime(it).reading() }
        NoaVoice(InstrumentationRegistry.getInstrumentation().targetContext.assets).use { voice ->
            for (reading in questions + values) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }
}
