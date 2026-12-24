package com.doradsoft.ulpan.plurals

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val allPopped = Reading("כל ה|בו|עות הת|פוצ|צו!", "kˈol ha|bu|ʔˈot hit|pots|tsˈu")
private const val MANY = 5

/** Bubbles with one thing or with many things in them. The bubble of the word that is said pops, and its things fall to the grass. */
internal class BubbleRound(things: List<Things>, random: Random) : Challenge {
    internal data class Bubble(val thing: Things, val many: Boolean) {
        val word get() = if (many) thing.many else thing.one
    }

    val bubbles = things.flatMap { listOf(Bubble(it, false), Bubble(it, true)) }.shuffled(random)
    val calls = bubbles.indices.shuffled(random)
    override val question get() = bubbles[call].word
    override val source = "מפוצצים את הבועה של המילה"
    override val readings get() = bubbles.map { it.word }
    override val completionReading get() = allPopped
    override val missReading get() = missed
    override val varietyKey get() = "${bubbles.map { it.word.text }}$calls"
    override val hint = TimedHint(6000)
    override val minimumHeight = 520.dp
    override val progressValue get() = popped

    /** How many bubbles popped. */
    internal var popped by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var wrong by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)
    internal val call get() = calls[popped.coerceAtMost(calls.lastIndex)]

    internal fun pop(bubble: Int): Boolean? {
        if (bubble in calls.take(popped)) return null
        hint.dismiss()
        if (bubble != call) {
            missed = bubbles[bubble].word
            wrong = bubble
            attempt++
            return false
        }
        popped++
        return if (popped == calls.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(bubbles.map { it.thing.picture }.distinct())
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp))) {
                val wide = maxWidth
                val tall = maxHeight
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF8AD4F7), Color(0xFFE3F6FD))))
                    drawOval(Color(0xFF8CC66B), Offset(-size.width * 0.2f, size.height * 0.76f), Size(size.width * 1.4f, size.height * 0.6f))
                }
                val columns = if (wide > tall) bubbles.size / 2 + bubbles.size % 2 else 2
                val rows = (bubbles.size + columns - 1) / columns
                val high = tall * 0.78f
                val side = minOf(wide / columns, high / rows) * 0.9f
                for ((i, bubble) in bubbles.withIndex()) {
                    val gone = solved || i in calls.take(popped)
                    val fall by animateFloatAsState(if (gone) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 60f), label = "fall")
                    val x = wide * ((i % columns + 0.5f) / columns) + (sin(clock.floatValue * 0.9f + i * 2) * 5).dp
                    val y = high * ((i / columns + 0.5f) / rows) + (sin(clock.floatValue * 1.3f + i) * 6).dp
                    val count = if (bubble.many) MANY else 1
                    val shift = if (wrong == i) (sin(shake.value * 22f) * 9 * shake.value).dp else 0.dp
                    if (fall < 1f) Canvas(Modifier.offset(x - side / 2 + shift, y - side / 2).size(side)) {
                        val part = (fall * 4).coerceIn(0f, 1f)
                        val r = size.minDimension / 2 * (1 + part * 0.25f)
                        drawCircle(Brush.radialGradient(listOf(Color(0x22FFFFFF), Color(0x88B9E8FF)), center, r), r, alpha = 1 - part)
                        drawCircle(Color.White, r - 2.dp.toPx(), style = Stroke(if (hint.visible && i == call) 7.dp.toPx() else 3.dp.toPx()), alpha = 1 - part)
                        drawArc(Color.White, 200f, 50f, false, Offset(r * 0.25f, r * 0.25f), Size(r * 1.5f, r * 1.5f), alpha = 1 - part, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
                    }
                    // Its things float inside it, and then lie on the grass.
                    val floor = wide / (bubbles.size)
                    for (k in 0 until count) {
                        val turn = k * 2 * PI.toFloat() / count - PI.toFloat() / 2
                        val inX = if (count == 1) x else x + side * 0.26f * cos(turn)
                        val inY = if (count == 1) y else y + side * 0.26f * sin(turn)
                        val inSize = side * if (count == 1) 0.56f else 0.29f
                        val downSize = minOf(floor * 0.42f, tall * 0.1f)
                        val downX = floor * (i + 0.5f) + downSize * if (count == 1) 0f else (k % 3 - 1) * 0.65f
                        val downY = tall * 0.9f + downSize * if (count == 1) 0f else if (k < 3) 0.25f else -0.5f
                        val now = lerp(inSize, downSize, fall)
                        Image(pictures.getValue(bubble.thing.picture), null, Modifier.offset(lerp(inX + shift, downX, fall) - now / 2, lerp(inY, downY, fall) - now / 2).size(now))
                    }
                    if (!gone) Box(Modifier.offset(x - side / 2, y - side / 2).size(side).clip(CircleShape).answerClick(onPreview = { reader.preview(bubble.word) }) { pop(i)?.let(answer) }.testTag("bubble-$i").semantics { contentDescription = bubble.word.text })
                }
            }
        }
    }
}
