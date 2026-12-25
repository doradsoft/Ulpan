package com.doradsoft.ulpan.prayer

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val skyQuestion = Reading("ה|זי|זו את ה|ש|מש", "ha|zˈi|zu ʔˈet ha|ʃˈe|meʃ")
private val dayDone = Reading("ע|בר|נו יום ש|לם!", "ʔa|vˈaʁ|nu jˈom ʃa|lˈem")

/** The colors of the sky, from the top and from the horizon, at every hour of the picture. */
private val skies = listOf(
    Triple(0f, 0xFF6C7FC4, 0xFFFFB27A), Triple(0.14f, 0xFF7EC8F2, 0xFFFDE3B5), Triple(0.38f, 0xFF4FB3F0, 0xFFC9ECFB), Triple(0.6f, 0xFF5FA8DE, 0xFFFFE6B5),
    Triple(0.74f, 0xFF6A5AA0, 0xFFFF8A5C), Triple(0.84f, 0xFF1B2350, 0xFF4B4788), Triple(1f, 0xFF0C1233, 0xFF1F2A5C),
)
/** The sun sets here, and the moon comes up. */
private const val DUSK = 0.75f

internal fun sky(t: Float): Pair<Color, Color> {
    val next = skies.indexOfFirst { it.first >= t }.coerceAtLeast(1)
    val (a, b) = skies[next - 1] to skies[next]
    val part = ((t - a.first) / (b.first - a.first)).coerceIn(0f, 1f)
    return lerp(Color(a.second), Color(b.second), part) to lerp(Color(a.third), Color(b.third), part)
}

/** The player moves the sun and the moon over the house, and stops them when it is the time of the [deeds]. Keep in sync with SwiftUI. */
internal class SkyRound(val deeds: List<Deed>, val times: List<DayPart>) : Challenge {
    override val question = skyQuestion
    override val source = "גררו את השמש לשעה הנכונה"
    override val autoReadings get() = listOf(deeds[0].reading)
    override val readings get() = deeds.map { it.reading } + times.map { it.reading }
    override val completionReading get() = dayDone
    override val missReading get() = told
    override val varietyKey get() = deeds.toString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = at

    internal var at by mutableIntStateOf(0)
        private set
    internal var hour by mutableFloatStateOf(0.36f)
        private set
    private var told by mutableStateOf<Reading?>(null)

    internal fun move(to: Float) {
        hint.dismiss()
        hour = to.coerceIn(0.02f, 0.98f)
    }

    /** The sun rests at the nearest part of the day. */
    internal fun rest(): Boolean? = choose(times.minBy { abs(it.at - hour) })

    internal fun choose(time: DayPart): Boolean? {
        if (at >= deeds.size) return null
        hint.dismiss()
        hour = time.at
        if (deeds[at].time != time) {
            told = time.reading
            return false
        }
        at++
        return if (at == deeds.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = times.getOrNull(index)?.let(::choose)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((deeds.map { it.picture } + "house").distinct())
        var held by remember { mutableStateOf(false) }
        val goal = if (solved) deeds.last().time.at else hour
        val t by animateFloatAsState(goal, if (held) snap() else tween(700, easing = FastOutSlowInEasing), label = "sky")
        val glow by rememberInfiniteTransition(label = "glow").animateFloat(0.9f, 1.12f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow")
        fun settle(result: Boolean?) {
            if (result == null && at < deeds.size) reader.preview(deeds[at].reading)
            result?.let(answer)
        }
        val done = if (solved) deeds.size else at
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("sky").semantics { contentDescription = times.minBy { abs(it.at - goal) }.reading.text }
                .teaches("sky", !solved) { size ->
                    val x = 1 - hour
                    listOf(Offset(size.width * x, size.height * 0.35f), Offset(size.width * if (x > 0.5f) x - 0.35f else x + 0.35f, size.height * 0.35f))
                }.pointerInput(solved) {
                    if (!solved) detectDragGestures(onDragStart = { held = true }, onDragCancel = { held = false }, onDragEnd = {
                        held = false
                        settle(rest())
                    }) { change, _ ->
                        change.consume()
                        move(1 - change.position.x / size.width)
                    }
                }) {
                val lit = hint.visible && !solved && at < deeds.size
                Canvas(Modifier.fillMaxSize()) { heaven(t, glow, if (lit) deeds[at].time.at else null) }
                Image(pictures.getValue("house"), null, Modifier.align(Alignment.BottomCenter).padding(bottom = maxHeight * 0.1f).size(minOf(maxWidth * 0.42f, maxHeight * 0.36f)),
                    colorFilter = ColorFilter.lighting(lerp(Color.White, Color(0xFF6F7CA8), ((t - 0.7f) / 0.16f).coerceIn(0f, 1f)), Color.Black))
                // Everything that was already done stays under its hour.
                for (time in times) Column(Modifier.align(Alignment.BottomStart).offset(x = (maxWidth * time.at - 62.dp).coerceIn(6.dp, maxWidth - 130.dp)).padding(bottom = 8.dp).width(124.dp), Arrangement.spacedBy(4.dp),
                    Alignment.CenterHorizontally) {
                    for (deed in deeds.take(done).filter { it.time == time }) Image(pictures.getValue(deed.picture), deed.reading.text, Modifier.size(76.dp).background(Color(0xE6FFFFFF), RoundedCornerShape(14.dp)).padding(5.dp))
                    Text(time.reading.text, Modifier.background(Color(0xE6FFFFFF), RoundedCornerShape(12.dp)).answerClick(enabled = !solved, onPreview = { reader.preview(time.reading) }) { settle(choose(time)) }
                        .padding(horizontal = 10.dp, vertical = 5.dp).testTag("time-$time"), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 21.sp, maxLines = 1)
                }
            }
            if (!solved && at < deeds.size) {
                val deed = deeds[at]
                Row(Modifier.fillMaxWidth().height(124.dp).background(Color.White, RoundedCornerShape(22.dp)).border(2.dp, Color(0xFFDFD5BF), RoundedCornerShape(22.dp))
                    .answerClick(onPreview = { reader.preview(deed.reading) }) { reader.preview(deed.reading) }.padding(10.dp).testTag("deed"), Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    Image(pictures.getValue(deed.picture), null, Modifier.fillMaxHeight().aspectRatio(1f))
                    Line(deed.reading.text, 25.sp)
                }
            }
        }
    }
}

/** Where the sun or the moon is at the hour [t]. The day goes from right to left. */
private fun DrawScope.light(t: Float): Offset {
    val ground = size.height * 0.62f
    val high = if (t < DUSK) sin(t / DUSK * PI.toFloat()) * 0.5f else ((t - DUSK) / 0.1f).coerceAtMost(1f) * 0.44f
    return Offset(size.width * (1 - t), ground - size.height * high)
}

private fun DrawScope.heaven(t: Float, glow: Float, goal: Float?) {
    val (top, low) = sky(t)
    drawRect(Brush.verticalGradient(listOf(top, low), 0f, size.height * 0.72f))
    val night = ((t - 0.76f) / 0.1f).coerceIn(0f, 1f)
    if (night > 0) for (i in 0 until 44) {
        val x = (i * 0.754878f).mod(1f)
        val y = (i * 0.569840f + 0.07f).mod(1f) * 0.52f
        drawCircle(Color.White, (1.1f + i % 3 * 0.7f).dp.toPx(), Offset(size.width * x, size.height * y), alpha = night * (0.55f + 0.45f * sin(glow * 9 + i)).coerceIn(0.2f, 1f))
    }
    val r = minOf(size.width, size.height) * 0.085f
    if (goal != null) drawCircle(Color(0xAAFFE08A), r * 1.7f * glow, light(goal))
    val here = light(t)
    if (t < DUSK) {
        drawCircle(Color(0x55FFF3B0), r * 1.65f * glow, here)
        drawCircle(Color(0xFFFFCB2E), r, here)
        drawCircle(Color(0xFFFFE27A), r * 0.72f, here - Offset(r * 0.12f, r * 0.12f))
    } else {
        drawCircle(Color(0x33FFFFFF), r * 1.5f * glow, here)
        drawCircle(Color(0xFFF6F0D2), r, here)
        for ((x, y, s) in listOf(Triple(-0.35f, -0.2f, 0.2f), Triple(0.25f, 0.3f, 0.26f), Triple(0.3f, -0.4f, 0.13f))) drawCircle(Color(0xFFDDD3AC), r * s, here + Offset(r * x, r * y))
    }
    val dark = night * 0.62f
    drawOval(lerp(Color(0xFF9CCB6B), Color(0xFF14233A), dark), Offset(-size.width * 0.3f, size.height * 0.6f), Size(size.width * 1.1f, size.height * 0.8f))
    drawOval(lerp(Color(0xFF7DB954), Color(0xFF10203A), dark), Offset(size.width * 0.2f, size.height * 0.64f), Size(size.width * 1.2f, size.height * 0.8f))
}

@Composable
internal fun Line(text: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = Ink, lines: Int = 2) = Text(text, modifier.staysOnCard(), color = color, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
    fontSize = size, lineHeight = size * 1.2f, textAlign = TextAlign.Center, maxLines = lines)
