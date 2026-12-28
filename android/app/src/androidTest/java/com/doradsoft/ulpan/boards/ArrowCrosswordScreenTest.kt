package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class ArrowCrosswordScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun bank() = context.assets.open("arrow_crossword.json").bufferedReader().use { ArrowCrosswords.parse(it.readText()) }

    @Test
    fun allThirtyLayoutsHaveValidCluesAndCanBeSolved() {
        val catalog = bank()
        assertEquals(30, catalog.boards.size)
        for ((level, side) in mapOf(Difficulty.BIG to 6, Difficulty.TEEN to 7)) {
            val boards = catalog.boards.filter { it.side == side }
            assertEquals(15, boards.size)
            val seen = mutableSetOf<ArrowGrid>()
            repeat(30) { seed ->
                val deal = catalog.deal(level, Random(seed))
                assertEquals(3, deal.map { it.grid }.distinct().size)
                assertTrue(deal.all { it.grid.side == side })
                seen.addAll(deal.map { it.grid })
            }
            assertTrue(seen.size > 10)
            for (grid in boards) {
                val round = ArrowCrosswordRound(grid)
                assertEquals(if (round.illustrated) 4 else 6, grid.clues.distinct().size)
                assertTrue(grid.owners.any { it.size > 1 })
                for ((id, entry) in grid.entries.withIndex()) {
                    assertTrue(entry.clue.isNotBlank())
                    if (round.illustrated) {
                        val folder = if (entry.art.startsWith("organism_")) "organisms" else "objects"
                        context.assets.open("$folder/${entry.art}.webp").use { assertTrue(it.read() >= 0) }
                    }
                    val path = grid.runs[id]
                    for ((index, cell) in path.withIndex()) {
                        assertTrue(cell in 0 until side * side && cell !in grid.clues)
                        assertEquals(if (entry.down) index + 1 else 0, cell / side - entry.at / side)
                        assertEquals(if (entry.down) 0 else index + 1, entry.at % side - cell % side)
                        assertEquals(entry.word[index], grid.expected[cell])
                    }
                    round.selectClue(id)
                    round.enter(entry.word)
                }
                assertTrue(round.solved)
                assertEquals(grid.expected, round.letters.toMap())
            }
        }
    }

    private fun open(round: ArrowCrosswordRound, width: Dp = 1000.dp) {
        val level = if (round.illustrated) Difficulty.BIG else Difficulty.TEEN
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, true, {})) {
                Box(Modifier.widthIn(max = width).background(Paper)) {
                    ChallengeRounds(Game.ARROW_CROSSWORD, {}, level) { _, _ -> listOf(round) }
                }
            }
        }
    }

    private fun node(tag: String) = ui.onNodeWithTag("crossword-$tag")
    private fun tap(tag: String) = node(tag).performScrollTo().performClick()

    @Test
    fun nativeInputOnScreenKeysAndSharedLettersCompleteTheBoard() {
        val round = ArrowCrosswordRound(bank().boards.first())
        open(round)
        node("clue").assertTextEquals("רהיט לבגדים")
        node("input").performScrollTo().performTextReplacement("ארונ")
        node("input").performImeAction()
        node("cell-31").assertTextEquals("ן")
        tap("at-35")
        tap("cell-31")
        assertEquals(0, round.chosen)
        tap("cell-31")
        assertEquals(1, round.chosen)
        node("clue").assertTextEquals("הדר חמוץ")
        tap("at-17")
        tap("key-כ")
        node("cell-16").assertTextEquals("כ")
        tap("delete")
        assertFalse(round.letters.containsKey(16))
        tap("key-ד")
        tap("key-ו")
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        node("cell-14").assertTextEquals("ב")
        assertFalse(round.letters.containsKey(14))
        tap("key-ב")
        tap("key-י")
        tap("at-1")
        tap("key-ל")
        assertEquals(19, round.focus)
        tap("key-מ")
        tap("key-ו")
        tap("at-3")
        tap("key-ת")
        assertEquals(21, round.focus)
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        if (InstrumentationRegistry.getArguments().getString("captureCrossword") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("crossword-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        tap("key-פ")
        assertTrue(round.solved)
        node("cell-21").assertTextEquals("ף")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun narrowTeenScreenKeepsDefinitionsAndLeftDownGeometry() {
        val round = ArrowCrosswordRound(bank().boards.first { it.side == 7 })
        open(round, 320.dp)
        for ((id, entry) in round.grid.entries.withIndex()) {
            tap("at-${entry.at}")
            node("clue").assertTextEquals(entry.clue)
            node("board").performScrollTo()
            val clue = node("at-${entry.at}").fetchSemanticsNode().boundsInRoot.center
            val first = node("cell-${round.grid.runs[id].first()}").fetchSemanticsNode().boundsInRoot.center
            if (entry.down) assertTrue(first.y > clue.y) else assertTrue(first.x < clue.x)
        }
        node("key-ץ").performScrollTo().assertIsDisplayed()
        node("delete").performScrollTo().assertIsDisplayed()
    }
}
