package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal

internal val railColors = listOf(Color(0xFF83D1F6), Color(0xFFFFCA68), Color(0xFFBDA7F9))

internal fun DrawScope.triangleRails(layout: MagicLayout) {
    val u = layout.unit
    val corners = layout.corners
    val panel = Path().apply {
        moveTo(corners[0].x, corners[0].y)
        lineTo(corners[1].x, corners[1].y)
        lineTo(corners[2].x, corners[2].y)
        close()
    }
    drawPath(panel, Brush.linearGradient(listOf(Color(0xFFFFE9AB), Color(0xFFFFFAEE), Color(0xFFFFE4AB)),
        corners[0], layout.point(250f, 395f)))
    for (side in corners.indices) {
        val a = corners[side]
        val b = corners[(side + 1) % corners.size]
        val shade = railColors[side]
        drawLine(lerp(shade, Ink, .44f), a, b, 24 * u, StrokeCap.Round)
        drawLine(shade, a, b, 19 * u, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = .83f), a, b, 3.4f * u, StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * u, 14f * u)))
    }
    fun glint(x: Float, y: Float, width: Float) {
        val c = layout.point(x, y)
        val w = width * u
        val h = w * 1.27f
        val star = Path().apply {
            moveTo(c.x, c.y - h)
            quadraticTo(c.x - .07f * w, c.y - .12f * h, c.x - w, c.y)
            quadraticTo(c.x - .07f * w, c.y + .12f * h, c.x, c.y + h)
            quadraticTo(c.x + .07f * w, c.y + .12f * h, c.x + w, c.y)
            quadraticTo(c.x + .07f * w, c.y - .12f * h, c.x, c.y - h)
        }
        drawPath(star, Brush.linearGradient(listOf(Color(0xFFFFDB66), Color(0xFFE79D14)),
            c - Offset(w, h), c + Offset(w, h)))
    }
    glint(244f, 202f, 35f)
    glint(284f, 224f, 13f)
    glint(200f, 239f, 10f)
}

internal fun DrawScope.triangleCoin(active: Boolean, hint: Boolean) {
    val r = size.minDimension / 2
    val edge = if (hint) Color(0xFFFFA600) else if (active) Ink else Color(0xFF348B82)
    val fill = if (active) listOf(Color(0xFF318B83), Teal) else if (hint)
        listOf(Color(0xFFFFF5BF), Color(0xFFFFD253)) else listOf(Color.White, Color(0xFFC8ECE5))
    drawCircle(edge, r)
    drawCircle(Brush.linearGradient(fill, Offset.Zero, Offset(size.width, size.height)),
        r * .88f, center - Offset(0f, r * .032f))
    drawCircle(edge.copy(alpha = .49f), r * .74f, style = Stroke(.03f * r))
    drawCircle(Color.White.copy(alpha = .63f), r * .06f, center + Offset(-.56f, -.56f) * r)
}
