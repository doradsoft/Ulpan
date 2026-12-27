package com.doradsoft.ulpan.clock

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.emotions.Emotion
import com.doradsoft.ulpan.emotions.boy
import com.doradsoft.ulpan.emotions.children
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.after
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val setQuestion = Reading("כוו|נו את ה|ש|עון", "kav|nˈu ʔet ha|ʃa|ʔˈon")
private val fixQuestion = Reading("תק|נו את ה|ש|עון", "tak|nˈu ʔˈet ha|ʃa|ʔˈon")
private val convertQuestion = Reading("כוו|נו ש|עון של שתים עש|רה ש|עות", "kav|nˈu ʃa|ʔˈon ʃˈel ʃtˈejm ʔes|ʁˈe ʃa|ʔˈot")
private val morning = Reading("ב|בו|קר", "ba|bˈo|keʁ")
private val noon = Reading("ב|צה|ר|יים", "ba|tsoho|ʁˈa|jim")
private val afternoon = Reading("א|חר ה|צה|ר|יים", "ʔa|χˈaʁ ha|tsoho|ʁˈa|jim")
private val evening = Reading("ב|ע|רב", "ba|ʔˈe|ʁev")
private val night = Reading("ב|לי|לה", "ba|lˈaj|la")

/** The seven segments of a digit: top, right side, bottom, left side and middle. Keep in sync with SwiftUI. */
internal object Segments {
    private val digits = listOf("abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg")
    /** Other clocks write these without a tail, or seven with one. */
    private val variants = mapOf(6 to "cdefg", 9 to "abcfg", 7 to "abcf")
    val all = "abcdefg".toSet()
    fun of(digit: Int) = digits[digit].toSet()
    fun shows(lit: Set<Char>, digit: Int) = lit == of(digit) || lit == variants[digit]?.toSet()

    /** Where a segment lies in a digit of width 1 and height 1. */
    fun place(segment: Char): Rect = when (segment) {
        'a' -> Rect(0.12f, 0f, 0.88f, 0.12f)
        'b' -> Rect(0.8f, 0.05f, 1f, 0.49f)
        'c' -> Rect(0.8f, 0.51f, 1f, 0.95f)
        'd' -> Rect(0.12f, 0.88f, 0.88f, 1f)
        'e' -> Rect(0f, 0.51f, 0.2f, 0.95f)
        'f' -> Rect(0f, 0.05f, 0.2f, 0.49f)
        else -> Rect(0.12f, 0.44f, 0.88f, 0.56f)
    }
}

/** A minute of the day. A clock of twelve hours runs through the day, from six in the morning. */
internal data class DayTime(val minutes: Int, val full: Boolean) {
    val hour get() = minutes / 60
    val minute get() = minutes % 60
    val shownHour get() = if (full) hour else (hour + 11) % 12 + 1
    /** The four digits. A clock of twelve hours leaves the first one dark before ten. */
    val digits: List<Int?> get() = listOf((shownHour / 10).takeIf { full || it > 0 }, shownHour % 10, minute / 10, minute % 10)
    val text get() = digits.joinToString("") { it?.toString().orEmpty() }.let { it.dropLast(2) + ":" + it.takeLast(2) }

    fun turnHour(by: Int): DayTime = if (full) copy(minutes = (minutes + by * 60).mod(1440))
        else copy(minutes = 360 + (minutes - 360 + by * 60).mod(720))
    fun turnMinute(by: Int) = copy(minutes = hour * 60 + (minute + by).mod(60))

    /** The words after "in", as in ברבע לתשע. */
    fun moment(): Reading = reading().after("ב", if (minute <= 30 && (hour + 11) % 12 + 1 in setOf(2, 8, 12)) "bi" else "be")

    /** Twelve-hour words, with the part of the day on a clock of 24 hours. */
    fun reading(part: Boolean = full): Reading {
        val words = ClockTime(minutes % 720).reading()
        return if (!part) words else words + when (hour) {
            in 5..11 -> morning
            in 12..13 -> noon
            in 14..17 -> afternoon
            in 18..21 -> evening
            else -> night
        }
    }
}

internal fun digitalRounds(level: Difficulty, random: Random): List<Challenge> {
    val kids = children.indices.shuffled(random)
    val hours = (6..17).shuffled(random)
    fun start(target: DayTime, step: Int): DayTime = target.turnHour(listOf(-3, -2, 2, 3).random(random))
        .turnMinute(if (step == 30) 30 else listOf(-4, -3, 3, 4).random(random) * step)
    fun set(target: DayTime, step: Int, kid: Int, sign: Boolean = false) = SetClockRound(target, start(target, step), step, kids[kid], sign)
    fun time(i: Int, minute: Int) = DayTime(hours[i] * 60 + minute, false)
    return when (level) {
        Difficulty.LITTLE -> listOf(set(time(0, 0), 30, 0), FixClockRound(time(1, 0), setOf(1), kids[1]), set(time(2, 30), 30, 2),
            FixClockRound(time(3, 30), setOf(1), kids[3]), FixClockRound(time(4, listOf(0, 30).random(random)), setOf(1, 2), kids[0]))
        Difficulty.BIG -> {
            val late = listOf(35, 40, 45, 50, 55).shuffled(random)
            val early = listOf(5, 10, 20, 25).shuffled(random)
            listOf(set(time(0, 15), 5, 0), FixClockRound(time(1, early[0]), setOf(1, 2), kids[1]), set(time(2, late[0]), 5, 2),
                FixClockRound(time(3, late[1]), setOf(1, 2, 3), kids[3]), set(time(4, early[1]), 5, 0))
        }
        else -> {
            val minutes = (0..55 step 5).shuffled(random)
            fun at(hour: Int, i: Int) = DayTime(hour * 60 + minutes[i], true)
            val sign = at(random.nextInt(13, 24), 2)
            listOf(set(at(random.nextInt(14, 18), 0), 5, 0), FixClockRound(at(random.nextInt(18, 24), 1), setOf(0, 1, 2), kids[1]),
                set(DayTime(360 + (sign.minutes - 360).mod(720), false), 5, 2, sign = true),
                set(at(0, 3), 5, 3), FixClockRound(at(random.nextInt(19, 24), 4), setOf(0, 1, 2, 3), kids[0]))
        }
    }
}

internal val HourLight = Color(0xFFFFB84D)
internal val MinuteLight = Color(0xFF6FE3F2)

/** The sky of this minute, with the sun on its way over the hills or the moon. */
internal fun DrawScope.view(minutes: Float) {
    val hour = minutes / 60
    val day = when {
        hour < 4.5f || hour >= 20f -> 0f
        hour < 7f -> (hour - 4.5f) / 2.5f
        hour < 17f -> 1f
        else -> (20 - hour) / 3
    }
    // The sky passes through orange between night and day.
    val glow = Color(0xFFF9B27C)
    drawRect(if (day < 0.5f) lerp(Color(0xFF1E2750), glow, day * 2) else lerp(glow, Color(0xFFA9DEF7), day * 2 - 1))
    // The stars wait until the sun is down.
    for (i in 0..11) drawCircle(Color.White.copy(alpha = (1 - day * 3).coerceAtLeast(0f) * 0.9f), size.minDimension * (0.006f + 0.003f * (i % 3)),
        Offset(size.width * ((i * 0.377f + 0.06f) % 1f), size.height * ((i * 0.213f + 0.05f) % 0.55f)))
    fun ball(way: Float, color: Color, share: Float) {
        val angle = PI.toFloat() * way
        drawCircle(color, size.minDimension * share, Offset(size.width * (0.5f + 0.42f * cos(angle)), size.height * (0.86f - 0.66f * sin(angle))))
    }
    if (hour in 5f..19f) ball((hour - 5) / 14, Color(0xFFFFD95C), 0.1f)
    if (hour >= 19f || hour < 5f) ball((hour + if (hour < 5f) 5 else -19) / 10, Color(0xFFF4F1DC), 0.075f)
    val hills = Path().apply {
        moveTo(0f, size.height * 0.86f)
        quadraticTo(size.width * 0.25f, size.height * 0.62f, size.width * 0.52f, size.height * 0.84f)
        quadraticTo(size.width * 0.78f, size.height * 0.66f, size.width, size.height * 0.82f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(hills, lerp(Color(0xFF2F4B3C), Color(0xFF8FC96B), day))
}

/** The bedroom: a window that shows the hour, a boy who sleeps until the clock is right, and the clock itself under them. */
@Composable
private fun Bedroom(minutes: Int, kid: Int, solved: Boolean, card: @Composable () -> Unit, clock: @Composable (Dp) -> Unit) {
    val ring = remember { Animatable(0f) }
    LaunchedEffect(solved) { if (solved) ring.animateTo(1f, tween(1400, easing = LinearEasing)) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
        val wide = maxWidth > 560.dp
        val shake = Modifier.graphicsLayer { rotationZ = sin(ring.value * 60f) * 2.2f * (1 - ring.value) }
        val window = @Composable { modifier: Modifier ->
            Box(modifier.clip(RoundedCornerShape(26.dp)).background(Color(0xFFF1E3CE)).testTag("bedroom")) {
                Canvas(Modifier.fillMaxSize().padding(10.dp).clip(RoundedCornerShape(18.dp))) {
                    view(minutes.toFloat())
                    drawRect(Color(0xFFF1E3CE), Offset(size.width / 2 - 4.dp.toPx(), 0f), Size(8.dp.toPx(), size.height))
                    val r = minOf(size.height * 0.3f, size.width * 0.14f)
                    // He sleeps with his head on a pillow, and wakes up when the clock rings.
                    val at = Offset(size.width * 0.76f, size.height - r * 0.95f)
                    drawRoundRect(Color.White, at + Offset(-r * 1.75f, -r * 0.45f), Size(r * 3.5f, r * 1.8f), CornerRadius(r * 0.5f))
                    boy(children[kid], if (solved) Emotion.HAPPY.face.pose else Emotion.CALM.face.pose.copy(open = 0.05f, bend = 0f, curve = 0.2f), at, r)
                    drawRoundRect(Color(0xFF6C8FD8), at + Offset(-r * 1.9f, r * if (solved) 1.4f else 0.78f), Size(r * 3.8f, r * 2f), CornerRadius(r * 0.3f))
                }
            }
        }
        if (wide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(0.42f).fillMaxHeight(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                card()
                window(Modifier.fillMaxWidth().weight(1f))
            }
            BoxWithConstraints(Modifier.weight(0.58f).then(shake), Alignment.Center) { clock(minOf(maxWidth, this@BoxWithConstraints.maxWidth)) }
        } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            card()
            window(Modifier.fillMaxWidth().weight(1f))
            Box(shake) { clock(this@BoxWithConstraints.maxWidth) }
        }
    }
}

/** The time in words, or as another clock shows it. */
@Composable
private fun TimeCard(text: String, reading: Reading, reader: BoardReader<Reading>, sign: Boolean) {
    val shape = RoundedCornerShape(20.dp)
    Box(Modifier.background(if (sign) Color(0xFF24324A) else Color(0xFFFFF7DC), shape).border(2.dp, if (sign) Color(0xFF7D8DA8) else Color(0xFFE7B84E), shape)
        .answerClick(onPreview = { reader.preview(reading) }) { reader.preview(reading) }.padding(horizontal = 18.dp, vertical = 8.dp).testTag("time-card")) {
        Text(text, color = if (sign) Color(0xFFFFD98A) else Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
            fontSize = if (sign) 34.sp else 25.sp, lineHeight = if (sign) 38.sp else 30.sp, textAlign = TextAlign.Center)
    }
}

internal fun DrawScope.segments(lit: Set<Char>, color: Color, marked: Set<Char> = emptySet(), dim: Float = 0.07f) {
    for (segment in Segments.all) {
        val at = Segments.place(segment)
        val flat = segment in "adg"
        val thick = size.width * 0.19f
        val box = if (flat) Rect(at.left * size.width, at.center.y * size.height - thick / 2, at.right * size.width, at.center.y * size.height + thick / 2)
            else Rect(at.center.x * size.width - thick / 2, at.top * size.height, at.center.x * size.width + thick / 2, at.bottom * size.height)
        val cut = thick / 2
        val shape = Path().apply {
            if (flat) {
                moveTo(box.left, box.center.y); lineTo(box.left + cut, box.top); lineTo(box.right - cut, box.top)
                lineTo(box.right, box.center.y); lineTo(box.right - cut, box.bottom); lineTo(box.left + cut, box.bottom)
            } else {
                moveTo(box.center.x, box.top); lineTo(box.right, box.top + cut); lineTo(box.right, box.bottom - cut)
                lineTo(box.center.x, box.bottom); lineTo(box.left, box.bottom - cut); lineTo(box.left, box.top + cut)
            }
            close()
        }
        drawPath(shape, if (segment in lit) color else if (segment in marked) Color(0xFFE79D13).copy(alpha = 0.75f) else Color.White.copy(alpha = dim))
    }
}

/** The case of the clock, [width] wide. [digit] draws one of its four places. */
@Composable
private fun ClockCase(width: Dp, state: String, digit: @Composable (Int, Modifier) -> Unit) {
    val side = minOf(width, 520.dp)
    val blink by rememberInfiniteTransition(label = "colon").animateFloat(1f, 0.25f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "colon")
    // The digits of a clock run from left to right.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.width(side).height(side * 0.42f).background(Color(0xFF3E4756), RoundedCornerShape(side * 0.07f)).padding(side * 0.028f)
            .background(Color(0xFF12161F), RoundedCornerShape(side * 0.05f)).padding(horizontal = side * 0.03f).testTag("digital-clock")
            .semantics { stateDescription = state }, Arrangement.Center, Alignment.CenterVertically) {
            for (slot in 0..3) {
                if (slot == 2) Canvas(Modifier.width(side * 0.07f).height(side * 0.28f)) {
                    for (y in listOf(0.32f, 0.68f)) drawCircle(Color.White.copy(alpha = blink), size.width * 0.17f, Offset(size.width / 2, size.height * y))
                }
                digit(slot, Modifier.padding(horizontal = side * 0.018f).size(side * 0.165f, side * 0.29f))
            }
        }
    }
}

/** An arrow that adds hours or minutes, or takes them away. */
@Composable
internal fun TimeArrow(hours: Boolean, way: Int, lit: Boolean, modifier: Modifier, press: () -> Unit) {
    val name = (if (way > 0) "הוספת " else "הפחתת ") + if (hours) "שעות" else "דקות"
    Pressable(modifier, if (lit) Color(0xFFFFE4A1) else if (hours) Color(0xFFFFE9C7) else Color(0xFFD3F3F8),
        if (hours) Color(0xFFD28A1C) else Color(0xFF2B98AA), tag = "${if (hours) "hour" else "minute"}-${if (way > 0) "up" else "down"}", onClick = press) {
        Box(Modifier.fillMaxSize().semantics { contentDescription = name }, Alignment.Center) { Canvas(Modifier.size(34.dp, 22.dp)) {
            drawPath(Path().apply {
                val tip = if (way > 0) 0f else size.height
                moveTo(size.width / 2, tip); lineTo(size.width, size.height - tip); lineTo(0f, size.height - tip); close()
            }, if (hours) Color(0xFFB06E0A) else Color(0xFF1C7787))
        } }
    }
}

/** The player turns the hours and the minutes. The clock rings by itself at the right time. */
internal class SetClockRound(val target: DayTime, start: DayTime, val step: Int, private val kid: Int, val sign: Boolean) : Challenge {
    val requested = target.reading()
    override val question = if (sign) convertQuestion else setQuestion
    // Read the station sign in 24-hour time. The child still has to convert it.
    private val board = DayTime((target.minutes + 720) % 1440, true).let { if (it.hour in 13..23) it else DayTime(target.minutes, true) }
    val cardReading = if (!sign) requested else {
        val hour = numberReading(board.hour)
        if (board.minute == 0) hour + Reading("ב|די|וק", "be|di|jˈuk")
        else hour + numberReading(board.minute).after("ו", "ve") + Reading("ד|קות", "da|kˈot")
    }
    override val autoReadings = listOf(cardReading)
    override val completionReading get() = requested
    override val source = if (sign) "אחרי הצהריים מחסירים 12 מהשעה" else if (target.full) "בשעון של 24 שעות ממשיכים לספור אחרי 12" else "השעות משמאל והדקות מימין"
    override val varietyKey get() = "set${target.minutes}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 560.dp

    internal var time by mutableStateOf(start)
        private set

    internal fun turn(hours: Boolean, by: Int): Boolean? {
        hint.dismiss()
        time = if (hours) time.turnHour(by) else time.turnMinute(by * step)
        return true.takeIf { time == target }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shown = if (solved) target else time
        fun move(hours: Boolean, by: Int) { if (!solved) turn(hours, by)?.let(answer) }
        Bedroom(if (sign) board.minutes else shown.minutes, kid, solved, card = {
            TimeCard(if (sign) board.text else requested.text, cardReading, reader, sign)
        }) { width ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val side = minOf(width, 520.dp)
                if (!solved) Keys(side, 1, shown) { hours -> move(hours, 1) }
                ClockCase(width, shown.text) { slot, modifier ->
                    val color = if (slot < 2) HourLight else MinuteLight
                    Canvas(modifier.pointerInput(slot, solved) {
                        if (solved) return@pointerInput
                        var moved = 0f
                        detectVerticalDragGestures(onDragStart = { moved = 0f }) { change, by ->
                            change.consume()
                            moved += by
                            if (abs(moved) > 26.dp.toPx()) {
                                move(slot < 2, if (moved < 0) 1 else -1)
                                moved = 0f
                            }
                        }
                    }.testTag("digit-$slot")) { segments(shown.digits[slot]?.let(Segments::of).orEmpty(), color) }
                }
                if (!solved) Keys(side, -1, shown) { hours -> move(hours, -1) }
            }
        }
    }

    /** The arrows above or below the hours and the minutes. */
    @Composable
    private fun Keys(side: Dp, way: Int, shown: DayTime, press: (Boolean) -> Unit) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.width(side), Arrangement.SpaceEvenly) {
                for (hours in listOf(true, false)) {
                    val span = if (hours) (if (target.full) 24 else 12) else 60 / step
                    val gap = if (hours) target.hour - shown.hour else (target.minute - shown.minute) / step
                    val up = gap.mod(span)
                    val lit = hint.visible && up != 0 && (up <= span / 2) == (way > 0)
                    TimeArrow(hours, way, lit, Modifier.width(side * 0.36f).height(54.dp)) { press(hours) }
                }
            }
        }
    }
}

/** Some digits of the clock went dark. The player lights their segments until the clock shows the time on the card. */
internal class FixClockRound(val target: DayTime, val dead: Set<Int>, private val kid: Int) : Challenge {
    val requested = target.reading()
    override val question = fixQuestion
    override val autoReadings = listOf(requested)
    override val completionReading get() = requested
    override val source = "הקישו על הפסים הכבויים כדי להדליק אותם"
    override val varietyKey get() = "fix${target.minutes}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp

    internal var lit by mutableStateOf(dead.associateWith { emptySet<Char>() })
        private set

    private fun right(slot: Int) = target.digits[slot]?.let { Segments.shows(lit.getValue(slot), it) } ?: lit.getValue(slot).isEmpty()

    /** Lights a segment, or turns it off again. Returns true once every digit is right. */
    internal fun tap(slot: Int, segment: Char): Boolean? {
        hint.dismiss()
        val now = lit.getValue(slot)
        lit = lit + (slot to if (segment in now) now - segment else now + segment)
        return true.takeIf { dead.all(::right) }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        Bedroom(target.minutes, kid, solved, card = { TimeCard(requested.text, requested, reader, false) }) { width ->
            ClockCase(width, if (solved) target.text else "תקוע") { slot, modifier ->
                val color = if (slot < 2) HourLight else MinuteLight
                val real = target.digits[slot]?.let(Segments::of).orEmpty()
                if (solved || slot !in dead) Canvas(modifier.testTag("digit-$slot")) { segments(real, color) }
                else {
                    val now = lit.getValue(slot)
                    val help = hint.visible && slot == dead.filterNot(::right).minOrNull()
                    BoxWithConstraints(modifier.testTag("digit-$slot")) {
                        Canvas(Modifier.fillMaxSize()) { segments(now, color, if (help) real - now else emptySet(), dim = 0.26f) }
                        for (segment in Segments.all) {
                            val at = Segments.place(segment)
                            // The touch area is wider than the segment.
                            val grow = if (segment in "adg") 0.07f else 0f
                            Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(maxWidth * at.left, maxHeight * (at.top - grow))
                                .size(maxWidth * at.width, maxHeight * (at.height + 2 * grow))
                                .answerClick { tap(slot, segment)?.let(answer) }.testTag("segment-$slot-$segment")
                                .semantics { contentDescription = "פס"; stateDescription = if (segment in now) "דולק" else "כבוי" })
                        }
                    }
                }
            }
        }
    }
}
