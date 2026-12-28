package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

class ParkingScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun catalog() = context.assets.open("parking.json").bufferedReader().use { ParkingLots.parse(it.readText()) }

    @Test
    fun allThirtyLotsHavePlayableShortestWitnessesAndOrderedDeals() {
        val data = catalog()
        val ranges = mapOf(Difficulty.LITTLE to 2..3, Difficulty.BIG to 4..6, Difficulty.TEEN to 7..11)
        assertEquals(ranges.keys, Game.PARKING.levels)
        assertEquals(30, data.lots.size)
        assertEquals(30, data.lots.map { it.cars }.distinct().size)
        for ((level, lengths) in ranges) {
            assertEquals(10, data.lots.count { it.witness.size in lengths })
            val openings = mutableSetOf<ParkingLot>()
            repeat(24) { seed ->
                val deal = data.deal(level, Random(seed))
                val costs = deal.map { it.lot.witness.size }
                assertEquals(4, deal.map { it.lot.cars }.distinct().size)
                assertTrue(costs.all { it in lengths })
                assertEquals(costs.sorted(), costs)
                openings.add(deal.first().lot)
            }
            assertTrue(openings.size > 1)
        }
        for ((index, lot) in data.lots.withIndex()) {
            val shortest = checkNotNull(lot.shortest(lot.initial))
            assertEquals("Lot $index", lot.witness.size, shortest.size)
            for (path in listOf(lot.witness, shortest)) {
                val round = ParkingRound(lot)
                for ((step, move) in path.withIndex()) {
                    val before = lot.coordinate(round.state, move.id)
                    val done = round.slide(move.id, move.delta)
                    assertEquals(before + move.delta, lot.coordinate(round.state, move.id))
                    assertEquals("Lot $index move $step", step == path.lastIndex, done)
                }
                assertTrue(lot.solved(round.state))
            }
        }
    }

    @Test
    fun dragToTheBlockerGetACurrentHintAndDriveOut() {
        val lot = catalog().lots[10]
        val round = ParkingRound(lot)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, true, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.PARKING, {}, Difficulty.BIG) { _, _ -> listOf(round) }
                }
            }
        }
        fun node(tag: String) = ui.onNodeWithTag("parking-$tag")
        fun tap(tag: String) = node(tag).performScrollTo().performClick()
        fun coordinate(id: Int) = lot.coordinate(round.state, id)
        fun center(id: Int) = node("car-$id").fetchSemanticsNode().boundsInRoot.center
        node("undo").assertIsNotEnabled()
        node("grid").performScrollTo()
        val unit = node("grid").fetchSemanticsNode().size.width / 6f
        val start = center(0)
        assertTrue(center(1).x > start.x)
        if (InstrumentationRegistry.getArguments().getString("captureParking") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("parking-board.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        // The car in column five stops the red car before its intended destination.
        ui.onRoot().performTouchInput { swipe(start, start + Offset(3 * unit, .3f * unit), 340) }
        ui.waitForIdle()
        assertEquals(2, coordinate(0))
        node("forward").assertIsNotEnabled()
        tap("undo")
        assertEquals(lot.initial, round.state)
        tap("car-4")
        tap("back")
        tap("back")
        assertEquals(1, coordinate(4))
        ui.onNodeWithTag("hint").performScrollTo().performClick()
        ui.waitUntil(timeoutMillis = 5_000) { round.guide != null }
        assertEquals(lot.shortest(round.state)!!.first(), round.guide)
        assertNotEquals(lot.witness.first(), round.guide)
        tap("restart")
        assertNull(round.guide)
        assertEquals(lot.initial, round.state)

        tap("car-4")
        tap("back")
        node("grid").performScrollTo()
        val truck = center(1)
        ui.onRoot().performTouchInput { swipe(truck, truck + Offset(0f, 2 * unit), 330) }
        ui.waitForIdle()
        assertEquals(3, coordinate(1))
        val blocker = center(5)
        ui.onRoot().performMouseInput {
            moveTo(blocker)
            press()
            moveTo(blocker + Offset(0f, unit))
            release()
        }
        ui.waitForIdle()
        assertEquals(3, coordinate(5))
        assertFalse(lot.solved(round.state))
        tap("car-0")
        repeat(3) { tap("forward") }
        assertTrue(lot.solved(round.state))
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
