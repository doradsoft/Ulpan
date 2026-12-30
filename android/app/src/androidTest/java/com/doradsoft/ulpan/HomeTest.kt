package com.doradsoft.ulpan

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioManager
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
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

// Home composes only the rows near the screen, so scroll until the node exists.
internal fun SemanticsNodeInteractionsProvider.inLibrary(matcher: SemanticsMatcher): SemanticsNodeInteraction {
    // The list also composes the next row in advance, before giving it a place.
    if (onAllNodes(matcher).fetchSemanticsNodes().none { it.layoutInfo.isPlaced }) onNodeWithTag("library").performScrollToNode(matcher)
    return onNode(matcher).performScrollTo()
}

internal fun SemanticsNodeInteractionsProvider.inLibrary(tag: String) = inLibrary(hasTestTag(tag))

// Scope both the page buttons and card to the row, since some games appear in several.
// If the game is grouped inside a Series on Home, open that Series and return its card.
internal fun SemanticsNodeInteractionsProvider.libraryCard(row: Subcategory, game: Game): SemanticsNodeInteraction {
    if (onAllNodes(hasTestTag("series-view")).fetchSemanticsNodes().isNotEmpty()) {
        val inSeries = onAllNodes(hasTestTag("game-${game.name}"))
        if (inSeries.fetchSemanticsNodes().isNotEmpty()) {
            return onNodeWithTag("game-${game.name}").performScrollTo().assertIsDisplayed()
        }
        onNodeWithContentDescription("לאולפן").performClick()
    }
    val tag = "carousel-${row.name}"
    inLibrary(tag)
    val inRow = hasAnyAncestor(hasTestTag(tag))
    fun reveal(itemTag: String, itemLabel: String): SemanticsNodeInteraction {
        val card = onNode(inRow and hasTestTag(itemTag))
        if (!card.isDisplayed()) {
            val pages = onAllNodes(inRow and hasContentDescription("הצגת ", substring = true))
            val buttons = pages.fetchSemanticsNodes()
            // Each button is labeled by the first visible card. The last page also holds the trailing cards.
            val start = buttons.indexOfFirst { "הצגת $itemLabel" in it.config[SemanticsProperties.ContentDescription] }
            if (buttons.isNotEmpty()) pages[if (start >= 0) start else buttons.lastIndex].performClick()
        }
        return card.assertIsDisplayed()
    }
    val series = game.series
    if (series != null && onAllNodes(inRow and hasTestTag("series-${series.name}")).fetchSemanticsNodes().isNotEmpty()) {
        reveal("series-${series.name}", series.title).performClick()
        return onNodeWithTag("game-${game.name}").performScrollTo().assertIsDisplayed()
    }
    if (series != null) {
        val pages = onAllNodes(inRow and hasContentDescription("הצגת ", substring = true))
        val buttons = pages.fetchSemanticsNodes()
        val seriesPage = buttons.indexOfFirst { "הצגת ${series.title}" in it.config[SemanticsProperties.ContentDescription] }
        if (seriesPage >= 0 || onAllNodes(inRow and hasTestTag("game-${game.name}")).fetchSemanticsNodes().isEmpty()) {
            if (buttons.isNotEmpty()) pages[if (seriesPage >= 0) seriesPage else buttons.lastIndex].performClick()
            if (onAllNodes(inRow and hasTestTag("series-${series.name}")).fetchSemanticsNodes().isNotEmpty()) {
                onNode(inRow and hasTestTag("series-${series.name}")).assertIsDisplayed().performClick()
                return onNodeWithTag("game-${game.name}").performScrollTo().assertIsDisplayed()
            }
        }
    }
    return reveal("game-${game.name}", game.title)
}

class HomeTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(tag: String) = ui.inLibrary(tag).performClick()
    private fun apply() = ui.onNodeWithText("אישור").performClick()

    /** Scroll from top to bottom and return the headings and rows in order, checking how each screenful stacks. */
    private fun libraryTags(): List<String> {
        val library = ui.onNodeWithTag("library")
        val section = SemanticsMatcher("subject heading or row") {
            val tag = it.config.getOrNull(SemanticsProperties.TestTag).orEmpty()
            tag.startsWith("subject-") || tag.startsWith("carousel-")
        }
        val tags = linkedSetOf<String>()
        library.performScrollToIndex(0)
        while (true) {
            val screen = library.fetchSemanticsNode()
            val nodes = ui.onAllNodes(section).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.sortedBy { it.positionInRoot.y }
            for ((above, below) in nodes.zipWithNext()) {
                val bottom = above.positionInRoot.y + above.size.height
                assertTrue("${below.config[SemanticsProperties.TestTag]} at ${below.positionInRoot.y} must follow " +
                    "${above.config[SemanticsProperties.TestTag]}, which ends at $bottom", below.positionInRoot.y >= bottom - 1f)
            }
            for (node in nodes) {
                val tag = node.config[SemanticsProperties.TestTag]
                assertTrue("$tag must have positive height", node.size.height > 0)
                if (tag.startsWith("carousel-")) {
                    assertEquals("$tag left", screen.positionInRoot.x, node.positionInRoot.x, 1f)
                    assertEquals("$tag width", screen.size.width.toFloat(), node.size.width.toFloat(), 1f)
                }
                tags += tag
            }
            val range = screen.config[SemanticsProperties.VerticalScrollAxisRange]
            if (range.value() >= range.maxValue()) break
            library.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, screen.size.height * .6f) }
        }
        library.performScrollToIndex(0)
        return tags.toList()
    }

    private fun assertLibrary(vararg rows: Subcategory) {
        val expected = rows.groupBy { it.category }.flatMap { (category, topics) ->
            listOf("subject-${category.name}") + topics.map { "carousel-${it.name}" }
        }
        assertEquals(expected, libraryTags())
    }

    @Test
    fun populatedSubcategoriesStackAtFullLibraryWidth() {
        val rows = arrayOf(
            Subcategory.ARITHMETIC, Subcategory.FRACTIONS, Subcategory.GEOMETRY, Subcategory.ALGEBRA,
            Subcategory.TIME, Subcategory.SAFETY, Subcategory.IDF, Subcategory.POLICE, Subcategory.MDA, Subcategory.FIRE_RESCUE,
            Subcategory.ENVIRONMENT, Subcategory.ECONOMICS, Subcategory.MEASUREMENTS, Subcategory.EMOTIONS, Subcategory.WRITING, Subcategory.READING, Subcategory.NIQQUD, Subcategory.ARTICULATION,
            Subcategory.PARASHA, Subcategory.TANAKH, Subcategory.MISHNA, Subcategory.HALACHA, Subcategory.JERUSALEM,
            Subcategory.YISHUV,
            Subcategory.VISUAL_PERCEPTION, Subcategory.PUZZLES, Subcategory.MEMORY, Subcategory.QUANTITY,
            Subcategory.DIGITAL_SYSTEMS, Subcategory.PHYSICS,
            Subcategory.DIRECTIONS, Subcategory.GEOGRAPHY, Subcategory.WORLD, Subcategory.ANATOMY, Subcategory.PHYSIOLOGY,
            Subcategory.MATTER, Subcategory.ATOM, Subcategory.TAXONOMY, Subcategory.LOW_VOLTAGE,
            Subcategory.LANG_READING, Subcategory.LANG_WRITING, Subcategory.LANG_VOCABULARY, Subcategory.LANG_GRAMMAR,
        )
        assertLibrary(*rows)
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
            ui.inLibrary("play-random").assertIsEnabled()
            ui.onNodeWithTag("game-toolbar").assertDoesNotExist()
        }
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithTag("game-toolbar").assertExists()
    }

    @Test
    fun titleSearchFiltersAsYouTypeAndClearsBackToHome() {
        tap("age-BIG")
        ui.inLibrary("open-search").assertContentDescriptionEquals("חיפוש משחק").performClick()
        val field = ui.onNodeWithTag("search-field").assertIsFocused()
        field.performTextInput("עַל הַמַּדָּף")
        field.performImeAction()
        ui.onNodeWithTag("search-game-SHELF_NUMBERS").assertIsDisplayed()
        ui.onNodeWithTag("search-game-SHELF_POWER").assertDoesNotExist()
        ui.onNodeWithTag("game-toolbar").assertDoesNotExist()
        if (androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("captureSearch") == "true") {
            val image = ui.onNodeWithTag("search-panel").captureToImage().asAndroidBitmap()
            ui.activity.openFileOutput("search-results.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        field.performTextReplacement("חיבור   על  המדף")
        ui.onNodeWithTag("search-game-SHELF_ADD").assertTextEquals(Game.SHELF_ADD.title)
        ui.onNodeWithTag("search-game-SHELF_NUMBERS").assertDoesNotExist()
        field.performTextReplacement("זזזזז")
        ui.onNodeWithText("לא נמצאו משחקים").assertExists()
        ui.onNodeWithTag("close-search").performClick()
        ui.onNodeWithTag("search-panel").assertDoesNotExist()
        tap("open-search")
        field.assertIsFocused().performTextInput("א")
        field.performKeyInput { pressKey(Key.Backspace) }
        ui.onNodeWithTag("search-panel").assertDoesNotExist()
        ui.inLibrary("age-BIG").assertIsSelected()
    }

    @Test
    fun searchKeepsTheChosenGameVisibleThroughBothReturnPaths() {
        tap("open-search")
        val field = ui.onNodeWithTag("search-field")
        field.performTextReplacement("י")
        val target = "search-game-LANG_DAILY"
        ui.onNodeWithTag("search-results").performScrollToNode(hasTestTag(target))
        for (useBack in listOf(true, false)) {
            ui.onNodeWithTag(target).assertIsDisplayed().performClick()
            ui.onNodeWithTag("game-toolbar").assertExists()
            if (useBack) ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
            else ui.onNodeWithContentDescription("לאולפן").performClick()
            field.assertTextEquals("י").assertIsNotFocused()
            ui.onNodeWithTag(target).assertIsDisplayed()
        }
        ui.onNodeWithTag("close-search").performClick()
        ui.onNodeWithTag("search-panel").assertDoesNotExist()
        tap("open-search")
        field.assertTextEquals("")
    }

    @Test
    fun searchPausesTheScrolledLibraryAndOpensASeriesMemberDirectly() {
        val row = ui.inLibrary("carousel-VISUAL_PERCEPTION")
        val selectors = hasAnyAncestor(hasTestTag("carousel-VISUAL_PERCEPTION")) and
            hasContentDescription("הצגת ", substring = true)
        ui.onAllNodes(selectors)[1].performClick().assertIsSelected()
        val top = row.getUnclippedBoundsInRoot().top
        val library = ui.onNodeWithTag("library")
        val originalHeight = library.fetchSemanticsNode().size.height
        fun search(): SemanticsNodeInteraction {
            ui.onRoot().performKeyInput {
                keyDown(Key.CtrlLeft)
                pressKey(Key.F)
                keyUp(Key.CtrlLeft)
            }
            return ui.onNodeWithTag("search-field").assertIsFocused()
        }
        fun checkPosition() {
            ui.onNodeWithTag("search-panel").assertDoesNotExist()
            // The IME can still be animating after the dialog disappears. A row near
            // the bottom is only composed again once the library regains its height.
            ui.waitUntil(4_000) { library.fetchSemanticsNode().size.height == originalHeight }
            ui.onAllNodes(selectors)[1].assertIsSelected()
            val restored = ui.onNodeWithTag("carousel-VISUAL_PERCEPTION")
            assertEquals(top.value, restored.getUnclippedBoundsInRoot().top.value, 1f)
        }
        val field = search()
        field.performTextInput("חיבור")
        ui.mainClock.advanceTimeBy(10_000)
        field.performKeyInput { pressKey(Key.Escape) }
        checkPosition()
        search().performTextInput(Game.SHELF_ADD.title)
        ui.onNodeWithTag("search-game-SHELF_ADD").performClick()
        ui.onNodeWithTag("series-view").assertDoesNotExist()
        ui.onNodeWithTag("shelf-prompt").assertExists()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        field.assertTextEquals(Game.SHELF_ADD.title)
        ui.onNodeWithTag("search-game-SHELF_ADD").assertIsDisplayed()
        ui.onNodeWithTag("close-search").performClick()
        checkPosition()
        search().assertTextEquals("")
        ui.onNodeWithTag("close-search").performClick()
        checkPosition()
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
            val items = groupRowItems(games)
            val inRow = hasAnyAncestor(hasTestTag("carousel-${row.name}"))
            ui.inLibrary("carousel-${row.name}")
            val positions = if (items.size > slots) items.size - slots + 1 else 0
            ui.onAllNodes(inRow and hasContentDescription("הצגת ", substring = true)).assertCountEquals(positions)
            for (item in items.take(positions)) {
                ui.onNode(inRow and hasContentDescription("הצגת ${item.label}")).assertHasClickAction()
            }
            if (positions > 0) {
                ui.onNode(inRow and hasContentDescription("הצגת ${items.first().label}")).performClick()
            }
            for (item in items.take(slots)) {
                val tag = when (item) {
                    is LibraryItem.Single -> "game-${item.game.name}"
                    is LibraryItem.SeriesGroup -> "series-${item.series.name}"
                }
                val cardNode = ui.onNode(inRow and hasTestTag(tag)).assertHasClickAction().assertIsDisplayed()
                if (item is LibraryItem.Single) {
                    cardNode.assertTextEquals(item.game.title, item.game.description)
                }
                val card = cardNode.getUnclippedBoundsInRoot()
                assertEquals("$row $tag width", width.value, (card.right - card.left).value, 1f)
                assertTrue("$tag fits on screen", card.left.value >= library.left.value - 1f &&
                    card.right.value <= library.right.value + 1f)
            }
        }
    }

    @Test
    fun returningHomeRestoresTheScrolledRowAndChosenPage() {
        ui.inLibrary("carousel-JERUSALEM")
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
    fun returningHomeKeepsThePageOfARowThatScrolledAway() {
        ui.inLibrary("carousel-VISUAL_PERCEPTION")
        val pages = hasAnyAncestor(hasTestTag("carousel-VISUAL_PERCEPTION")) and
            hasContentDescription("הצגת ", substring = true)
        ui.onAllNodes(pages)[1].performClick().assertIsSelected()
        tap("play-random")
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.onNodeWithTag("play-random").assertIsDisplayed()
        ui.inLibrary("carousel-VISUAL_PERCEPTION")
        ui.onAllNodes(pages)[1].assertIsSelected()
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
        ui.inLibrary("game-TEMPLE")
        ui.inLibrary("series-BLESSINGS_SERIES")
        ui.onNodeWithTag("game-TOUR").assertDoesNotExist()
        assertLibrary(Subcategory.MISHNA)
        tap("play-random")
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(
            hasText(Game.TEMPLE.title) or hasText(Game.BLESSINGS.title) or hasText(Game.FRAGRANCE.title) or
                hasText(Game.SANCTITY.title) or hasText(Game.AFTER_BLESSING.title)
        ))
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.libraryCard(Subcategory.MISHNA, Game.BLESSINGS).performClick()
        ui.onNodeWithText(Game.BLESSINGS.title).assertIsDisplayed()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        if (ui.onAllNodes(hasTestTag("series-view")).fetchSemanticsNodes().isNotEmpty()) {
            ui.onNodeWithContentDescription("לאולפן").performClick()
        }
        tap("edit-filters")
        ui.onNodeWithTag("expand-SCIENCE").performScrollTo().performClick()
        ui.onNodeWithTag("subcategory-PHYSICS").performScrollTo().assertIsOff()
        ui.onNodeWithText("ביטול").performClick()
        ui.inLibrary("game-TEMPLE")
    }

    @Test
    fun articulationIsOnlyOfferedToTeensAndOpensAtThatLevel() {
        tap("age-BIG")
        assertFalse("carousel-ARTICULATION" in libraryTags())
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
                val button = ui.inLibrary("age-$name").assert(
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                if (selected == name) button.assertIsSelected() else button.assertIsNotSelected()
            }
        }
        assertChoice("ALL")
        tap("age-TEEN")
        assertChoice("TEEN")
        tap("age-TEEN")
        assertChoice("TEEN")
        ui.inLibrary("carousel-READING").assertExists()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        tap("age-BABY")
        assertChoice("BABY")
        assertFalse("carousel-PHYSIOLOGY" in libraryTags())
        ui.inLibrary("carousel-READING").assertExists()
        tap("age-ALL")
        assertChoice("ALL")
        ui.inLibrary("carousel-PHYSIOLOGY").assertExists()
        ui.inLibrary("carousel-READING").assertExists()
    }

    @Test
    fun homeAgesControlRowsAndGameLevelsWithoutChoosingCategories() {
        tap("age-TEEN")
        ui.activityRule.scenario.recreate()
        ui.inLibrary("age-TEEN").assertIsSelected()
        ui.inLibrary("filter-selection").assertIsOff()
        ui.inLibrary("carousel-READING").assertExists()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        ui.libraryCard(Subcategory.ALGEBRA, Game.SHELF_POWER).assertIsDisplayed()
        ui.inLibrary("play-random").assertIsEnabled()
        ui.libraryCard(Subcategory.JERUSALEM, Game.TOUR).performClick()
        tap("difficulty-button")
        ui.onNodeWithTag("level-TEEN").assertIsSelected()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()

        tap("age-LITTLE")
        ui.inLibrary("age-TEEN").assertIsNotSelected()
        ui.inLibrary("age-LITTLE").assertIsSelected()
        ui.inLibrary("carousel-READING").assertExists()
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
        ui.inLibrary("subject-HISTORY").assertTextEquals("הסטוריה")
        ui.libraryCard(Subcategory.YISHUV, Game.FIRST_ZION)
        ui.libraryCard(Subcategory.YISHUV, Game.CHIEF_RABBIS)
    }

    @Test
    fun dailyLifeSelectsTheClockAndItsTimeTopic() {
        tap("filter-selection")
        tap("category-DAILY_LIFE")
        tap("expand-DAILY_LIFE")
        ui.onNodeWithTag("subcategory-TIME").assertIsOn()
        ui.onNodeWithTag("subcategory-SAFETY").assertIsOn()
        ui.onNodeWithTag("subcategory-ENVIRONMENT").assertIsOn()
        ui.onNodeWithTag("subcategory-ECONOMICS").assertIsOn()
        ui.onNodeWithTag("subcategory-MEASUREMENTS").assertIsOn()
        ui.onNodeWithTag("subcategory-EMOTIONS").assertIsOn()
        ui.onNodeWithTag("category-MATH").assertIsOff()
        apply()
        assertLibrary(Subcategory.TIME, Subcategory.SAFETY, Subcategory.IDF, Subcategory.POLICE, Subcategory.MDA, Subcategory.FIRE_RESCUE,
            Subcategory.ENVIRONMENT, Subcategory.ECONOMICS, Subcategory.MEASUREMENTS, Subcategory.EMOTIONS)
        ui.inLibrary("subject-DAILY_LIFE").assertTextEquals("יום-יום")
        ui.inLibrary("carousel-TIME")
        ui.onNodeWithTag("series-ANALOG_CLOCK_SERIES").assertIsDisplayed()
        ui.libraryCard(Subcategory.TIME, Game.DIGITAL_CLOCK).assertIsDisplayed()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.inLibrary("carousel-SAFETY")
        ui.onNodeWithTag("series-DAILY_SAFETY").assertIsDisplayed()
        ui.inLibrary("carousel-ENVIRONMENT")
        ui.onNodeWithTag("game-RECYCLING").assertIsDisplayed()
        ui.inLibrary("carousel-ECONOMICS")
        ui.onNodeWithTag("series-ECONOMY_SERIES").assertIsDisplayed()
        ui.inLibrary("carousel-MEASUREMENTS")
        ui.onNodeWithTag("series-MEASUREMENTS_SERIES").assertIsDisplayed()
        ui.inLibrary("carousel-EMOTIONS")
        ui.onNodeWithTag("game-EMOTIONS").assertIsDisplayed()
        tap("play-random")
        val dailyTitle = Game.entries.filter { Category.DAILY_LIFE in it.categories }.map { hasText(it.title) }.reduce { a, b -> a or b }
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(dailyTitle))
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
        ui.inLibrary("age-LITTLE").assertIsSelected()
        ui.onNodeWithTag("game-GATES").assertDoesNotExist()
        assertLibrary(Subcategory.ARITHMETIC, Subcategory.FRACTIONS, Subcategory.GEOMETRY, Subcategory.ALGEBRA)
        ui.libraryCard(Subcategory.ALGEBRA, Game.ARITHMETIC_SERIES).assertIsDisplayed()
        ui.onNodeWithTag("game-CLOCK").assertDoesNotExist()
        ui.libraryCard(Subcategory.GEOMETRY, Game.TRIANGLES).assertIsDisplayed()
        ui.libraryCard(Subcategory.GEOMETRY, Game.ANGLES).assertIsDisplayed()
        ui.onNodeWithTag("game-MARK_ANGLES").assertDoesNotExist()
        ui.libraryCard(Subcategory.ARITHMETIC, Game.ADDITION).assertIsDisplayed()
        ui.inLibrary("carousel-FRACTIONS")
        ui.onNodeWithTag("series-FRACTIONS_JOURNEY").assertIsDisplayed()
        tap("play-random")
        val mathTitle = math.map { hasText(it.title) }.reduce { a, b -> a or b }
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(mathTitle))
        tap("difficulty-button")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("level-LITTLE").assertIsSelected()
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.inLibrary("filter-selection").assertIsOn()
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
        ui.inLibrary("play-random").assertIsNotEnabled()
        assertLibrary()
        ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        ui.inLibrary(hasText("להצגת כל המשחקים")).performClick()
        ui.inLibrary("filter-selection").assertIsOff()
        ui.inLibrary("age-BABY").assertIsNotSelected()
        ui.inLibrary("age-ALL").assertIsSelected()
        ui.inLibrary("play-random").assertIsEnabled()
    }

    @Test
    fun calendarUsesSameCatalogAsCardsAndCancelLeavesFilterAlone() {
        tap("filter-selection")
        tap("category-MATH")
        ui.onNodeWithText("ביטול").performClick()
        ui.inLibrary("filter-selection").assertIsOff()
        tap("filter-calendar")
        val today = HebrewDay.today()
        val summary = ui.inLibrary("calendar-summary").assertExists()
        today.parashot.forEach { summary.assertTextContains(it.label, substring = true) }
        val expected = GameFilter(seasonal = true).games(today)
        val rows = Subcategory.entries.filter { row -> expected.any { row in it.subcategories } }
        assertLibrary(*rows.toTypedArray())
        if (expected.isEmpty()) ui.inLibrary("play-random").assertIsNotEnabled()
        tap("filter-calendar")
        ui.inLibrary("play-random").assertIsEnabled()
        ui.inLibrary("carousel-JERUSALEM").assertExists()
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

    @Test
    fun seriesFilterStatesAndNavigationPreserveHomeAndProgress() {
        // 2+ matches: ANGLES_SERIES appears as a Series card.
        ui.inLibrary("carousel-GEOMETRY")
        ui.onNodeWithTag("series-ANGLES_SERIES").assertIsDisplayed()
        ui.onNodeWithTag("game-ANGLES").assertDoesNotExist()

        // Exactly 1 match at LITTLE: ANGLES_SERIES collapses to standalone ANGLES card.
        tap("age-LITTLE")
        ui.inLibrary("carousel-GEOMETRY")
        ui.onNodeWithTag("series-ANGLES_SERIES").assertDoesNotExist()
        ui.libraryCard(Subcategory.GEOMETRY, Game.ANGLES).assertIsDisplayed()

        // 0 matches at BABY: ANGLES_SERIES and both its games are hidden.
        tap("age-BABY")
        ui.onNodeWithTag("series-ANGLES_SERIES").assertDoesNotExist()
        ui.onNodeWithTag("game-ANGLES").assertDoesNotExist()
        ui.onNodeWithTag("game-MARK_ANGLES").assertDoesNotExist()

        // Open Series on ALL, play a game, verify progress and return smoothly to Series then Home.
        tap("age-ALL")
        ui.inLibrary("carousel-GEOMETRY")
        ui.onNodeWithTag("series-ANGLES_SERIES").performClick()
        ui.onNodeWithTag("series-view").assertIsDisplayed()
        ui.onNodeWithTag("series-progress").assertTextContains("0 מתוך 2", substring = true)
        ui.onNodeWithTag("game-ANGLES").assertIsDisplayed().performClick()
        ui.onNodeWithTag("game-toolbar").assert(hasAnyDescendant(hasText(Game.ANGLES.title)))
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.onNodeWithTag("series-view").assertIsDisplayed()
        ui.onNodeWithTag("series-progress").assertTextContains("1 מתוך 2", substring = true)
        ui.onNodeWithTag("series-next").assertTextContains(Game.MARK_ANGLES.title, substring = true)
        ui.onNodeWithContentDescription("לאולפן").performClick()
        ui.onNodeWithTag("library").assertIsDisplayed()
        ui.onNodeWithTag("series-ANGLES_SERIES").assertIsDisplayed()
    }

    @Test
    fun oneBackOrEscapePressTakesOneStepEvenFromABoardThatHoldsTheFocus() {
        for (key in listOf(Key.Back, Key.Escape)) {
            // The shofar board takes the focus for the space bar, inside the screen's own focus.
            ui.libraryCard(Subcategory.HALACHA, Game.SHOFAR).performClick()
            ui.onNodeWithTag("shofar").assertExists()
            ui.waitForIdle()
            ui.onRoot().performKeyInput { pressKey(key) }
            ui.onNodeWithTag("shofar").assertDoesNotExist()
            ui.onNodeWithTag("library").assertIsDisplayed()

            // Letting go of the key must not leave the series as well.
            ui.libraryCard(Subcategory.GEOMETRY, Game.ANGLES).performClick()
            ui.onNodeWithTag("game-toolbar").assertExists()
            ui.waitForIdle()
            ui.onRoot().performKeyInput { pressKey(key) }
            ui.onNodeWithTag("series-view").assertIsDisplayed()
            ui.onNodeWithContentDescription("לאולפן").performClick()
            ui.onNodeWithTag("library").assertIsDisplayed()
        }
    }

    @Test
    fun languagesCategoryShowsHardcodedHebrewAndPrimarySecondaryPickers() {
        tap("filter-selection")
        tap("expand-LANGUAGES")
        ui.onNodeWithTag("lang-picker").assertExists()
        ui.onNodeWithTag("lang-native").assertTextEquals("עברית")
        tap("lang-primary-FRENCH")
        tap("lang-secondary-SPANISH")
        ui.onNodeWithTag("lang-summary").assertTextContains("עברית · צרפתית · ספרדית", substring = true)
        tap("category-LANGUAGES")
        apply()
        ui.inLibrary("subject-LANGUAGES").assertTextEquals("לימוד שפות")
        ui.onNodeWithTag("lang-picker").assertExists()
        ui.onNodeWithTag("lang-summary").assertTextContains("עברית · צרפתית · ספרדית", substring = true)
        ui.inLibrary("play-random").assertIsNotEnabled()
        tap("lang-choose-english")
        ui.inLibrary("lang-summary").assertTextContains("עברית · צרפתית · אנגלית", substring = true)
        ui.inLibrary("play-random").assertIsEnabled()
        ui.libraryCard(Subcategory.LANG_VOCABULARY, Game.LANG_DAILY).performClick()
        ui.onNodeWithTag("language-replay").assertExists()
    }
}
