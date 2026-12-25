package com.doradsoft.ulpan.hanoi

import androidx.compose.animation.core.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.puzzles.Command
import com.doradsoft.ulpan.puzzles.back
import com.doradsoft.ulpan.puzzles.restart
import com.doradsoft.ulpan.puzzles.rtl
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.abs
import kotlin.math.sin

private val onFlag = Reading("בו|נים מג|דל ב|ע|מוד עם ה|ד|גל!", "bo|nˈim miɡ|dˈal ba|ʔa|mˈud ʔˈim ha|dˈe|ɡel")
private val byNeighbors = Reading("בו|נים מג|דל, רק מ|ע|מוד לש|כן!", "bo|nˈim miɡ|dˈal ʁˈak me|ʔa|mˈud leʃa|χˈen")
internal val towerDone = Reading("איזה מג|דל!", "ʔˈejze miɡ|dˈal")
internal val largeOnSmall = Reading("גדו|לה לא על קט|נה!", "ɡdo|lˈa lˈo ʔˈal kta|nˈa")
internal val onlyNeighbor = Reading("רק ל|ע|מוד הש|כן!", "ʁˈak la|ʔa|mˈud haʃa|χˈen")

/** A wooden toy. A ring is lifted with a tap or a drag, and a large ring never lies on a small one. */
internal class HanoiRound(val towers: Towers) : Challenge {
    private val count = towers.start.size
    override val question = if (towers.neighbors) byNeighbors else onFlag
    override val source = if (towers.neighbors) "מעבירים טבעת רק לעמוד הסמוך, ולא מניחים גדולה על קטנה" else "מעבירים טבעת אחת בכל פעם, ולא מניחים גדולה על קטנה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = Ring.entries.take(count).map { it.reading } + listOf(back, restart, largeOnSmall, onlyNeighbor)
    override val completionReading get() = towerDone
    override val missReading get() = if (leapt) onlyNeighbor else largeOnSmall
    override val varietyKey get() = "${towers.start}${towers.goal}${towers.neighbors}"
    override val hint = TimedHint(12000)
    override val minimumHeight = 520.dp

    /** Counts the moves that were made, also when some were taken back. */
    override var progressValue by mutableIntStateOf(0)
        private set
    private var steps by mutableStateOf(listOf(towers.start))
    internal val at get() = steps.last()
    internal val made get() = steps.size - 1
    private var held by mutableStateOf<Int?>(null)
    private var leapt = false
    private var attempt by mutableIntStateOf(0)

    internal fun move(ring: Int, peg: Int): Boolean? {
        if (at[ring] == peg || towers.top(at, at[ring]) != ring) return null
        hint.dismiss()
        if (!towers.may(at, ring, peg)) {
            leapt = !towers.near(at[ring], peg)
            attempt++
            return false
        }
        steps = steps + listOf(at.toMutableList().also { it[ring] = peg })
        progressValue++
        return if (at.all { it == towers.goal }) true else null
    }

    internal fun next() = towers.moves(at).minByOrNull { towers.left(it.second) }

    private fun undo(all: Boolean) {
        steps = if (all) steps.take(1) else steps.dropLast(1).ifEmpty { steps }
        held = null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("flag"))
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        var finger by remember { mutableStateOf<Offset?>(null) }
        var moved by remember { mutableStateOf<Int?>(null) }
        val help = if (hint.visible && !solved) next() else null
        fun put(ring: Int, peg: Int) {
            held = null
            moved = ring
            move(ring, peg)?.let(answer)
        }
        fun lift(peg: Int) = towers.top(at, peg)?.also {
            held = it
            reader.preview(Ring.entries[it].reading)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).teaches("ring", !solved) { size ->
                        val x = ((0 until PEGS).first { towers.top(at, it) != null } + 0.5f) / PEGS
                        listOf(Offset(size.width * x, size.height * 0.7f), Offset(size.width * x, size.height * 0.35f), Offset(size.width * if (x < 0.5f) x + 0.3f else x - 0.3f, size.height * 0.35f))
                    }.pointerInput(solved) {
                        if (!solved) detectDragGestures(
                            onDragStart = { start ->
                                if (lift((start.x / size.width * PEGS).toInt().coerceIn(0, PEGS - 1)) != null) finger = start
                            },
                            onDragEnd = {
                                val to = finger
                                finger = null
                                held?.let { ring -> if (to != null) put(ring, (to.x / size.width * PEGS).toInt().coerceIn(0, PEGS - 1)) }
                            },
                            onDragCancel = {
                                finger = null
                                held = null
                            },
                        ) { change, drag ->
                            change.consume()
                            finger = finger?.plus(drag)
                        }
                    }.testTag("towers"),
                ) {
                    val wide = maxWidth
                    val tall = maxHeight
                    val column = wide / PEGS
                    val floor = tall * 0.86f
                    val thick = minOf(62.dp, tall * 0.56f / (count + 1))
                    val pole = thick * (count + 0.9f)
                    Room(floor, pole, column, clock)
                    for (peg in 0 until PEGS) {
                        val lit = held?.let { peg != at[it] } == true || help?.let { (ring, after) -> after[ring] == peg } == true
                        Box(
                            Modifier.offset(column * peg + 4.dp, floor - pole - thick * 1.8f).size(column - 8.dp, pole + thick * 2.6f)
                                .background(if (lit) Color(0x55FFC23C) else Color.Transparent, RoundedCornerShape(20.dp))
                                .answerClick(onPreview = { towers.top(at, peg)?.let { reader.preview(Ring.entries[it].reading) } }) {
                                    val ring = held
                                    if (!solved) if (ring == null) lift(peg) else if (at[ring] == peg) held = null else put(ring, peg)
                                }.testTag("peg-$peg"),
                        )
                    }
                    val flag = if (solved) 72.dp else 48.dp
                    Image(pictures.getValue("flag"), null, Modifier.offset(column * towers.goal + column / 2 - flag * 0.14f, floor - pole - flag * 0.8f).size(flag).graphicsLayer {
                        transformOrigin = TransformOrigin(0.14f, 0.9f)
                        rotationZ = sin(clock.floatValue * 3) * 3
                    })
                    for (ring in count - 1 downTo 0) {
                        val peg = if (solved) towers.goal else at[ring]
                        val under = (ring + 1 until count).count { (if (solved) towers.goal else at[it]) == peg }
                        val width = column * (0.42f + 0.52f * (ring + 1) / count)
                        val lifted = held == ring
                        val x by animateDpAsState(column * peg + (column - width) / 2, tween(260), label = "x")
                        val y by animateDpAsState(if (lifted) floor - pole - thick * 1.4f else floor - thick * (under + 1), if (moved == ring && !lifted) tween(260, 200) else tween(200), label = "y")
                        val at = finger?.takeIf { lifted }
                        val density = LocalDensity.current
                        val here = if (at == null) x to y else with(density) { at.x.toDp() - width / 2 to at.y.toDp() - thick / 2 }
                        Wood(Ring.entries[ring].color, help?.first == ring, Modifier.offset(here.first, here.second).size(width, thick).graphicsLayer {
                            if (moved == ring) translationX = shake.value * 10.dp.toPx()
                            if (solved) translationY = -abs(sin(clock.floatValue * 3 + ring * 0.5f)) * 4.dp.toPx()
                        })
                    }
                }
                Row(Modifier.fillMaxWidth().height(56.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Line(rtl(if (!solved) "צעדים: $made\nאפשר ב־${towers.best}" else if (made == towers.best) "צעדים: $made\nהכי מעט שאפשר!" else "צעדים: $made"), 18.sp, Modifier.weight(1.6f), lines = 2)
                    if (!solved) {
                        Command(back, Color(0xFFE6E0F5), made > 0, Modifier.weight(1f).testTag("undo"), reader) { undo(false) }
                        Command(restart, Color(0xFFE6E0F5), made > 0, Modifier.weight(1f).testTag("restart"), reader) { undo(true) }
                    }
                }
            }
        }
    }

    /** The wall, the table and the three pegs on their board. */
    @Composable
    private fun Room(floor: Dp, pole: Dp, column: Dp, clock: FloatState) = Canvas(Modifier.fillMaxSize()) {
        val ground = floor.toPx()
        val middle = column.toPx()
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF3D6), Color(0xFFFFE3B0))))
        for (i in 0..11) {
            val at = Offset(size.width * ((i * 29 % 100) / 100f), ground * 0.62f * ((i * 47 % 100) / 100f))
            drawCircle(Color(0x33FFFFFF), (14 + i % 4 * 7).dp.toPx() * (1 + 0.04f * sin(clock.floatValue + i)), at)
        }
        // A window, when there is place for it.
        val high = ground - pole.toPx() - 110.dp.toPx()
        if (high > 90.dp.toPx()) {
            val frame = Size(minOf(size.width * 0.5f, high * 1.3f), high)
            val at = Offset((size.width - frame.width) / 2, 24.dp.toPx())
            drawRoundRect(Color(0xFFC48A4F), at - Offset(8.dp.toPx(), 8.dp.toPx()), Size(frame.width + 16.dp.toPx(), frame.height + 16.dp.toPx()), CornerRadius(12.dp.toPx()))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF8FD3F5), Color(0xFFDDF3FC)), at.y, at.y + frame.height), at, frame)
            drawCircle(Color(0xFFFFD35A), frame.height * 0.13f, at + Offset(frame.width * 0.78f, frame.height * 0.24f))
            for (i in 0..2) drawCircle(Color.White, frame.height * (0.1f + (i % 2) * 0.03f), at + Offset(frame.width * (0.2f + i * 0.1f + 0.02f * sin(clock.floatValue * 0.4f)), frame.height * 0.42f))
            drawLine(Color(0xFFC48A4F), at + Offset(frame.width / 2, 0f), at + Offset(frame.width / 2, frame.height), 7.dp.toPx())
            drawLine(Color(0xFFC48A4F), at + Offset(0f, frame.height * 0.6f), at + Offset(frame.width, frame.height * 0.6f), 7.dp.toPx())
        }
        drawRect(Color(0xFFD9A066), Offset(0f, ground + 14.dp.toPx()), size)
        drawRect(Color(0xFFC48A4F), Offset(0f, ground + 14.dp.toPx()), Size(size.width, 5.dp.toPx()))
        for (peg in 0 until PEGS) {
            val x = middle * (peg + 0.5f)
            val half = 6.dp.toPx()
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFB97B45), Color(0xFFE8B981), Color(0xFFA86C38)), x - half, x + half), Offset(x - half, ground - pole.toPx()), Size(half * 2, pole.toPx()), CornerRadius(half))
        }
        val edge = 10.dp.toPx()
        if (towers.neighbors) for (peg in 0 until PEGS) drawRoundRect(Color(0xFF9A6236), Offset(middle * peg + edge, ground), Size(middle - edge * 2, 18.dp.toPx()), CornerRadius(9.dp.toPx()))
        else drawRoundRect(Color(0xFF9A6236), Offset(edge, ground), Size(size.width - edge * 2, 18.dp.toPx()), CornerRadius(9.dp.toPx()))
        // Arrows show that a ring passes only between neighbors.
        if (towers.neighbors) for (peg in 1 until PEGS) {
            val at = Offset(middle * peg, ground + (size.height - ground) * 0.62f)
            val half = 30.dp.toPx()
            val head = 10.dp.toPx()
            drawLine(Color.White, at - Offset(half, 0f), at + Offset(half, 0f), 5.dp.toPx(), StrokeCap.Round)
            for (side in listOf(-1, 1)) for (up in listOf(-1, 1)) drawLine(Color.White, at + Offset(side * half, 0f), at + Offset(side * (half - head), up * head), 5.dp.toPx(), StrokeCap.Round)
        }
    }

    /** A polished ring, seen from its side. */
    @Composable
    private fun Wood(color: Color, lit: Boolean, modifier: Modifier) = Canvas(modifier) {
        val gap = 1.5.dp.toPx()
        val round = CornerRadius(size.height * 0.46f)
        val inner = Size(size.width, size.height - gap * 2)
        drawRoundRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.35f), color, lerp(color, Color.Black, 0.22f))), Offset(0f, gap), inner, round)
        drawRoundRect(Color(0x66FFFFFF), Offset(size.width * 0.09f, size.height * 0.2f), Size(size.width * 0.82f, size.height * 0.13f), CornerRadius(size.height * 0.07f))
        if (lit) drawRoundRect(Color(0xFFFF9F1C), Offset(0f, gap), inner, round, style = Stroke(4.dp.toPx()))
    }
}
