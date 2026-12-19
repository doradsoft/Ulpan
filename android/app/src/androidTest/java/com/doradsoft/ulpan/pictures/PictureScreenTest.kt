package com.doradsoft.ulpan.pictures

import android.icu.util.HebrewCalendar
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test

class PictureScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun tapEitherSideOfADifferenceAndKeepProgressAfterRotation() = play(Game.DIFFERENCE)
    @Test fun hearCluesAndFindHiddenItems() = play(Game.HIDDEN)

    private fun play(game: Game) {
        val rounds = pictureRounds(game, Difficulty.BIG, Random(17), HebrewDay(HebrewCalendar.SIVAN, 6))
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(game, {}, Difficulty.BIG) { _, _ -> rounds }
        }
        for ((i, round) in rounds.withIndex()) {
            val picture = ui.onNodeWithTag("picture-0").assertIsDisplayed()
            if (round.comparing) ui.onNodeWithTag("picture-1").assertIsDisplayed()
            else {
                ui.onNodeWithTag("picture-1").assertDoesNotExist()
                ui.onNodeWithTag("clue-0").performClick()
            }
            val blank = (1..9).map { it / 10f }.first { round.hit(it, .08f, .08f) == null }
            picture.performTouchInput { click(Offset(width * blank, height * .08f)) }
            ui.onNodeWithText("נסו שוב").assertExists()
            ui.onNodeWithTag("picture-hint").performClick()
            for ((j, target) in round.targets.withIndex()) {
                // Select differences on the original and on the altered image.
                val side = if (round.comparing) (j / 2) % 2 else 0
                fun tap() = ui.onNodeWithTag("picture-$side").performTouchInput {
                    click(Offset(width * target.x.toFloat() / round.scene.width,
                        height * target.y.toFloat() / round.scene.height))
                }
                tap()
                if (j == 0) {
                    tap()
                    if (i == 0) restore.emulateSavedInstanceStateRestore()
                    if (round.comparing) ui.onNodeWithText("מצאתם 1 מתוך 4").assertExists()
                    else ui.onNodeWithTag("clue-0").assert(hasStateDescription("נמצא"))
                }
            }
            if (i == rounds.lastIndex) {
                ui.awaitApplause()
                ui.onNodeWithTag("replay-rounds").performClick()
            } else ui.onNodeWithTag("next-round").performClick()
        }
        ui.onNodeWithText("תמונה 1 מתוך 3").assertExists()
    }

    @Test
    fun keyboardShortcutsOpenEachPictureGame() {
        ui.setContent { Ulpan() }
        for ((key, game) in listOf(Key.D to Game.DIFFERENCE, Key.H to Game.HIDDEN)) {
            ui.onRoot().performKeyInput { pressKey(key) }
            ui.onNodeWithText(game.title).assertExists()
            ui.onNodeWithTag("picture-0").assertIsDisplayed()
            ui.onNodeWithContentDescription("לאולפן").performClick()
        }
    }
}
