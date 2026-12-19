package com.doradsoft.ulpan.perception

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PerceptionScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun piece(i: Int) = ui.onNodeWithTag("drop-piece-$i")
    private fun target(i: Int) = ui.onNodeWithTag("drop-target-$i")

    @Test
    fun compareScaledAndUnscaledPicturesRetryAndRevealShoulderHeights() {
        val animals = listOf(Animal.GOAT, Animal.CAMEL)
        ui.setContent {
            ChallengeRounds(Game.SIZE_COMPARE, {}, Difficulty.BIG) { _, _ ->
                listOf(SizeRound(animals, true, true), SizeRound(animals, false, false))
            }
        }
        fun width(index: Int) = ui.onNodeWithTag("size-image-$index", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width
        ui.onNodeWithText("איזו חיה גבוהה יותר?").assertExists()
        assertTrue(width(0) < width(1) / 2)
        ui.onNodeWithTag("size-GOAT").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("size-CAMEL").performClick()
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithText("איזו חיה נמוכה יותר?").assertExists()
        assertEquals(width(0), width(1), 2f)
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        for (animal in animals) ui.onNodeWithText("כ־${animal.shoulderCm} ס״מ").assertIsDisplayed()
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun loafFallsFromAboveItsPlateAndTappingWorksAfterRecreation() {
        val round = plateRounds(Difficulty.BABY, Random(34)).single { it.setting == TableSetting.BREAD }
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.PLATES, {}, Difficulty.BABY) { _, _ -> listOf(round) }
            }
        }
        val goal = round.targets.indexOf(round.pieces.first())
        piece(0).performClick().assertIsSelected()
        target(1 - goal).performClick()
        ui.mainClock.advanceTimeBy(900)
        ui.onNodeWithText("נסו שוב").assertExists()
        piece(0).assertIsEnabled()
        val from = piece(0).fetchSemanticsNode().boundsInRoot.center
        val to = target(goal).fetchSemanticsNode().boundsInRoot
        ui.onRoot().performTouchInput { swipe(from, Offset(to.center.x, to.top - 4f), 320) }
        ui.mainClock.advanceTimeBy(500)
        piece(0).assertIsNotEnabled()
        restore.emulateSavedInstanceStateRestore()
        piece(0).assertIsNotEnabled()
        target(goal).assert(hasStateDescription("הונחו 1"))
        piece(1).performClick()
        target(1 - goal).performClick()
        ui.mainClock.advanceTimeBy(500)
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun mouseDropAndTapsFillSharedCompartmentsWithSevenOrTwoAnimals() {
        val round = arkRounds(Difficulty.LITTLE, Random(11)).first()
        ui.setContent {
            ChallengeRounds(Game.ARK, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        for ((i, animal) in round.pieces.withIndex()) {
            val slot = round.targets.indices.single { round.accepts(i, it) }
            if (i == 0) {
                val start = piece(i).fetchSemanticsNode().boundsInRoot.center
                val end = target(slot).fetchSemanticsNode().boundsInRoot.center
                ui.onRoot().performMouseInput {
                    moveTo(start)
                    press()
                    moveTo(end)
                    release()
                }
            } else {
                piece(i).performClick()
                target(slot).performClick()
            }
            ui.mainClock.advanceTimeBy(1050)
            val count = if (animal.clean) 7 else 2
            for (n in 0 until count) ui.onNodeWithTag("ark-${animal.name}-$n", useUnmergedTree = true)
                .assertIsDisplayed()
            ui.onNodeWithTag("ark-${animal.name}-$count", useUnmergedTree = true).assertDoesNotExist()
        }
        for (slot in round.targets.indices) target(slot).assert(hasStateDescription("הונחו 2"))
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }
}
