package com.doradsoft.ulpan.problems

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

class ProblemsScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun node(tag: String) = ui.onNodeWithTag("problem-$tag")
    private fun close() = ui.onNodeWithText("חזרה לפתרון").performClick()

    @Test fun travelNotesSurviveRetryAndRecreationButNeverDetermineTheAnswer() = checkNotes(Game.TRAVEL)

    @Test fun electricalNotesStayOnTheirOwnBoardAndDoNotAffectScoring() = checkNotes(Game.ELECTRIC_POWER)

    @Test fun littleOffersThreeChoicesAndKeepsTheStoryThroughHintAndRetry() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val book = ProblemBook(assets.open("problem_lines.tsv").bufferedReader().use { it.readText() })
        val level = Difficulty.LITTLE
        val story = book.deal(Game.WORD_PROBLEMS, level, Random(17)).first()
        val correct = story.choices.indexOf(story.answer)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, false, {})) {
                ChallengeRounds(Game.WORD_PROBLEMS, {}, level) { _, _ -> listOf(ProblemRound(story)) }
            }
        }
        repeat(3) { node("choice-$it").assertTextContains(story.choices[it]) }
        node("choice-3").assertDoesNotExist()
        ui.onNodeWithTag("word-picture").assertIsDisplayed()
        val picturedCounters = ui.onAllNodesWithTag("pictured-counters", useUnmergedTree = true)
        picturedCounters.assertCountEquals(3)
        node("line-3").assertDoesNotExist()
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithText(story.hint).assertExists()
        picturedCounters.assertCountEquals(4)
        node("choice-" + (correct + 1) % 3).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        node("line-0").assertTextContains(story.lines.first().text)
        node("choice-$correct").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    private fun checkNotes(game: Game) {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val book = ProblemBook(assets.open("problem_lines.tsv").bufferedReader().use { it.readText() })
        val level = Difficulty.TEEN
        val problems = book.deal(game, level, Random(31))
        val correct = problems.first().choices.indexOf(problems.first().answer)
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, false, {})) {
                ChallengeRounds(game, {}, level) { _, _ -> problems.map(::ProblemRound) }
            }
        }
        ui.onAllNodesWithTag("word-picture").assertCountEquals(if (game == Game.TRAVEL) 1 else 2)
        node("table").performClick()
        node("cell-0").performTextReplacement("789")
        node("cell-5").performTextReplacement("999")
        restore.emulateSavedInstanceStateRestore()
        node("cell-0").assertTextEquals("789")
        node("cell-5").assertTextEquals("999")
        close()
        node("choice-" + (correct + 1) % 4).performClick()
        node("table").performClick()
        node("cell-0").assertTextEquals("789")
        node("cell-1").assertTextEquals("")
        close()
        node("choice-$correct").performClick()
        ui.onNodeWithTag("next-round").performClick()
        node("table").performClick()
        node("cell-0").assertTextEquals("")
        node("cell-5").assertTextEquals("")
        close()
    }
}
