package com.doradsoft.ulpan.tour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.doradsoft.ulpan.Paper
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.gates.Gate
import kotlin.math.atan2

// Approximate gate positions traced on Avraham Graicer’s photograph in a 1180 × 724 frame.
// Each section begins at its gate and follows the wall clockwise up to the next gate.
private fun points(vararg xy: Int) = xy.indices.step(2).map { Offset(xy[it].toFloat(), xy[it + 1].toFloat()) }

private val wall = linkedMapOf(
    Gate.JAFFA to points(218,379, 195,366, 160,344, 171,336),
    Gate.NEW to points(215,322, 309,317, 374,311, 429,305),
    Gate.DAMASCUS to points(471,299, 508,288, 553,287, 584,281),
    Gate.FLOWERS to points(637,280, 723,278, 785,273),
    Gate.LIONS to points(802,307),
    Gate.MERCY to points(826,353, 877,431, 838,458, 781,465, 716,464),
    Gate.DUNG to points(635,466, 587,459, 553,470, 492,471, 476,500, 321,498),
    Gate.ZION to points(237,493, 155,484, 89,484, 135,456, 156,432, 197,393),
)

private fun line(points: List<Offset>) = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (i in 1..points.lastIndex) lineTo(points[i].x, points[i].y)
}

private class Leg(from: Gate, to: Gate, clockwise: Boolean) {
    val path = line(
        if (clockwise) wall.getValue(from) + wall.getValue(to).first()
        else (wall.getValue(to) + wall.getValue(from).first()).asReversed()
    )
    val measure = PathMeasure().apply { setPath(path, false) }
}

private val routeStroke = Stroke(8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val futureStroke = Stroke(6f, cap = StrokeCap.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 11f)))
private val pin = Color(0xFFC63620)

// Keep hit testing in the same unmirrored frame as the drawing, including any letterboxing.
private class MapFrame(size: Size) {
    val scale = minOf(size.width / 898f, size.height / 348f)
    val origin = Offset(size.width / 2 - 483f * scale, size.height / 2 - 381f * scale)

    fun gateAt(point: Offset, minRadius: Float): Gate? {
        fun distance(gate: Gate) = (origin + wall.getValue(gate).first() * scale - point).getDistance()
        val closest = wall.keys.minBy { distance(it) }
        return closest.takeIf { distance(it) <= maxOf(minRadius, 19f * scale) }
    }
}

@Composable
internal fun TourMap(
    tour: Tour,
    progress: Float,
    modifier: Modifier = Modifier,
    onGate: (Gate) -> Unit = {},
    onBackground: (() -> Unit)? = null,
) {
    val route = tour.route
    val legs = remember(route) { route.zipWithNext { from, to -> Leg(from, to, tour.clockwise) } }
    val photo = ImageBitmap.imageResource(R.drawable.jerusalem_walls)
    val selectGate by rememberUpdatedState(onGate)
    val backgroundTap by rememberUpdatedState(onBackground)
    val interactive = modifier.semantics {
        contentDescription = "מפת המסלול"
        customActions = route.mapIndexed { index, gate ->
            val status = if (gate in tour.completed) "הושלמה" else "טרם הושלמה"
            val current = if (index == tour.index) ", התחנה הנוכחית" else ""
            CustomAccessibilityAction("מעבר לתחנה ${index + 1}, $status$current") {
                selectGate(gate)
                true
            }
        }
    }.pointerInput(route) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            val up = waitForUpOrCancellation() ?: return@awaitEachGesture
            up.consume()
            if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
            val radius = if (down.type == PointerType.Mouse) 11.dp else 20.dp
            val gate = MapFrame(size.toSize()).gateAt(down.position, radius.toPx())
            if (gate == null) backgroundTap?.invoke() else selectGate(gate)
        }
    }
    Canvas(interactive) {
        drawRect(Color(0xFFFAF0D8))
        val frame = MapFrame(size)
        val compact = frame.scale * 898f < 445.dp.toPx()
        withTransform({
            translate(frame.origin.x, frame.origin.y)
            scale(frame.scale, frame.scale, pivot = Offset.Zero)
        }) {
            drawImage(photo, dstSize = IntSize(1180, 724))
            drawRect(Color(0x280F211C), size = Size(1180f, 724f))
            val fraction = progress.coerceIn(0f, 1f)
            val moving = tour.index > 0 && tour.walkingFrom == route[tour.index - 1] && fraction < 1f
            val next = if (moving) tour.index - 1 else tour.index
            // At rest face the outgoing section, except at the last stop, where we face forward
            // along the section just travelled. The leg's own geometry includes travel direction.
            val active = legs[minOf(next, legs.lastIndex)].measure
            val distance = when {
                moving -> active.length * fraction
                next == route.lastIndex -> active.length
                else -> 0f
            }
            val position = active.getPosition(distance)
            for ((i, leg) in legs.withIndex()) {
                val walked = i in tour.walked && !(moving && i == next)
                drawPath(leg.path, Color(0xBC142D28), style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(leg.path, if (walked) Color(0xFF6DEBC4) else Paper, style = if (walked) routeStroke else futureStroke)
                if (moving && i == next) {
                    val travelled = Path()
                    leg.measure.getSegment(0f, distance, travelled)
                    drawPath(travelled, Color(0xFF6DEBC4), style = routeStroke)
                }
            }
            val pinRadius = if (compact) 22f else 18f
            val radius = if (compact) 18f else 14f
            for (gate in route) {
                val point = wall.getValue(gate).first()
                if ((point - position).getDistance() < radius + pinRadius + 3f) continue
                drawCircle(Paper, radius + 3f, point)
                if (gate in tour.completed) {
                    drawCircle(Teal, radius, point)
                    drawCheck(point, radius)
                } else {
                    drawCircle(Color(0xFF623C0A), radius, point)
                    drawCircle(Color(0xFFFFDE87), radius * 0.62f, point)
                }
            }
            // Sample the wall on both sides of the pin so tiny stone notches don't make it spin.
            val before = active.getPosition((distance - 32f).coerceAtLeast(0f))
            val after = active.getPosition((distance + 32f).coerceAtMost(active.length))
            drawPin(position, after - before, pinRadius)
            if (!moving && tour.gate in tour.completed) drawCheck(position, pinRadius)
        }
    }
}

private fun DrawScope.drawCheck(point: Offset, radius: Float) {
    val check = Path().apply {
        moveTo(point.x - radius * 0.52f, point.y)
        lineTo(point.x - radius * 0.15f, point.y + radius * 0.37f)
        lineTo(point.x + radius * 0.53f, point.y - radius * 0.39f)
    }
    drawPath(check, Paper, style = Stroke(radius * 0.27f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawPin(position: Offset, direction: Offset, radius: Float) {
    // Keep the circular marker and its short tip together as a single silhouette.
    val marker = Path().apply {
        arcTo(Rect(position, radius), 38f, 284f, true)
        lineTo(position.x + 1.68f * radius, position.y)
        close()
    }
    val angle = Math.toDegrees(atan2(direction.y, direction.x).toDouble()).toFloat()
    rotate(angle, position) {
        drawPath(marker, Paper, style = Stroke(7f, join = StrokeJoin.Round))
        drawPath(marker, pin)
    }
}
