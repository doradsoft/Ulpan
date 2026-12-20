package com.doradsoft.ulpan.fractions

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.MainActivity
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.awaitApplause
import com.doradsoft.ulpan.libraryCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScalesScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tag(side: String) = ui.onAllNodes(SemanticsMatcher(side) {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("scale-$side-") == true
    }).fetchSemanticsNodes().single().config[SemanticsProperties.TestTag]

    private fun value(tag: String): Double {
        val (n, d) = tag.split('-').takeLast(2)
        ui.onNodeWithTag(tag).assertTextContains(n).assertTextContains(d)
        return n.toDouble() / d.toDouble()
    }

    @Test
    fun heavierPanDescendsEqualPansStayLevelAndReplayResetsTheBeam() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.SCALES).performClick()
        repeat(5) { index ->
            val leftTag = tag("left")
            val rightTag = tag("right")
            val left = ui.onNodeWithTag(leftTag)
            val right = ui.onNodeWithTag(rightTag)
            fun centers() = left.fetchSemanticsNode().boundsInRoot.center to
                right.fetchSemanticsNode().boundsInRoot.center
            val (a, b) = centers()
            assertTrue(a.x < b.x)
            assertEquals(a.y, b.y, 1f)
            val difference = value(leftTag).compareTo(value(rightTag))
            val correct = when (difference) {
                1 -> "LEFT"
                -1 -> "RIGHT"
                else -> "EQUAL"
            }
            if (index == 0) {
                ui.onNodeWithTag(if (correct == "LEFT") "compare-RIGHT" else "compare-LEFT").performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.activityRule.scenario.recreate()
                ui.onNodeWithText("נסו שוב").assertExists()
                assertEquals(leftTag, tag("left"))
                assertEquals(rightTag, tag("right"))
            }
            ui.onNodeWithTag("compare-$correct").performClick().assertIsNotEnabled()
            if (index == 4) ui.awaitApplause()
            ui.mainClock.advanceTimeBy(1_500)
            val (afterLeft, afterRight) = centers()
            assertEquals(difference, afterLeft.y.compareTo(afterRight.y))
            ui.onNodeWithTag(if (index == 4) "replay-rounds" else "next-round").performClick()
        }
        ui.onNodeWithTag("compare-EQUAL").assertIsEnabled()
        ui.onNodeWithTag("scale-beam").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "ממתינים לתשובה"))
    }

    @Test
    fun bothPansReadAloudWithoutAnsweringTheQuestion() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.SCALES).performClick()
        for (side in listOf("left", "right")) {
            val pan = ui.onNodeWithTag(tag(side))
            pan.performClick()
            ui.waitUntil(timeoutMillis = 30_000) {
                pan.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty()
                    .any { it.spanStyles.isNotEmpty() }
            }
            ui.onNodeWithTag("compare-EQUAL").assertIsEnabled()
            ui.onNodeWithTag("next-round").assertDoesNotExist()
        }
    }
}
