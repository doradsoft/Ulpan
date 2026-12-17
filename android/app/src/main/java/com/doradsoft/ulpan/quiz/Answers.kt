package com.doradsoft.ulpan.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*

@Composable
fun Answers(
    round: Round,
    question: Question,
    modifier: Modifier,
    wide: Boolean,
    update: (Round) -> Unit,
) {
    val solved = round.status == Status.CORRECT
    val gap = if (wide) 18.dp else 14.dp
    val feedback = remember { BringIntoViewRequester() }
    LaunchedEffect(round.status) {
        if (round.selection != null) feedback.bringIntoView()
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            question.prompt, textAlign = TextAlign.Center, color = Ink,
            fontWeight = FontWeight.ExtraBold, fontFamily = Body,
            fontSize = if (wide) 32.sp else 25.sp, lineHeight = if (wide) 40.sp else 32.sp,
        )
        Spacer(Modifier.height(if (wide) 30.dp else 20.dp))
        val choices = round.options
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (pair in choices.indices.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (i in pair) {
                        Answer(
                            i, choices[i], round.selection == i, solved, wide,
                            modifier = Modifier.weight(1f),
                        ) { update(round.pick(i)) }
                    }
                }
            }
        }
        // Reserve room so that a retry doesn't move the choices under the pointer.
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (wide) 150.dp else 112.dp)
                .bringIntoViewRequester(feedback)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (round.status) {
                Status.TRY_AGAIN -> Text(
                    "כמעט! נסו שוב", Modifier.padding(top = gap), fontFamily = Body,
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF98391F),
                )
                Status.CORRECT -> {
                    Text("נכון! " + question.explanation, Modifier.padding(vertical = gap),
                        color = Ink, fontFamily = Body, fontWeight = FontWeight.SemiBold,
                        fontSize = if (wide) 21.sp else 18.sp, lineHeight = if (wide) 28.sp else 24.sp,
                        textAlign = TextAlign.Center)
                    ActionButton(if (round.index == questions.lastIndex) "לסיום" else "לשאלה הבאה") {
                        update(round.advance())
                    }
                }
                Status.PLAYING -> if (wide) {
                    Text("לבחירה אפשר גם להקיש על המקשים 1–4", Modifier.padding(top = gap),
                        fontFamily = Body, fontSize = 18.sp, color = Teal)
                }
                Status.COMPLETE -> Unit
            }
        }
    }
}

@Composable
private fun Answer(
    index: Int,
    text: String,
    selected: Boolean,
    solved: Boolean,
    wide: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val accent = when {
        selected && solved -> Teal
        selected -> Color(0xFFA33821)
        else -> Color(0xFFDDD4C2)
    }
    val fill = when {
        selected && solved -> Color(0xFFDAF6E6)
        selected -> Color(0xFFFFE5DA)
        else -> Color.White
    }
    Pressable(modifier, fill, accent, enabled = !solved, onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (wide) 86.dp else 68.dp)
                .padding(horizontal = if (wide) 16.dp else 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(if (wide) 36.dp else 29.dp)
                    .background(if (selected) accent else Color(0xFFE3F2EC), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        !selected -> (index + 1).toString()
                        solved -> "✓"
                        else -> "×"
                    },
                    color = if (selected) Color.White else Teal, fontSize = if (wide) 20.sp else 17.sp,
                    fontFamily = Body, fontWeight = FontWeight.Bold,
                )
            }
            Text(text, Modifier.weight(1f).padding(horizontal = 4.dp), fontFamily = Body,
                fontWeight = FontWeight.Bold, fontSize = if (wide) 25.sp else 21.sp,
                textAlign = TextAlign.Center, color = Ink)
        }
    }
}
