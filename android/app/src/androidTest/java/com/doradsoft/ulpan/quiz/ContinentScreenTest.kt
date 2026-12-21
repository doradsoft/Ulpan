package com.doradsoft.ulpan.quiz

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.GameOptions
import com.doradsoft.ulpan.LocalGameOptions
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

class ContinentScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun hintRetryDragRestoreAndFinishTheLastThreeWithoutMovingTheirNeighbours() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val world = Continents(assets.open("continents.tsv").bufferedReader().use { it.readLines() })
        val board = world.deal(Difficulty.LITTLE, Random(17)).first()
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, false, {})) {
                ChallengeRounds(Game.CONTINENTS, {}, Difficulty.LITTLE) { _, _ -> listOf(ContinentRound(board)) }
            }
        }
        fun card(slot: Int) = ui.onNodeWithTag("country-$slot")
        fun target(i: Int) = ui.onNodeWithTag("continent-$i")
        fun region(piece: Int) = board.targets.indexOf(board.pieces[piece].region)
        fun verify(tray: CountryTray) {
            ui.onNodeWithTag("continent-count").assertTextEquals("${tray.progress.matched.size} מתוך 6")
            for ((i, piece) in tray.slots.withIndex()) {
                if (piece == null) card(i).assertDoesNotExist()
                else card(i).assertContentDescriptionEquals(board.pieces[piece].name.text)
            }
            for ((i, continent) in board.targets.withIndex()) target(i).assertContentDescriptionEquals(continent.text)
        }

        ui.onNodeWithText("גררו כל מדינה ליבשת שלה").assertExists()
        // Sound is off. Holding must still suppress selection and scoring.
        card(0).performScrollTo().performTouchInput { longClick() }
        card(0).assertIsNotSelected()
        ui.onNodeWithTag("hint").performClick()
        card(0).assertIsSelected()
        target(region(0)).assert(hasStateDescription("היבשת המתאימה"))
        ui.mainClock.advanceTimeBy(4500)
        target(region(0)).assert(hasStateDescription("הונחו 0"))
        target(region(0)).performScrollTo().performTouchInput { longClick() }
        card(0).assertIsSelected()
        verify(board.initial)
        target((region(0) + 1) % board.targets.size).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        card(0).assertIsSelected()
        var tray = board.initial
        verify(tray)
        val from = card(1).fetchSemanticsNode().boundsInRoot.center
        val to = target(region(1)).fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(from, to, 300) }
        tray = board.place(tray, 1, region(1))
        verify(tray)
        restore.emulateSavedInstanceStateRestore()
        verify(tray)
        ui.onRoot().performKeyInput { pressKey(Key.One) }
        card(0).assertIsSelected()
        ui.onRoot().performKeyInput { pressKey(listOf(Key.A, Key.B, Key.C)[region(0)]) }
        tray = board.place(tray, 0, region(0))
        verify(tray)
        for (slot in listOf(2, 1, 0, 2)) {
            val piece = checkNotNull(tray.slots[slot])
            card(slot).performClick()
            target(region(piece)).performClick()
            tray = board.place(tray, piece, region(piece))
            verify(tray)
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
