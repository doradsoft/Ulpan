package com.doradsoft.ulpan.science

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.jigsaw.puzzleArea
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.answerDragCancelled
import com.doradsoft.ulpan.speech.Reading

@Composable
internal fun CircuitScreen(home: () -> Unit, level: Difficulty) {
    ChallengeRounds(Game.CIRCUIT, home, level) { difficulty, random ->
        Circuit.deal(difficulty, random).map(::CircuitRound)
    }
}

private val brass = Color(0xFFFFD171)
private val night = Color(0xFF113345)
private val lit = Color(0xFF96FBB4)
private val insulation = listOf(
    Color(0xFFFF706B), Color(0xFF72D8FF), Color(0xFFCC9CFF),
    brass, Color(0xFF7CE89F), Color(0xFFFFA85C),
)

private class CircuitLayout(
    val width: Float,
    val height: Float,
    val count: Int,
    val vertical: Boolean,
    val flipLayout: Boolean,
    dp: Float,
) {
    val pad = minOf(60f * dp, width * .16f, height * .26f)
    val half = if (vertical) height * (if (count == 2) .27f else .17f)
        else width * (if (count == 2) .28f else .16f)
    val artWidth = if (vertical) minOf(width * (if (count == 2) .34f else .24f), 2 * half - pad)
        else 2 * half - pad
    val artHeight = if (vertical) 2 * half - pad else height * .283f
    // All illustrations share a 192 × 150 viewBox. Route to the visible contacts
    // after aspect fitting, even when the board is very short and wide.
    val unit = minOf(artWidth / 192, artHeight / 150)
    val centers = List(count) { i ->
        when {
            count == 2 && vertical -> Offset(width * (if (i == 0) .28f else .72f), height * .50f)
            count == 2 -> Offset(width * .50f, height * (if (i == 0) .29f else .71f))
            count == 3 -> {
                val solo = i == 0
                val top = if (flipLayout) !solo else solo
                val x = if (solo) .50f else if (i == 1) .25f else .75f
                Offset(x * width, height * (if (top) .29f else .71f))
            }
            else -> {
                val top = i < 2
                val left = (i % 2 == 0) != flipLayout
                Offset(width * (if (left) .25f else .75f), height * (if (top) .29f else .71f))
            }
        }
    }
    val pins = List(count * 2) { i ->
        val delta = if (i % 2 == 0) -half else half
        centers[i / 2] + if (vertical) Offset(0f, delta) else Offset(delta, 0f)
    }
    fun hit(at: Offset) = pins.indices.minBy { (at - pins[it]).getDistance() }.takeIf {
        (at - pins[it]).getDistance() < pad * .66f
    }
    fun box(at: Offset, w: Float, h: Float) = Rect(at.x - w / 2, at.y - h / 2, at.x + w / 2, at.y + h / 2)
}

internal class CircuitRound(private val board: Circuit) : Challenge {
    override val hint = TimedHint(4200)
    override val minimumHeight = 510.dp
    override val boardWidth = 820.dp
    override val question = board.question
    override val readings = board.parts.distinct().map { it.nameReading }
    override val source = "הדמיה במתח נמוך · הנורה מאירה כשיש מסלול סגור"
    override val varietyKey get() = "${board.parts.joinToString(",")}:${board.positiveLeft}:${board.vertical}:${board.flipLayout}"

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var state by rememberSaveable { mutableStateOf(board.start) }
        var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
        val count = board.parts.size
        val complete = state.leads.size == count
        fun update(next: Wiring?) {
            chosen = null
            hint.dismiss()
            if (next == null) { answer(false); return }
            state = next
            if (board.lit(next)) answer(true)
        }
        fun tap(pin: Int) {
            val from = chosen
            when {
                from == pin -> chosen = null
                from != null -> update(board.connect(state, from, pin))
                state.at(pin) != null -> update(state.unplug(pin))
                else -> chosen = pin
            }
        }
        Column(Modifier.fillMaxSize()) {
            val shape = RoundedCornerShape(24.dp)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(shape).background(
                Brush.verticalGradient(listOf(Color(0xFF22626D), night))).border(2.dp, night, shape)) {
                val density = LocalDensity.current.density
                val layout = remember(constraints, density, board) {
                    CircuitLayout(
                        constraints.maxWidth.toFloat(),
                        constraints.maxHeight.toFloat(),
                        count,
                        board.vertical,
                        board.flipLayout,
                        density,
                    )
                }
                var finger by remember(layout) { mutableStateOf<Offset?>(null) }
                val preview = if (hint.visible) board.suggest(state, chosen) else null
                val suggestSwitch = hint.visible && complete && !state.closed
                Box(Modifier.fillMaxSize().pointerInput(layout, state, solved) {
                    if (solved) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val pin = layout.hit(down.position) ?: return@awaitEachGesture
                        if (state.at(pin) != null) return@awaitEachGesture
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (answerDragCancelled(down, event, finger != null)) break
                                if (finger != null || (event.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                    chosen = pin
                                    event.consume()
                                    finger = event.position
                                    if (!event.pressed) {
                                        val end = layout.hit(event.position)
                                        if (end != null && end != pin) update(board.connect(state, pin, end))
                                    }
                                }
                                if (!event.pressed) break
                            }
                        } finally {
                            if (finger != null) chosen = null
                            finger = null
                        }
                    }
                }, contentAlignment = AbsoluteAlignment.TopLeft) {
                    Canvas(Modifier.fillMaxSize()) {
                        val pitch = 22.dp.toPx()
                        for (i in 1..(size.width / pitch).toInt()) for (j in 1..(size.height / pitch).toInt()) {
                            drawCircle(Color.White.copy(alpha = .14f), 1.5.dp.toPx(), Offset(pitch * i, pitch * j))
                        }
                        for ((i, center) in layout.centers.withIndex()) {
                            val part = board.parts[i]
                            if ((solved && part == CircuitPart.BULB) || (suggestSwitch && part == CircuitPart.SWITCH)) {
                                val radius = minOf(layout.half * 1.35f, size.height * .27f)
                                drawCircle(Brush.radialGradient(listOf(brass, Color.Transparent), center, radius), radius, center)
                            }
                            for (p in i*2..i*2+1) {
                                val sign = if (p % 2 == 0) -1f else 1f
                                val pin = layout.pins[p]
                                if (board.vertical) {
                                    val offset = if (part == CircuitPart.CELL) 72 else 52
                                    drawLine(brass, pin, center + Offset(0f, offset * sign * layout.unit), 4.dp.toPx(), StrokeCap.Round)
                                } else {
                                    val dx = sign * layout.unit
                                    if (part == CircuitPart.BULB) {
                                        val bend = center + Offset(66 * dx, 46 * layout.unit)
                                        val socket = center + Offset(21 * dx, 46 * layout.unit)
                                        drawLine(brass, pin, bend, 4.dp.toPx(), StrokeCap.Round)
                                        drawLine(brass, bend, socket, 4.dp.toPx(), StrokeCap.Round)
                                    } else {
                                        val offset = if (part == CircuitPart.CELL) 72 else 52
                                        drawLine(brass, pin, center + Offset(offset * dx, 0f), 4.dp.toPx())
                                    }
                                }
                            }
                        }
                        fun leadColor(i: Int) = insulation[board.wireColors[i % board.wireColors.size] % insulation.size]
                        state.leads.forEachIndexed { i, lead ->
                            wire(layout.pins[lead.a], layout.pins[lead.b], leadColor(i))
                        }
                        if (preview != null) wire(layout.pins[preview.a], layout.pins[preview.b], lit, true)
                        finger?.let { end -> chosen?.let { wire(layout.pins[it], end, Color.White) } }
                        for ((i, pin) in layout.pins.withIndex()) {
                            val r = layout.pad * .30f
                            val index = state.leads.indexOfFirst { it.other(i) != null }
                            if (i == chosen || preview?.other(i) != null) {
                                drawCircle(if (i == chosen) Color.White else lit, r * 1.45f, pin,
                                    style = Stroke(3.dp.toPx()))
                            }
                            drawCircle(night, r * 1.16f, pin)
                            drawCircle(brass, r, pin)
                            drawCircle(night, r * .66f, pin)
                            if (index >= 0) drawCircle(leadColor(index), r * .52f, pin)
                            drawCircle(Color.White.copy(alpha = .85f), r * .11f, pin - Offset(.3f, .74f) * r)
                        }
                    }
                    for ((i, part) in board.parts.withIndex()) {
                        val at = layout.centers[i]
                        val asset = when (part) {
                            CircuitPart.BULB -> if (solved) R.drawable.circuit_lit else R.drawable.circuit_lamp
                            CircuitPart.CELL -> R.drawable.circuit_cell
                            CircuitPart.SWITCH -> if (state.closed) R.drawable.circuit_closed else R.drawable.circuit_open
                        }
                        val label = if (part == CircuitPart.SWITCH) {
                            if (state.closed) "מתג סגור" else "מתג פתוח"
                        } else part.nameReading.text
                        val labelPos = if (board.vertical && count == 2) Offset(at.x, layout.height * .087f)
                            else Offset(at.x, layout.height * if (at.y < layout.height / 2) .087f else .913f)
                        CircuitText(label, puzzleArea(layout.box(labelPos, layout.width * .42f, layout.height * .13f)),
                            if (part == CircuitPart.SWITCH) brass else Color.White)
                        val id = if (part == CircuitPart.SWITCH) "circuit-switch" else "circuit-part-$i"
                        val rotation = when {
                            !board.vertical -> 0f
                            part == CircuitPart.CELL -> if (board.positiveLeft) 90f else 270f
                            else -> 90f
                        }
                        val flipX = when {
                            board.vertical -> 1f
                            part == CircuitPart.CELL && !board.positiveLeft -> -1f
                            part == CircuitPart.SWITCH && board.flipSwitch -> -1f
                            else -> 1f
                        }
                        Image(painterResource(asset), label, puzzleArea(layout.box(at, layout.artWidth, layout.artHeight))
                            .testTag(id).answerClick(enabled = !solved, onPreview = {
                                if (part == CircuitPart.SWITCH) reader.preview(label) else reader.read(part.nameReading)
                            }) {
                                if (part == CircuitPart.SWITCH) update(state.copy(closed = !state.closed))
                                else reader.read(part.nameReading)
                            }.rotate(rotation).scale(flipX, 1f))
                    }
                    for ((i, point) in layout.pins.withIndex()) {
                        Box(puzzleArea(layout.box(point, layout.pad, layout.pad)).testTag("circuit-pin-$i")
                            .semantics {
                                contentDescription = board.name(i)
                                selected = chosen == i
                                stateDescription = if (state.at(i) == null) "פנוי" else "מחובר"
                            }.answerClick(enabled = !solved, onPreview = ConsumeAnswerHold) { tap(i) })
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(45.dp), verticalAlignment = Alignment.CenterVertically) {
                CircuitText("${state.leads.size} מתוך $count", Modifier.testTag("circuit-count")
                    .background(Color(0xFFD9F1E8), RoundedCornerShape(15.dp)).padding(6.dp), Teal)
                CircuitText(when {
                    solved -> "המעגל סגור!"
                    complete -> "לחצו על המתג כדי לסגור את המעגל"
                    chosen != null -> "בחרו את הקצה השני של החוט"
                    else -> "גררו חוט בין שתי נקודות או לחצו עליהן"
                }, Modifier.weight(1f).padding(horizontal = 5.dp), Ink)
            }
        }
    }
}

@Composable
private fun CircuitText(label: String, modifier: Modifier, ink: Color) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(label, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 19.sp, .5.sp),
            style = TextStyle(fontFamily = Body, color = ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
    }
}

private fun DrawScope.wire(start: Offset, end: Offset, color: Color, preview: Boolean = false) {
    val line = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(start.x, center.y, end.x, center.y, end.x, end.y)
    }
    val width = 7.dp.toPx()
    val dash = if (preview) PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 17.dp.toPx())) else null
    drawPath(line, night, style = Stroke(width * 1.65f, cap = StrokeCap.Round, pathEffect = dash))
    drawPath(line, color, style = Stroke(width, cap = StrokeCap.Round, pathEffect = dash))
}
