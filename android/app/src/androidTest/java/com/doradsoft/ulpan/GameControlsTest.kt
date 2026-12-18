package com.doradsoft.ulpan

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class GameControlsTest {
    @get:Rule val ui = createComposeRule()
    private val changes = mutableListOf<Difficulty>()

    @Before
    fun show() {
        ui.setContent {
            var current by remember { mutableStateOf(Difficulty.BABY) }
            var sound by remember { mutableStateOf(true) }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GameControls(Game.GATES, current, { changes += it; current = it }, sound, { sound = it })
            }
        }
    }

    @Test
    fun rtlDragSkipsDisabledStopAndCommitsOnlyOnRelease() {
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-TEEN").assertIsNotEnabled().performTouchInput { click() }
        val slider = ui.onNodeWithTag("difficulty-slider")
        slider.performTouchInput {
            swipe(Offset(width * .875f, center.y), Offset(width * .125f, center.y), 300)
        }
        ui.onNodeWithTag("level-BABY").assertIsSelected()
        assertEquals(emptyList<Difficulty>(), changes)
        slider.performTouchInput {
            swipe(Offset(width * .875f, center.y), Offset(width * .375f, center.y), 300)
        }
        slider.assertDoesNotExist()
        assertEquals(listOf(Difficulty.BIG), changes)
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BIG").assertIsSelected()
    }

    @Test
    fun keyboardChoicePreservesSoundSetting() {
        val sound = ui.onNodeWithTag("sound-button")
        sound.assertIsOn().performClick().assertIsOff()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-BABY").performKeyInput { pressKey(Key.DirectionLeft) }
        ui.onNodeWithTag("level-LITTLE").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        ui.onNodeWithTag("difficulty-slider").assertDoesNotExist()
        assertEquals(listOf(Difficulty.LITTLE), changes)
        sound.assertIsOff().performClick().assertIsOn()
    }
}
