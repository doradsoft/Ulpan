package com.doradsoft.ulpan

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.doradsoft.ulpan.speech.answerClick

val Ink = Color(0xFF133F39)
val Teal = Color(0xFF126558)
val Paper = Color(0xFFFFFAF1)

/** Al HaPerek, the lettering of Bible On Site. tools/heperek_font.py brings new releases. */
val Body = FontFamily(
    Font(R.font.alheperek_regular, FontWeight.Normal),
    Font(R.font.alheperek_semibold, FontWeight.SemiBold),
    Font(R.font.alheperek_bold, FontWeight.Bold),
)
val Heading = Body

/** One word shrinks to stay whole; a name of several words may take a second line. */
fun wordLines(text: String): Int = if (' ' in text.trim()) 2 else 1

/** The same bold numerals for labels drawn straight on a native canvas. */
@Composable
internal fun boldTypeface(): Typeface {
    val resources = LocalContext.current.resources
    return remember(resources) { resources.getFont(R.font.alheperek_bold) }
}

@Composable
fun Pressable(
    modifier: Modifier,
    fill: Color,
    outline: Color,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit,
    onPreview: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val input = remember { MutableInteractionSource() }
    val hovered by input.collectIsHoveredAsState()
    val focused by input.collectIsFocusedAsState()
    val pressed by input.collectIsPressedAsState()
    val highlighted = enabled && (hovered || focused)
    val shape = RoundedCornerShape(18.dp)
    val edge = if (highlighted) Teal else outline
    Box(modifier.background(edge, shape)) {
        Box(
            Modifier.offset { IntOffset(0, if (pressed) 0 else -3.dp.roundToPx()) }
                .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                .clip(shape).background(fill)
                .border(if (highlighted) 2.dp else 1.dp, edge, shape)
                .answerClick(enabled, interactionSource = input, onPreview = onPreview, onClick = onClick),
            content = content,
        )
    }
}

@Composable
fun ActionButton(label: String, onClick: () -> Unit) {
    Pressable(Modifier.fillMaxWidth(), Teal, Ink, onClick = onClick) {
        Text(label, Modifier.fillMaxWidth().padding(13.dp), textAlign = TextAlign.Center,
            color = Color.White, fontSize = 21.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
    }
}
