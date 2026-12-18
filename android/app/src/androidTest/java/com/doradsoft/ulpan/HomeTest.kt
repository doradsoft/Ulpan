package com.doradsoft.ulpan

import android.media.AudioAttributes
import android.media.AudioManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class HomeTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(tag: String) = ui.onNodeWithTag(tag).performClick()
    private fun apply() = ui.onNodeWithText("אישור").performClick()

    @Test
    fun subjectsExpandAndNarrowRandomPlayToOneSubcategory() {
        tap("filter-selection")
        val torah = ui.onNodeWithTag("category-TORAH")
        torah.performScrollTo().performClick().assertIsOn()
        ui.onNodeWithTag("expand-TORAH").performScrollTo().performClick()
        ui.onNodeWithTag("subcategory-MISHNA").performScrollTo().assertIsOn()
        torah.performScrollTo().performClick().assertIsOff()
        ui.onNodeWithTag("subcategory-MISHNA").performScrollTo().performClick()
        torah.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate))
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("subcategory-MISHNA").assertIsOn()
        apply()
        ui.onNodeWithTag("game-TEMPLE").assertExists()
        ui.onNodeWithTag("game-TOUR").assertDoesNotExist()
        ui.onNodeWithTag("carousel-MATCH").assertDoesNotExist()
        tap("play-random")
        ui.onNodeWithText(Game.TEMPLE.title).assertExists()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        tap("edit-filters")
        ui.onNodeWithTag("expand-SCIENCE").performScrollTo().performClick()
        ui.onNodeWithTag("subcategory-PHYSICS").performScrollTo().assertIsOff()
        ui.onNodeWithText("ביטול").performClick()
        ui.onNodeWithTag("game-TEMPLE").assertExists()
    }

    @Test
    fun categoryAndAgeConstrainPlayCardsAndKeyboardAfterRotation() {
        tap("filter-selection")
        tap("category-MATH")
        tap("age-LITTLE")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("category-MATH").assertIsOn()
        apply()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        ui.onNodeWithTag("carousel-EXPLORE").assertDoesNotExist()
        ui.onNodeWithTag("game-FRACTIONS").assertIsDisplayed()
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        tap("play-random")
        ui.onNodeWithText(Game.FRACTIONS.title).assertExists()
        tap("difficulty-button")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("level-LITTLE").assertIsSelected()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.onNodeWithTag("filter-selection").assertIsOn()
        tap("edit-filters")
        tap("age-LITTLE")
        tap("age-BABY")
        apply()
        ui.onNodeWithTag("play-random").assertIsNotEnabled()
        ui.onNodeWithTag("carousel-MATCH").assertDoesNotExist()
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithText("להצגת כל המשחקים").performClick()
        ui.onNodeWithTag("filter-selection").assertIsOff()
        ui.onNodeWithTag("play-random").assertIsEnabled()
    }

    @Test
    fun calendarUsesSameCatalogAsCardsAndCancelLeavesFilterAlone() {
        tap("filter-selection")
        tap("category-MATH")
        ui.onNodeWithText("ביטול").performClick()
        ui.onNodeWithTag("filter-selection").assertIsOff()
        tap("filter-calendar")
        val expected = GameFilter(seasonal = true).games(HebrewDay.today())
        for (game in Game.entries) {
            val card = ui.onNodeWithTag("game-${game.name}")
            if (game in expected) card.assertExists() else card.assertDoesNotExist()
        }
        if (expected.isEmpty()) ui.onNodeWithTag("play-random").assertIsNotEnabled()
        tap("filter-calendar")
        ui.onNodeWithTag("play-random").assertIsEnabled()
        ui.onNodeWithTag("carousel-EXPLORE").assertExists()
    }

    @Test
    fun muteInterruptsNarrationAndPersistsAcrossRecreationAndGames() {
        val audio = checkNotNull(ui.activity.getSystemService(AudioManager::class.java))
        fun speaking() = audio.activePlaybackConfigurations.any {
            it.audioAttributes.usage == AudioAttributes.USAGE_GAME &&
                it.audioAttributes.contentType == AudioAttributes.CONTENT_TYPE_SPEECH
        }
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        ui.waitUntil(30_000) { speaking() }
        tap("sound-button")
        ui.waitUntil(3_000) { !speaking() }
        ui.onNodeWithTag("question-replay").assertIsNotEnabled()
        tap("difficulty-button")
        ui.onNodeWithTag("level-TEEN").assertIsNotEnabled()
        tap("level-BABY")
        ui.onNodeWithText("לוח 1 מתוך 4").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("sound-button").assertIsOff()
        ui.onNodeWithText("לוח 1 מתוך 4").assertExists()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.onRoot().performKeyInput { pressKey(Key.Four) }
        ui.onNodeWithTag("sound-button").assertIsOff()
        ui.onNodeWithTag("question-replay").assertIsNotEnabled()
        assertFalse(speaking())
        tap("sound-button")
        ui.onNodeWithTag("question-replay").assertIsEnabled().performClick()
        ui.waitUntil(30_000) { speaking() }
    }
}
