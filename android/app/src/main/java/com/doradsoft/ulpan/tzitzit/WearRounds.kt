package com.doradsoft.ulpan.tzitzit

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val sumQuestion = Reading("אי|פה ה|מצ|וות?", "ʔˈej|fo ha|mits|vˈot")
private val all613 = Reading("תר|י״ג מצ|וות!", "taʁ|jˈaɡ mits|vˈot")
private val notCounted = Reading("לא ב|חש|בון", "lˈo ba|χeʃ|bˈon")
private val dawnQuestion = Reading("מ|תי מ|בר|כים?", "ma|tˈaj me|vaʁ|χˈim")
private val stillDark = Reading("ע|ד|יין ח|שוך", "ʔa|dˈa|jin χˈo|ʃeχ")
private val blessNow = Reading("מ|בר|כים", "me|vaʁ|χˈim")
private val whichWords = Reading("אי|זו ב|ר|כה עכ|שיו?", "ʔˈej|zo be|ʁa|χˈa ʔaχ|ʃˈav")
private val goodMorning = Reading("בו|קר טוב!", "bˈo|keʁ tˈov")
private val inspectQuestion = Reading("אי|פה ה|צי|צית פסו|לה?", "ʔˈej|fo ha|tsi|tsˈit psu|lˈa")
private val thisIsFit = Reading("היא כש|רה", "hˈi kʃe|ʁˈa")
private val inspected = Reading("ב|דק|נו ה|כול!", "ba|dˈak|nu ha|kˈol")
private val thirdQuestion = Reading("עד אי|פה כור|כים?", "ʔˈad ʔˈej|fo koʁ|χˈim")
private val thirdDone = Reading("שליש ו|שני שלי|שים!", "ʃlˈiʃ u|ʃnˈej ʃli|ʃˈim")
private val shorter = Reading("פ|חות כרי|כות", "pa|χˈot kʁi|χˈot")
private val longer = Reading("יו|תר כרי|כות", "jo|tˈeʁ kʁi|χˈot")

/** Something on the ציצית with a number. The word, the strings and the knots make 613. */
internal enum class Part(val reading: Reading, val number: Int, val counts: Boolean) {
    WORD(Reading("צי|צית", "tsi|tsˈit"), 600, true),
    STRINGS(Reading("חו|טים", "χu|tˈim"), 8, true),
    KNOTS(Reading("קש|רים", "kʃa|ʁˈim"), 5, true),
    CORNERS(Reading("כנ|פות", "kna|fˈot"), 4, false),
    TURNS(Reading("כרי|כות", "kʁi|χˈot"), 39, false),
}

/** What Rashi counts on the ציצית until it is 613, like the commandments. */
internal class SumRound(random: Random) : Challenge {
    val parts = Part.entries.shuffled(random)
    override val question = sumQuestion
    override val source = "רש״י: הגימטרייה של ציצית, החוטים והקשרים"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = parts.map { it.reading } + notCounted
    override val completionReading get() = all613
    override val missReading get() = notCounted
    override val varietyKey get() = parts.joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 540.dp
    override val progressValue get() = found.size

    internal var found by mutableStateOf(emptyList<Part>())
        private set
    private var missed by mutableStateOf<Part?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun add(part: Part): Boolean? {
        if (part in found) return null
        hint.dismiss()
        if (!part.counts) {
            missed = part
            attempt++
            return false
        }
        found = found + part
        return if (found.size == 3) true else null
    }

    override fun onNumber(index: Int): Boolean? = parts.getOrNull(index)?.let(::add)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        val sum by animateIntAsState(if (solved) 613 else found.sumOf { it.number }, tween(700), label = "sum")
        fun give(part: Part) {
            if (solved) return
            val result = add(part)
            if (result == null) reader.preview(part.reading) else answer(result)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2F4F8A), Color(0xFF5B7FB8)))).border(if (over) 5.dp else 0.dp, if (over) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(24.dp))
                .onGloballyPositioned { places[Unit] = it.boundsInRoot() }.testTag("sum")) {
                Canvas(Modifier.fillMaxSize()) { tassel(Offset(size.width * 0.18f, size.height * 0.06f), size.height * 0.88f, wide = minOf(size.height * 0.06f, size.width * 0.07f), sway = sin(clock.floatValue * 2) * 6.dp.toPx()) }
                Column(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(0.62f).padding(10.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Box(Modifier.size(170.dp, 96.dp).background(if (sum == 613) Color(0xFFFFD35A) else Color(0xFFFFFDF6), RoundedCornerShape(20.dp)), Alignment.Center) { Line("$sum", 54.sp, lines = 1) }
                    Line("613", 30.sp, color = Color(0x99FFFFFF), lines = 1)
                    for (part in if (solved) Part.entries.filter { it.counts } else found) Line("${part.reading.text} ${part.number}", 22.sp, Modifier.width(170.dp).background(Color(0x33FFFFFF), RoundedCornerShape(12.dp)).padding(6.dp), Color.White, 1)
                }
            }
            if (!solved) Hand(parts.indices.toList(), { parts[it] !in found }, 78.dp, 3) { i, modifier ->
                val part = parts[i]
                DragCard("part-$part", part.reading, hint.visible && part.counts, if (missed == part) shake.value else 0f, places, reader, { over = it != null }, { give(part) }, { give(part) }, modifier, words = true) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Line("${part.number}", 26.sp, lines = 1)
                        Line(part.reading.text, 17.sp, lines = 1)
                    }
                }
            }
        }
    }
}

/** The sun is pulled up until blue and white can be told apart, and then every garment gets its blessing. */
internal class DawnRound(val mirrored: Boolean) : Challenge {
    override val question get() = if (morning) whichWords else dawnQuestion
    override val source get() = if (morning) "טלית קטן, וטלית גדול שמתעטפים בה" else "משיכיר בין תכלת ללבן. משכו את השמש"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(blessNow, stillDark) + Wrap.entries.flatMap { listOf(it.blessing, it.garment.reading) }
    override val completionReading get() = goodMorning
    override val missReading get() = missed
    override val varietyKey get() = "dawn$mirrored"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = given.size + if (morning) 1 else 0

    internal var light by mutableFloatStateOf(0f)
        private set
    internal var morning by mutableStateOf(false)
        private set
    internal var given by mutableStateOf(emptySet<Wrap>())
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun rise(by: Float) {
        if (morning) return
        hint.dismiss()
        light = (light + by).coerceIn(0f, 1f)
    }

    internal fun bless(): Boolean? {
        if (morning) return null
        hint.dismiss()
        if (light < SEEN) {
            missed = stillDark
            attempt++
            return false
        }
        morning = true
        return null
    }

    internal fun give(words: Wrap, to: Wrap): Boolean? {
        if (!morning || words in given) return null
        hint.dismiss()
        if (words != to) {
            missed = to.garment.reading
            attempt++
            return false
        }
        given = given + words
        return if (given.size == Wrap.entries.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(Wrap.entries.map { it.garment.picture })
        val clock = rememberSceneClock()
        val places = remember { mutableStateMapOf<Wrap, Rect>() }
        var over by remember { mutableStateOf<Wrap?>(null) }
        var picked by remember { mutableStateOf<Wrap?>(null) }
        val shake = rememberShake(attempt)
        val day by animateFloatAsState(if (morning || solved) 1f else light, tween(if (morning) 900 else 60), label = "day")
        val wraps = if (mirrored) Wrap.entries.reversed() else Wrap.entries
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).teaches("sun", !morning && !solved, 0.8f to 0.88f, 0.8f to 0.4f).pointerInput(Unit) {
                    detectVerticalDragGestures { change, move ->
                        change.consume()
                        rise(-move / size.height * 1.3f)
                    }
                }.testTag("sky")) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFF070B22), Color(0xFF8FD3F4), day), lerp(Color(0xFF1A2148), Color(0xFFFFE0A3), day))))
                        for (i in 0..16) drawCircle(Color.White, (1.3f + i % 3 * 0.6f).dp.toPx(), Offset(size.width * (i * 37 % 100) / 100f, size.height * (4 + i * 23 % 50) / 100f), (1 - day * 2.2f).coerceIn(0f, 1f))
                        val sun = Offset(size.width * 0.8f, size.height * (0.92f - 0.62f * day))
                        val r = minOf(size.width, size.height) * 0.1f
                        drawCircle(Brush.radialGradient(listOf(Color(0xAAFFD36B), Color(0x00FFD36B)), sun, r * 3), r * 3, sun)
                        drawCircle(Color(0xFFFFD35A), r, sun)
                        if (hint.visible && !morning && light < SEEN) drawLine(Color(0xFFFFC23C), sun - Offset(0f, r * 1.4f), sun - Offset(0f, r * 3), 8.dp.toPx(), StrokeCap.Round)
                        drawOval(lerp(Color(0xFF0D1428), Color(0xFF8CC56A), day), Offset(-size.width * 0.3f, size.height * 0.74f), Size(size.width * 1.2f, size.height * 0.6f))
                        drawOval(lerp(Color(0xFF121A32), Color(0xFF6FAE4A), day), Offset(size.width * 0.35f, size.height * 0.8f), Size(size.width, size.height * 0.5f))
                        // In the dark both threads look the same.
                        if (!morning && !solved) {
                            val seen = ((light - 0.42f) / 0.28f).coerceIn(0f, 1f)
                            val dark = lerp(Color(0xFF2A3050), Color(0xFF6A7088), light)
                            for ((x, color) in listOf(0.3f to Color(0xFF2456C8), 0.52f to Color(0xFFFFFDF4))) for (part in 0..1) {
                                val sway = sin(clock.floatValue * 1.6f + x * 9) * 8.dp.toPx()
                                drawPath(Path().apply {
                                    moveTo(size.width * x, 0f)
                                    cubicTo(size.width * x - 26.dp.toPx(), size.height * 0.25f, size.width * x + 26.dp.toPx() + sway, size.height * 0.45f, size.width * x + sway, size.height * 0.7f)
                                }, if (part == 0) lerp(dark, Color.Black, 0.25f) else lerp(dark, color, seen), style = Stroke(if (part == 0) 26.dp.toPx() else 20.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                    }
                    if (morning || solved) Row(Modifier.fillMaxSize().padding(10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        for (wrap in wraps) {
                            val done = solved || wrap in given
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (over == wrap || hint.visible && !done && picked == wrap) Color(0x99FFC23C) else Color(0x44FFFFFF)).onGloballyPositioned { places[wrap] = it.boundsInRoot() }
                                .answerClick(onPreview = { reader.preview(wrap.garment.reading) }) { picked?.let { act(give(it, wrap)) } ?: reader.preview(wrap.garment.reading) }.padding(8.dp).testTag("wrap-$wrap"), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(pictures.getValue(wrap.garment.picture), null, Modifier.widthIn(max = 220.dp).fillMaxWidth().aspectRatio(1f))
                                Line(wrap.garment.reading.text, 19.sp, lines = 1)
                                Line(if (done) wrap.blessing.text else "", 17.sp, Modifier.heightIn(min = 44.dp), Color(0xFF2F4F8A))
                            }
                        }
                    }
                }
            }
            if (!solved) {
                if (!morning) Pressable(Modifier.align(Alignment.CenterHorizontally).width(200.dp).height(84.dp).graphicsLayer { translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value }, if (hint.visible && light >= SEEN) Color(0xFFE79D13) else Color.White, Color(0x33000000), tag = "bless", onPreview = { reader.preview(blessNow) }, onClick = { act(bless()) }) {
                    Box(Modifier.fillMaxSize(), Alignment.Center) { Line(blessNow.text, 26.sp, lines = 1) }
                } else Hand(Wrap.entries.indices.toList(), { Wrap.entries[it] !in given }, 84.dp, 2) { i, modifier ->
                    val words = Wrap.entries[i]
                    DragCard("words-$words", words.blessing, picked == words, shake.value, places, reader, { over = it }, { act(give(words, it)) }, {
                        picked = words
                        reader.preview(words.blessing)
                    }, modifier, words = true) { Line(words.blessing.text, 20.sp, Modifier.padding(6.dp)) }
                }
            }
        }
    }

    companion object { const val SEEN = 0.5f }
}

/** Four corners of one garment, close up. Every one that is not fit is found, by its strings or by the place of its hole. */
internal class InspectRound(val corners: List<State>) : Challenge {
    override val question = inspectQuestion
    override val source = "חוט שלם שנקרע, וחור עד שלושה אגודלים מהקצה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(thisIsFit)
    override val completionReading get() = inspected
    override val missReading get() = thisIsFit
    override val varietyKey get() = corners.joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = found.size

    internal var found by mutableStateOf(emptySet<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(index: Int): Boolean? {
        if (index in found) return null
        hint.dismiss()
        if (corners[index].fit) {
            missed = index
            attempt++
            return false
        }
        found = found + index
        return if (found.size == corners.count { !it.fit }) true else null
    }

    override fun onNumber(index: Int): Boolean? = if (index in corners.indices) pick(index) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                val columns = if (maxWidth > 620.dp) 4 else 2
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
                    for (row in corners.indices.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp)) {
                        for (i in row) {
                            val state = corners[i]
                            val done = i in found || solved && !state.fit
                            Canvas(Modifier.weight(1f).fillMaxHeight().graphicsLayer { translationX = if (missed == i) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f }.clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFF7FA9DC), Color(0xFF5B7FB8))))
                                .border(if (done || hint.visible && !state.fit) 6.dp else 0.dp, if (done) Color(0xFFE5432F) else if (hint.visible && !state.fit) Color(0xFFFFC23C) else Color.Transparent, RoundedCornerShape(20.dp))
                                .answerClick(onPreview = {}) { if (!solved) pick(i)?.let(answer) }.testTag("corner-$i").semantics { contentDescription = "כנף ${i + 1}" }) {
                                val edge = size.height * 0.36f
                                val thumb = size.height * 0.07f
                                val hole = Offset(size.width * 0.56f, edge - state.hole * thumb)
                                cloth(edge, hole, thumb * 0.28f)
                                // A ruler of thumbs, from the edge up.
                                for (mark in 0..4) drawLine(if (mark == 3) Color(0xFFE5432F) else Color(0xFF8E99A6), Offset(size.width, edge - mark * thumb), Offset(size.width * if (mark == 3) 0.8f else 0.88f, edge - mark * thumb), 3.dp.toPx())
                                val sway = sin(clock.floatValue * 1.7f + i) * 4.dp.toPx()
                                if (state.hole > 1) for (side in listOf(-1, 1)) drawLine(stringShade, hole, Offset(hole.x + side * thumb * 0.2f, edge), thumb * 0.2f, StrokeCap.Round)
                                tassel(Offset(hole.x, edge + thumb * 0.1f), size.height * 0.58f, ends = state.ends, wide = minOf(size.height * 0.055f, size.width * 0.1f), sway = sway)
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        /** One or two corners that are not fit, and always one with a short end, which is still fit. */
        fun deal(random: Random): InspectRound {
            val bad = State.entries.filter { !it.fit }.shuffled(random).take(1 + random.nextInt(2))
            return InspectRound((bad + State.SHORT + List(3 - bad.size) { State.WHOLE }).shuffled(random))
        }
    }
}

/** The last knot is pulled up or down until the windings are a third of the tassel and the loose strings are two thirds. */
internal class ThirdRound(val long: Boolean) : Challenge {
    override val question = thirdQuestion
    override val source = "שליש גדיל ושני שלישים ענף"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(shorter, longer)
    override val completionReading get() = thirdDone
    override val missReading get() = if (part > 1 / 3f) shorter else longer
    override val varietyKey get() = "third$long"
    override val hint = TimedHint(6000)
    override val minimumHeight = 540.dp
    override val progressValue get() = 0

    /** How much of the tassel is wound. */
    internal var part by mutableFloatStateOf(if (long) 0.72f else 0.12f)
        private set

    internal fun pull(by: Float) {
        hint.dismiss()
        part = (part + by).coerceIn(0.08f, 0.9f)
    }

    internal fun rest(): Boolean = abs(part - 1 / 3f) < 0.045f

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shown by animateFloatAsState(if (solved) 1 / 3f else part, tween(if (solved) 300 else 1), label = "part")
        val clock = rememberSceneClock()
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF7FA9DC), Color(0xFF5B7FB8)))).teaches("third", !solved) { size ->
                val wide = minOf(size.height * 0.06f, size.width * 0.12f)
                val at = Offset(size.width / 2 + wide * 2.4f, size.height * (0.12f + LONG * part) + wide * 0.3f)
                listOf(at, at + Offset(0f, size.height * 0.1f), at - Offset(0f, size.height * 0.1f))
            }.pointerInput(solved) {
                if (!solved) detectVerticalDragGestures(onDragEnd = { answer(rest()) }) { change, move ->
                    change.consume()
                    pull(move / size.height / LONG)
                }
            }.testTag("third").semantics { contentDescription = "${(part * 100).roundToInt()}%" }) {
                val top = size.height * 0.12f
                val height = size.height * LONG
                val wide = minOf(size.height * 0.06f, size.width * 0.12f)
                cloth(top, Offset(center.x, top * 0.6f), wide * 0.3f)
                tassel(Offset(center.x, top + wide * 0.3f), height, shown, wide = wide, sway = if (solved) sin(clock.floatValue * 2) * 5.dp.toPx() else 0f)
                val at = top + wide * 0.3f + height * shown
                if (!solved) {
                    drawCircle(Color(0xFFFFC23C), wide * 0.95f, Offset(center.x + wide * 2.4f, at))
                    for (side in listOf(-1, 1)) drawPath(Path().apply {
                        moveTo(center.x + wide * 2.4f, at + side * wide * 0.65f)
                        lineTo(center.x + wide * 2.05f, at + side * wide * 0.2f)
                        lineTo(center.x + wide * 2.75f, at + side * wide * 0.2f)
                        close()
                    }, Color.White)
                }
                if (hint.visible || solved) for (i in 0..3) drawLine(Color(0xFFFFE9A8), Offset(center.x - wide * 3.4f, top + wide * 0.3f + height * i / 3), Offset(center.x - wide * 2.2f, top + wide * 0.3f + height * i / 3), 4.dp.toPx(), StrokeCap.Round)
            }
        }
    }

    companion object { private const val LONG = 0.82f }
}
