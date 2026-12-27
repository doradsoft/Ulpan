package com.doradsoft.ulpan.science

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong

internal class PaintRound(private val mix: PaintExercise) : Challenge {
    override val hint = TimedHint(3200)
    override val question = if (mix.hole == 2)
        Reading("אי|זה צ|בע נ|ק|בל ב|ער|בוב?", "ʔˈej|ze tsˈe|va ne|ka|bˈel be|ʔiʁ|bˈuv")
    else Reading("אי|זה צ|בע ח|סר ב|ת|ע|רו|בת?", "ʔˈej|ze tsˈe|va χa|sˈeʁ ba|ta|ʔa|ʁˈo|vet")
    override val readings = (mix.colors + mix.options).distinct().map { it.label }
    override val autoReadings = mix.colors.filter { it != mix.target }.map { it.label }
    override val source = "מערבבים צבעי ציור · הגוון תלוי בסוג הצבעים ובכמויות"
    override val minimumHeight = 456.dp
    override val boardWidth = 760.dp
    override fun onNumber(index: Int) = mix.options.getOrNull(index)?.let { it == mix.target }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shape = RoundedCornerShape(26.dp)
        Column(Modifier.fillMaxSize().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.weight(1.2f).fillMaxWidth().background(Color.White, shape)
                    .border(2.dp, Color(0xFFE6CEAC), shape).padding(7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    mix.colors.forEachIndexed { i, pigment ->
                        if (i > 0) Text(if (i == 1) "+" else "=", fontFamily = Body, color = Ink, fontWeight = FontWeight.Bold,
                            fontSize = 28.sp, modifier = Modifier.padding(horizontal = 3.dp))
                        val modifier = Modifier.weight(1f).fillMaxHeight()
                        if (i == mix.hole && !solved && !hint.visible) {
                            Box(modifier.background(Paper, shape), contentAlignment = Alignment.Center) {
                                Text("?", fontFamily = Body, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Teal)
                            }
                        } else Swatch(pigment, reader, modifier.clickable(role = Role.Button) {
                            reader.read(pigment.label)
                        })
                    }
                }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                mix.options.forEachIndexed { index, color ->
                    val lit = (solved || hint.visible) && color == mix.target
                    Pressable(Modifier.weight(1f).fillMaxHeight(),
                        if (lit) Color(0xFFC1EFDA) else Color.White,
                        if (lit) Teal else Color(0xFFD7BD99), enabled = !solved,
                        tag = "mix-choice-$index",
                        onPreview = { reader.read(color.label) },
                        onClick = { answer(color == mix.target) }) {
                        Swatch(color, reader, Modifier.fillMaxSize().padding(5.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(pigment: Pigment, reader: BoardReader<Reading>, modifier: Modifier) {
    Column(modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            val color = Color(0xFF000000 or pigment.hex.toLong(16))
            val radius = size.minDimension * .425f
            val edge = lerp(color, Ink, .48f)
            drawCircle(edge, radius, center + Offset(0f, radius * .055f))
            drawCircle(Brush.radialGradient(listOf(lerp(color, Color.White, .35f), color,
                lerp(color, Ink, .16f)), center - Offset(.32f, .4f) * radius, radius * 1.52f), radius)
            drawCircle(edge, radius, style = Stroke(1.5.dp.toPx()))
            drawCircle(Color.White.copy(alpha = .73f), radius * .14f, center - Offset(.32f, .45f) * radius)
            drawCircle(Color.White.copy(alpha = .65f), radius * .06f, center - Offset(.58f, .22f) * radius)
            drawCircle(edge, radius * .12f, center + Offset(.91f, -.84f) * radius)
            drawCircle(color, radius * .09f, center + Offset(.91f, -.84f) * radius)
        }
        ReadAlongText(readAlong(pigment.label.text, reader.highlightFor(pigment.label)), maxLines = 1,
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center),
            autoSize = TextAutoSize.StepBased(10.sp, 22.sp, .5.sp))
    }
}
