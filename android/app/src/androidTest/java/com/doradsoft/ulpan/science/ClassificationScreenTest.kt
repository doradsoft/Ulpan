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
                        assertEquals(2, names.intersect(setOf("ברזל", "ניקל", "קובלט")).size)
                }
            }
            assertTrue(hands.size > 5)
        }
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
        fun place(i: Int, correct: Boolean) {
            ui.onNodeWithTag("drop-piece-$i").performClick()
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
