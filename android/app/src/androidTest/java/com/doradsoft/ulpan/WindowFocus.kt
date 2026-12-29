package com.doradsoft.ulpan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/** A resumed test activity may never get the emulator's input focus. Drive just that signal
 * while keeping the real lifecycle, window geometry, view focus and game effects. */
internal fun ComposeContentTestRule.setWindowContent(focused: State<Boolean>, content: @Composable () -> Unit) {
    setContent {
        val window = LocalWindowInfo.current
        val controlled = remember(window, focused) {
            object : WindowInfo by window {
                override val isWindowFocused get() = focused.value
            }
        }
        CompositionLocalProvider(LocalWindowInfo provides controlled, content = content)
    }
}
