package com.doradsoft.ulpan.synonyms

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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

private val across = Reading("ע|בר|נו!", "ʔa|vˈaʁ|nu")
private val ontoTop = Reading("ה|ג|ענו ל|מע|לה!", "hi|ɡˈa|nu le|mˈa|la")
private val WATER = Color(0xFF3E8FC4)

/** A place for a card. A step of a bridge has a [word] of its own, and a stair has none. */
internal data class Step(val word: Reading?, val card: Reading)

/** Cards that become a bridge or stairs, and a boy who walks over them as far as they go, from the right. */
internal class PathRound(override val question: Reading, val steps: List<Step>, val cards: List<Reading>, override val missReading: Reading) : Challenge {
    val stairs = steps.all { it.word == null }
    override val source = if (stairs) "ארבע מילים מאותו סוג, בעוצמה עולה" else "על כל מילה מניחים מילה נרדפת לה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = steps.mapNotNull { it.word } + cards + missReading
    override val completionReading get() = if (stairs) ontoTop else across
    override val varietyKey get() = "${steps.map { it.card.text }}${cards.map { it.text }}"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptySet<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    /** How far the boy can walk. */
    internal val walked get() = steps.indices.takeWhile { it in placed }.size

    internal fun put(card: Int, step: Int): Boolean? {
        if (step in placed || used(card)) return null
        hint.dismiss()
        if (steps[step].card != cards[card]) {
            missed = card
            attempt++
            return false
        }
        placed = placed + step
        return if (placed.size == steps.size) true else null
    }

    private fun used(card: Int) = placed.any { steps[it].card == cards[card] }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("kid_boy", "kid_boy_wave", "tree_green"))
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        val way by animateFloatAsState(if (solved) steps.size + 1f else walked.toFloat(), tween(900), label = "walk")
        val waiting = steps.indices.firstOrNull { it !in placed }
        fun act(card: Int, step: Int) {
            if (!solved) put(card, step)?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
                    val wide = maxWidth
                    val tall = maxHeight
                    val bank = minOf(wide * 0.12f, 90.dp)
                    val each = (wide - bank * 2) / steps.size
                    val plank = 54.dp
                    val boy = minOf(tall * 0.3f, 130.dp)
                    val rise = if (stairs) (tall - boy - plank - 34.dp) / steps.size else 0.dp
                    val ground = if (stairs) tall - 26.dp else tall * 0.56f
                    fun top(step: Int) = if (stairs) ground - rise * (step + 1) else ground
                    fun left(step: Int) = wide - bank - each * (step + 1)
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFF9FDCF7), Color(0xFFE8F8FE))))
                        if (!stairs) {
                            drawRect(WATER, Offset(0f, size.height * 0.8f), Size(size.width, size.height * 0.2f))
                            for (i in 0..12) drawArc(Color(0x66FFFFFF), 180f, 180f, false, Offset(size.width * (i / 12f) - 20.dp.toPx() + sin(clock.floatValue + i) * 6.dp.toPx(), size.height * (0.86f + i % 2 * 0.06f)), Size(40.dp.toPx(), 12.dp.toPx()), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        }
                        val grass = Color(0xFF7DBB5E)
                        if (stairs) drawRect(grass, Offset(0f, ground.toPx()), Size(size.width, size.height)) else for (x in listOf(-20f, size.width - bank.toPx())) {
                            drawRoundRect(Color(0xFFB98A5E), Offset(x, ground.toPx()), Size(bank.toPx() + 20f, size.height), CornerRadius(12.dp.toPx()))
                            drawRoundRect(grass, Offset(x, ground.toPx()), Size(bank.toPx() + 20f, 18.dp.toPx()), CornerRadius(9.dp.toPx()))
                        }
                    }
                    if (!stairs) Image(pictures.getValue("tree_green"), null, Modifier.offset(-bank * 0.15f, ground - bank * 1.25f + 4.dp).width(bank * 1.1f))
                    for ((i, step) in steps.withIndex()) {
                        val there = solved || i in placed
                        val fall by animateFloatAsState(if (there) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 260f), label = "plank")
                        if (stairs) Box(Modifier.offset(left(i) + 3.dp, top(i) + plank / 2).size(each - 6.dp, ground - top(i) - plank / 2).background(Color(if (there) 0xFFE0B65E else 0xFFD5E3EA), RoundedCornerShape(8.dp)))
                        else Box(Modifier.offset(left(i) + each / 2 - 5.dp, top(i) + plank / 2).size(10.dp, tall).background(Color(0xFF8A5A34)))
                        Box(
                            Modifier.offset(left(i) + 2.dp, top(i)).size(each - 4.dp, plank).onGloballyPositioned { frames[i] = it.boundsInRoot() }
                                .background(if (there) Color(0xFFC98B5A) else if (over == i || hint.visible && i == waiting) Color(0xFFFFC23C) else Color(0x99FFFFFF), RoundedCornerShape(12.dp))
                                .border(3.dp, if (there) Color(0xFF8A5A34) else Color(0xFFB9C8D0), RoundedCornerShape(12.dp))
                                .answerClick(onPreview = { (if (there) step.card else step.word)?.let(reader::preview) }) { picked?.takeIf { !there }?.let { act(it, i) } ?: (if (there) step.card else step.word)?.let(reader::preview) }.testTag("step-$i"),
                            Alignment.Center,
                        ) {
                            if (there) Line(step.card.text, 17.sp, Modifier.graphicsLayer {
                                scaleX = 0.6f + 0.4f * fall
                                scaleY = scaleX
                            }, Color.White, 1)
                        }
                        step.word?.let { word ->
                            Box(Modifier.offset(left(i) + 4.dp, top(i) + plank + 10.dp).size(each - 8.dp, 50.dp).background(Color(0xFFFFF0C2), RoundedCornerShape(12.dp)).answerClick(onPreview = { reader.preview(word) }) { reader.preview(word) }, Alignment.Center) { Line(word.text, 18.sp, lines = 1) }
                        }
                    }
                    // He stands on the bank, then on a step, and at the end on the other bank or on the highest stair.
                    fun spot(step: Int) = when {
                        step <= 0 -> wide - maxOf(bank / 2, 34.dp) to ground
                        step > steps.size -> if (stairs) left(steps.size - 1) + each / 2 to top(steps.size - 1) else bank * 0.75f to ground
                        else -> left(step - 1) + each / 2 to top(step - 1)
                    }
                    val from = spot(way.toInt())
                    val to = spot(way.toInt() + 1)
                    val part = way - way.toInt()
                    val high = boy * 420f / 384f
                    Image(
                        pictures.getValue(if (solved && part == 0f) "kid_boy_wave" else "kid_boy"), null,
                        Modifier.offset(from.first + (to.first - from.first) * part - high * 240f / 420f / 2, from.second + (to.second - from.second) * part - high * 406f / 420f - (sin(part * 9.42f) * sin(part * 9.42f) * 8).dp).size(high * 240f / 420f, high),
                    )
                }
            }
            if (!solved) Hand(cards.indices.toList(), { !used(it) }, 60.dp, 2) { card, modifier ->
                DragCard("card-$card", cards[card], picked == card || hint.visible && waiting != null && steps[waiting].card == cards[card], if (missed == card) shake.value else 0f, frames, reader, { over = it }, { act(card, it) }, {
                    picked = card
                    reader.preview(cards[card])
                }, modifier, words = true) { Line(cards[card].text, 22.sp, lines = 1) }
            }
        }
    }
}
