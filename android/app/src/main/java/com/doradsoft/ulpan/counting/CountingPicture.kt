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
        STONES, ROW_STONES, ROWS -> {
            val oneRow = item == ROW_STONES
            box(34f, if (oneRow) 34f else 2f, 88f, if (oneRow) 28f else 92f, gold, 7f)
            val gems = listOf(0xFFAE3629, 0xFF15845F, 0xFF4982D9, 0xFF682FA1,
                0xFFE8EFEE, 0xFFC85419, 0xFF255B89, 0xFFF4D453,
                0xFFBF2172, 0xFF3D404C, 0xFF47ABA9, 0xFF7D3B23)
            gems.take(if (oneRow) 3 else 12).forEachIndexed { i, color ->
                val x = 39f + (i % 3) * 27
                val y = if (oneRow) 39f else 7f + (i / 3) * 21
                box(x, y, 24f, 18f, Color(color), 5f)
                stroke(x + 4, y + 5, x + 10, y + 5, Color.White.copy(alpha = .7f), 2f)
                if (item == ROWS && i % 3 == 0) {
                    stroke(22f, y + 9, 32f, y + 9, edge, 3f)
                    drawCircle(Teal, 6f, Offset(18f, y + 9))
                }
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
                for (side in if (item == HADAS) listOf(-1, 1, 0) else listOf(if (leaf % 2 == 0) 1 else -1)) {
                    val tip = x + side * 18
                    val path = Path().apply {
                        moveTo(x, y)
                        if (side == 0) {
                            quadraticTo(x - 8f, y - 11, x, y - 20)
                            quadraticTo(x + 8f, y - 11, x, y)
                        } else {
                            quadraticTo(x + side * 7, y - 19, tip, y - 15)
                            quadraticTo(tip, y, x, y)
                        }
                    }
                    drawPath(path, if (item == HADAS) Teal else Color(0xFF7B9931))
                }
            }
        }
        ETROG -> {
            stroke(78f, 6f, 78f, 91f, edge, 6f)
            drawCircle(edge, 4.5f, Offset(78f, 6f))
            val citron = Path().apply {
                moveTo(78f, 11f)
                cubicTo(56f, 11f, 67f, 31f, 49f, 49f)
                cubicTo(26f, 98f, 130f, 98f, 107f, 49f)
                cubicTo(89f, 31f, 100f, 11f, 78f, 11f)
            }
            drawPath(citron, Color(0xFFFFDF43))
            drawPath(citron, edge, style = Stroke(3f))
            for (i in 0..4) drawCircle(gold, 2f, Offset(57f + i * 9, 58f + (i % 2) * 9))
        }
        LULAV -> {
            val leaf = Path().apply {
                moveTo(78f, 3f)
                quadraticTo(52f, 78f, 78f, 83f)
                quadraticTo(104f, 78f, 78f, 3f)
            }
            drawPath(leaf, Teal)
            stroke(78f, 14f, 78f, 90f, Color(0xFF7B9931))
            for (i in 0..2) box(66f, 44f + i * 14, 24f, 4f, light)
        }
        TRUMPETS -> repeat(item.amount) {
            val y = 25f + it * 46f
            val silver = Color(0xFFB0C4D6)
            box(12f, y - 6, 106f, 12f, Ink)
            box(14f, y - 3, 100f, 6f, silver)
            val bell = Path().apply {
                moveTo(95f, y - 5)
                lineTo(136f, y - 19)
                lineTo(136f, y + 19)
                lineTo(95f, y + 5)
            }
            drawPath(bell, silver)
            drawPath(bell, Ink, style = Stroke(3f))
            box(8f, y - 10, 8f, 20f, blue)
            drawOval(blue, Offset(129f, y - 19), Size(14f, 38f))
        }
        SHAVUOT -> repeat(item.amount) {
            val x = 9f + it * 73
            box(x, 24f, 63f, 48f, edge, 9f)
            box(x + 2, 18f, 59f, 44f, gold, 9f)
            for (i in 0..2) stroke(x + 18 + i * 13, 28f, x + 12 + i * 13, 39f, light)
        }
        EPHOD -> repeat(item.amount) {
            val x = 16f + it * 72
            drawOval(gold, Offset(x, 12f), Size(52f, 72f))
            drawOval(Ink, Offset(x + 5, 17f), Size(42f, 62f))
            repeat(6) { j -> stroke(x + 16, 30f + j * 7, x + 36, 30f + j * 7, light, 2.5f) }
        }
        MATZOT -> repeat(item.amount) {
            val x = 28f + 50f * it
            drawCircle(edge, 23f, Offset(x, 48f))
            drawCircle(light, 21f, Offset(x, 48f))
            for (i in -1..1) for (j in -1..1) drawCircle(edge, 1.8f, Offset(x + i * 10, 48f + j * 10))
        }
        RINGS -> repeat(item.amount) {
            val center = Offset(49f + it % 2 * 58, 24f + it / 2 * 48)
            drawCircle(edge, 16f, center, style = Stroke(11f))
            drawCircle(gold, 16f, center, style = Stroke(7f))
            drawCircle(light, 3f, center - Offset(12f, 10f))
        }
        HORNS -> {
            box(36f, 6f, 84f, 84f, Color(0xFFA55733))
            box(45f, 15f, 66f, 66f, Color(0xFF783C2A))
            for (x in listOf(32f, 101f)) for (y in listOf(2f, 71f)) {
                box(x, y, 23f, 23f, Color(0xFFBD673D))
                box(x + 2, y + 2, 19f, 15f, Color(0xFFFCA376))
            }
        }
        BARS -> {
            // Rashi on Exodus 26:26. The middle bar spans the full wall.
            for (y in listOf(9f, 69f)) for (x in listOf(6f, 82f)) {
                box(x, y, 68f, 17f, edge)
                box(x + 1, y + 1, 66f, 11f, gold)
            }
            box(6f, 39f, 144f, 17f, edge)
            box(7f, 40f, 142f, 11f, gold)
        }
        PILLARS, BOARDS -> repeat(item.amount) {
            val pillar = item == PILLARS
            val x = 78f + (it - (item.amount - 1) / 2f) * (if (pillar) 29 else 19)
            box(x - 7f, 6f, 14f, 77f, gold)
            box(x - 6f, 8f, 4f, 72f, light)
            if (pillar) {
                box(x - 10f, 80f, 20f, 12f, Color(0xFFAE5B2E))
                box(x - 9f, 5f, 18f, 9f, edge)
            } else for (d in listOf(-8f, 1f)) box(x + d, 80f, 7f, 12f, Color(0xFF93A7BC))
        }
        WAGONS -> repeat(item.amount) {
            val x = 27f + it % 3 * 51
            val y = 24f + it / 3 * 48
            box(x - 19, y - 20, 38f, 27f, blue, 11f)
            box(x - 22, y - 2, 44f, 14f, gold)
            for (d in listOf(-12, 12)) {
                drawCircle(edge, 8f, Offset(x + d, y + 13))
                drawCircle(light, 3f, Offset(x + d, y + 13))
            }
        }
        STACK, SHOWBREAD_LOAVES -> repeat(item.amount) {
            val x = if (item == STACK) 49f else 11f + it / 6 * 76
            val y = 4f + it % 6 * 15
            box(x, y, 58f, 12f, edge, 4f)
            box(x + 1, y, 56f, 8f, light, 4f)
        }
        OMER -> repeat(item.amount) {
            val y = 4f + it * 13
            box(9f, y, 138f, 10f, if (it % 2 == 0) Teal else blue)
            repeat(7) { day -> drawCircle(light, 3f, Offset(21f + day * 19, y + 5)) }
        }
        SHOFARS -> repeat(item.amount) {
            val x = (if (it < 4) 5f else 24f) + it % 4 * 38
            val y = if (it < 4) 4f else 51f
            val horn = Path().apply {
                moveTo(x, y + 26)
                quadraticTo(x + 20, y + 30, x + 14, y + 5)
                lineTo(x + 31, y + 5)
                quadraticTo(x + 35, y + 50, x, y + 31)
                close()
            }
            drawPath(horn, light)
            drawPath(horn, edge, style = Stroke(2.5f))
            drawOval(edge, Offset(x + 13, y + 1), Size(19f, 8f))
        }
        CURTAINS, GOAT_CURTAINS -> repeat(item.amount) {
            val goat = item == GOAT_CURTAINS
            val x = 78f + (it - (item.amount - 1) / 2f) * 13f + (if (it < 5) -3 else 3)
            val ink = if (goat) Color(0xFF765348) else listOf(blue, Color(0xFF872553), Teal)[it % 3]
            box(x - 5, 10f, 10f, 76f, ink)
            box(x - 4, 12f, 3f, 72f, Color.White.copy(alpha = .3f))
            if (!goat) for (y in listOf(18f, 75f)) box(x - 5, y, 10f, 3f, light)
        }
        GILGAL -> repeat(item.amount) {
            val x = 6f + it % 4 * 37
            val y = 6f + it / 4 * 30
            box(x, y, 33f, 24f, Color(0xFF736455), 9f)
            box(x + 1f, y, 30f, 18f, Color(0xFFD7B48D), 8f)
            stroke(x + 8, y + 6, x + 15, y + 6, Color.White.copy(alpha = .65f), 3f)
        }
    }
}
