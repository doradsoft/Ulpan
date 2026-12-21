package com.doradsoft.ulpan.speech

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role

// Picture-only alternatives must not announce the answer or advertise a reading action.
internal val ConsumeAnswerHold: () -> Unit = {}

// These boards process drags before the child sees the touch. Once the finger has
// stayed still for a long press, releasing over another card must not connect them.
// A drag that started earlier may still take as long as the child needs.
internal fun AwaitPointerEventScope.answerDragCancelled(
    down: PointerInputChange, current: PointerInputChange, dragging: Boolean,
): Boolean = current.isConsumed ||
    (!dragging && current.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis)

internal fun Modifier.answerClick(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onPreview: (() -> Unit)? = null,
    onClickLabel: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    if (onPreview == null || onPreview === ConsumeAnswerHold) {
        val target = if (!enabled || onPreview == null) this else pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (awaitLongPressOrCancellation(down.id) != null) {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }
        return if (interactionSource == null) target.clickable(
            enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick,
        )
        else target.clickable(interactionSource, null, enabled, onClickLabel, role, onClick)
    }
    val label = "הקראת האפשרות"
    return if (interactionSource == null) combinedClickable(
        enabled = enabled, role = role, onClickLabel = onClickLabel,
        onLongClickLabel = label, onLongClick = onPreview, onClick = onClick,
    ) else combinedClickable(
        interactionSource = interactionSource, indication = null,
        enabled = enabled, role = role, onClickLabel = onClickLabel,
        onLongClickLabel = label, onLongClick = onPreview, onClick = onClick,
    )
}
