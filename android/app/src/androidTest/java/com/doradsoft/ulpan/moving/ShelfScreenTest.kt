package com.doradsoft.ulpan.moving

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

class ShelfScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun choice(index: Int) = ui.onNodeWithTag("shelf-choice-$index")
    private fun motion() = ui.onNodeWithTag("shelf-motion")
    private fun prompt() = ui.onNodeWithTag("shelf-prompt")

    @Test
    fun pauseRetryRestoreAndCompleteAllFiveMixedRoundsByTouchAndKeyboard() {
        val games = shelfGames(Difficulty.BIG, Random(180))
        val restore = StateRestorationTester(ui)
        restore.setContent {
            val options = GameOptions(Difficulty.BIG, {}, false, {})
            val paused = rememberSaveable { mutableStateOf(false) }
            CompositionLocalProvider(LocalGameOptions provides options,
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.SHELVES, {}, Difficulty.BIG) { level, _ ->
                    games.map { ShelfRound(it, level, null, paused) {} }
                }
            }
        }
        motion().assertContentDescriptionEquals("עצירת תנועה").performClick()
        val wrong = (games.first().target + 1) % 4
        choice(wrong).performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        choice(wrong).assert(hasStateDescription("נסו שוב"))
        ui.onNodeWithTag("next-round").assertDoesNotExist()
        for ((i, game) in games.withIndex()) {
            prompt().assertTextContains(game.prompt.text).assertIsNotEnabled()
            val target = game.target
            choice(target).assertIsDisplayed().assertContentDescriptionEquals(game.answer.reading.text)
            if (i == 0) choice(target).performTouchInput { click() }
            else ui.onRoot().performKeyInput { pressKey(listOf(Key.One, Key.Two, Key.Three, Key.Four)[target]) }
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
    fun changePracticeTopicAndDifficultyAndReplayTheSpokenRequest() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            val level = rememberSaveable { mutableStateOf(Difficulty.BABY) }
            val sound = rememberSaveable { mutableStateOf(true) }
            val options = GameOptions(level.value, { level.value = it }, sound.value, { sound.value = it })
            CompositionLocalProvider(LocalGameOptions provides options,
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                ShelfScreen({}, level.value)
            }
        }
        fun choose(mode: ShelfMode, unavailable: ShelfMode) {
            val compact = ui.onAllNodesWithTag("shelf-modes").fetchSemanticsNodes().isNotEmpty()
            if (compact) ui.onNodeWithTag("shelf-modes").performClick()
            ui.onNodeWithTag("shelf-mode-${unavailable.name}").assertDoesNotExist()
            ui.onNodeWithTag("shelf-mode-${mode.name}").performClick()
        }
        choice(1).assertIsDisplayed()
        choice(2).assertDoesNotExist()
        choose(ShelfMode.COLOR, ShelfMode.ADD)
        ui.onNodeWithTag("question-replay").assertTextContains("מצאו פרי בצבע הזה").performClick()
        prompt().assertIsEnabled().performClick()
        ui.onNodeWithTag("sound-button").performClick()
        prompt().assertIsNotEnabled()
        choose(ShelfMode.GEOMETRY, ShelfMode.MULTIPLY)
        ui.onNodeWithTag("question-replay").assertTextContains("מצאו עוגייה בצורה הזאת")
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-TEEN").performClick()
        choose(ShelfMode.POWER, ShelfMode.COLOR)
        choice(3).assertIsDisplayed()
        val before = prompt().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .single().text
        restore.emulateSavedInstanceStateRestore()
        prompt().assertTextContains(before)
        ui.onNodeWithTag("question-replay").assertTextContains("פתרו ובחרו את הכמות המתאימה")
    }
}
