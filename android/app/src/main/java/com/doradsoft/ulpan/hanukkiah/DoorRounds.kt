package com.doradsoft.ulpan.hanukkiah

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin

private val doorQuestion = Reading("אי|פה מד|לי|קים?", "ʔˈej|fo mad|li|kˈim")
private val streetSees = Reading("כל ה|ר|חוב רו|אה!", "kˈol ha|ʁe|χˈov ʁo|ʔˈe")
private val opposite = Reading("מול ה|מ|זו|זה", "mˈul ha|me|zu|zˈa")
private val higher = Reading("ג|בו|ה יו|תר", "ɡa|vˈo|a jo|tˈeʁ")
private val lower = Reading("נ|מוך יו|תר", "na|mˈuχ jo|tˈeʁ")
private val meetingQuestion = Reading("מה עו|שים קו|דם?", "mˈa ʔo|sˈim kˈo|dem")
private val happyHanukkah = Reading("ח|נו|כה ש|מ|ח!", "χa|nu|kˈa sa|mˈe|aχ")
private val match = Reading("גפ|רור", "ɡaf|ʁˈuʁ")
private val before = Reading("קו|דם", "kˈo|dem")
private val oilQuestion = Reading("כ|מה ש|מן צ|ריך?", "kˈa|ma ʃˈe|men tsa|ʁˈiχ")
private val enough = Reading("יש מס|פיק ש|מן!", "jˈeʃ mas|pˈik ʃˈe|men")
private val spilled = Reading("לא נש|אר ש|מן", "lˈo niʃ|ʔˈaʁ ʃˈe|men")
private val friday = Reading("ע|רב ש|בת", "ʔˈe|ʁev ʃa|bˈat")
private val weekday = Reading("יום חול", "jˈom χˈol")
private val olive = Reading("ש|מן ז|ית", "ʃˈe|men zˈa|jit")

/** The door of a house to the street. The hanukkiah goes opposite the mezuzah, over three טפחים and under ten. */
internal class DoorRound : Challenge {
    val goal = Spot(false, Level.LOW)
    override val question = doorQuestion
    override val source = "בפתח לרחוב, המקום המהודר. המספרים הם טפחים"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(opposite, higher, lower, Flame.HANUKKIAH.reading)
    override val completionReading get() = streetSees
    override val missReading get() = missed
    override val varietyKey get() = "door"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = 0

    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun put(spot: Spot): Boolean {
        hint.dismiss()
        if (spot == goal) return true
        missed = if (spot.right) opposite else if (spot.level == Level.FLOOR) higher else lower
        attempt++
        return false
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("hanukkiah", "mezuzah", "family", "child", "child_happy"))
        val places = remember { mutableStateMapOf<Spot, Rect>() }
        var over by remember { mutableStateOf<Spot?>(null) }
        val shake = rememberShake(attempt)
        val come by animateFloatAsState(if (solved) 1f else 0f, tween(1200), label = "crowd")
        fun give(spot: Spot) {
            if (!solved) answer(put(spot))
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("house"), Alignment.BottomCenter) {
                    val whole = maxHeight
                    val high = whole * 0.88f
                    val wide = minOf(maxWidth, high * 0.95f)
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color(0xFF8B7FA8))
                        val row = size.height / 13
                        for (y in 0..12) for (x in -1..(size.width / row / 2).toInt()) drawRoundRect(if ((x * 7 + y * 3) % 4 == 0) Color(0xFFA497BE) else Color(0xFF9A8DB6),
                            Offset(x * row * 2 + y % 2 * row + 1.dp.toPx(), y * row + 1.dp.toPx()), Size(row * 2 - 2.dp.toPx(), row - 2.dp.toPx()), CornerRadius(5.dp.toPx()))
                        drawRect(Color(0xFF6E6A86), Offset(0f, size.height * 0.96f), Size(size.width, size.height * 0.04f))
                    }
                    Row(Modifier.size(wide, high).padding(bottom = whole * 0.03f)) {
                        for (part in listOf(false, null, true)) if (part == null) Box(Modifier.weight(0.42f).fillMaxHeight()) {
                            Canvas(Modifier.fillMaxSize()) {
                                val frame = size.width * 0.1f
                                drawRoundRect(Color(0xFF6B4225), size = size, cornerRadius = CornerRadius(10.dp.toPx()))
                                drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE9B8), Color(0xFFFFCE7A))), Offset(frame, frame), Size(size.width - frame * 2, size.height - frame))
                                // The door stands open.
                                drawPath(Path().apply {
                                    moveTo(frame, frame)
                                    lineTo(size.width * 0.34f, size.height * 0.09f)
                                    lineTo(size.width * 0.34f, size.height * 0.95f)
                                    lineTo(frame, size.height)
                                }, Color(0xFF9C6236))
                            }
                            Image(pictures.getValue("mezuzah"), null, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = whole * 0.17f).width(26.dp).height(whole * 0.13f))
                        } else BoxWithConstraints(Modifier.weight(0.29f).fillMaxHeight()) {
                            val all = maxHeight
                            Column(Modifier.fillMaxSize()) {
                                for (level in Level.entries) {
                                    val spot = Spot(part, level)
                                    val lit = over == spot || hint.visible && !solved && spot == goal
                                    Box(Modifier.fillMaxWidth().weight(level.part).onGloballyPositioned { places[spot] = it.boundsInRoot() }.background(if (lit) Color(0x99FFC23C) else Color(0x22FFFFFF)).border(1.dp, Color(0x66FFFFFF))
                                        .answerClick(enabled = !solved, onPreview = { reader.preview(level.reading) }) { give(spot) }.testTag("spot-$part-$level"))
                                }
                            }
                            // The ruler of the wall is beside the door.
                            for ((number, at) in listOf(10 to Level.HIGH.part, 3 to 1 - Level.FLOOR.part)) Box(Modifier.align(if (part) Alignment.TopStart else Alignment.TopEnd).offset(y = all * at - 14.dp).size(34.dp, 28.dp)
                                .background(Color(0xFFFFF6DC), RoundedCornerShape(8.dp)), Alignment.Center) { Line("$number", 18.sp, lines = 1) }
                            if (solved && !part) Image(pictures.getValue("hanukkiah"), null, Modifier.align(Alignment.TopCenter).offset(y = all * (Level.HIGH.part + 0.02f)).fillMaxWidth().height(all * (Level.LOW.part - 0.03f)))
                        }
                    }
                    if (come > 0) {
                        val tall = maxHeight * 0.4f
                        Box(Modifier.align(Alignment.BottomEnd).offset(x = tall * (1 - come))) { Image(pictures.getValue("family"), null, Modifier.height(tall)) }
                    }
                }
            }
            if (!solved) Hand(listOf(0), { true }, 112.dp, 3) { _, modifier ->
                DragCard("hanukkiah-card", Flame.HANUKKIAH.reading, false, shake.value, places, reader, { over = it }, { give(it) }, {}, modifier) { Image(pictures.getValue("hanukkiah"), null, Modifier.fillMaxSize().padding(8.dp)) }
            }
        }
    }
}

/** Hanukkah and Shabbat on one table. The match goes from one thing to the next in their order. */
internal class MeetingRound(val meeting: Meeting, val mirrored: Boolean) : Challenge {
    val things = if (mirrored) meeting.order.reversed() else meeting.order.drop(1) + meeting.order[0]
    override val question = meetingQuestion
    override val source get() = meeting.source
    override val autoReadings get() = listOf(meeting.title)
    override val readings get() = things.map { it.reading } + meeting.title + match + meeting.order.map { before + it.reading }
    override val completionReading get() = happyHanukkah
    override val missReading get() = before + meeting.order[done.coerceAtMost(meeting.order.lastIndex)].reading
    override val varietyKey get() = "$meeting$mirrored"
    override val hint = TimedHint(6000)
    override val minimumHeight = 500.dp
    override val progressValue get() = done

    internal var done by mutableIntStateOf(0)
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun act(thing: Flame): Boolean? {
        val at = meeting.order.indexOf(thing)
        if (at < done) return null
        hint.dismiss()
        if (at > done) {
            attempt++
            return false
        }
        done++
        return if (done == meeting.order.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = things.getOrNull(index)?.let(::act)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(things.map { it.picture } + "match")
        val clock = rememberSceneClock()
        val places = remember { mutableStateMapOf<Flame, Rect>() }
        var over by remember { mutableStateOf<Flame?>(null) }
        val shake = rememberShake(attempt)
        val glow by animateFloatAsState(if (solved) 1f else done / meeting.order.size.toFloat(), tween(900), label = "glow")
        fun give(thing: Flame) {
            if (solved) return
            val result = act(thing)
            if (result == null) reader.preview(thing.reading) else answer(result)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Line(meeting.title.text, 21.sp, Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(meeting.title) }) { reader.preview(meeting.title) }.padding(vertical = 7.dp, horizontal = 8.dp).testTag("title"), Color.White, 2)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(lerp(Color(0xFF7A6C98), Color(0xFFFFE0A0), 0.15f + 0.7f * glow))
                        val window = Size(minOf(size.width * 0.44f, size.height * 0.6f), size.height * 0.36f)
                        val at = Offset(center.x - window.width / 2, size.height * 0.05f)
                        drawRoundRect(Color(0xFF8A5B36), at - Offset(8.dp.toPx(), 8.dp.toPx()), Size(window.width + 16.dp.toPx(), window.height + 16.dp.toPx()), CornerRadius(10.dp.toPx()))
                        drawRect(Brush.verticalGradient(if (meeting.stars) listOf(Color(0xFF101739), Color(0xFF3B4380)) else listOf(Color(0xFF7D8CC8), Color(0xFFFFB066)), at.y, at.y + window.height), at, window)
                        if (meeting.stars) for ((i, p) in listOf(Offset(0.2f, 0.3f), Offset(0.6f, 0.2f), Offset(0.8f, 0.6f)).withIndex()) drawCircle(Color(0xFFFFF3B8), window.height * (0.035f + 0.008f * sin(clock.floatValue * 3 + i)), at + Offset(window.width * p.x, window.height * p.y))
                        else drawCircle(Color(0xFFFFD35A), window.height * 0.15f, at + Offset(window.width * 0.7f, window.height * 0.74f))
                        drawRect(Color(0xFFFDFBF4), Offset(0f, size.height * 0.72f), Size(size.width, size.height * 0.28f))
                        for (i in 0..24) drawCircle(Color(0xFFE8E1D0), size.width / 46, Offset(size.width * i / 24, size.height * 0.98f))
                    }
                    val wide = maxWidth
                    val high = maxHeight
                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = high * 0.1f, start = 10.dp, end = 10.dp).widthIn(max = 700.dp).fillMaxWidth().height(minOf(high * 0.52f, wide * 0.48f)), Arrangement.spacedBy(8.dp)) {
                        for (thing in things) {
                            val lit = solved || meeting.order.indexOf(thing) < done
                            val near = over == thing || hint.visible && !solved && meeting.order.getOrNull(done) == thing
                            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(if (near) Color(0x99FFC23C) else Color.Transparent).onGloballyPositioned { places[thing] = it.boundsInRoot() }
                                .answerClick(onPreview = { reader.preview(thing.reading) }) { give(thing) }.testTag("thing-$thing").semantics { contentDescription = thing.reading.text }, Alignment.BottomCenter) {
                                Image(pictures.getValue(thing.picture), null, Modifier.fillMaxSize().padding(4.dp).graphicsLayer {
                                    scaleX = if (lit) 1f + 0.015f * sin(clock.floatValue * 4) else 0.94f
                                    scaleY = scaleX
                                }, Alignment.BottomCenter, colorFilter = if (lit) null else ColorFilter.tint(Color(0xFF5C5470)))
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(listOf(0), { true }, 100.dp, 3) { _, modifier ->
                DragCard("match-card", match, false, shake.value, places, reader, { over = it }, { give(it) }, {}, modifier) { Image(pictures.getValue("match"), null, Modifier.fillMaxSize().padding(8.dp)) }
            }
        }
    }
}

/**
 * Olive oil for the cups of tonight. It has to burn half an hour after the stars come out, and before Shabbat the lighting is an hour before
 * them. The jug has a little more than all the cups need, so a cup that gets much more leaves nothing for the others.
 */
internal class OilRound(val eve: Boolean, val cups: Int) : Challenge {
    /** The hours that the oil must burn. */
    val need = if (eve) 1.5f else 0.5f
    private val full = cups * need + if (eve) 0.8f else 0.4f
    override val question = oilQuestion
    override val source = "צריך לדלוק עד חצי שעה אחרי צאת הכוכבים"
    override val autoReadings get() = listOf(if (eve) friday else weekday)
    override val readings get() = listOf(if (eve) friday else weekday, olive, spilled)
    override val completionReading get() = enough
    override val missReading get() = spilled
    override val varietyKey get() = "$eve$cups"
    override val hint = TimedHint(9000)
    override val minimumHeight = 560.dp
    override val progressValue get() = levels.count { it >= need }

    /** The hours of oil in every cup, and what is still in the jug. */
    internal var levels by mutableStateOf(List(cups) { 0f })
        private set
    internal var jug by mutableFloatStateOf(full)
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun pour(cup: Int, hours: Float): Boolean? {
        if (levels.all { it >= need }) return null
        hint.dismiss()
        val some = minOf(hours, jug, MOST - levels[cup])
        levels = levels.toMutableList().also { it[cup] += some }
        jug -= some
        if (levels.all { it >= need }) return true
        if (levels.sumOf { (need - it).coerceAtLeast(0f).toDouble() } <= jug + 0.001) return null
        // The rest cannot be filled any more, so the jug starts again.
        levels = List(cups) { 0f }
        jug = full
        attempt++
        return false
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val shake = rememberShake(attempt)
        var pouring by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(pouring) {
            val cup = pouring ?: return@LaunchedEffect
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val result = pour(cup, (now - last) / 1e9f * SPEED)
                last = now
                if (result != null) {
                    pouring = null
                    answer(result)
                    break
                }
            }
        }
        val burn by animateFloatAsState(if (solved) 1f else 0f, tween(1500), label = "burn")
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                Times(eve)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(lerp(Color(0xFFBFD9E8), Color(0xFF2C3568), burn))) {
                    val high = maxHeight
                    val slot = minOf((maxWidth - 20.dp) / cups, 190.dp)
                    Canvas(Modifier.fillMaxSize()) { drawRect(Color(0xFF9C6B3F), Offset(0f, size.height * 0.9f), Size(size.width, size.height * 0.1f)) }
                    // The jug hangs over the cup that it fills.
                    val at by animateFloatAsState((pouring ?: 0).toFloat(), tween(160), label = "jug")
                    val left = (maxWidth - slot * cups) / 2
                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = high * 0.09f).height(high * 0.62f)) {
                        for (cup in 0 until cups) Canvas(Modifier.width(slot).fillMaxHeight().testTag("cup-$cup").semantics { contentDescription = "כוס ${cup + 1}" }.pointerInput(cup, solved) {
                            if (!solved) awaitEachGesture {
                                awaitFirstDown().consume()
                                pouring = cup
                                waitForUpOrCancellation()
                                pouring = null
                            }
                        }) {
                            val wide = minOf(size.width * 0.62f, size.height * 0.5f)
                            val tall = size.height * 0.86f
                            val x = (size.width - wide) / 2
                            val bottom = size.height * 0.98f
                            fun y(hours: Float) = bottom - tall * hours / MOST
                            val level = if (solved && levels[cup] < need) need else levels[cup]
                            drawRoundRect(Color(0x55FFFFFF), Offset(x, bottom - tall), Size(wide, tall), CornerRadius(12.dp.toPx()))
                            if (level > 0) {
                                drawRoundRect(Color(0xFFD9B21E), Offset(x, y(level)), Size(wide, bottom - y(level)), CornerRadius(12.dp.toPx()))
                                drawOval(Color(0xFFF2D65A), Offset(x, y(level) - 5.dp.toPx()), Size(wide, 10.dp.toPx()))
                            }
                            for (half in 1..4) drawLine(Color(0xFF3A4250), Offset(x, y(half * 0.5f)), Offset(x + wide * if (half % 2 == 0) 0.4f else 0.24f, y(half * 0.5f)), 3.dp.toPx())
                            if (hint.visible && !solved) drawLine(Color(0xFFE5432F), Offset(x - 8.dp.toPx(), y(need)), Offset(x + wide + 8.dp.toPx(), y(need)), 4.dp.toPx())
                            drawRoundRect(Color.White, Offset(x, bottom - tall), Size(wide, tall), CornerRadius(12.dp.toPx()), style = Stroke(4.dp.toPx()))
                            if (pouring == cup) drawLine(Color(0xFFE8C63A), Offset(size.width / 2, -size.height * 0.2f), Offset(size.width / 2, y(level)), (6 + sin(clock.floatValue * 20)).dp.toPx(), StrokeCap.Round)
                            if (burn > 0) flame(Offset(size.width / 2, y(level)), wide * 0.6f * burn, clock.floatValue)
                        }
                    }
                    for (half in listOf(1 to "½", 2 to "שעה", 3 to "1½", 4 to "שעתיים")) Line(half.second, 15.sp, Modifier.align(Alignment.BottomStart).padding(bottom = high * (0.09f + 0.62f * (0.02f + 0.86f * half.first / 2 / MOST)) - 12.dp)
                        .offset(x = left + slot / 2 + minOf(slot * 0.62f, high * 0.31f) * 0.5f - 62.dp).width(62.dp), lines = 1)
                    if (!solved) Canvas(Modifier.offset(x = left + slot * at, y = high * 0.02f).size(slot, high * 0.24f).graphicsLayer { translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value }.answerClick(onPreview = { reader.preview(olive) }) { reader.preview(olive) }
                        .semantics { contentDescription = olive.text }) { jug(jug / full, pouring != null) }
                }
            }
        }
    }

    private fun DrawScope.jug(left: Float, tipped: Boolean) {
        val h = size.height * 0.92f
        val w = h * 0.8f
        val x = (size.width - w) / 2
        val clay = Color(0xFFB8673F)
        drawOval(clay, Offset(x, h * 0.2f), Size(w, h * 0.76f))
        drawRect(clay, Offset(x + w * 0.34f, 0f), Size(w * 0.32f, h * 0.34f))
        drawOval(Color(0xFF8E4A28), Offset(x + w * 0.28f, -h * 0.02f), Size(w * 0.44f, h * 0.12f))
        drawArc(clay, -90f, 180f, false, Offset(x + w * 0.62f, h * 0.1f), Size(w * 0.42f, h * 0.46f), style = Stroke(w * 0.08f))
        // A strip of glass shows what is left.
        val top = h * 0.36f
        val tall = h * 0.5f
        drawRoundRect(Color(0xFF5A2F1A), Offset(x + w * 0.4f, top), Size(w * 0.2f, tall), CornerRadius(w * 0.08f))
        drawRoundRect(Color(0xFFF2D65A), Offset(x + w * 0.4f, top + tall * (1 - left)), Size(w * 0.2f, tall * left), CornerRadius(w * 0.08f))
        if (tipped) drawOval(Color(0xFFE8C63A), Offset(size.width / 2 - 5.dp.toPx(), h * 0.94f), Size(10.dp.toPx(), h * 0.1f))
    }

    companion object {
        const val MOST = 2.3f
        const val SPEED = 0.42f
    }
}

/** The evening from left to right: when the lights are lit, and when the stars come out. */
@Composable
private fun Times(eve: Boolean) = Row(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFFB066), Color(0xFF5B5A9E), Color(0xFF141B44)))).testTag("times"), verticalAlignment = Alignment.CenterVertically) {
    val times = if (eve) listOf("16:15" to "מדליקים", "17:15" to "צאת הכוכבים") else listOf("17:15" to "צאת הכוכבים, מדליקים")
    for ((time, name) in times) Column(Modifier.weight(1f), Arrangement.Center, Alignment.CenterHorizontally) {
        Line(time, 25.sp, color = Color.White, lines = 1)
        Line(name, 16.sp, color = Color.White, lines = 1)
    }
}
