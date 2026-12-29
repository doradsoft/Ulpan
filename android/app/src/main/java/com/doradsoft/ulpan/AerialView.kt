package com.doradsoft.ulpan

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun AerialView(photo: Int, description: String, tag: String, overlay: @Composable (Float) -> Unit = {}) {
    val painter = painterResource(photo)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Keep the point under the fingers fixed while zooming. Never pan beyond the photograph.
    fun transform(center: Offset, pivot: Offset, pan: Offset, zoom: Float) {
        val next = (scale * zoom).coerceIn(1f, 5f)
        val moved = pivot + (offset - pivot) * (next / scale) + pan
        val limit = center * (next - 1f)
        offset = Offset(moved.x.coerceIn(-limit.x, limit.x), moved.y.coerceIn(-limit.y, limit.y))
        scale = next
    }

    Box(Modifier.aspectRatio(painter.intrinsicSize.width / painter.intrinsicSize.height).clip(RoundedCornerShape(14.dp)).testTag(tag)
        .semantics {
            contentDescription = description
            stateDescription = "${(scale * 100).roundToInt()}%"
        }
        .pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { point ->
                val center = Offset(size.width / 2f, size.height / 2f)
                transform(center, point - center, Offset.Zero, if (scale == 1f) 2.5f else 1f / scale)
            })
        }.pointerInput(Unit) {
            detectTransformGestures { centroid, pan, zoom, _ ->
                val center = Offset(size.width / 2f, size.height / 2f)
                transform(center, centroid - center, pan, zoom)
            }
        }) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = offset.x
            translationY = offset.y
        }) {
            Image(painter, null, Modifier.fillMaxSize())
            overlay(scale)
        }
    }
}
