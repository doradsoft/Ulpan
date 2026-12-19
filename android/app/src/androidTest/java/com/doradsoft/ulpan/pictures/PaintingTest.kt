package com.doradsoft.ulpan.pictures

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.*
import org.junit.Test

class PaintingTest {
    @Test
    fun everyDifferenceChangesVisiblePixelsInsideTheIntendedDetail() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (scene in PictureScene.entries) {
            val original = BitmapFactory.decodeResource(context.resources, scene.background)
            val scale = original.width.toFloat() / scene.width
            assertEquals(original.height, (scale * scene.height).roundToInt())
            val variant = original.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(variant)
            for (detail in scene.details.filter { it.change != null }) {
                val left = ((detail.x - detail.rx) * scale).roundToInt()
                val top = ((detail.y - detail.ry) * scale).roundToInt()
                val patch = detail.patch(original, scene)
                canvas.drawBitmap(patch, left.toFloat(), top.toFloat(), null)
                val before = IntArray(patch.width * patch.height)
                val after = IntArray(before.size)
                original.getPixels(before, 0, patch.width, left, top, patch.width, patch.height)
                variant.getPixels(after, 0, patch.width, left, top, patch.width, patch.height)
                // Require a visible change beyond compression noise in at least 1% of the region.
                val changed = before.indices.count { i ->
                    val a = before[i]
                    val b = after[i]
                    abs((a shr 16 and 255) - (b shr 16 and 255)) +
                        abs((a shr 8 and 255) - (b shr 8 and 255)) +
                        abs((a and 255) - (b and 255)) > 54
                }
                assertTrue("$scene / ${detail.name.text} changed $changed of ${before.size}", changed * 100 > before.size)
                patch.recycle()
            }
            variant.recycle()
            original.recycle()
        }
    }
}
