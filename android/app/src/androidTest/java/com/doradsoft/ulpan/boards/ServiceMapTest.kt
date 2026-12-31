package com.doradsoft.ulpan.boards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.AnswerReadings
import com.doradsoft.ulpan.speech.rememberBoardReader
import com.doradsoft.ulpan.speech.Reading
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class ServiceMapTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun read(file: String) = context.assets.open(file).bufferedReader().use { it.readText() }
    private val voice by lazy { AnswerReadings(::read) }
    private val data = JSONObject(read("service_regions.json"))
    private val maps = listOf("POLICE", "MDA", "FIRE_RESCUE", "JUDEA_SAMARIA").associateWith { ServiceMap(data.getJSONObject(it)) }
    private val world by lazy { ServiceMap(JSONObject(read("world_regions.json")).getJSONObject("CONTINENTS")) }

    @Test
    fun everyRegionHoldsItsLabelAndEveryNameHasAReading() {
        assertEquals(maps.keys, data.keys().asSequence().toSet())
        for (map in maps.values) for (board in map.boards) {
            assertEquals(board === map.country && map !== maps["JUDEA_SAMARIA"], board.lens != null)
            for ((i, piece) in board.pieces.withIndex()) {
                assertTrue(piece.name, piece.label in piece)
                // A point under the lens belongs to the enlarged map.
                if (board.zoomAt(piece.label) == 1f) assertEquals(piece.name, i, board.regionAt(piece.label))
                assertTrue(piece.name, piece.stations.none { it.name == piece.name })
                for (name in piece.stations.map { it.name } + piece.name) assertNotNull(name, voice.resolve(name))
            }
            assertNotNull(board.puzzle, voice.resolve(board.puzzle))
            assertNotNull(board.stations, voice.resolve(board.stations))
        }
    }

    @Test
    fun theRegionsBesideGazaCoverIt() {
        // The city of Gaza, Khan Yunis and Rafah, on the map of the country and on the board of the southern district.
        val country = listOf(MapPoint(200.4f, 234.4f), MapPoint(184.3f, 254f), MapPoint(178.5f, 260.2f))
        fun RegionBoard.on(points: List<MapPoint>) = points.map { at -> regionAt(at)?.let { pieces[it].name } }
        fun south(id: String) = maps.getValue(id).districts.first { it.puzzle.endsWith("דרום") }
        assertEquals(List(3) { "דרום" }, maps.getValue("POLICE").country.on(country))
        assertEquals(listOf("לכיש", "נגב", "נגב"), maps.getValue("MDA").country.on(country))
        assertEquals(List(3) { "דרום" }, maps.getValue("FIRE_RESCUE").country.on(country))
        assertEquals(List(3) { "נגב מערבי" },
            south("POLICE").on(listOf(MapPoint(112.5f, 82.7f), MapPoint(86.7f, 114.4f), MapPoint(77.2f, 124.3f))))
        assertEquals(listOf("אשקלון", "באר שבע", "באר שבע"),
            south("FIRE_RESCUE").on(listOf(MapPoint(111.5f, 80.2f), MapPoint(85.5f, 112.1f), MapPoint(76f, 122f))))
        // The coast is seen on the board of the district as well.
        for (id in listOf("POLICE", "FIRE_RESCUE")) assertTrue(south(id).sea.isNotEmpty())
    }

    @Test
    fun countriesGoOnTheWorldAndThenBuildTheirContinent() {
        assertEquals(6, world.country.pieces.size)
        assertEquals(4, world.districts.size)
        val cards = world.country.pieces.flatMap { it.stations }
        assertTrue(cards.size >= 50 && cards.size == cards.distinctBy { it.name }.size && cards.all { it.shape.isNotEmpty() })
        for (board in world.boards) {
            for ((i, piece) in board.pieces.withIndex()) {
                // The name of a fixed piece stands beside it.
                if (!piece.fixed) assertEquals(piece.name, i, board.regionAt(piece.label))
                for (station in piece.stations) assertEquals(station.name, i, board.regionAt(station.at))
                assertNotNull(piece.name, voice.resolve(piece.name))
                for (station in piece.stations) assertNotNull(station.name, voice.resolve(station.name))
            }
            assertNotNull(board.puzzle, voice.resolve(board.puzzle))
        }
        assertNotNull(voice.resolve(world.country.stations))
        for ((level, sizes) in listOf(Difficulty.LITTLE to listOf(6, 4), Difficulty.BIG to listOf(6, 6, 8), Difficulty.TEEN to listOf(6, 8, 12, 12))) {
            val rounds = world.deal(level, Random(5)).map { ServiceMapRound(it, voice) }
            assertEquals(sizes, rounds.map { it.cards.size })
            for (round in rounds) assertTrue(round.cards.none { round.board.pieces[it.region].fixed })
            // Only the world is the base of a later round.
            assertEquals(rounds.indices.map { it == 0 }, rounds.map { it.foundation })
        }
    }

    @Test
    fun aNewCardTakesTheSlotOfThePlacedOne() {
        val round = world.deal(Difficulty.TEEN, Random(2))[1]
        assertEquals(listOf(0, 1, 2, 3), round.slots(emptyList()))
        assertEquals(listOf(0, 4, 2, 3), round.slots(listOf(1)))
        assertEquals(listOf(6, 5, 2, 3), round.slots(listOf(1, 4, 0)))
        assertEquals(listOf(null, null, 2, null), round.slots(listOf(1, 4, 0, 5, 6, 7, 3)))
    }

    @Test
    fun outpostsFollowTheSettlementsOnTheSameMap() {
        for ((name, map) in maps) assertEquals(if (name == "JUDEA_SAMARIA") 1 else 0, map.more.size)
        val map = maps.getValue("JUDEA_SAMARIA")
        val outposts = map.more.single()
        assertEquals(map.country.pieces.map { it.name to it.outline }, outposts.pieces.map { it.name to it.outline })
        val towns = map.country.pieces.flatMap { it.stations }.map { it.name }
        for (piece in outposts.pieces) assertTrue(piece.name, piece.stations.size >= 2 && piece.stations.none { it.name in towns })
        assertSame(outposts, map.deal(Difficulty.BIG, Random(1)).last().board)
    }

    @Test
    fun levelsGoFromTheCountryToItsDivisions() {
        for (map in maps.values) for (level in Difficulty.entries - Difficulty.BABY) repeat(12) { seed ->
            val rounds = map.deal(level, Random(seed))
            val parts = when {
                map.districts.isEmpty() || level == Difficulty.LITTLE -> 0
                level == Difficulty.BIG -> 1
                else -> 2
            }
            val more = if (level == Difficulty.LITTLE) 0 else map.more.size
            assertEquals((if (parts == 0) 2 else 1 + 2 * parts) + more, rounds.size)
            assertSame(map.country, rounds[0].board)
            assertEquals(map.country.pieces.size, rounds[0].cards.size + rounds[0].ready.size)
            for (round in rounds) {
                assertEquals(!round.puzzle || level != Difficulty.TEEN, round.outlined)
                assertEquals(round.cards.size, round.cards.distinctBy { it.name }.size)
                for (card in round.cards) {
                    val home = round.board.pieces[card.region]
                    if (round.puzzle) assertEquals(home.name, card.name)
                    else assertTrue(card.name, home.stations.any { it.name == card.name && it.at == card.at })
                }
            }
        }
    }

    @Test
    fun piecesSnapThroughTheLensAndOnlyAnEmptyPlaceIsAMistake() {
        val map = maps.getValue("POLICE")
        val round = map.deal(Difficulty.TEEN, Random(1)).first()
        val lens = map.country.lens!!
        fun card(name: String) = round.cards.indexOfFirst { it.name == name }
        fun home(name: String) = map.country.pieces.first { it.name == name }.label
        val city = home("תל אביב")
        for (point in listOf(city, MapPoint(city.x * lens.zoom + lens.dx, city.y * lens.zoom + lens.dy))) {
            assertEquals(round.cards[card("תל אביב")].region, round.landing(emptyList(), card("תל אביב"), point))
        }
        val south = round.cards[card("דרום")].region
        assertEquals(south, round.landing(emptyList(), card("צפון"), home("דרום")))
        assertNull(round.landing(listOf(card("דרום")), card("צפון"), home("דרום")))
        assertNull(round.landing(emptyList(), card("צפון"), MapPoint(20f, 470f)))
    }

    @Test
    fun aMissKeepsTheCardAndTheLastPieceEndsTheRound() {
        val map = maps.getValue("MDA")
        val round = ServiceMapRound(map.deal(Difficulty.LITTLE, Random(3)).first(), voice)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, false, {})) {
                Box(Modifier.background(Paper)) {
                    ChallengeRounds(Game.MDA_MAP, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
                }
            }
        }
        fun put(card: Int, region: Int) {
            ui.onNodeWithTag("map-card-$card").performClick()
            ui.onNodeWithTag("map-region-$region").performSemanticsAction(SemanticsActions.OnClick)
            ui.waitForIdle()
        }
        ui.onNodeWithTag("service-map").assertIsDisplayed()
        put(0, round.cards[1].region)
        assertEquals(emptyList<Int>(), round.placed)
        assertEquals(0, round.selected)
        // The missed card stays selected.
        ui.onNodeWithTag("map-region-${round.cards[0].region}").performSemanticsAction(SemanticsActions.OnClick)
        ui.waitForIdle()
        assertEquals(listOf(0), round.placed)
        for (i in 1..<round.cards.size) put(i, round.cards[i].region)
        assertEquals(round.cards.indices.toList(), round.placed)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun aWideScreenGivesTheCardsTheirFullWidth() {
        val round = ServiceMapRound(maps.getValue("POLICE").deal(Difficulty.LITTLE, Random(3)).first(), voice)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, false, {})) {
                val reader = rememberBoardReader(emptyMap<Reading, Reading>())
                Box(Modifier.requiredSize(960.dp, 440.dp)) { round.Play(false, reader) {} }
            }
        }
        val card = ui.onNodeWithTag("map-card-0").getUnclippedBoundsInRoot()
        assertTrue("${card.width}", card.width > 160.dp)
    }

    @Test
    fun aPuzzleCanBeSkippedOnlyAfterItWasBuiltOnce() {
        val map = maps.getValue("JUDEA_SAMARIA")
        val deals = mutableListOf<List<ServiceMapRound>>()
        val built = mutableStateOf(false)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, false, {}, built)) {
                ChallengeRounds(Game.JUDEA_SAMARIA_MAP, {}, Difficulty.LITTLE) { level, random ->
                    map.deal(level, random).map { ServiceMapRound(it, voice) }.also { deals += it }
                }
            }
        }
        fun finish(round: ServiceMapRound) {
            for (i in round.cards.indices) {
                ui.onNodeWithTag("map-card-$i").performClick()
                ui.onNodeWithTag("map-region-${round.cards[i].region}").performSemanticsAction(SemanticsActions.OnClick)
                ui.waitForIdle()
            }
        }
        ui.onNodeWithTag("skip-round").assertDoesNotExist()
        finish(deals.last()[0])
        ui.onNodeWithTag("next-round").performClick()
        // The stations are not a foundation, so they are always played.
        ui.onNodeWithTag("skip-round").assertDoesNotExist()
        finish(deals.last()[1])
        ui.onNodeWithTag("replay-rounds").performClick()
        ui.onNodeWithTag("skip-round").performClick()
        ui.waitForIdle()
        ui.onNodeWithTag("skip-round").assertDoesNotExist()
        finish(deals.last()[1])
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
