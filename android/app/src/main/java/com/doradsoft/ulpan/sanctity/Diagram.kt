package com.doradsoft.ulpan.sanctity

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*

private val gold = Color(0xFFE6A332)
private val sea = Color(0xFF77C5B2)
private val sand = Color(0xFFF6D893)
private val coral = Color(0xFFDF795A)
private val bands = listOf(sea, sand, coral)
internal val tenBandColors = listOf(
    0xFFFFEDC1, 0xFFFFD997, 0xFFFFBC86, 0xFFF8D9B4, 0xFFE5EDB6,
    0xFFC2E7B2, 0xFF9ADCC8, 0xFF76C4B0, 0xFF16786B, 0xFF0D514B,
).map { Color(it) }

@Composable
internal fun Diagram(round: SacredRound, modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFFFAECCE))) {
        val w = size.width
        val h = size.height
        val u = minOf(w, h)
        fun at(x: Float, y: Float) = Offset(x * w, y * h)
        fun tent(c: Offset, r: Float) {
            val roof = Path().apply {
                moveTo(c.x - r, c.y + r * .61f)
                lineTo(c.x, c.y - r * .85f)
                lineTo(c.x + r, c.y + r * .61f)
                close()
            }
            drawPath(roof, Paper)
            drawPath(roof, Ink, style = Stroke(r * .09f))
            drawPath(Path().apply {
                moveTo(c.x - r * .35f, c.y + r * .61f)
                lineTo(c.x, c.y - r * .39f)
                lineTo(c.x + r * .35f, c.y + r * .61f)
                close()
            }, Teal)
        }
        if (round.count == 10) {
            val side = w >= h * 1.05f
            val center = at(if (side) .19f else .175f, .5f)
            val maxR = minOf(center.x - .02f * w, .45f * h)
            tenBandColors.forEachIndexed { i, color ->
                val r = maxR * (1f - i * 0.088f)
                drawCircle(color, r, center)
                drawCircle(Paper, r, center, style = Stroke(.006f * u))
            }
            for (i in 0 until 10) {
                val r = maxR * (1f - i * 0.088f) - maxR * 0.044f
                val angle = Math.toRadians((-65.0 + i * 14.5))
                val from = Offset(center.x + (kotlin.math.cos(angle) * r).toFloat(),
                    center.y + (kotlin.math.sin(angle) * r).toFloat())
                val toX = if (side) .37f * w else .345f * w
                val toY = (.10f + (i % 5) * .20f) * h
                drawLine(Ink.copy(alpha = 0.45f), from, Offset(toX, toY), .005f * u)
                drawCircle(Ink, .014f * u, from)
                drawCircle(tenBandColors[i], .008f * u, from)
            }
        } else if (round.count == 3) {
            val center = at(.237f, .5f)
            val radius = minOf(.225f * w, .40f * h)
            if (round.formation == Formation.RANKS) {
                repeat(10) { i ->
                    val slot = round.ranks.indexOf(i)
                    val active = slot >= 0
                    val shade = if (active) bands[slot] else Paper
                    drawRect(shade, at(.023f + .096f * i, .932f), Size(.084f * w, h * .045f))
                    drawCircle(if (active) Ink else sea.copy(alpha = .4f),
                        .008f * u, at(.065f + .096f * i, .954f))
                }
            }
            bands.forEachIndexed { i, color ->
                val r = radius * (1 - i * .30f)
                drawCircle(color, r, center)
                drawCircle(Paper, r, center, style = Stroke(.011f * u))
            }
            for (i in 0..2) {
                val from = center + listOf(Offset(.53f, -.67f), Offset(.55f, 0f), Offset(.17f, .22f))[i] * radius
                val to = at(.55f, round.target(i).second)
                drawLine(Paper, from, to, .025f * u)
                drawLine(Ink, from, to, .009f * u)
                drawCircle(Ink, .025f * u, from)
                drawCircle(bands[i], .014f * u, from)
            }
            if (round.formation != Formation.RANKS) tent(center, radius * .21f)
        } else {
            val line = round.formation == Formation.COLUMN
            if (line) drawLine(Teal, at(.15f, .12f), at(.15f, .872f), .014f * u)
            else {
                val diamond = listOf(.5f to .16f, .817f to .5f, .5f to .84f, .183f to .5f)
                val path = Path().apply {
                    moveTo(diamond[0].first * w, diamond[0].second * h)
                    for (vertex in diamond.drop(1)) lineTo(vertex.first * w, vertex.second * h)
                    close()
                }
                drawPath(path, sea.copy(alpha = .43f))
                drawPath(path, Teal, style = Stroke(.009f * u))
                if (round.formation == Formation.REST) tent(at(.5f, .5f), .104f * u)
            }
            repeat(4) { i ->
                val spot = round.target(i)
                val slot = (i + round.compassTurn) % 4
                val c = if (line) at(.15f, spot.second) else
                    at(spot.first + (if (slot == 3 || slot == 1) -.24f else 0f), spot.second - (if (slot % 2 == 0) .23f else 0f))
                val r = u * .066f
                drawLine(Ink, c - Offset(0f, r), c + Offset(0f, r), u * .012f)
                // Bamidbar Rabbah 2:7, in banner order. Judah, Reuven, Ephraim, Dan.
                drawRect(listOf(Color(0xFF44AACC), Color(0xFFD72E3A), Color(0xFF2A344A), Color(0xFF354CA9))[i],
                    c - Offset(0f, r), Size(r * 1.16f, r * .95f))
                drawCircle(gold, r * .14f, c - Offset(0f, r))
            }
        }
    }
}

@Composable
internal fun NamePlate(name: String, clue: String, selected: Boolean, filled: Boolean, wrong: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val edge = when { wrong -> coral; filled -> Teal; selected -> gold; else -> Color(0xFFCDB68D) }
    val surface = when { wrong -> Color(0xFFFFE0D7); filled -> Teal; selected -> Color(0xFFFFE5AC); else -> Color.White }
    val text = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = if (filled) Color.White else Ink,
        textAlign = TextAlign.Center)
    Column(modifier.background(surface, shape).border(2.dp, edge, shape).padding(4.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(name, Modifier.weight(if (clue.isEmpty()) 1f else 1.55f, fill = false), style = text,
            maxLines = wordLines(name), autoSize = TextAutoSize.StepBased(8.sp, 22.sp))
        if (clue.isNotEmpty()) BasicText(clue, Modifier.weight(1f, fill = false), style = text,
            maxLines = 1, autoSize = TextAutoSize.StepBased(9.sp, 15.sp))
    }
}
