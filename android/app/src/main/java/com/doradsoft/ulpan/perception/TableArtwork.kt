package com.doradsoft.ulpan.perception

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

// All shapes share a 100-unit square centered on the origin. Keep the edges clear at phone scale.
private fun DrawScope.ring(count: Int, draw: DrawScope.(Int) -> Unit) {
    repeat(count) { i -> rotate(i * 360f / count, Offset.Zero) { draw(i) } }
}

private fun DrawScope.box(width: Float, height: Float, color: Color) {
    drawRoundRect(color, Offset(-width / 2, -height / 2), Size(width, height), CornerRadius(5f))
}

internal fun DrawScope.drawVessel(setting: TableSetting) {
    if (setting == TableSetting.CHOCOLATE) {
        box(74f, 92f, Color(0xFF912747))
        box(70f, 88f, Color(0xFFFAAC9D))
        box(60f, 78f, Color(0xFF6E2D45))
        box(56f, 74f, Color(0xFFFFE7CC))
        return
    }
    if (setting == TableSetting.EGG) {
        drawOval(Color(0x44493218), Offset(-28f, -37f), Size(56f, 74f))
        drawOval(Color(0xFF488074), Offset(-28f, -37f), Size(56f, 74f), style = Stroke(1.5f))
        return
    }
    val rim = when (setting) {
        TableSetting.BREAD -> Color(0xFF347F8A)
        TableSetting.APPLE -> Color(0xFF8F4817)
        TableSetting.ORANGE -> Color(0xFF3A709B)
        TableSetting.CAKE -> Color(0xFF465774)
        TableSetting.COOKIE -> Color(0xFFA93626)
        else -> return
    }
    drawCircle(Color(0x311A594C), 47f, Offset(0f, 2f))
    drawCircle(rim, 47f, Offset.Zero)
    when (setting) {
        TableSetting.BREAD -> {
            drawCircle(Color(0xFFF8FFFF), 45.5f, Offset.Zero)
            drawCircle(Color(0xFF2D94A8), 42.5f, Offset.Zero, style = Stroke(2f))
            ring(24) { drawCircle(Color(0xFF4BAABD), 1.05f, Offset(0f, 39f)) }
        }
        TableSetting.APPLE -> {
            drawCircle(Color(0xFFD98632), 45f, Offset.Zero)
            ring(24) {
                drawLine(Color(0xFFFFD190), Offset(-2f, -45f), Offset(2f, -38f), 4f, StrokeCap.Round)
            }
        }
        TableSetting.ORANGE -> {
            drawCircle(Color(0xFF73BDD9), 43f, Offset.Zero)
            ring(12) { drawCircle(Color.White, 2.4f, Offset(0f, -42f)) }
        }
        TableSetting.CAKE -> ring(24) {
            drawOval(Color(0xFFAAB7C2), Offset(-4f, -45f), Size(8f, 17f))
        }
        TableSetting.COOKIE -> {
            drawCircle(Color(0xFFFFC066), 44f, Offset.Zero, style = Stroke(2f))
            ring(12) { drawCircle(Color(0xFFFFF3B7), 1.9f, Offset(0f, 40.5f)) }
        }
        else -> Unit
    }
    val base = if (setting == TableSetting.APPLE) Color(0xFFFFD894) else Color.White
    drawCircle(Brush.radialGradient(listOf(base, base, rim), Offset(3f, 5f), 42f), 36f, Offset.Zero)
}

internal fun DrawScope.drawEggCup() {
    val cup = Color(0xFF117E8B)
    drawLine(cup, Offset(0f, 30f), Offset(0f, 44f), 9f)
    drawOval(cup, Offset(-24f, 39f), Size(48f, 9f))
    drawArc(cup, 0f, 180f, true, Offset(-32f, -25f), Size(64f, 60f))
    drawLine(Color(0xFFFFD067), Offset(-32f, 6f), Offset(32f, 6f), 4f, StrokeCap.Round)
    drawArc(Color.White, 35f, 110f, false, Offset(-28f, -18f), Size(56f, 45f), style = Stroke(3f))
}

internal fun DrawScope.drawFood(setting: TableSetting, image: ImageBitmap?) {
    when (setting) {
        TableSetting.APPLE, TableSetting.ORANGE, TableSetting.EGG -> {
            val size = if (setting == TableSetting.EGG) IntSize(56, 74) else IntSize(82, 82)
            drawImage(checkNotNull(image), dstOffset = IntOffset(-size.width / 2, -size.height / 2), dstSize = size)
        }
        TableSetting.BREAD -> drawBread()
        TableSetting.CHOCOLATE -> {
            box(56f, 74f, Color(0xFF4D2016))
            for (row in 0..3) for (column in 0..2) {
                val point = Offset(-26f + 18f * column, -35f + 18f * row)
                drawRoundRect(Color(0xFFA94F2A), point, Size(16f, 16f), CornerRadius(2f))
                drawRoundRect(Color(0xFF79331C), point + Offset(3f, 3f), Size(13f, 13f), CornerRadius(2f))
                drawLine(Color(0xFFE5955A), point + Offset(3f, 1.5f), point + Offset(12f, 1.5f), 2f)
            }
        }
        TableSetting.CAKE -> {
            drawCircle(Color(0xFF68260F), 36f, Offset.Zero)
            drawCircle(Color(0xFFF980A4), 33f, Offset.Zero)
            ring(12) { drawCircle(Color(0xFFFFF7CA), 5f, Offset(0f, 26f)) }
            ring(3) {
                drawCircle(Color(0xFFBE1F20), 8f, Offset(0f, 8.5f))
                drawCircle(Color(0xFFFF7C68), 3f, Offset(-2f, 6f))
            }
        }
        TableSetting.COOKIE -> {
            drawCircle(Color(0xFF97501E), 36f, Offset.Zero)
            drawCircle(Color(0xFFECAB57), 33f, Offset.Zero)
            drawCircle(Color(0xFF713320), 5f, Offset(-4f, 2f))
            ring(8) { drawCircle(Color(0xFF5F2714), 4.5f, Offset(0f, 17f + it % 3 * 4f)) }
        }
    }
}

private fun DrawScope.drawBread() {
    drawCircle(Color(0x444F220F), 36f, Offset(0f, 1.5f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE697), Color(0xFFF5AF3D),
        Color(0xFFCE6720), Color(0xFF82350C)), Offset(-8f, -10f), 46f), 35.5f, Offset.Zero)
    drawCircle(Color(0xFF97471A), 35.5f, Offset.Zero, style = Stroke(1.3f))
    rotate(-28f, Offset.Zero) {
        for (y in listOf(-15f, 0f, 15f)) {
            val radius = if (y == 0f) 23f else 19f
            for ((color, dy) in listOf(Color(0xFFAC4A11) to 0f, Color(0xFFFFE6A4) to 2.8f)) {
                drawArc(color, 196f, 148f, false, Offset(-radius, y - 5f + dy),
                    Size(radius * 2, 12f), style = Stroke(4f, cap = StrokeCap.Round))
            }
        }
    }
    ring(18) { drawOval(Color(0xFFFFE7A7), Offset(-1f, -31f + it % 3), Size(1.7f, 3.3f)) }
}
