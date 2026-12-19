package com.doradsoft.ulpan.refuge

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Paper
import com.doradsoft.ulpan.Teal

private val burntGold = Color(0xFFA96718)

@Composable
private fun CityLabel(text: String, color: Color, modifier: Modifier, max: Int) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, max.sp, .5.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = color,
                textAlign = TextAlign.Center))
    }
}

@Composable
internal fun CityCard(city: RefugeCity, selected: Boolean, clue: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val edge = if (selected) Teal else burntGold
    val glow = if (selected) Color(0xFFB7F2DB) else Color(0xFFFFE3A8)
    Row(modifier.background(edge, shape).padding(bottom = 3.dp)
        .background(Brush.verticalGradient(listOf(Paper, glow)), shape)
        .border(if (selected) 3.dp else 1.dp, edge, shape)
        .padding(horizontal = 5.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.weight(.28f).aspectRatio(1f)) {
            // A little walled town identifies the movable pieces, regardless of the city.
            scale(size.width / 32, size.height / 32, Offset.Zero) {
                drawPath(Path().apply {
                    moveTo(1f, 29f)
                    lineTo(1f, 4f); lineTo(5f, 4f); lineTo(5f, 8f); lineTo(9f, 8f)
                    lineTo(9f, 4f); lineTo(13f, 4f); lineTo(13f, 12f); lineTo(19f, 12f)
                    lineTo(19f, 4f); lineTo(23f, 4f); lineTo(23f, 8f); lineTo(27f, 8f)
                    lineTo(27f, 4f); lineTo(31f, 4f); lineTo(31f, 29f)
                    lineTo(21f, 29f); lineTo(21f, 23f)
                    cubicTo(21f, 16f, 11f, 16f, 11f, 23f)
                    lineTo(11f, 29f)
                    close()
                }, edge)
            }
        }
        Column(Modifier.weight(.72f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            CityLabel(city.city.text, Ink, Modifier.fillMaxWidth().weight(1f), 31)
            if (clue) CityLabel(city.region, Teal, Modifier.fillMaxWidth().weight(.85f), 21)
        }
    }
}

@Composable
internal fun CityPin(
    city: RefugeCity, filled: Boolean, wrong: Boolean, hint: Boolean, showRegion: Boolean, modifier: Modifier,
) {
    val edge = when {
        wrong -> Color(0xFFB34022)
        filled -> Teal
        hint -> burntGold
        else -> Ink
    }
    val text = when {
        wrong -> "×"
        hint || filled -> city.city.text
        showRegion -> city.region
        else -> "?"
    }
    val face = when {
        filled -> Teal
        wrong -> Color(0xFFFFE5DC)
        hint -> Color(0xFFFFD990)
        else -> Paper
    }
    BoxWithConstraints(modifier) {
        val tip = maxWidth * .22f
        val shape = RoundedCornerShape(18.dp)
        Canvas(Modifier.fillMaxSize()) {
            val pin = Offset(size.width * if (city.west) .92f else .08f, center.y)
            val radius = minOf(size.width * .07f, size.height * .16f)
            drawLine(edge, center, pin, radius * .73f)
            drawCircle(Paper, radius, pin)
            drawCircle(edge, radius * .72f, pin)
        }
        val label = if (city.west) Modifier.absolutePadding(right = tip) else Modifier.absolutePadding(left = tip)
        CityLabel(text, if (filled) Color.White else edge,
            label.fillMaxWidth().fillMaxHeight(.82f).align(Alignment.Center)
                .background(face, shape).border(1.5.dp, edge, shape).padding(horizontal = 4.dp), 23)
    }
}
