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
import com.doradsoft.ulpan.speech.AnswerReadings
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class ServiceScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun read(file: String) = context.assets.open(file).bufferedReader().use { it.readText() }
    private val voice by lazy { AnswerReadings(::read) }
    private val catalog by lazy { JSONObject(read("services.json")) }
    private fun data(game: Game) = ServiceData(catalog.getJSONObject(game.subcategories.single().name), voice)
    private fun art(name: String) = context.resources.getIdentifier(name, "drawable", context.packageName).also {
        assertNotEquals(name, 0, it)
    }

    @Test fun everyTrackUsesItsOwnOrderAndEveryInsigniaIsWornByItsUnit() {
        val counts = mapOf("IDF" to 18, "POLICE" to 17, "MDA" to 19, "FIRE_RESCUE" to 15)
        for ((topic, count) in counts) {
            val game = Game.valueOf("${topic}_RANKS")
            val service = data(game)
            val tracks = service.tracks().associateBy { it.name }
            val badges = tracks.values.flatMap { track -> track.ranks.map { art(it.second) } }.toSet()
            assertEquals(count, badges.size)
            // The cards of MDA and the fire service are maps and not a chart.
            val units = Game.entries.find { it.name == "${topic}_UNITS" }
            for (level in game.levels) {
                val shown = mutableSetOf<Int>()
                repeat(400) { seed ->
                    val rank = service.deal(game, level, Random(seed), ::art)
                    assertEquals(service.group(game, level, Random(seed)), rank.header)
                    val track = tracks.getValue(rank.header).ranks
                    val places = rank.items.map { item -> track.indexOfFirst { it.first == item.name.text } }
                    assertEquals(3, places.toSet().size)
                    if (level == Difficulty.TEEN) assertEquals(places.sorted(), places)
                    for ((item, place) in rank.items.zip(places)) assertEquals(art(track[place].second), item.art)
                    shown += rank.items.map { it.art!! }
                    complete(rank)
                }
                assertEquals(badges, shown)
                val deals = mutableSetOf<String>()
                repeat(12) { seed ->
                    val deal = service.deal(units ?: game, level, Random(seed), ::art)
                    if (units != null) {
                        assertEquals(service.group(units, level, Random(seed)), deal.header)
                        val set = service.insignia(::art).single { it.name == deal.header }
                        assertTrue(level.ordinal in set.levels)
                        assertEquals(if (level == Difficulty.TEEN) 5 else 3, deal.pieces.map { it.art }.toSet().size)
                        assertTrue(set.units.containsAll(deal.pieces))
                    }
                    deals += deal.varietyKey
                    complete(deal)
                }
                assertTrue(deals.size > 1)
            }
        }
    }

    private fun complete(round: ServiceRound) {
        assertEquals(false, round.place(0, 1))
        assertEquals(0, round.progressValue)
        assertNull(round.place(0, 0))
        assertNull(round.place(0, 0))
        assertNull(round.place(1, 1))
        assertEquals(true, round.place(2, 2))
    }

    @Test fun equipmentCanOnlyWinOnItsOwnShelfOnEveryLayout() {
        val warehouse = Warehouses.parse(read("warehouse.json"))
        for (game in Game.entries.filter { it.name.endsWith("_DEPOT") }) {
            val supplies = data(game).equipment()
            assertEquals(supplies.size, supplies.distinctBy { it.shelf }.size)
            assertEquals(supplies.size, supplies.distinctBy { it.icon }.size)
            val played = mutableSetOf<WarehouseMap>()
            for (level in game.levels) repeat(12) { seed ->
                val rounds = warehouse.deal(level, Random(seed), WarehouseSession(), supplies)
                assertEquals(4, rounds.distinctBy { it.map }.size)
                for (round in rounds) {
                    val map = round.map
                    assertEquals(map.count, round.words.distinct().size)
                    if (map.count > 1) assertFalse(map.solved(map.initial.copy(boxes = map.targets.reversed()), round.words))
                    if (played.add(map)) {
                        for ((index, code) in map.witness.withIndex()) {
                            assertEquals(index == map.witness.lastIndex, round.move(WarehouseStep.entries.single { it.code == code }))
                        }
                        round.undo()
                        assertFalse(map.solved(round.position, round.words))
                        round.reset()
                        assertEquals(map.initial, round.position)
                    }
                }
            }
            assertEquals(warehouse.maps.toSet(), played)
        }
    }

    @Test fun matchAnInsignia() = play(Game.MDA_RANKS, Difficulty.BIG)
    @Test fun orderOfficers() = play(Game.IDF_RANKS, Difficulty.TEEN)
    @Test fun dressTheFigures() = play(Game.POLICE_UNITS, Difficulty.BIG)
    @Test fun takeSuppliesToShelves() = play(Game.POLICE_DEPOT, Difficulty.TEEN)

    private fun play(game: Game, level: Difficulty) {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, false, {})) {
                Box(Modifier.background(Paper)) { ServiceScreen(game, {}, level) }
            }
        }
        ui.waitForIdle()
        if (InstrumentationRegistry.getArguments().getString("captureServices") == "true") {
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("${game.name}.png", Context.MODE_PRIVATE).use {
                assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        if (game == Game.POLICE_DEPOT) {
            ui.onNodeWithTag("warehouse-words").assertDoesNotExist()
            for (i in 0..2) {
                ui.onNodeWithTag("warehouse-shelf-$i").assertIsDisplayed()
                ui.onNodeWithTag("warehouse-label-$i", useUnmergedTree = true).assertExists()
            }
            return
        }
        fun tap(tag: String) = ui.onNodeWithTag("service-$tag").performScrollTo().performClick()
        tap("card-1")
        tap("slot-0")
        ui.onNodeWithTag("service-card-1").assertExists()
        tap("slot-0")
        tap("card-0")
        ui.onNodeWithTag("service-card-0").assertDoesNotExist()
        for (i in 1..2) {
            tap("card-$i")
            tap("slot-$i")
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
