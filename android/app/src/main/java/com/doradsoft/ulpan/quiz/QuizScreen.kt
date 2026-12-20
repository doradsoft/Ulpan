package com.doradsoft.ulpan.quiz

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

@Composable
internal fun QuizScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val rows = remember(game) {
        assets.open("quiz_" + game.name.lowercase() + ".tsv").bufferedReader()
            .useLines { lines -> lines.map { it.split('\t') }.toList() }
    }
    ChallengeRounds(game, home, level) { difficulty, random -> quizDeal(rows, difficulty, random).map(::QuizRound) }
}

internal class QuizRound(private val quiz: Quiz) : Challenge {
    override val question = quiz.question
    override val hint = TimedHint(5800)
    override val source = when (quiz.key) {
        "fill" -> "השלימו את המילים לפי סדר הקריאה"
        "count" -> "שתי הקבוצות יחד שוות לכמות למעלה"
        "read" -> "חזרו אל הקטע וחפשו רמזים"
        "pair", "word" -> "קראו את הזוג מימין לשמאל"
        "next" -> "חפשו המשך שמתאים לכל הפרטים"
        else -> "הסיכה מסמנת את מיקום עיר הבירה"
    }
    override val minimumHeight = 510.dp
    override val autoReadings = listOfNotNull(quiz.body)
    override val readings = autoReadings
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)
    override fun onNumber(index: Int): Boolean? {
        val right = quiz.matches(index) ?: return null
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
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val panel = RoundedCornerShape(21.dp)
            Column(Modifier.fillMaxWidth().weight(1.18f).background(Color.White, panel)
                .border(1.dp, Color(0xFFB5D3CF), panel).padding(9.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (quiz.counters.isNotEmpty()) Parts(quiz.counters, solved, hint.visible)
                else {
                    val voice = requireNotNull(quiz.body)
                    val map = quiz.point.isNotEmpty()
                    val body = if (solved) quiz.revealed() else quiz.text
                    val current = if (solved) null else reader.highlightFor(voice)
                    val active = buildAnnotatedString {
                        append(body)
                        current?.let { addStyle(SpanStyle(Teal, 1.08.em, FontWeight.Black,
                            background = Color(0xFFFFE5A6)), it.first, it.last + 1) }
                    }
                    BasicText(active, Modifier.fillMaxWidth().weight(if (map) .4f else 1f)
                        .clickable(enabled = !solved) { reader.read(voice) }.wrapContentHeight(),
                        style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center), maxLines = 8,
                        autoSize = TextAutoSize.StepBased(11.sp, if (body.length < 30) 36.sp else 25.sp))
                    if (map) WorldMap(quiz.point, solved || hint.visible || quiz.choices.size == 3, Modifier.weight(1f))
                }
            }
            if (hint.visible || solved) {
                BasicText(quiz.clue, Modifier.fillMaxWidth().height(38.dp).wrapContentHeight(), maxLines = 2,
                    style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center), autoSize = TextAutoSize.StepBased(11.sp, 18.sp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quiz.choices.indices.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (index in row) {
                            val value = quiz.choices[index]
                            val right = solved && value == quiz.answer
                            val wrong = miss == index
                            val fill = if (right) Color(0xFFCCF1DF) else if (wrong) Color(0xFFFFD7CD) else Color.White
                            Pressable(Modifier.weight(1f).fillMaxHeight(), fill, if (wrong) Color(0xFFB52F1E) else Teal,
                                enabled = !solved, tag = "quiz-choice-$index",
                                onClick = { onNumber(index)?.let(answer) }) {
                                val content = Modifier.fillMaxSize().padding(start = 22.dp, end = 7.dp, top = 5.dp, bottom = 5.dp)
                                if (quiz.counters.isNotEmpty()) Dots(value.toInt(), Teal, content)
                                else BasicText(value, content.wrapContentHeight(), maxLines = 4,
                                    style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center), autoSize = TextAutoSize.StepBased(10.sp, 24.sp))
                                Text(if (right) "✓" else if (wrong) "×" else (index + 1).toString(),
                                    Modifier.align(Alignment.TopStart).padding(3.dp).background(Paper, CircleShape).size(19.dp),
                                    fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink,
                                    fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldMap(point: List<Float>, pin: Boolean, modifier: Modifier) {
    Box(modifier.fillMaxWidth().wrapContentSize().aspectRatio(2.5f)) {
        Image(painterResource(R.drawable.world_land), "מפת העולם", Modifier.fillMaxSize())
        if (pin) Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width * (point[0] + 180) / 360, size.height * (86 - point[1]) / 144)
            drawCircle(Color.White, 8.dp.toPx(), center)
            drawCircle(Color(0xFFC63420), 6.dp.toPx(), center)
            drawCircle(Color.White, 2.dp.toPx(), center)
        }
    }
}

@Composable
private fun Parts(values: List<Int>, solved: Boolean, hint: Boolean) {
    val (total, known, missing) = values
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Dots(total, Teal, Modifier.fillMaxWidth().weight(1f), if (hint) known else total)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            repeat(2) { index ->
                val tile = Modifier.weight(1f).fillMaxHeight().background(
                    if (index == missing) Color(0xFFFFEDC1) else Paper, RoundedCornerShape(12.dp))
                if (index == missing && !solved) Box(tile, contentAlignment = Alignment.Center) {
                    Text("?", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                } else Dots(if (index == missing) total - known else known,
                    if (index == missing) Orange else Teal, tile.padding(6.dp))
                if (index == 0) Text(" + ", fontSize = 24.sp, color = Teal)
            }
        }
    }
}

private val Orange = Color(0xFFDA6926)

@Composable
private fun Dots(count: Int, color: Color, modifier: Modifier, boundary: Int = count) {
    Canvas(modifier.semantics { contentDescription = count.toString() }) {
        val columns = minOf(4, count)
        val rows = (count + columns - 1) / columns
        val step = minOf(size.width / columns, size.height / rows, 46.dp.toPx())
        repeat(count) { i ->
            val x = center.x + (i % columns - (columns - 1) / 2f) * step
            val y = center.y + (i / columns - (rows - 1) / 2f) * step
            drawCircle(if (i < boundary) color else Orange, step * .39f, Offset(x, y))
            drawCircle(Color.White.copy(alpha = .45f), step * .10f, Offset(x - step * .12f, y - step * .13f))
        }
    }
}
