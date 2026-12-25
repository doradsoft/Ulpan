package com.doradsoft.ulpan.puzzles

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus

internal val back = Reading("צ|עד א|חו|רה", "tsˈa|ʔad ʔa|χˈo|ʁa")
internal val restart = Reading("מ|הת|ח|לה", "me|hat|χa|lˈa")

/** For a board that is laid out from the left, whose texts are read from the right. */
internal fun rtl(text: String) = "\u2067$text\u2069"

/** A large button under a puzzle. A [sign] shows which way it goes, and makes the button the main one. */
@Composable
internal fun Command(name: Reading, color: Color, ready: Boolean, modifier: Modifier, reader: BoardReader<Reading>, sign: String = "", act: () -> Unit) =
    Box(modifier.fillMaxSize().alpha(if (ready) 1f else 0.5f).background(color, RoundedCornerShape(18.dp)).answerClick(onPreview = { reader.preview(name) }, onClick = act), Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (sign.isNotEmpty()) Line(sign, 18.sp, lines = 1)
            Line(rtl(name.text), if (sign.isEmpty()) 15.sp else 22.sp, lines = 2)
        }
    }
