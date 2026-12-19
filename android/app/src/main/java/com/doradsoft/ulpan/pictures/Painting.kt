package com.doradsoft.ulpan.pictures

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.roundToInt
import kotlin.math.sqrt

// All differences sample the painting itself. Coordinates refer to the scene's design canvas.
internal sealed interface Change {
    data class Copy(val x: Int, val y: Int) : Change
    data class Scale(val factor: Float) : Change
    data class Tint(val hue: Hue, val outline: List<Int>) : Change
    data object Mirror : Change
}

internal fun copyFrom(x: Int, y: Int) = Change.Copy(x, y)
internal fun scaleBy(factor: Float) = Change.Scale(factor)
internal fun mirror() = Change.Mirror
internal fun tint(hue: Hue, vararg outline: Int) = Change.Tint(hue, outline.toList())

// Preserve the original lights, shadows and brush texture when dyeing a fabric or foliage.
internal enum class Hue(private val red: Float, private val green: Float, private val blue: Float) {
    RED(1.42f, .53f, .40f), GREEN(.56f, 1.02f, .48f), BLUE(.43f, .82f, 1.26f),
    GOLD(1.48f, 1.05f, .34f), VIOLET(.99f, .60f, 1.14f);

    fun apply(pixel: Int): Int {
        val r = pixel shr 16 and 255
        val g = pixel shr 8 and 255
        val b = pixel and 255
        val light = .30f * r + .59f * g + .11f * b
        // Keep sunlit edges and glints nearly white. Change only the red petals among the poppies.
        if (this == VIOLET && (r < g + 45 || r < b + 40)) return pixel
        val strength = .83f * ((255f - light) / 78f).coerceIn(0f, 1f)
        fun channel(value: Int, dye: Float) =
            (value + (light * dye - value) * strength).roundToInt().coerceAtMost(255)
        return (channel(r, red) shl 16) or (channel(g, green) shl 8) or channel(b, blue)
    }
}

/** Only cache the small changed regions. The untouched painting is shared by the two panels and clues. */
internal fun Detail.patch(painting: Bitmap, scene: PictureScene): Bitmap {
    val edit = requireNotNull(change)
    val scale = painting.width.toFloat() / scene.width
    val w = (2 * rx * scale).roundToInt()
    val h = (2 * ry * scale).roundToInt()
    val cx = (edit as? Change.Copy)?.x ?: x
    val cy = (edit as? Change.Copy)?.y ?: y
    val input = IntArray(w * h)
    painting.getPixels(input, 0, w, ((cx - rx) * scale).roundToInt().coerceIn(0, painting.width - w),
        ((cy - ry) * scale).roundToInt().coerceIn(0, painting.height - h), w, h)

    // A traced outline follows the object edge, including corners outside the usual ellipse.
    val mask = if (edit is Change.Tint && edit.outline.isNotEmpty()) {
        val outline = Path()
        for (i in edit.outline.indices step 2) {
            val px = (edit.outline[i] - x + rx) * scale
            val py = (edit.outline[i + 1] - y + ry) * scale
            if (i == 0) outline.moveTo(px, py) else outline.lineTo(px, py)
        }
        outline.close()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawPath(outline, Paint(Paint.ANTI_ALIAS_FLAG))
        IntArray(w * h).also { bitmap.getPixels(it, 0, w, 0, 0, w, h) }
    } else null

    val output = IntArray(input.size)
    for (j in 0 until h) for (i in 0 until w) {
        val index = j * w + i
        val dx = (2f * i + 1) / w - 1
        val dy = (2f * j + 1) / h - 1
        val radius = sqrt(dx * dx + dy * dy)
        // Feather the last fifth of each ellipse into the unmodified image.
        val alpha = mask?.get(index)?.ushr(24) ?: (1275 * (1 - radius)).roundToInt().coerceIn(0, 255)
        if (alpha == 0) continue
        val color = when (edit) {
            is Change.Copy -> input[index]
            is Change.Tint -> edit.hue.apply(input[index])
            Change.Mirror -> input[j * w + w - 1 - i]
            is Change.Scale -> {
                // Ease back to the original sampling coordinates at the perimeter.
                val distance = radius + (1f - radius) / edit.factor
                val u = ((dx * distance + 1) * w / 2).toInt().coerceIn(0, w - 1)
                val v = ((dy * distance + 1) * h / 2).toInt().coerceIn(0, h - 1)
                input[v * w + u]
            }
        }
        output[index] = (alpha shl 24) or (color and 0x00ffffff)
    }
    return Bitmap.createBitmap(output, w, h, Bitmap.Config.ARGB_8888)
}
