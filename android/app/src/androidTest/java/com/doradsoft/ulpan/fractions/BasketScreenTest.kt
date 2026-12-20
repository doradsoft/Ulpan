package com.doradsoft.ulpan.fractions

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.MainActivity
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.awaitApplause
import com.doradsoft.ulpan.libraryCard
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BasketScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tagged(prefix: String) = ui.onAllNodes(SemanticsMatcher(prefix) {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }).fetchSemanticsNodes()

    private fun fruit(index: Int) = ui.onNodeWithTag("basket-fruit-$index")
    private fun count(selected: Int, total: Int) =
        ui.onNodeWithTag("basket-count").assertTextEquals("בחרתם $selected מתוך $total")

    @Test
    fun toggleRetryRestoreAndCompleteFiveDeliveries() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.BASKET).performClick()
        repeat(5) { round ->
            val total = tagged("basket-fruit-").size
            val target = tagged("basket-target-").single().config[SemanticsProperties.TestTag]
            val (numerator, denominator) = target.removePrefix("basket-target-").split('-').map(String::toInt)
            val needed = total / denominator * numerator
            val check = ui.onNodeWithTag("basket-check")
            count(0, total)
            check.assertIsNotEnabled()
            if (round == 0) {
                fruit(0).performTouchInput { click() }.assertIsOn().performClick().assertIsOff()
                check.assertIsNotEnabled()
                // Select one extra and correct that selection after recreation.
                fruit(0).performClick()
            }
            for (index in total - needed until total) fruit(index).performClick().assertIsOn()
            if (round == 0) {
                check.performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.activityRule.scenario.recreate()
                ui.onNodeWithTag(target).assertExists()
                count(needed + 1, total)
                fruit(total - 1).assertIsOn()
                fruit(0).assertIsOn().performClick()
            }
            count(needed, total)
            check.performClick()
            fruit(total - 1).assertIsNotEnabled()
            if (round == 4) ui.awaitApplause()
            ui.onNodeWithTag(if (round == 4) "replay-rounds" else "next-round").performClick()
        }
        count(0, tagged("basket-fruit-").size)
        ui.onNodeWithTag("basket-check").assertIsNotEnabled()
    }

    @Test
    fun changingAgeResetsTheSelectionAndResizesTheBasket() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.BASKET).performClick()
        for ((level, range) in listOf("LITTLE" to 3..8, "TEEN" to 10..16)) {
            fruit(0).performClick().assertIsOn()
            ui.onNodeWithTag("difficulty-button").performClick()
            ui.onNodeWithTag("level-$level").performClick()
            val total = tagged("basket-fruit-").size
            assertTrue(total in range)
            count(0, total)
            fruit(0).assertIsOff()
        }
    }
}
