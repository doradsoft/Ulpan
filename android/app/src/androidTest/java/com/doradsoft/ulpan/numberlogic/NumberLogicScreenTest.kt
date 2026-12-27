package com.doradsoft.ulpan.numberlogic

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NumberLogicScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun choice(index: Int) = ui.onNodeWithTag("number-logic-choice-$index")
    private fun SemanticsNodeInteraction.value() =
        fetchSemanticsNode().config[SemanticsProperties.Text].first().text

    @Test fun compareBothSidesInReadingOrderAndRetryWithoutLosingTheQuestion() {
        ui.setContent { NumberLogicScreen(Game.INEQUALITIES, {}, Difficulty.LITTLE) }
        val signs = mutableListOf<String>()
        repeat(5) { round ->
            val left = ui.onNodeWithTag("comparison-side-0")
            val right = ui.onNodeWithTag("comparison-side-1")
            assertTrue(left.fetchSemanticsNode().boundsInRoot.right < right.fetchSemanticsNode().boundsInRoot.left)
            val a = left.value().toInt()
            val b = right.value().toInt()
            val sign = if (a < b) "<" else if (a > b) ">" else "="
            signs += sign
            val options = (0..2).map { choice(it).value() }
            assertEquals(setOf("<", "=", ">"), options.toSet())
            val correct = choice(options.indexOf(sign))
            ui.onNodeWithText("?").assertExists()
            if (round == 0) {
                correct.performScrollTo().performTouchInput { longClick() }
                ui.onNodeWithText("נסו שוב").assertDoesNotExist()
                val hint = "הפתח פונה לצד שיש בו יותר נקודות. לשוויון בחרו בסימן ="
                ui.onNodeWithTag("hint").performClick()
                ui.onNodeWithText(hint).assertExists()
                choice(options.indexOfFirst { it != sign }).performClick().assertTextContains("×")
                ui.onNodeWithText(hint).assertDoesNotExist()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithText("?").assertExists()
                assertEquals(a.toString(), left.value())
                assertEquals(b.toString(), right.value())
            }
            correct.performClick().assertTextContains("✓").assertIsNotEnabled()
            ui.onNodeWithText("?").assertDoesNotExist()
            // The sign now appears between the quantities as well as on the chosen button.
            ui.onAllNodesWithText(sign).assertCountEquals(2)
            ui.onNodeWithTag(if (round == 4) "replay-rounds" else "next-round").performClick()
        }
        assertEquals(listOf("<", "<", "=", ">", ">"), signs.sorted())
        ui.onNodeWithText("?").assertExists()
        ui.onNodeWithTag("hint").assertIsEnabled()
    }

    @Test fun eachDiagramRevealsOnlyTheMissingCellAfterSolving() {
        ui.setContent { NumberLogicScreen(Game.NUMBER_FIGURES, {}, Difficulty.BIG) }
        val shapes = mutableSetOf<Pair<Int, Int>>()
        repeat(5) { round ->
            val board = ui.onNode(hasContentDescription(", ", substring = true) and
                hasContentDescription("?", substring = true))
            val description = board.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
            assertEquals(1, description.count { it == '?' })
            val rows = description.split(". ").map { it.split(", ") }
            shapes += rows.size to rows.first().size
            val answer = (0..3).single { index ->
                val candidate = choice(index).value()
                followsRule(rows.map { row -> row.map { if (it == "?") candidate.toInt() else it.toInt() } })
            }
            val completed = description.replace("?", choice(answer).value())
            if (round == 0) {
                choice((answer + 1) % 4).performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                board.assertContentDescriptionEquals(description)
                ui.onNodeWithTag("next-round").assertDoesNotExist()
            }
            choice(answer).performClick()
            ui.onNodeWithContentDescription(completed).assertExists()
            if (round < 4) ui.onNodeWithTag("next-round").performClick()
        }
        assertEquals(setOf(6 to 2, 5 to 2, 3 to 5, 4 to 3, 3 to 3), shapes)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    // Test each offered number against the visible examples, independently of the dealer.
    private fun followsRule(rows: List<List<Int>>): Boolean = when (rows.first().size) {
        5 -> rows.all { it.take(4).sum() == it.last() } // houses
        3 -> rows.all { it[0] * it[1] == it[2] } // pairs and triangles at BIG
        2 -> { // steps and machines have one constant rate of change
            val (x, y) = rows[0]
            val dx = rows[1][0] - x
            val dy = rows[1][1] - y
            rows.all { (a, b) -> (b - y) * dx == (a - x) * dy }
        }
        else -> error("Unexpected diagram: $rows")
    }
}
