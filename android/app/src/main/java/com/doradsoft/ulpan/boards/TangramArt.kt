package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Teal

private val paints = listOf(Color(0xFFFCD462), Color(0xFFE66C4A), Color(0xFF71D3B1), Color(0xFF9483CC),
    Color(0xFFF090AF), Color(0xFF47A9CA), Color(0xFFFFB33B))
private val shadow = Color(0xFF25394B)
private val wrong = Color(0xFFB52627)

private fun TanPolygon.path(origin: Offset, unit: Float) = Path().apply {
    for ((index, vertex) in vertices.withIndex()) {
        val point = origin + vertex.point() * unit
        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    close()
}

private fun DrawScope.drawTan(polygon: TanPolygon, origin: Offset, unit: Float, color: Color,
                              edge: Color = shadow, opacity: Float = 1f, highlighted: Boolean = false) {
    val path = polygon.path(origin, unit)
    val gradient = Brush.linearGradient(listOf(lerp(color, Color.White, .2f), color),
        origin, origin + Offset(polygon.width * unit, polygon.height * unit))
    drawPath(path, gradient, alpha = opacity)
    drawPath(path, edge, alpha = if (highlighted) 1f else opacity,
        style = Stroke((if (highlighted) 3.dp else 1.2.dp).toPx(), join = StrokeJoin.Round))
}

internal fun DrawScope.drawTangram(
    game: TangramRound, layout: TangramLayout, solved: Boolean, drag: TanDrag?, focused: TanMove?,
) {
    val board = layout.board
    val unit = layout.unit
    val panel = layout.panel.deflate(2.dp.toPx())
    val corner = CornerRadius(22.dp.toPx())
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF1FAF7), Color(0xFFD5ECE7))),
        panel.topLeft, panel.size, corner)
    drawRoundRect(Color(0xFF97C9BC), panel.topLeft, panel.size, corner, style = Stroke(1.5.dp.toPx()))
    for (x in 0..game.target.outline.width) for (y in 0..game.target.outline.height) {
        drawCircle(Color(0xFF94BEB7), 1.75.dp.toPx(), board.topLeft + Offset(x * unit, y * unit))
    }
    // A single path hides the internal grid right up to the edge of the silhouette.
    val silhouette = game.target.outline.path(board.topLeft, unit)
    drawPath(silhouette, shadow)
    drawPath(silhouette, Color(0xFF15293B), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
    val poses = if (solved && game.count < 7) game.target.example else game.poses
    for ((id, pose) in poses.withIndex()) {
        val at = pose.origin ?: continue
        val selected = id == game.chosen
        drawTan(game.kit.form(id, pose.orientation), board.topLeft + at.point() * unit, unit, paints[id],
            edge = if (selected) Color.White else shadow, opacity = if (drag?.id == id) .2f else 1f,
            highlighted = selected)
    }
    if (!solved && game.hint.visible) {
        val seam = Stroke(2.dp.toPx(), join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx())))
        game.target.example.forEachIndexed { id, pose ->
            val path = game.kit.form(id, pose.orientation).path(board.topLeft + pose.origin!!.point() * unit, unit)
            drawPath(path, paints[id], alpha = .4f)
            drawPath(path, Color.White, style = seam)
        }
    }
    for ((slot, id) in game.tray.withIndex()) {
        val rect = layout.pockets[slot].deflate(2.dp.toPx())
        val selected = (drag?.id ?: game.chosen) == id
        val placed = poses[id].origin != null
        drawPocket(rect, selected, placed)
        val form = game.kit.form(id, poses[id].orientation)
        drawTan(form, layout.iconOrigin(slot, form), layout.iconUnit(form), paints[id],
            opacity = if (!selected && placed || drag?.id == id) .34f else 1f)
    }
    if (solved) return
    val move = when {
        drag == null -> game.miss ?: focused ?: return
        layout.panel.contains(drag.at) -> game.snap(drag.id, layout.grid(drag.at), drag.handle)
        else -> {
            val form = game.form(drag.id)
            val scale = minOf(unit, layout.iconUnit(form) * 1.4f)
            drawTan(form, drag.at - drag.handle * scale, scale, paints[drag.id], opacity = .9f)
            return
        }
    }
    val valid = game.legal(move)
    drawTan(game.form(move.id), board.topLeft + move.origin.point() * unit, unit, paints[move.id],
        edge = if (valid) Color.White else wrong, opacity = if (valid) .92f else .56f, highlighted = true)
}

private fun DrawScope.drawPocket(rect: Rect, selected: Boolean, placed: Boolean) {
    val radius = CornerRadius(minOf(rect.width * .18f, 16.dp.toPx()))
    val edge = if (selected) Teal else Color(0xFFCFD8CD)
    val fill = when {
        selected -> Color(0xFFCEEFE4)
        placed -> Color(0xFFF1F2E9)
        else -> Color.White
    }
    drawRoundRect(edge, rect.topLeft + Offset(0f, 2.dp.toPx()), rect.size, radius)
    drawRoundRect(fill, rect.topLeft, rect.size, radius)
    drawRoundRect(edge, rect.topLeft, rect.size, radius, style = Stroke((if (selected) 3.dp else 1.dp).toPx()))
    if (placed) {
        val center = rect.topLeft + Offset(12.dp.toPx(), 12.dp.toPx())
        val r = 5.dp.toPx()
        val bend = center + Offset(-.3f, .6f) * r
        drawLine(Teal, center + Offset(-r, 0f), bend, 2.dp.toPx(), StrokeCap.Round)
        drawLine(Teal, bend, center + Offset(r, -.65f * r), 2.dp.toPx(), StrokeCap.Round)
    }
}
