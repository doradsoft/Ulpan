package com.doradsoft.ulpan.writing

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.input.ImeAction
import com.doradsoft.ulpan.MainActivity
import com.doradsoft.ulpan.awaitApplause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TypingScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun field() = ui.onNodeWithTag("typing-input")
    private fun input() = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun card() = ui.onNodeWithTag("typing-word")
    private fun target() = card().fetchSemanticsNode().config[SemanticsProperties.Text].single()

    @Test
    fun retryAfterRecreationAndFinishWithImeKeyboardAndTouch() {
        ui.onRoot().performKeyInput { pressKey(Key.Seven) }
        val check = ui.onNodeWithTag("typing-check")
        val seen = mutableSetOf<String>()
        repeat(5) { index ->
            ui.onNodeWithText("מילה ${index + 1} מתוך 5").assertExists()
            val word = target().text
            assertTrue(seen.add(word))
            field().assertIsFocused().assert(hasImeAction(ImeAction.Done))
            assertEquals("", input())
            check.assertIsNotEnabled()
            if (index == 0) {
                field().performImeAction()
                ui.onNodeWithText("נסו שוב").assertDoesNotExist()
                val incomplete = word.dropLast(1)
                field().performTextInput(incomplete)
                field().performImeAction()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithTag("next-round").assertDoesNotExist()
                ui.activityRule.scenario.recreate()
                assertEquals(word, target().text)
                assertEquals(incomplete, input())
                field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "המילה שונה מהדוגמה"))
                field().performTextReplacement(" $word\u05B0 ")
                field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
            } else {
                field().performTextInput(word)
            }
            check.assertIsEnabled()
            when (index) {
                1 -> field().performKeyInput { pressKey(Key.Enter) }
                2 -> field().performKeyInput { pressKey(Key.NumPadEnter) }
                3 -> check.performClick()
                else -> field().performImeAction()
            }
            check.assertIsNotEnabled()
            card().assertIsNotEnabled()
            if (index == 4) {
                ui.awaitApplause()
                ui.onNodeWithTag("replay-rounds").performClick()
            } else {
                val next = ui.onNodeWithTag("next-round").assertExists()
                if (index == 1) ui.onRoot().performKeyInput { pressKey(Key.Enter) }
                else next.performClick()
            }
        }
        ui.onNodeWithText("מילה 1 מתוך 5").assertExists()
        assertEquals("", input())
        field().assertIsFocused()
        check.assertIsNotEnabled()
    }

    @Test
    fun changingLevelClearsTheDraftAndTappingTheWordHighlightsASpokenLetter() {
        ui.onRoot().performKeyInput { pressKey(Key.Seven) }
        for ((level, lengths) in listOf("LITTLE" to 2..4, "TEEN" to 5..48)) {
            field().performTextInput("א")
            ui.onNodeWithTag("difficulty-button").performClick()
            ui.onNodeWithTag("level-BABY").assertIsNotEnabled()
            ui.onNodeWithTag("level-$level").performClick()
            assertTrue(target().length in lengths)
            assertEquals("", input())
        }
        card().performClick()
        ui.waitUntil(timeoutMillis = 30_000) {
            target().spanStyles.any { it.end - it.start == 1 }
        }
        ui.onNodeWithTag("sound-button").performClick()
        card().assertIsNotEnabled()
        ui.onNodeWithTag("question-replay").assertIsNotEnabled()
    }
}
