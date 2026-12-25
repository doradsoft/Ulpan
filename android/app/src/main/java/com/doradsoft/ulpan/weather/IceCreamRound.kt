package com.doradsoft.ulpan.weather

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.DragCard
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.random.Random

private val colderQuestion = Reading("אי|פה קר יו|תר?", "ʔˈej|fo kˈaʁ jo|tˈeʁ")
private val iceCream = Reading("גלי|דה", "ɡli|dˈa")
private val thermometer = Reading("מד|חום", "mad|χˈom")
private val melted = Reading("ה|גלי|דה נ|מ|סה", "ha|ɡli|dˈa na|mˈa|sa")

/** Two thermometers without numbers. The ice cream goes to the colder place, and in the warmer one it melts. Keep in sync with SwiftUI. */
internal class IceCreamRound(val degrees: List<Int>) : Challenge {
    val target = if (degrees[0] < degrees[1]) 0 else 1
    override val question = colderQuestion
    override val source = "שימו את הגלידה במקום שבו היא לא תימס"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(iceCream, thermometer)
    override val completionReading get() = null
    override val missReading get() = melted
    override val varietyKey get() = "$degrees"
    override val hint = TimedHint(5000)
    override val minimumHeight = 520.dp

    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun put(place: Int): Boolean {
        hint.dismiss()
        if (place == target) return true
        missed = place
        attempt++
        return false
    }

    override fun onNumber(index: Int): Boolean? = if (index in 0..1) put(index) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("icecream"))
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val melt = remember { Animatable(1f) }
        val clock by rememberSceneClock()
        LaunchedEffect(attempt) {
            if (missed != null) {
                melt.snapTo(0f)
                melt.animateTo(1f, tween(1500))
            }
        }
        fun give(place: Int) {
            if (!solved) answer(put(place))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                    for (place in 0..1) {
                        val degree = degrees[place]
                        val lit = over == place || hint.visible && place == target
                        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[place] = it.boundsInRoot() }.clip(RoundedCornerShape(24.dp))
                            .border(if (lit) 6.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(24.dp))
                            .answerClick(onPreview = { reader.preview(thermometer) }) { give(place) }.testTag("yard-$place")
                            .semantics { contentDescription = "מדחום"; stateDescription = degrees(degree).text }) {
                            Canvas(Modifier.fillMaxSize()) {
                                // Only the thermometers tell the weather until the ice cream has its place.
                                if (solved) outdoors(((degree + 10) / 48f).coerceIn(0f, 1f), 0f, ((3 - degree) / 4f).coerceIn(0f, 1f), clock)
                                else drawRect(Color(0xFFDDEBF3))
                                gauge(degree)
                            }
                            val side = minOf(maxWidth * 0.6f, maxHeight * 0.26f)
                            val here = Modifier.align(AbsoluteAlignment.BottomLeft).absoluteOffset(maxWidth / 2 - side / 2, -maxHeight * 0.03f).size(side)
                            if (solved && place == target) Image(pictures.getValue("icecream"), null, here)
                            if (missed == place && melt.value < 1f) {
                                Canvas(here) { drawOval(Color(0xFFF6C5CF), Offset(size.width * 0.5f * (1 - melt.value), size.height * 0.88f), Size(size.width * melt.value, size.height * 0.12f)) }
                                Image(pictures.getValue("icecream"), null, here.graphicsLayer {
                                    scaleY = 1 - melt.value * 0.9f
                                    scaleX = 1 + melt.value * 0.25f
                                    alpha = 1 - melt.value * melt.value
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                })
                            }
                        }
                    }
                }
                if (!solved) Hand(listOf(0), { true }, 116.dp, 2) { _, modifier ->
                    DragCard("icecream", iceCream, false, 0f, places, reader, { over = it }, { give(it) }, { reader.preview(iceCream) }, modifier) {
                        Image(pictures.getValue("icecream"), null, Modifier.fillMaxSize().padding(8.dp))
                    }
                }
            }
        }
    }

    /** A thermometer with colors and without numbers. */
    private fun DrawScope.gauge(degree: Int) {
        val middle = size.width / 2
        val tube = 28.dp.toPx()
        val low = size.height * 0.6f
        val top = size.height * 0.09f
        fun y(at: Int) = top + (low - tube * 1.3f - top) * (40 - at) / 55f
        drawRoundRect(Color.White, Offset(middle - tube * 1.9f, size.height * 0.03f), Size(tube * 3.8f, low + tube * 1.4f - size.height * 0.03f), CornerRadius(tube))
        for ((from, to, color) in listOf(Triple(-15, 15, Color(0xFF7FB6EA)), Triple(15, 28, Color(0xFF8CCB74)), Triple(28, 40, Color(0xFFF0806C))))
            drawRoundRect(color, Offset(middle + tube * 0.8f, y(to)), Size(tube * 0.7f, y(from) - y(to) - 3.dp.toPx()), CornerRadius(5.dp.toPx()))
        val liquid = lerp(Color(0xFF2F78C8), Color(0xFFD9342B), ((degree + 2) / 26f).coerceIn(0f, 1f))
        for ((color, wide) in listOf(Color(0xFFB9C6D3) to tube + 6.dp.toPx(), Color(0xFFF2F7FB) to tube)) {
            drawLine(color, Offset(middle, top), Offset(middle, low), wide, StrokeCap.Round)
            drawCircle(color, wide * 0.95f, Offset(middle, low))
        }
        drawCircle(liquid, tube * 0.85f, Offset(middle, low))
        drawLine(liquid, Offset(middle, y(degree)), Offset(middle, low), tube * 0.6f)
    }

    companion object {
        /** The degrees come from anywhere on the scale, so the colder place may be warm as well. */
        fun deal(random: Random): IceCreamRound {
            val cold = (-10..16).random(random)
            return IceCreamRound(listOf(cold, cold + (9..20).random(random)).shuffled(random))
        }
    }
}
