package com.doradsoft.ulpan

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.addition.AdditionMode
import com.doradsoft.ulpan.addition.additionRounds
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.counting.NumbersGame
import com.doradsoft.ulpan.gates.JerusalemGatesGame
import com.doradsoft.ulpan.matching.MatchState
import com.doradsoft.ulpan.speech.rememberBoardReader
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

class ToddlerAnswersTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun namesRepeatTheMatchingGatePhotoOnlyForToddlers() {
        val state = MatchState(seed = 34)
        val game = mutableStateOf(JerusalemGatesGame(Difficulty.BABY))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                game.value.Board(state, Modifier.size(300.dp, 240.dp)) { _, _ -> }
            }
        }
        for (gate in game.value.first(state)) {
            val name = "name-${gate.name}"
            ui.onNodeWithTag(name).assertTextContains(gate.label).assertHasClickAction()
            ui.onNode(hasTestTag("gate-thumbnail-${gate.name}") and hasAnyAncestor(hasTestTag(name)),
                useUnmergedTree = true).assertIsDisplayed()
        }
        ui.runOnIdle { game.value = JerusalemGatesGame(Difficulty.LITTLE) }
        for (gate in game.value.first(state)) {
            ui.onNodeWithTag("name-${gate.name}").assertTextContains(gate.label)
            ui.onNodeWithTag("gate-thumbnail-${gate.name}", useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test
    fun numberMatchesKeepTheNumeralAndItsSpokenNameOnAllFourBoards() {
        val game = NumbersGame(Difficulty.BABY, Random(9))
        val state = mutableStateOf(MatchState(seed = 12))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                game.Board(state.value, Modifier.size(300.dp, 280.dp)) { _, _ -> }
            }
        }
        repeat(game.pages) { page ->
            ui.runOnIdle { state.value = state.value.copy(page = page) }
            for (item in game.first(state.value)) checkDots("number-${item.amount}", item.amount)
        }
    }

    @Test
    fun sumAndDistractorAreCountableInBothAdditionModes() {
        val deal = { level: Difficulty, mode: AdditionMode ->
            additionRounds(level, Random(3), HebrewDay(1, 2), mode).first()
        }
        val round = mutableStateOf(deal(Difficulty.BABY, AdditionMode.ITEMS))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BABY, {}, false, {})) {
                val reader = rememberBoardReader(round.value.readings.associateWith { it })
                round.value.Play(false, reader) {}
            }
        }
        for (mode in AdditionMode.entries) {
            ui.runOnIdle { round.value = deal(Difficulty.BABY, mode) }
            round.value.choices.forEachIndexed { index, n -> checkDots("addition-choice-$index", n) }
        }
        ui.runOnIdle { round.value = deal(Difficulty.LITTLE, AdditionMode.NUMBERS) }
        ui.onAllNodesWithTag("quantity-dot", useUnmergedTree = true).assertCountEquals(0)
    }

    private fun checkDots(tag: String, value: Int) {
        ui.onNodeWithTag(tag).assertTextContains(value.toString())
            .assertContentDescriptionEquals(numberReading(value).text).assertHasClickAction()
        val dots = ui.onAllNodes(hasTestTag("quantity-dot") and hasAnyAncestor(hasTestTag(tag)),
            useUnmergedTree = true)
        dots.assertCountEquals(value)
        repeat(value) { dots[it].assertIsDisplayed() }
    }
}
