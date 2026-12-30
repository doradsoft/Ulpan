package com.doradsoft.ulpan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo

/** Games pause their playback while another window has focus. Whether the emulator gives
 * the test's window focus is up to its system windows, so a test of the game itself
 * supplies that condition instead of waiting for it. */
@Composable
fun FocusedWindow(focus: State<Boolean>? = null, content: @Composable () -> Unit) {
    val base = LocalWindowInfo.current
    val focused = remember(base, focus) {
        object : WindowInfo by base { override val isWindowFocused get() = focus?.value ?: true }
    }
    CompositionLocalProvider(LocalWindowInfo provides focused, content = content)
}
