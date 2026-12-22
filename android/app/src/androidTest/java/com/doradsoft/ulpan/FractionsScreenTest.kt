package com.doradsoft.ulpan

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.fractions.extraWeights
import com.doradsoft.ulpan.fractions.fractionPrompts
import com.doradsoft.ulpan.fractions.fractionsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FractionsScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun cakes(size: Int): List<String> =
        ui.onAllNodes(SemanticsMatcher("cake") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("cake-") == true
        }).assertCountEquals(size).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.TestTag].removePrefix("cake-")
        }

    @Test
    fun matchBothBoardsWithRetryDragAndReplay() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.FRACTIONS).performClick()
        ui.onNodeWithTag("question-replay").assertTextEquals(fractionPrompts.instruction.text)
        val first = cakes(3)
        ui.onNodeWithTag("cake-${first[0]}").performClick()
        ui.onNodeWithTag("question-replay").assertTextEquals(fractionPrompts.chooseSecond.text)
        ui.onNodeWithTag("fraction-${first[1]}").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.activityRule.scenario.recreate()
        assertEquals(first, cakes(3))
        val seen = mutableSetOf<String>()
        for (button in listOf("לעוגות הבאות", "משחק נוסף")) {
            for (key in cakes(3)) {
                val cake = ui.onNodeWithTag("cake-$key")
                val number = ui.onNodeWithTag("fraction-$key")
                number.assertTextContains(key.substringBefore('-')).assertTextContains(key.substringAfter('-'))
                if (seen.isEmpty()) {
                    val start = cake.fetchSemanticsNode().boundsInRoot.center
                    val end = number.fetchSemanticsNode().boundsInRoot.center
                    ui.onRoot().performTouchInput { swipe(start, end, 300) }
                } else {
                    number.performClick()
                    ui.onNodeWithTag("question-replay").assertTextEquals(fractionPrompts.chooseFirst.text)
                    cake.performClick()
                }
                cake.assertTextContains("✓")
                number.assertTextContains("✓")
                seen += key
            }
            ui.onNodeWithText(button).performClick()
        }
        assertEquals(6, seen.size)
        val validKeys = (fractionsFor(Difficulty.BIG) + extraWeights).map { it.key }.toSet()
        assertTrue(seen.all { it in validKeys })
        ui.onNodeWithText("לוח 1 מתוך 2").assertExists()
        ui.onNodeWithText("✓").assertDoesNotExist()
    }

    @Test
    fun levelControlsChangePairCountAndBothSidesReadTheFractionAloud() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.FRACTIONS).performClick()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BABY").assertIsNotEnabled()
        ui.onNodeWithTag("level-LITTLE").performClick()
        val key = cakes(2).first()
        val reading = fractionsFor(Difficulty.LITTLE).single { it.key == key }.reading
        for (side in listOf("cake", "fraction")) {
            val card = ui.onNodeWithTag("$side-$key")
            card.performClick()
            ui.waitUntil(timeoutMillis = 30_000) {
                card.fetchSemanticsNode().config[SemanticsProperties.Text].any { text ->
                    text.text == reading.text && text.spanStyles.any { it.start until it.end in reading.syllables }
                }
            }
        }
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-TEEN").performClick()
        cakes(4)
        ui.onNodeWithText("✓").assertDoesNotExist()
    }
}
