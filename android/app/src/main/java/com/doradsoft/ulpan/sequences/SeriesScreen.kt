package com.doradsoft.ulpan.sequences

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

@Composable
internal fun SeriesScreen(game: Game, home: () -> Unit, level: Difficulty) {
    ChallengeRounds(game, home, level) { difficulty, random ->
        seriesDeal(game, difficulty, random).map(::SeriesRound)
    }
}

internal class SeriesRound(private val puzzle: SeriesPuzzle) : Challenge {
    override val question = if (puzzle.symbols)
        Reading("אי|זה ס|מל ממ|שיך את ה|ד|גם?", "ʔˈej|ze sˈe|mel mam|ʃˈiχ ʔˈet ha|dˈe|ɡem")
        else Reading("מה ה|מס|פר ה|בא?", "mˈa ha|mis|pˈaʁ ha|bˈa")
    override val source = puzzle.tip
    override val hint = TimedHint(4200)
    override val minimumHeight = 456.dp
    private val names = puzzle.terms.distinct().associateWith(puzzle::reading)
    override val readings = names.values.toList()
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    override fun onNumber(index: Int): Boolean? {
        val right = puzzle.matches(index) ?: return null
        hint.dismiss()
        miss = index.takeUnless { right }
        attempt++
        return right
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val count = puzzle.terms.size
            val capacity = ((maxWidth - 26.dp) / 47.dp).toInt().coerceAtLeast(5)
            val rows = (count + capacity - 1) / capacity
            val columns = (count + rows - 1) / rows
            val rowHeight = minOf(122.dp, (maxHeight - 48.dp) / (rows + 1))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                val direction = if (puzzle.symbols) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    repeat(rows) { row ->
                        Row(Modifier.fillMaxWidth().height(rowHeight),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            DirectionArrow(puzzle.symbols)
                            repeat(columns) { column ->
                                val index = row * columns + column
                                if (index >= count) Spacer(Modifier.weight(1f))
                                else Term(index, solved, reader, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
                BasicText(if (hint.visible || solved) puzzle.rule
                    else if (puzzle.hole == puzzle.terms.lastIndex) "בחרו את ההמשך" else "בחרו את המספר החסר",
                    Modifier.fillMaxWidth().height(24.dp), maxLines = 1,
                    autoSize = TextAutoSize.StepBased(10.sp, 19.sp),
                    style = TextStyle(color = Teal, fontFamily = Body,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                Row(Modifier.fillMaxWidth().height(rowHeight), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    puzzle.choices.forEachIndexed { i, value ->
                        val right = solved && value == puzzle.answer
                        val fill = when {
                            right -> Color(0xFFCCF1DF)
                            miss == i -> Color(0xFFFFD7CD)
                            else -> Color.White
                        }
                        Pressable(Modifier.weight(1f).fillMaxHeight(), fill,
                            if (miss == i) Color(0xFFB52F1E) else Teal,
                            enabled = !solved, tag = "series-choice-$i",
                            onPreview = if (puzzle.symbols) ConsumeAnswerHold else ({ reader.preview(puzzle.reading(value)) }),
                            onClick = { onNumber(i)?.let(answer) }) {
                            Piece(puzzle.symbols, value, Modifier.fillMaxSize().padding(7.dp))
                            Text(if (right) "✓" else if (miss == i) "×" else "${i + 1}",
                                Modifier.align(Alignment.TopStart).padding(3.dp)
                                    .background(Paper, CircleShape).size(19.dp),
                                fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink,
                                fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Term(i: Int, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier) {
        val value = puzzle.terms[i]
        val name = names.getValue(value)
        val blank = i == puzzle.hole && !solved
        val lit = hint.visible && puzzle.clueAt(i)
        val selected = reader.active === name && !blank
        val shape = RoundedCornerShape(12.dp)
        val fill = when {
            selected || solved && i == puzzle.hole -> Color(0xFFCCF1DF)
            lit -> Color(0xFFFFD169)
            blank -> Color(0xFFFFEDC1)
            else -> Color.White
        }
        val button = if (blank) Modifier else Modifier.clickable(role = Role.Button) { reader.read(name) }
        Box(modifier.background(fill, shape).border(1.dp, if (blank || lit) Color(0xFFB57019)
            else Color(0xFFB5D3CF), shape).testTag("series-term-$i").then(button),
            contentAlignment = Alignment.Center) {
            if (blank) Text("?", fontFamily = Body, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Teal)
            else Piece(puzzle.symbols, value, Modifier.fillMaxSize().padding(3.dp))
        }
    }
}

@Composable
private fun Piece(symbols: Boolean, value: Int, modifier: Modifier) {
    if (symbols) {
        val symbol = SeriesSymbol.entries[value]
        Image(painterResource(symbol.image), contentDescription = symbol.nameReading.text, modifier = modifier)
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            BasicText(value.toString().replace('-', '−'), maxLines = 1,
                autoSize = TextAutoSize.StepBased(10.sp, 40.sp),
                style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    textDirection = TextDirection.Ltr, textAlign = TextAlign.Center))
        }
    }
}

@Composable
private fun DirectionArrow(left: Boolean) {
    Canvas(Modifier.size(20.dp).semantics { contentDescription = if (left) "מימין לשמאל" else "משמאל לימין" }) {
        val dx = if (left) -1f else 1f
        val end = center + Offset(dx * size.width * .4f, 0f)
        val head = Offset(dx * size.width * .3f, size.height * .3f)
        drawLine(Teal, center - Offset(dx * size.width * .4f, 0f), end, 2.5.dp.toPx(), StrokeCap.Round)
        drawLine(Teal, end - head, end, 2.5.dp.toPx(), StrokeCap.Round)
        drawLine(Teal, end - head.copy(y = -head.y), end, 2.5.dp.toPx(), StrokeCap.Round)
    }
}
