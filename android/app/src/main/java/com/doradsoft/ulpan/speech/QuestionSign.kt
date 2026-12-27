package com.doradsoft.ulpan.speech

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Teal
import kotlinx.coroutines.flow.first

internal val retry = Reading("נ|סו שוב", "na|sˈu ʃˈuv", cue = "uh_oh.pcm")

@Composable
internal fun RetryMessage(highlight: IntRange?) {
    ReadAlongText(readAlong(retry.text, highlight),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        maxLines = 1, style = TextStyle(color = Color(0xFF9B341A), fontFamily = Body,
            fontSize = 23.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center))
}

/** Keep this at the screen level so hiding a prompt or rotating cannot restart it. */
@Composable
internal fun AutoReadQuestion(reader: BoardReader<*>, question: Reading, key: Any, ready: Boolean = true,
                             followUps: List<Reading> = emptyList()) {
    var announced by rememberSaveable(key) { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(reader, question, key, ready, lifecycle) {
        if (!reader.soundOn || !ready || announced) return@LaunchedEffect
        lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        announced = true
        reader.readPrompt(question, followUps, onlyIfIdle = true)
    }
}

internal fun readAlong(text: String, highlight: IntRange?) = buildAnnotatedString {
    append(text)
    if (highlight != null && !highlight.isEmpty()) {
        addStyle(
            SpanStyle(fontSize = 1.3.em, fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF7C3306), background = Color(0xFFFFE49B)),
            highlight.first, highlight.last + 1,
        )
    }
}

/** Lets a screen reader read each word of a line that [ReadAlongText] offers word by word. */
internal fun Modifier.wordActions(lines: List<String>, onWord: (line: Int, word: Int) -> Unit) = semantics {
    customActions = lines.flatMapIndexed { line, text ->
        text.split(' ').mapIndexed { word, label ->
            CustomAccessibilityAction(label) {
                onWord(line, word)
                true
            }
        }
    }
}

/** Measure the fully enlarged text once at this width, even before playback.
 * Only the current highlighted version is placed and exposed to accessibility.
 * The outer dimensions never depend on the spoken word or on pauses.
 * With [onWord], a tap on a word reports its number and doesn't reach the controls around the line. */
@Composable
internal fun ReadAlongText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle,
    maxLines: Int = Int.MAX_VALUE,
    autoSize: TextAutoSize? = null,
    onWord: ((Int) -> Unit)? = null,
) {
    var lines by remember { mutableStateOf<TextLayoutResult?>(null) }
    val read by rememberUpdatedState(onWord)
    val taps = if (onWord == null) Modifier else Modifier.pointerInput(text.text) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val spot = lines?.getOffsetForPosition(down.position) ?: return@awaitEachGesture
            down.consume()
            val up = waitForUpOrCancellation() ?: return@awaitEachGesture
            up.consume()
            read?.invoke(text.text.take(spot).count { it == ' ' })
        }
    }
    val reserve = remember(text.text) { readAlong(text.text, text.text.indices) }
    Layout(modifier = modifier, content = {
        BasicText(reserve, Modifier.clearAndSetSemantics {}, style = style, maxLines = maxLines, autoSize = autoSize)
        BasicText(text, taps, style = style, maxLines = maxLines, autoSize = autoSize, onTextLayout = { lines = it })
    }) { children, constraints ->
        val room = children[0].measure(constraints)
        val visible = children[1].measure(Constraints(maxWidth = room.width, maxHeight = room.height))
        layout(room.width, room.height) {
            visible.placeRelative((room.width - visible.width) / 2, (room.height - visible.height) / 2)
        }
    }
}

@Composable
internal fun QuestionSign(reader: BoardReader<*>, question: Reading, modifier: Modifier = Modifier,
                          followUps: List<Reading> = emptyList(), beforeReplay: () -> Unit = {}) {
    Row(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(22.dp))
            .testTag("question-replay")
            .clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה חוזרת") {
                beforeReplay()
                reader.readPrompt(question, followUps)
            }
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (reader.soundOn) SpeakerIcon()
        ReadAlongText(
            readAlong(question.text, reader.highlightFor(question)),
            Modifier.weight(1f, fill = false), maxLines = 1,
            autoSize = TextAutoSize.StepBased(12.sp, 24.sp, 0.5.sp),
            style = TextStyle(color = Teal, fontFamily = Body,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        )
    }
}

@Composable
internal fun SpeakerIcon() {
    Canvas(Modifier.size(32.dp).background(Teal, CircleShape).padding(6.dp)) {
        val unit = size.width / 20f
        drawPath(Path().apply {
            moveTo(unit, 7 * unit)
            lineTo(5 * unit, 7 * unit)
            lineTo(10 * unit, 3 * unit)
            lineTo(10 * unit, 17 * unit)
            lineTo(5 * unit, 13 * unit)
            lineTo(unit, 13 * unit)
            close()
        }, Color.White)
        for (r in listOf(5f, 8.5f)) {
            drawArc(Color.White, -45f, 90f, useCenter = false,
                topLeft = center * (1f - r / 10f), size = size * (r / 10f),
                style = Stroke(1.6f * unit, cap = StrokeCap.Round))
        }
    }
}
