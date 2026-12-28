package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val pathGold = Color(0xFFFFD161)
private val pathNavy = Color(0xFF061E31)

internal fun DrawScope.drawColorPaths(round: ColorPathsRound, layout: PipeLayout) {
    val u = layout.unit
    val gaps = round.gaps
    val guide = round.guide
    val lines = round.lines
    for (cell in round.grid.cells) {
        val bounds = layout.cell(cell).deflate(.027f * u)
        val hole = cell in gaps
        val color = when {
            hole -> Color(0xFF67522E)
            (cell / layout.side + cell % layout.side) % 2 == 0 -> Color(0xFF285064)
            else -> Color(0xFF21465C)
        }
        drawRoundRect(color, bounds.topLeft, bounds.size, CornerRadius(.11f * u))
        if (hole) {
            drawRoundRect(pathGold, bounds.topLeft, bounds.size, CornerRadius(.11f * u), style = Stroke(.033f * u))
            drawCircle(pathGold, .113f * u, bounds.center, style = Stroke(.039f * u))
        } else drawCircle(Color(0xFF487081), .036f * u, bounds.center)
    }
    fun pipe(route: List<Int>): Path = Path().apply {
        val points = route.map { layout.cell(it).center }
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.lastIndex) {
            val bend = points[i]
            val before = bend + (points[i - 1] - bend) * .28f
            val after = bend + (points[i + 1] - bend) * .28f
            lineTo(before.x, before.y)
            quadraticTo(bend.x, bend.y, after.x, after.y)
        }
        lineTo(points.last().x, points.last().y)
    }
    fun stroke(w: Float) = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    for ((id, route) in lines.routes.withIndex()) {
        if (route.size < 2) continue
        val path = pipe(route)
        val shade = round.marks[id].color
        val opacity = if (guide == null) 1f else .32f
        drawPath(path, pathNavy, opacity, stroke(.385f))
        drawPath(path, shade, opacity, stroke(.301f))
        translate(top = -.058f * u) {
            drawPath(path, Color.White, .22f * opacity, stroke(.07f))
        }
    }
    if (guide != null) {
        val route = pipe(round.grid.example[guide])
        drawPath(route, pathNavy, style = stroke(.38f))
        drawPath(route, round.marks[guide].color, style = stroke(.29f))
        drawPath(route, Color.White, style = Stroke(.075f * u, cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(.112f * u, .19f * u))))
    }
    for ((id, example) in round.grid.example.withIndex()) {
        val mark = round.marks[id]
        val selected = id == (guide ?: lines.active)
        for (end in listOf(example.first(), example.last())) {
            val center = layout.cell(end).center
            if (selected) drawCircle(pathGold, .435f * u, center, style = Stroke(.037f * u))
            drawCircle(pathNavy, .367f * u, center + Offset(0f, .032f * u))
            drawCircle(lerp(mark.color, Color.White, .48f), .363f * u, center)
            val paint = Brush.linearGradient(
                listOf(lerp(mark.color, Color.White, .18f), mark.color, lerp(mark.color, pathNavy, .33f)),
                center - Offset(.1f, .34f) * u, center + Offset(.1f, .34f) * u)
            drawCircle(paint, .327f * u, center)
            drawMark(mark, center, .185f * u)
        }
        val route = lines.routes[id]
        if (route.size > 1 && !round.grid.connected(id, route)) {
            val tip = layout.cell(route.last()).center
            drawCircle(mark.color, .191f * u, tip)
            drawCircle(Color.White, .104f * u, tip)
        }
    }
}

private fun DrawScope.drawMark(mark: PipeMark, at: Offset, radius: Float) {
    if (mark == PipeMark.PLUS) {
        val arm = Offset(radius, 0f)
        val leg = Offset(0f, radius)
        drawLine(Color.White, at - arm, at + arm, .59f * radius, StrokeCap.Round)
        drawLine(Color.White, at - leg, at + leg, .59f * radius, StrokeCap.Round)
        return
    }
    val points = when (mark) {
        PipeMark.TRIANGLE -> 3
        PipeMark.STAR -> 10
        else -> 4
    }
    val shape = Path()
    for (i in 0 until points) {
        val angle = 2 * PI * i / points - if (mark == PipeMark.SQUARE) PI / 4 else PI / 2
        val r = radius * if (mark == PipeMark.STAR && i % 2 == 1) .53f else 1.11f
        val p = at + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * r
        if (i == 0) shape.moveTo(p.x, p.y) else shape.lineTo(p.x, p.y)
    }
    shape.close()
    drawPath(shape, Color.White)
}
