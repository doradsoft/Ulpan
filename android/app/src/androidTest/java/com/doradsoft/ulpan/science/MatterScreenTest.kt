package com.doradsoft.ulpan.science

import android.graphics.BitmapFactory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.rememberBoardReader
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class MatterScreenTest {
    @get:Rule val ui = createComposeRule()
    private val assets get() = InstrumentationRegistry.getInstrumentation().targetContext.assets
    private val library by lazy {
        Matter.parse(assets.open("matter.json").bufferedReader().use { it.readText() })
    }
    private fun node(tag: String) = ui.onNodeWithTag(tag)
    private fun render(game: Game, round: Challenge): StateRestorationTester {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(game, {}, Difficulty.BIG) { _, _ -> listOf(round) }
            }
        }
        return restore
    }

    @Test fun everyVisibleSymbolHasAnAccessibleDecodableSample() {
        val symbols = library.samples.map { it.symbol }.toMutableSet()
        library.blocks.forEach { block -> symbols += block.elements.map { it.symbol } }
        for (game in listOf(Game.MAGNETS, Game.STATES)) {
            symbols += classification(assets, game).groups.flatten().map { requireNotNull(it.symbol) }
        }
        for (symbol in symbols) {
            val art = SampleArt.read(assets, symbol)
            assertTrue(symbol, art.description.any { it in 'א'..'ת' })
            assertTrue(symbol, art.image.startsWith("samples/") && art.image.endsWith(".png"))
            val image = assets.open(art.image).use { requireNotNull(BitmapFactory.decodeStream(it)) }
            assertEquals(symbol, image.width, image.height)
            assertTrue(symbol, image.hasAlpha())
        }
        assertTrue(SampleArt.read(assets, "He").description.contains("חסר צבע"))
    }

    @Test fun waterStartsUnlabelledAndEachDividerLocksSeparately() {
        val sample = library.samples.single { it.symbol == "H₂O" }
        val scale = ThermalScale(sample, Random(32))
        val restore = render(Game.TEMPERATURE, TemperatureRound(scale))
        val description = SampleArt.read(assets, sample.symbol).description
        ui.onNodeWithTag("sample-H₂O", useUnmergedTree = true)
            .assert(hasContentDescription(description, substring = true)).assertIsDisplayed()
        node("temperature-sample").assertTextContains("H₂O").assertTextContains("מים")
            .assertTextContains("20°C", substring = true).performClick()
        ui.onAllNodesWithText("↕").assertCountEquals(2)
        node("temperature-true").performSemanticsAction(SemanticsActions.SetProgress) { it(99f) }
        node("temperature-true").assertTextContains("99°C").assertTextContains("נמוך מדי ↑")
            .assert(hasStateDescription("99°C, נמוך מדי, הזיזו למעלה"))
        node("temperature-false").assertTextContains("↕")
        node("temperature-false").performSemanticsAction(SemanticsActions.SetProgress) { it(-7f) }
        node("temperature-true").performSemanticsAction(SemanticsActions.SetProgress) { it(102f) }
        node("temperature-false").assertTextContains("-7°C").assertTextContains("נמוך מדי ↑")
        node("temperature-true").assertTextContains("102°C").assertTextContains("גבוה מדי ↓")
            .assert(hasStateDescription("102°C, גבוה מדי, הזיזו למטה"))
        node("temperature-true").performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        restore.emulateSavedInstanceStateRestore()
        node("temperature-true").assert(hasStateDescription("ננעל"))
        node("temperature-false").assertTextContains("נמוך מדי ↑")
        ui.onNodeWithText("גבוה מדי ↓").assertDoesNotExist()
        node("replay-rounds").assertDoesNotExist()
        node("temperature-false").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        node("temperature-false").assert(hasStateDescription("ננעל"))
        node("replay-rounds").assertExists()
    }

    @Test fun dividerFeedbackClearsForTheNextSubstance() {
        val first = library.samples.first { it.symbol == "H₂O" }
        val second = library.samples.first { it.symbol != first.symbol }
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                ChallengeRounds(Game.TEMPERATURE, {}, Difficulty.BIG) { _, random ->
                    listOf(first, second).map { TemperatureRound(ThermalScale(it, random)) }
                }
            }
        }
        node("temperature-false").performSemanticsAction(SemanticsActions.SetProgress) { it(-7f) }
        node("temperature-false").assertTextContains("נמוך מדי ↑")
        node("temperature-false").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        node("temperature-true").performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        node("next-round").performClick()
        ui.onAllNodesWithText("↕").assertCountEquals(2)
        ui.onNodeWithText("נמוך מדי ↑").assertDoesNotExist()
        ui.onNodeWithText("גבוה מדי ↓").assertDoesNotExist()
    }

    @Test fun paintMixturesHaveNamedResultsAndRecoverFromAWrongChoice() {
        val catalog = library.recipes.associate { it[0].label.text to it[1].label.text to it[2].label.text }
        assertEquals("ירוק", catalog["כחול" to "צהוב"])
        assertEquals("חום", catalog["אדום" to "ירוק"])
        assertEquals("אפור", catalog["שחור" to "לבן"])
        val mix = library.paintDeal(Difficulty.BIG, Random(7))[1]
        render(Game.MIX_COLORS, PaintRound(mix))
        val correct = mix.options.indexOf(mix.target)
        node("mix-choice-" + (correct + 1) % mix.options.size).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        node("mix-choice-$correct").performClick()
        node("replay-rounds").assertExists()
    }

    @Test fun fixedAndPlacedElementsReadOnlyTheirOwnNamesWithoutDisturbingAnOpenMove() {
        val block = library.blocks.single { it.group == 8 }
        val round = ElementRound(block, Difficulty.TEEN, Random(1))
        val fixed = block.elements[block.elements.indices.first { it !in round.missing }]
        val placed = block.elements[round.missing[0]]
        var answers = 0
        val sound = mutableStateOf(true)
        lateinit var reader: BoardReader<Reading>
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, sound.value, {})) {
                reader = rememberBoardReader(round.readings.associateWith { it })
                round.Play(false, reader) { answers++ }
            }
        }
        node("elements-replay-${placed.symbol}").assertDoesNotExist()
        node("elements-place-0").assertIsNotEnabled()
        node("elements-piece-0").performClick()
        node("elements-place-0").performClick()
        val chosen = node("elements-piece-1").performClick()
        for (element in listOf(fixed, placed)) {
            node("elements-replay-${element.symbol}").performClick()
            ui.waitUntil(30_000) { reader.highlightFor(element.name) != null || reader.failed }
            ui.runOnIdle { assertFalse(reader.failed); assertEquals(0, answers) }
            chosen.assertIsSelected()
            node("elements-count").assertTextEquals("1 מתוך ${round.count}")
        }
        ui.runOnIdle { sound.value = false }
        node("elements-replay-${placed.symbol}").performClick()
        ui.runOnIdle { assertNull(reader.active); assertFalse(reader.preparing); assertEquals(0, answers) }
        chosen.assertIsSelected()
    }

    @Test fun periodicTableTilesHaveIndividualNamesAndPhysicalDestinations() {
        val block = library.blocks.single { it.group == 8 }
        val copper = block.elements[3]
        assertEquals("Cu", copper.symbol)
        assertEquals(29, copper.number)
        val round = ElementRound(block, Difficulty.BIG, Random(8))
        render(Game.ELEMENTS, round)
        for (element in block.elements) {
            // Exactly one image per element. A vacancy mustn't show a second copy.
            ui.onAllNodesWithTag("sample-${element.symbol}", useUnmergedTree = true).assertCountEquals(1)
        }
        for (id in round.tray) {
            val tile = block.elements[round.missing[id]]
            val art = SampleArt.read(assets, tile.symbol)
            val picture = ui.onNodeWithTag("sample-${tile.symbol}", useUnmergedTree = true)
            val before = picture.getUnclippedBoundsInRoot()
            node("elements-piece-$id").assert(hasContentDescription(round.pieceReading(id).text, substring = true))
                .assert(hasContentDescription(art.description, substring = true)).performClick()
            node("elements-place-$id").assertContentDescriptionEquals(round.placeName(id)).performClick()
            node("elements-piece-$id").assertDoesNotExist()
            node("elements-place-$id").assertDoesNotExist()
            assertNotEquals(before, picture.getUnclippedBoundsInRoot())
        }
        node("replay-rounds").assertExists()
    }
}
