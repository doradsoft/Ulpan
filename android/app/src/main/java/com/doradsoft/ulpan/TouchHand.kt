package com.doradsoft.ulpan

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.delay

/**
 * Shows with a hand how something on the board is dragged. It goes away at the first touch, or after it was shown [TIMES] times.
 * A gesture that was shown and followed by a touch is not shown again in the same game. Keep in sync with SwiftUI.
 */
internal class Teacher {
    /** One gesture: its name, and the way of the finger on the screen. */
    internal class Demo(val gesture: String, val way: List<Offset>)
    private class Ask(val id: Any, val gesture: String, val way: () -> List<Offset>)

    /** The parts of the board that ask. */
    private val asks = mutableStateListOf<Ask>()
    private val taught = mutableStateListOf<String>()
    /** The highest part that has something new. The board itself comes before the cards below it. */
    internal val demo: Demo?
        get() = asks.filter { it.gesture !in taught }.map { Demo(it.gesture, it.way()) }.filter { it.way.size > 1 }.minByOrNull { it.way.first().y }
    internal var touches by mutableIntStateOf(0)
        private set
    /** Whether the demo of now was seen. */
    internal var seen = false
    /** How far the finger is on its way, from 0 to 1. */
    internal val step = Animatable(0f)

    /** The [way] may still move with the layout, and it is empty while it is not known. */
    internal fun ask(id: Any, gesture: String, way: () -> List<Offset>) {
        asks += Ask(id, gesture, way)
    }

    internal fun drop(id: Any) {
        asks.removeAll { it.id === id }
    }

    /** The player touched the board. A later gesture is taught only after it was seen, and it waits until the player rests. */
    internal fun touched() {
        demo?.let { if (seen || touches == 0) taught += it.gesture }
        touches++
    }

    /** Where the finger is on the screen while it presses. A board may let the thing itself follow it. */
    internal fun finger(gesture: String): Offset? = demo?.takeIf { it.gesture == gesture && step.value in PRESS }?.let { along(it.way, move()) }

    internal fun move() = ((step.value - 0.22f) / 0.58f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    internal companion object {
        const val TIMES = 3
        val PRESS = 0.17f..0.84f
    }
}

internal val LocalTeacher = compositionLocalOf<Teacher?> { null }

/** The way of a finger that shows the [gesture] on this part of the board, in its own pixels. */
internal fun Modifier.teaches(gesture: String, enabled: Boolean = true, way: (Size) -> List<Offset>): Modifier = composed {
    val teacher = LocalTeacher.current
    val latest by rememberUpdatedState(way)
    var area by remember { mutableStateOf(Rect.Zero) }
    DisposableEffect(teacher, gesture, enabled) {
        val id = Any()
        if (enabled) teacher?.ask(id, gesture) { if (area.isEmpty) emptyList() else latest(area.size).map { it + area.topLeft } }
        onDispose { teacher?.drop(id) }
    }
    Modifier.onGloballyPositioned { area = Rect(it.positionInRoot(), it.size.toSize()) }
}

/** The board of a round, with the hand above everything on it. */
@Composable
internal fun Taught(teacher: Teacher, modifier: Modifier, content: @Composable () -> Unit) {
    var corner by remember { mutableStateOf(Offset.Zero) }
    val gesture = teacher.demo?.gesture
    LaunchedEffect(gesture, teacher.touches) {
        teacher.step.snapTo(0f)
        teacher.seen = false
        if (gesture != null) {
            delay(if (teacher.touches == 0) 600 else 2500)
            teacher.seen = true
            repeat(Teacher.TIMES) {
                teacher.step.snapTo(0f)
                teacher.step.animateTo(1f, tween(2100, easing = LinearEasing))
                delay(250)
            }
            teacher.step.snapTo(0f)
        }
    }
    Box(modifier.onGloballyPositioned { corner = it.positionInRoot() }.pointerInput(teacher) {
        awaitPointerEventScope {
            while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) teacher.touched()
        }
    }) {
        CompositionLocalProvider(LocalTeacher provides teacher, content = content)
        Canvas(Modifier.fillMaxSize()) {
            val step = teacher.step.value
            val way = teacher.demo?.way ?: return@Canvas
            if (step <= 0f || step >= 1f) return@Canvas
            // It comes, presses, moves along its way and leaves.
            val alpha = minOf(step / 0.12f, (1 - step) / 0.12f, 1f)
            touchHand(along(way, teacher.move()) - corner, step in Teacher.PRESS, alpha)
        }
    }
}

/** The point at a part of the length of a broken line. */
internal fun along(way: List<Offset>, part: Float): Offset {
    var rest = way.zipWithNext { a, b -> (b - a).getDistance() }.sum() * part
    for ((a, b) in way.zipWithNext()) {
        val long = (b - a).getDistance()
        if (rest <= long && long > 0) return a + (b - a) * (rest / long)
        rest -= long
    }
    return way.last()
}

/** A white hand whose finger touches the screen at [tip]. */
private fun DrawScope.touchHand(tip: Offset, pressed: Boolean, alpha: Float) {
    val u = 1.dp.toPx()
    if (pressed) {
        drawCircle(Color(0xFFFFC23C), 21 * u, tip, alpha * 0.45f)
        drawCircle(Color.White, 21 * u, tip, alpha, Stroke(3 * u))
    }
    translate(tip.x, tip.y + if (pressed) 0f else -7 * u) {
        rotate(-22f, Offset.Zero) {
            val hand = Path().apply {
                fun part(left: Float, top: Float, right: Float, bottom: Float, round: Float) = addRoundRect(androidx.compose.ui.geometry.RoundRect(left * u, top * u, right * u, bottom * u, CornerRadius(round * u)))
                part(-7f, -5f, 7f, 44f, 7f)
                part(6f, 21f, 19f, 48f, 6.5f)
                part(18f, 24f, 30f, 50f, 6f)
                part(29f, 28f, 40f, 52f, 5.5f)
                part(-7f, 34f, 40f, 68f, 13f)
            }
            val thumb = Path().apply {
                moveTo(-4 * u, 58 * u)
                quadraticTo(-14 * u, 48 * u, -20 * u, 36 * u)
            }
            for ((color, wide) in listOf(Color(0xFF16423F) to 5f, Color.White to 0f)) {
                drawPath(thumb, color, alpha, Stroke((11 + wide) * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                if (wide > 0) drawPath(hand, color, alpha, Stroke(wide * u))
                drawPath(hand, color, alpha, Fill)
            }
            for ((x, top) in listOf(6.5f to 26f, 18.5f to 28f, 29.5f to 32f)) drawLine(Color(0xFF16423F), Offset(x * u, top * u), Offset(x * u, 42 * u), 1.6f * u, alpha = alpha)
        }
    }
}

/** The same with [points] as parts of the width and the height. */
internal fun Modifier.teaches(gesture: String, enabled: Boolean, vararg points: Pair<Float, Float>) =
    teaches(gesture, enabled) { size -> points.map { (x, y) -> Offset(size.width * x, size.height * y) } }

/** A way around [center] from one angle to another, in degrees clockwise from the right. */
internal fun around(center: Offset, radius: Float, from: Float, to: Float): List<Offset> = (0..16).map {
    val angle = (from + (to - from) * it / 16) * Math.PI.toFloat() / 180
    center + Offset(kotlin.math.cos(angle), kotlin.math.sin(angle)) * radius
}
