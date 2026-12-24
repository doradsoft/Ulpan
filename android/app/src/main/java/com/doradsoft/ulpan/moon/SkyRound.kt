package com.doradsoft.ulpan.moon

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private val lovely = Reading("י|ר|ח י|פה!", "ja|ʁˈe|aχ ja|fˈe")
private val NIGHT = Color(0xFF1B2248)
private val dayNames = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ז׳", "ח׳", "ט׳", "י׳", "י״א", "י״ב", "י״ג", "י״ד", "ט״ו", "ט״ז", "י״ז", "י״ח", "י״ט", "כ׳", "כ״א", "כ״ב", "כ״ג", "כ״ד", "כ״ה", "כ״ו", "כ״ז", "כ״ח", "כ״ט", "ל׳")

/** The moon as it is seen from Israel, [age] days after the molad. The right side is lit while it fills. */
internal fun DrawScope.moon(picture: ImageBitmap, at: Offset, r: Float, age: Float) {
    drawImage(picture, dstOffset = IntOffset((at.x - r).roundToInt(), (at.y - r).roundToInt()), dstSize = IntSize((r * 2).roundToInt(), (r * 2).roundToInt()))
    val part = age.mod(MONTH) / MONTH
    val fills = part < 0.5f
    val edge = cos(2 * PI.toFloat() * part) * r
    val around = Rect(at.x - r, at.y - r, at.x + r, at.y + r)
    val inner = Rect(at.x - abs(edge), at.y - r, at.x + abs(edge), at.y + r)
    drawPath(Path().apply {
        arcTo(around, -90f, if (fills) -180f else 180f, true)
        arcTo(inner, 90f, if (fills == edge > 0) -180f else 180f, false)
        close()
    }, NIGHT.copy(alpha = 0.9f))
}

/** A moon that is moved through its month. In the window it is turned like a dial, and in [orbit] it is taken around the earth. */
internal class SkyRound(val wishes: List<Wish>, val orbit: Boolean, private val shown: Boolean = false) : Challenge {
    override val question get() = wish.name
    override val source = if (orbit) "גוררים את הירח סביב הארץ ורואים איך הוא נראה מישראל" else "מחליקים על השמיים, והימים עוברים"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = wishes.map { it.name }
    override val completionReading get() = lovely
    override val varietyKey get() = "$orbit${wishes.map { it.name.text }}"
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = at * 2 + if (there) 1 else 0

    internal var at by mutableIntStateOf(0)
        private set

    /** Days since a molad. It keeps growing over the months, so that whole turns can be counted. */
    internal var age by mutableFloatStateOf(listOf(10.7f, 4.8f, 18.3f).first { !wishes[0].fits(it) })
        private set

    /** Whether the moon came to its place. */
    internal var there by mutableStateOf(false)
        private set
    private var since by mutableFloatStateOf(age)
    internal val wish get() = wishes[at]

    internal fun move(by: Float) {
        if (!there) age += by
    }

    /** The moon was let go. A place that is not right yet is not a mistake. */
    internal fun rest(): Boolean? {
        hint.dismiss()
        if (there || !(if (wish.sight == Sight.LAP) abs(age - since) >= MONTH - 0.5f else wish.fits(age))) return null
        there = true
        return if (at == wishes.lastIndex) true else null
    }

    internal fun next(): Boolean {
        if (!there || at == wishes.lastIndex) return false
        there = false
        at++
        since = age
        return true
    }

    /** How many days are left to the closest right place, forward or back. */
    internal fun way() = if (wish.sight == Sight.LAP) since + MONTH - age else wish.days.map { (it - age + MONTH * 1.5f).mod(MONTH) - MONTH / 2 }.minBy(::abs)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("moon_full", "earth", "sun", "house", "tree_green"))
        val moon = pictures.getValue("moon_full")
        val clock = rememberSceneClock()
        val done = solved || there

        // A long note needs more time to be read, also before the round ends.
        val long = wish.note.length > 40
        val say by rememberUpdatedState(answer)
        LaunchedEffect(there) {
            if (there && !solved) {
                delay(if (long) if (at == wishes.lastIndex) 2500 else 4500 else 2200)
                if (!next() && long) say(true)
            }
        }
        fun stop() {
            if (!solved) rest()?.let { if (!long) answer(it) }
        }
        fun step(by: Int) {
            if (done) return
            move(by.toFloat())
            stop()
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF0E1433), Color(0xFF2C3873))))) {
                    val wide = maxWidth
                    val tall = maxHeight
                    Canvas(Modifier.fillMaxSize()) { for (i in 0..40) drawCircle(Color.White.copy(alpha = 0.4f + 0.3f * sin(clock.floatValue * 1.6f + i)), (1f + i % 3 * 0.6f).dp.toPx(), Offset(size.width * ((i * 37 % 100) / 100f), size.height * ((i * 53 % 100) / 100f))) }
                    if (orbit) {
                        val aside = wide > tall * 1.3f
                        val seen = if (aside) minOf(wide * 0.36f, tall) else tall * 0.36f
                        SeenFromEarth(moon, pictures.getValue("sun"), done, if (aside) Modifier.size(seen, tall) else Modifier.fillMaxWidth().height(seen))
                        Orbit(pictures, done, ::stop, Modifier.align(if (aside) Alignment.CenterEnd else Alignment.BottomCenter).size(if (aside) wide - seen else wide, if (aside) tall else tall - seen))
                    } else Window(pictures, done, ::stop)
                    if (shown && !done) Column(Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color(0xFFFFF6DC), RoundedCornerShape(16.dp)).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(64.dp)) {
                            drawCircle(NIGHT)
                            moon(moon, center, size.minDimension * 0.42f, wish.days[0])
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(58.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    if (done && wish.note.isNotEmpty()) Line(wish.note, 19.sp, lines = 2) else if (!done) {
                        // Time goes from right to left.
                        val way = way()
                        Arrow("◀", "later", hint.visible && way > 0) { step(1) }
                        Line(if (wish.sight == Sight.LAP) "${floor(abs(age - since)).toInt()} ימים" else dayNames[floor(age.mod(MONTH)).toInt().coerceIn(0, 29)], 26.sp, Modifier.width(110.dp), lines = 1)
                        Arrow("▶", "earlier", hint.visible && way < 0) { step(-1) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Window(pictures: Map<String, ImageBitmap>, done: Boolean, stop: () -> Unit) {
        BoxWithConstraints(Modifier.fillMaxSize().pointerInput(done) {
            if (!done) detectDragGestures(onDragEnd = stop, onDragCancel = stop) { change, drag ->
                change.consume()
                move(-drag.x / size.width * MONTH * 0.7f)
            }
        }.testTag("sky")) {
            val tall = maxHeight
            Canvas(Modifier.fillMaxSize()) {
                val r = minOf(size.width * 0.32f, size.height * 0.27f)
                val at = Offset(size.width / 2, size.height * 0.4f)
                val light = 0.5f - 0.5f * cos(2 * PI.toFloat() * age / MONTH)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1B8).copy(alpha = 0.55f * light), Color.Transparent), at, r * 1.7f), r * 1.7f, at)
                moon(pictures.getValue("moon_full"), at, r, age)
                drawOval(Color(0xFF2F5A4A), Offset(-size.width * 0.2f, size.height * 0.84f), Size(size.width * 1.4f, size.height * 0.5f))
                if (done) drawCircle(Color(0xFFFFD35A), r * 1.12f, at, style = Stroke(5.dp.toPx()))
                // The month as a string of thirty lights, from the right.
                for (i in 0 until 30) {
                    val now = floor(age.mod(MONTH)).toInt() == i
                    drawCircle(if (now) Color(0xFFFFD35A) else Color(0x88FFFFFF), if (now) 7.dp.toPx() else 3.dp.toPx(), Offset(size.width * (0.95f - 0.9f * i / 29f), size.height * 0.95f))
                }
            }
            Image(pictures.getValue("house"), null, Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = tall * 0.08f).size(tall * 0.13f))
            Image(pictures.getValue("tree_green"), null, Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = tall * 0.08f).size(tall * 0.13f))
        }
    }

    @Composable
    private fun SeenFromEarth(moon: ImageBitmap, sun: ImageBitmap, done: Boolean, modifier: Modifier) = Box(modifier.padding(12.dp).background(NIGHT, RoundedCornerShape(20.dp)).border(3.dp, Color(0xFF8E9BD8), RoundedCornerShape(20.dp)), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.33f
            val at = Offset(size.width / 2, size.height * 0.54f)
            if (done && wish.sight == Sight.SOLAR) {
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08A), Color.Transparent), at, r * 1.6f), r * 1.6f, at)
                drawImage(sun, dstOffset = IntOffset((at.x - r * 1.4f).roundToInt(), (at.y - r * 1.4f).roundToInt()), dstSize = IntSize((r * 2.8f).roundToInt(), (r * 2.8f).roundToInt()))
                drawCircle(Color(0xFF0B0F26), r * 0.92f, at)
            } else {
                moon(moon, at, r, age)
                if (done && wish.sight == Sight.LUNAR) drawCircle(Color(0xB0A3341F), r, at)
            }
        }
        Line("מבט מהארץ", 15.sp, Modifier.align(Alignment.TopCenter).padding(top = 6.dp), Color.White, 1)
    }

    /** From above the north: the sun is on the right, and the moon goes against the clock. */
    @Composable
    private fun Orbit(pictures: Map<String, ImageBitmap>, done: Boolean, stop: () -> Unit, modifier: Modifier) = Canvas(modifier.pointerInput(done) {
        if (done) return@pointerInput
        fun follow(at: Offset) {
            val turn = -atan2(at.y - size.height / 2f, at.x - size.width * 0.44f) / (2 * PI.toFloat()) * MONTH
            move((turn - age + MONTH * 1.5f).mod(MONTH) - MONTH / 2)
        }
        detectDragGestures(onDragStart = ::follow, onDragEnd = stop, onDragCancel = stop) { change, _ ->
            change.consume()
            follow(change.position)
        }
    }.testTag("orbit")) {
        val mid = Offset(size.width * 0.44f, size.height / 2)
        val ring = minOf(size.width * 0.34f, size.height * 0.4f)
        val r = ring * 0.19f
        fun spot(age: Float) = mid + Offset(cos(2 * PI.toFloat() * age / MONTH), -sin(2 * PI.toFloat() * age / MONTH)) * ring
        fun picture(name: String, at: Offset, r: Float) = drawImage(pictures.getValue(name), dstOffset = IntOffset((at.x - r).roundToInt(), (at.y - r).roundToInt()), dstSize = IntSize((r * 2).roundToInt(), (r * 2).roundToInt()))
        val sun = Offset(size.width, mid.y)
        for (i in -3..3) drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x99FFE08A)), 0f, size.width), Offset(size.width * 0.05f, mid.y + ring * 0.38f * i), Offset(size.width, mid.y + ring * 0.38f * i), 2.dp.toPx())
        drawCircle(Brush.radialGradient(listOf(Color(0xCCFFD35A), Color.Transparent), sun, ring), ring, sun)
        picture("sun", sun, ring * 0.62f)
        drawCircle(Color(0x88C6CFF5), ring, mid, style = Stroke(3.dp.toPx()))
        val at = spot(age)
        // The shadow of an eclipse falls away from the sun.
        if (done && wish.sight == Sight.SOLAR) drawPath(Path().apply {
            moveTo(at.x, at.y - r)
            lineTo(mid.x, mid.y - r * 0.4f)
            lineTo(mid.x, mid.y + r * 0.4f)
            lineTo(at.x, at.y + r)
            close()
        }, Color(0xCC05081C))
        if (done && wish.sight == Sight.LUNAR) drawPath(Path().apply {
            moveTo(mid.x, mid.y - r * 1.4f)
            lineTo(at.x - r * 1.4f, at.y - r)
            lineTo(at.x - r * 1.4f, at.y + r)
            lineTo(mid.x, mid.y + r * 1.4f)
            close()
        }, Color(0xCC05081C))
        picture("earth", mid, r * 1.7f)
        drawArc(Color(0x99060A22), 90f, 180f, true, mid - Offset(r * 1.6f, r * 1.6f), Size(r * 3.2f, r * 3.2f))
        if (hint.visible) wish.days.forEach { drawCircle(Color(0xFFFFC23C), r * 1.3f, spot(it), style = Stroke(5.dp.toPx())) }
        // The side of the moon that faces the sun is always lit.
        picture("moon_full", at, r)
        drawArc(Color(0xDD0E1433), 90f, 180f, true, at - Offset(r, r), Size(r * 2, r * 2))
        drawCircle(if (done) Color(0xFFFFD35A) else Color.White, r * 1.15f, at, style = Stroke(3.dp.toPx()))
    }
}

@Composable
private fun Arrow(sign: String, tag: String, lit: Boolean, act: () -> Unit) = Box(Modifier.size(84.dp, 52.dp).background(Color(if (lit) 0xFFFFC23C else 0xFFD9DEF7), RoundedCornerShape(16.dp)).answerClick(onPreview = {}, onClick = act).testTag(tag), Alignment.Center) { Line(sign, 22.sp, lines = 1) }
