package com.doradsoft.ulpan

import android.media.AudioAttributes
import android.media.AudioManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Scope both the page buttons and card to the row, since some games appear in several.
internal fun SemanticsNodeInteractionsProvider.libraryCard(row: Subcategory, game: Game): SemanticsNodeInteraction {
    val tag = "carousel-${row.name}"
    onNodeWithTag(tag).performScrollTo()
    val inRow = hasAnyAncestor(hasTestTag(tag))
    val card = onNode(inRow and hasTestTag("game-${game.name}"))
    if (!card.isDisplayed()) {
        val pages = onAllNodes(inRow and hasContentDescription("הצגת ", substring = true))
        val buttons = pages.fetchSemanticsNodes()
        // Each button is labeled by the first visible card. The last page also holds the trailing cards.
        val start = buttons.indexOfFirst { "הצגת ${game.title}" in it.config[SemanticsProperties.ContentDescription] }
        if (buttons.isNotEmpty()) pages[if (start >= 0) start else buttons.lastIndex].performClick()
    }
    return card.assertIsDisplayed()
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
        val rows = arrayOf(
            Subcategory.ARITHMETIC, Subcategory.FRACTIONS, Subcategory.GEOMETRY, Subcategory.ALGEBRA,
            Subcategory.TIME, Subcategory.WRITING, Subcategory.READING, Subcategory.NIQQUD, Subcategory.ARTICULATION,
            Subcategory.PARASHA, Subcategory.TANAKH, Subcategory.MISHNA, Subcategory.HALACHA, Subcategory.JERUSALEM,
            Subcategory.YISHUV,
            Subcategory.VISUAL_PERCEPTION, Subcategory.PUZZLES, Subcategory.MEMORY, Subcategory.QUANTITY,
            Subcategory.DIGITAL_SYSTEMS, Subcategory.PHYSICS,
            Subcategory.DIRECTIONS, Subcategory.GEOGRAPHY, Subcategory.WORLD, Subcategory.ANATOMY, Subcategory.PHYSIOLOGY,
            Subcategory.MATTER, Subcategory.ATOM, Subcategory.TAXONOMY, Subcategory.LOW_VOLTAGE,
        )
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
    }

    @Test
    fun mathTopicsAppearInLearningOrderInThePicker() {
        tap("filter-selection")
        tap("expand-MATH")
        val topics = listOf(Subcategory.ARITHMETIC, Subcategory.FRACTIONS, Subcategory.GEOMETRY, Subcategory.ALGEBRA)
        val bounds = topics.map { topic ->
            ui.onNodeWithTag("subcategory-${topic.name}").assertTextContains(topic.label).getUnclippedBoundsInRoot()
        }
        for ((above, below) in bounds.zipWithNext()) assertTrue(above.bottom <= below.top)
    }

    @Test
    fun homeIgnoresFormerGameShortcutsAndEnterStillStartsPlay() {
        for (key in listOf(Key.One, Key.L, Key.F5)) {
            ui.onRoot().performKeyInput { pressKey(key) }
            ui.onNodeWithTag("play-random").assertIsEnabled()
            ui.onNodeWithTag("game-toolbar").assertDoesNotExist()
        }
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithTag("game-toolbar").assertExists()
    }

    @Test
    fun cardsFitSideBySideAndOnlyScrollableRowsHavePageSelectors() {
        val library = ui.onNodeWithTag("library").getUnclippedBoundsInRoot()
        val typing = ui.libraryCard(Subcategory.WRITING, Game.TYPING).assertIsDisplayed().getUnclippedBoundsInRoot()
        val trace = ui.libraryCard(Subcategory.WRITING, Game.TRACE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(typing.top.value, trace.top.value, 1f)
        assertTrue("Cards must run right to left with a gap", trace.right < typing.left)
        val width = typing.right - typing.left
        val gap = typing.left - trace.right
        // Count slots from the rendered cards on this device, independently of the layout breakpoints.
        val slots = ((library.right - library.left + gap) / (width + gap)).roundToInt()
        assertTrue("At least two cards must fit", slots >= 2)
        for (row in Subcategory.entries) {
            val games = Game.entries.filter { row in it.subcategories }
            if (games.isEmpty()) continue
            val inRow = hasAnyAncestor(hasTestTag("carousel-${row.name}"))
            val positions = if (games.size > slots) games.size - slots + 1 else 0
            ui.onAllNodes(inRow and hasContentDescription("הצגת ", substring = true)).assertCountEquals(positions)
            for (game in games.take(positions)) {
                ui.onNode(inRow and hasContentDescription("הצגת ${game.title}")).assertHasClickAction()
            }
            for (game in games.take(slots)) {
                val card = ui.libraryCard(row, game).assertHasClickAction().assertIsDisplayed()
                    .assertTextEquals(game.title, game.description).getUnclippedBoundsInRoot()
                assertEquals("$row $game width", width.value, (card.right - card.left).value, 1f)
                assertTrue("$game fits on screen", card.left.value >= library.left.value - 1f &&
                    card.right.value <= library.right.value + 1f)
            }
        }
    }

    @Test
    fun returningHomeRestoresTheScrolledRowAndChosenPage() {
        ui.onNodeWithTag("carousel-JERUSALEM").performScrollTo()
        // On a phone the tour can lead the second page. On a wide PC all three games already fit.
        val inRow = hasAnyAncestor(hasTestTag("carousel-JERUSALEM"))
        val selector = inRow and hasContentDescription("הצגת ${Game.TOUR.title}")
        val paged = ui.onAllNodes(selector).fetchSemanticsNodes().isNotEmpty()
        if (paged) ui.onNode(selector).performClick().assertIsSelected()
        val tour = ui.onNode(inRow and hasTestTag("game-TOUR")).assertIsDisplayed()
        val before = tour.getUnclippedBoundsInRoot()
        tour.performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        if (paged) ui.onNode(selector).assertIsDisplayed().assertIsSelected()
        val after = tour.assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(before.top.value, after.top.value, 1f)
        assertEquals(before.left.value, after.left.value, 1f)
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
        ui.onNodeWithTag("game-BLESSINGS").assertExists()
        ui.onNodeWithTag("game-TOUR").assertDoesNotExist()
        assertLibrary(Subcategory.MISHNA)
        tap("play-random")
        ui.onNode(hasText(Game.TEMPLE.title) or hasText(Game.BLESSINGS.title) or hasText(Game.SANCTITY.title)).assertExists()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.libraryCard(Subcategory.MISHNA, Game.BLESSINGS).performClick()
        ui.onNodeWithText(Game.BLESSINGS.title).assertIsDisplayed()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        tap("edit-filters")
        ui.onNodeWithTag("expand-SCIENCE").performScrollTo().performClick()
        ui.onNodeWithTag("subcategory-PHYSICS").performScrollTo().assertIsOff()
        ui.onNodeWithText("ביטול").performClick()
        ui.onNodeWithTag("game-TEMPLE").assertExists()
    }

    @Test
    fun articulationIsOnlyOfferedToTeensAndOpensAtThatLevel() {
        tap("age-BIG")
        ui.onNodeWithTag("carousel-ARTICULATION").assertDoesNotExist()
        tap("age-TEEN")
        ui.libraryCard(Subcategory.ARTICULATION, Game.ARTICULATION).performClick()
        tap("difficulty-button")
        ui.onNodeWithTag("level-TEEN").assertIsSelected()
        for (age in listOf("BABY", "LITTLE", "BIG")) ui.onNodeWithTag("level-$age").assertIsNotEnabled()
    }

    @Test
    fun levelFilterIsSingleChoiceAndAllRestoresTheFullCatalog() {
        fun assertChoice(selected: String) {
            for (name in listOf("ALL") + Difficulty.entries.map { it.name }) {
                val button = ui.onNodeWithTag("age-$name").assert(
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                if (selected == name) button.assertIsSelected() else button.assertIsNotSelected()
            }
        }
        assertChoice("ALL")
        tap("age-TEEN")
        assertChoice("TEEN")
        tap("age-TEEN")
        assertChoice("TEEN")
        ui.onNodeWithTag("carousel-READING").assertExists()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        tap("age-BABY")
        assertChoice("BABY")
        ui.onNodeWithTag("carousel-PHYSIOLOGY").assertDoesNotExist()
        ui.onNodeWithTag("carousel-READING").assertExists()
        tap("age-ALL")
        assertChoice("ALL")
        ui.onNodeWithTag("carousel-PHYSIOLOGY").assertExists()
        ui.onNodeWithTag("carousel-READING").assertExists()
    }

    @Test
    fun homeAgesControlRowsAndGameLevelsWithoutChoosingCategories() {
        tap("age-TEEN")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("age-TEEN").assertIsSelected()
        ui.onNodeWithTag("filter-selection").assertIsOff()
        ui.onNodeWithTag("carousel-READING").assertExists()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        ui.libraryCard(Subcategory.ALGEBRA, Game.SHELF_POWER).assertIsDisplayed()
        ui.onNodeWithTag("play-random").assertIsEnabled()
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).performClick()
        tap("difficulty-button")
        ui.onNodeWithTag("level-TEEN").assertIsSelected()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()

        tap("age-LITTLE")
        ui.onNodeWithTag("age-TEEN").assertIsNotSelected()
        ui.onNodeWithTag("age-LITTLE").assertIsSelected()
        ui.onNodeWithTag("carousel-READING").assertExists()
        ui.libraryCard(Subcategory.VISUAL_PERCEPTION, Game.COLORS).performClick()
        ui.onNodeWithText(Game.COLORS.title).assertExists()
        tap("difficulty-button")
        ui.onNodeWithTag("level-LITTLE").assertIsSelected()
        ui.onNodeWithTag("level-TEEN").assertIsNotEnabled()
    }

    @Test
    fun historyHasItsOwnTopicAndBothAppointmentGames() {
        tap("filter-selection")
        tap("category-HISTORY")
        tap("expand-HISTORY")
        ui.onNodeWithTag("subcategory-YISHUV").assertIsOn().assertTextContains("היישוב היהודי המתחדש")
        ui.onNodeWithTag("category-TORAH").assertIsOff()
        apply()
        assertLibrary(Subcategory.YISHUV)
        ui.onNodeWithTag("subject-HISTORY").assertTextEquals("הסטוריה")
        ui.libraryCard(Subcategory.YISHUV, Game.FIRST_ZION)
        ui.libraryCard(Subcategory.YISHUV, Game.CHIEF_RABBIS)
    }

    @Test
    fun dailyLifeSelectsTheClockAndItsTimeTopic() {
        tap("filter-selection")
        tap("category-DAILY_LIFE")
        tap("expand-DAILY_LIFE")
        ui.onNodeWithTag("subcategory-TIME").assertIsOn()
        ui.onNodeWithTag("category-MATH").assertIsOff()
        apply()
        assertLibrary(Subcategory.TIME)
        ui.onNodeWithTag("subject-DAILY_LIFE").assertTextEquals("יום-יום")
        ui.libraryCard(Subcategory.TIME, Game.CLOCK).assertIsDisplayed()
        tap("play-random")
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(hasText(Game.CLOCK.title)))
    }

    @Test
    fun categoryAndAgeConstrainPlayCardsAndKeyboardAfterRotation() {
        val math = Game.entries.filter { Category.MATH in it.categories && Difficulty.LITTLE in it.levels }
        tap("age-LITTLE")
        tap("filter-selection")
        ui.onNodeWithTag("expand-MATH").assertTextContains("${math.size} משחקים")
        tap("category-MATH")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("category-MATH").assertIsOn()
        apply()
        ui.onNodeWithTag("age-LITTLE").assertIsSelected()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        assertLibrary(Subcategory.ARITHMETIC, Subcategory.FRACTIONS, Subcategory.GEOMETRY, Subcategory.ALGEBRA)
        ui.libraryCard(Subcategory.ALGEBRA, Game.ARITHMETIC_SERIES).assertIsDisplayed()
        ui.onNodeWithTag("game-CLOCK").assertDoesNotExist()
        ui.libraryCard(Subcategory.GEOMETRY, Game.TRIANGLES).assertIsDisplayed()
        ui.libraryCard(Subcategory.GEOMETRY, Game.ANGLES).assertIsDisplayed()
        ui.onNodeWithTag("game-MARK_ANGLES").assertDoesNotExist()
        ui.libraryCard(Subcategory.ARITHMETIC, Game.ADDITION).assertIsDisplayed()
        ui.libraryCard(Subcategory.FRACTIONS, Game.FRACTIONS).assertIsDisplayed()
        tap("play-random")
        val mathTitle = math.map { hasText(it.title) }.reduce { a, b -> a or b }
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(mathTitle))
        tap("difficulty-button")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("level-LITTLE").assertIsSelected()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.onNodeWithTag("filter-selection").assertIsOn()
        tap("age-BABY")
        assertLibrary(Subcategory.ARITHMETIC, Subcategory.GEOMETRY)
        ui.libraryCard(Subcategory.GEOMETRY, Game.SHELF_SHAPES).assertIsDisplayed()
        ui.libraryCard(Subcategory.ARITHMETIC, Game.ADDITION).assertIsDisplayed()
        ui.libraryCard(Subcategory.ARITHMETIC, Game.SHELF_NUMBERS).performClick()
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(hasText(Game.SHELF_NUMBERS.title)))
        ui.onNodeWithContentDescription("לאולפן").performClick()
        tap("edit-filters")
        tap("expand-MATH")
        tap("subcategory-ARITHMETIC")
        tap("subcategory-GEOMETRY")
        apply()
        ui.onNodeWithTag("play-random").assertIsNotEnabled()
        assertLibrary()
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithText("להצגת כל המשחקים").performScrollTo().performClick()
        ui.onNodeWithTag("filter-selection").assertIsOff()
        ui.onNodeWithTag("age-BABY").assertIsNotSelected()
        ui.onNodeWithTag("age-ALL").assertIsSelected()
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
        ui.libraryCard(Subcategory.READING, Game.GATES).performClick()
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
        ui.libraryCard(Subcategory.FRACTIONS, Game.FRACTIONS).performClick()
        ui.onNodeWithTag("sound-button").assertIsOff()
        ui.onNodeWithTag("question-replay").assertIsNotEnabled()
        assertFalse(speaking())
        tap("sound-button")
        ui.onNodeWithTag("question-replay").assertIsEnabled().performClick()
        ui.waitUntil(30_000) { speaking() }
    }
}
