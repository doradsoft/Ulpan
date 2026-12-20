package com.doradsoft.ulpan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class AgeRangeTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun compactHebrewHomeKeepsEveryRangeInPhysicalOrder() {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(Modifier.width(280.dp)) { FilterBar(GameFilter(), {}, {}) }
            }
        }
        ui.onNodeWithTag("age-ALL").assertIsSelected().assertTextContains("הכל")
        checkLabels("age")
    }

    @Test
    fun inGamePickerExplainsDisabledAgesToo() {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GameControls(Game.GATES, Difficulty.BIG, {}, true, {})
            }
        }
        ui.onNodeWithTag("difficulty-button").performClick()
        checkLabels("level")
        ui.onNodeWithTag("level-BIG").assertIsSelected()
        ui.onNodeWithTag("level-TEEN").assertIsNotEnabled()
    }

    @Test
    fun paintMixingRejectsTapsAndDragsToBothUnsupportedAges() {
        val changes = mutableListOf<Difficulty>()
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GameControls(Game.MIX_COLORS, Difficulty.LITTLE, { changes += it }, true, {})
            }
        }
        ui.onNodeWithTag("difficulty-button").performClick()
        for ((stop, fraction) in listOf("BABY" to .875f, "TEEN" to .125f)) {
            ui.onNodeWithTag("level-$stop").assertIsNotEnabled().performTouchInput { click() }
            ui.onNodeWithTag("difficulty-slider").performTouchInput {
                swipe(Offset(width * .625f, center.y), Offset(width * fraction, center.y), 300)
            }
            ui.onNodeWithTag("level-LITTLE").assertIsSelected()
            assertEquals(emptyList<Difficulty>(), changes)
        }
        ui.onNodeWithTag("level-BIG").performClick()
        assertEquals(listOf(Difficulty.BIG), changes)
    }

    private fun checkLabels(prefix: String) {
        for (level in Difficulty.entries) {
            ui.onNodeWithTag("$prefix-${level.name}")
                .assertContentDescriptionEquals("${level.label}, ${level.ageDescription}")
            val layouts = mutableListOf<TextLayoutResult>()
            ui.onNodeWithText(level.ageRange, useUnmergedTree = true).assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val line = layouts.single()
            assertEquals(1, line.lineCount)
            assertFalse(line.hasVisualOverflow)
            assertEquals(ResolvedTextDirection.Ltr, line.getParagraphDirection(0))
        }
    }
}
