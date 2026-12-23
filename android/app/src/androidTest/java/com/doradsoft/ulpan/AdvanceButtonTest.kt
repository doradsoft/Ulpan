package com.doradsoft.ulpan

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AdvanceButtonTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun immediateTapAndAutomaticAdvanceOnceEachThenReplayWaits() {
        assertEquals(1800L, AdvanceDelayMillis)
        val stage = mutableIntStateOf(0)
        val windowFocused = mutableStateOf(true)
        val callbacks = AtomicInteger()
        ui.setContent {
            val baseWindow = LocalWindowInfo.current
            val controlledWindow = object : WindowInfo by baseWindow {
                override val isWindowFocused: Boolean get() = windowFocused.value
            }
            CompositionLocalProvider(LocalWindowInfo provides controlledWindow) {
                val page = stage.intValue
                AdvanceButton("הבא", page == 2, page, "advance-$page") {
                    callbacks.incrementAndGet()
                    stage.intValue++
                }
            }
        }
        ui.onNodeWithTag("advance-0").performClick()
        ui.onNodeWithTag("advance-1").assertIsDisplayed()
        ui.waitUntil(8000) { callbacks.get() >= 2 }
        ui.onNodeWithTag("advance-2").assertIsDisplayed()
        ui.mainClock.advanceTimeBy(4000)
        assertEquals(2, callbacks.get())
        ui.onNodeWithTag("advance-2").performClick()
        assertEquals(3, callbacks.get())
    }
}
