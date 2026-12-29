package com.doradsoft.ulpan.sanctity

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.*
import org.junit.Rule
import org.junit.Test

class SacredScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun inspectThePlanThenReturnToTheSameStationAndDragItsName() {
        ui.setContent { ChallengeRounds(Game.SANCTITY, {}, Difficulty.LITTLE, ::sanctityRounds) }
        ui.onNodeWithTag("step-2").assertIsSelected().assertContentDescriptionEquals("תחנה 3")
        ui.onNodeWithTag("sanctity-tour-clue").assertTextContains("חמש מאות", substring = true)
        ui.onNodeWithTag("mount-toggle").performClick()
        ui.onNodeWithTag("mount-plan").assertIsDisplayed().performClick()
        ui.onNodeWithTag("mount-zoom").assertIsDisplayed().performTouchInput { doubleClick() }
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "250%"))
        ui.onNodeWithText("סגירה").performClick()
        ui.onNodeWithTag("mount-toggle").performClick()
        ui.onNodeWithTag("step-2").assertIsSelected()
        val scene = ui.onNodeWithTag("mount-scene").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val name = ui.onNodeWithText("הר הבית").fetchSemanticsNode().boundsInRoot
        ui.onRoot().performTouchInput { swipe(name.center, scene.center, 400) }
        ui.onNodeWithText("✓  הר הבית").assertIsDisplayed()
        ui.onNodeWithTag("step-8").performClick()
        ui.onNodeWithTag("step-2").performClick()
        ui.onNodeWithText("✓  הר הבית").assertExists()
        ui.onNodeWithText("זיהיתם 1 מתוך 10", substring = true).assertExists()
        ui.onNodeWithText("לתחנה הבאה").performClick()
        ui.onNodeWithTag("step-3").assertIsSelected()
    }

    @Test fun tourRetriesAndVisitsAllTenStationsBeforeTheMapAndRings() {
        ui.setContent { ChallengeRounds(Game.SANCTITY, {}, Difficulty.BIG, ::sanctityRounds) }
        fun SemanticsNodeInteraction.text() = fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        val keys = listOf(Key.One, Key.Two, Key.Three, Key.Four)
        for (stop in listOf(2, 3, 4, 5, 6, 7, 8, 9, 0, 1)) {
            ui.onNodeWithTag("step-$stop").assertIsSelected()
            val name = degrees[stop].text
            val choices = keys.indices.map { ui.onNodeWithTag("sanctity-tour-choice-$it").text() }
            if (stop == 2) {
                ui.onNodeWithText(choices.first { it != name }).performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithTag("step-2").assertIsSelected()
                ui.onNodeWithTag("hint").performClick()
            }
            ui.onRoot().performKeyInput { pressKey(keys[choices.indexOf(name)]) }
            ui.onNodeWithText("נסו שוב").assertDoesNotExist()
            ui.onNodeWithText("✓  $name").assertExists()
            if (stop != 1) ui.onRoot().performKeyInput { pressKey(Key.Enter) }
        }
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("mount-plan").assertIsDisplayed()
        ui.onNodeWithTag("mount-toggle").assertDoesNotExist()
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
        ui.onNodeWithTag("sacred-count").assertTextEquals("0 מתוך 10")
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
        ui.setContent {
            ChallengeRounds(Game.SANCTITY, {}, Difficulty.LITTLE) { level, random ->
                sanctityRounds(level, random).takeLast(1)
            }
        }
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
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
