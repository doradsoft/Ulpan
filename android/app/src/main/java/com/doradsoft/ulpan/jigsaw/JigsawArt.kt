package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Teal
import kotlin.math.roundToInt

// Walk clockwise. Symmetric control points put each tab exactly in its neighbour's
// socket when the same curve is drawn backwards with the opposite outward normal.
private fun Edges.path(r: Rect) = Path().apply {
    val unit = minOf(r.width, r.height)
    fun edge(a: Offset, b: Offset, sign: Int) {
        if (sign != 0) {
            val axis = (b - a) * (unit / (b - a).getDistance())
            val normal = Offset(axis.y, -axis.x) * sign.toFloat()
            val mid = (a + b) / 2f
            fun at(x: Float, y: Float) = mid + axis * x + normal * y
            fun arc(c: Offset, d: Offset, end: Offset) = cubicTo(c.x, c.y, d.x, d.y, end.x, end.y)
            val start = at(-.19f, 0f)
            lineTo(start.x, start.y)
            arc(at(.015f, 0f), at(-.128f, .034f), at(-.128f, .113f))
            arc(at(-.128f, .278f), at(.128f, .278f), at(.128f, .113f))
            arc(at(.128f, .034f), at(-.015f, 0f), at(.19f, 0f))
        }
        lineTo(b.x, b.y)
    }
    moveTo(r.left, r.top)
    edge(r.topLeft, r.topRight, top)
    edge(r.topRight, r.bottomRight, right)
    edge(r.bottomRight, r.bottomLeft, bottom)
    edge(r.bottomLeft, r.topLeft, left)
    close()
}

internal class JigsawArt(private val round: JigsawRound, private val layout: JigsawLayout) {
    private val cuts = round.pieces.mapIndexed { i, edges -> edges.path(layout.places[i]) }
    private val board = layout.board
    private val origin = IntOffset(board.left.roundToInt(), board.top.roundToInt())
    private val extent = IntSize(board.width.roundToInt(), board.height.roundToInt())

    // Draw the painting at its final alignment, then move the clipped piece as a unit.
    // A tab therefore carries the exact pixels that complete the adjacent socket.
    private fun DrawScope.paint(image: ImageBitmap, opacity: Float = 1f) {
        drawImage(image, dstOffset = origin, dstSize = extent, alpha = opacity)
    }

    fun DrawScope.draw(
        image: ImageBitmap, placed: Int, selected: Int?, hint: Boolean, miss: Int?, drag: Drag?,
    ) {
        val cream = Color(0xFFFFF9E8)
        val rim = Color(0xFFC9A674)
        val tray = layout.tray
        val radius = CornerRadius(17.dp.toPx())
        drawRoundRect(Color(0xFFFFECC7), tray.topLeft, tray.size, radius)
        drawRoundRect(rim, tray.topLeft, tray.size, radius, style = Stroke(1.dp.toPx()))
        drawRect(Color(0xFFF0DDC0), board.topLeft, board.size)
        val guide = if (hint) .8f else round.guideOpacity
        if (guide > 0) paint(image, guide)
        val hover = drag?.let { layout.dropAt(it.at, it.id) }
        cuts.forEachIndexed { i, shape ->
            if (placed.hasPiece(i)) clipPath(shape) { paint(image) }
            drawPath(shape, Color(0x99745334), style = Stroke(2.dp.toPx()))
            drawPath(shape, cream.copy(alpha = .84f), style = Stroke(1.dp.toPx()))
        }
        drawRect(rim, board.topLeft, board.size, style = Stroke(2.dp.toPx()))
        fun mark(id: Int, color: Color) {
            drawPath(cuts[id], color.copy(alpha = .22f))
            drawPath(cuts[id], cream, style = Stroke(5.dp.toPx()))
            drawPath(cuts[id], color, style = Stroke(3.dp.toPx()))
        }
        if (hint && selected != null) mark(selected, Color(0xFFDF7200))
        if (miss != null) mark(miss, Color(0xFFB94725))
        if (hover != null && !placed.hasPiece(hover)) mark(hover, Teal)

        fun loose(id: Int, at: Offset, scale: Float) {
            val shape = cuts[id]
            val center = layout.places[id].center
            val unit = 1.dp.toPx() / scale
            withTransform({
                translate(at.x - center.x, at.y - center.y)
                scale(scale, scale, center)
            }) {
                translate(0f, 2.5f * unit) {
                    drawPath(shape, Color(0x705D3913))
                    drawPath(shape, Color(0x405D3913), style = Stroke(2f * unit))
                }
                clipPath(shape) { paint(image) }
                if (selected == id) drawPath(shape, Teal, style = Stroke(5f * unit))
                drawPath(shape, cream, style = Stroke(1.1f * unit))
            }
        }
        for ((index, id) in round.tray.withIndex()) {
            if (!placed.hasPiece(id) && drag?.id != id) loose(id, layout.pockets[index].center, layout.looseScale)
        }
        if (drag != null) loose(drag.id, drag.at, 1f)
    }
}
