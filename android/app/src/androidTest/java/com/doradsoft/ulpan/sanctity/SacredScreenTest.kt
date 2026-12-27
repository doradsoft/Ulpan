package com.doradsoft.ulpan.sanctity

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import org.junit.Rule
import org.junit.Test

class SacredScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun mapHintsAndTourDirectionsLeadToTheCorrectStations() {
        ui.setContent {
            ChallengeRounds(Game.SANCTITY, {}, Difficulty.BIG) { level, random ->
                sanctityRounds(level, random).drop(1)
            }
        }
        fun SemanticsNodeInteraction.text() = fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        val station = ui.onNodeWithTag("sanctity-map-progress")
        val rank = ui.onNodeWithText("דרגה ", substring = true)
        repeat(5) { step ->
            station.assertTextContains("תחנה ${step + 1} מתוך 5", substring = true)
            rank.assertDoesNotExist()
            ui.onNodeWithTag("hint").performClick()
            val number = rank.text().substringAfter("דרגה ").substringBefore(" מתוך").toInt()
            val name = degrees[number - 1].text
            if (step == 0) {
                (0..3).map { ui.onNodeWithTag("sanctity-map-choice-$it") }
                    .first { it.text() != name }.performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                station.assertTextContains("תחנה 1 מתוך 5", substring = true)
                rank.assertDoesNotExist()
            }
            ui.onNodeWithText(name).performClick()
            ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        }
        ui.onNodeWithTag("next-round").performClick()
        val position = ui.onNodeWithText("עומדים ב: ", substring = true)
        repeat(5) { step ->
            ui.onNodeWithTag("sanctity-tour-progress").assertTextEquals("צעד ${step + 1} מתוך 5")
            val inward = step % 2 == 0
            val direction = if (inward) " ← מהי הדרגה הבאה פנימה?" else " → מהי הדרגה שלפניה מבחוץ?"
            position.assertTextContains(direction, substring = true)
            val here = position.text().removePrefix("עומדים ב: ").removeSuffix(direction)
            val from = degrees.indices.single { degrees[it].text == here }
            val destination = degrees[if (inward) from + 1 else from - 1].text
            if (step == 1) {
                (0..3).map { ui.onNodeWithTag("sanctity-tour-choice-$it") }
                    .first { it.text() != destination }.performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                position.assertTextEquals("עומדים ב: $here$direction")
                ui.onNodeWithTag("hint").performClick()
            }
            ui.onNodeWithText(destination).performClick()
            ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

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
