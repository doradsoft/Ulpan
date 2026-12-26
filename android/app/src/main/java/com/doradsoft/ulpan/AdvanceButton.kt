package com.doradsoft.ulpan

import android.os.SystemClock
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

internal const val AdvanceDelayMillis = 1800L

/** Sharing a button keeps the countdown scoped to the visible, solved board. */
@Composable
internal fun AdvanceButton(
    label: String, final: Boolean, stage: Any, tag: String? = null, onClick: () -> Unit,
) {
    val advance by rememberUpdatedState(onClick)
    val visibility = remember { BringIntoViewRequester() }
    LaunchedEffect(stage) {
        withFrameNanos { }
        visibility.bringIntoView()
    }
    val finished by rememberUpdatedState(LocalGameOptions.current.finished)
    LaunchedEffect(final) { if (final) finished() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val focused = LocalWindowInfo.current.isWindowFocused
    val duration = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        AdvanceDelayMillis, containsIcons = false, containsText = true, containsControls = true,
    ) ?: AdvanceDelayMillis
    var elapsed by remember(stage, final) { mutableLongStateOf(0L) }
    var used by remember(stage, final) { mutableStateOf(false) }
    fun go() {
        if (used) return
        used = true
        advance()
    }
    LaunchedEffect(stage, final, focused, lifecycle, duration) {
        if (final || !focused || duration == Long.MAX_VALUE) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val start = SystemClock.uptimeMillis() - elapsed
            while (!used && elapsed < duration) {
                delay(32)
                elapsed = (SystemClock.uptimeMillis() - start).coerceAtMost(duration)
            }
            go()
        }
    }
    Pressable(Modifier.fillMaxWidth().bringIntoViewRequester(visibility), Teal, Ink, tag = tag, onClick = ::go) {
        Text(label, Modifier.fillMaxWidth().drawBehind {
            if (!final) {
                val width = size.width * (elapsed.toFloat() / duration).coerceIn(0f, 1f)
                drawRect(Color.White.copy(alpha = .19f), Offset(size.width - width, 0f), Size(width, size.height))
            }
        }.padding(12.dp), color = Color.White, fontSize = 21.sp, fontFamily = Body,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
