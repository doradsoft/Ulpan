package com.doradsoft.ulpan.sanctity

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Rule
import org.junit.Test

class AppointmentScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun jointAppointmentsStayTogetherAcrossStudyAndRetry() {
        ui.setContent { AppointmentScreen(Game.CHIEF_RABBIS, {}, Difficulty.BIG) }
        ui.onNodeWithTag("question-replay").assertTextEquals("איזה זוג כיהן קודם?")
        ui.onNodeWithTag("study").performClick()
        ui.onNodeWithTag("study-unit").assertIsDisplayed()
        ui.onNodeWithTag("study-close").performClick()
        ui.onNodeWithTag("sacred-piece-0").performClick()
        ui.onNodeWithTag("sacred-place-1").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("sacred-place-0").performClick()
        ui.onNodeWithTag("sacred-piece-0").assertDoesNotExist()
        ui.onNodeWithTag("sacred-count").assertTextEquals("1 מתוך 3")
    }

    @Test fun earlierAppointmentsHaveIndependentCardsAndThreeStages() {
        ui.setContent { AppointmentScreen(Game.FIRST_ZION, {}, Difficulty.LITTLE) }
        ui.onNodeWithTag("question-replay").assertTextEquals("מי התמנה ראשון?")
        repeat(3) { stage ->
            for (i in 0..2) {
                ui.onNodeWithTag("sacred-piece-$i").performClick()
                ui.onNodeWithTag("sacred-place-$i").performClick()
            }
            if (stage < 2) ui.onNodeWithTag("next-round").performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
