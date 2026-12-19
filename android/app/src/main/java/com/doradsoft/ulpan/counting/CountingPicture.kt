package com.doradsoft.ulpan.counting

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.counting.CountItem.*

private val gold = Color(0xFFED9C26)
private val edge = Color(0xFFA35A11)
private val light = Color(0xFFFFDA73)
private val blue = Color(0xFF476DA8)

@Composable
internal fun CountingPicture(item: CountItem, modifier: Modifier) {
    Canvas(modifier) {
        val unit = minOf(size.width / 156f, size.height / 96f)
        withTransform({
            translate(center.x - 78 * unit, center.y - 48 * unit)
            scale(unit, unit, Offset.Zero)
        }) { drawObjects(item) }
    }
}

private fun DrawScope.drawObjects(item: CountItem) {
    fun stroke(x: Float, y: Float, u: Float, v: Float, color: Color, width: Float = 4f) =
        drawLine(color, Offset(x, y), Offset(u, v), width, StrokeCap.Round)
    fun box(x: Float, y: Float, w: Float, h: Float, fill: Color, radius: Float = 3f) =
        drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(radius))
    when (item) {
        CORNERS -> {
            box(24f, 12f, 108f, 70f, blue)
            box(27f, 15f, 102f, 64f, Color(0xFFE9F6FF))
            for (x in listOf(39f, 117f)) {
                for (d in listOf(-4f, 4f)) stroke(x + d, 16f, x + d, 78f, blue, 3f)
            }
            for (x in listOf(24f, 132f)) for (y in listOf(12f, 82f)) {
                drawCircle(edge, 9f, Offset(x, y))
                drawCircle(light, 6f, Offset(x, y))
            }
        }
        THREADS -> {
            box(46f, 2f, 64f, 21f, blue)
            repeat(3) { box(64f, 23f + it * 6, 28f, 5f, Teal) }
            repeat(8) {
                val x = 15f + 18 * it
                stroke(67.5f + it * 3, 42f, x, 82f, edge, 5f)
                stroke(67.5f + it * 3, 42f, x, 82f, gold, 3f)
                drawCircle(gold, 5.5f, Offset(x, 86f))
            }
        }
        SIDE_BRANCHES, LAMPS, HANUKKAH, SHAMASH -> {
            val festival = item == HANUKKAH || item == SHAMASH
            val pairs = if (festival) 4 else 3
            stroke(78f, 24f, 78f, 87f, Teal, 7f)
            box(52f, 84f, 52f, 8f, Ink)
            for (i in -pairs..pairs) {
                val x = 78f + i * if (festival) 17f else 21f
                val y = if (festival && i != 0) 37f else 22f
                if (i != 0) {
                    val arm = Path().apply {
                        moveTo(x, y)
                        quadraticTo(x, y + 9f + 8f * kotlin.math.abs(i), 78f, y + 9f + 8f * kotlin.math.abs(i))
                    }
                    drawPath(arm, if (item == SIDE_BRANCHES) gold else Teal, style = Stroke(5.5f))
                }
                val lit = when (item) {
                    SHAMASH -> i == 0
                    HANUKKAH -> i != 0
                    LAMPS -> true
                    else -> false
                }
                box(x - 7f, y - 1f, 14f, 7f, if (lit) gold else Ink)
                if (lit) {
                    drawOval(gold, Offset(x - 5f, y - 18f), Size(10f, 15f))
                    drawCircle(light, 3.3f, Offset(x, y - 8f))
                }
            }
        }
        TABLETS -> repeat(2) {
            val x = 25f + 55 * it
            box(x, 6f, 51f, 84f, edge, 8f)
            box(x + 3f, 9f, 45f, 78f, light, 6f)
            repeat(5) { j -> box(x + 10f, 22f + 12 * j, 31f, 4f, edge) }
        }
        BOOKS -> repeat(5) {
            val x = 14f + it * 26
            box(x, 12f, 22f, 72f, if (it % 2 == 0) Teal else blue)
            for (y in listOf(19f, 24f, 70f)) box(x + 2f, y, 18f, 3f, light)
            drawCircle(gold, 5f, Offset(x + 11f, 43f))
        }
        STONES -> {
            box(34f, 2f, 88f, 92f, gold, 7f)
            val gems = listOf(0xFFAE3629, 0xFF15845F, 0xFF4982D9, 0xFF682FA1,
                0xFFE8EFEE, 0xFFC85419, 0xFF255B89, 0xFFF4D453,
                0xFFBF2172, 0xFF3D404C, 0xFF47ABA9, 0xFF7D3B23)
            gems.forEachIndexed { i, color ->
                val x = 39f + (i % 3) * 27
                val y = 7f + (i / 3) * 21
                box(x, y, 24f, 18f, Color(color), 5f)
                stroke(x + 4, y + 5, x + 10, y + 5, Color.White.copy(alpha = .7f), 2f)
            }
        }
        CUPS -> repeat(4) {
            val x = 21f + 38 * it
            stroke(x, 45f, x, 78f, edge)
            box(x - 13, 76f, 26f, 6f, gold)
            box(x - 16, 14f, 32f, 43f, gold, 12f)
            box(x - 16, 13f, 32f, 10f, edge)
            box(x - 13, 14f, 26f, 6f, Color(0xFF8E1740))
        }
        HADAS, WILLOWS -> repeat(item.amount) { branch ->
            val x = 78f + (branch - (item.amount - 1) / 2f) * 44f
            stroke(x, 12f, x, 89f, edge, 3f)
            repeat(5) { leaf ->
                val y = 67f - leaf * 13
                for (side in listOf(-1, 1)) {
                    val tip = x + side * 18
                    val path = Path().apply {
                        moveTo(x, y)
                        quadraticTo(x + side * 7, y - 19, tip, y - 15)
                        quadraticTo(tip, y, x, y)
                    }
                    drawPath(path, if (item == HADAS) Teal else Color(0xFF7B9931))
                }
            }
        }
    }
}
