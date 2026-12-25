package com.doradsoft.ulpan.niqqud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as Outline
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

internal fun niqqudDrawingRounds(level: Difficulty, random: Random): List<Challenge> =
    niqqudMarks(level).shuffled(random).take(5).map { NiqqudDrawing(it, level) }

internal enum class NiqqudGuide { NONE, TRACE, FAINT, HINT }

private fun DrawScope.drawGuide(mark: Mark, guide: NiqqudGuide) {
    when (guide) {
        NiqqudGuide.NONE -> return
        NiqqudGuide.HINT -> drawInk(mark.model, Color(0xFFFFCA65), 8f)
        NiqqudGuide.TRACE, NiqqudGuide.FAINT -> {
            val color = Teal.copy(alpha = if (guide == NiqqudGuide.TRACE) .68f else .40f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(3f, 4.75f))
            for (stroke in mark.model) {
                if (stroke.size == 1) {
                    drawCircle(color, 3.4f, stroke.first().offset, style = Outline(1.6f))
                } else {
                    drawLine(color, stroke.first().offset, stroke.last().offset, 2.4f, StrokeCap.Round, dash)
                }
            }
        }
    }
}

internal class NiqqudDrawing(val mark: Mark, private val level: Difficulty) : Challenge {
    override val question = Reading("ציי|רו את סי|מן ה|ני|קוד", "tsaj|ʁˈu et si|mˈan ha|ni|kˈud")
    override val readings = listOf(mark.label)
    override val autoReadings = readings
    override val hint = TimedHint(4000)
    override val source = "געו פעם אחת לנקודה, והחליקו כדי לצייר קו"
    override val minimumHeight = 478.dp
    override val varietyKey get() = mark.name

    fun guide(solved: Boolean): NiqqudGuide = when {
        solved -> NiqqudGuide.NONE
        hint.visible -> NiqqudGuide.HINT
        level == Difficulty.LITTLE -> NiqqudGuide.TRACE
        level == Difficulty.BIG -> NiqqudGuide.FAINT
        else -> NiqqudGuide.NONE
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var ink by rememberSaveable { mutableStateOf<List<Stroke>>(emptyList()) }
        var live by remember { mutableStateOf<Stroke>(emptyList()) }
        var wrong by rememberSaveable { mutableStateOf(false) }
        val active = !solved && ink.isNotEmpty() && live.isEmpty()
        // A finished sign needs no button.
        LaunchedEffect(ink) { if (!solved && mark.accepts(ink)) answer(true) }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Pressable(Modifier.height(48.dp), Color(0xFFFFEDC9), Color(0xFFDFBB75),
                onClick = { reader.read(mark.label) }) {
                ReadAlongText(readAlong(mark.label.text, reader.highlightFor(mark.label)),
                    Modifier.fillMaxHeight().wrapContentHeight().padding(horizontal = 22.dp), maxLines = 1,
                    autoSize = TextAutoSize.StepBased(14.sp, 26.sp),
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = Ink))
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                val edge = when {
                    wrong -> Color(0xFFB53D25)
                    solved -> Teal
                    else -> Color(0xFFAFCECE)
                }
                val shape = RoundedCornerShape(24.dp)
                Canvas(Modifier.sizeIn(maxWidth = 420.dp, maxHeight = 420.dp).aspectRatio(1f)
                    .background(Color.White, shape).border(2.dp, edge, shape)
                    .testTag("niqqud-paper").semantics { contentDescription = "כתבו ${mark.label.text}" }
                    .pointerInput(solved, reader) {
                        if (solved) return@pointerInput
                        fun Offset.normalized() = Point(x * 100 / size.width, y * 100 / size.height)
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            reader.stop()
                            if (ink.size >= 8) return@awaitEachGesture
                            wrong = false
                            val points = mutableListOf(down.position.normalized())
                            live = points
                            try {
                                while (true) {
                                    val move = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (move.isConsumed) break
                                    move.consume()
                                    val p = move.position.normalized()
                                    if (points.size < 256 && (p.offset - points.last().offset).getDistance() > .65f) {
                                        points += p
                                        live = points.toList()
                                    }
                                    if (!move.pressed) {
                                        ink = ink + listOf(points.toList())
                                        break
                                    }
                                }
                            } finally {
                                live = emptyList()
                            }
                        }
                    }) {
                    scale(size.width / 100f, pivot = Offset.Zero) {
                        drawCarrier(mark, paper = true)
                        drawGuide(mark, guide(solved))
                        drawInk(ink, if (wrong) edge else Teal, 5f)
                        drawInk(listOf(live), Ink, 5f)
                    }
                }
            }
            Row(Modifier.widthIn(max = 460.dp).fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fun act(action: () -> Unit) {
                    if (active) {
                        wrong = false
                        action()
                    }
                }
                @Composable
                fun RowScope.button(label: String, tag: String, check: Boolean = false, action: () -> Unit) {
                    Pressable(Modifier.weight(1f).fillMaxHeight(),
                        if (!active) Color(0xFFECEDE8) else if (check) Teal else Color.White,
                        if (active) Teal else Color(0xFFBFCAC7), active, "niqqud-$tag", { act(action) }) {
                        BasicText(label, Modifier.fillMaxSize().wrapContentSize().padding(horizontal = 6.dp),
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(11.sp, 20.sp),
                            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                                color = if (check && active) Color.White else Ink))
                    }
                }
                button("ביטול קו", "undo") { ink = ink.dropLast(1) }
                button("ניקוי", "clear") { ink = emptyList() }
                button("בדיקה", "check", check = true) {
                    wrong = !mark.accepts(ink)
                    answer(!wrong)
                }
            }
        }
    }
}
