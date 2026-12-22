package com.doradsoft.ulpan.fractions

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Teal

internal fun DrawScope.drawBasket() {
    val u = 1.dp.toPx()
    val radius = CornerRadius(26 * u)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFE1A5), Color(0xFFFFF1CE))), cornerRadius = radius)
    val edge = Offset(5 * u, 5 * u)
    val inside = Size(size.width - 2 * edge.x, size.height - 2 * edge.y)
    fun rim(color: Color, style: Stroke) {
        drawRoundRect(color, edge, inside, CornerRadius(21 * u), style = style)
    }
    rim(Color(0xFF996033), Stroke(10 * u))
    rim(Color(0xFFE2A354), Stroke(8 * u))
    rim(Color(0xFFFFD78A), Stroke(7 * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9 * u, 6 * u))))
    rim(Color(0xFFFFE5AC), Stroke(2 * u))
}

private val rind = Color(0xFF941C38)
private val ruby = Brush.radialGradient(
    listOf(Color(0xFFFF9272), Color(0xFFF14748), Color(0xFFC11A40), Color(0xFF811530)),
    center = Offset(-14f, -12f), radius = 53f,
)
private val pomegranate = Path().apply {
    moveTo(0f, -24f)
    cubicTo(18f, -29f, 34f, -16f, 34f, 4f)
    cubicTo(34f, 26f, 21f, 35f, 4f, 36f)
    cubicTo(-16f, 39f, -34f, 28f, -34f, 6f)
    cubicTo(-34f, -16f, -18f, -29f, 0f, -24f)
    close()
}
private val crown = Path().apply {
    moveTo(-8f, -21f)
    lineTo(-14f, -39f)
    lineTo(-5f, -33f)
    lineTo(0f, -44f)
    lineTo(6f, -33f)
    lineTo(14f, -40f)
    lineTo(8f, -21f)
    close()
}
private val leaf = Path().apply {
    moveTo(8f, -22f)
    cubicTo(11f, -36f, 23f, -37f, 33f, -32f)
    cubicTo(25f, -29f, 22f, -15f, 8f, -22f)
    close()
}

@Composable
internal fun BasketFruit(index: Int, chosen: Boolean, seed: Int = 0, modifier: Modifier) {
    Canvas(modifier) {
        val scale = size.minDimension / 100f
        val hash = ((seed * 31) xor (index * 1103515245 + 12345)) and 0x7FFFFFFF
        val tilt = (hash % 23 - 11).toFloat()
        val mirror = if ((hash / 23) % 2 == 0) 1f else -1f
        withTransform({
            translate(center.x, center.y)
            scale(scale, scale, Offset.Zero)
        }) {
            if (chosen) {
                drawCircle(Color(0xFFE1FAEF), 47f, Offset.Zero)
                drawCircle(Teal, 46f, Offset.Zero, style = Stroke(4f))
            }
            drawOval(Color(0x353B1617), Offset(-29f, 25f), Size(62f, 16f))
            withTransform({
                rotate(tilt, Offset.Zero)
                scale(mirror, 1f, Offset.Zero)
            }) {
                drawPath(leaf, Color(0xFF458248))
                drawLine(Color(0xFFC9DB76), Offset(9f, -23f), Offset(24f, -30f), 1.7f, StrokeCap.Round)
                drawPath(crown, Color(0xFFE13C3C))
                drawPath(crown, rind, style = Stroke(2f, join = StrokeJoin.Round))
                drawPath(pomegranate, ruby)
                drawPath(pomegranate, rind, style = Stroke(1.7f))
                drawOval(Color(0x90FFF6C5), Offset(-22f, -15f), Size(12f, 7f))
                drawCircle(Color(0xBFFFF4CB), 2.6f, Offset(-24f, -4f))
                drawArc(Color(0x50FF9984), 30f, 104f, false, Offset(-26f, -16f), Size(52f, 46f),
                    style = Stroke(2f, cap = StrokeCap.Round))
                for (i in 0..7) {
                    drawCircle(Color(0x90FFE390), 1.2f, Offset(-20f + (i * 13 % 29), 9f + (i * 7 % 13)))
                }
            }
            if (chosen) {
                val badge = Offset(26f, 22f)
                drawCircle(Color.White, 16f, badge)
                drawCircle(Teal, 14f, badge)
                drawLine(Color.White, Offset(19f, 22f), Offset(24f, 27f), 4f, StrokeCap.Round)
                drawLine(Color.White, Offset(24f, 27f), Offset(33f, 17f), 4f, StrokeCap.Round)
            }
        }
    }
}
