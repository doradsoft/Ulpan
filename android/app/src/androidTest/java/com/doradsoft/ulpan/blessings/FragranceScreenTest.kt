package com.doradsoft.ulpan.blessings

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.NoaVoice
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FragranceScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun open(level: Difficulty) {
        ui.libraryCard(Subcategory.MISHNA, Game.FRAGRANCE).performClick()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-${level.name}").performClick()
    }

    private fun visibleItems() = Fragrance.entries.filter {
        ui.onAllNodesWithTag("fragrance-${it.name}").fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun littleProvidesCluesAndStudyWithoutGivingAwayPairsOnHold() {
        open(Difficulty.LITTLE)
        ui.onNodeWithTag("study").performClick()
        ui.onNodeWithTag("study-source").assert(hasAnyDescendant(hasText("ברכות מ״ג ע״ב")))
        ui.onNodeWithTag("study-close").performClick()
        val items = visibleItems()
        assertEquals(setOf(ScentBlessing.TREE, ScentBlessing.HERB), items.map { it.blessing }.toSet())
        val preview = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
        val item = items.first()
        val choice = ui.onNodeWithTag("fragrance-${item.name}")
        choice.assertTextContains(item.label.text).assertTextContains(item.blessing.clue!!)
            .assert(preview).performTouchInput { click() }
        ui.onNodeWithTag("scent-blessing-${items.last().blessing}").assert(preview)
            .performTouchInput { longClick() }
        choice.assertIsSelected()
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        ui.onNodeWithText("✓").assertDoesNotExist()
    }

    @Test fun bigMatchesPlantsWithoutTheLittleLevelClues() {
        open(Difficulty.BIG)
        val items = visibleItems()
        assertEquals(2, items.size)
        assertEquals(setOf(ScentBlessing.TREE, ScentBlessing.HERB), items.map { it.blessing }.toSet())
        ui.onNodeWithText("עץ").assertDoesNotExist()
        ui.onNodeWithText("עשב").assertDoesNotExist()
    }

    @Test fun teensCanMatchAllThreeBlessings() {
        open(Difficulty.TEEN)
        val items = visibleItems()
        assertEquals(ScentBlessing.entries.toSet(), items.map { it.blessing }.toSet())
        for (item in items) {
            val first = ui.onNodeWithTag("fragrance-${item.name}").assertTextContains(item.label.text)
            val second = ui.onNodeWithTag("scent-blessing-${item.blessing}").assertTextContains(item.blessing.words.text)
            second.performClick()
            first.performClick()
            second.assertTextContains("✓")
        }
        ui.onNodeWithText("ללוח הבא").assertIsEnabled()
    }

    @Test fun everyItemAndAnswerCanBeSpokenOffline() {
        val prompts = listOf(fragrancePrompts.instruction, fragrancePrompts.chooseFirst, fragrancePrompts.chooseSecond)
        val readings = prompts + Fragrance.entries.map { it.label } + ScentBlessing.entries.map { it.words }
        NoaVoice(InstrumentationRegistry.getInstrumentation().targetContext.assets).use { voice ->
            for (reading in readings) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.spans.all { !it.isEmpty() && it.last < clip.pcm.size })
            }
        }
    }
}
