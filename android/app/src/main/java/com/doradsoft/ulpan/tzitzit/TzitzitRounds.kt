package com.doradsoft.ulpan.tzitzit

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.abs
import kotlin.math.sin

private val hangQuestion = Reading("ל|מי צ|ריך צי|צית?", "le|mˈi tsa|ʁˈiχ tsi|tsˈit")
private val hung = Reading("אר|בע כנ|פות!", "ʔaʁ|bˈa kna|fˈot")
private val tzitzit = Reading("צי|צית", "tsi|tsˈit")
private val threadQuestion = Reading("מש|חי|לים חו|טים", "maʃ|χi|lˈim χu|tˈim")
private val thread = Reading("חוט", "χˈut")
private val threaded = Reading("שמו|נה חו|טים!", "ʃmo|nˈa χu|tˈim")
private val tooMany = Reading("יו|תר מ|דיי", "jo|tˈeʁ mi|dˈaj")
private val threadMissing = Reading("ח|סר חוט", "χa|sˈeʁ χˈut")
private val knot = Reading("קש|רו", "kiʃ|ʁˈu")
private val tieQuestion = Reading("כור|כים וקו|שרים", "koʁ|χˈim ve,koʃ|ʁˈim")
private val turnMissing = Reading("ח|ס|רה כרי|כה", "χa|se|ʁˈa kʁi|χˈa")
private val tied = Reading("צי|צית כש|רה!", "tsi|tsˈit kʃe|ʁˈa")

internal val stringColor = Color(0xFFFFFDF4)
internal val stringShade = Color(0xFFB4AA94)

/** A tassel that hangs from [at]: windings and five knots on its first [third], and loose [ends] after them. */
internal fun DrawScope.tassel(at: Offset, height: Float, third: Float = 1 / 3f, ends: List<Float> = List(8) { 1f }, wide: Float = height * 0.075f, sway: Float = 0f) {
    val low = at.y + height * third
    val gap = wide * 0.46f
    for ((i, part) in ends.withIndex()) {
        val from = Offset(at.x + (i - (ends.size - 1) / 2f) * wide * 0.13f, low - wide * 0.2f)
        val long = (at.y + height - low) * part
        val way = (i - (ends.size - 1) / 2f) * gap
        for ((color, line) in listOf(stringShade to 1.5f, stringColor to 1f)) drawPath(Path().apply {
            moveTo(from.x, from.y)
            cubicTo(from.x + way * 0.6f, from.y + long * 0.35f, from.x + way * 1.2f + sway, from.y + long * 0.6f, from.x + way + sway * 1.6f, from.y + long)
        }, color, style = Stroke(wide * 0.16f * line, cap = StrokeCap.Round))
    }
    drawRoundRect(stringShade, Offset(at.x - wide / 2, at.y), Size(wide, low - at.y), CornerRadius(wide * 0.3f))
    val coils = 24
    for (i in 0 until coils) drawLine(stringColor, Offset(at.x - wide * 0.46f, at.y + (low - at.y) * (i + 0.7f) / coils), Offset(at.x + wide * 0.46f, at.y + (low - at.y) * (i + 0.25f) / coils), (low - at.y) / coils * 0.62f, StrokeCap.Round)
    for (i in 0..4) knot(Offset(at.x, at.y + (low - at.y) * i / 4), wide)
}

internal fun DrawScope.knot(at: Offset, wide: Float) {
    drawOval(stringShade, at - Offset(wide * 0.8f, wide * 0.42f), Size(wide * 1.6f, wide * 0.84f))
    drawOval(stringColor, at - Offset(wide * 0.7f, wide * 0.33f), Size(wide * 1.4f, wide * 0.6f))
    for (x in listOf(-0.32f, 0f, 0.32f)) drawLine(stringShade, at + Offset(wide * (x - 0.14f), wide * 0.16f), at + Offset(wide * (x + 0.14f), -wide * 0.22f), wide * 0.07f, StrokeCap.Round)
}

/** A knot with its loose strings, for a button. */
private fun DrawScope.tieSign() {
    val wide = size.height * 0.62f
    for (side in listOf(-1, 1)) for ((color, line) in listOf(stringShade to 0.2f, stringColor to 0.12f)) for (up in listOf(-1, 1)) drawLine(color, center, center + Offset(side * wide * if (up < 0) 0.35f else 0.8f, up * size.height * 0.48f), wide * line, StrokeCap.Round)
    knot(center, wide)
}

/** The corner of a white garment, with its hole. */
internal fun DrawScope.cloth(bottom: Float, hole: Offset, radius: Float) {
    drawRect(Color(0xFFB9B1A0), Offset.Zero, Size(size.width, bottom + 3.dp.toPx()))
    drawRect(Color(0xFFFFFDF6), Offset.Zero, Size(size.width, bottom))
    for ((x, wide) in listOf(0.06f to 0.05f, 0.14f to 0.018f, 0.18f to 0.018f)) drawRect(Color(0xFF26324F), Offset(size.width * x, 0f), Size(size.width * wide, bottom))
    drawCircle(Color(0xFFB9B1A0), radius * 1.45f, hole)
    drawCircle(Color(0xFF5C5470), radius, hole)
}

/** Garments on a line. A tassel goes on every corner of what has four of them, and the rest stays as it is. */
internal class HangRound(val garments: List<Garment>) : Challenge {
    override val question = hangQuestion
    override val source = "בגד של ארבע כנפות"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = garments.map { it.reading } + tzitzit + garments.filter { !it.needs }.map { it.reason }.distinct()
    override val completionReading get() = hung
    override val missReading get() = missed?.reason
    override val varietyKey get() = garments.sorted().joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = corners.size

    internal var corners by mutableStateOf(emptySet<Corner>())
        private set
    private var missed by mutableStateOf<Garment?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun hang(corner: Corner): Boolean? {
        if (corner in corners) return null
        hint.dismiss()
        if (!corner.garment.needs) {
            missed = corner.garment
            attempt++
            return false
        }
        corners = corners + corner
        return if (corners.size == garments.count { it.needs } * 4) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(garments.map { it.picture })
        val clock = rememberSceneClock()
        val places = remember { mutableStateMapOf<Corner, Rect>() }
        var over by remember { mutableStateOf<Corner?>(null) }
        val shake = rememberShake(attempt)
        fun give(corner: Corner) {
            if (solved) return
            val result = hang(corner)
            if (result == null) reader.preview(corner.garment.reading) else answer(result)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFE3F6FD))))) {
                    val columns = if (maxWidth > 620.dp) garments.size else if (garments.size == 2) 1 else 2
                    val rows = garments.chunked(columns)
                    val whole = maxHeight
                    Canvas(Modifier.fillMaxSize()) {
                        drawOval(Color(0xFF8CC56A), Offset(-size.width * 0.2f, size.height * 0.86f), Size(size.width * 1.4f, size.height * 0.4f))
                        for (row in rows.indices) {
                            val y = size.height * (row + 0.055f) / rows.size
                            drawPath(Path().apply {
                                moveTo(0f, y - 6.dp.toPx())
                                quadraticTo(size.width / 2, y + 10.dp.toPx(), size.width, y - 6.dp.toPx())
                            }, Color(0xFF7A5233), style = Stroke(3.dp.toPx()))
                        }
                    }
                    Column(Modifier.fillMaxSize()) {
                        for (row in rows) Row(Modifier.fillMaxWidth().weight(1f)) {
                            for (garment in row) BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().padding(top = whole / rows.size * 0.05f, bottom = 6.dp), Alignment.TopCenter) {
                                val side = minOf(maxWidth * 0.88f, maxHeight * 0.84f)
                                Box(Modifier.size(side)) {
                                    Image(pictures.getValue(garment.picture), null, Modifier.fillMaxSize())
                                    Canvas(Modifier.fillMaxSize()) {
                                        // The lower tassels hang below the garment, and the upper ones over it.
                                        val out = if (garment == Garment.GADOL) Offset(0.045f, 0.22f) else Offset(0.13f, 0.11f)
                                        for (i in 0..3) {
                                            val at = Offset(size.width * if (i % 2 == 0) out.x + 0.05f else 0.95f - out.x, size.height * if (i < 2) out.y + 0.03f else 0.95f - out.y)
                                            if (Corner(garment, i) in corners || solved && garment.needs) tassel(at, size.height * 0.3f, sway = sin(clock.floatValue * 2 + i) * 3.dp.toPx())
                                            else if (over == Corner(garment, i) || hint.visible && garment.needs) drawCircle(Color(0xAAFFC23C), size.width * 0.11f, at)
                                        }
                                    }
                                    Column(Modifier.fillMaxSize()) {
                                        for (y in 0..1) Row(Modifier.fillMaxWidth().weight(1f)) {
                                            for (x in 0..1) {
                                                val corner = Corner(garment, y * 2 + x)
                                                Box(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[corner] = it.boundsInRoot() }.answerClick(onPreview = { reader.preview(garment.reading) }) { give(corner) }
                                                    .testTag("corner-$garment-${corner.index}").semantics { contentDescription = garment.reading.text })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(listOf(0), { true }, 110.dp, 3) { _, modifier ->
                DragCard("tassel-card", tzitzit, false, shake.value, places, reader, { over = it }, { give(it) }, {}, modifier, paper = Color(0xFF7FA9DC)) { Canvas(Modifier.fillMaxSize().padding(8.dp)) { tassel(Offset(size.width / 2, size.height * 0.05f), size.height * 0.92f) } }
            }
        }
    }
}

/** Strings through the hole of one corner. Every string is folded, so four of them hang as eight. Then the first knot is tied. */
internal class ThreadRound : Challenge {
    override val question = threadQuestion
    override val source = "ארבעה חוטים כפולים בכל כנף"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(thread, knot, tooMany, threadMissing)
    override val completionReading get() = threaded
    override val missReading get() = missed
    override val varietyKey get() = "thread"
    override val hint = TimedHint(6000)
    override val minimumHeight = 540.dp
    override val progressValue get() = strings

    internal var strings by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    private fun miss(why: Reading): Boolean {
        missed = why
        attempt++
        return false
    }

    internal fun put(): Boolean? {
        hint.dismiss()
        if (strings == NEED) return miss(tooMany)
        strings++
        return null
    }

    internal fun tie(): Boolean {
        hint.dismiss()
        return if (strings == NEED) true else miss(threadMissing)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        val many = if (solved) NEED else strings
        val pulled = remember { Animatable(1f) }
        LaunchedEffect(many) {
            if (many > 0) {
                pulled.snapTo(0f)
                pulled.animateTo(1f, tween(700))
            }
        }
        val close by animateFloatAsState(if (solved) 1f else 0f, tween(500), label = "knot")
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF7FA9DC), Color(0xFF5B7FB8)))).onGloballyPositioned { places[Unit] = it.boundsInRoot() }
                    .answerClick(onPreview = { reader.preview(thread) }) { act(put()) }.testTag("corner")) {
                    val bottom = size.height * 0.4f
                    val hole = Offset(size.width / 2, bottom - size.height * 0.11f)
                    val r = size.height * 0.035f
                    cloth(bottom, hole, r)
                    if (over || hint.visible && !solved && strings < NEED) drawCircle(Color(0xAAFFC23C), r * 2.2f, hole, style = Stroke(6.dp.toPx()))
                    val step = minOf(size.width / 11, 34.dp.toPx())
                    val long = size.height * 0.52f
                    for (i in 0 until many) for (side in listOf(-1, 1)) {
                        val part = if (i == many - 1) pulled.value else 1f
                        val end = Offset(hole.x + side * (i + 0.6f) * step + sin(clock.floatValue * 2 + i) * 4.dp.toPx(), bottom + long * part)
                        val tight = hole + Offset(side * r * 0.25f * close, (bottom - hole.y + r) * 1f)
                        for ((color, line) in listOf(stringShade to 9f, stringColor to 6f)) drawPath(Path().apply {
                            moveTo(hole.x, hole.y)
                            quadraticTo(hole.x + side * step * 0.3f * (1 - close), bottom, tight.x + side * step * 0.35f * (i + 1) * (1 - close), tight.y)
                            quadraticTo(end.x, bottom + long * 0.4f * part, end.x, end.y)
                        }, color, style = Stroke(line.dp.toPx() * 0.8f, cap = StrokeCap.Round))
                    }
                    if (close > 0) knot(hole + Offset(0f, bottom - hole.y + r), r * 2.6f * close)
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(108.dp).zIndex(1f), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    Pressable(Modifier.width(150.dp).fillMaxHeight(), if (hint.visible && strings == NEED) Color(0xFFE79D13) else Color.White, Color(0x33000000), tag = "tie", onPreview = { reader.preview(knot) }, onClick = { act(tie()) }) {
                        Canvas(Modifier.fillMaxSize().padding(bottom = 26.dp)) { tieSign() }
                        Line(knot.text, 20.sp, Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), lines = 1)
                    }
                    DragCard("string-card", thread, false, shake.value, places, reader, { over = it != null }, { act(put()) }, { act(put()) }, Modifier.width(150.dp).fillMaxHeight(), paper = Color(0xFF7FA9DC)) {
                        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                            for (i in 0..5) for ((color, line) in listOf(stringShade to 7f, stringColor to 5f)) drawLine(color, Offset(size.width * (i + 0.5f) / 6, 0f), Offset(size.width * (i + 0.5f) / 6, size.height), line.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }
            }
        }
    }

    companion object { const val NEED = 4 }
}

/** The long string goes around the others with the finger from side to side, and a knot closes every group of [winding], from group [from] until [to]. */
internal class TieRound(val winding: Winding, val from: Int, val to: Int) : Challenge {
    override val question = tieQuestion
    override val source = "חמישה קשרים, וביניהם כריכות. העבירו אצבע מצד לצד"
    override val autoReadings get() = listOf(winding.title)
    override val readings get() = listOf(winding.title, knot, tooMany, turnMissing)
    override val completionReading get() = tied
    override val missReading get() = missed
    override val varietyKey get() = "$winding$from"
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = group

    internal var group by mutableIntStateOf(from)
        private set
    internal var turns by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    private fun miss(why: Reading): Boolean {
        missed = why
        attempt++
        return false
    }

    /** One turn around the strings. One too many opens the group again. */
    internal fun wind(): Boolean? {
        if (group == to) return null
        hint.dismiss()
        if (turns == winding.turns[group]) {
            turns = 0
            return miss(tooMany)
        }
        turns++
        return null
    }

    internal fun tie(): Boolean? {
        if (group == to) return null
        hint.dismiss()
        if (turns < winding.turns[group]) return miss(turnMissing)
        turns = 0
        group++
        return if (group == to) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shake = rememberShake(attempt)
        var finger by remember { mutableStateOf<Offset?>(null) }
        val now = if (solved) to else group
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(winding.title) }) { reader.preview(winding.title) }.padding(horizontal = 10.dp, vertical = 5.dp).testTag("title"),
                    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    // The groups are read from right to left, like the title.
                    for (i in 3 downTo 0) Box(Modifier.size(42.dp).background(if (i < now) Color(0xFF6FB65A) else if (i == now) Color(0xFFFFD35A) else Color(0x44FFFFFF), CircleShape), Alignment.Center) {
                        Line("${winding.turns[i]}", 19.sp, color = if (i > now) Color.White else Ink, lines = 1)
                    }
                    Line(winding.title.text, 20.sp, color = Color.White, lines = 1)
                }
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF7FA9DC), Color(0xFF5B7FB8))))) {
                    Canvas(Modifier.fillMaxSize().graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }.teaches("wind", !solved, 0.25f to 0.5f, 0.75f to 0.5f, 0.25f to 0.5f).pointerInput(solved) {
                        if (solved) return@pointerInput
                        var side = 0
                        detectDragGestures(onDragStart = {
                            finger = it
                            side = if (it.x < size.width / 2) -1 else 1
                        }, onDragCancel = { finger = null }, onDragEnd = { finger = null }) { change, _ ->
                            change.consume()
                            finger = change.position
                            // A turn is a pass over the middle, a little beyond it.
                            val away = change.position.x - size.width / 2
                            if (abs(away) > 14.dp.toPx() && (if (away < 0) -1 else 1) != side) {
                                side = -side
                                act(wind())
                            }
                        }
                    }.answerClick(enabled = !solved, onPreview = {}) { act(wind()) }.testTag("strings").semantics { contentDescription = "$turns" }) {
                        val top = size.height * 0.13f
                        val wide = minOf(size.height * 0.075f, size.width * 0.13f)
                        val unit = size.height * 0.56f / (winding.turns.sum() + 9)
                        cloth(top, Offset(center.x, top * 0.55f), wide * 0.3f)
                        val rope = size.height * 0.95f
                        for (i in 0..7) {
                            val x = center.x + (i - 3.5f) * wide * 0.13f
                            val out = center.x + (i - 3.5f) * wide * 0.5f
                            for ((color, line) in listOf(stringShade to 0.2f, stringColor to 0.14f)) drawPath(Path().apply {
                                moveTo(x, top * 0.6f)
                                lineTo(x, size.height * 0.72f)
                                quadraticTo(x, size.height * 0.84f, out, rope)
                            }, color, style = Stroke(wide * line, cap = StrokeCap.Round))
                        }
                        var y = top + unit
                        fun coils(count: Int) = repeat(count) {
                            drawLine(stringShade, Offset(center.x - wide * 0.52f, y + unit * 0.75f), Offset(center.x + wide * 0.52f, y + unit * 0.35f), unit * 0.95f, StrokeCap.Round)
                            drawLine(stringColor, Offset(center.x - wide * 0.5f, y + unit * 0.7f), Offset(center.x + wide * 0.5f, y + unit * 0.3f), unit * 0.7f, StrokeCap.Round)
                            y += unit
                        }
                        for (i in 0..now) {
                            knot(Offset(center.x, y + unit * 0.4f), wide)
                            y += unit * 1.5f
                            if (i < now) coils(winding.turns[i]) else if (now < to) coils(turns)
                        }
                        // The long string goes from the last coil to the finger.
                        if (!solved) {
                            val end = finger ?: Offset(center.x + wide * if (turns % 2 == 0) 2.2f else -2.2f, y + wide)
                            for ((color, line) in listOf(stringShade to 0.24f, Color(0xFFFFE9A8) to 0.17f)) drawPath(Path().apply {
                                moveTo(center.x + wide * if (end.x > center.x) 0.5f else -0.5f, y)
                                quadraticTo((center.x + end.x) / 2, y + wide * 0.8f, end.x, end.y)
                            }, color, style = Stroke(wide * line, cap = StrokeCap.Round))
                        }
                    }
                    if (!solved) Box(Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(64.dp).background(if (turns == winding.turns[group]) Color(0xFF6FB65A) else Color.White, CircleShape), Alignment.Center) { Line("$turns", 30.sp, lines = 1) }
                }
                if (!solved) Pressable(Modifier.align(Alignment.CenterHorizontally).width(190.dp).height(96.dp), if (hint.visible && turns == winding.turns[group]) Color(0xFFE79D13) else Color.White, Color(0x33000000), tag = "tie", onPreview = { reader.preview(knot) }, onClick = { act(tie()) }) {
                    Canvas(Modifier.fillMaxSize().padding(bottom = 26.dp)) { tieSign() }
                    Line(knot.text, 20.sp, Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp), lines = 1)
                }
            }
        }
    }
}
