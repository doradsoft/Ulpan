package com.doradsoft.ulpan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset

val Ink = Color(0xFF133F39)
val Teal = Color(0xFF126558)
val Gold = Color(0xFFC88A2C)
val Paper = Color(0xFFFFFAF1)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun hebrewFont(id: Int) = FontFamily(
    *listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
        .map { weight ->
            Font(id, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
        }.toTypedArray(),
)

val Heading = hebrewFont(R.font.frankruhllibre)
val Body = hebrewFont(R.font.assistant)

@Composable
fun Pressable(
    modifier: Modifier,
    fill: Color,
    outline: Color,
    enabled: Boolean = true,
    tag: String? = null,
    onClick: () -> Unit,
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
                .clickable(
                    enabled = enabled,
                    interactionSource = input,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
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
