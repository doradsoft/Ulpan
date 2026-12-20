package com.doradsoft.ulpan

import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.tour.tourQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TourScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun openTour() {
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).assertIsDisplayed().performClick()
    }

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
    fun changingLevelsKeepsTheRouteAndLimitsKeyboardPicksToTheVisibleOptions() {
        openTour()
        val first = arrive()
        // Change levels before starting the real-time countdown on this stop.
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BABY").assertIsNotEnabled()
        ui.onNodeWithTag("level-LITTLE").performClick()
        assertEquals(first, gatesWithTag("stop-").single())
        assertEquals(2, gatesWithTag("option-").size)
        option(first).performClick()
        ui.onNodeWithText("לשער הבא").performClick()
        ui.mainClock.advanceTimeBy(1_800)
        val second = gatesWithTag("stop-").single()
        ui.onRoot().performKeyInput { pressKey(Key.Six) }
        val feedback = hasText("לשער הבא") or hasText("נסו שוב")
        ui.onNode(feedback).assertDoesNotExist()

        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-TEEN").performClick()
        assertEquals(second, gatesWithTag("stop-").single())
        val options = gatesWithTag("option-")
        assertEquals(6, options.toSet().size)
        options.forEach { option(it).assertTextContains(it.label) }
        ui.onNodeWithTag("step-0").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "הושלם"))
        ui.onRoot().performKeyInput { pressKey(Key.Six) }
        ui.onNode(feedback).assertExists()
        option(second).performClick()
        ui.onNodeWithText("לשער הבא").assertIsEnabled()
    }

    @Test
    fun hintLabelsAllEightGatesWithoutAnsweringTheSkippedStop() {
        openTour()
        option(arrive()).performClick()
        val step = ui.onNodeWithTag("step-5")
        step.performClick().assertIsSelected()
        val gate = gatesWithTag("stop-").single()
        val choices = gatesWithTag("option-")
        ui.onNodeWithTag("hint").assert(hasAnyAncestor(hasTestTag("game-toolbar")))
            .assertTextContains("רמז").performClick()
        ui.onNodeWithTag("hint-map").assertIsDisplayed()
        val photo = ui.onNodeWithTag("hint-photo").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val inDialog = hasAnyAncestor(isDialog())
        for (item in Gate.entries) {
            val label = ui.onNode(hasText(item.label) and inDialog)
            if (item == gate) label.assertIsSelected() else label.assertIsNotSelected()
            val bounds = label.fetchSemanticsNode().boundsInRoot
            assertTrue(item.label, bounds.bottom <= photo.top || bounds.top >= photo.bottom)
        }
        ui.onNode(hasText("סגירה") and inDialog).performClick()
        ui.onNodeWithTag("hint-map").assertDoesNotExist()

        val done = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "הושלם")
        for (i in Gate.entries.indices) {
            ui.onNodeWithTag("step-$i").assert(if (i == 0) done else !done)
        }
        step.assertIsSelected()
        assertEquals(gate, gatesWithTag("stop-").single())
        assertEquals(choices, gatesWithTag("option-"))
        val sign = ui.onNodeWithTag("question-replay").assertTextEquals(tourQuestion.text)
        sign.performClick()
        ui.waitUntil(timeoutMillis = 30_000) {
            sign.fetchSemanticsNode().config[SemanticsProperties.Text].single().spanStyles.isNotEmpty()
        }
        option(gate).performClick()
        step.assert(done)
    }

    @Test
    fun finishingOnTheSeventhGateCountsAllEightWithoutChangingTheView() {
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).performClick()
        for (index in listOf(0, 1, 2, 3, 4, 5, 7, 6)) {
            ui.onNodeWithTag("step-$index").performClick()
            ui.onNodeWithText("שער ${index + 1} מתוך 8").assertExists()
            option(gatesWithTag("stop-").single()).performClick()
        }
        ui.onNodeWithText("שער 8 מתוך 8").assertExists()
        ui.onNodeWithText("סיבוב נוסף").assertIsEnabled()
        ui.onNodeWithTag("step-6").assertIsSelected()
        ui.awaitApplause()
        ui.onNodeWithText("סיבוב נוסף").performClick()
        ui.onNodeWithText("שער 1 מתוך 8").assertExists()
    }

    @Test
    fun skipFromStepsAndBothMapsWithoutLosingAnAnswer() {
        openTour()
        val first = arrive()
        option(first).performClick()
        val done = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "הושלם")
        ui.onNodeWithTag("step-0").assert(done)
        ui.onNodeWithTag("step-6").performClick().assertIsSelected()
        ui.onNodeWithText("שער 7 מתוך 8").assertExists()
        ui.onNodeWithTag("step-3").assert(!done)
        fun tapGate(tag: String, x: Float, y: Float) {
            ui.onNodeWithTag(tag).performTouchInput {
                val scale = minOf(width / 898f, height / 348f)
                click(center + Offset(x - 483f, y - 381f) * scale)
            }
        }
        tapGate("tour-map", 218f, 379f)
        ui.onNodeWithTag("stop-JAFFA").assertExists()
        ui.onNodeWithTag("map-expand").performClick()
        tapGate("tour-expanded-map", 635f, 466f)
        ui.onNodeWithTag("stop-DUNG").assertExists()
        ui.onNodeWithTag("tour-expanded-map").assertDoesNotExist()
        ui.onNodeWithTag("step-0").assert(done).performClick()
        ui.onNodeWithTag("stop-${first.name}").assertExists()
        ui.onNodeWithText("לשער הבא").performClick()
        ui.onNodeWithTag("step-1").assertIsSelected()
    }

    @Test
    fun questionPlaysOnArrivalAndCanBeReplayedBeforeContinuing() {
        openTour()
        val gate = arrive()
        val sign = ui.onNodeWithTag("question-replay")
        fun highlighted(): Boolean {
            val text = sign.fetchSemanticsNode().config[SemanticsProperties.Text].single()
            return text.spanStyles.any { it.start until it.end in tourQuestion.syllables }
        }
        fun awaitSpeech() {
            sign.assertHasClickAction().assertTextEquals("איזה שער לפנינו?")
            ui.waitUntil(timeoutMillis = 30_000) { highlighted() }
        }
        awaitSpeech()
        // Ignore the short unhighlighted gaps between words.
        var lastSyllable = SystemClock.elapsedRealtime()
        ui.waitUntil(timeoutMillis = 15_000) {
            if (highlighted()) lastSyllable = SystemClock.elapsedRealtime()
            SystemClock.elapsedRealtime() - lastSyllable > 750
        }
        sign.performTouchInput { click() }
        awaitSpeech()
        option(gate).performClick()
        ui.onNodeWithText("לשער הבא").performClick()
        arrive()
        ui.onNodeWithText("שער 2 מתוך 8").assertExists()
        awaitSpeech()
    }

    @Test
    fun retryVisitEveryGateReplayAndReturnHome() {
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).performClick()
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
            if (i == 0) ui.awaitStageApplause()
            if (i == Gate.entries.lastIndex) ui.awaitApplause()
            if (i == 0) ui.onRoot().performKeyInput { pressKey(Key.Enter) }
            else next.performClick()
        }
        assertEquals(Gate.entries.toSet(), seen)
        arrive()
        ui.onNodeWithText("שער 1 מתוך 8").assertExists()
        ui.onNodeWithText("סיבוב נוסף").assertDoesNotExist()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).assertHasClickAction()
    }

    @Test
    fun switchBetweenRouteAndAerialThenReopenFromPreview() {
        openTour()
        val gate = arrive()
        val map = ui.onNodeWithTag("tour-expanded-map")
        val aerial = ui.onNodeWithTag("tour-aerial")
        ui.onNodeWithTag("tour-map").performClick()
        map.assertIsDisplayed()
        ui.onNode(hasText("תצלום אוויר") and isSelectable()).performClick()
        aerial.assertIsDisplayed().assertContentDescriptionEquals("העיר העתיקה והר הבית במבט מדרום")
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
        openTour()
        val gate = arrive()
        option(gatesWithTag("option-").first { it != gate }).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("stop-${gate.name}").assertIsDisplayed()
        val start = option(gate).fetchSemanticsNode().boundsInRoot.center
        val picture = ui.onNodeWithTag("gate-picture").assertIsDisplayed()
        val before = picture.fetchSemanticsNode().boundsInRoot
        val caption = ui.onNodeWithTag("gate-caption")
        assertTrue(before.bottom <= caption.fetchSemanticsNode().boundsInRoot.top)
        ui.onRoot().performTouchInput { swipe(start, before.center, 400) }
        ui.onNodeWithText("לשער הבא").assertIsEnabled()
        assertEquals(before, picture.fetchSemanticsNode().boundsInRoot)
        val name = ui.onNodeWithText("✓  " + gate.label).fetchSemanticsNode().boundsInRoot
        assertTrue(before.bottom <= name.top)
    }
}
