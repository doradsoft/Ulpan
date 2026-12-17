package com.doradsoft.ulpan

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.temple.CourtGate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TempleScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun gates(prefix: String): List<CourtGate> =
        ui.onAllNodes(SemanticsMatcher("gate tagged $prefix") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
        }).fetchSemanticsNodes().map {
            CourtGate.valueOf(it.config[SemanticsProperties.TestTag].removePrefix(prefix))
        }

    private fun answer(gate: CourtGate) = ui.onNodeWithTag("answer-${gate.name}")

    @Test
    fun tappingAnArchAndAStepPreservesTheFirstAnswer() {
        ui.onRoot().performKeyInput { pressKey(Key.Three) }
        val first = gates("court-").single()
        answer(first).performClick()
        val other = CourtGate.entries.first { it != first }
        ui.onNodeWithTag("arch-${other.name}").performClick()
        ui.onNodeWithTag("court-${other.name}").assertIsDisplayed()
        ui.onNodeWithTag("step-0").assertIsNotSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "הושלם"))
            .performClick()
        ui.onNodeWithTag("court-${first.name}").assertIsDisplayed()
        ui.onNodeWithText("לשער הבא").assertIsEnabled()
    }

    @Test
    fun retrySolveAllThirteenGatesAndStartAnotherGame() {
        ui.onRoot().performKeyInput { pressKey(Key.Three) }
        val seen = mutableSetOf<CourtGate>()
        repeat(13) { index ->
            if (index == 11) ui.onNodeWithTag("step-12").performClick()
            val gate = gates("court-").single()
            seen += gate
            val choices = gates("answer-")
            assertEquals(4, choices.size)
            assertEquals(4, choices.toSet().size)
            choices.forEach { answer(it).assertTextContains(it.label) }
            assertEquals(gate.extra, gate.label.startsWith("(") && gate.label.endsWith(")"))
            if (index == 0) {
                answer(choices.first { it != gate }).performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithText("לשער הבא").assertDoesNotExist()
                assertEquals(gate, gates("court-").single())
            }
            answer(gate).performClick()
            ui.onNodeWithText("נסו שוב").assertDoesNotExist()
            val next = ui.onNodeWithText(if (index == 12) "משחק נוסף" else "לשער הבא")
            next.assertIsEnabled()
            if (index == 12) {
                ui.onNodeWithTag("step-11").assertIsSelected()
                ui.onNodeWithText("שער 13 מתוך 13").assertExists()
            }
            if (index == 0) ui.onRoot().performKeyInput { pressKey(Key.Enter) }
            else next.performClick()
        }
        assertEquals(CourtGate.entries.toSet(), seen)
        assertEquals(6, seen.count { it.extra })
        ui.onNodeWithText("משחק נוסף").assertDoesNotExist()
        answer(gates("court-").single()).assertIsEnabled()
        ui.onNodeWithText("הביתה").performClick()
        ui.onNodeWithText(Game.TEMPLE.title).assertHasClickAction()
    }

    @Test
    fun replayQuestionAndZoomAerialWithoutChangingGate() {
        ui.onNodeWithText(Game.TEMPLE.title).performClick()
        val gate = gates("court-").single()
        ui.onNodeWithText("איזה שער מסומן?").assertExists()
        ui.onNodeWithTag("question-replay").performClick()
        ui.onNodeWithTag("aerial-preview").performClick()
        val photo = ui.onNodeWithTag("temple-aerial")
        photo.assertIsDisplayed().assertContentDescriptionEquals("הר הבית במבט מדרום")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "100%"))
            .performTouchInput { doubleClick() }
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "250%"))
        ui.onNodeWithText("סגירה").performClick()
        photo.assertDoesNotExist()
        assertEquals(gate, gates("court-").single())
        answer(gate).assertIsEnabled()
    }
}
