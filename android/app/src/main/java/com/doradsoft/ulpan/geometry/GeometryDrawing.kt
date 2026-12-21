package com.doradsoft.ulpan.geometry

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal
import kotlin.math.abs

private val amber = Color(0xFFFFBF56)
private val copper = Color(0xFFBD4B0E)
private val blue = Color(0xFF375AA6)

/** Uniform scaling keeps lengths comparable and preserves every angle after rotation. */
private fun DrawScope.fit(points: List<Offset>): List<Offset> {
    val low = Offset(points.minOf { it.x }, points.minOf { it.y })
    val high = Offset(points.maxOf { it.x }, points.maxOf { it.y })
    val span = high - low
    val scale = minOf(size.width / span.x, size.height / span.y) * .86f
    return points.map { center + (it - (low + high) / 2f) * scale }
}

private fun DrawScope.wedge(
    angle: Sector, radius: Float, fill: Color = amber, edge: Color = copper, outlineOnly: Boolean = false,
) {
    val point = angle.center
    val frame = point - Offset(radius, radius)
    val bounds = Size(radius * 2, radius * 2)
    if (abs(angle.sweep - 90f) < .01f) {
        val a = direction(angle.start) * (radius * .76f)
        val b = direction(angle.start + angle.sweep) * (radius * .76f)
        val square = Path().apply {
            moveTo(point.x, point.y)
            for (corner in listOf(point + a, point + a + b, point + b)) lineTo(corner.x, corner.y)
            close()
        }
        if (!outlineOnly) drawPath(square, fill)
        drawPath(square, edge, style = Stroke(radius * if (outlineOnly) .07f else .13f))
    } else {
        drawArc(fill, angle.start, angle.sweep, true, frame, bounds)
        drawArc(edge, angle.start, angle.sweep, false, frame, bounds, style = Stroke(radius * .11f))
    }
}

private fun DrawScope.drawTriangle(triangle: Triangle) {
    val points = fit(triangle.vertices)
    val outline = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (vertex in points.drop(1)) lineTo(vertex.x, vertex.y)
        close()
    }
    val pen = size.minDimension * .032f
    drawPath(outline, Brush.verticalGradient(listOf(Color(0xFFDDF6F4), Color(0xFF9CD9CE))))
    if (triangle.angleMark != AngleMark.NONE) {
        val first = points[1] - points[0]
        val last = points[2] - points[0]
        val sweep = (last.heading() - first.heading() + 360f) % 360f
        val radius = minOf(first.getDistance(), last.getDistance()) * .32f
        val square = triangle.angleMark == AngleMark.RIGHT_SQUARE
        wedge(Sector(points[0], first.heading(), sweep), radius,
            edge = if (square) Teal else copper, outlineOnly = square)
    }
    drawPath(outline, Teal, style = Stroke(pen, join = StrokeJoin.Round))
    val (a, b, c) = points
    for ((p, q) in listOf(a to b, a to c, b to c).take(triangle.equalSides)) {
        val midpoint = (p + q) / 2f
        val normal = direction((q - p).heading() + 90f) * (pen * 1.95f)
        drawLine(Color.White, midpoint - normal, midpoint + normal, pen * 1.9f, StrokeCap.Round)
        drawLine(blue, midpoint - normal, midpoint + normal, pen, StrokeCap.Round)
    }
    for (point in points) drawCircle(Ink, pen * .8f, point)
}

private fun DrawScope.drawRays(angle: RayAngle) {
    val start = angle.turn - angle.degrees
    val points = listOf(Offset.Zero, direction(start), direction(angle.turn))
    val ruler = if (angle.graduated) (0..180 step 30).map { direction(-it.toFloat()) } else emptyList()
    val (origin, first, last) = fit(points + ruler)
    val length = (first - origin).getDistance()
    val pen = size.minDimension * .034f
    if (angle.graduated) {
        val radius = length * .92f
        drawArc(Color(0xFF92B0B3), 180f, 180f, false,
            origin - Offset(radius, radius), Size(radius * 2, radius * 2), style = Stroke(pen * .6f))
        for (unit in ruler) {
            drawLine(blue, origin + unit * (radius * .86f), origin + unit * radius, pen * .8f, StrokeCap.Round)
        }
    }
    wedge(Sector(origin, start, angle.degrees.toFloat()), length * .37f)
    for (end in listOf(first, last)) {
        drawLine(Teal, origin, end, pen, StrokeCap.Round)
        val backwards = (origin - end).heading()
        for (side in listOf(-28f, 28f)) {
            drawLine(Teal, end, end + direction(backwards + side) * (length * .13f), pen, StrokeCap.Round)
        }
    }
    drawCircle(Ink, pen, origin)
}

internal const val GRID = 320f

internal fun DrawScope.drawCrossings(
    lines: Crossings, other: Int?, interactive: Boolean = false, correct: Boolean = false,
) {
    val unit = size.minDimension / GRID
    val pen = unit * if (interactive) 2.8f else 8f
    fun point(p: Offset) = center + p * unit
    lines.sectors.forEachIndexed { index, sector ->
        val highlighted = index == lines.reference || index == other
        if (!interactive && !highlighted) return@forEachIndexed
        val solved = correct && index == other
        wedge(sector.copy(center = point(sector.center)), unit * if (interactive) 62f else 47f,
            fill = when {
                solved -> Color(0xFFA5E3CD)
                highlighted -> amber
                else -> Color(0xFFE2EFF9)
            },
            edge = when {
                solved -> Teal
                highlighted -> copper
                else -> Color(0xFFC3DCEC)
            })
    }
    for ((start, end) in lines.parallels) {
        drawLine(Teal, point(start), point(end), pen, StrokeCap.Round)
        val tip = point(end) - direction(lines.turn) * (unit * 21f)
        for (side in listOf(140f, 220f)) {
            drawLine(Teal, tip, tip + direction(lines.turn + side) * (unit * 13f), pen, StrokeCap.Round)
        }
    }
    val (start, end) = lines.transversal
    drawLine(blue, point(start), point(end), pen, StrokeCap.Round)
}

internal fun DrawScope.drawDiagram(diagram: Diagram) = when (diagram) {
    is Triangle -> drawTriangle(diagram)
    is RayAngle -> drawRays(diagram)
    is PairDiagram -> drawCrossings(diagram.lines, diagram.relation.partner(diagram.lines.reference))
}
