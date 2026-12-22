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

    private fun progress(found: Int, total: Int) =
        ui.onNodeWithTag("shelf-progress").assertTextContains("נמצאו $found מתוך $total")

    private fun key(index: Int) = ui.onRoot().performKeyInput {
        pressKey(listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven,
            Key.Eight, Key.Nine, Key.A, Key.B, Key.C)[index])
    }

    // Keep these particular matches in the initial viewport on narrow phones and PCs alike.
    private fun ShelfGame.arrange(vararg slots: Int): ShelfGame {
        val hits = choices.filterIndexed { i, _ -> accepts(i) }.iterator()
        val misses = choices.filterIndexed { i, _ -> !accepts(i) }.iterator()
        val places = slots.take(targets.size).toSet()
        return copy(choices = choices.indices.map { if (it in places) hits.next() else misses.next() }, targets = places)
    }

    @Test
    fun savePartialMatchesAndCompleteThreePhasesByTouchAndKeyboard() {
        val games = shelfGames(Difficulty.BIG, Random(180), ShelfMode.NUMBER).map {
            val firstOnLowerShelf = it.choices.size / 2
            it.arrange(0, firstOnLowerShelf, 1, firstOnLowerShelf + 1)
        }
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
        choice(1).performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        motion().assertContentDescriptionEquals("עצירת תנועה").performClick()
        choice(1).assert(hasStateDescription("נסו שוב"))
        progress(0, 2)
        for ((i, game) in games.withIndex()) {
            prompt().assertTextContains(game.prompt.text).assertIsNotEnabled()
            ui.onNodeWithText("שלב ${game.phase + 1} מתוך $SHELF_PHASES").assertExists()
            game.targets.forEachIndexed { n, index ->
                if (i == 0 && n == 0) {
                    choice(index).performTouchInput { click() }
                    ui.onNodeWithText("נסו שוב").assertDoesNotExist()
                    progress(1, 2)
                    key(index)
                    restore.emulateSavedInstanceStateRestore()
                    motion().assertContentDescriptionEquals("המשך תנועה")
                    choice(index).assert(hasStateDescription("נכון")).assertIsNotEnabled()
                    progress(1, 2)
                    ui.onNodeWithTag("next-round").assertDoesNotExist()
                } else key(index)
            }
            progress(game.targets.size, game.targets.size)
            if (i < games.lastIndex) {
                ui.onNodeWithTag("next-round").assertTextContains(
                    if (game.step == SHELF_STEPS - 1) "לשלב הבא" else "לסבב הבא"
                ).performClick()
            }
        }
        ui.onNodeWithTag("replay-rounds").performClick()
        choice(0).assertIsEnabled()
        progress(0, 2)
        motion().performClick().assertContentDescriptionEquals("עצירת תנועה")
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
        choice(8).assertDoesNotExist()
        symbol.assertIsDisplayed()
        ui.onNodeWithTag("question-replay").assertTextContains(
            shelfGames(Difficulty.BABY, Random(4), ShelfMode.COLOR).first().question.text).performClick()
        prompt().assertIsEnabled().performClick()
        ui.onNodeWithTag("sound-button").performClick()
        prompt().assertIsNotEnabled()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-LITTLE").performClick()
        symbol.assertDoesNotExist()
        choice(4).assertIsDisplayed()
        choice(8).assertDoesNotExist()
        ui.runOnIdle { game.value = Game.SHELF_SHAPES }
        ui.onNodeWithTag("question-replay").assertTextContains(
            shelfGames(Difficulty.LITTLE, Random(4), ShelfMode.GEOMETRY).first().question.text)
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
    fun pausedShelvesWrapIndependentlyRejectHiddenKeysAndRememberFoundItems() {
        val game = shelfGames(Difficulty.TEEN, Random(93), ShelfMode.POWER).last()
            .arrange(0, 5, 6, 11).copy(flipLanes = false)
        val restore = StateRestorationTester(ui)
        ui.mainClock.autoAdvance = false
        restore.setContent {
            val paused = rememberSaveable { mutableStateOf(false) }
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, false, {}),
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.widthIn(max = 350.dp)) {
                    ChallengeRounds(Game.SHELF_POWER, {}, Difficulty.TEEN) { level, _ ->
                        listOf(ShelfRound(game, level, paused))
                    }
                }
            }
        }
        // Pause mid-slot on both timelines. A clipped pack could look like a different quantity.
        ui.mainClock.advanceTimeBy(940)
        choice(1).assertIsDisplayed().assertIsNotEnabled()
        choice(6).assertIsDisplayed().assertIsNotEnabled()
        key(6)
        progress(0, 4)
        motion().performClick()
        ui.mainClock.advanceTimeBy(80)
        ui.mainClock.autoAdvance = true
        ui.onNodeWithTag("question-replay").assertTextContains(game.question.text)
        fun aligned(lane: Int, first: Int, second: Int) {
            val shelf = ui.onNodeWithTag("shelf-lane-$lane").fetchSemanticsNode().boundsInRoot
            val a = choice(first).fetchSemanticsNode().boundsInRoot.center.x
            val b = choice(second).fetchSemanticsNode().boundsInRoot.center.x
            assertEquals(shelf.center.x, (a + b) / 2f, 1.5f)
        }
        aligned(0, 0, 1)
        aligned(1, 6, 7)
        fun step(lane: Int) {
            ui.onNodeWithTag("shelf-next-$lane").performClick()
            ui.mainClock.advanceTimeBy(400)
        }
        val boxes = listOf(0, 1, 6, 7).map { i ->
            val badge = ui.onNodeWithTag("shelf-key-$i", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val picture = ui.onNodeWithTag("shelf-picture-$i", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(badge.bottom <= picture.top)
            choice(i).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertEquals(2, boxes.map { it.top }.distinct().size)
        assertTrue(boxes.all { box -> boxes.count { it.overlaps(box) } == 1 })
        key(11)
        progress(0, 4)
        choice(0).performTouchInput { click() }
        key(6)
        step(0)
        aligned(0, 5, 0)
        aligned(1, 6, 7)
        choice(5).assertIsDisplayed().performClick()
        choice(6).assertIsDisplayed()
        progress(3, 4)
        repeat(5) { step(0) }
        choice(0).assertIsDisplayed().assert(hasStateDescription("נכון"))
        repeat(4) { step(1) }
        restore.emulateSavedInstanceStateRestore()
        aligned(1, 10, 11)
        choice(11).assertIsDisplayed().assertIsEnabled()
        key(11)
        progress(4, 4)
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }
}
