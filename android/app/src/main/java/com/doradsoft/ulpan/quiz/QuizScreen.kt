package com.doradsoft.ulpan.quiz

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R

@Composable
fun QuizScreen(onHome: () -> Unit) {
    var round by rememberSaveable { mutableStateOf(Round()) }
    val scroll = rememberScrollState()
    LaunchedEffect(round.index) {
        scroll.scrollTo(0)
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().gameKeys(
            key = round.index,
            onNumber = { round = round.pick(it) },
            onEnter = if (round.status == Status.CORRECT || round.status == Status.COMPLETE) {
                { round = round.advance() }
            } else null,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val sideBySide = maxWidth >= 750.dp || maxWidth >= 600.dp && maxHeight < 480.dp
        val wide = maxWidth >= 940.dp
        val compact = maxHeight < 700.dp
        val spacing = if (compact) 14.dp else 24.dp
        Column(
            Modifier.widthIn(max = if (sideBySide) 1440.dp else 580.dp)
                .fillMaxWidth().verticalScroll(scroll)
                .padding(horizontal = if (wide) 36.dp else 20.dp, vertical = spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val count = if (round.status == Status.CORRECT) round.index + 1 else round.index
            GameHeader(Game.TRIVIA, count, questions.size, onHome)
            val question = round.current
            if (question == null) {
                Completion { round = round.advance() }
            } else if (sideBySide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (wide) 44.dp else 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Passage(question, Modifier.weight(1.08f), wide, compact)
                    Answers(round, question, Modifier.weight(1f), wide) { round = it }
                }
            } else {
                Passage(question, Modifier.fillMaxWidth(), false, compact)
                Answers(round, question, Modifier.fillMaxWidth(), false) { round = it }
            }
        }
    }
}

@Composable
private fun Passage(question: Question, modifier: Modifier, wide: Boolean, compact: Boolean) {
    val shape = RoundedCornerShape(25.dp)
    Column(
        modifier.clip(shape).background(Color(0xFFFFF2D5))
            .border(1.dp, Color(0xFFE9C78D), shape),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.landscape), contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(if (compact) 2.85f else 2.0f),
            contentScale = ContentScale.Crop,
        )
        val pad = if (compact) 12.dp else 20.dp
        Text(question.quote, Modifier.padding(start = 20.dp, end = 20.dp, top = pad),
            color = Ink, fontFamily = Heading, textAlign = TextAlign.Center,
            fontSize = if (wide) 32.sp else 26.sp, lineHeight = if (wide) 45.sp else 36.sp,
            fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.padding(top = 8.dp, bottom = pad, start = 24.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(30.dp, 1.dp).background(Gold))
            Text(question.source, Modifier.weight(1f, fill = false), textAlign = TextAlign.Center,
                color = Color(0xFF86521B), fontFamily = Body, fontSize = if (wide) 19.sp else 17.sp,
                fontWeight = FontWeight.Bold)
            Box(Modifier.size(30.dp, 1.dp).background(Gold))
        }
    }
}

@Composable
private fun Completion(replay: () -> Unit) {
    Column(
        Modifier.widthIn(max = 500.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Image(painterResource(R.drawable.landscape), contentDescription = null,
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)))
        Text("יישר כוח!", color = Ink, fontFamily = Heading, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp)
        Text("עניתם נכון על כל השאלות.", color = Teal, fontFamily = Body, fontSize = 22.sp)
        ActionButton("משחק נוסף", replay)
    }
}
