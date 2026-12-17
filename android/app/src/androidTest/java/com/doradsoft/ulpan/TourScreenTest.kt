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

class TourScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun gatesWithTag(prefix: String): List<Gate> =
        ui.onAllNodes(SemanticsMatcher("gate tagged $prefix") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
        }).fetchSemanticsNodes().map {
            Gate.valueOf(it.config[SemanticsProperties.TestTag].removePrefix(prefix))
        }

    private fun arrive(): Gate {
        ui.mainClock.advanceTimeBy(1_800)
        val gate = gatesWithTag("stop-").single()
        val options = gatesWithTag("option-")
        assertEquals(4, options.toSet().size)
        options.forEach { option(it).assertTextContains(it.label) }
        option(gate).assertIsEnabled()
        return gate
    }

    private fun option(gate: Gate) = ui.onNodeWithTag("option-${gate.name}")

    @Test
    fun retryVisitEveryGateReplayAndReturnHome() {
        ui.onRoot().performKeyInput { pressKey(Key.Two) }
        val seen = mutableSetOf<Gate>()
        for (i in Gate.entries.indices) {
            val gate = arrive()
            seen += gate
            if (i == 0) {
                option(gatesWithTag("option-").first { it != gate }).performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithText("לשער הבא").assertDoesNotExist()
                ui.onNodeWithTag("stop-${gate.name}").assertExists()
            }
            option(gate).performClick()
            ui.onNodeWithText("נסו שוב").assertDoesNotExist()
            val action = if (i == Gate.entries.lastIndex) "סיבוב נוסף" else "לשער הבא"
            val next = ui.onNodeWithText(action).assertIsEnabled()
            if (i == 0) ui.onRoot().performKeyInput { pressKey(Key.Enter) }
            else next.performClick()
        }
        assertEquals(Gate.entries.toSet(), seen)
        arrive()
        ui.onNodeWithText("שער 1 מתוך 8").assertExists()
        ui.onNodeWithText("סיבוב נוסף").assertDoesNotExist()
        ui.onNodeWithText("הביתה").performClick()
        ui.onNodeWithText("סיבוב שערים").assertHasClickAction()
    }

    @Test
    fun switchBetweenRouteAndAerialThenReopenFromPreview() {
        ui.onNodeWithText("סיבוב שערים").performClick()
        val gate = arrive()
        val map = ui.onNodeWithTag("tour-expanded-map")
        val aerial = ui.onNodeWithTag("tour-aerial")
        ui.onNodeWithTag("tour-map").performClick()
        map.assertIsDisplayed()
        ui.onNode(hasText("תצלום אוויר") and isSelectable()).performClick()
        aerial.assertIsDisplayed().assertContentDescriptionEquals("הר הבית במבט מדרום")
            .performTouchInput { doubleClick() }
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "250%"))
        ui.onNodeWithText("מפת המסלול").performClick()
        map.assertIsDisplayed()
        aerial.assertDoesNotExist()
        ui.onNodeWithText("סגירה").performClick()

        ui.onNodeWithTag("aerial-preview").performClick()
        aerial.assertIsDisplayed()
        map.assertDoesNotExist()
        ui.onNodeWithText("סגירה").performClick()
        aerial.assertDoesNotExist()
        ui.onNodeWithTag("stop-${gate.name}").assertIsDisplayed()
    }

    @Test
    fun dragNameToGate() {
        ui.onNodeWithText("סיבוב שערים").performClick()
        val gate = arrive()
        option(gatesWithTag("option-").first { it != gate }).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("stop-${gate.name}").assertIsDisplayed()
        val start = option(gate).fetchSemanticsNode().boundsInRoot.center
        val end = ui.onNodeWithTag("stop-${gate.name}").fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(start, end, 400) }
        ui.onNodeWithText("לשער הבא").assertIsEnabled()
    }
}
