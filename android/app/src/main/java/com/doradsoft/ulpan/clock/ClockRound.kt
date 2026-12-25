package com.doradsoft.ulpan.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import kotlinx.coroutines.delay

private val readTime = Reading("מה ה|ש|עה?", "ma ha|ʃa|ʔˈa")
private val setTime = Reading("כוו|נו את ה|ש|עון", "kav|nˈu ʔet ha|ʃa|ʔˈon")
internal val HourColor = Color(0xFF085C58)
internal val MinuteColor = Color(0xFFB74412)

internal class ClockRound(
    val target: ClockTime, val step: Int, val start: ClockTime, val choices: List<ClockTime>,
) : Challenge {
    val setting = choices.isEmpty()
    val requested = target.reading()
    override val readings = choices.map { if (it == target) requested else it.reading() }
    override val question = if (setting) setTime else readTime
    override val autoReadings = if (setting) listOf(requested) else emptyList()
    override val hint = TimedHint(4200)
    override val source = when {
        setting && step == 60 -> "הזיזו את המחוג הקצר לשעה המבוקשת"
        setting -> "גררו את המחוגים או כוונו בעזרת הכפתורים"
        step == 60 -> "בשעה עגולה המחוג הארוך מצביע על 12"
        step == 5 -> "בין כל שתי שנתות עבות יש חמש דקות"
        else -> "בין כל שני מספרים סמוכים יש חמש דקות"
    }
    override val minimumHeight = 506.dp
    private var wrong by mutableIntStateOf(-1)

    override fun onNumber(index: Int): Boolean? {
        val picked = choices.getOrNull(index) ?: return null
        hint.dismiss()
        wrong = if (picked == target) -1 else index
        return picked == target
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var draft by rememberSaveable { mutableIntStateOf(start.minutes) }
        val time = ClockTime(draft)
        val turn: (ClockTime) -> Unit = {
            hint.dismiss()
            draft = it.minutes
        }
        OnRest(draft, setting && !solved && time == target) { answer(true) }
        LaunchedEffect(wrong) {
            if (wrong >= 0) {
                delay(1000)
                wrong = -1
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val wide = maxWidth >= 520.dp || (maxWidth >= 460.dp && maxHeight < 400.dp)
            val controlsHeight = if (wide) minOf(320.dp, maxHeight) else (maxHeight * .45f).coerceIn(196.dp, 248.dp)
            val side = if (wide) minOf(maxWidth - 292.dp, maxWidth * .52f, maxHeight)
                else minOf(420.dp, maxWidth, maxHeight - controlsHeight - 12.dp)
            val face: @Composable () -> Unit = {
                ClockFace(time, step, setting && !solved, hint.visible,
                    if (hint.visible && setting) target else null, Modifier.size(side), turn)
            }
            val controls: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier.height(controlsHeight), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                    if (setting) SetPanel(time, solved, reader, turn, answer)
                    else ReadPanel(solved, reader, answer)
                }
            }
            if (wide) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    face()
                    controls(Modifier.weight(1f))
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    face()
                    controls(Modifier.widthIn(max = 420.dp).fillMaxWidth())
                }
            }
        }
    }

    @Composable
    private fun ColumnScope.SetPanel(
        time: ClockTime, solved: Boolean, reader: BoardReader<Reading>,
        turn: (ClockTime) -> Unit, answer: (Boolean) -> Unit,
    ) {
        val tag = if (solved) "נכון" else "השעה המבוקשת"
        Column(Modifier.fillMaxWidth().weight(1f).testTag("clock-request")
            .background(if (solved) Color(0xFFD9F4E2) else Color(0xFFFFEAC0), RoundedCornerShape(22.dp))
            .semantics { stateDescription = tag }
            .clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה חוזרת") {
                reader.readPrompt(requested, emptyList())
            }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Digits(target, Modifier.weight(1f).fillMaxWidth(), max = 54)
            Row(Modifier.fillMaxWidth().weight(.75f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                if (reader.soundOn) SpeakerIcon()
                ClockReadAlong(readAlong(requested.text, reader.highlightFor(requested)),
                    Modifier.weight(1f, false), Ink, 25)
            }
        }
        if (!solved) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stepper("hour", "שעות", HourColor, Modifier.weight(1f)) { turn(time.shift(it * 60)) }
                if (step < 60) {
                    Stepper("minute", "דקות", MinuteColor, Modifier.weight(1f)) { turn(time.shift(it * step)) }
                }
            }
            Pressable(Modifier.fillMaxWidth().height(50.dp), Teal, Ink, tag = "clock-check",
                onClick = { hint.dismiss(); answer(time == target) }) {
                ClockText(AnnotatedString("בדיקה"), Modifier.fillMaxWidth(), Color.White, 23)
            }
        }
    }

    @Composable
    private fun ColumnScope.ReadPanel(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val spoken = reader.active
        if (spoken != null) {
            ClockReadAlong(readAlong(spoken.text, reader.highlightFor(spoken)),
                Modifier.fillMaxWidth().height(40.dp), Teal, 23)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Legend("הקצר · שעות", HourColor, Modifier.weight(1f))
                Legend("הארוך · דקות", MinuteColor, Modifier.weight(1f))
            }
        }
        val rows = if (choices.size == 3) choices.indices.map { listOf(it) }
            else choices.indices.chunked(2)
        for (indices in rows) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in indices) Choice(i, solved, reader, answer)
            }
        }
    }

    @Composable
    private fun RowScope.Choice(i: Int, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val choice = choices[i]
        val correct = solved && choice == target
        val lit = hint.visible && choice == target
        val state = when {
            correct -> "נכון"
            lit -> "רמז"
            wrong == i -> "נסו שוב"
            else -> ""
        }
        val fill = when {
            correct -> Color(0xFFCCF2DF)
            lit -> Color(0xFFFFE4A1)
            wrong == i -> Color(0xFFFFE1D3)
            else -> Color.White
        }
        Pressable(Modifier.weight(1f).fillMaxHeight(), fill,
            if (correct) Teal else if (wrong == i) MinuteColor else Color(0xFFE1C793),
            enabled = !solved || reader.soundOn, tag = "clock-choice-$i",
            onPreview = { reader.read(readings[i]) },
            onClick = {
                if (solved) reader.read(readings[i]) else onNumber(i)?.let(answer)
            }) {
            Row(Modifier.fillMaxSize().semantics {
                if (state.isNotEmpty()) stateDescription = state
            }.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val key = if (correct) "✓" else if (wrong == i) "×" else "${i + 1}"
                ClockText(AnnotatedString(key), Modifier.size(22.dp)
                    .background(Paper, CircleShape), if (wrong == i) MinuteColor else Teal, 17)
                Digits(choice, Modifier.weight(1f), max = 36)
                if (reader.soundOn) {
                    Box(Modifier.size(44.dp).testTag("clock-listen-$i")
                        .clickable(role = Role.Button) { reader.read(readings[i]) }
                        .semantics { contentDescription = "הקראת השעה ${choice.digital}" },
                        contentAlignment = Alignment.Center) { SpeakerIcon() }
                }
            }
        }
    }
}

@Composable
private fun Stepper(tag: String, label: String, color: Color, modifier: Modifier, adjust: (Int) -> Unit) {
    Row(modifier.height(52.dp).background(Color.White, RoundedCornerShape(24.dp)),
        verticalAlignment = Alignment.CenterVertically) {
        @Composable fun Step(change: Int) {
            val plus = change > 0
            val name = if (plus) "plus" else "minus"
            val action = if (plus) "הוספת" else "הפחתת"
            Box(Modifier.size(48.dp).testTag("clock-$tag-$name")
                .clickable(role = Role.Button) { adjust(change) }
                .semantics { contentDescription = "$action $label" }, contentAlignment = Alignment.Center) {
                ClockText(AnnotatedString(if (plus) "+" else "−"), Modifier.size(40.dp)
                    .background(color, CircleShape), Color.White, 28)
            }
        }
        Step(1)
        ClockText(AnnotatedString(label), Modifier.weight(1f), color, 20)
        Step(-1)
    }
}

@Composable
private fun Legend(label: String, color: Color, modifier: Modifier) {
    ClockText(AnnotatedString(label), modifier.height(40.dp)
        .background(color.copy(alpha = .1f), RoundedCornerShape(20.dp)), color, 20)
}

@Composable
internal fun Digits(time: ClockTime, modifier: Modifier, max: Int) {
    ClockText(buildAnnotatedString {
        withStyle(SpanStyle(color = HourColor)) { append(time.hour.toString()) }
        append(":")
        withStyle(SpanStyle(color = MinuteColor)) { append(time.digital.takeLast(2)) }
    }, modifier, Ink, max, digits = true)
}

@Composable
internal fun ClockReadAlong(text: AnnotatedString, modifier: Modifier, color: Color, max: Int) {
    ReadAlongText(text, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, max.sp),
        style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = color,
            textAlign = TextAlign.Center, textDirection = TextDirection.Rtl))
}

@Composable
internal fun ClockText(text: AnnotatedString, modifier: Modifier, color: Color, max: Int, digits: Boolean = false) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, max.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = color,
                textAlign = TextAlign.Center, textDirection = if (digits) TextDirection.Ltr else TextDirection.Rtl))
    }
}
