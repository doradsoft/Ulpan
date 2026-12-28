package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Teal

private val amber = Color(0xFFE29A08)
private val missed = Color(0xFFC24134)

internal fun DrawScope.drawBlockStage(round: BlockModelsRound, layout: BlockLayout, solved: Boolean, drag: BlockDrag?) {
    val guide = round.guide
    val model = layout.sample
    val board = layout.board
    val unit = layout.tile
    fun panel(rect: Rect, fill: Color, edge: Color, border: Float) {
        val radius = CornerRadius(minOf(rect.width * .19f, 14.dp.toPx()))
        drawRoundRect(edge, rect.topLeft + Offset(0f, 2.dp.toPx()), rect.size, radius)
        drawRoundRect(fill, rect.topLeft, rect.size, radius)
        drawRoundRect(edge, rect.topLeft, rect.size, radius, style = Stroke(border))
    }

    panel(model.inflate(6.dp.toPx()), Color.White, Color(0xFFCFBB9A), 1.dp.toPx())
    panel(board.inflate(6.dp.toPx()), Color(0xFFEBF5F1), Teal, 1.6.dp.toPx())
    for (cell in round.colors.keys) {
        val area = layout.cellRect(cell)
        drawRect(Color(0xFFC5DCD4), area.topLeft, area.size, style = Stroke(1.dp.toPx()))
        drawCircle(Color(0xFFBCD6CD), unit * .048f, area.center)
    }
    round.blocks.forEachIndexed { index, block ->
        val color = block.shade.fill
        drawPolyomino(block.target, model.topLeft, model.width / round.side, color)
        if (solved || index in round.placed) drawPolyomino(block.target, board.topLeft, unit, color)
        else if (guide == index) drawPolyomino(block.target, board.topLeft, unit, color, .36f, amber)
    }

    round.tray.forEachIndexed { index, id ->
        val slot = layout.slots[index]
        val placed = solved || id in round.placed
        val selected = (drag?.id ?: round.chosen) == id
        val edge = when {
            placed -> Color(0xFFA3C8B5)
            id == guide -> amber
            selected -> Teal
            else -> Color(0xFFDACDB6)
        }
        val fill = when {
            placed || selected -> Color(0xFFE0F3EB)
            id == guide -> Color(0xFFFFF1C7)
            else -> Color.White
        }
        panel(slot.deflate(2.dp.toPx()), fill, edge, (if (selected || guide == id) 3.dp else 1.dp).toPx())
        if (placed) {
            val arm = slot.width * .16f
            val middle = slot.center + Offset(-.3f, .7f) * arm
            drawLine(Teal, slot.center + Offset(-arm, 0f), middle, arm * .28f, StrokeCap.Round)
            drawLine(Teal, middle, slot.center + Offset(arm, -.7f * arm), arm * .28f, StrokeCap.Round)
        } else {
            val shape = round.shapes[id]
            val icon = BlockIcon(slot, shape)
            drawPolyomino(shape, icon.origin, icon.unit, round.blocks[id].shade.fill, if (drag?.id == id) .25f else 1f)
        }
    }
    if (solved) return
    round.miss?.let { cell ->
        val rect = layout.cellRect(cell)
        val thickness = rect.width * .08f
        drawRect(missed, rect.topLeft, rect.size, style = Stroke(thickness))
        val at = rect.deflate(rect.width * .3f)
        drawLine(missed, at.topLeft, at.bottomRight, thickness, StrokeCap.Round)
        drawLine(missed, at.topRight, at.bottomLeft, thickness, StrokeCap.Round)
    }
    if (drag == null) return
    val id = drag.id
    val color = round.blocks[id].shade.fill
    val over = layout.cellAt(drag.at)
    if (over == null) {
        val ghost = minOf(unit, layout.slots.first().width * .35f)
        val origin = drag.at - Offset(drag.handle.x + .5f, drag.handle.y + .5f) * ghost
        drawPolyomino(round.shapes[id], origin, ghost, color, .9f)
    } else {
        val preview = round.footprint(id, over, drag.handle)
        val correct = round.fits(id, preview)
        drawPolyomino(preview, board.topLeft, unit, color, if (correct) .92f else .6f, if (correct) Teal else missed)
    }
}

/** Draw one outer contour around the piece, leaving faint seams between its own cells. */
private fun DrawScope.drawPolyomino(
    cells: Set<IntOffset>, origin: Offset, unit: Float, fill: Color, opacity: Float = 1f, outline: Color? = null,
) {
    val border = outline ?: lerp(fill, Color.Black, .32f)
    val stroke = unit * if (outline != null) .09f else .06f
    fun corner(cell: IntOffset) = origin + Offset(cell.x * unit, cell.y * unit)
    for (cell in cells) {
        val start = corner(cell)
        drawRect(fill, start, Size(unit, unit), alpha = opacity)
        drawRect(border, start, Size(unit, unit), alpha = opacity * .32f, style = Stroke(unit * .026f))
        val center = start + Offset(unit, unit) * .5f
        drawCircle(border, unit * .12f, center + Offset(0f, unit * .025f), alpha = opacity * .5f)
        drawCircle(lerp(fill, Color.White, .32f), unit * .12f, center, alpha = opacity)
    }
    for (cell in cells) {
        val area = Rect(corner(cell), Size(unit, unit))
        fun edge(dx: Int, dy: Int, a: Offset, b: Offset) {
            if (cell + IntOffset(dx, dy) !in cells) drawLine(border, a, b, stroke, StrokeCap.Square,
                alpha = if (outline == null) opacity else 1f)
        }
        edge(-1, 0, area.topLeft, area.bottomLeft)
        edge(1, 0, area.topRight, area.bottomRight)
        edge(0, -1, area.topLeft, area.topRight)
        edge(0, 1, area.bottomLeft, area.bottomRight)
    }
}
