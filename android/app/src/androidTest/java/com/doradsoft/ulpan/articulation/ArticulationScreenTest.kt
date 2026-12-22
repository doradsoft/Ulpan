package com.doradsoft.ulpan.articulation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.NoaVoice
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ArticulationScreenTest {
    @get:Rule val ui = createComposeRule()
    private val teen = Difficulty.TEEN
    private fun node(tag: String) = ui.onNodeWithTag("articulation-$tag")

    @Test
    fun physicalPinsMatchTheProfileInRtlAndShareTheNamesHintAndSuccess() {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(teen, {}, true, {})) {
                ChallengeRounds(Game.ARTICULATION, {}, teen) { _, _ -> listOf(ArticulationRound(Place.LIPS)) }
            }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals("מהיכן הוגים את האותיות?").performClick()
        node("mnemonic").assertTextEquals("בומ״ף").assertIsEnabled().performClick()
        val image = node("profile").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(4f / 3f, image.width / image.height, .01f)
        for (place in Place.entries) {
            val pin = node("pin-${place.number}")
            val label = "${place.number}, ${place.label}"
            pin.assertContentDescriptionEquals(label).assertHasClickAction()
            node("name-${place.number}").assertContentDescriptionEquals(label).assertHasClickAction()
            val center = pin.fetchSemanticsNode().boundsInRoot.center
            assertEquals(image.left + image.width * place.x, center.x, 2f)
            assertEquals(image.top + image.height * place.y, center.y, 2f)
        }
        node("pin-1").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        node("name-5").assertIsEnabled().assertIsNotSelected()
        ui.onNodeWithTag("hint").performClick()
        node("pin-5").assert(hasStateDescription("רמז"))
        node("name-5").assert(hasStateDescription("רמז"))
        node("pin-1").assertIsNotSelected()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.mainClock.advanceTimeBy(4200)
        node("pin-5").assertIsNotSelected().performTouchInput { click() }
        node("name-5").assert(hasStateDescription("נכון")).assertIsNotEnabled()
        node("pin-5").assert(hasStateDescription("נכון")).assertIsNotEnabled()
        node("mnemonic").assertTextEquals("אותיות בומ״ף יוצאות מן השפתיים")
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun shortLandscapeShowsTheWholeProfileAndAllFiveChoicesTogether() {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(teen, {}, false, {})) {
                Box(Modifier.requiredSize(600.dp, 368.dp).testTag("articulation-window")) {
                    ChallengeRounds(Game.ARTICULATION, {}, teen) { _, _ -> listOf(ArticulationRound(Place.THROAT)) }
                }
            }
        }
        val window = node("window").getUnclippedBoundsInRoot()
        val profile = node("profile").getUnclippedBoundsInRoot()
        assertTrue(profile.bottom - profile.top >= 180.dp)
        assertTrue(profile.bottom <= window.bottom)
        for (item in listOf("mnemonic") + Place.entries.map { "name-${it.number}" }) {
            val bounds = node(item).getUnclippedBoundsInRoot()
            assertTrue(bounds.top >= window.top && bounds.bottom <= window.bottom)
            assertTrue(bounds.right <= profile.left)
        }
    }

    @Test
    fun mutedSessionKeepsItsDealThroughRestoreAndAcceptsNamesAndNumberKeys() {
        val restore = StateRestorationTester(ui)
        val deals = mutableListOf<List<ArticulationRound>>()
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(teen, {}, false, {})) {
                ChallengeRounds(Game.ARTICULATION, {}, teen) { level, random ->
                    articulationRounds(level, random).also { deals += it }
                }
            }
        }
        val rounds = ui.runOnIdle { deals.single() }
        val order = rounds.map { it.target }
        val keys = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five)
        for ((index, round) in rounds.withIndex()) {
            val place = round.target
            if (index == 2) {
                restore.emulateSavedInstanceStateRestore()
                ui.runOnIdle { assertEquals(order, deals.last().map { it.target }) }
            }
            node("mnemonic").assertIsNotEnabled().assertTextEquals(round.promptText)
            if (index == 0) {
                node("name-${order.last().number}").performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                node("name-${place.number}").performClick()
            } else ui.onRoot().performKeyInput { pressKey(keys[place.ordinal]) }
            node("pin-${place.number}").assertIsSelected()
            node("mnemonic").assertTextEquals(place.explanation)
            if (index != order.lastIndex) ui.onNodeWithTag("next-round").performClick()
        }
        val count = ui.runOnIdle { deals.size }
        ui.onNodeWithTag("replay-rounds").performClick()
        ui.runOnIdle { assertEquals(count + 1, deals.size) }
        ui.onNodeWithText("קבוצה 1 מתוך 5").assertExists()
        ui.onNodeWithTag("hint").assertIsEnabled()
    }

    @Test
    fun theQuestionAndAllFiveMnemonicsPlayOffline() {
        val rounds = articulationRounds(teen, Random(1))
        NoaVoice(InstrumentationRegistry.getInstrumentation().targetContext.assets).use { voice ->
            for (reading in rounds.flatMap { it.autoReadings } + rounds.first().question) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }
}
