package com.doradsoft.ulpan.science

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class MatterScreenTest {
    @get:Rule val ui = createComposeRule()
    private val library by lazy {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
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

    @Test fun waterStartsUnlabelledAndEachDividerLocksSeparately() {
        val sample = library.samples.single { it.symbol == "H₂O" }
        val scale = ThermalScale(sample, Random(32))
        val restore = render(Game.TEMPERATURE, TemperatureRound(scale))
        ui.onAllNodesWithText("↕").assertCountEquals(2)
        node("temperature-true").performSemanticsAction(SemanticsActions.SetProgress) { it(99f) }
        node("temperature-true").assertTextContains("99°C")
        node("temperature-true").performSemanticsAction(SemanticsActions.SetProgress) { it(100f) }
        restore.emulateSavedInstanceStateRestore()
        node("temperature-true").assert(hasStateDescription("ננעל"))
        node("replay-rounds").assertDoesNotExist()
        node("temperature-false").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        node("temperature-false").assert(hasStateDescription("ננעל"))
        node("replay-rounds").assertExists()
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

    @Test fun periodicTableTilesHaveIndividualNamesAndPhysicalDestinations() {
        val block = library.blocks.single { it.group == 8 }
        val copper = block.elements[3]
        assertEquals("Cu", copper.symbol)
        assertEquals(29, copper.number)
        val round = ElementRound(block, Difficulty.BIG, Random(8))
        render(Game.ELEMENTS, round)
        for (id in round.tray) {
            node("elements-piece-$id").assertContentDescriptionEquals(round.pieceReading(id).text).performClick()
            node("elements-place-$id").assertContentDescriptionEquals(round.placeName(id)).performClick()
        }
        node("replay-rounds").assertExists()
    }
}
