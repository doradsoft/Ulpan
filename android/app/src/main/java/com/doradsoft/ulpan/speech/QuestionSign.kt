package com.doradsoft.ulpan.speech

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Teal
import kotlinx.coroutines.flow.first

/** Keep this at the screen level so hiding a prompt or rotating cannot restart it. */
@Composable
internal fun AutoReadQuestion(reader: BoardReader<*>, question: Reading, key: Any, ready: Boolean = true) {
    var announced by rememberSaveable(key) { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(reader, question, key, ready, lifecycle) {
        if (!ready || announced) return@LaunchedEffect
        lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        announced = true
        reader.readIfIdle(question)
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

@Composable
internal fun QuestionSign(reader: BoardReader<*>, question: Reading, modifier: Modifier = Modifier) {
    Row(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(22.dp))
            .testTag("question-replay")
            .clickable(role = Role.Button, onClickLabel = "הקראה חוזרת") { reader.read(null, question) }
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        BasicText(
            readAlong(question.text, reader.highlightFor(question)),
            Modifier.weight(1f, fill = false), maxLines = 1,
            autoSize = TextAutoSize.StepBased(12.sp, 24.sp, 0.5.sp),
            style = TextStyle(color = Teal, fontFamily = Body,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        )
    }
}
