package com.doradsoft.ulpan.fractions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Pressable
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.math.sqrt

@Composable
internal fun ScalesBoard(
    round: ScalesRound,
    solved: Boolean,
    reader: BoardReader<Reading>,
    answer: (Boolean) -> Unit,
) {
    var choice by rememberSaveable(round.left.key, round.right.key) { mutableStateOf<ScalesChoice?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val compact = maxHeight < 265.dp
        val buttonHeight = if (compact) 48.dp else 66.dp
        val gap = if (compact) 6.dp else 14.dp
        val stageHeight = (maxHeight - buttonHeight - gap).coerceIn(1.dp, maxWidth * 0.78f)
        val width = minOf(maxWidth, stageHeight * 2.15f)
        Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(gap)) {
            Balance(round, choice != null || solved, reader, Modifier.fillMaxWidth().height(stageHeight))
            // The symbols compare physical left to right, even on a Hebrew screen.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth().height(buttonHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in ScalesChoice.entries) {
                        val active = choice == option
                        val fill = when {
                            active && solved -> Teal
                            active -> Color(0xFFFFDFD3)
                            else -> Color.White
                        }
                        val edge = when {
                            active && solved -> Ink
                            active -> Color(0xFFA83317)
                            else -> Color(0xFFC7B697)
                        }
                        Pressable(Modifier.weight(1f).fillMaxHeight(), fill, edge, enabled = !solved,
                            tag = "compare-${option.name}",
                            onPreview = { reader.preview(option.label) },
                            onClick = {
                                choice = option
                                answer(option == round.correct)
                            }) {
                            val color = if (active && solved) Color.White else Ink
                            Column(Modifier.fillMaxSize().padding(horizontal = 3.dp).semantics { selected = active },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                BasicText(option.sign, Modifier.clearAndSetSemantics {},
                                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = color,
                                        fontSize = if (compact) 20.sp else 27.sp))
                                BasicText(option.label, maxLines = 1,
                                    autoSize = TextAutoSize.StepBased(10.sp, 19.sp, 0.5.sp),
                                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = color))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Balance(round: ScalesRound, revealed: Boolean, reader: BoardReader<Reading>, modifier: Modifier) {
    // After a mistake the lower pan is a visual hint. The beam stays level for equal values.
    val direction = when (round.correct) {
        ScalesChoice.LEFT -> 1f
        ScalesChoice.EQUAL -> 0f
        ScalesChoice.RIGHT -> -1f
    }
    val swing by animateFloatAsState(if (revealed) direction else 0f,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = 95f), label = "balance")
    BoxWithConstraints(modifier) {
        val unit = maxWidth / 360f
        val height = maxHeight / unit
        val drop = swing * height * 0.094f
        // A rigid beam has a constant half length. Each pan hangs straight down from its pivot.
        val reach = sqrt(112f * 112f - drop * drop)
        val left = Offset(180f - reach, height * 0.21f + drop)
        val right = Offset(180f + reach, height * 0.21f - drop)
        val suspension = height * 0.54f
        Canvas(Modifier.fillMaxSize().testTag("scale-beam").semantics {
            stateDescription = when {
                !revealed -> "ממתינים לתשובה"
                direction > 0 -> "הכף השמאלית נמוכה יותר"
                direction < 0 -> "הכף הימנית נמוכה יותר"
                else -> "המאזניים מאוזנים"
            }
        }) {
            val factor = size.width / 360f
            withTransform({ scale(factor, factor, Offset.Zero) }) {
                drawScales(height, left, right, suspension)
            }
        }
        for ((item, pivot) in listOf(round.left to left, round.right to right)) {
            val onLeft = item === round.left
            val side = if (onLeft) "שמאל" else "ימין"
            ScaleWeight(item, reader, side,
                Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset(unit * (pivot.x - 44f), unit * (pivot.y + suspension - 2f) - maxHeight * 0.43f)
                    .size(unit * 88, maxHeight * 0.43f)
                    .testTag(if (onLeft) "scale-left-${item.key}" else "scale-right-${item.key}"))
        }
    }
}

@Composable
private fun ScaleWeight(item: Fraction, reader: BoardReader<Reading>, side: String, modifier: Modifier) {
    val active = reader.active === item.reading && !reader.preparing && !reader.failed
    val shape = RoundedCornerShape(16)
    BoxWithConstraints(
        modifier.clip(shape).background(if (active) Color(0xFFFFF1C5) else Color.White)
            .border(2.dp, if (active) Color(0xFFB86A14) else Teal, shape)
            .clickable(role = Role.Button, onClickLabel = "הקראת השבר מ$side") { reader.read(item.reading) }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        val small = maxHeight < 62.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            if (!active || !small) FractionDigits(item, Modifier.weight(1f).fillMaxWidth(0.62f))
            if (active) {
                ReadAlongText(readAlong(item.reading.text, reader.highlightFor(item.reading)),
                    Modifier.height(if (small) 40.dp else 23.dp), maxLines = if (small) 2 else 1,
                    autoSize = TextAutoSize.StepBased(9.sp, 18.sp, 0.5.sp),
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, color = Ink))
            } else {
                Canvas(Modifier.fillMaxWidth(0.92f).height(if (small) 6.dp else 23.dp)
                    .padding(vertical = if (small) 0.dp else 6.dp)) {
                    val width = size.width / item.denominator
                    for (i in 0 until item.denominator) {
                        drawRect(if (i < item.numerator) Teal else Color(0xFFD4E3DE),
                            Offset(i * width, 0f), Size(width - 1.dp.toPx(), size.height))
                    }
                }
            }
        }
    }
}
