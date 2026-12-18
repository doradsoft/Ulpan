package com.doradsoft.ulpan

import android.media.AudioAttributes
import android.media.AudioManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// A game can appear in more than one row. Scroll the library before accessing its horizontal pager.
internal fun SemanticsNodeInteractionsProvider.libraryCard(row: Subcategory, game: Game): SemanticsNodeInteraction {
    val tag = "carousel-${row.name}"
    onNodeWithTag(tag).performScrollTo()
    return onNode(hasTestTag("game-${game.name}") and hasAnyAncestor(hasTestTag(tag)))
}

class HomeTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(tag: String) = ui.onNodeWithTag(tag).performScrollTo().performClick()
    private fun apply() = ui.onNodeWithText("אישור").performClick()

    private fun assertLibrary(vararg rows: Subcategory) {
        fun names(prefix: String) = ui.onAllNodes(SemanticsMatcher("tags starting with $prefix") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
        }).fetchSemanticsNodes().map { it.config[SemanticsProperties.TestTag].removePrefix(prefix) }.sorted()
        assertEquals(rows.map { it.category.name }.distinct().sorted(), names("subject-"))
        assertEquals(rows.map { it.name }.sorted(), names("carousel-"))
    }

    @Test
    fun populatedSubcategoriesStackAtFullLibraryWidth() {
        val rows = arrayOf(Subcategory.FRACTIONS, Subcategory.READING, Subcategory.MISHNA, Subcategory.JERUSALEM)
        assertLibrary(*rows)
        val library = ui.onNodeWithTag("library").getUnclippedBoundsInRoot()
        assertTrue(library.right > library.left)
        var bottom = library.top
        for ((index, row) in rows.withIndex()) {
            if (rows.getOrNull(index - 1)?.category != row.category) {
                val heading = ui.onNodeWithTag("subject-${row.category.name}").getUnclippedBoundsInRoot()
                assertTrue("${row.category} must start a new section", heading.top >= bottom)
                bottom = heading.bottom
            }
            val bounds = ui.onNodeWithTag("carousel-${row.name}").getUnclippedBoundsInRoot()
            assertEquals("$row left", library.left.value, bounds.left.value, 1f)
            assertEquals("$row right", library.right.value, bounds.right.value, 1f)
            assertTrue("$row must follow the preceding row", bounds.top.value >= bottom.value - 0.5f)
            assertTrue("$row must have positive height", bounds.bottom > bounds.top)
            bottom = bounds.bottom
        }
        for ((row, game) in listOf(Subcategory.READING to Game.GATES, Subcategory.MISHNA to Game.TEMPLE)) {
            val card = ui.libraryCard(row, game).assertHasClickAction().getUnclippedBoundsInRoot()
            assertEquals("$game width", (library.right - library.left).value, (card.right - card.left).value, 1f)
        }
        // All page selectors stay available even when a card has moved off screen.
        val fractions = hasAnyAncestor(hasTestTag("carousel-FRACTIONS"))
        for (game in listOf(Game.FRACTIONS, Game.BASKET, Game.SCALES)) {
            ui.onNode(fractions and hasContentDescription("הצגת ${game.title}")).assertHasClickAction()
        }
        val jerusalem = hasAnyAncestor(hasTestTag("carousel-JERUSALEM"))
        for (game in listOf(Game.GATES, Game.TOUR, Game.TEMPLE)) {
            ui.onNode(jerusalem and hasContentDescription("הצגת ${game.title}")).assertHasClickAction()
        }
    }

    @Test
    fun returningHomeRestoresTheScrolledRowAndChosenPage() {
        val tour = ui.onNodeWithContentDescription("הצגת ${Game.TOUR.title}")
        tour.performScrollTo().performClick()
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).assertIsDisplayed().performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        tour.assertIsDisplayed().assertIsSelected()
        ui.onNodeWithTag("game-TOUR").assertIsDisplayed()
    }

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
        assertLibrary(Subcategory.MISHNA)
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
        assertLibrary(Subcategory.FRACTIONS)
        ui.onNodeWithContentDescription("הצגת ${Game.FRACTIONS.title}").assertExists()
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        tap("play-random")
        ui.onNode(hasText(Game.FRACTIONS.title) or hasText(Game.BASKET.title) or hasText(Game.SCALES.title))
            .assertExists()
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
        assertLibrary()
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithText("להצגת כל המשחקים").performScrollTo().performClick()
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
        val today = HebrewDay.today()
        val summary = ui.onNodeWithTag("calendar-summary").assertExists()
        today.parashot.forEach { summary.assertTextContains(it.label, substring = true) }
        val expected = GameFilter(seasonal = true).games(today)
        val rows = Subcategory.entries.filter { row -> expected.any { row in it.subcategories } }
        assertLibrary(*rows.toTypedArray())
        if (expected.isEmpty()) ui.onNodeWithTag("play-random").assertIsNotEnabled()
        tap("filter-calendar")
        ui.onNodeWithTag("play-random").assertIsEnabled()
        ui.onNodeWithTag("carousel-JERUSALEM").assertExists()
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
