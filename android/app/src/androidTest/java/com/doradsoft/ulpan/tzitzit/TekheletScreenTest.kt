package com.doradsoft.ulpan.tzitzit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Rule
import org.junit.Test

class TekheletScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun show(level: Difficulty) {
        ui.setContent {
            ChallengeRounds(Game.TZITZIT, {}, level) { difficulty, _ ->
                listOf(TekheletRound(teen = difficulty == Difficulty.TEEN))
            }
        }
    }

    @Test fun rambamStartsWithWhiteAndCountsEachPassOfTheBlueThreadOnce() {
        show(Difficulty.BIG)
        val way = ui.onNodeWithTag("way-RAMBAM")
        way.performScrollTo().performTouchInput { longClick() }
        ui.onNodeWithTag("cord").assertDoesNotExist()
        way.performClick()
        ui.onNodeWithTag("title").assertTextEquals("לפי הרמב״ם")
        ui.onNodeWithTag("model").assertExists()
        val cord = ui.onNodeWithTag("cord")
        cord.assertContentDescriptionEquals("0")
        ui.onNodeWithTag("blue").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        cord.assertContentDescriptionEquals("0")
        ui.onNodeWithTag("white").performClick()
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        cord.assertContentDescriptionEquals("1")

        // A single continuous back-and-forth drag from the blue side finishes the first group.
        cord.performScrollTo().performTouchInput {
            down(Offset(width * .16f, center.y))
            // Start dragging on the left before crossing the middle.
            for (x in listOf(.28f, .42f, .56f, .72f, .84f, .72f, .56f, .42f, .28f, .16f)) {
                moveTo(Offset(width * x, center.y), 40)
            }
            up()
        }
        cord.assertContentDescriptionEquals("3")
        repeat(5) { ui.onNodeWithTag("blue").performClick() }
        cord.assertContentDescriptionEquals("8")
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.onNodeWithTag("blue").performClick()
        cord.assertContentDescriptionEquals("9")
        ui.onNodeWithTag("white").assertDoesNotExist()
        ui.onNodeWithTag("blue").assertDoesNotExist()
        ui.onNodeWithTag("replay-rounds").performClick()
        way.assertExists()
        cord.assertDoesNotExist()
    }

    @Test fun teenFinishesTheGraCordWithWhiteAndOnlySeesTheModelOnRequest() {
        show(Difficulty.TEEN)
        ui.onNodeWithTag("way-GRA").performClick()
        ui.onNodeWithTag("title").assertTextEquals("לפי הגר״א")
        val cord = ui.onNodeWithTag("cord")
        cord.assertContentDescriptionEquals("24")
        val model = ui.onNodeWithTag("model")
        model.assertDoesNotExist()
        ui.onNodeWithTag("hint").performClick()
        model.assertExists()
        repeat(2) {
            repeat(3) { ui.onNodeWithTag("white").performClick() }
            repeat(3) { ui.onNodeWithTag("blue").performClick() }
        }
        model.assertDoesNotExist()
        ui.onNodeWithTag("blue").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        cord.assertContentDescriptionEquals("36")
        repeat(3) { ui.onNodeWithTag("white").performClick() }
        cord.assertContentDescriptionEquals("39")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
