package com.doradsoft.ulpan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay

/** How long a player stays on an answer that he means. */
internal const val REST_MS = 900L

/**
 * Calls [settled] when the player has moved [value] and then left it alone for a moment.
 * A right answer needs no button this way, and passing over it is still not enough.
 */
@Composable
internal fun OnRest(value: Any, enabled: Boolean, settled: () -> Unit) {
    val start = remember { value }
    val act by rememberUpdatedState(settled)
    LaunchedEffect(value, enabled) {
        if (enabled && value != start) {
            delay(REST_MS)
            act()
        }
    }
}
