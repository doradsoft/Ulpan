package com.doradsoft.ulpan.quiz

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class QuizScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun fillOnlyIllustratesVisibleWordsAndAllChoicesEqually() {
        val voice = Reading("אכלתי ___.", "ʔaχˈalti mmmm")
        val quiz = Quiz("meal", "fill", voice.text, voice, "מה אוכלים?", "תפוח",
            listOf("ספר", "תפוח"), "-")
        ui.setContent {
            ChallengeRounds(Game.COMPLETE_SENTENCE, {}, Difficulty.LITTLE) { _, _ -> listOf(QuizRound(quiz)) }
        }
        val images = ui.onAllNodesWithTag("word-picture", useUnmergedTree = true)
        images.assertCountEquals(2)
        for (index in quiz.choices.indices) {
            ui.onNode(hasTestTag("word-picture") and hasAnyAncestor(hasTestTag("quiz-choice-$index")),
                useUnmergedTree = true).assertExists()
        }
        ui.onNodeWithTag("quiz-choice-1").performClick()
        ui.onNodeWithText("אכלתי תפוח.").assertExists()
        images.assertCountEquals(3)
    }

    @Test fun missingDotsAreRevealedOnlyWhenTheTwoGroupsAddUpToTheTotal() {
        ui.setContent { QuizScreen(Game.DOT_PUZZLES, {}, Difficulty.BIG) }
        val groups = ui.onAllNodes(!hasClickAction() and SemanticsMatcher("dot group") {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.singleOrNull()?.toIntOrNull() != null
        })
        fun counts() = groups.fetchSemanticsNodes().map {
            it.config[SemanticsProperties.ContentDescription].single().toInt()
        }.sorted()

        repeat(5) { round ->
            ui.onNodeWithText("?").assertExists()
            groups.assertCountEquals(2)
            val (given, total) = counts()
            val missing = total - given
            val correct = hasContentDescription(missing.toString()) and hasClickAction()
            if (round == 0) {
                ui.onNode(correct).performScrollTo().performTouchInput { longClick() }
                ui.onNodeWithText("נסו שוב").assertDoesNotExist()
                ui.onNodeWithTag("hint").performClick()
                ui.onNodeWithText("ספרו כמה נקודות צריך להוסיף כדי לקבל את הכמות למעלה").assertExists()
                val wrong = (0..3).map { ui.onNodeWithTag("quiz-choice-$it") }
                    .first { !correct.matches(it.fetchSemanticsNode()) }
                wrong.performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithText("?").assertExists()
                assertEquals(listOf(given, total), counts())
            }
            ui.onNode(correct).performClick().assertIsNotEnabled()
            ui.onNodeWithText("?").assertDoesNotExist()
            assertEquals(listOf(given, missing, total).sorted(), counts())
            if (round < 4) ui.onNodeWithTag("next-round").performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun fullQuestionAndCircledCountryAreAvailableBeforeAnyHint() {
        val voice = Reading("קוריאה הדרומית", "koʁˈeʔa hadʁomˈit")
        val quiz = Quiz("קוריאה הדרומית", "city", voice.text, voice, "אסיה", "סיאול",
            listOf("טוקיו", "סיאול", "אוסלו", "ורשה"), "127,37.6,kor")
        ui.setContent {
            ChallengeRounds(Game.CAPITALS, {}, Difficulty.TEEN) { _, _ -> listOf(QuizRound(quiz)) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals("מהי עיר הבירה של קוריאה הדרומית?")
        ui.onNodeWithTag("country-view").assertIsDisplayed()
        ui.onNodeWithTag("switch-map").performClick()
        ui.onNodeWithTag("world-view").assertIsDisplayed()
        ui.onNodeWithTag("switch-map").performClick()
        ui.onNodeWithTag("country-view").assertIsDisplayed()
        ui.onNodeWithTag("quiz-choice-1").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun analogyKeepsTheQuestionUntilTheCorrectWordIsChosen() {
        val text = "דוב ← פרווה\nנחש ← ?"
        val voice = Reading("דוב ← פרווה נחש ← ?", "dˈov mul paʁvˈa naχˈaʃ mul mˈa")
        val quiz = Quiz("cover", "word", text, voice, "מה מכסה את הגוף?", "קשקשים",
            listOf("נוצות", "קשקשים", "קוצים"), "-")
        ui.setContent {
            ChallengeRounds(Game.WORD_RELATIONS, {}, Difficulty.LITTLE) { _, _ -> listOf(QuizRound(quiz)) }
        }
        // Previewing a distractor or the solution must leave the full question in play.
        for (index in quiz.choices.indices) {
            ui.onNodeWithTag("quiz-choice-$index").performScrollTo().performTouchInput { longClick() }
            ui.onNodeWithText("נסו שוב").assertDoesNotExist()
            ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
            ui.onNodeWithText(text).assertExists()
        }
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithText(quiz.clue).assertExists()
        ui.onNodeWithTag("quiz-choice-0").performScrollTo().performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithText(text).assertExists()
        ui.onNodeWithTag("quiz-choice-1").performScrollTo().performTouchInput { click() }
        ui.onNodeWithText("דוב ← פרווה\nנחש ← קשקשים").assertExists()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
