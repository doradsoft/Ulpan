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
    model: TraceLetter,
    dashSpacing: Float?,
    accepted: List<List<Offset>>,
    drawing: List<Offset>,
    mistake: List<Offset>,
    opacity: Float,
    demo: Float?,
) {
    val unit = size.width / 100f
    withTransform({ scale(unit, unit, Offset.Zero) }) {
        val strokes = model.strokes
        val step = accepted.size
        val finished = step == strokes.size
        dashSpacing?.let { spacing ->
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

internal fun DrawScope.drawRules() {
    val unit = size.height / 100f
    for (y in listOf(5, 20, 50, 80, 95)) {
        val main = y == 20 || y == 80
        drawLine(if (main) Color(0xFF91BAD6) else Color(0xFFDCECF4),
            Offset(0f, y * unit), Offset(size.width, y * unit), unit * if (main) .65f else .38f)
    }
    val margin = size.width - 9 * unit
    drawLine(Color(0xFFF9BFB4), Offset(margin, 0f), Offset(margin, size.height), unit * .5f)
}

/** Show the child's ink at every scale, using the model only for strokes still to come. */
internal fun DrawScope.drawWordLetter(
    model: TraceLetter, accepted: List<List<Offset>>, drawing: List<Offset> = emptyList(),
    highlighted: Boolean = false,
) {
    val unit = minOf(size.width / 68f, size.height / 100f) * if (highlighted) 1.08f else 1f
    val complete = accepted.size == model.strokes.size
    withTransform({
        translate(center.x - 50f * unit, center.y - 50f * unit)
        scale(unit, unit, Offset.Zero)
    }) {
        for (i in accepted.size until model.strokes.size) {
            line(model.strokes[i], if (highlighted) Ink else Color(0xFF869DA5), if (highlighted) 7f else 5.4f)
        }
        for (path in accepted) line(path, if (complete) Teal else pen, 6f)
        line(drawing, pen, 6f)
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
