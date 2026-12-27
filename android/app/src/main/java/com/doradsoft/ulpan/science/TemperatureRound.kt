package com.doradsoft.ulpan.science

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs

internal class TemperatureRound(private val scale: ThermalScale) : Challenge {
    override val question = Reading("כ|וו|נו את נ|קו|דות ה|ה|ת|כה ו|ה|ר|תי|חה",
        "ka|ve|nˈu et ne|ku|dˈot ha|ha|ta|χˈa ve|ha|ʁe|ti|χˈa")
    override val varietyKey get() = scale.chemical.symbol
    override val autoReadings = listOf(scale.chemical.name)
    override val readings = autoReadings
    override val hint = TimedHint(4200)
    override val minimumHeight = 552.dp
    override val boardWidth = 580.dp
    override val source = "מעלות צלזיוס בקירוב · לחץ של אטמוספרה אחת"

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var melt by rememberSaveable { mutableStateOf<Int?>(null) }
        var boil by rememberSaveable { mutableStateOf<Int?>(null) }
        fun value(upper: Boolean) = if (upper) boil else melt
        fun locked(upper: Boolean) = value(upper) == scale.target(upper)
        fun change(upper: Boolean, requested: Int, drag: Boolean) {
            if (solved || locked(upper)) return
            hint.dismiss()
            val other = value(!upper) ?: scale.start(!upper)
            val next = scale.move(upper, requested, other, drag)
            if (upper) boil = next else melt = next
            if (locked(true) && locked(false)) answer(true)
            else if (drag && !locked(upper)) answer(false)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                val sample = scale.chemical
                Row(Modifier.widthIn(max = 392.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFE7B1)).testTag("temperature-sample")
                    .clickable(role = Role.Button) { reader.read(sample.name) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SampleImage(sample.symbol, Modifier.size(64.dp))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                            TemperatureText(sample.symbol, modifier = Modifier.weight(1f, fill = false))
                            TemperatureText(sample.name.text, modifier = Modifier.weight(1f, fill = false))
                        }
                        BasicText("הדגימה ב־\u206620°C\u2069", maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, 16.sp),
                            style = TextStyle(fontFamily = Body, color = Teal, fontWeight = FontWeight.Bold,
                                textDirection = TextDirection.Rtl))
                    }
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    var moving by remember { mutableStateOf<Boolean?>(null) }
                    var preview by remember { mutableStateOf<Int?>(null) }
                    fun shown(upper: Boolean) = if (moving == upper) preview else value(upper)
                    fun fraction(upper: Boolean) = scale.position(shown(upper) ?: scale.start(upper))
                    val track = (maxHeight - 68.dp).coerceAtLeast(1.dp)
                    val w = maxWidth / 3
                    val yTop = fraction(true)
                    val yBottom = fraction(false)
                    Box(Modifier.fillMaxSize().testTag("temperature-rail").pointerInput(scale) {
                        val inset = 34.dp.toPx()
                        fun y(position: Float) = (position - inset) / (size.height - 2 * inset).coerceAtLeast(1f)
                        fun update(position: Float) {
                            val upper = moving ?: return
                            preview = scale.move(upper, scale.valueAt(y(position)),
                                value(!upper) ?: scale.start(!upper), false)
                        }
                        detectVerticalDragGestures(
                            onDragStart = { p ->
                                val upper = when {
                                    p.x < size.width / 3f -> false
                                    p.x > size.width * 2f / 3 -> true
                                    else -> abs(y(p.y) - fraction(true)) <= abs(y(p.y) - fraction(false))
                                }
                                if (!locked(upper)) {
                                    hint.dismiss()
                                    moving = upper
                                }
                                update(p.y)
                            },
                            onDragCancel = { moving = null },
                            onDragEnd = {
                                moving?.let { change(it, preview ?: scale.start(it), true) }
                                moving = null
                            },
                        ) { event, _ -> event.consume(); update(event.position.y) }
                    }) {
                        PhaseColumn(yTop, yBottom, Modifier.align(Alignment.Center).width(w).height(track))
                        for (upper in listOf(false, true)) {
                            val degrees = shown(upper)
                            val target = scale.target(upper)
                            val correct = locked(upper)
                            val guidance = if (hint.visible) null else numericGuidance(degrees, target)
                            val hue = when {
                                correct -> Teal
                                degrees != null -> Color(0xFFB43B26)
                                else -> Ink
                            }
                            val label = if (upper) "רתיחה" else "התכה"
                            val text = when {
                                correct -> "✓ $target°C"
                                hint.visible -> "☞ $target°C"
                                degrees != null -> "$degrees°C"
                                else -> "↕"
                            }
                            Box(Modifier.absoluteOffset(x = if (upper) w else 0.dp, y = track * fraction(upper))
                                .width(w * 2).height(68.dp)) {
                                Box(Modifier.align(Alignment.Center).fillMaxWidth().height(4.dp).background(hue))
                                Column(Modifier.align(if (upper) Alignment.CenterEnd else Alignment.CenterStart)
                                    .width(w).height(68.dp).background(hue, RoundedCornerShape(15.dp))
                                    .padding(4.dp).testTag("temperature-$upper").semantics(mergeDescendants = true) {
                                        stateDescription = when {
                                            correct -> "ננעל"
                                            guidance != null -> guidance.describe(text)
                                            else -> "גררו למעלה או למטה"
                                        }
                                        if (!correct) setProgress {
                                            change(upper, it.toInt(), false)
                                            true
                                        }
                                    }, horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    val line = Modifier.weight(1f, fill = false)
                                    TemperatureText(label, Color.White, line)
                                    TemperatureText(text, Color.White, line)
                                    if (guidance != null) TemperatureText(guidance.text, Color.White, line)
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (upper in listOf(false, true)) {
                        Row(Modifier.widthIn(max = 112.dp).weight(1f, fill = false)) {
                            for (step in listOf(-1, 1)) {
                                val changeName = if (step == 1) "העלאת" else "הורדת"
                                val label = if (upper) "רתיחה" else "התכה"
                                TextButton(
                                    onClick = { change(upper, (value(upper) ?: scale.start(upper)) + step, false) },
                                    enabled = !solved && !locked(upper),
                                    modifier = Modifier.weight(1f).fillMaxHeight().semantics {
                                        contentDescription = "$changeName נקודת ה$label במעלה אחת"
                                    }, contentPadding = PaddingValues(0.dp),
                                ) {
                                    Text(if (step == 1) "+" else "−", fontFamily = Body, fontSize = 26.sp,
                                        color = if (locked(upper)) Color.Gray else Ink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemperatureText(label: String, color: Color = Ink, modifier: Modifier = Modifier) {
    BasicText(label, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, 21.sp, .5.sp),
        style = TextStyle(fontFamily = Body, color = color, fontWeight = FontWeight.Bold,
            textDirection = TextDirection.ContentOrLtr, textAlign = TextAlign.Center))
}

@Composable
private fun PhaseColumn(top: Float, bottom: Float, modifier: Modifier) {
    val shape = RoundedCornerShape(17.dp)
    BoxWithConstraints(modifier.clip(shape).border(2.dp, Ink, shape)) {
        val h = maxHeight
        val positions = listOf(0f, top, bottom, 1f)
        val colors = listOf(Color(0xFFFFDFBA), Color(0xFFB9E8FB), Color(0xFFC7EBD6))
        val labels = listOf("גז", "נוזל", "מוצק")
        for (i in 0..2) {
            Box(Modifier.fillMaxWidth().absoluteOffset(y = h * positions[i])
                .height(h * (positions[i + 1] - positions[i])).background(colors[i]), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    // Separate, clustered or ordered particles around a clear label.
                    val rows = listOf(3, 6, 7)[i]
                    val r = minOf(size.height / (rows * 3), size.width / 28)
                    repeat(2) { side ->
                        repeat(rows) { row ->
                            val wiggle = if (i == 2 || row % 2 == 0) 0f else if (i == 1) .038f else .078f
                            val x = (.09f + wiggle) * size.width
                            drawCircle(Ink.copy(alpha = .52f), r,
                                Offset(if (side == 0) x else size.width - x, (row + .5f) * size.height / rows))
                        }
                    }
                }
                TemperatureText(labels[i])
            }
        }
    }
}
