package com.doradsoft.ulpan.lulav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The ways of the lulav, clockwise from the top of the screen and 60 degrees apart. The boy always faces east. */
internal enum class Way(val reading: Reading, val x: Float, val y: Float) {
    UP(Reading("ל|מע|לה", "le|mˈa|la"), 0f, -1f), EAST(Reading("מז|רח", "miz|ʁˈaχ"), 0.866f, -0.5f),
    SOUTH(Reading("ד|רום", "da|ʁˈom"), 0.866f, 0.5f), DOWN(Reading("ל|מ|טה", "le|mˈa|ta"), 0f, 1f),
    WEST(Reading("מ|ע|רב", "ma|ʔa|ʁˈav"), -0.866f, 0.5f), NORTH(Reading("צ|פון", "tsa|fˈon"), -0.866f, -0.5f);

    val opposite get() = entries[(ordinal + 3) % 6]

    companion object {
        fun nearest(to: Offset) = entries.maxBy { it.x * to.x + it.y * to.y }
    }
}

/** The שולחן ערוך goes around to the right, and the האר״י starts from the south. */
internal enum class Custom(val source: String, val question: Reading, val order: List<Way>) {
    ASHKENAZ("שולחן ערוך, אורח חיים תרנ״א",
        Reading("איך מ|נע|נ|עים ב|מנ|הג אש|כ|נז?", "ʔˈeχ me|naʔ|ne|ʔˈim be|min|hˈaɡ ʔaʃ|ke|nˈaz"),
        listOf(Way.EAST, Way.SOUTH, Way.WEST, Way.NORTH, Way.UP, Way.DOWN)),
    SEPHARAD("האר״י, שער הכוונות",
        Reading("איך מ|נע|נ|עים ב|מנ|הג ספ|רד?", "ʔˈeχ me|naʔ|ne|ʔˈim be|min|hˈaɡ sfa|ʁˈad"),
        listOf(Way.SOUTH, Way.NORTH, Way.EAST, Way.UP, Way.DOWN, Way.WEST)),
}

/** The verse has a word for every way, and nothing is waved at the Name, which follows the first word. */
internal val hallelWords = listOf(
    Reading("הו|דו", "ho|dˈu"), Reading("כי", "kˈi"), Reading("טוב", "tˈov"),
    Reading("כי", "kˈi"), Reading("ל|עו|לם", "le|ʔo|lˈam"), Reading("חס|דו", "χas|dˈo"),
)

/** What helps: the next way glows, the whole order is written, or nothing. */
internal enum class Guide { GLOW, ORDER, NONE }

/** What was waved. Keep in sync with lulav.ts and SwiftUI. */
internal data class LulavRun(
    val custom: Custom, val hallel: Boolean = false, val step: Int = 0, val waved: Int = 0, val resting: Boolean = false,
    val mistakes: Int = 0, val misses: Int = 0,
) {
    val finished get() = step == Way.entries.size
    val wanted get() = if (resting || finished) null else custom.order[step]

    /** One wave out and back. A mistake keeps whatever was done. */
    fun wave(way: Way): LulavRun = when {
        wanted == null -> this
        wanted != way -> copy(mistakes = mistakes + 1, misses = misses + 1)
        waved + 1 < WAVES -> copy(waved = waved + 1, misses = 0)
        else -> copy(step = step + 1, waved = 0, misses = 0, resting = hallel && step == 0)
    }

    fun rested() = if (resting) copy(resting = false) else this

    companion object {
        const val WAVES = 3
        const val NAME_MILLIS = 1200L
    }
}

/** One touch, which may hold many waves. The stage is 900 wide. */
internal data class Swing(val out: Way? = null, val idle: Boolean = false, val last: Way? = null) {
    /**
     * Follows the hands and tells which way was waved, at the return. A wrong way is told at once.
     * Swinging a little past the chest after a wave is not a wave to the other side.
     */
    fun move(to: Offset, next: Way?): Pair<Swing, Way?> {
        val far = to.getDistance()
        if (out != null) return when {
            far > BACK -> this to null
            idle -> copy(out = null, idle = false) to null
            else -> Swing(last = out) to out
        }
        if (far < OUT) return this to null
        val way = Way.nearest(to)
        if (way == next) return copy(out = way, idle = false) to null
        return copy(out = way, idle = true) to way.takeIf { next != null && it.opposite != last }
    }

    companion object {
        const val OUT = 90f
        const val BACK = 45f
    }
}

/** The two customs always come in pairs, and either may be first. */
internal fun lulavRounds(level: Difficulty, random: Random): List<Challenge> {
    val customs = Custom.entries.shuffled(random)
    val guides = when (level) {
        Difficulty.BIG -> listOf(Guide.ORDER, Guide.NONE)
        Difficulty.TEEN -> listOf(Guide.NONE)
        else -> listOf(Guide.GLOW)
    }
    return guides.flatMap { guide -> customs.map { LulavRound(it, guide, level == Difficulty.TEEN) } }
}

internal class LulavRound(val custom: Custom, val guide: Guide, val hallel: Boolean) : Challenge {
    var run by mutableStateOf(LulavRun(custom, hallel))
        private set
    override val question = custom.question
    override val source = custom.source
    override val readings = (if (hallel) hallelWords else custom.order.map { it.reading }).distinct()
    override val varietyKey = "$custom $guide"
    override val hint = TimedHint(6000)
    override val minimumHeight = 600.dp
    /** Every right wave clears the message of an earlier mistake. */
    override var progressValue by mutableIntStateOf(0)
        private set

    /** What is written in the place of a way, for its spoken name. */
    fun word(step: Int) = if (hallel) hallelWords[step] else custom.order[step].reading

    fun wave(way: Way, reader: BoardReader<Reading>? = null): Boolean? {
        val before = run
        val next = before.wave(way)
        if (next === before) return null
        run = next
        hint.dismiss()
        if (next.mistakes > before.mistakes) return false
        progressValue++
        if (next.finished) return true
        if (before.waved == 0) reader?.preview(word(before.step))
        return null
    }

    fun rested() { run = run.rested() }

    /** A key waves once by itself, clockwise from the top. */
    var flick by mutableStateOf<Pair<Way, Int>?>(null)
        private set

    fun tap(way: Way, reader: BoardReader<Reading>? = null): Boolean? {
        val before = progressValue
        return wave(way, reader).also { if (progressValue > before) flick = way to progressValue }
    }

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? = Way.entries.getOrNull(index)?.let { tap(it, reader) }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(run.resting) {
            if (run.resting) {
                delay(LulavRun.NAME_MILLIS)
                rested()
            }
        }
        LulavBoard(this, solved, { wave(it, reader)?.let(answer) }) { tap(it, reader)?.let(answer) }
    }
}

private const val REACH = 150f
private val hands = Offset(470f, 530f)
private val gold = Color(0xFFFFC23C)
private val teal = Color(0xFF16786B)
private val paper = Color(0xFFFFFAF1)
private val Way.turn get() = atan2(y, x) * 180 / PI.toFloat()
private val Way.spot get() = hands + Offset(x, y) * when (this) { Way.UP -> 420f; Way.DOWN -> 360f; else -> 300f }
private val arrow by lazy {
    Path().apply {
        listOf(-44f to -13f, 8f to -13f, 8f to -36f, 52f to 0f, 8f to 36f, 8f to 13f, -44f to 13f).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
        close()
    }
}

@Composable
private fun LulavBoard(round: LulavRound, solved: Boolean, wave: (Way) -> Unit, tap: (Way) -> Unit) {
    val run = round.run
    val pictures = rememberPictures(listOf("sukkah", "shul", "boy", "bundle").map { "lulav_$it" })
    var pull by remember { mutableStateOf(Offset.Zero) }
    val flicked = remember { Animatable(0f) }
    LaunchedEffect(round.flick) {
        if (round.flick != null) {
            flicked.snapTo(0f)
            flicked.animateTo(1f, tween(340, easing = LinearEasing))
            flicked.snapTo(0f)
        }
    }
    val scope = rememberCoroutineScope()
    val shake = rememberShake(run.mistakes)
    val glowing = run.wanted.takeIf { !solved && (round.hint.visible || round.guide == Guide.GLOW || run.misses > 1) }
    val active by rememberUpdatedState(!solved)
    val waveNow by rememberUpdatedState(wave)
    val tapNow by rememberUpdatedState(tap)
    val first = round.custom.order.first()

    Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Order(round, glowing)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.weight(1f, fill = false), Alignment.Center) {
                val wide = minOf(maxWidth, maxHeight * 0.9f, 640.dp)
                fun at(x: Float) = wide * (x / 900)
                Box(Modifier.size(wide, wide / 0.9f).graphicsLayer { translationX = sin(shake.value * 4 * PI.toFloat()) * 7.dp.toPx() * shake.value }
                    .clip(RoundedCornerShape(26.dp)).testTag("lulav-stage")
                    .teaches("wave", !solved && run.step == 0 && run.waved == 0 && round.guide != Guide.NONE) { size ->
                        val u = size.width / 900
                        val far = hands + Offset(first.x, first.y) * REACH
                        listOf(hands, far, hands, far, hands).map { it * u }
                    }
                    .pointerInput(round) {
                        awaitEachGesture {
                            val touch = awaitFirstDown()
                            if (!active) return@awaitEachGesture
                            val u = 900f / size.width
                            val from = touch.position * u
                            val arrow = Way.entries.firstOrNull { (from - it.spot - Offset(0f, 25f)).run { abs(x) < 95 && abs(y) < 75 } }
                            if (arrow == null && (from.x !in 324f..621f || from.y !in 190f..610f)) return@awaitEachGesture
                            var swing = Swing()
                            var moved = false
                            var lifted = false
                            scope.launch { flicked.snapTo(0f) }
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == touch.id } ?: break
                                if (change.isConsumed) break
                                val way = change.position * u - from
                                if (way.getDistance() > 14) moved = true
                                if (moved && arrow == null) {
                                    if (change.positionChange() != Offset.Zero) change.consume()
                                    pull = way / maxOf(1f, way.getDistance() / REACH)
                                    if (active) {
                                        val (next, waved) = swing.move(way, round.run.wanted)
                                        swing = next
                                        waved?.let(waveNow)
                                    }
                                }
                                if (!change.pressed) {
                                    lifted = true
                                    break
                                }
                            }
                            pull = Offset.Zero
                            if (!lifted || !active) return@awaitEachGesture
                            // The hands come back by themselves.
                            if (arrow != null) { if (!moved) tapNow(arrow) } else swing.out?.takeIf { !swing.idle }?.let(waveNow)
                        }
                    }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val u = size.width / 900
                        val flick = round.flick?.first?.let { Offset(it.x, it.y) * (sin(flicked.value * PI.toFloat()) * REACH) } ?: Offset.Zero
                        withTransform({ scale(u, u, Offset.Zero) }) { lulavScene(pictures, round, if (pull != Offset.Zero) pull else flick, glowing) }
                    }
                    // For tests and screen readers. The touches belong to the stage below.
                    for (way in Way.entries) Box(Modifier.offset(at(way.spot.x - 95), at(way.spot.y - 50)).size(at(190f), at(150f)).testTag("lulav-way-$way")
                        .semantics {
                            contentDescription = way.reading.text
                            role = Role.Button
                            selected = way == glowing
                            if (!solved) onClick { tap(way); true }
                        }, Alignment.BottomCenter) {
                        Box(Modifier.clearAndSetSemantics {}.background(paper.copy(alpha = 0.85f), CircleShape).padding(horizontal = 7.dp)) {
                            Line(way.reading.text, (wide.value / 27).coerceIn(12f, 21f).sp, lines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** The six ways from right to left. What was done is filled in, and a guide also writes what is next. */
@Composable
private fun Order(round: LulavRound, glowing: Way?) {
    val run = round.run
    Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(4.dp)) {
        round.custom.order.forEachIndexed { i, way ->
            val done = i < run.step
            val lit = way == glowing
            val shown = done || lit || round.guide != Guide.NONE
            Column(Modifier.weight(1f).fillMaxHeight().slot(done, i == run.step && !run.resting, lit).testTag("lulav-slot-$i")
                .semantics(mergeDescendants = true) { stateDescription = "${if (done) LulavRun.WAVES else if (i == run.step) run.waved else 0} מתוך ${LulavRun.WAVES}" },
                Arrangement.spacedBy(1.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Canvas(Modifier.size(25.dp)) {
                    val u = size.width / 120
                    withTransform({
                        translate(size.width / 2, size.height / 2)
                        if (shown) rotate(way.turn, Offset.Zero)
                        scale(u, u, Offset.Zero)
                    }) { if (shown) drawPath(arrow, teal) else drawCircle(Color(0xFFD9CBA9), 13f, Offset.Zero) }
                }
                Line(if (shown || round.hallel) round.word(i).text else " ", 12.sp, lines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(LulavRun.WAVES) { Box(Modifier.size(6.dp).background(if (done || i == run.step && it < run.waved) Color(0xFF3FA34D) else Color(0xFFD9CBA9), CircleShape)) }
                }
            }
            if (round.hallel && i == 0) Box(Modifier.fillMaxHeight().slot(run.step > 0 && !run.resting, run.resting, run.resting).padding(horizontal = 6.dp).testTag("lulav-name"), Alignment.Center) {
                Line("לה׳", 13.sp, lines = 1)
            }
        }
    }
}

private fun Modifier.slot(done: Boolean, now: Boolean, lit: Boolean): Modifier {
    val shape = RoundedCornerShape(12.dp)
    return background(if (lit) Color(0xFFFFE9B5) else if (done) Color(0xFFD8F3ED) else paper, shape)
        .border(2.dp, if (lit) Color(0xFFD99A1C) else if (now) teal else if (done) Color(0xFF6FBCAE) else Color(0xFFD9CBA9), shape).padding(vertical = 4.dp)
}

private fun DrawScope.picture(image: ImageBitmap, x: Float, y: Float, w: Float, h: Float) = withTransform({
    translate(x, y)
    scale(w / image.width, h / image.height, Offset.Zero)
}) { drawImage(image) }

/** Everything on the stage, in its own units, as in tools/lulav-art.mjs. */
private fun DrawScope.lulavScene(pictures: Map<String, ImageBitmap>, round: LulavRound, pull: Offset, glowing: Way?) {
    fun art(name: String) = pictures.getValue("lulav_$name")
    picture(art(if (round.hallel) "shul" else "sukkah"), 0f, 0f, 900f, 1000f)
    for (way in Way.entries) withTransform({
        translate(way.spot.x, way.spot.y)
        rotate(way.turn, Offset.Zero)
        scale(if (way == glowing) 1.35f else 1.15f, if (way == glowing) 1.35f else 1.15f, Offset.Zero)
    }) {
        drawPath(arrow, if (way == glowing) Color(0xFFA86A00) else paper, style = Stroke(8f, join = StrokeJoin.Round))
        drawPath(arrow, if (way == glowing) gold else teal)
    }
    val at = hands + pull
    fun bundle() {
        val sleeve = Path().apply {
            moveTo(396f, 516f)
            quadraticTo((396 + at.x) / 2 + 8, maxOf(516f, at.y) + 26, at.x + 2, at.y + 14)
        }
        drawPath(sleeve, Color(0xFFCFDBE4), style = Stroke(42f, cap = StrokeCap.Round))
        drawPath(sleeve, Color(0xFFFDFDFB), style = Stroke(35f, cap = StrokeCap.Round))
        withTransform({
            translate(at.x, at.y)
            rotate(pull.x / 22, Offset.Zero)
        }) { picture(art("bundle"), -120f, -330f, 240f, 420f) }
    }
    // North is on the far side of the boy.
    val behind = pull.x < -8 && pull.y < -8
    if (behind) bundle()
    picture(art("boy"), 225f, 330f, 300f, 460f)
    if (!behind) bundle()
}
