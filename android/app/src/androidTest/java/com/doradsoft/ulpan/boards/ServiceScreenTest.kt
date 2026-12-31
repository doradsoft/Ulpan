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

    @Test fun everyTrackUsesItsOwnOrder() {
        val counts = mapOf("IDF" to 18, "POLICE" to 17, "MDA" to 19, "FIRE_RESCUE" to 15)
        for ((topic, count) in counts) {
            val game = Game.valueOf("${topic}_RANKS")
            val service = data(game)
            val tracks = service.tracks().associateBy { it.name }
            val badges = tracks.values.flatMap { track -> track.ranks.map { art(it.second) } }.toSet()
            assertEquals(count, badges.size)
            for (level in game.levels) {
                val shown = mutableSetOf<Int>()
                repeat(400) { seed ->
                    val rank = service.deal(level, Random(seed), ::art)
                    assertEquals(service.track(Random(seed)), rank.header)
                    val track = tracks.getValue(rank.header).ranks
                    val places = rank.items.map { item -> track.indexOfFirst { it.first == item.name.text } }
                    assertEquals(3, places.toSet().size)
                    if (level == Difficulty.TEEN) assertEquals(places.sorted(), places)
                    for ((item, place) in rank.items.zip(places)) assertEquals(art(track[place].second), item.art)
                    shown += rank.items.map { it.art }
                    complete(rank)
                }
                assertEquals(badges, shown)
                val deals = mutableSetOf<String>()
                repeat(12) { seed -> deals += service.deal(level, Random(seed), ::art).varietyKey }
                assertTrue(deals.size > 1)
            }
        }
    }

    @Test fun everyStageOfTheUnitsHasOneAnswerForEachPlace() {
        for (game in listOf(Game.IDF_UNITS, Game.POLICE_UNITS)) {
            val uniforms = data(game).uniforms(::art)
            for (level in game.levels) {
                val teen = level == Difficulty.TEEN
                val stages = if (game == Game.POLICE_UNITS) listOf(UniformStage.PLACES, UniformStage.LINE, UniformStage.LINE)
                    else listOfNotNull(UniformStage.PLACES, UniformStage.DRESS, UniformStage.LINE, UniformStage.MIXED.takeIf { teen })
                val worn = mutableSetOf<Int>()
                val dressed = mutableSetOf<String>()
                repeat(400) { seed ->
                    val rounds = uniforms.deal(level, Random(seed))
                    val subjects = uniforms.subjects(level, Random(seed))
                    assertEquals(stages, rounds.map { it.stage })
                    for (round in rounds) {
                        assertEquals(round.items.size, round.items.distinctBy { it.art }.size)
                        assertEquals(round.items.size, round.items.distinctBy { it.label.text }.size)
                        for (target in 0 until round.targets) assertTrue(round.items.any { it.home == target })
                        val spare = round.items.count { it.home == null }
                        when (round.stage) {
                            UniformStage.PLACES -> {
                                assertEquals(0, spare)
                                val beret = round.items.firstOrNull { it.spot == "beret" }?.art
                                val branch = when (beret) {
                                    null -> "police_officers"
                                    art("insignia_beret_air_force") -> "idf_air"
                                    art("insignia_beret_navy") -> "idf_navy"
                                    else -> "idf_officers"
                                }
                                assertTrue(round.items.single { it.spot == "rank" }.art in (1..9).map { art("rank_${branch}_$it") })
                            }
                            UniformStage.DRESS -> {
                                val kit = uniforms.kits.single { it.question.text == round.question.text }
                                assertTrue("kit:${kit.name.text}" in subjects)
                                assertEquals(kit.items.map { it.art }.toSet(), round.items.filter { it.home == 0 }.map { it.art }.toSet())
                                assertEquals(if (teen) 6 else kit.items.size + 2, round.items.size)
                                dressed += kit.name.text
                            }
                            UniformStage.LINE -> {
                                assertEquals(if (teen) 2 else 0, spare)
                                for (item in round.items) item.home?.let { home ->
                                    assertTrue(uniforms.sets.any { set -> set.units.any { it.art == item.art && it.name.text == round.figures[home].name?.text } })
                                    worn += item.art
                                }
                            }
                            UniformStage.MIXED -> {
                                assertEquals(3, round.items.filter { it.spot == "beret" }.distinctBy { it.art }.size)
                                for (item in round.items) {
                                    val kit = uniforms.kits.single { it.name.text == round.figures[item.home!!].name?.text }
                                    assertTrue(kit.items.any { it.art == item.art })
                                }
                            }
                        }
                        if (seed < 40) finish(round)
                    }
                    if (game == Game.POLICE_UNITS) assertEquals(6, rounds.drop(1).flatMap { it.figures }.distinctBy { it.name?.text }.size)
                }
                assertEquals(uniforms.sets.filter { level.ordinal in it.levels }.flatMap { set -> set.units.map { it.art } }.toSet(), worn)
                assertEquals(uniforms.kits.size, dressed.size)
            }
        }
    }

    @Test fun everyUnitIsOnParadeOnceBeforeOneComesBack() {
        val uniforms = data(Game.IDF_UNITS).uniforms(::art)
        assertEquals(uniforms.kits.toSet(), uniforms.kits.map(uniforms::parade).toSet())
        repeat(100) { seed ->
            val (first, dress) = uniforms.deal(Difficulty.BIG, Random(seed))
            val own = uniforms.kits.single { it.question.text == dress.question.text }
            val parade = uniforms.parade(own)
            assertNotEquals(own.name.text, parade.name.text)
            assertTrue(first.items.map { it.art }.containsAll(parade.items.map { it.art }))
        }
    }

    private fun finish(round: UniformRound) {
        val owned = round.items.indices.filter { round.items[it].home != null }
        for (i in round.items.indices) if (round.items[i].home != 0) assertEquals(false, round.place(i, 0))
        assertEquals(0, round.progressValue)
        for (i in owned) {
            val home = round.items[i].home!!
            assertEquals(true.takeIf { i == owned.last() }, round.place(i, home))
            assertNull(round.place(i, home))
        }
    }

    @Test fun everySetAndEveryUnitIsPlayedBeforeOneComesBack() {
        DealHistory.clear()
        val uniforms = data(Game.IDF_UNITS).uniforms(::art)
        val played = List(5) {
            val subjects = uniforms.subjects(Difficulty.TEEN, Random(DealHistory.freshSubjectSeed("units") { seed -> uniforms.subjects(Difficulty.TEEN, Random(seed)) }))
            subjects.also { DealHistory.playSubjects("units", it) }
        }
        assertEquals(5, played.distinctBy { it[0] }.size)
        assertEquals(5, played.distinctBy { it[1] }.size)
        DealHistory.clear()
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
    @Test fun dressTheOfficer() {
        show(Game.POLICE_UNITS, Difficulty.BIG)
        fun tap(tag: String) = ui.onNodeWithTag("uniform-$tag").performScrollTo().performClick()
        // A screen reader names an empty place by its number.
        for (i in 0..4) ui.onNodeWithTag("uniform-place-$i").assertContentDescriptionEquals(placeNames[i].text)
        tap("card-1")
        tap("place-0")
        ui.onNodeWithTag("uniform-card-1").assertExists()
        // Either side can be the first.
        tap("place-0")
        tap("card-0")
        ui.onNodeWithTag("uniform-card-0").assertDoesNotExist()
        for (i in 1..4) {
            tap("card-$i")
            tap("place-$i")
        }
        ui.onNodeWithTag("uniform-card-4").assertDoesNotExist()
    }
    @Test fun takeSuppliesToShelves() = play(Game.POLICE_DEPOT, Difficulty.TEEN)

    private fun show(game: Game, level: Difficulty) {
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
    }

    private fun play(game: Game, level: Difficulty) {
        show(game, level)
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
