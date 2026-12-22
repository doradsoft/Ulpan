package com.doradsoft.ulpan.matching

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.answerDragCancelled

private val colors = listOf(Teal, Color(0xFF465BB0), Color(0xFFAC541D), Color(0xFF8D4382))
private val miss = Color(0xFFB53121)
private val pending = Color(0xFFE79D13)
private val idle = Color(0xFFDFD5BF)

data class Endpoint(val first: Boolean, val slot: Int)

// Geometry is local to the board. Store slots in game state so a resize can redraw every line.
private class BoardGeometry(val width: Float, val height: Float, val size: Int, val cardFraction: Float) {
    private val step = height / size
    fun anchor(point: Endpoint) = Offset(
        if (point.first) width * (1 - cardFraction) else width * cardFraction,
        (point.slot + 0.5f) * step,
    )

    fun hit(position: Offset): Endpoint? {
        if (position.y < 0 || position.y >= height || position.x !in 0f..width) return null
        val slot = (position.y / step).toInt()
        val edge = width * cardFraction + 0.1f * step
        return when {
            position.x >= width - edge -> Endpoint(true, slot)
            position.x <= edge -> Endpoint(false, slot)
            else -> null
        }
    }
}

abstract class LineMatchingGame<T> : MatchingGame<T> {
    constructor(items: List<T>, boardSize: Int) : super(items, boardSize)
    constructor(boards: List<List<T>>) : super(boards)
    protected open val secondCardHeight = 0.69f
    @Composable protected abstract fun First(item: T, slot: Int, matched: Boolean, highlight: IntRange?)
    @Composable protected abstract fun Second(item: T, highlight: IntRange?)
    // Some fronts are unlabelled photographs. Saying their names would solve the match.
    protected open fun firstLabelled(item: T) = false
    protected open fun secondLabelled(item: T) = true
    protected open fun firstTag(item: T): String? = null
    protected open fun secondTag(item: T): String? = null

    @Composable
    fun Board(
        state: MatchState,
        modifier: Modifier,
        replayable: Boolean = false,
        highlight: (Endpoint) -> IntRange? = { null },
        preview: (Endpoint) -> Unit = {},
        update: (next: MatchState, tapped: Endpoint?) -> Unit,
    ) {
        val left = second(state)
        val right = first(state)
        val submit by rememberUpdatedState(update)
        val pairs = state.matched.associateWith { left.indexOf(right[it]) }
        var drag by remember(state) { mutableStateOf<Endpoint?>(null) }
        var cursor by remember { mutableStateOf(Offset.Zero) }
        // Two consecutive drags can make the very same mistake.
        var dragAttempt by remember { mutableIntStateOf(0) }
        val missAlpha = remember(state, dragAttempt) { Animatable(1f) }
        LaunchedEffect(missAlpha) {
            if (state.mismatch) missAlpha.animateTo(0f, tween(durationMillis = 650, delayMillis = 350))
        }

        BoxWithConstraints(modifier) {
            val fraction = if (maxWidth >= 650.dp) 0.31f else 0.37f
            val geometry = BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), left.size, fraction)

            val colorShift = ((state.seed xor state.page) and 0x7FFFFFFF) % colors.size
            fun color(point: Endpoint): Color {
                val start = if (point.first) point.slot else right.indexOf(left[point.slot])
                val selected = if (point.first) state.first else state.second
                return when {
                    start in state.matched -> colors[(start + colorShift) % colors.size]
                    drag == point -> pending
                    selected != point.slot -> idle
                    state.mismatch -> miss
                    else -> pending
                }
            }

            Box(Modifier.fillMaxSize().pointerInput(state, constraints) {
                // A PC mouse can cross the whole board between two events. Use the
                // original press and release, even if there's no intermediate move.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val start = geometry.hit(down.position) ?: return@awaitEachGesture
                    val locked = if (start.first) pairs.keys else pairs.values
                    if (start.slot in locked) return@awaitEachGesture
                    try {
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id } ?: break
                            if (answerDragCancelled(down, change, drag != null)) break
                            if (drag == null && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                drag = start
                            }
                            if (drag != null) {
                                change.consume()
                                cursor = change.position
                            }
                            if (change.pressed) continue
                            val end = geometry.hit(change.position) ?: break
                            if (drag == null || start.first == end.first) break
                            val a = if (start.first) start.slot else end.slot
                            val b = if (start.first) end.slot else start.slot
                            if (a in pairs || b in pairs.values) break
                            val clean = state.copy(first = null, second = null)
                            dragAttempt++
                            submit(pickSecond(pickFirst(clean, a), b), null)
                            break
                        }
                    } finally {
                        drag = null
                    }
                }
            }) {
                Column(Modifier.fillMaxSize()) {
                    for (index in right.indices) {
                        Row(Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            // Widths are based on the full board, including the central drawing space.
                            val card = Modifier.width(this@BoxWithConstraints.maxWidth * fraction)
                            val a = Endpoint(true, index)
                            val b = Endpoint(false, index)
                            Cell(card.fillMaxHeight(0.89f), color(a),
                                index in pairs, replayable, (index + 1).toString(), firstTag(right[index]),
                                if (firstLabelled(right[index])) ({ preview(a) }) else ConsumeAnswerHold,
                                { update(pickFirst(state, index), a) }) {
                                First(right[index], index, index in pairs, highlight(a))
                            }
                            Cell(card.fillMaxHeight(secondCardHeight), color(b),
                                index in pairs.values, replayable, matchingLetters[index].toString(), secondTag(left[index]),
                                if (secondLabelled(left[index])) ({ preview(b) }) else ConsumeAnswerHold,
                                { update(pickSecond(state, index), b) }) {
                                Second(left[index], highlight(b))
                            }
                        }
                    }
                }

                Canvas(Modifier.fillMaxSize()) {
                    fun line(from: Offset, to: Offset, shade: Color, alpha: Float = 1f) {
                        val bend = (to.x - from.x) * 0.4f
                        val path = Path().apply {
                            moveTo(from.x, from.y)
                            cubicTo(from.x + bend, from.y, to.x - bend, to.y, to.x, to.y)
                        }
                        drawPath(path, Paper, alpha = alpha, style = Stroke(9.dp.toPx()))
                        drawPath(path, shade, alpha = alpha, style = Stroke(4.dp.toPx()))
                    }
                    for ((a, b) in pairs) {
                        val point = Endpoint(true, a)
                        line(geometry.anchor(point), geometry.anchor(Endpoint(false, b)), color(point))
                    }
                    if (state.mismatch && drag == null && missAlpha.value > 0f) {
                        line(geometry.anchor(Endpoint(true, state.first!!)),
                            geometry.anchor(Endpoint(false, state.second!!)), miss, missAlpha.value)
                    }
                    drag?.let { line(geometry.anchor(it), cursor, pending) }
                    for (i in right.indices) {
                        for (point in listOf(Endpoint(true, i), Endpoint(false, i))) {
                            drawCircle(Paper, 9.dp.toPx(), geometry.anchor(point))
                            drawCircle(color(point), 6.dp.toPx(), geometry.anchor(point))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Cell(
        modifier: Modifier, shade: Color, done: Boolean, replayable: Boolean, badge: String, tag: String?,
        onPreview: () -> Unit, onPick: () -> Unit, content: @Composable () -> Unit,
    ) {
        Pressable(modifier, Color.White, shade, enabled = !done || replayable, tag = tag,
            onPreview = onPreview, onClick = onPick) {
            Box(
                Modifier.fillMaxSize().background(shade).padding(if (shade == idle) 1.dp else 4.dp)
                    .background(Color.White, androidx.compose.foundation.shape.RoundedCornerShape(15.dp))
                    .semantics { selected = shade != idle },
                contentAlignment = Alignment.Center,
            ) {
                content()
                Box(Modifier.align(Alignment.TopStart).padding(4.dp).size(22.dp)
                    .background(if (shade == idle) Paper else shade, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(if (done) "✓" else badge,
                        color = if (shade == idle || shade == pending) Ink else Color.White,
                        fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
