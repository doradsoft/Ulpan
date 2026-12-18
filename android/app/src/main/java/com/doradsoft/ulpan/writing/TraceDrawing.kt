package com.doradsoft.ulpan.writing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal

private val pen = Color(0xFF245EAE)
private val amber = Color(0xFFD85914)

internal fun DrawScope.drawExample(model: TraceLetter, step: Int) {
    val unit = size.width / 100f
    withTransform({ scale(unit, unit, Offset.Zero) }) {
        for (y in listOf(20f, 80f)) drawLine(Color(0xFFD9B976), Offset(5f, y), Offset(95f, y), 1.6f)
        model.strokes.forEachIndexed { i, path ->
            line(path, if (i == step) pen else Ink, 8f)
        }
    }
}

internal fun DrawScope.drawNotebook(
    round: TraceRound,
    accepted: List<List<Offset>>,
    drawing: List<Offset>,
    mistake: List<Offset>,
    opacity: Float,
    demo: Float?,
) {
    val unit = size.width / 100f
    withTransform({ scale(unit, unit, Offset.Zero) }) {
        val rule = Color(0xFF91BAD6)
        for (y in listOf(5f, 20f, 50f, 80f, 95f)) {
            val main = y == 20f || y == 80f
            drawLine(if (main) rule else Color(0xFFDCECF4), Offset(0f, y), Offset(100f, y), if (main) .65f else .38f)
        }
        drawLine(Color(0xFFF9BFB4), Offset(91f, 0f), Offset(91f, 100f), .5f)
        val strokes = round.model.strokes
        val step = accepted.size
        val finished = step == strokes.size
        round.dashSpacing?.let { spacing ->
            val dashes = PathEffect.dashPathEffect(floatArrayOf(2.3f, spacing - 2.3f))
            for (i in step until strokes.size) {
                line(strokes[i], if (i == step) Teal else Color(0xFF97C3BB), 2.1f, dashes)
            }
        }
        for (path in accepted) line(path, if (finished) Teal else pen, 4f)
        if (!finished) {
            val current = strokes[step]
            if (demo != null) {
                val sample = sampleStroke(current)
                val head = (demo * sample.lastIndex).toInt()
                line(sample.take(head + 1), amber, 3f)
                dot(sample[head])
            } else {
                arrow(current)
                dot(current.first())
            }
        }
        line(mistake, Color(0xFFCD3622).copy(alpha = opacity), 4f)
        line(drawing, pen, 4f)
    }
}

private fun DrawScope.line(points: List<Offset>, color: Color, width: Float, effect: PathEffect? = null) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color, width / 2, points.first())
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect))
}

private fun DrawScope.dot(point: Offset) {
    drawCircle(Color.White, 4.6f, point)
    drawCircle(amber, 3.8f, point)
    drawCircle(Color(0xFFFFDC71), 2.4f, point)
}

private fun DrawScope.arrow(path: List<Offset>) {
    val sample = sampleStroke(path)
    // Follow the initial hook of letters like ו and י. Orient the head along its final tangent.
    val tip = sample.indexOfFirst { (it - sample.first()).getDistance() >= 13f }
    val shaft = sample.subList(0, tip + 1)
    val end = shaft.last()
    val delta = end - shaft.last { (it - end).getDistance() >= 5f }
    val direction = delta / delta.getDistance()
    val wing = Offset(-direction.y, direction.x) * 3f
    val base = end - direction * 3.8f
    val head = listOf(base + wing, end, base - wing)
    line(shaft, Color.White, 3.8f)
    line(head, Color.White, 3.8f)
    line(shaft, amber, 2.25f)
    line(head, amber, 2.25f)
}
