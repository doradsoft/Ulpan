package com.doradsoft.ulpan

import android.content.res.Resources
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Only the library's theme-independent logos go here. Keep thumbnails, never
// full paintings, drawables or an Activity. A different slot size gets a new key.
private data class Thumbnail(val id: Int, val pixels: Int)
private val thumbnails = object : LruCache<Thumbnail, ImageBitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: Thumbnail, value: ImageBitmap) = value.width * value.height * 4
}
private val workers = Dispatchers.Default.limitedParallelism(2)

private fun Thumbnail.load(resources: Resources): ImageBitmap {
    thumbnails.get(this)?.let { return it }
    // Both vector and WebP illustrations occur in the same carousel.
    val art = resources.getDrawable(id, null)
    val scale = pixels.toFloat() / maxOf(art.intrinsicWidth, art.intrinsicHeight)
    val width = (art.intrinsicWidth * scale).roundToInt().coerceAtLeast(1)
    val height = (art.intrinsicHeight * scale).roundToInt().coerceAtLeast(1)
    return art.toBitmap(width, height).asImageBitmap().also {
        it.prepareToDraw()
        thumbnails.put(this, it)
    }
}

@Composable
internal fun LibraryArt(id: Int, side: Dp, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val key = Thumbnail(id, with(LocalDensity.current) { side.roundToPx().coerceAtLeast(1) })
    // A recycled slot must never show the previous game's picture, even for one frame.
    val image = remember(key) { mutableStateOf(thumbnails.get(key)) }
    LaunchedEffect(key) {
        if (image.value == null) image.value = withContext(workers) { key.load(resources) }
    }
    // Read the result during drawing so a completed load cannot remeasure the row.
    Canvas(modifier.size(side)) {
        val bitmap = image.value ?: return@Canvas
        drawImage(bitmap, dstOffset = IntOffset(
            (size.width.toInt() - bitmap.width) / 2,
            (size.height.toInt() - bitmap.height) / 2,
        ))
    }
}
