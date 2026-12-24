package com.doradsoft.ulpan.clock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** A journey through time has a start, a length and an end, and the player finds the missing one. Keep in sync with SwiftUI. */
internal enum class Missing(val question: Reading, val source: String) {
    END(Reading("מ|תי מ|סיי|מים?", "ma|tˈaj me|saj|mˈim"), "גררו את התמונה על קו הזמן אל שעת הסיום"),
    START(Reading("מ|תי מת|חי|לים?", "ma|tˈaj mat|χi|lˈim"), "גררו את התמונה אחורה על קו הזמן אל שעת ההתחלה"),
    LENGTH(Reading("כ|מה זמן זה לו|ק|ח?", "kˈa|ma zmˈan ze lo|kˈe|aχ"), "כוונו את הטיימר לזמן שעובר משעת ההתחלה עד שעת הסיום"),
}

internal enum class Story(val start: Reading, val lengths: List<Reading>, val end: Reading, val picture: String) {
    TRAIN(Reading("ה|ר|כ|בת יו|צאת:", "ha|ʁa|kˈe|vet jo|tsˈet"), listOf(Reading("ה|נ|סי|עה:", "ha|ne|si|ʔˈa")),
        Reading("ה|ר|כ|בת מ|גי|עה:", "ha|ʁa|kˈe|vet ma|ɡi|ʔˈa"), "train"),
    BREAD(Reading("ה|ל|חם נכ|נס ל|ת|נור:", "ha|lˈe|χem niχ|nˈas la|ta|nˈuʁ"), listOf(Reading("ה|א|פי|יה:", "ha|ʔa|fi|jˈa")),
        Reading("ה|ל|חם מו|כן:", "ha|lˈe|χem mu|χˈan"), "bread"),
    RIDE(Reading("יו|צאים לר|כוב:", "jo|tsʔˈim liʁ|kˈov"), listOf(Reading("ה|ר|כי|בה:", "ha|ʁe|χi|vˈa")),
        Reading("חוז|רים ה|בי|תה:", "χoz|ʁˈim ha|bˈaj|ta"), "bicycle"),
    MATCH(Reading("ה|מש|חק מת|חיל:", "ha|mis|χˈak mat|χˈil"), listOf(Reading("ה|מש|חק נמ|שך:", "ha|mis|χˈak nim|ʃˈaχ")),
        Reading("ה|מש|חק נג|מר:", "ha|mis|χˈak niɡ|mˈaʁ"), "ball"),
    BOOK(Reading("מת|חי|לים לק|רוא:", "mat|χi|lˈim lik|ʁˈo"), listOf(Reading("ה|קרי|אה:", "ha|kʁi|ʔˈa")),
        Reading("מ|סיי|מים לק|רוא:", "me|saj|mˈim lik|ʁˈo"), "book"),
    CANDLES(Reading("מת|חי|לים ל|הת|כו|נן:", "mat|χi|lˈim le|hit|ko|nˈen"), listOf(Reading("ה|ה|כ|נות:", "ha|ha|χa|nˈot")),
        Reading("מד|לי|קים נ|רות:", "mad|li|kˈim ne|ʁˈot"), "candle"),
    WAIT(Reading("מ|גי|עים ל|ת|ח|נה:", "ma|ɡi|ʔˈim la|ta|χa|nˈa"), listOf(Reading("מ|ח|כים:", "me|χa|kˈim")),
        Reading("ה|ר|כ|בת יו|צאת:", "ha|ʁa|kˈe|vet jo|tsˈet"), "train"),
    ERRAND(Reading("יו|צאים מ|ה|ב|ית:", "jo|tsʔˈim me|ha|bˈa|jit"), listOf(Reading("ה|נ|סי|עה:", "ha|ne|si|ʔˈa"), Reading("ב|ח|נות:", "ba|χa|nˈut")),
        Reading("מ|סיי|מים:", "me|saj|mˈim"), "car"),
}

private val hourWord = Reading("ש|עה", "ʃa|ʔˈa")
private val lengthWords = mapOf(
    15 to Reading("ר|בע ש|עה", "ʁˈe|va ʃa|ʔˈa"), 30 to Reading("ח|צי ש|עה", "χa|tsˈi ʃa|ʔˈa"),
    45 to Reading("שלו|שת רב|עי ש|עה", "ʃlˈo|ʃet ʁiv|ʔˈej ʃa|ʔˈa"), 60 to hourWord,
    75 to Reading("ש|עה ו|ר|בע", "ʃa|ʔˈa va|ʁˈe|va"), 90 to Reading("ש|עה ו|ח|צי", "ʃa|ʔˈa va|χˈe|tsi"),
    120 to Reading("ש|ע|תיים", "ʃe|ʔa|tˈajim"), 150 to Reading("ש|ע|תיים ו|ח|צי", "ʃe|ʔa|tˈajim va|χˈe|tsi"), 180 to Reading("ש|לוש ש|עות", "ʃa|lˈoʃ ʃa|ʔˈot"),
)

private val signs = mapOf(Story.WAIT to Reading("ר|כ|בת ל|חי|פה", "ʁa|kˈe|vet le|χˈej|fa"), Story.TRAIN to Reading("ר|כ|בת ל|אש|דוד", "ʁa|kˈe|vet le|ʔaʃ|dˈod"))

/** A length of time in words. */
internal fun lengthOfTime(minutes: Int): Reading = lengthWords[minutes] ?: run {
    val (spelling, sound) = clockNumber(minutes % 60)
    when (minutes / 60) {
        0 -> Reading("$spelling ד|קות", "$sound da|kˈot")
        1 -> Reading("ש|עה ו|$spelling ד|קות", "ʃa|ʔˈa ve|$sound da|kˈot")
        else -> Reading("ש|ע|תיים ו|$spelling ד|קות", "ʃe|ʔa|tˈajim ve|$sound da|kˈot")
    }
}

/** The colors of the time that passes. A story with two lengths uses both. */
internal val timeColors = listOf(Color(0xFFF2B33D), Color(0xFF63B7A4))

internal fun journeyRounds(level: Difficulty, random: Random): List<Challenge> {
    val stories = listOf(Story.TRAIN, Story.BREAD, Story.RIDE, Story.MATCH, Story.BOOK).shuffled(random)
    fun one(missing: Missing, story: Story, start: Int, lengths: List<Int>, step: Int, full: Boolean = false) =
        JourneyRound(missing, story, start, lengths, step, full, lead = if (step == 5) 0 else random.nextInt(0, 2))
    fun hour(from: Int, to: Int) = random.nextInt(from, to + 1) * 60
    return when (level) {
        Difficulty.LITTLE -> {
            val lengths = listOf(30, 90, 120).shuffled(random)
            listOf(one(Missing.END, stories[0], hour(8, 11), listOf(60), 30), one(Missing.LENGTH, stories[1], hour(14, 16), listOf(lengths[0]), 30),
                one(Missing.END, stories[2], hour(8, 10) + 30, listOf(lengths[1]), 30), one(Missing.LENGTH, stories[3], hour(14, 15) + 30, listOf(lengths[2]), 30),
                one(Missing.END, stories[4], hour(15, 16), listOf(30), 30))
        }
        Difficulty.BIG -> {
            val candles = hour(16, 18) + listOf(15, 30, 45).random(random)
            val getReady = listOf(45, 75, 90).random(random)
            listOf(one(Missing.END, stories[0], hour(8, 11) + 45, listOf(30), 15), one(Missing.LENGTH, stories[1], hour(14, 16) + 15, listOf(listOf(45, 75).random(random)), 15),
                one(Missing.START, Story.CANDLES, candles - getReady, listOf(getReady), 15),
                one(Missing.LENGTH, stories[2], hour(9, 11) + 45, listOf(listOf(30, 90).random(random)), 15),
                one(Missing.END, stories[3], hour(14, 16) + 30, listOf(listOf(45, 75).random(random)), 15))
        }
        else -> {
            fun five(from: Int, to: Int) = random.nextInt(from / 5, to / 5 + 1) * 5
            listOf(one(Missing.LENGTH, Story.WAIT, hour(14, 18) + five(40, 55), listOf(five(20, 35)), 5, true),
                one(Missing.END, Story.TRAIN, 23 * 60 + five(35, 50), listOf(five(30, 50)), 5, true),
                one(Missing.START, Story.CANDLES, hour(16, 17) + five(5, 25), listOf(five(35, 55)), 5, true),
                one(Missing.END, Story.ERRAND, hour(14, 17) + five(5, 25), listOf(five(15, 25), five(30, 40)), 5, true),
                one(Missing.LENGTH, stories.last { it != Story.TRAIN }, hour(12, 16) + five(25, 50), listOf(five(65, 85)), 5, true))
        }
    }
}

/** One line of the story: a label and a time, a length, or the missing thing. */
internal class StoryLine(val label: Reading, val value: Reading?, val shown: String) {
    val reading = if (value == null) label else label + value
}

internal class JourneyRound(
    val missing: Missing, val story: Story, val start: Int, val lengths: List<Int>, val step: Int, private val full: Boolean, lead: Int = 0,
) : Challenge {
    val total = lengths.sum()
    val end = start + total
    /** The stretch of time on the board, in whole hours. The answer is not always near its edge. */
    val from = ((start - 1) / 60 - lead) * 60
    val to = maxOf(end / 60 + 1, from / 60 + 2) * 60

    private fun clock(minutes: Int) = DayTime(minutes.mod(1440), full)
    val lines = buildList {
        add(line(story.start, start.takeIf { missing != Missing.START }))
        lengths.forEachIndexed { i, length ->
            val words = lengthOfTime(length).takeIf { missing != Missing.LENGTH }
            add(StoryLine(story.lengths[i], words, words?.text ?: "?"))
        }
        add(line(story.end, end.takeIf { missing != Missing.END }))
    }

    private fun line(label: Reading, minutes: Int?) = if (minutes == null) StoryLine(label, null, "?")
        else StoryLine(label, clock(minutes).reading(), clock(minutes).text)

    override val question = missing.question
    override val source = missing.source
    /** Trains of the older players leave from a real station, with its sign. */
    val sign = signs[story].takeIf { full }
    /** The clocks and the pictures tell the rest, and a tap on a line reads it. */
    override val autoReadings = if (missing == Missing.LENGTH) emptyList() else lengths.map(::lengthOfTime)
    override val completionReading get() = when (missing) {
        Missing.END -> clock(end).reading()
        Missing.START -> clock(start).reading()
        Missing.LENGTH -> lengthOfTime(total)
    }
    override val varietyKey get() = "$missing:$story:$start:$total"
    override val hint = TimedHint(4200)
    override val minimumHeight = 560.dp

    internal val anchor = if (missing == Missing.START) end else start
    internal val goal = if (missing == Missing.START) start else end

    /** Where the picture stands on the line of time, in minutes. */
    internal var at by mutableIntStateOf(anchor)
        private set
    /** The length on the timer, in minutes. */
    internal var timer by mutableIntStateOf(0)
        private set

    /** Turns the hours or the minutes of the timer. It is done by itself at the right length. */
    internal fun turn(hours: Boolean, by: Int): Boolean? {
        hint.dismiss()
        timer = if (hours) (timer / 60 + by).mod(TIMER_HOURS) * 60 + timer % 60 else timer / 60 * 60 + (timer % 60 + by * step).mod(60)
        return true.takeIf { timer == total }
    }

    /** Which arrow is the short way: 1, -1, or 0 when this part is right. */
    internal fun way(hours: Boolean): Int {
        val span = if (hours) TIMER_HOURS else 60 / step
        val up = (if (hours) total / 60 - timer / 60 else (total % 60 - timer % 60) / step).mod(span)
        return if (up == 0) 0 else if (up <= span / 2) 1 else -1
    }

    /** The picture is held over a time, which is rounded to a mark of the line. */
    internal fun hold(minutes: Float) {
        hint.dismiss()
        at = ((minutes / step).roundToInt() * step).coerceIn(from, to)
    }

    /** The picture was let go. Leaving it where it began is not an answer. */
    internal fun drop(): Boolean? = when (at) {
        anchor -> null
        else -> at == goal
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val timed = missing == Missing.LENGTH && !solved
        val controls = @Composable { Timer { hours, by -> turn(hours, by)?.let(answer) } }
        val road = @Composable { modifier: Modifier ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Road(solved, reader, answer, modifier) }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            // A wide screen has too little height for the story, the road and the timer.
            if (missing == Missing.LENGTH && maxWidth > 560.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(0.45f), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                    Lines(solved, reader)
                    if (timed) controls()
                }
                road(Modifier.weight(0.55f).fillMaxHeight())
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Lines(solved, reader)
                road(Modifier.fillMaxWidth().weight(1f))
                if (timed) controls()
            }
        }
    }

    /** A kitchen timer for the length, with arrows above and below its hours and its minutes. */
    @Composable
    private fun Timer(press: (Boolean, Int) -> Unit) {
        val move by rememberUpdatedState(press)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.width(300.dp), Arrangement.spacedBy(4.dp)) {
                for (way in listOf(1, 0, -1)) if (way == 0) {
                    Row(Modifier.fillMaxWidth().height(82.dp).background(Color(0xFF3E4756), RoundedCornerShape(18.dp)).padding(6.dp)
                        .background(Color(0xFF12161F), RoundedCornerShape(13.dp)).testTag("timer")
                        .semantics { stateDescription = "%d:%02d".format(timer / 60, timer % 60) }, verticalAlignment = Alignment.CenterVertically) {
                        for (hours in listOf(true, false)) {
                            val shown = if (hours) listOf(timer / 60) else listOf(timer % 60 / 10, timer % 60 % 10)
                            Column(Modifier.weight(1f).fillMaxHeight().pointerInput(hours) {
                                var moved = 0f
                                detectVerticalDragGestures(onDragStart = { moved = 0f }) { change, by ->
                                    change.consume()
                                    moved += by
                                    if (abs(moved) > 26.dp.toPx()) {
                                        move(hours, if (moved < 0) 1 else -1)
                                        moved = 0f
                                    }
                                }
                            }, Arrangement.Center, Alignment.CenterHorizontally) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (digit in shown) Canvas(Modifier.size(24.dp, 40.dp)) { segments(Segments.of(digit), if (hours) HourLight else MinuteLight) }
                                }
                                Text(if (hours) "שעות" else "דקות", color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    for (hours in listOf(true, false)) TimeArrow(hours, way, hint.visible && way(hours) == way, Modifier.weight(1f).height(44.dp)) { press(hours, way) }
                }
            }
        }
    }

    /** The story in order, with a question mark for the missing line. A tap or a hold reads a line. With [words] no digits show. */
    @Composable
    internal fun Lines(solved: Boolean, reader: BoardReader<Reading>, words: Boolean = false) {
        val shape = RoundedCornerShape(if (sign == null) 18.dp else 8.dp)
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().background(if (sign == null) Paper else Color(0xFF16233A), shape)
            .border(if (sign == null) 2.dp else 4.dp, if (sign == null) Color(0xFFE79D13) else Color(0xFF7D8DA8), shape)
            .padding(horizontal = 14.dp, vertical = 6.dp).testTag("story")) {
            // The sign of a station: the train on a colored strip, and the times in lights.
            if (sign != null) Text(sign.text, Modifier.fillMaxWidth().background(Color(0xFF2F62B0), RoundedCornerShape(4.dp))
                .answerClick(onPreview = { reader.preview(sign) }) { reader.preview(sign) }.testTag("sign"), color = Color.White, fontFamily = Body,
                fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, lineHeight = 28.sp, textAlign = TextAlign.Center, maxLines = 1)
            lines.forEachIndexed { i, line ->
                val open = line.value == null
                val value = if (open && !solved) "?" else if (words) (line.value ?: completionReading).text else if (!open) line.shown else when (missing) {
                    Missing.LENGTH -> lengthOfTime(total).text
                    Missing.START -> clock(start).text
                    Missing.END -> clock(end).text
                }
                Row(Modifier.fillMaxWidth().answerClick(onPreview = { reader.preview(line.reading) }) { reader.preview(line.reading) }.testTag("line-$i"),
                    Arrangement.SpaceBetween) {
                    for (text in listOf(line.label.text, value)) Text(text, color = if (sign != null) (if (open) Color.White else Color(0xFFFFC24A)) else if (open) Color(0xFFB53A24) else Ink, fontFamily = Body,
                        fontWeight = if (open) FontWeight.ExtraBold else FontWeight.Bold, fontSize = if (words) 19.sp else 21.sp, lineHeight = 27.sp, maxLines = 1)
                }
            }
        }
    }

    @Composable
    private fun Road(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier) {
        val assets = LocalContext.current.assets
        val image = remember { checkNotNull(assets.illustration("object_${story.picture}")) { story.picture } }
        val shake = remember { Animatable(0f) }
        var misses by remember { mutableIntStateOf(0) }
        // A wrong time shakes the picture.
        LaunchedEffect(misses) {
            if (misses > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        // The picture waits for the timer, and then travels the whole way.
        val now = if (solved) goal else at
        val place by animateFloatAsState(now.toFloat(), tween(if (missing == Missing.LENGTH) 1200 else 90), label = "place")
        val timed by animateFloatAsState(timer.toFloat(), tween(300), label = "timed")
        fun give(done: Boolean?) {
            if (done == false) misses++
            done?.let(answer)
        }
        BoxWithConstraints(modifier.clip(RoundedCornerShape(26.dp)).testTag("road").semantics { stateDescription = clock(now).text }) {
            val margin = 34.dp
            val road = maxWidth - margin * 2
            val y = maxHeight * 0.72f
            fun x(minutes: Float): Dp = margin + road * ((minutes - from) / (to - from))
            Canvas(Modifier.fillMaxSize().pointerInput(solved) {
                if (solved || missing == Missing.LENGTH) return@pointerInput
                fun time(px: Float) = from + (px - margin.toPx()) / road.toPx() * (to - from)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    hold(time(down.position.x))
                    val ended = horizontalDrag(down.id) { change ->
                        hold(time(change.position.x))
                        change.consume()
                    }
                    if (ended) give(drop())
                }
            }) {
                view(place.mod(1440f))
                val line = y.toPx()
                drawRect(if (place.mod(1440f) in 360f..1140f) Color(0xFF7DB95B) else Color(0xFF3B5A41), Offset(0f, line), Size(size.width, size.height - line))
                drawRect(Color(0xFF5B6472), Offset(0f, line), Size(size.width, 30.dp.toPx()))
                // The time that passes is a band on the road.
                val runs = when {
                    lengths.size > 1 && solved -> lengths.map(Int::toFloat).zip(timeColors)
                    // The youngest players see how far the length on the timer goes.
                    missing == Missing.LENGTH && !solved -> listOf((if (step == 30) minOf(timed, (to - start).toFloat()) else 0f) to timeColors[0])
                    else -> listOf(place - anchor to timeColors[0])
                }
                fun band(a: Float, b: Float, color: Color) = drawRoundRect(color, Offset(x(minOf(a, b)).toPx(), line + 4.dp.toPx()),
                    Size((x(maxOf(a, b)) - x(minOf(a, b))).toPx(), 22.dp.toPx()), CornerRadius(5.dp.toPx()))
                var walked = anchor.toFloat()
                for ((length, color) in runs) {
                    band(walked, walked + length, color)
                    walked += length
                }
                if (hint.visible) drawRoundRect(Color(0xFFFFE08A), Offset(x(start.toFloat()).toPx(), line + 4.dp.toPx()),
                    Size((x(end.toFloat()) - x(start.toFloat())).toPx(), 22.dp.toPx()), CornerRadius(5.dp.toPx()), style = Stroke(4.dp.toPx()))
                for (minutes in from..to step step) {
                    val whole = minutes % 60 == 0
                    val half = minutes % 30 == 0
                    val long = (if (whole) 14 else if (half) 10 else 6).dp.toPx()
                    val spot = x(minutes.toFloat()).toPx()
                    drawLine(Color.White, Offset(spot, line + 30.dp.toPx() - long), Offset(spot, line + 30.dp.toPx()), (if (whole) 3 else 2).dp.toPx())
                }
            }
            for (hour in from / 60..to / 60) Text(clock(hour * 60).text, Modifier.absoluteOffset(x(hour * 60f) - 34.dp, y + 32.dp).width(68.dp), color = Color.White,
                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
            // The clock at the known end stays, and the other one goes with the picture.
            val clockWidth = minOf(maxWidth * 0.29f, 132.dp)
            val side = minOf(maxHeight * 0.3f, 96.dp)
            fun left(center: Dp, width: Dp) = (center - width / 2).coerceIn(4.dp, maxWidth - width - 4.dp)
            if (missing == Missing.LENGTH) Post(x(end.toFloat()), y)
            val known = if (missing == Missing.LENGTH) end else anchor
            SmallClock(clock(known), clockWidth, Modifier.absoluteOffset(left(x(known.toFloat()), clockWidth), y - side - clockWidth * 0.9f))
            if (missing == Missing.LENGTH || now != anchor) SmallClock(clock(place.roundToInt()), clockWidth,
                Modifier.absoluteOffset(left(x(place), clockWidth), y - side - clockWidth * 0.42f))
            Image(image, null, alignment = Alignment.BottomCenter, modifier = Modifier.absoluteOffset(left(x(place), side), y - side).size(side).graphicsLayer {
                translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value
                // The pictures of the trips look to the left, so they turn to where the time goes.
                scaleX = if (story.picture in setOf("train", "bicycle", "car")) -1f else 1f
            }.testTag("traveller"))
        }
    }

    /** A flag at the end of a journey. */
    @Composable
    private fun Post(x: Dp, y: Dp) {
        Canvas(Modifier.absoluteOffset(x - 1.5.dp, y - 46.dp).size(26.dp, 46.dp)) {
            drawRect(Color(0xFF7A4B26), Offset.Zero, Size(3.dp.toPx(), size.height))
            drawRect(Color(0xFFE0562C), Offset(3.dp.toPx(), 0f), Size(size.width - 3.dp.toPx(), size.height * 0.4f))
        }
    }
}

private const val TIMER_HOURS = 4

/** A small clock with the same digits as the alarm clock. */
@Composable
private fun SmallClock(time: DayTime, width: Dp, modifier: Modifier) {
    Canvas(modifier.size(width, width * 0.4f)) {
        drawRoundRect(Color(0xFF3E4756), cornerRadius = CornerRadius(size.height * 0.2f))
        val inset = size.height * 0.08f
        drawRoundRect(Color(0xFF12161F), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(size.height * 0.15f))
        val wide = size.width * 0.155f
        for (slot in 0..3) {
            val left = size.width * (0.1f + 0.2f * slot + if (slot > 1) 0.045f else 0f)
            drawContext.canvas.save()
            drawContext.canvas.translate(left, size.height * 0.2f)
            digit(Size(wide, size.height * 0.6f), time.digits[slot]?.let(Segments::of).orEmpty(), if (slot < 2) HourLight else MinuteLight)
            drawContext.canvas.restore()
        }
        for (y in listOf(0.38f, 0.62f)) drawCircle(Color.White, size.height * 0.035f, Offset(size.width * 0.5f, size.height * y))
    }
}

private fun DrawScope.digit(area: Size, lit: Set<Char>, color: Color) {
    val whole = drawContext.size
    drawContext.size = area
    segments(lit, color)
    drawContext.size = whole
}
