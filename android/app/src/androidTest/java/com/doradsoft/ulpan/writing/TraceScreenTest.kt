package com.doradsoft.ulpan.writing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.awaitApplause
import org.junit.Rule
import org.junit.Test

class TraceScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun demonstrateRetryUndoRestoreAndFinishOnTouchAndMouse() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.TRACE, {}, Difficulty.TEEN) { level, _ ->
                listOf('ד', 'ב').map { ch -> TraceRound(traceLetters.single { it.letter == ch }, level) }
            }
        }
        val pad = ui.onNodeWithTag("trace-pad")
        val undo = ui.onNodeWithTag("trace-undo")
        fun checkStep(step: String) = pad.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, step))
        fun top() = pad.performTouchInput {
            swipe(Offset(width * .24f, height * .20f), Offset(width * .76f, height * .20f), 320)
        }
        ui.onNodeWithTag("trace-demo").performClick()
        ui.mainClock.advanceTimeBy(2_000)
        checkStep("קו 1 מתוך 2")
        undo.assertIsNotEnabled()
        top()
        checkStep("קו 2 מתוך 2")
        undo.performClick()
        checkStep("קו 1 מתוך 2")
        top()
        restore.emulateSavedInstanceStateRestore()
        checkStep("קו 2 מתוך 2")
        pad.performTouchInput {
            swipe(Offset(width * .64f, height * .80f), Offset(width * .64f, height * .20f), 300)
        }
        ui.onNodeWithText("נסו שוב").assertExists()
        checkStep("קו 2 מתוך 2")
        pad.performMouseInput {
            moveTo(Offset(width * .64f, height * .20f))
            press()
            moveTo(Offset(width * .64f, height * .80f))
            release()
        }
        checkStep("הושלם")
        ui.onNodeWithTag("next-round").performClick()
        pad.performTouchInput {
            down(Offset(width * .26f, height * .20f))
            moveTo(Offset(width * .63f, height * .20f))
            moveTo(Offset(width * .67f, height * .32f))
            moveTo(Offset(width * .67f, height * .80f))
            up()
        }
        checkStep("קו 2 מתוך 2")
        pad.performTouchInput {
            swipe(Offset(width * .77f, height * .80f), Offset(width * .23f, height * .80f), 300)
        }
        ui.awaitApplause()
        ui.onNodeWithTag("replay-rounds").performClick()
        checkStep("קו 1 מתוך 2")
        undo.assertIsNotEnabled()
    }
}
