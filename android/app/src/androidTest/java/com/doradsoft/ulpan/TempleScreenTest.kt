package com.doradsoft.ulpan

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.temple.CourtGate
import com.doradsoft.ulpan.temple.courtQuestion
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
    fun sixChoicesSurviveRecreationAndReturningToBigKeepsCompletedSteps() {
        ui.libraryCard(Subcategory.MISHNA, Game.TEMPLE).performClick()
        val first = gates("court-").single()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BABY").assertIsNotEnabled()
        ui.onNodeWithTag("level-LITTLE").assertIsNotEnabled()
        ui.onNodeWithTag("level-TEEN").performClick()
        assertEquals(first, gates("court-").single())
        val options = gates("answer-")
        assertEquals(6, options.toSet().size)
        options.forEach { answer(it).assertTextContains(it.label) }
        ui.activityRule.scenario.recreate()
        assertEquals(options, gates("answer-"))
        ui.onRoot().performKeyInput { pressKey(Key.Six) }
        ui.onNode(hasText("לשער הבא") or hasText("נסו שוב")).assertExists()
        answer(first).performClick()
        ui.onNodeWithText("לשער הבא").performClick()
        val second = gates("court-").single()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BIG").performClick()
        assertEquals(second, gates("court-").single())
        assertEquals(4, gates("answer-").size)
        ui.onNodeWithTag("step-0").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "הושלם"))
    }

    @Test
    fun hintLabelsAllThirteenGatesWithoutAnsweringTheSkippedStep() {
        ui.libraryCard(Subcategory.MISHNA, Game.TEMPLE).performClick()
        answer(gates("court-").single()).performClick()
        val step = ui.onNodeWithTag("step-10")
        step.performClick().assertIsSelected()
        val gate = gates("court-").single()
        val choices = gates("answer-")
        ui.onNodeWithTag("hint").assert(hasAnyAncestor(hasTestTag("game-toolbar")))
            .assertTextContains("רמז").performClick()
        ui.onNodeWithTag("hint-map").assertIsDisplayed()
        val inDialog = hasAnyAncestor(isDialog())
        for (item in CourtGate.entries) {
            val label = ui.onNode(hasText(item.label) and inDialog)
            if (item == gate) label.assertIsSelected() else label.assertIsNotSelected()
        }
        ui.onNode(hasText("סגירה") and inDialog).performClick()
        ui.onNodeWithTag("hint-map").assertDoesNotExist()

        val done = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "הושלם")
        for (i in CourtGate.entries.indices) {
            ui.onNodeWithTag("step-$i").assert(if (i == 0) done else !done)
        }
        step.assertIsSelected()
        assertEquals(gate, gates("court-").single())
        assertEquals(choices, gates("answer-"))
        val sign = ui.onNodeWithTag("question-replay").assertTextEquals(courtQuestion.text)
        sign.performClick()
        ui.waitUntil(timeoutMillis = 30_000) {
            sign.fetchSemanticsNode().config[SemanticsProperties.Text].single().spanStyles.isNotEmpty()
        }
        answer(gate).performClick()
        step.assert(done)
    }

    @Test
    fun tappingAnArchAndAStepPreservesTheFirstAnswer() {
        ui.libraryCard(Subcategory.MISHNA, Game.TEMPLE).performClick()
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
        ui.libraryCard(Subcategory.MISHNA, Game.TEMPLE).performClick()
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
            if (index == 0) ui.awaitStageApplause()
            if (index == 12) {
                ui.onNodeWithTag("step-11").assertIsSelected()
                ui.onNodeWithText("שער 13 מתוך 13").assertExists()
                ui.awaitApplause()
            }
            if (index == 0) ui.onRoot().performKeyInput { pressKey(Key.Enter) }
            else next.performClick()
        }
        assertEquals(CourtGate.entries.toSet(), seen)
        assertEquals(6, seen.count { it.extra })
        ui.onNodeWithText("משחק נוסף").assertDoesNotExist()
        answer(gates("court-").single()).assertIsEnabled()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.libraryCard(Subcategory.MISHNA, Game.TEMPLE).assertHasClickAction()
    }

    @Test
    fun replayQuestionAndZoomAerialWithoutChangingGate() {
        ui.libraryCard(Subcategory.MISHNA, Game.TEMPLE).performClick()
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
