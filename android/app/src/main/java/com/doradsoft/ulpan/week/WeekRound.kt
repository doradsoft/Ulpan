package com.doradsoft.ulpan.week

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.emotions.Emotion
import com.doradsoft.ulpan.emotions.boy
import com.doradsoft.ulpan.emotions.children
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The seven cabins of the wheel. Each one carries what was created on its day. Keep in sync with SwiftUI. */
internal enum class Day(val label: Reading, val asked: Reading, val picture: String, val color: Color) {
    SUNDAY(Reading("ראשון", "ʁiʃˈon"), Reading("יום רא|שון?", "jˈom ʁi|ʃˈon"), "object_sparkles", Color(0xFFF28C7D)),
    MONDAY(Reading("שני", "ʃenˈi"), Reading("יום ש|ני?", "jˈom ʃe|nˈi"), "object_cloud", Color(0xFFF2B263)),
    TUESDAY(Reading("שלישי", "ʃliʃˈi"), Reading("יום שלי|שי?", "jˈom ʃli|ʃˈi"), "organism_tulip", Color(0xFF9BCB77)),
    WEDNESDAY(Reading("רביעי", "ʁeviʔˈi"), Reading("יום ר|בי|עי?", "jˈom ʁe|vi|ʔˈi"), "object_sun", Color(0xFF66C2B5)),
    THURSDAY(Reading("חמישי", "χamiʃˈi"), Reading("יום ח|מי|שי?", "jˈom χa|mi|ʃˈi"), "object_fish", Color(0xFF6FAEE8)),
    FRIDAY(Reading("שישי", "ʃiʃˈi"), Reading("יום שי|שי?", "jˈom ʃi|ʃˈi"), "organism_lion", Color(0xFFAC8FE0)),
    SHABBAT(Reading("שבת", "ʃabˈat"), Reading("ש|בת?", "ʃa|bˈat"), "object_candle", Color(0xFFFFD75E));

    /** The day after so many days, or before when [jump] is negative. */
    fun plus(jump: Int) = entries[(ordinal + jump).mod(entries.size)]
}

private val buildQuestion = Reading("הר|כי|בו את ה|ש|בו|ע", "haʁ|kˈi|vu ʔˈet ha|ʃa|vˈu|a")

private val jumps = mapOf(
    1 to Reading("אי|זה יום בא אח|רי", "ʔˈej|ze jˈom bˈa ʔaχ|ʁˈej"),
    -1 to Reading("אי|זה יום בא לפ|ני", "ʔˈej|ze jˈom bˈa lif|nˈej"),
    2 to Reading("אי|זה יום בא יו|מ|יים אח|רי", "ʔˈej|ze jˈom bˈa jo|mˈa|jim ʔaχ|ʁˈej"),
    -2 to Reading("אי|זה יום בא יו|מ|יים לפ|ני", "ʔˈej|ze jˈom bˈa jo|mˈa|jim lif|nˈej"),
    3 to Reading("אי|זה יום בא שלו|שה י|מים אח|רי", "ʔˈej|ze jˈom bˈa ʃlo|ʃˈa ja|mˈim ʔaχ|ʁˈej"),
    -3 to Reading("אי|זה יום בא שלו|שה י|מים לפ|ני", "ʔˈej|ze jˈom bˈa ʃlo|ʃˈa ja|mˈim lif|nˈej"),
    4 to Reading("אי|זה יום בא אר|ב|עה י|מים אח|רי", "ʔˈej|ze jˈom bˈa ʔaʁ|ba|ʔˈa ja|mˈim ʔaχ|ʁˈej"),
)

internal fun weekRounds(level: Difficulty, random: Random): List<Challenge> {
    val build = BuildWeekRound(Day.entries.shuffled(random))
    if (level == Difficulty.BABY) {
        // The week always starts over once.
        val days = (Day.entries - Day.SHABBAT).shuffled(random).take(3)
        return listOf(build) + (days.take(2) + Day.SHABBAT + days[2]).map { RideRound(it, 1, random.nextInt(children.size)) }
    }
    val asked = listOf(1, -1).shuffled(random).take(1) + listOf(2, -2).shuffled(random) + listOf(3, -3, 4).shuffled(random).take(2)
    // Two of the rides pass from one week to the next.
    val days = asked.mapIndexed { i, jump ->
        val (over, within) = Day.entries.partition { it.ordinal + jump !in Day.entries.indices }
        (if (i == 1 || i == 3) over else within).random(random)
    }
    return listOf(build) + asked.mapIndexed { i, jump -> RideRound(days[i], jump, random.nextInt(children.size), masked = i >= 3) }
}

private const val STEP = 2 * PI.toFloat() / 7

/** Where the wheel stands inside its scene. */
private class Wheel(width: Dp, height: Dp) {
    val r = minOf(height / 3f, width / 2.7f)
    val x = width / 2
    val y = minOf(height - r * 1.78f, height * 0.44f)
    val cabin = r * 0.64f
    /** The hook of a day while [front] is the day at the bottom. The next day follows on the left, as in Hebrew. */
    fun hook(day: Int, front: Float): Pair<Dp, Dp> {
        val angle = PI.toFloat() / 2 + (day - front) * STEP
        return x + r * cos(angle) to y + r * sin(angle)
    }
}

/** The sky turns dark and bright again while a day passes. */
private fun DrawScope.fair(x: Float, y: Float, r: Float, front: Float) {
    val night = sin(PI.toFloat() * front).let { it * it }
    drawRect(lerp(Color(0xFFCDEBFA), Color(0xFF2B3566), night))
    for (i in 0..13) drawCircle(Color.White.copy(alpha = night * 0.9f), r * (0.012f + 0.006f * (i % 3)),
        Offset(size.width * ((i * 0.377f + 0.06f) % 1f), size.height * ((i * 0.213f + 0.05f) % 0.62f)))
    val light = Offset(size.width * 0.1f, r * 0.24f)
    drawCircle(Color(0xFFFFD95C).copy(alpha = 1 - night), r * 0.15f, light)
    drawCircle(Color(0xFFF4F1DC).copy(alpha = night), r * 0.12f, light)
    val ground = y + r * 1.62f
    drawRect(lerp(Color(0xFFA9D67E), Color(0xFF47683F), night), Offset(0f, ground), Size(size.width, size.height - ground))
    val center = Offset(x, y)
    for (side in listOf(-1f, 1f)) drawLine(Color(0xFF9A6A3C), center, Offset(x + side * r * 0.6f, ground + r * 0.06f), r * 0.07f, StrokeCap.Round)
    for (i in 0..6) {
        val angle = PI.toFloat() / 2 + (i - front) * STEP
        drawLine(Color(0xFFF3E7D2), center, center + Offset(cos(angle), sin(angle)) * r, r * 0.03f)
    }
    drawCircle(Color(0xFFD9694F), r, center, style = Stroke(r * 0.055f))
    drawCircle(Color(0xFFFFF3DC), r * 0.9f, center, style = Stroke(r * 0.025f))
    drawCircle(Color(0xFFD9694F), r * 0.13f, center)
    drawCircle(Color(0xFFFFE08A), r * 0.07f, center)
    drawRoundRect(Color(0xFFC9925A), Offset(x - r * 0.42f, ground), Size(r * 0.84f, r * 0.1f), CornerRadius(r * 0.04f))
}

/** One cabin. A [masked] cabin shows no name, and [kid] rides in it. */
@Composable
private fun Cabin(day: Day, side: Dp, lit: Boolean, modifier: Modifier, masked: Boolean = false, today: Boolean = false, kid: Int? = null) {
    val assets = LocalContext.current.assets
    val image = remember(day) { checkNotNull(assets.illustration(day.picture)) { day.picture } }
    val shape = RoundedCornerShape(topStart = side * 0.36f, topEnd = side * 0.36f, bottomStart = side * 0.2f, bottomEnd = side * 0.2f)
    val edge = if (lit) Color(0xFFE79D13) else if (today) Ink else if (day == Day.SHABBAT && !masked) Color(0xFFC28F12) else Color.White
    Column(modifier.size(side).clip(shape).background(if (masked) Color(0xFFB9C2CC) else day.color)
        .border(if (lit) side * 0.07f else side * 0.045f, edge, shape).padding(top = side * 0.08f, bottom = side * 0.05f),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val font = with(LocalDensity.current) { (side * 0.25f).toSp() }
        if (!masked) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            if (kid != null) Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))) {
                boy(children[kid], Emotion.HAPPY.face.pose, Offset(size.width / 2, size.height * 0.56f), size.height * 0.42f)
            } else Row(Modifier.fillMaxHeight(), Arrangement.Center) {
                // Two candles for Shabbat.
                repeat(if (day == Day.SHABBAT) 2 else 1) { Image(image, null, Modifier.fillMaxHeight()) }
            }
        }
        if (masked) Text("?", Modifier.weight(1f), color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = font * 2.2f, lineHeight = font * 2.2f)
        else Text(day.label.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = font, lineHeight = font, maxLines = 1,
            softWrap = false)
    }
}

/** The player hangs the seven cabins in their order. The wheel turns by one day each time, and spins when the week is whole. */
internal class BuildWeekRound(val tray: List<Day>) : Challenge {
    override val foundation = true
    override val question = buildQuestion
    override val source = "תלו את הימים לפי הסדר, מיום ראשון ועד שבת"
    override val readings = Day.entries.map { it.label }
    override val completionReading get() = Day.SHABBAT.label
    override val missReading get() = missed?.label
    override val varietyKey get() = tray.joinToString("") { it.ordinal.toString() }
    override val hint = TimedHint(4200)
    override val minimumHeight = 560.dp

    /** The days from Sunday that hang already. */
    internal var hung by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Day?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Returns true once the week is whole, and false for a day that is not next. */
    internal fun hang(day: Day): Boolean? {
        if (day.ordinal < hung) return null
        hint.dismiss()
        attempt++
        missed = day.takeIf { day.ordinal != hung }
        if (missed != null) return false
        hung++
        return true.takeIf { hung == Day.entries.size }
    }

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? = tray.getOrNull(index)?.let { day ->
        hang(day).also { if (it == null) reader.preview(day.label) }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val count = if (solved) Day.entries.size else hung
        val front by animateFloatAsState(if (count == Day.entries.size) 13f else count.toFloat(),
            tween(if (count == Day.entries.size) 3600 else 650), label = "front")
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (missed != null) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        val tile = @Composable { day: Day, side: Dp ->
            if (day.ordinal < count) Box(Modifier.size(side).background(Color(0x14000000), RoundedCornerShape(side * 0.2f)))
            else {
                var drag by remember { mutableStateOf(Offset.Zero) }
                fun give() {
                    val done = hang(day)
                    if (done == null) reader.preview(day.label) else answer(done)
                }
                Cabin(day, side, hint.visible && day.ordinal == hung, Modifier.zIndex(if (drag == Offset.Zero) 0f else 1f).graphicsLayer {
                    translationX = drag.x + if (missed == day) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f
                    translationY = drag.y
                }.testTag("day-${day.name}").teaches("card", true, 0.5f to 0.5f, 0.6f to -1.2f).pointerInput(day) {
                    detectDragGestures(onDragCancel = { drag = Offset.Zero }, onDragEnd = {
                        val thrown = drag.getDistance() > size.width * 0.8f
                        drag = Offset.Zero
                        if (thrown) give()
                    }) { change, move ->
                        change.consume()
                        drag += move
                    }
                }.answerClick(onPreview = { reader.preview(day.label) }) { give() }.semantics { contentDescription = day.label.text })
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            val wide = maxWidth > 560.dp
            val side = if (wide) minOf((maxHeight - 34.dp) / 4, 92.dp) else minOf((maxWidth - 34.dp) / 4, 92.dp)
            val scene = @Composable { modifier: Modifier ->
                WheelScene(front, modifier.semantics { stateDescription = "$count" }) { wheel ->
                    for (day in Day.entries.take(count)) Cabin(day, wheel.cabin, false, hung(wheel, day, front)
                        .answerClick(onPreview = { reader.preview(day.label) }) { reader.preview(day.label) }.testTag("hung-${day.name}"))
                }
            }
            val trays = tray.chunked(if (wide) 2 else 4)
            if (wide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                if (!solved) Column(Modifier.zIndex(1f), Arrangement.spacedBy(8.dp)) {
                    for (line in trays) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (day in line) key(day) { tile(day, side) } }
                }
                scene(Modifier.weight(1f).fillMaxHeight())
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                scene(Modifier.fillMaxWidth().weight(1f))
                if (!solved) Column(Modifier.zIndex(1f), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                    for (line in trays) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (day in line) key(day) { tile(day, side) } }
                }
            }
        }
    }
}

@Composable
private fun WheelScene(front: Float, modifier: Modifier, cabins: @Composable BoxScope.(Wheel) -> Unit) {
    BoxWithConstraints(modifier.clip(RoundedCornerShape(26.dp)).testTag("wheel")) {
        val wheel = remember(maxWidth, maxHeight) { Wheel(maxWidth, maxHeight) }
        Canvas(Modifier.fillMaxSize()) { fair(wheel.x.toPx(), wheel.y.toPx(), wheel.r.toPx(), front) }
        cabins(wheel)
    }
}

private fun BoxScope.hung(wheel: Wheel, day: Day, front: Float): Modifier {
    val (x, y) = wheel.hook(day.ordinal, front)
    return Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x - wheel.cabin / 2, y - wheel.cabin * 0.06f)
}

/**
 * A boy waits for the cabin that comes [jump] days after today. The right cabin comes down to him while the days pass.
 * With [masked] only today and tomorrow have a name, so the player counts cabins and not names.
 */
internal class RideRound(val today: Day, val jump: Int, private val kid: Int, val masked: Boolean = false) : Challenge {
    val target = today.plus(jump)
    override val question = jumps.getValue(jump) + today.asked
    override val source = if (masked) "ספרו את הקרונות מהיום שלמטה" else "השבוע מסתובב: אחרי שבת בא יום ראשון"
    override val readings = Day.entries.map { it.label }
    override val completionReading get() = target.label
    override val missReading get() = missed?.label
    override val varietyKey get() = "${today.ordinal}:$jump"
    override val hint = TimedHint(4200)
    override val minimumHeight = 480.dp

    private var missed by mutableStateOf<Day?>(null)
    private var attempt by mutableIntStateOf(0)
    /** Tomorrow shows which way the week goes. A wrong cabin tells its name too. */
    private var shown by mutableStateOf(setOf(today, today.plus(1)))

    /** Null for today, which only tells its name. */
    internal fun pick(day: Day): Boolean? {
        if (day == today) return null
        hint.dismiss()
        attempt++
        shown = shown + day
        missed = day.takeIf { it != target }
        return day == target
    }

    /** The digits are the days of the week. */
    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? = Day.entries.getOrNull(index)?.let { day ->
        pick(day).also { if (it == null) reader.preview(day.label) }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val front by animateFloatAsState(today.ordinal + if (solved) jump.toFloat() else 0f, tween(900 * abs(jump), easing = LinearEasing), label = "front")
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (missed != null) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        val arrived = solved && front.roundToInt() == today.ordinal + jump
        WheelScene(front, Modifier.fillMaxSize().padding(vertical = 4.dp)) { wheel ->
            if (!arrived) Canvas(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(wheel.x + wheel.r * 0.52f, wheel.y + wheel.r * 1.25f).size(wheel.r * 0.54f).clipToBounds()) {
                boy(children[kid], (if (solved) Emotion.HAPPY else Emotion.CALM).face.pose, Offset(size.width / 2, size.height * 0.42f), size.height * 0.33f)
                // He waits behind a little gate.
                drawRoundRect(Color(0xFF9A6A3C), Offset(0f, size.height * 0.76f), Size(size.width, size.height * 0.4f), CornerRadius(size.height * 0.06f))
                drawRect(Color(0xFFC9925A), Offset(0f, size.height * 0.84f), Size(size.width, size.height * 0.07f))
            }
            for (day in Day.entries) {
                val steps = (1..abs(jump)).firstOrNull { today.plus(if (jump > 0) it else -it) == day }
                val cover = masked && !solved && day !in shown
                fun give() {
                    val right = pick(day)
                    if (right == null) reader.preview(day.label) else answer(right)
                }
                Cabin(day, wheel.cabin, !solved && hint.visible && day == target, hung(wheel, day, front)
                    .graphicsLayer { translationX = if (missed == day) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f }
                    .answerClick(!solved, onPreview = { if (!cover) reader.preview(day.label) }) { give() }
                    .testTag("cabin-${day.name}").semantics { contentDescription = if (cover) "קרון" else day.label.text },
                    masked = cover, today = !solved && day == today, kid = kid.takeIf { arrived && day == target })
                // The hint counts the days on the way.
                if (hint.visible && !solved && steps != null) {
                    val (x, y) = wheel.hook(day.ordinal, front)
                    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x - wheel.cabin * 0.19f, y - wheel.cabin * 0.36f).size(wheel.cabin * 0.38f)
                        .background(Color(0xFFE79D13), RoundedCornerShape(50)), Alignment.Center) {
                        Text("$steps", color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                            fontSize = with(LocalDensity.current) { (wheel.cabin * 0.24f).toSp() })
                    }
                }
            }
        }
    }
}
