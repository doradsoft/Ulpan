package com.doradsoft.ulpan

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.font.FontWeight
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.gates.findGate
import com.doradsoft.ulpan.gates.matchGates
import com.doradsoft.ulpan.gates.nameGate
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GatesScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun photo(gate: Gate) = ui.onNodeWithTag("photo-${gate.name}")
    private fun name(gate: Gate) = ui.onNodeWithTag("name-${gate.name}").assertTextContains(gate.label)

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
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
        val first = board()
        ui.onNodeWithText("לוח 1 מתוך 2").assertExists()
        photo(first[0]).performMouseInput { click() }
        name(first[1]).performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("נסו שוב").assertExists()
        assertEquals(first, board())

        val seen = mutableSetOf<Gate>()
        for (action in listOf("לשערים הבאים", "משחק נוסף")) {
            for (gate in board()) {
                if (seen.size == first.lastIndex) {
                    // A drag finishes board one without narration. Board two ends on a spoken tap.
                    val start = photo(gate).fetchSemanticsNode().boundsInRoot.center
                    val end = name(gate).fetchSemanticsNode().boundsInRoot.center
                    ui.onRoot().performTouchInput { swipe(start, end, 300) }
                } else {
                    name(gate).performClick()
                    photo(gate).performClick()
                }
                photo(gate).assertTextContains("✓")
                seen += gate
            }
            if (seen.size == Gate.entries.size) ui.awaitApplause() else ui.awaitStageApplause()
            ui.onNodeWithText(action).performClick()
        }
        assertEquals(Gate.entries.toSet(), seen)
        ui.onNodeWithText("לוח 1 מתוך 2").assertExists()
        ui.onNodeWithText("✓").assertDoesNotExist()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.libraryCard(Subcategory.READING, Game.GATES).assertHasClickAction()
    }

    @Test
    fun draggingBetweenOppositeCardsWorksInEitherDirection() {
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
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
            photo.assertTextContains("✓")
            ui.assertNoApplause()
        }
    }

    @Test
    fun wrongDragSpeaksRetryAndKeepsCorrectLines() {
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
        val gates = board()
        photo(gates[0]).performClick()
        name(gates[0]).performClick()
        val start = photo(gates[1]).fetchSemanticsNode().boundsInRoot.center
        val end = name(gates[2]).fetchSemanticsNode().boundsInRoot.center
        val lastCard = photo(gates.last()).fetchSemanticsNode().boundsInRoot
        ui.onNodeWithTag("sound-button").performClick().assertIsOff()
        ui.onRoot().performTouchInput { swipe(start, end, 300) }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("sound-button").performClick().assertIsOn()
        ui.onRoot().performTouchInput { swipe(start, end, 300) }
        val prompt = ui.onNodeWithText("נסו שוב")
        ui.waitUntil(timeoutMillis = 30_000) {
            val text = prompt.fetchSemanticsNode().config[SemanticsProperties.Text].single()
            text.spanStyles.isNotEmpty()
        }
        assertEquals(start, photo(gates[1]).fetchSemanticsNode().boundsInRoot.center)
        assertEquals(end, name(gates[2]).fetchSemanticsNode().boundsInRoot.center)
        assertEquals(lastCard, photo(gates.last()).fetchSemanticsNode().boundsInRoot)
        assertTrue(prompt.fetchSemanticsNode().boundsInRoot.top >= lastCard.bottom)
        photo(gates[0]).assertTextContains("✓")
        ui.onAllNodesWithText("✓").assertCountEquals(2)
        photo(gates[1]).performClick()
        prompt.assertDoesNotExist()
        name(gates[1]).performClick()
        ui.onAllNodesWithText("✓").assertCountEquals(4)
    }

    @Test
    fun instructionsPlayAutomaticallyAndContextQuestionsReplayWithoutMovingCards() {
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
        val gates = board()
        val card = photo(gates[0])
        val bounds = card.fetchSemanticsNode().boundsInRoot
        val prompt = ui.onNodeWithTag("question-replay")
        fun awaitReading(reading: Reading) {
            prompt.assertHasClickAction().assertTextEquals(reading.text)
            ui.waitUntil(timeoutMillis = 30_000) {
                val text = prompt.fetchSemanticsNode().config[SemanticsProperties.Text].single()
                text.spanStyles.any { it.start until it.end in reading.syllables }
            }
        }
        awaitReading(matchGates)
        card.performClick()
        prompt.performClick()
        awaitReading(nameGate)
        assertEquals(bounds, card.fetchSemanticsNode().boundsInRoot)
        name(gates[0]).performClick()
        name(gates[1]).performClick()
        prompt.performClick()
        awaitReading(findGate)
        assertEquals(bounds, card.fetchSemanticsNode().boundsInRoot)
        photo(gates[1]).performClick()
        for (gate in gates.drop(2)) {
            photo(gate).performClick()
            name(gate).performClick()
        }
        ui.onNodeWithText("לשערים הבאים").performClick()
        awaitReading(matchGates)
    }

    @Test
    fun numberAndLetterShortcutsSolveTheFirstBoard() {
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
        for (gate in board()) {
            val photoKey = photo(gate).shortcut("1234", listOf(Key.One, Key.Two, Key.Three, Key.Four))
            val nameKey = name(gate).shortcut("אבגד", listOf(Key.A, Key.B, Key.C, Key.D))
            ui.onRoot().performKeyInput { pressKey(photoKey) }
            ui.onRoot().performKeyInput { pressKey(nameKey) }
            photo(gate).assertTextContains("✓")
        }
        ui.onNodeWithText("לשערים הבאים").assertIsEnabled()
        ui.activityRule.scenario.recreate()
        board().forEach { photo(it).assertTextContains("✓") }
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithText("✓").assertDoesNotExist()
        ui.onNodeWithText("לוח 2 מתוך 2").assertExists()
        ui.onRoot().performKeyInput { pressKey(Key.Escape) }
        ui.libraryCard(Subcategory.READING, Game.GATES).assertHasClickAction()
    }

    @Test
    fun tapsHighlightTheSpokenSyllableAndReplayLockedCards() {
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
        val gate = board().first()
        fun awaitEmphasis(card: SemanticsNodeInteraction) {
            ui.waitUntil(timeoutMillis = 30_000) {
                card.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().any { label ->
                    label.text == gate.label && label.spanStyles.any { span ->
                        span.start until span.end in gate.reading.syllables &&
                            span.item.fontWeight == FontWeight.ExtraBold && span.item.fontSize.value > 1f
                    }
                }
            }
        }
        name(gate).performTouchInput { click() }
        awaitEmphasis(name(gate))
        photo(gate).performClick()
        photo(gate).assertTextContains("✓").performClick()
        awaitEmphasis(photo(gate))
        name(gate).assertTextContains("✓")
        ui.onAllNodesWithText("✓").assertCountEquals(2)
    }

    private fun SemanticsNodeInteraction.shortcut(badges: String, keys: List<Key>): Key {
        val texts = fetchSemanticsNode().config[SemanticsProperties.Text]
        val badge = texts.single { it.text.length == 1 && it.text.first() in badges }.text
        return keys[badges.indexOf(badge)]
    }
}
