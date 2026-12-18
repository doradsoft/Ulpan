package com.doradsoft.ulpan.temple

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*

private val prompts = listOf(courtQuestion, retry) + CourtGate.entries.mapNotNull { it.alias }
private val cards = CourtGate.entries.associateWith { it.reading }

@Composable
internal fun TempleScreen(onHome: () -> Unit, difficulty: Difficulty = Difficulty.BIG) {
    var round by rememberSaveable { mutableStateOf(TempleRound(difficulty = difficulty)) }
    var photo by rememberSaveable { mutableStateOf(false) }
    var guide by rememberSaveable { mutableStateOf(false) }
    var hint by rememberSaveable { mutableStateOf(false) }
    val reader = rememberBoardReader(cards, prompts)
    LaunchedEffect(difficulty) {
        if (round.difficulty != difficulty) {
            reader.stop()
            round = round.withDifficulty(difficulty)
        }
    }
    val step = round.seed to round.index
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.scrollTo(0) }
    AutoReadQuestion(reader, courtQuestion, key = step,
        ready = !photo && !guide && !hint && round.selection == null)

    fun pick(gate: CourtGate) {
        if (round.solved && gate != round.gate) return
        val next = round.pick(gate)
        reader.read(gate, if (next.solved) gate.alias else retry, celebrate = next.complete && !round.complete)
        round = next
    }
    fun jump(gate: CourtGate) {
        reader.stop()
        if (gate == round.gate) {
            if (round.solved) reader.read(gate, gate.alias) else reader.read(null, courtQuestion)
        } else round = round.jump(gate)
    }
    val next = {
        reader.stop()
        round = round.advance()
    }

    if (photo) PhotoDialog { photo = false }
    if (guide) StudyGuide { guide = false }
    if (hint) CourtHintDialog(round) { hint = false }

    BoxWithConstraints(Modifier.fillMaxSize().gameKeys(step,
        onNumber = { round.options.getOrNull(it)?.let(::pick) },
        onEnter = if (round.solved) next else null), contentAlignment = Alignment.Center) {
        val wide = maxWidth >= 700.dp || maxWidth >= 580.dp && maxHeight < 490.dp
        val width = maxWidth.coerceAtMost(if (wide) 1360.dp else 565.dp)
        val padding = if (wide) 24.dp else 12.dp
        val panelGap = 22.dp
        val innerWidth = width - padding * 2
        val controlsWidth = if (wide) ((innerWidth - panelGap) / 2.45f).coerceAtLeast(288.dp) else innerWidth
        val columns = if (round.options.size == 6 && controlsWidth >= 460.dp) 3 else 2
        val rows = round.options.size / columns
        val compact = maxHeight < 700.dp || rows == 3 && maxHeight < 760.dp
        val gap = if (compact) 6.dp else 12.dp
        val answerHeight = if (!compact) 66.dp else if (rows == 3) 52.dp else 56.dp
        val answersHeight = answerHeight * rows + gap * (rows - 1)
        val available = (maxHeight - 94.dp - gap * 3).coerceAtMost(800.dp)
        val fixed = answersHeight + 118.dp + gap * 3
        val photoHeight = if (wide) (available - fixed).coerceIn(84.dp, 320.dp)
            else ((available - fixed) * 0.36f).coerceIn(74.dp, 175.dp)
        val planHeight = if (wide) (photoHeight + fixed).coerceAtLeast(298.dp)
            else (available - fixed - photoHeight - gap).coerceIn(160.dp, 340.dp)
        val plan = @Composable { modifier: Modifier ->
            Column(modifier.height(planHeight), horizontalAlignment = Alignment.CenterHorizontally) {
                CourtPlan(round, ::jump, Modifier.fillMaxWidth().weight(1f))
                if (wide) {
                    Text("העזרה בבית המקדש  ·  תרשים להמחשה", Modifier.padding(top = 8.dp),
                        color = Ink, fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
            }
        }
        val controls = @Composable { modifier: Modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (wide) MountPhoto(Modifier.fillMaxWidth().height(photoHeight)) {
                    reader.stop()
                    photo = true
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    QuestionSign(reader, courtQuestion, Modifier.weight(1f).height(52.dp))
                    HintButton {
                        reader.stop()
                        hint = true
                    }
                }
                Answers(round, reader, columns, Modifier.fillMaxWidth().height(answersHeight), ::pick)
                Box(Modifier.height(62.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        round.solved -> ActionButton(if (round.complete) "משחק נוסף" else "לשער הבא", next)
                        round.selection != null -> RetryMessage(reader.highlightFor(retry))
                        else -> Row(Modifier.fillMaxWidth().background(Color(0xFFECF5EB), RoundedCornerShape(15.dp))
                            .clickable(onClickLabel = "לימוד שערי העזרה") {
                                reader.stop()
                                guide = true
                            }.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            BasicText("חכמים מונים שבעה שערים בעזרה\nבסוגריים ששת הפתחים שמוסיף אבא יוסי בן חנן",
                                Modifier.weight(1f), maxLines = 2,
                                autoSize = TextAutoSize.StepBased(11.sp, 16.sp, 0.5.sp),
                                style = TextStyle(textAlign = TextAlign.Center, color = Teal,
                                    fontFamily = Body, fontWeight = FontWeight.SemiBold))
                            Text("‹", color = Teal, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Column(Modifier.width(width).verticalScroll(scroll).padding(horizontal = padding, vertical = gap),
            verticalArrangement = Arrangement.spacedBy(gap)) {
            GameHeader(Game.TEMPLE, round.index + 1, round.order.size, onHome,
                round.completed.mapTo(mutableSetOf()) { round.order.indexOf(it) }) { jump(round.order[it]) }
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(panelGap),
                    verticalAlignment = Alignment.CenterVertically) {
                    plan(Modifier.weight(1f))
                    controls(Modifier.width(controlsWidth))
                }
            } else {
                MountPhoto(Modifier.fillMaxWidth().height(photoHeight)) { reader.stop(); photo = true }
                plan(Modifier.fillMaxWidth())
                controls(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Answers(
    round: TempleRound, reader: BoardReader<CourtGate>, columns: Int,
    modifier: Modifier, pick: (CourtGate) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        repeat(round.options.size / columns) { row ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(columns) { col ->
                    val slot = row * columns + col
                    val gate = round.options[slot]
                    val chosen = round.selection == gate
                    val edge = if (!chosen) Color(0xFFD4C6AF) else if (round.solved) Teal else Color(0xFFB13B12)
                    val fill = if (!chosen) Color.White else if (round.solved) Color(0xFFCEF0DE) else Color(0xFFFFE6D8)
                    Pressable(Modifier.weight(1f).fillMaxHeight().semantics { selected = chosen },
                        fill, edge, enabled = !round.solved || chosen,
                        tag = "answer-${gate.name}", onClick = { pick(gate) }) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(if (chosen && round.solved) "✓" else (slot + 1).toString(),
                                Modifier.size(24.dp).background(Paper, CircleShape),
                                textAlign = TextAlign.Center, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Column(Modifier.weight(1f).padding(horizontal = 3.dp)) {
                                for (reading in listOfNotNull(gate.reading, gate.alias)) {
                                    BasicText(readAlong(reading.text, reader.highlightFor(reading)),
                                        Modifier.fillMaxWidth(), maxLines = 1,
                                        autoSize = TextAutoSize.StepBased(10.sp,
                                            if (gate.alias == null) 22.sp else 17.sp, 0.5.sp),
                                        style = TextStyle(textAlign = TextAlign.Center, fontFamily = Body,
                                            fontWeight = FontWeight.Bold, color = Ink))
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
private fun CourtHintDialog(round: TempleRound, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(8.dp).widthIn(max = 1260.dp).fillMaxWidth()
            .background(Paper, RoundedCornerShape(24.dp)).padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("שערי העזרה", Modifier.weight(1f), fontFamily = Heading,
                    fontWeight = FontWeight.Bold, color = Ink, fontSize = 24.sp)
                TextButton(onClick = close) {
                    Text("סגירה", fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal, fontSize = 17.sp)
                }
            }
            CourtHintMap(round, Modifier.fillMaxWidth().weight(1f, fill = false).testTag("hint-map"))
        }
    }
}

@Composable
private fun StudyGuide(close: () -> Unit) {
    AlertDialog(onDismissRequest = close, containerColor = Paper,
        title = { Text("שערי העזרה", fontFamily = Heading, fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("חכמים מונים שבעה שערים בעזרה. אבא יוסי בן חנן מונה שלושה עשר. ששת הפתחים הנוספים מסומנים בסוגריים.",
                    fontFamily = Body, fontSize = 17.sp, color = Ink)
                byWall.forEach { (wall, gates) ->
                    Text("${wall.title} · ${wall.direction}", Modifier.padding(top = 12.dp), fontFamily = Body,
                        fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Teal)
                    gates.forEach { gate ->
                        Text(gate.label + (gate.alias?.let { " / ${it.text}" } ?: ""),
                            fontFamily = Body, fontSize = 17.sp, color = Ink)
                    }
                }
                Text("לשני השערים במערב אין שם במשנה. כאן הם מתוארים לפי מקומם.\nמידות א׳, ד׳–ה׳ וב׳, ו׳. שמות השערים בצפון לפי תפארת ישראל.",
                    Modifier.padding(top = 14.dp), fontFamily = Body, color = Ink, fontSize = 16.sp)
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("סגירה", color = Teal) } })
}
