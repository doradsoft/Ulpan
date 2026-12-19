package com.doradsoft.ulpan.memory

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.pictures.PictureScene.EDEN
import com.doradsoft.ulpan.pictures.PictureScene.RAINBOW
import org.junit.Rule
import org.junit.Test

class MemoryScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun card(i: Int) = ui.onNodeWithTag("memory-card-$i")

    @Test
    fun concealMismatchesKeepMatchesAndFinishAllBoards() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.MEMORY, {}, Difficulty.BABY) { _, _ ->
                List(3) { MemoryRound(MemoryGame(listOf(EDEN, RAINBOW, EDEN, RAINBOW))) }
            }
        }
        ui.onNodeWithContentDescription(EDEN.story).assertDoesNotExist()
        card(0).assertContentDescriptionEquals("קלף 1").performTouchInput { click() }
        card(0).assertIsNotEnabled().assertContentDescriptionEquals(EDEN.story)
        card(1).performClick()
        card(2).assertIsNotEnabled()
        restore.emulateSavedInstanceStateRestore()
        ui.mainClock.advanceTimeBy(1700)
        card(0).assert(hasStateDescription("הפוך"))
        card(1).assert(hasStateDescription("הפוך"))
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
        ui.libraryCard(Subcategory.MEMORY, Game.MEMORY).assertIsDisplayed()
        ui.onRoot().performKeyInput { pressKey(Key.M) }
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
