package com.doradsoft.ulpan

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.gates.Gate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GatesScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun photo(gate: Gate) = ui.onNodeWithTag("photo-${gate.name}")
    private fun name(gate: Gate) = ui.onNode(hasText(gate.label) and hasClickAction())

    private fun board(): List<Gate> {
        val photos = ui.onAllNodes(SemanticsMatcher("gate photo") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("photo-") == true
        })
        return photos.assertCountEquals(4).fetchSemanticsNodes().map {
            Gate.valueOf(it.config[SemanticsProperties.TestTag].removePrefix("photo-"))
        }
    }

    @Test
    fun retryMatchBothBoardsReplayAndReturnHome() {
        ui.onNodeWithText("מתחילים לשחק").performClick()
        val first = board()
        photo(first[0]).performMouseInput { click() }
        name(first[1]).performTouchInput { click() }
        ui.onNodeWithText("עדיין לא מתאים. נסו שוב").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("עדיין לא מתאים. נסו שוב").assertExists()
        assertEquals(first, board())

        val seen = mutableSetOf<Gate>()
        for (action in listOf("לשערים הבאים", "משחק נוסף")) {
            for (gate in board()) {
                name(gate).performClick()
                photo(gate).performClick()
                photo(gate).assertIsNotEnabled()
                seen += gate
            }
            ui.onNodeWithText(action).performClick()
        }
        assertEquals(Gate.entries.toSet(), seen)
        board().forEach { photo(it).assertIsEnabled() }
        ui.onNodeWithText("הביתה").performClick()
        ui.onNodeWithText("מתחילים לשחק").assertHasClickAction()
    }

    @Test
    fun draggingBetweenOppositeCardsWorksInEitherDirection() {
        ui.onNodeWithText("מתחילים לשחק").performClick()
        val gates = board()
        for (i in 0..1) {
            val photo = photo(gates[i])
            val label = name(gates[i])
            val from = if (i == 0) photo else label
            val to = if (i == 0) label else photo
            val start = from.fetchSemanticsNode().boundsInRoot.center
            val end = to.fetchSemanticsNode().boundsInRoot.center
            if (i == 0) {
                ui.onRoot().performTouchInput { swipe(start, end, 400) }
            } else {
                // A fast PC drag may deliver its first move over the target card.
                ui.onRoot().performMouseInput {
                    moveTo(start)
                    press()
                    moveTo(end)
                    release()
                }
            }
            photo.assertIsNotEnabled()
        }
    }

    @Test
    fun numericShortcutsOpenAndSolveTheFirstBoard() {
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        for (gate in board()) {
            val photoKey = photo(gate).shortcut()
            val nameKey = name(gate).shortcut()
            ui.onRoot().performKeyInput { pressKey(photoKey) }
            ui.onRoot().performKeyInput { pressKey(nameKey) }
            photo(gate).assertIsNotEnabled()
        }
        ui.onNodeWithText("לשערים הבאים").assertIsEnabled()
        ui.activityRule.scenario.recreate()
        board().forEach { photo(it).assertIsNotEnabled() }
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        board().forEach { photo(it).assertIsEnabled() }
        ui.onNodeWithText("4 מתוך 8").assertExists()
        ui.onRoot().performKeyInput { pressKey(Key.Escape) }
        ui.onNodeWithText("מתחילים לשחק").assertHasClickAction()
    }

    private fun SemanticsNodeInteraction.shortcut(): Key {
        val texts = fetchSemanticsNode().config[SemanticsProperties.Text]
        val digit = texts.mapNotNull { it.text.toIntOrNull() }.single()
        return listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight)[digit - 1]
    }
}
