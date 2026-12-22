package com.doradsoft.ulpan.sanctity

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import org.junit.Rule
import org.junit.Test

class SacredScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun bannersKeepTheirSidesUntilTheColumnStage() {
        ui.setContent { ChallengeRounds(Game.TRIBES, {}, Difficulty.LITTLE, ::tribeRounds) }
        val sides = listOf("מזרח", "דרום", "מערב", "צפון")
        val order = listOf("ראשון", "שני", "שלישי", "רביעי")
        for ((stage, places) in listOf(sides, sides, order).withIndex()) {
            for ((id, place) in places.withIndex()) {
                ui.onNodeWithTag("sacred-piece-$id").performClick()
                ui.onNodeWithTag("sacred-place-$id").assertContentDescriptionEquals(place).performClick()
                ui.onNodeWithTag("sacred-place-$id").assertDoesNotExist()
            }
            if (stage < 2) ui.onNodeWithTag("next-round").performClick()
        }
    }

    @Test fun rankMistakeHintAndProgress() {
        ui.setContent { ChallengeRounds(Game.SANCTITY, {}, Difficulty.LITTLE, ::sanctityRounds) }
        val card = ui.onNodeWithTag("sacred-piece-0")
        card.performScrollTo().performTouchInput { longClick() }
        card.assertIsNotSelected().performClick()
        ui.onNodeWithTag("sacred-place-0").performScrollTo().performTouchInput { longClick() }
        card.assertIsSelected()
        ui.onNodeWithTag("sacred-count").assertTextEquals("0 מתוך 10")
        ui.onNodeWithTag("sacred-place-1").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("hint").performClick()
        ui.onAllNodesWithText("עיירות מוקפות חומה").assertCountEquals(2)
        ui.onNodeWithTag("sacred-place-0").performClick()
        ui.onNodeWithTag("sacred-piece-0").assertDoesNotExist()
        for (i in 1..9) {
            ui.onNodeWithTag("sacred-piece-$i").performClick()
            ui.onNodeWithTag("sacred-place-$i").performClick()
        }
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("sanctity-map-progress").assertTextEquals("תחנה 1 מתוך 4 · מן החוץ (1) אל הקודש פנימה (10)")
    }
}
