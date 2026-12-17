package com.doradsoft.ulpan

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.quiz.questions
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class QuizScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Before
    fun openTrivia() {
        ui.onNodeWithText("טריוויה").performClick()
    }

    @Test
    fun mouseRetryTouchAnswerAndKeyboardAdvanceSurviveRecreation() {
        val first = questions.first()
        ui.onNodeWithText(first.alternatives.first()).performMouseInput { click() }
        ui.onNodeWithText("כמעט! נסו שוב").assertExists()
        ui.onNodeWithText(first.answer).performTouchInput { click() }
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText(first.explanation, substring = true).assertExists()
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithText(questions[1].quote).assertExists()
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        ui.onNodeWithText("1").assertDoesNotExist()
    }

    @Test
    fun completeAndReplay() {
        for ((index, question) in questions.withIndex()) {
            ui.onNodeWithText(question.answer).performClick()
            ui.onNodeWithText(question.explanation, substring = true).assertExists()
            val action = if (index == questions.lastIndex) "לסיום" else "לשאלה הבאה"
            ui.onNodeWithText(action).performClick()
        }
        ui.onNodeWithText("משחק נוסף").performClick()
        ui.onNodeWithText(questions.first().prompt).assertIsDisplayed()
    }
}
