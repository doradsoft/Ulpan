package com.doradsoft.ulpan.matching

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.colors.colorBoards
import com.doradsoft.ulpan.counting.countingBoards
import org.junit.Rule
import org.junit.Test

class VisualMatchingTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun connectPaintToBothNamesAndObjectsAndReplay() {
        ui.onRoot().performKeyInput { pressKey(Key.L) }
        val pages = colorBoards(Difficulty.BIG)
        pages.forEachIndexed { index, page ->
            for (card in page) {
                val clue = ui.onNodeWithTag("color-clue-${card.paint.name}")
                val paint = ui.onNodeWithTag("splash-${card.paint.name}")
                if (card.picture) clue.assertContentDescriptionEquals(card.clue.text)
                else clue.assertTextContains(card.clue.text)
                paint.performClick()
                clue.performClick()
                paint.assertTextContains("✓")
            }
            ui.onNodeWithText(if (index == pages.lastIndex) "משחק נוסף" else "ללוח הבא").performClick()
        }
        ui.onNodeWithText("לוח 1 מתוך 4").assertExists()
    }

    @Test
    fun countTheTwoEightsOnSeparateBoardsAndRestoreProgress() {
        ui.onRoot().performKeyInput { pressKey(Key.N) }
        countingBoards(Difficulty.BIG).forEachIndexed { index, page ->
            for ((i, item) in page.withIndex()) {
                val clue = ui.onNodeWithTag("count-${item.name}").assertTextContains(item.clue.text)
                val number = ui.onNodeWithTag("number-${item.amount}").assertTextContains(item.amount.toString())
                if (i == 0) {
                    val start = clue.fetchSemanticsNode().boundsInRoot.center
                    val end = number.fetchSemanticsNode().boundsInRoot.center
                    ui.onRoot().performTouchInput { swipe(start, end, 300) }
                    if (index == 0) ui.activityRule.scenario.recreate()
                } else {
                    clue.performClick()
                    number.performClick()
                }
                number.assertTextContains("✓")
            }
            if (index == 0) ui.onNodeWithText("ללוח הבא").performClick()
        }
        ui.onNodeWithText("משחק נוסף").assertIsEnabled()
    }
}
