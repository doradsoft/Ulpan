package com.doradsoft.ulpan.moving

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShelfScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun choice(index: Int) = ui.onNodeWithTag("shelf-choice-$index")
    private fun motion() = ui.onNodeWithTag("shelf-motion")
    private fun prompt() = ui.onNodeWithTag("shelf-prompt")

    @Test
    fun pauseDuringRetryRestoreAndCompleteAllFiveRoundsByTouchAndKeyboard() {
        val games = shelfGames(Difficulty.BIG, Random(180), ShelfMode.NUMBER)
        val restore = StateRestorationTester(ui)
        restore.setContent {
            val options = GameOptions(Difficulty.BIG, {}, false, {})
            val paused = rememberSaveable { mutableStateOf(false) }
            CompositionLocalProvider(LocalGameOptions provides options,
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.SHELF_NUMBERS, {}, Difficulty.BIG) { level, _ ->
                    games.map { ShelfRound(it, level, paused) }
                }
            }
        }
        val wrong = (games.first().target + 1) % 6
        choice(wrong).performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        motion().assertContentDescriptionEquals("עצירת תנועה").performClick()
        choice(wrong).assert(hasStateDescription("נסו שוב"))
        ui.onNodeWithTag("next-round").assertDoesNotExist()
        for ((i, game) in games.withIndex()) {
            prompt().assertTextContains(game.prompt.text).assertIsNotEnabled()
            val target = game.target
            choice(target).assertIsDisplayed().assertContentDescriptionEquals(game.answer.reading.text)
            if (i == 0) choice(target).performTouchInput { click() }
            else ui.onRoot().performKeyInput {
                pressKey(listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six)[target])
            }
            if (i == 0) {
                restore.emulateSavedInstanceStateRestore()
                motion().assertContentDescriptionEquals("המשך תנועה").performClick()
            }
            choice(target).assert(hasStateDescription("נכון")).assertIsNotEnabled()
            if (i < games.lastIndex) ui.onNodeWithTag("next-round").performClick()
        }
        ui.onNodeWithTag("replay-rounds").performClick()
        choice(0).assertIsEnabled()
        motion().assertContentDescriptionEquals("עצירת תנועה")
    }

    @Test
    fun colorAndShapeGamesShowAnIllustratedClueOnlyToTheYoungestPlayers() {
        val restore = StateRestorationTester(ui)
        val game = mutableStateOf(Game.SHELF_COLORS)
        restore.setContent {
            val level = rememberSaveable { mutableStateOf(Difficulty.BABY) }
            val sound = rememberSaveable { mutableStateOf(true) }
            val options = GameOptions(level.value, { level.value = it }, sound.value, { sound.value = it })
            CompositionLocalProvider(LocalGameOptions provides options,
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                ShelfScreen(game.value, {}, level.value)
            }
        }
        val symbol = ui.onNodeWithTag("shelf-symbol", useUnmergedTree = true)
        choice(1).assertIsDisplayed()
        choice(2).assertDoesNotExist()
        symbol.assertIsDisplayed()
        ui.onNodeWithTag("question-replay").assertTextContains("מצאו פרי בצבע הזה").performClick()
        prompt().assertIsEnabled().performClick()
        ui.onNodeWithTag("sound-button").performClick()
        prompt().assertIsNotEnabled()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-LITTLE").performClick()
        symbol.assertDoesNotExist()
        choice(3).assertIsDisplayed()
        choice(4).assertDoesNotExist()
        ui.runOnIdle { game.value = Game.SHELF_SHAPES }
        ui.onNodeWithTag("question-replay").assertTextContains("מצאו עוגייה בצורה הזאת")
        symbol.assertDoesNotExist()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BABY").performClick()
        symbol.assertIsDisplayed()
        val before = prompt().fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        restore.emulateSavedInstanceStateRestore()
        prompt().assertTextContains(before)
        ui.onNodeWithTag("shelf-modes").assertDoesNotExist()
    }

    @Test
    fun narrowPowerBoardFitsSixNumberedChoicesOnThreeShelves() {
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, false, {}),
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.widthIn(max = 350.dp)) { ShelfScreen(Game.SHELF_POWER, {}, Difficulty.TEEN) }
            }
        }
        ui.onNodeWithTag("question-replay").assertTextContains("מהו המספר החסר?")
        motion().performClick()
        val boxes = (0..5).map { i ->
            val badge = ui.onNodeWithTag("shelf-key-$i", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val picture = ui.onNodeWithTag("shelf-picture-$i", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(badge.bottom <= picture.top)
            choice(i).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertEquals(3, boxes.map { it.top }.distinct().size)
        assertTrue(boxes.all { box -> boxes.count { it.overlaps(box) } == 1 })
        choice(6).assertDoesNotExist()
    }
}
