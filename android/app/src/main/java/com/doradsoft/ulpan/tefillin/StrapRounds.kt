package com.doradsoft.ulpan.tefillin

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.random.Random

private val windQuestion = Reading("ש|בע כרי|כות", "ʃˈe|va kʁi|χˈot")
private val wound = Reading("ש|בע כרי|כות!", "ʃˈe|va kʁi|χˈot")
private val nextTo = Reading("ל|פי ה|ס|דר", "le|fˈi ha|sˈe|deʁ")
private val headQuestion = Reading("אי|פה ה|ב|ית ו|ה|ק|שר?", "ʔˈej|fo ha|bˈa|jit ve|ha|kˈe|ʃeʁ")
private val exactly = Reading("ב|די|וק ב|מ|קום!", "be|di|jˈuk ba|ma|kˈom")
private val backward = Reading("א|חו|רה יו|תר", "ʔa|χˈo|ʁa jo|tˈeʁ")
private val forward = Reading("ק|די|מה יו|תר", "ka|dˈi|ma jo|tˈeʁ")
private val upper = Reading("ג|בו|ה יו|תר", "ɡa|vˈo|ha jo|tˈeʁ")
private val lower = Reading("נ|מוך יו|תר", "na|mˈuχ jo|tˈeʁ")
private val house = Reading("ה|ב|ית", "ha|bˈa|jit")
private val knot = Reading("ה|ק|שר", "ha|kˈe|ʃeʁ")
private val strap = Color(0xFF17181D)

/** The strap goes around the forearm seven times, from the elbow to the wrist. [mirrored] has the hand at the left. */
internal class WindRound(val mirrored: Boolean) : Challenge {
    override val question = windQuestion
    override val source = "כך נהוג. העבירו אצבע למעלה ולמטה, מהמרפק אל כף היד"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(nextTo)
    override val completionReading get() = wound
    override val missReading get() = nextTo
    override val varietyKey get() = "wind$mirrored"
    override val hint = TimedHint(6000)
    override val minimumHeight = 480.dp
    override val progressValue get() = turns

    internal var turns by mutableIntStateOf(0)
        private set
    private var attempt by mutableIntStateOf(0)

    /** A pass over the arm at [place], which goes from 0 at the elbow to 1 at the wrist. A turn far from the last one has to wait. */
    internal fun wind(place: Float): Boolean? {
        hint.dismiss()
        if (place * TURNS - turns !in -0.6f..2.2f) {
            attempt++
            return false
        }
        turns++
        return if (turns == TURNS) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shake = rememberShake(attempt)
        var finger by remember { mutableStateOf<Offset?>(null) }
        val now = if (solved) TURNS else turns
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFFFE7B8))))
                .teaches("strap", !solved, 0.5f to 0.25f, 0.5f to 0.75f, 0.5f to 0.25f)) {
                Canvas(Modifier.fillMaxSize().graphicsLayer {
                    scaleX = if (mirrored) -1f else 1f
                    translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value
                }.pointerInput(solved) {
                    if (solved) return@pointerInput
                    var side = 0
                    detectDragGestures(onDragStart = {
                        finger = it
                        side = if (it.y < size.height / 2) -1 else 1
                    }, onDragCancel = { finger = null }, onDragEnd = { finger = null }) { change, _ ->
                        change.consume()
                        finger = change.position
                        val away = change.position.y - size.height / 2
                        if (abs(away) > 16.dp.toPx() && (if (away < 0) -1 else 1) != side) {
                            side = -side
                            act(wind((change.position.x / size.width - FROM) / LONG))
                        }
                    }
                }.answerClick(enabled = !solved, onPreview = {}) { act(wind((turns + 0.5f) / TURNS)) }.testTag("arm").semantics { contentDescription = "$turns" }) {
                    val thick = minOf(size.height * 0.24f, size.width * 0.26f)
                    val skin = Color(0xFFF1C27D)
                    val edge = Color(0xFFE0AE68)
                    val palm = Offset(size.width * 0.86f, center.y)
                    for ((color, grow) in listOf(edge to 5.dp.toPx(), skin to 0f)) {
                        for (i in 0..3) {
                            val y = center.y + (i - 1.5f) * thick * 0.2f
                            drawLine(color, Offset(palm.x, y), Offset(size.width * (0.965f - abs(i - 1.3f) * 0.012f), y), thick * 0.17f + grow, StrokeCap.Round)
                        }
                        drawLine(color, palm - Offset(0f, thick * 0.2f), palm + Offset(-thick * 0.05f, -thick * 0.62f), thick * 0.2f + grow, StrokeCap.Round)
                        drawOval(color, Offset(palm.x - thick * 0.42f - grow / 2, center.y - thick * 0.42f - grow / 2), Size(thick * 0.72f + grow, thick * 0.84f + grow))
                        drawPath(Path().apply {
                            moveTo(-20f, center.y - thick * 0.58f - grow / 2)
                            quadraticTo(size.width * 0.4f, center.y - thick * 0.56f - grow / 2, palm.x, center.y - thick * 0.34f - grow / 2)
                            lineTo(palm.x, center.y + thick * 0.34f + grow / 2)
                            quadraticTo(size.width * 0.4f, center.y + thick * 0.56f + grow / 2, -20f, center.y + thick * 0.58f + grow / 2)
                            close()
                        }, color)
                    }
                    drawLine(edge, Offset(size.width * 0.07f, center.y - thick * 0.2f), Offset(size.width * 0.07f, center.y + thick * 0.2f), 5.dp.toPx(), StrokeCap.Round)
                    fun x(i: Float) = size.width * (FROM + LONG * (i + 0.5f) / TURNS)
                    fun half(i: Float) = thick * (0.55f - 0.03f * i)
                    val lean = size.width * 0.018f
                    val wide = minOf(size.width * 0.034f, 24.dp.toPx())
                    drawLine(strap, Offset(0f, center.y - thick * 0.3f), Offset(x(0f) - lean, center.y - half(0f)), wide, StrokeCap.Round)
                    for (i in 0 until TURNS) {
                        val f = i.toFloat()
                        val turn = Path().apply {
                            moveTo(x(f) - lean, center.y - half(f))
                            quadraticTo(x(f) + lean * 1.6f, center.y, x(f) + lean, center.y + half(f))
                        }
                        if (i < now) drawPath(turn, strap, style = Stroke(wide, cap = StrokeCap.Round))
                        else drawPath(turn, Color(if (i == now && !solved) 0xCCFFFFFF else 0x44FFFFFF), style = Stroke(wide * if (hint.visible && i == now) 0.9f else 0.45f, cap = StrokeCap.Round))
                    }
                    if (!solved) {
                        val last = (now - 1).toFloat()
                        val from = if (now == 0) Offset(x(0f) - lean, center.y - half(0f)) else Offset(x(last) + lean, center.y + half(last))
                        val end = finger ?: Offset(x(now.toFloat()), center.y + thick * if (now % 2 == 0) -1.2f else 1.2f)
                        drawLine(strap, from, end, wide * 0.8f, StrokeCap.Round)
                        drawCircle(Color(0xFFFFD35A), wide * 0.8f, end)
                    }
                }
                Box(Modifier.align(Alignment.TopCenter).padding(12.dp).size(72.dp).background(if (solved) Color(0xFF6FB65A) else Color.White, CircleShape), Alignment.Center) { Line("$now", 36.sp, lines = 1) }
            }
        }
    }

    companion object {
        const val TURNS = 7
        const val FROM = 0.14f
        const val LONG = 0.62f
    }
}

/** A line of points on the picture of the head, from its side. */
private fun List<Offset>.at(part: Float): Offset {
    val way = part.coerceIn(0f, 1f) * (size - 1)
    val i = way.toInt().coerceAtMost(size - 2)
    return this[i] + (this[i + 1] - this[i]) * (way - i)
}

private fun List<Offset>.nearest(point: Offset): Float = (0..100).map { it / 100f }.minBy { (at(it) - point).getDistanceSquared() }

/** The box slides over the head and the knot slides down its back, until both are in their places. */
internal class HeadRound(random: Random) : Challenge {
    override val question = headQuestion
    override val source = "הבית מהמקום שמתחיל בו השיער, והקשר בסוף הגולגולת"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(house, knot, backward, forward, upper, lower)
    override val completionReading get() = exactly
    override val missReading get() = missed
    override val varietyKey get() = "$box$tied"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = (if (boxed) 1 else 0) + if (knotted) 1 else 0

    internal var box by mutableFloatStateOf(if (random.nextBoolean()) 0.04f else 0.85f)
        private set
    internal var tied by mutableFloatStateOf(if (random.nextBoolean()) 0.05f else 0.97f)
        private set
    internal var boxed by mutableStateOf(false)
        private set
    internal var knotted by mutableStateOf(false)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun slide(knot: Boolean, to: Float) {
        hint.dismiss()
        if (knot && !knotted) tied = to.coerceIn(0f, 1f)
        if (!knot && !boxed) box = to.coerceIn(0f, 1f)
    }

    /** The finger left one of them where it is. */
    internal fun rest(knot: Boolean): Boolean? {
        if (if (knot) knotted else boxed) return null
        val part = if (knot) tied else box
        val good = if (knot) KNOT else BOX
        if (part !in good) {
            missed = if (part < good.start) if (knot) lower else backward else if (knot) upper else forward
            attempt++
            return false
        }
        if (knot) knotted = true else boxed = true
        return if (boxed && knotted) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("tefillin_profile"))
        val shake = rememberShake(attempt)
        var held by remember { mutableStateOf<Boolean?>(null) }
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFFFE7B8)))), Alignment.BottomCenter) {
                Box(Modifier.padding(top = 44.dp).aspectRatio(400f / 420f)) {
                    Image(pictures.getValue("tefillin_profile"), null, Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize().graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }.teaches("head", !solved) { size ->
                        listOf(box, (box + 0.15f).coerceAtMost(1f), (box - 0.15f).coerceAtLeast(0f), box).map { top.at(it) * (size.width / 400f) }
                    }.pointerInput(solved) {
                        if (solved) return@pointerInput
                        val k = size.width / 400f
                        detectDragGestures(onDragStart = {
                            val at = it / k
                            val toBox = (top.at(box) - at).getDistance() - 24
                            held = (nape.at(tied) - at).getDistance() < toBox
                        }, onDragCancel = { held = null }, onDragEnd = {
                            held?.let { act(rest(it)) }
                            held = null
                        }) { change, _ ->
                            change.consume()
                            held?.let { slide(it, (if (it) nape else top).nearest(change.position / k)) }
                        }
                    }.testTag("head")) {
                        val k = size.width / 400f
                        fun line(a: Offset, b: Offset, c: Offset) = drawPath(Path().apply {
                            moveTo(a.x, a.y)
                            quadraticTo(b.x, b.y, c.x, c.y)
                        }, strap, style = Stroke(11 * k, cap = StrokeCap.Round))
                        if (hint.visible && !solved) for ((path, good) in listOf(top to BOX, nape to KNOT)) for (i in 0..12) drawCircle(Color(0xAAFFC23C), 17 * k, path.at(good.start + (good.endInclusive - good.start) * i / 12) * k)
                        val here = top.at(box)
                        val end = nape.at(tied)
                        val back = top.at((box + 0.06f).coerceAtMost(1f))
                        val front = top.at((box - 0.06f).coerceAtLeast(0f))
                        val angle = Math.toDegrees(atan2(back.y - front.y, back.x - front.x).toDouble()).toFloat()
                        line(here * k, Offset((here.x + end.x) / 2 + 10, (here.y + end.y) / 2 + 26) * k, end * k)
                        line(end * k, (end + Offset(-6f, 50f)) * k, Offset(284f, 404f) * k)
                        rotate(angle, here * k) {
                            drawRoundRect(strap, (here + Offset(-34f, -9f)) * k, Size(74 * k, 14 * k), CornerRadius(3 * k))
                            drawRoundRect(strap, (here + Offset(-24f, -50f)) * k, Size(46 * k, 44 * k), CornerRadius(3 * k))
                            if (boxed || solved) drawCircle(Color(0xFF6FB65A), 9 * k, (here + Offset(-1f, -28f)) * k)
                        }
                        drawCircle(strap, 17 * k, end * k)
                        drawCircle(Color(if (knotted || solved) 0xFF6FB65A else 0xFF3A3C46), 8 * k, end * k)
                    }
                    // The names of the two, away from their paths.
                    for (isKnot in listOf(false, true)) {
                        val at = if (isKnot) Offset(0.8f, 0.72f) else Offset(0.02f, 0.02f)
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            Line((if (isKnot) knot else house).text, 20.sp, Modifier.offset(maxWidth * at.x, maxHeight * at.y).background(Color.White, RoundedCornerShape(12.dp))
                                .answerClick(onPreview = { reader.preview(if (isKnot) knot else house) }) { reader.preview(if (isKnot) knot else house) }.padding(horizontal = 10.dp, vertical = 4.dp), lines = 1)
                        }
                    }
                }
            }
        }
    }

    companion object {
        /** From the forehead over the top of the head, on a picture 400 wide. */
        private val top = listOf(Offset(98f, 150f), Offset(102f, 112f), Offset(116f, 80f), Offset(140f, 54f), Offset(174f, 34f), Offset(214f, 27f), Offset(256f, 32f), Offset(296f, 52f), Offset(326f, 84f))

        /** From the back of the head down the neck. */
        private val nape = listOf(Offset(344f, 116f), Offset(350f, 156f), Offset(347f, 200f), Offset(336f, 240f), Offset(318f, 272f), Offset(314f, 304f), Offset(320f, 340f), Offset(326f, 372f))

        /** The box is all behind the first hair and before the soft place of a baby's head, and the knot is where the skull ends. */
        val BOX = 0.33f..0.58f
        val KNOT = 0.42f..0.66f
    }
}
