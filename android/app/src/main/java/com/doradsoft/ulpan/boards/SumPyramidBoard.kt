package com.doradsoft.ulpan.boards

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import com.doradsoft.ulpan.jigsaw.puzzleArea

@Composable
internal fun SumPyramidBoard(round: SumPyramidRound, solved: Boolean, edit: (Char) -> Unit, check: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(solved) { if (!solved) focus.requestFocus() }
    BoxWithConstraints(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
        val key = event.nativeKeyEvent
        if (solved || key.action != KeyEvent.ACTION_DOWN || key.isAltPressed || key.isMetaPressed || key.isCtrlPressed) {
            return@onPreviewKeyEvent false
        }
        when (val code = key.keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> edit('0' + (code - KeyEvent.KEYCODE_0))
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> edit('0' + (code - KeyEvent.KEYCODE_NUMPAD_0))
            KeyEvent.KEYCODE_DEL -> edit('⌫')
            KeyEvent.KEYCODE_FORWARD_DEL -> edit('×')
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (!round.canCheck) return@onPreviewKeyEvent false
                if (key.repeatCount == 0) check()
            }
            else -> return@onPreviewKeyEvent false
        }
        true
    }.focusRequester(focus).focusable(!solved), contentAlignment = Alignment.Center) {
        if (maxWidth >= 610.dp && maxWidth > maxHeight) {
            val pad = minOf(317.dp, maxWidth * .36f)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                Tower(round, solved, Modifier.weight(1f, fill = false))
                NumberPad(round, solved, Modifier.width(pad), edit, check)
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)) {
                Tower(round, solved, Modifier.weight(1f, fill = false))
                NumberPad(round, solved, Modifier.widthIn(max = 368.dp).fillMaxWidth(), edit, check)
            }
        }
    }
}

@Composable
private fun Tower(round: SumPyramidRound, solved: Boolean, modifier: Modifier) {
    val rows = round.shape.rows
    val guide = round.guide
    val selected = round.focus
    BoxWithConstraints(modifier.aspectRatio(1.39f).testTag("pyramid-stack"), contentAlignment = AbsoluteAlignment.TopLeft) {
        val w = constraints.maxWidth.toFloat() / rows
        val h = constraints.maxHeight.toFloat() / rows
        for (row in 0 until rows) for (x in 0..row) {
            val i = pyramidOffset(row) + x
            val bounds = Rect(Offset((x + (rows - row - 1) / 2f) * w, row * h), Size(w, h))
            val locked = i in round.known
            val correct = locked && i !in round.given
            val wrong = i in round.errors
            val active = i == selected
            val support = guide?.first == i || guide?.second == i
            val text = round.text(i)
            val state = when {
                support -> "מספר שיעזור בחישוב"
                correct -> "נכון"
                locked -> "נתון"
                wrong -> "נסו שוב"
                active -> "להשלמה"
                else -> "ריקה"
            }
            val fill = when {
                support -> Color(0xFF9BDDED)
                correct -> Color(0xFFADE4C6)
                wrong -> Color(0xFFFFD7CB)
                active -> Color(0xFFFFDA74)
                locked -> Color(0xFFFFCE92)
                else -> Color(0xFFFFF0CA)
            }
            val edge = when {
                support -> Color(0xFF18758A)
                correct -> Teal
                wrong -> Color(0xFFC04D33)
                active -> Color(0xFFB56B0C)
                else -> Color(0xFFBB8150)
            }
            Box(puzzleArea(bounds).padding(2.dp).clip(RoundedCornerShape(9.dp)).testTag("pyramid-brick-$i")
                .semantics {
                    contentDescription = "שורה ${row + 1}, לבנה ${x + 1} משמאל"
                    stateDescription = state
                    this.selected = active
                }.clickable(enabled = !locked && !solved, role = Role.Button) { round.select(i) },
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val u = size.minDimension
                    val lighting = Brush.verticalGradient(listOf(Color.White.copy(alpha = .45f), Color.Transparent))
                    val radius = CornerRadius(.14f * u)
                    val face = Size(size.width - .047f * u, size.height - .12f * u)
                    val start = Offset(.023f, .02f) * u
                    drawRoundRect(edge, cornerRadius = radius)
                    drawRoundRect(fill, start, face, radius)
                    drawRoundRect(lighting, start, face, radius)
                    for (j in 0..2) {
                        val length = (.075f + .043f * ((i + j) % 3)) * u
                        val a = Offset(.124f + j * .22f, .76f + .035f * (j % 2)) * u
                        drawLine(edge.copy(alpha = .34f), a, a + Offset(length, 0f), .02f * u, StrokeCap.Round)
                    }
                    drawLine(Color.White.copy(alpha = .8f), Offset(.15f, .09f) * u,
                        Offset(size.width - .15f * u, .09f * u), .023f * u, StrokeCap.Round)
                    if (active || support) {
                        val line = .055f * u
                        drawRoundRect(edge, Offset(line / 2, line / 2), Size(size.width - line, size.height - line),
                            radius, style = Stroke(line))
                    }
                    if (correct || wrong) {
                        val badge = Offset(size.width - .18f * u, .18f * u)
                        drawCircle(edge, .12f * u, badge)
                        fun stroke(a: Offset, b: Offset) = drawLine(Color.White, badge + a * u, badge + b * u,
                            .032f * u, StrokeCap.Round)
                        if (wrong) {
                            stroke(Offset(-.05f, -.05f), Offset(.05f, .05f))
                            stroke(Offset(-.05f, .05f), Offset(.05f, -.05f))
                        } else {
                            stroke(Offset(-.069f, 0f), Offset(-.024f, .045f))
                            stroke(Offset(-.024f, .045f), Offset(.067f, -.05f))
                        }
                    }
                }
                val ink = if (wrong) Color(0xFF922B19) else if (locked || text.isNotEmpty()) Ink else edge
                Box(Modifier.fillMaxSize(.72f).padding(bottom = 3.dp), contentAlignment = Alignment.Center) {
                    PyramidText(text.ifEmpty { "?" }, ink, 35)
                }
            }
        }
    }
}

@Composable
private fun NumberPad(round: SumPyramidRound, solved: Boolean, modifier: Modifier, edit: (Char) -> Unit, check: () -> Unit) {
    val guide = round.guide
    val message = when {
        guide != null -> {
            val op = if (guide.subtract) "−" else "+"
            "${round.values[guide.first]} $op ${round.values[guide.second]} = ?"
        }
        solved -> "הפירמידה הושלמה!"
        else -> "הקלידו את המספר החסר"
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.fillMaxWidth().height(40.dp).testTag("pyramid-action")
            .background(if (guide == null) Color(0xFFF5ECCE) else Color(0xFFDCF3F8), RoundedCornerShape(13.dp))
            .semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center) {
            PyramidText(message, Ink, if (guide == null) 19 else 24, equation = guide != null)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            for (line in listOf("123", "456", "789", "⌫0✓")) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (key in line) {
                        val submit = key == '✓'
                        val erase = key == '⌫'
                        val enabled = !solved && ((!submit && !erase) || round.canCheck)
                        val tag = when {
                            submit -> "pyramid-check"
                            erase -> "pyramid-delete"
                            else -> "pyramid-key-$key"
                        }
                        val fill = when {
                            !enabled -> Color(0xFFE2E9E5)
                            submit -> Teal
                            erase -> Color(0xFFFFE1AD)
                            else -> Color.White
                        }
                        val edge = if (enabled) Teal else Color(0xFFBECFC7)
                        Pressable(Modifier.weight(1f), fill, edge, enabled, tag,
                            onClick = { if (submit) check() else edit(key) }) {
                            Box(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 4.dp).semantics {
                                if (erase) contentDescription = "מחיקת ספרה"
                            }, contentAlignment = Alignment.Center) {
                                val ink = if (!enabled) Color(0xFF566F66) else if (submit) Color.White else Ink
                                PyramidText(if (submit) "בדיקה" else key.toString(), ink, if (submit) 19 else 26)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PyramidText(text: String, ink: Color, max: Int, equation: Boolean = false) {
    BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, max.sp, .5.sp),
        style = TextStyle(color = ink, fontFamily = Body, textAlign = TextAlign.Center,
            textDirection = if (equation) TextDirection.Ltr else TextDirection.Content, fontWeight = FontWeight.Bold))
}
