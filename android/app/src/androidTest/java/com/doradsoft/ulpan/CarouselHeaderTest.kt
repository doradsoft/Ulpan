package com.doradsoft.ulpan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CarouselHeaderTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun compactPhoneKeepsTheVisualPerceptionTitleAndAllPageButtonsReadable() = checkHeader(360.dp)

    @Test
    fun smallPhoneBalancesWrappedPageButtons() = checkHeader(320.dp)

    private fun checkHeader(width: Dp) {
        val topic = Subcategory.VISUAL_PERCEPTION
        val filter = GameFilter(selected = true, subcategories = setOf(topic))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.width(width)) { Home(filter, {}, {}) }
            }
        }
        val heading = ui.onNodeWithText(topic.label).performScrollTo()
        val layouts = mutableListOf<TextLayoutResult>()
        heading.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val title = layouts.single()
        assertEquals(1, title.lineCount)
        assertFalse(title.isLineEllipsized(0))
        assertEquals(topic.label.length, title.getLineEnd(0, visibleEnd = true))
        // RTL line coordinates are relative to the available width, even for a wrap-content title.
        assertTrue(title.getLineRight(0) - title.getLineLeft(0) <= title.size.width + 1f)

        val pages = groupRowItems(Game.entries.filter { topic in it.subcategories }).dropLast(1) // two cards per page
        val bottom = heading.getUnclippedBoundsInRoot().bottom
        val buttonRows = pages.map { item ->
            val button = ui.onNodeWithContentDescription("הצגת ${item.label}").assertHasClickAction()
            val bounds = button.getUnclippedBoundsInRoot()
            assertTrue(bounds.top >= bottom && bounds.right - bounds.left >= 39.dp)
            bounds.top
        }.groupingBy { it }.eachCount().values
        assertTrue(buttonRows.max() - buttonRows.min() <= 1)
        ui.onNodeWithContentDescription("הצגת ${pages.last().label}")
            .performScrollTo().performClick().assertIsSelected()
    }
}
