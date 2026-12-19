package com.doradsoft.ulpan.sanctity

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import org.junit.Rule
import org.junit.Test

class SacredScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun rankMistakeHintAndProgress() {
        ui.setContent { ChallengeRounds(Game.SANCTITY, {}, Difficulty.LITTLE, ::sanctityRounds) }
        ui.onNodeWithTag("sacred-piece-0").performClick()
        ui.onNodeWithTag("sacred-place-1").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("hint").performClick()
        ui.onAllNodesWithText("עיירות מוקפות חומה").assertCountEquals(2)
        ui.onNodeWithTag("sacred-place-0").performClick()
        ui.onNodeWithTag("sacred-piece-0").assertDoesNotExist()
        for (i in 1..2) {
            ui.onNodeWithTag("sacred-piece-$i").performClick()
            ui.onNodeWithTag("sacred-place-$i").performClick()
        }
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("sacred-count").assertTextEquals("0 מתוך 3")
    }
}
