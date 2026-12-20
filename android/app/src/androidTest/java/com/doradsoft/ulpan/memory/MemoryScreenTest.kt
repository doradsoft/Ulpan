package com.doradsoft.ulpan.memory

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.multiplayer.Player
import com.doradsoft.ulpan.pictures.PictureScene.EDEN
import com.doradsoft.ulpan.pictures.PictureScene.RAINBOW
import org.junit.Rule
import org.junit.Test

class MemoryScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun card(i: Int) = ui.onNodeWithTag("memory-card-$i")
    private fun player(i: Int) = ui.onNodeWithTag("memory-player-$i")

    @Test
    fun playerPickerChangesTheRosterAndDifficultyKeepsIt() {
        ui.setContent { Ulpan() }
        ui.libraryCard(Subcategory.MEMORY, Game.MEMORY).performClick()
        val picker = ui.onNodeWithTag("memory-players")
        picker.assertTextContains("שחקן יחיד")
        player(1).assertDoesNotExist()
        for (count in 2..4) {
            card(0).performClick()
            picker.performClick()
            ui.onNodeWithTag("memory-players-$count").performClick()
            card(0).assert(hasStateDescription("הפוך"))
            player(1).assertIsSelected()
            player(count).assertIsDisplayed().assertIsNotSelected()
            player(count + 1).assertDoesNotExist()
        }
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-TEEN").performClick()
        player(4).assertIsDisplayed()
        card(19).assertIsDisplayed()
        picker.performClick()
        ui.onNodeWithTag("memory-players-1").performClick()
        player(1).assertDoesNotExist()
        ui.onNodeWithTag("memory-progress").assertTextContains("מהלכים  0")
    }

    @Test
    fun passAfterMissKeepTurnForPairsAndResetScoresOnlyOnReplay() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            val scores = rememberSaveable { mutableStateOf(listOf(Player(1), Player(2))) }
            ChallengeRounds(Game.MEMORY, {}, Difficulty.BABY) { _, _ ->
                List(3) { i ->
                    MemoryRound(MemoryGame(listOf(EDEN, RAINBOW, EDEN, RAINBOW), i.toLong()),
                        LocalPlayers(scores) {}, i, i == 2)
                }
            }
        }
        player(1).assertIsSelected()
        card(0).performClick()
        restore.emulateSavedInstanceStateRestore()
        card(1).performClick()
        player(2).assertIsSelected().assertTextContains("0")
        card(2).assertIsNotEnabled()
        restore.emulateSavedInstanceStateRestore()
        ui.mainClock.advanceTimeBy(1700)
        repeat(3) { i ->
            val current = if (i == 2) 1 else 2
            player(current).assertIsSelected()
            card(0).performClick()
            card(2).performClick()
            if (i == 0) restore.emulateSavedInstanceStateRestore()
            player(current).assertIsSelected().assertTextContains(if (i == 1) "3" else "1")
            card(1).performClick()
            card(3).performClick()
            if (i < 2) ui.onNodeWithTag("next-round").performClick()
        }
        restore.emulateSavedInstanceStateRestore()
        player(1).assertTextContains("2").assertIsNotSelected()
        player(2).assertTextContains("4").assertIsSelected()
        ui.onNodeWithTag("memory-progress").assertTextContains("שחקן 2 ניצח!")
        ui.onNodeWithTag("replay-rounds").performClick()
        player(1).assertTextContains("0").assertIsSelected()
        player(2).assertTextContains("0").assertIsNotSelected()
    }

    @Test
    fun concealMismatchesKeepMatchesAndFinishAllBoards() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.MEMORY, {}, Difficulty.BABY) { _, _ ->
                List(3) { MemoryRound(MemoryGame(listOf(EDEN, RAINBOW, EDEN, RAINBOW))) }
            }
        }
        ui.onNodeWithContentDescription("מפל").assertDoesNotExist()
        card(0).assertContentDescriptionEquals("קלף 1").performTouchInput { click() }
        card(0).assertIsNotEnabled().assertContentDescriptionEquals("מפל")
        card(1).performClick()
        card(1).assertContentDescriptionEquals("קשת")
        card(2).assertIsNotEnabled()
        restore.emulateSavedInstanceStateRestore()
        ui.mainClock.advanceTimeBy(1700)
        card(0).assert(hasStateDescription("הפוך"))
        card(1).assert(hasStateDescription("הפוך"))
        ui.onNodeWithContentDescription("מפל").assertDoesNotExist()
        ui.onNodeWithContentDescription("קשת").assertDoesNotExist()
        ui.onNodeWithTag("memory-progress").assertTextContains("מהלכים  1")
        repeat(3) { board ->
            card(0).performMouseInput { click() }
            card(2).performClick()
            if (board == 0) {
                restore.emulateSavedInstanceStateRestore()
                card(0).assert(hasStateDescription("נמצא זוג")).performClick()
                ui.onNodeWithTag("memory-enlarged").assertIsDisplayed()
                ui.onNodeWithTag("illustration-caption").assertTextContains(EDEN.story)
                ui.onNodeWithText("סגירה").performClick()
                ui.onNodeWithTag("memory-progress").assertTextContains("זוגות  1 מתוך 2")
            }
            card(1).performClick()
            card(3).performClick()
            if (board == 2) ui.awaitApplause() else ui.awaitStageApplause()
            ui.onNodeWithTag(if (board == 2) "replay-rounds" else "next-round").performClick()
            card(0).assert(hasStateDescription("הפוך"))
            ui.onNodeWithTag("memory-progress").assertTextContains("מהלכים  0")
        }
    }

    @Test
    fun memoryIsInLogicAndResizesForEachAge() {
        ui.setContent { Ulpan() }
        ui.libraryCard(Subcategory.MEMORY, Game.MEMORY).assertIsDisplayed().performClick()
        ui.onNodeWithText(Game.MEMORY.title).assertIsDisplayed()
        card(11).assertIsDisplayed()
        for ((age, count) in listOf(Difficulty.BABY to 4, Difficulty.LITTLE to 8, Difficulty.TEEN to 20)) {
            ui.onNodeWithTag("difficulty-button").performClick()
            ui.onNodeWithTag("level-${age.name}").performClick()
            card(0).assertIsDisplayed()
            card(count - 1).assertIsDisplayed()
            card(count).assertDoesNotExist()
        }
    }
}
