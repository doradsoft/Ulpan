package com.doradsoft.ulpan.matching

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.colors.ColorPair
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.counting.CountItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

class VisualMatchingTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun paints() = Paint.entries.filter {
        ui.onAllNodesWithTag("color-clue-${it.name}").fetchSemanticsNodes().isNotEmpty()
    }.toSet()

    private fun counts() = CountItem.entries.filter {
        ui.onAllNodesWithTag("count-${it.name}").fetchSemanticsNodes().isNotEmpty()
    }.toSet()

    @Test
    fun connectPaintToBothNamesAndObjectsAndReplay() {
        ui.libraryCard(Subcategory.VISUAL_PERCEPTION, Game.COLORS).performClick()
        val first = paints()
        repeat(4) { index ->
            val page = paints()
            assertEquals(4, page.size)
            for (ink in page) {
                val card = ColorPair(ink, picture = index % 2 == 1)
                val clue = ui.onNodeWithTag("color-clue-${card.paint.name}")
                val paint = ui.onNodeWithTag("splash-${card.paint.name}")
                if (card.picture) clue.assertContentDescriptionEquals(card.clue.text)
                else clue.assertTextContains(card.clue.text)
                paint.performClick()
                clue.performClick()
                paint.assertTextContains("✓")
            }
            ui.onNodeWithText(if (index == 3) "משחק נוסף" else "ללוח הבא").performClick()
        }
        ui.onNodeWithText("לוח 1 מתוך 4").assertExists()
        assertNotEquals(first, paints())
    }

    @Test
    fun countTheDealtObjectsRestoreProgressAndRedrawOnReplay() {
        ui.libraryCard(Subcategory.ARITHMETIC, Game.NUMBERS).performClick()
        val first = counts()
        repeat(2) { index ->
            val page = counts()
            assertEquals(4, page.size)
            for ((i, item) in page.withIndex()) {
                val clue = ui.onNodeWithTag("count-${item.name}").assertTextContains(item.clue.text)
                val number = ui.onNodeWithTag("number-${item.amount}").assertTextContains(item.amount.toString())
                if (i == 0) {
                    val start = clue.fetchSemanticsNode().boundsInRoot.center
                    val end = number.fetchSemanticsNode().boundsInRoot.center
                    ui.onRoot().performTouchInput { swipe(start, end, 300) }
                    if (index == 0) {
                        ui.activityRule.scenario.recreate()
                        assertEquals(page, counts())
                    }
                } else {
                    clue.performClick()
                    number.performClick()
                }
                number.assertTextContains("✓")
            }
            if (index == 0) ui.onNodeWithText("ללוח הבא").performClick()
        }
        ui.onNodeWithText("משחק נוסף").performClick()
        assertNotEquals(first, counts())
    }
}
