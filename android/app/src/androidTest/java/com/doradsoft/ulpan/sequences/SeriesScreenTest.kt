package com.doradsoft.ulpan.sequences

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SeriesScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun term(i: Int) = ui.onNodeWithTag("series-term-$i")
    private fun choice(i: Int) = ui.onNodeWithTag("series-choice-$i")
    private fun x(i: Int) = term(i).fetchSemanticsNode().boundsInRoot.center.x

    @Test fun symbolPatternRunsRightToLeftAndHintKeepsTheSlotEmpty() {
        val puzzle = SeriesPuzzle(listOf(0, 2, 0, 2, 0, 2), listOf(0, 2), 2)
        ui.setContent {
            ChallengeRounds(Game.SYMBOL_SERIES, {}, Difficulty.BABY) { _, _ -> listOf(SeriesRound(puzzle)) }
        }
        assertTrue(x(0) > x(1))
        term(0).assertContentDescriptionEquals("עיגול").performClick()
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithText(puzzle.rule).assertExists()
        ui.onNodeWithText("?").assertExists()
        choice(0).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        choice(1).performClick()
        term(5).assertContentDescriptionEquals("כוכב")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun decreasingSequenceStaysLeftToRightInHebrew() {
        val puzzle = SeriesPuzzle(listOf(10, 6, 2, -2, -6), listOf(-4, -6, -7, -8))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.ARITHMETIC_SERIES, {}, Difficulty.TEEN) { _, _ -> listOf(SeriesRound(puzzle)) }
            }
        }
        assertTrue(x(0) < x(1))
        term(3).assertTextEquals("−2").performClick()
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithText("בכל צעד מחסרים 4").assertExists()
        ui.onNodeWithText("?").assertExists()
        choice(1).performClick()
        term(4).assertTextEquals("−6")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
