package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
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

class WarehouseScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun bank() = context.assets.open("warehouse.json").bufferedReader().use { Warehouses.parse(it.readText()) }

    @Test
    fun everyBoardCanDeliverItsBoxesToTheirNumberedTargets() {
        val data = bank()
        assertEquals(24, data.maps.size)
        assertEquals(8, data.verses.distinct().size)
        for ((index, level) in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN).withIndex()) {
            assertEquals(8, data.maps.count { it.count == index + 1 })
            val seen = mutableSetOf<WarehouseMap>()
            repeat(20) { seed ->
                val rounds = data.deal(level, Random(seed), WarehouseSession())
                assertEquals(4, rounds.map { it.verse }.distinct().size)
                assertEquals(4, rounds.map { it.map }.distinct().size)
                assertTrue(rounds.all { it.map.count == index + 1 })
                seen.addAll(rounds.map { it.map })
            }
            assertEquals(8, seen.size)
        }
        for ((index, map) in data.maps.withIndex()) {
            var position = map.initial
            for ((i, code) in map.witness.withIndex()) {
                val step = WarehouseStep.entries.single { it.code == code }
                val next = checkNotNull(map.move(position, step)) { "Map $index, step $i" }
                assertEquals(map.adjacent(position.player, step), next.player)
                for (id in position.boxes.indices) {
                    val cell = position.boxes[id]
                    assertEquals(if (cell == next.player) map.adjacent(cell, step) else cell, next.boxes[id])
                }
                position = next
            }
            assertEquals("Map $index", map.targets, position.boxes)
            assertTrue(map.solved(position, emptyList()))
            for (verse in data.verses) {
                val words = verse.holes(map.count).map { verse.words[it] }
                assertTrue(map.solved(position, words))
            }
        }
    }

    @Test
    fun keyboardTapSwipeWordModeHintAndNumberedDelivery() {
        val data = bank()
        val map = data.maps[8]
        val verse = data.verses[2]
        lateinit var round: WarehouseRound
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    WarehouseGame({}, Difficulty.BIG) { _, _, session ->
                        listOf(WarehouseRound(map, verse, session).also { round = it })
                    }
                }
            }
        }
        fun node(tag: String) = ui.onNodeWithTag("warehouse-$tag")
        fun tap(tag: String) = node(tag).performScrollTo().performClick()
        node("source").assertDoesNotExist()
        ui.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        ui.waitForIdle()
        assertEquals(27, round.position.player)
        tap("words")
        assertEquals(map.initial, round.position)
        node("source").assertTextEquals("בראשית א׳, ח׳")
        node("hole-0").assertTextEquals("1")
        node("hole-1").assertTextEquals("2")
        assertEquals(listOf("ערב", "שני"), round.words)
        tap("cell-27")
        assertEquals(27, round.position.player)
        tap("undo")
        assertEquals(map.initial, round.position)
        tap("L")
        tap("reset")
        assertEquals(map.initial, round.position)
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        ui.waitUntil(timeoutMillis = 5_000) { round.guide != null }
        assertEquals(map.nextStep(round.position, round.words), round.guide)
        node("grid").performScrollTo().performTouchInput {
            swipe(center, center - Offset(width * .25f, 0f), 250)
        }
        ui.waitForIdle()
        assertNull(round.guide)
        assertEquals(27, round.position.player)
        tap("cell-26")
        tap("L")
        tap("U")
        tap("R")
        tap("R")
        node("hole-1").assertTextEquals("שני")
        node("hole-0").assertTextEquals("1")
        if (InstrumentationRegistry.getArguments().getString("captureWarehouse") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("warehouse-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        tap("U")
        node("hole-0").assertTextEquals("ערב")
        ui.onNodeWithTag("replay-rounds").assertExists()
        assertEquals(map.targets, round.position.boxes)
    }
}
