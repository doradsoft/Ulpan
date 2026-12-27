package com.doradsoft.ulpan.science

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ClassificationScreenTest {
    @get:Rule val ui = createComposeRule()
    private val assets get() = InstrumentationRegistry.getInstrumentation().targetContext.assets

    @Test
    fun eachDeckIncludesAllGroupsAndPronounceableDistinctExamples() {
        val games = listOf(Game.STATES, Game.MAGNETS, Game.HORMONES, Game.DOMAINS,
            Game.KINGDOMS, Game.PHYLA, Game.CLASSES)
        for (game in games) {
            val book = classification(assets, game)
            val hands = mutableSetOf<Set<String>>()
            repeat(25) { seed ->
                val pages = book.deal(Difficulty.TEEN, Random(seed))
                assertEquals(3, pages.size)
                for (page in pages) {
                    assertEquals(book.groups.size, page.targets.size)
                    val names = page.pieces.map { it.spoken.text }.toSet()
                    assertEquals(page.total, names.size)
                    hands.add(names)
                    if (game == Game.MAGNETS)
                        assertTrue(names.intersect(setOf("ברזל", "ניקל", "קובלט")).size in 1..3)
                }
            }
            assertTrue(hands.size > 5)
        }
    }

    @Test
    fun everyOrganismHasAnIllustrationAndMissingArtIsSkippedBeforeDealing() {
        val cards = listOf(Game.DOMAINS, Game.KINGDOMS, Game.PHYLA, Game.CLASSES).flatMap {
            val book = classification(assets, it)
            assertEquals(3, book.groups.size)
            book.groups.flatten()
        }
        assertEquals(49, cards.distinctBy { it.spoken.text }.size)
        assertTrue(cards.all { it.image != null && it.symbol == null })
        val picture = requireNotNull(cards.first().image)
        val reduced = classification(assets, Game.DOMAINS) { if (it == "organism_amoeba") null else picture }
        assertEquals(11, reduced.groups.flatten().size)
        assertTrue(reduced.groups.flatten().none { it.spoken.text == "אמבה" })
    }

    @Test
    fun everyDomainPieceShowsItsPictureAlongsideItsHebrewName() {
        val rounds = classification(assets, Game.DOMAINS).deal(Difficulty.TEEN, Random(29))
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, false, {})) {
                ChallengeRounds(Game.DOMAINS, {}, Difficulty.TEEN) { _, _ -> rounds }
            }
        }
        for (piece in rounds.first().pieces) {
            ui.onNodeWithTag("specimen-" + piece.spoken.text, useUnmergedTree = true).assertIsDisplayed()
            ui.onNodeWithText(piece.spoken.text, useUnmergedTree = true).assertIsDisplayed()
        }
    }

    @Test
    fun statesTeachThroughSamplesFromDealThroughHintRetryAndPlacement() {
        val rounds = classification(assets, Game.STATES).deal(Difficulty.BIG, Random(5))
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(Game.STATES, {}, Difficulty.BIG) { _, _ -> rounds }
            }
        }
        val page = rounds.first()
        fun verify(placed: Int) {
            page.pieces.forEachIndexed { index, item ->
                val symbol = requireNotNull(item.symbol)
                val picture = ui.onNodeWithTag("sample-$symbol", useUnmergedTree = true)
                val description = SampleArt.read(assets, symbol).description
                picture.assert(hasContentDescription(description, substring = true)).assertIsDisplayed()
                val card = ui.onNodeWithTag("drop-piece-$index")
                if (index < placed) card.assert(hasStateDescription("הושלם"))
                else card.assert(hasContentDescription(item.spoken.text)).assertHasClickAction()
            }
        }
        fun place(index: Int, correct: Boolean) {
            val chosen = ui.onNodeWithTag("drop-piece-$index").performClick()
            if (index > 0) {
                ui.onNodeWithTag("drop-piece-0").assertIsEnabled().performClick()
                    .assert(hasStateDescription("הושלם"))
                chosen.assertIsSelected()
            }
            val slot = page.targets.indices.first { page.accepts(index, it) == correct }
            ui.onNodeWithTag("drop-target-$slot").performClick()
            ui.mainClock.advanceTimeBy(800)
        }
        verify(0)
        place(0, false)
        ui.onNodeWithTag("hint").performClick()
        verify(0)
        for (i in page.pieces.indices) {
            place(i, true)
            verify(i + 1)
        }
        ui.onNodeWithTag("next-round").assertExists()
    }

    @Test
    fun sortEveryMetalAfterAMissAndAHint() {
        val lesson = classification(assets, Game.MAGNETS)
        val rounds = lesson.deal(Difficulty.BIG, Random(10))
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(Game.MAGNETS, {}, Difficulty.BIG) { _, _ -> rounds }
            }
        }
        val page = rounds.first()
        for (item in page.pieces) {
            val symbol = requireNotNull(item.symbol)
            ui.onNodeWithTag("sample-$symbol", useUnmergedTree = true)
                .assert(hasContentDescription(SampleArt.read(assets, symbol).description, substring = true))
                .assertIsDisplayed()
            ui.onNodeWithText(symbol, useUnmergedTree = true).assertIsDisplayed()
        }
        fun place(i: Int, correct: Boolean) {
            val chosen = ui.onNodeWithTag("drop-piece-$i").performClick()
            if (i > 0) {
                ui.onNodeWithTag("drop-piece-0").assertIsEnabled().performClick()
                    .assert(hasStateDescription("הושלם"))
                chosen.assertIsSelected()
            }
            val slot = page.targets.indices.first { page.accepts(i, it) == correct }
            ui.onNodeWithTag("drop-target-$slot").performClick()
            ui.mainClock.advanceTimeBy(800)
        }
        place(0, false)
        ui.onNodeWithTag("hint").performClick()
        for (i in page.pieces.indices) place(i, true)
        ui.onNodeWithTag("next-round").assertIsDisplayed()
    }
}
