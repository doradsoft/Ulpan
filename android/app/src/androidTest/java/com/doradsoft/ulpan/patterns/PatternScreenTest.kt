package com.doradsoft.ulpan.patterns

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PatternScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun continuousPictureKeepsPhysicalOrderAndHintPreservesTheQuestion() {
        val puzzle = PatternPuzzle("chevron", 3, "השלימו את התמונה", "עקבו אחרי הפסים",
            (0..8).toList(), 4, listOf(9, 4, 10))
        ui.setContent {
            ChallengeRounds(Game.PATTERN_PATCH, {}, Difficulty.LITTLE) { _, _ ->
                listOf(PatternRound(Game.PATTERN_PATCH, puzzle))
            }
        }
        fun x(index: Int) = ui.onNodeWithTag("pattern-cell-$index").fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(x(0) < x(1))
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithText(puzzle.clue).assertExists()
        ui.onNodeWithText("?").assertExists()
        ui.onNodeWithTag("pattern-choice-0").performScrollTo().performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("pattern-choice-1").performClick()
        ui.onNodeWithText("?").assertDoesNotExist()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun foldingStepsReadRightToLeft() {
        ui.setContent { PatternScreen(Game.PAPER_FOLDING, {}, Difficulty.TEEN) }
        fun x(index: Int) = ui.onNodeWithTag("pattern-cell-$index").fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(x(0) > x(4))
        ui.onNodeWithTag("pattern-choice-3").assertExists()
    }
}
