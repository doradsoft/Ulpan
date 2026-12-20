package com.doradsoft.ulpan.problems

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
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong
import kotlinx.coroutines.delay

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
    override val minimumHeight = if (problem.table == null) 566.dp else 612.dp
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
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Story(problem, reader)
            if (problem.table != null && !solved) ScratchButton(problem, problem.table, reader)
            Box(Modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.Center) {
                if (hint.visible || solved) {
                    BasicText(problem.hint, Modifier.fillMaxWidth(), maxLines = 2,
                        autoSize = TextAutoSize.StepBased(12.sp, 18.sp),
                        style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center))
                }
            }
            repeat(2) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(2) { col ->
                        val i = row * 2 + col
                        val right = solved && problem.matches(i) == true
                        val background = when {
                            right -> Color(0xFFCCF1DF)
                            miss == i -> Color(0xFFFFD7CD)
                            else -> Color.White
                        }
                        Pressable(Modifier.weight(1f), background, if (miss == i) Color(0xFFB52F1E) else Teal,
                            enabled = !solved, tag = "problem-choice-$i",
                            onClick = { onNumber(i)?.let(answer) }) {
                            Box(Modifier.fillMaxWidth().height(57.dp), contentAlignment = Alignment.Center) {
                                BasicText(problem.choices[i], Modifier.padding(start = 26.dp, end = 5.dp),
                                    maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, 24.sp),
                                    style = TextStyle(color = Ink, fontFamily = Body,
                                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                                Text(if (right) "✓" else if (miss == i) "×" else (i + 1).toString(),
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

@Composable
private fun Story(problem: Problem, reader: BoardReader<Reading>) {
    val card = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().background(Color.White, card).border(1.dp, Color(0xFFB5D3CF), card)
        .padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        problem.lines.forEachIndexed { index, line ->
            val question = index == problem.lines.lastIndex
            val modifier = Modifier.fillMaxWidth().testTag("problem-line-$index")
                .clickable(enabled = reader.soundOn, role = Role.Button) { reader.read(line) }
            Text(readAlong(line.text, reader.highlightFor(line)), modifier,
                textAlign = TextAlign.Center, fontFamily = Body,
                fontWeight = if (question) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 19.sp, lineHeight = 27.sp, color = if (question) Teal else Ink)
        }
    }
}

@Composable
private fun ScratchButton(problem: Problem, table: ScratchTable, reader: BoardReader<Reading>) {
    var open by rememberSaveable { mutableStateOf(false) }
    var cells by rememberSaveable { mutableStateOf(ArrayList(List(6) { "" })) }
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
                Story(problem, reader)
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
                            BasicTextField(value = cells[index], onValueChange = { value ->
                                if (value.length <= 5 && value.all(Char::isDigit))
                                    cells = ArrayList(cells).apply { set(index, value) }
                            }, modifier = Modifier.weight(1f).background(Color.White, shape)
                                .border(1.dp, Teal, shape).testTag("problem-cell-$index")
                                .semantics { contentDescription = "$name · $header" }.padding(vertical = 12.dp),
                                singleLine = true, textStyle = TextStyle(fontSize = 18.sp, color = Ink,
                                    textAlign = TextAlign.Center, fontFamily = Body),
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
