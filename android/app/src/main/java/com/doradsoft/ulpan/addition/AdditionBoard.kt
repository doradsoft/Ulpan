package com.doradsoft.ulpan.addition

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.counting.CountableNumber
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong

@Composable
internal fun AdditionScreen(onHome: () -> Unit, difficulty: Difficulty, today: HebrewDay) {
    var mode by rememberSaveable { mutableStateOf(AdditionMode.ITEMS) }
    key(difficulty, mode) {
        ChallengeRounds(Game.ADDITION, onHome, difficulty) { level, random ->
            additionRounds(level, random, today, mode) { mode = it }
        }
    }
}

@Composable
internal fun AdditionBoard(
    round: AdditionRound,
    solved: Boolean,
    reader: BoardReader<Reading>,
    answer: (Boolean) -> Unit,
    changeMode: (AdditionMode) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val height = minOf(maxHeight, if (round.topic == null) 370.dp else 450.dp)
        val gap = (height * .055f).coerceIn(6.dp, 24.dp)
        Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().height(height),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
            ModePicker(round.mode, changeMode)
            Equation(round, solved, reader, Modifier.fillMaxWidth().weight(1f))
            Choices(round, solved, reader, answer, Modifier.widthIn(max = 580.dp).fillMaxWidth()
                .height((height * .22f).coerceIn(50.dp, 84.dp)))
        }
    }
}

@Composable
private fun ModePicker(current: AdditionMode, select: (AdditionMode) -> Unit) {
    Row(Modifier.widthIn(max = 280.dp).fillMaxWidth().background(Color(0xFFE5EFE9), CircleShape)
        .selectableGroup().padding(3.dp)) {
        for (mode in AdditionMode.entries) {
            val active = mode == current
            Box(Modifier.weight(1f).height(48.dp).clip(CircleShape)
                .background(if (active) Teal else Color.Transparent)
                .testTag("addition-${mode.name}")
                .selectable(active, role = Role.RadioButton) { select(mode) },
                contentAlignment = Alignment.Center) {
                BasicText(mode.label, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 20.sp),
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Ink))
            }
        }
    }
}

private val numeral = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
    textAlign = TextAlign.Center)

private val operandPalettes = listOf(
    (Color(0xFFFFEDC1) to Color(0xFFE8C379)) to (Color(0xFFDFEBFF) to Color(0xFFA8C7E9)),
    (Color(0xFFE4F4E7) to Color(0xFF9EC9A8)) to (Color(0xFFFFE6D6) to Color(0xFFE5B398)),
    (Color(0xFFEEE8FF) to Color(0xFFBEB0E5)) to (Color(0xFFFFF1C9) to Color(0xFFE5CA7B)),
    (Color(0xFFE0F4F4) to Color(0xFF9AC9C9)) to (Color(0xFFFFE5EE) to Color(0xFFE2AEBF)),
)

@Composable
private fun Equation(round: AdditionRound, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier) {
    // Keep the equation visually left-to-right inside the Hebrew game.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val signWidth = (maxWidth * .10f).coerceAtMost(76.dp)
            val shape = RoundedCornerShape(20.dp)
            val illustrated = round.counted != null
            val height = if (illustrated) maxHeight else minOf(maxHeight, maxWidth * .32f)
            val palette = operandPalettes[round.paletteIndex % operandPalettes.size]
            Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically) {
                for (index in 0..1) {
                    val count = if (index == 0) round.left else round.right
                    val (fill, edge) = if (index == 0) palette.first else palette.second
                    Operand(count, maxOf(round.left, round.right), round.counted, solved, reader,
                        round.readings[index], Modifier.weight(1f).fillMaxHeight().clip(shape)
                            .background(fill).border(1.dp, edge, shape).testTag("addend-$index"))
                    BasicText(if (index == 0) "+" else "=", Modifier.width(signWidth),
                        maxLines = 1, autoSize = TextAutoSize.StepBased(14.sp, 54.sp), style = numeral)
                }
                Box(Modifier.weight(if (illustrated) .58f else 1f)
                    .height(minOf(height, this@BoxWithConstraints.maxWidth * .25f))
                    .background(if (solved) Teal else Color(0xFFE2F4EC), shape)
                    .border(2.dp, Teal, shape).padding(4.dp), contentAlignment = Alignment.Center) {
                    BasicText(if (solved) round.sum.toString() else "?", Modifier.testTag("addition-result"), maxLines = 1,
                        autoSize = TextAutoSize.StepBased(12.sp, 82.sp),
                        style = numeral.copy(color = if (solved) Color.White else Teal))
                }
            }
        }
    }
}

@Composable
private fun Operand(
    count: Int, larger: Int, counted: CountableObject?, solved: Boolean, reader: BoardReader<Reading>,
    reading: Reading, modifier: Modifier,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val showNumber = counted == null || solved || revealed
    val active = reader.active === reading && !reader.failed
    val action = when {
        counted == null || solved -> "הקראת המספר"
        revealed -> "חזרה לפריטים"
        else -> "הצגת המספר"
    }
    Box(modifier.clickable(enabled = reader.soundOn || (counted != null && !solved),
        role = Role.Button, onClickLabel = action) {
        if (counted != null && !solved) revealed = !revealed
        if (counted == null || solved || revealed) reader.read(reading)
    }.padding(5.dp), contentAlignment = Alignment.Center) {
        if (!showNumber) {
            Items(count, larger, counted)
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                BasicText(count.toString(), Modifier.weight(1f, fill = false), maxLines = 1,
                    autoSize = TextAutoSize.StepBased(12.sp, 82.sp), style = numeral)
                Box(Modifier.fillMaxHeight(.32f), contentAlignment = Alignment.Center) {
                    if (active) ReadAlongText(readAlong(reading.text, reader.highlightFor(reading)),
                        maxLines = 2, autoSize = TextAutoSize.StepBased(9.sp, 20.sp),
                        style = numeral.copy(color = Teal, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun Items(count: Int, larger: Int, counted: CountableObject) {
    // Fit the larger group first, so each object has the same size on both sides.
    BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics {
        contentDescription = "${counted.item}, $count"
    }, contentAlignment = Alignment.Center) {
        fun rows(n: Int, columns: Int) = (n + columns - 1) / columns
        fun cell(columns: Int) = minOf(maxWidth / columns, maxHeight / rows(larger, columns), 96.dp)
        val columns = (1..larger).maxBy { cell(it) }
        val size = cell(columns)
        val font = with(LocalDensity.current) { (size * .76f).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(rows(count, columns)) { row ->
                Row {
                    repeat(minOf(columns, count - row * columns)) {
                        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                            Text(counted.symbol, fontSize = font, lineHeight = font, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Choices(
    round: AdditionRound, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier,
) {
    var attempted by rememberSaveable { mutableIntStateOf(-1) }
    BoxWithConstraints(modifier) {
        val shortcuts = maxWidth >= 480.dp
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            round.choices.forEachIndexed { index, value ->
                val right = solved && value == round.sum
                val wrong = !solved && index == attempted
                val fill = when {
                    right -> Teal
                    wrong -> Color(0xFFFFE3D9)
                    else -> Color.White
                }
                val edge = when {
                    right -> Ink
                    wrong -> Color(0xFFC55535)
                    else -> Color(0xFFCDBE9F)
                }
                Pressable(Modifier.weight(1f).fillMaxHeight(), fill, edge, enabled = !solved,
                    tag = "addition-choice-$index", onPreview = { reader.preview(numberReading(value)) },
                    onClick = {
                        attempted = index
                        answer(value == round.sum)
                    }) {
                    Box(Modifier.fillMaxSize().padding(horizontal = if (shortcuts) 16.dp else 3.dp),
                        contentAlignment = Alignment.Center) {
                        val ink = if (right) Color.White else Ink
                        if (round.showDots) {
                            CountableNumber(value, ink, Modifier.padding(vertical = 3.dp)
                                .semantics { contentDescription = numberReading(value).text })
                        } else {
                            BasicText(value.toString(), maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 42.sp),
                                style = numeral.copy(color = ink))
                        }
                    }
                    if (shortcuts) {
                        Text("${index + 1}", Modifier.align(Alignment.TopEnd).clearAndSetSemantics {}
                            .padding(6.dp).background(Paper, CircleShape).size(18.dp), textAlign = TextAlign.Center,
                            color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
