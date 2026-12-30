package com.doradsoft.ulpan.problems

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun ProblemsScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val book = remember(assets) {
        ProblemBook(assets.open("problem_lines.tsv").bufferedReader().use { it.readText() })
    }
    ChallengeRounds(game, home, level) { difficulty, random ->
        book.deal(game, difficulty, random).map(::ProblemRound)
    }
}

internal class ProblemRound(private val problem: Problem) : Challenge {
    override val question = Reading("פת|רו את ה|ב|ע|יה", "pit|ʁˈu ʔˈet ha|be|ʔa|jˈa")
    override val autoReadings = problem.lines
    override val readings = problem.lines
    override val source = problem.source
    override val hint = TimedHint(4200)
    override val boardWidth = 680.dp
    override val minimumHeight = when {
        problem.startingCount != null -> 502.dp
        problem.table == null -> 566.dp
        else -> 612.dp
    }
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    override fun onNumber(index: Int): Boolean? {
        val right = problem.matches(index) ?: return null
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
        // In the counting game, use the noun in "כמה ... יש עכשיו?", never the box around it.
        val subject = if (problem.startingCount != null) problem.lines.last().text
            else problem.lines.joinToString(" ") { it.text }
        val pictures = rememberWordPictures(subject).prompt
        val counter = pictures.firstOrNull()
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Story(problem, reader, pictures)
            if (problem.table != null && !solved) ScratchButton(problem, problem.table, reader, pictures)
            val start = problem.startingCount
            Column(Modifier.fillMaxWidth().height(if (start == null) 46.dp else 88.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                if (hint.visible || solved) {
                    if (start != null) Counters(problem.answer.toInt(), start, counter, Modifier.size(166.dp, 54.dp))
                    BasicText(problem.hint, Modifier.fillMaxWidth().weight(1f, fill = false), maxLines = 2,
                        autoSize = TextAutoSize.StepBased(12.sp, 18.sp),
                        style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center))
                }
            }
            val columns = if (start == null) 2 else 3
            for (indices in problem.choices.indices.chunked(columns)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in indices) {
                        val right = solved && problem.matches(i) == true
                        val background = when {
                            right -> Color(0xFFCCF1DF)
                            miss == i -> Color(0xFFFFD7CD)
                            else -> Color.White
                        }
                        Pressable(Modifier.weight(1f), background, if (miss == i) Color(0xFFB52F1E) else Teal,
                            enabled = !solved, tag = "problem-choice-$i",
                            onPreview = { reader.preview(problem.choices[i]) },
                            onClick = { onNumber(i)?.let(answer) }) {
                            Box(Modifier.fillMaxWidth().height(if (start == null) 57.dp else 92.dp),
                                contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val number = problem.choices[i]
                                    BasicText(number, if (start == null) Modifier.padding(start = 26.dp, end = 5.dp)
                                        else Modifier.height(40.dp).wrapContentHeight(),
                                        maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, if (start == null) 24.sp else 30.sp),
                                        style = TextStyle(color = Ink, fontFamily = Body,
                                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                                    if (start != null) Counters(number.toInt(), number.toInt(), counter,
                                        Modifier.padding(horizontal = 3.dp).size(120.dp, 46.dp))
                                }
                                if (start == null || right || miss == i) Text(
                                    if (right) "✓" else if (miss == i) "×" else (i + 1).toString(),
                                    Modifier.align(Alignment.TopStart).padding(4.dp)
                                        .background(Paper, CircleShape).size(20.dp),
                                    color = Teal, fontFamily = Body, fontSize = 14.sp,
                                    lineHeight = 18.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Groups of five. Keep the colored dots, plus signs and crosses legible behind and over the items. */
@Composable
private fun Counters(result: Int, start: Int, picture: ImageBitmap?, modifier: Modifier) {
    Canvas(if (picture != null) modifier.testTag("pictured-counters") else modifier) {
        val count = maxOf(start, result)
        val step = minOf(size.width / 5, size.height / 2)
        repeat(count) { i ->
            val columns = minOf(5, count)
            val point = center + Offset(((columns - 1) / 2f - i % 5) * step,
                if (count <= 5) 0f else (i / 5 - .5f) * step)
            val added = i >= start
            val removed = i >= result
            val background = when {
                added -> Color(0xFFFFC044)
                removed -> Color(0xFFFFD7CD)
                else -> Teal
            }
            if (picture == null) drawCircle(background, step * .4f, point)
            else {
                val changed = start != result
                if (changed) drawCircle(background, step * .48f, point)
                val scale = step * (if (changed) .71f else .9f) / maxOf(picture.width, picture.height)
                val width = (picture.width * scale).roundToInt()
                val height = (picture.height * scale).roundToInt()
                drawImage(picture, dstSize = IntSize(width, height),
                    dstOffset = IntOffset((point.x - width / 2f).roundToInt(), (point.y - height / 2f).roundToInt()),
                    alpha = if (removed) .42f else 1f)
            }
            if (added || removed) {
                val d = step * if (added) .25f else .29f
                val ink = Color(if (added) 0xFF76420A else 0xFFAA3020)
                val arm = Offset(d, if (added) 0f else d)
                val cross = Offset(-arm.y, arm.x)
                if (picture != null) {
                    drawLine(Color.White, point - arm, point + arm, step * .23f)
                    drawLine(Color.White, point - cross, point + cross, step * .23f)
                }
                drawLine(ink, point - arm, point + arm, step * .13f)
                drawLine(ink, point - cross, point + cross, step * .13f)
            }
        }
    }
}

@Composable
private fun Story(problem: Problem, reader: BoardReader<Reading>, pictures: List<ImageBitmap>) {
    val card = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().background(Color.White, card).border(1.dp, Color(0xFFB5D3CF), card)
        .padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        WordImages(pictures, if (problem.table != null) 52.dp else 64.dp)
        problem.lines.forEachIndexed { index, line ->
            val question = index == problem.lines.lastIndex
            val modifier = Modifier.fillMaxWidth().testTag("problem-line-$index")
                .clickable(enabled = reader.soundOn, role = Role.Button) { reader.read(line) }
            ReadAlongText(readAlong(line.text, reader.highlightFor(line)), modifier,
                style = TextStyle(textAlign = TextAlign.Center, fontFamily = Body,
                    fontWeight = if (question) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 19.sp, lineHeight = 30.sp, color = if (question) Teal else Ink))
        }
    }
}

@Composable
private fun ScratchButton(problem: Problem, table: ScratchTable, reader: BoardReader<Reading>, pictures: List<ImageBitmap>) {
    var open by rememberSaveable { mutableStateOf(false) }
    val cells = List(table.rows.size * table.headers.size) {
        rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    }
    Pressable(Modifier.widthIn(max = 240.dp).fillMaxWidth(), Color(0xFFFFEDC1), Color(0xFFC08B3D),
        tag = "problem-table", onClick = { open = true }) {
        Text("טבלת עזר", Modifier.fillMaxWidth().padding(10.dp), color = Ink,
            fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
    }
    if (open) {
        // A separate window keeps the board's number shortcuts away from the editor.
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().imePadding().padding(8.dp)
                .background(Paper, RoundedCornerShape(20.dp)).verticalScroll(rememberScrollState())
                .padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Story(problem, reader, pictures)
                Text("טבלת עזר · לחישוב בלבד", color = Teal, fontWeight = FontWeight.Bold,
                    fontFamily = Body, fontSize = 18.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Spacer(Modifier.weight(1f))
                    table.headers.forEach {
                        Text(it, Modifier.weight(1f), fontFamily = Body, fontSize = 16.sp, color = Ink,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 19.sp)
                    }
                }
                val focus = LocalFocusManager.current
                table.rows.forEachIndexed { row, name ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(name, Modifier.weight(1f), color = Ink, fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, fontFamily = Body, textAlign = TextAlign.Center)
                        table.headers.forEachIndexed { col, header ->
                            val index = row * table.headers.size + col
                            val shape = RoundedCornerShape(10.dp)
                            BasicTextField(value = cells[index].value, onValueChange = { value ->
                                if (value.text.length <= 5 && value.text.all(Char::isDigit)) cells[index].value = value
                            }, modifier = Modifier.weight(1f).background(Color.White, shape)
                                .border(1.dp, Teal, shape).testTag("problem-cell-$index")
                                .semantics { contentDescription = "$name · $header" }.padding(vertical = 12.dp),
                                singleLine = true, textStyle = TextStyle(fontSize = 18.sp, color = Ink,
                                    textAlign = TextAlign.Center, fontFamily = Body, textDirection = TextDirection.Ltr),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
                                    imeAction = if (index == cells.lastIndex) ImeAction.Done else ImeAction.Next),
                                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
                        }
                    }
                }
                ActionButton("חזרה לפתרון") { open = false }
            }
        }
    }
}
