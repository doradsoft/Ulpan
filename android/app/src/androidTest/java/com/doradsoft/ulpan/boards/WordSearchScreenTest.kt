package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class WordSearchScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun book() = context.assets.open("word_search.json").bufferedReader().use { WordSearchBook.parse(it.readText()) }

    @Test
    fun allTopicsHavePicturesReadingsAndPlayableWordsAtEveryLevel() {
        val catalog = book()
        val sizes = mapOf(Difficulty.LITTLE to 5, Difficulty.BIG to 7, Difficulty.TEEN to 9)
        assertEquals(sizes.keys, Game.WORD_SEARCH.levels)
        assertEquals(12, catalog.topics.map { it.title }.distinct().size)
        for (topic in catalog.topics) {
            for (term in topic.words) {
                val folder = if (term.art.startsWith("organism_")) "organisms" else "objects"
                context.assets.open("$folder/${term.art}.webp").use {
                    assertNotNull(term.art, android.graphics.BitmapFactory.decodeStream(it))
                }
                assertEquals(term.reading.syllables.size, term.reading.sounds.size)
            }
            for ((level, side) in sizes) {
                repeat(8) { seed ->
                    val square = topic.generate(level, Random(seed))
                    assertEquals(side, square.side)
                    assertEquals(side * side, square.letters.length)
                    assertEquals((side + 1) / 2, square.terms.map { it.text }.distinct().size)
                    for ((id, path) in square.placements.withIndex()) {
                        assertEquals(id, square.match(path))
                        assertEquals(square.terms[id].text, path.map { square.letters[it] }.joinToString(""))
                    }
                    assertEquals(side == 9, square.placements.any { it[1] - it[0] == side - 1 })
                }
            }
        }
        for (level in sizes.keys) {
            val rounds = catalog.deal(level, Random(157))
            assertEquals(3, rounds.map { it.topic }.distinct().size)
            for (round in rounds) assertEquals(round.square.terms.map { it.reading }, round.readings)
        }
    }

    @Test
    fun touchMouseAndTapsFindEveryWordWithACrossingAndADiagonal() {
        val fruit = book().topics.first()
        val square = (0..300).asSequence().map { fruit.generate(Difficulty.TEEN, Random(it)) }
            .first { board ->
                val cells = board.placements.flatten()
                cells.size > cells.distinct().size
            }
        val paths = square.placements
        val shared = paths.flatten().first { cell -> paths.count { cell in it } > 1 }
        val ids = paths.indices.sortedByDescending { shared in paths[it] }
        val round = WordSearchRound(fruit.title, square)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.WORD_SEARCH, {}, Difficulty.TEEN) { _, _ -> listOf(round) }
                }
            }
        }
        fun node(tag: String) = ui.onNodeWithTag("words-$tag")
        fun point(cell: Int) = node("cell-$cell").fetchSemanticsNode().boundsInRoot.center
        fun tap(tag: String) = node(tag).performScrollTo().performClick()
        for (id in ids) node("entry-$id").assert(hasText(square.terms[id].text)).assertHasClickAction()
        tap("entry-${ids.first()}")
        node("grid").performScrollTo()
        assertTrue(point(0).x < point(8).x)
        val first = paths[ids[0]]
        val a = point(first.first())
        val b = point(first.last())
        ui.onRoot().performTouchInput { swipe(a, b, 330) }
        ui.waitForIdle()
        assertEquals(first, round.found[ids[0]])
        val second = paths[ids[1]]
        val c = point(second.first())
        val d = point(second.last())
        ui.onRoot().performMouseInput {
            moveTo(c)
            press()
            moveTo(d)
            release()
        }
        ui.waitForIdle()
        assertEquals(second, round.found[ids[1]])
        assertEquals(2, round.found.values.count { shared in it })
        tap("entry-${ids[1]}")
        if (InstrumentationRegistry.getArguments().getString("captureWords") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("words-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        for (id in ids.drop(2)) {
            if (id == ids.last()) {
                ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
                ui.onNodeWithTag("hint").performScrollTo().performClick()
                assertEquals(id, round.guide)
            }
            val path = paths[id]
            tap("cell-${path.first()}")
            tap("cell-${path.last()}")
            assertEquals(path, round.found[id])
        }
        assertEquals(5, round.progressValue)
        assertNull(round.guide)
        ui.onNodeWithTag("replay-rounds").assertExists()
        for (id in ids) node("entry-$id").assertHasClickAction()
    }
}
