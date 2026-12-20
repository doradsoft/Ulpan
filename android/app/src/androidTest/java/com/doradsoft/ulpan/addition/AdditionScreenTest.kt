package com.doradsoft.ulpan.addition

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.MainActivity
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.assertNoApplause
import com.doradsoft.ulpan.awaitApplause
import com.doradsoft.ulpan.awaitStageApplause
import com.doradsoft.ulpan.libraryCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AdditionScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val keys = listOf(Key.One, Key.Two, Key.Three, Key.Four)
    private fun addend(i: Int) = ui.onNodeWithTag("addend-$i")
    private fun choice(i: Int) = ui.onNodeWithTag("addition-choice-$i")
    private fun SemanticsNodeInteraction.number() =
        fetchSemanticsNode().config[SemanticsProperties.Text].first().text.toInt()

    @Test
    fun countItemsRevealTheNumbersRetryAfterRotationAndFinish() {
        ui.libraryCard(Subcategory.ARITHMETIC, Game.ADDITION).performClick()
        repeat(5) { round ->
            ui.onNodeWithTag("addition-ITEMS").assertIsSelected()
            ui.onNodeWithTag("addition-result").assertTextEquals("?")
            val counts = (0..1).map {
                val count = addend(it).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
                    .single().substringAfterLast(", ").toInt()
                addend(it).performTouchInput { click() }.assertTextContains(count.toString())
                count
            }
            val choices = keys.indices.map { choice(it).number() }
            val right = choices.indexOf(counts.sum())
            assertTrue(right >= 0)
            if (round == 0) {
                choice((right + 1) % choices.size).performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.activityRule.scenario.recreate()
                assertEquals(counts, (0..1).map { addend(it).number() })
                assertEquals(choices, keys.indices.map { choice(it).number() })
            }
            if (round == 1) ui.onNodeWithTag("sound-button").performClick().assertIsOff()
            choice(right).performClick().assertIsNotEnabled()
            ui.onNodeWithTag("addition-result").assertTextEquals(counts.sum().toString())
            when (round) {
                0 -> ui.awaitStageApplause()
                1 -> {
                    ui.assertNoApplause()
                    ui.onNodeWithTag("sound-button").performClick().assertIsOn()
                }
                4 -> ui.awaitApplause()
            }
            ui.onNodeWithTag(if (round == 4) "replay-rounds" else "next-round").performClick()
        }
        ui.onNodeWithTag("addition-result").assertTextEquals("?")
    }

    @Test
    fun numericModeSupportsKeyboardAnswersAndStaysSelectedAcrossLevels() {
        ui.libraryCard(Subcategory.ARITHMETIC, Game.ADDITION).performClick()
        ui.onNodeWithTag("addition-NUMBERS").performClick()
        for ((age, bounds) in listOf("BABY" to 2..5, "TEEN" to 200..999)) {
            ui.onNodeWithTag("difficulty-button").performClick()
            ui.onNodeWithTag("level-$age").performClick()
            ui.onNodeWithTag("addition-NUMBERS").assertIsSelected()
            val sum = addend(0).number() + addend(1).number()
            assertTrue(sum in bounds)
            val index = keys.indices.first { choice(it).number() == sum }
            ui.onRoot().performKeyInput { pressKey(keys[index]) }
            ui.onNodeWithTag("addition-result").assertTextEquals(sum.toString())
            ui.onNodeWithTag("next-round").performClick()
            ui.onNodeWithTag("addition-NUMBERS").assertIsSelected()
        }
        ui.onNodeWithTag("addition-ITEMS").performClick().assertIsSelected()
        ui.onNodeWithText("תרגיל 1 מתוך 5").assertExists()
    }
}
