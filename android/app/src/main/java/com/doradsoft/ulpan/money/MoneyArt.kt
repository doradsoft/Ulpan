package com.doradsoft.ulpan.money

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Diameters in millimetres, from the Bank of Israel. The drawings are simplified and show only the value. */
private val diameters = mapOf(10 to 22f, 50 to 26f, 100 to 18f, 200 to 21.6f, 500 to 24f, 1000 to 23f)
private val noteColors = mapOf(2000 to Color(0xFFC94A4A), 5000 to Color(0xFF4E9A5B), 10_000 to Color(0xFFE08A2E), 20_000 to Color(0xFF3F7DC0))

/** The space a piece takes when a 26 mm coin is [unit] wide. */
internal fun pieceSize(value: Int, unit: Dp): Pair<Dp, Dp> =
    diameters[value]?.let { val side = unit * (it / 26f); side to side } ?: (unit * 1.62f to unit * 0.84f)

@Composable
internal fun MoneyPiece(value: Int, unit: Dp, modifier: Modifier = Modifier) {
    val (width, height) = pieceSize(value, unit)
    Box(modifier.size(width, height), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { if (value in diameters) coin(value) else note(value) }
        if (value in diameters) {
            Text("${if (value < 100) value else value / 100}", color = Color(if (value == 1000 || value < 100) 0xFF5E3A0C else 0xFF39434E),
                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = (width.value * 0.46f).sp, lineHeight = (width.value * 0.5f).sp)
        } else {
            Text("${value / 100}", Modifier.align(AbsoluteAlignment.CenterRight).absolutePadding(right = width * 0.09f), color = Color.White, fontFamily = Body,
                fontWeight = FontWeight.ExtraBold, fontSize = (height.value * 0.5f).sp, lineHeight = (height.value * 0.54f).sp)
        }
    }
}

private fun DrawScope.coin(value: Int) {
    val r = size.minDimension / 2
    val (light, dark) = if (value < 100) Color(0xFFE9B877) to Color(0xFFB87333) else Color(0xFFF4F6F8) to Color(0xFFAEB7C1)
    drawCircle(Color(0x33000000), r * 0.97f, center + Offset(0f, r * 0.06f))
    val metal = Brush.linearGradient(listOf(light, dark), Offset(0f, 0f), Offset(size.width, size.height))
    if (value == 500) {
        // The five shekel coin has twelve sides.
        val rim = Path().apply {
            for (i in 0..11) {
                val a = (i + 0.5f) * PI.toFloat() / 6
                val at = center + Offset(cos(a), sin(a)) * r * 0.98f
                if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
            }
            close()
        }
        drawPath(rim, metal)
        drawPath(rim, Color(0xFF8C96A1), style = Stroke(r * 0.05f))
    } else {
        drawCircle(metal, r * 0.96f)
        drawCircle(if (value < 100) Color(0xFF96591F) else Color(0xFF8C96A1), r * 0.94f, style = Stroke(r * 0.05f))
    }
    if (value == 1000) drawCircle(Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFD9A02B))), r * 0.68f)
    else drawCircle(Color(0x33000000), r * 0.78f, style = Stroke(r * 0.035f))
}

private fun DrawScope.note(value: Int) {
    val color = noteColors.getValue(value)
    val corner = CornerRadius(size.height * 0.08f)
    drawRoundRect(Color(0x33000000), Offset(0f, size.height * 0.05f), size, corner)
    drawRoundRect(color, Offset.Zero, size, corner)
    drawRoundRect(Color.White.copy(alpha = 0.28f), Offset(size.width * 0.04f, size.height * 0.08f),
        Size(size.width * 0.92f, size.height * 0.84f), corner, style = Stroke(size.height * 0.03f))
    // Two almond branches stand in for the portrait.
    for (i in 0..4) {
        val x = size.width * (0.14f + i * 0.075f)
        val y = size.height * (0.72f - i * 0.1f)
        drawOval(Color.White.copy(alpha = 0.5f), Offset(x, y - size.height * 0.12f), Size(size.width * 0.05f, size.height * 0.14f))
        drawCircle(Color.White.copy(alpha = 0.75f), size.height * 0.035f, Offset(x + size.width * 0.05f, y + size.height * 0.05f))
    }
}

/** The surprise machine of BABY, with toys behind the glass and a slot under the number. */
internal fun DrawScope.machine(lit: Boolean) {
    val w = size.width
    val h = size.height
    drawOval(Color(0x33402A10), Offset(w * 0.1f, h * 0.93f), Size(w * 0.8f, h * 0.07f))
    drawRoundRect(Color(0xFFC83E3E), Offset(w * 0.14f, h * 0.5f), Size(w * 0.72f, h * 0.46f), CornerRadius(w * 0.08f))
    drawRoundRect(Color(0xFFE55B51), Offset(w * 0.14f, h * 0.5f), Size(w * 0.72f, h * 0.07f), CornerRadius(w * 0.04f))
    drawCircle(Color(0xFFDFF3FB), w * 0.4f, Offset(w * 0.5f, h * 0.29f))
    drawCircle(Color(0xFF9CC9DD), w * 0.4f, Offset(w * 0.5f, h * 0.29f), style = Stroke(w * 0.02f))
    drawRoundRect(Color(0xFFF2B233), Offset(w * 0.38f, h * 0.005f), Size(w * 0.24f, h * 0.045f), CornerRadius(w * 0.03f))
    drawRoundRect(Color(0xFF3B2020), Offset(w * 0.33f, h * 0.83f), Size(w * 0.34f, h * 0.1f), CornerRadius(w * 0.04f))
    drawRoundRect(if (lit) Color(0xFFFFC94A) else Color(0xFFE2E6EA), Offset(w * 0.67f, h * 0.61f), Size(w * 0.1f, h * 0.15f), CornerRadius(w * 0.02f))
    drawRoundRect(Color(0xFF2B2F36), Offset(w * 0.71f, h * 0.635f), Size(w * 0.02f, h * 0.1f), CornerRadius(w * 0.01f))
}

/** A striped awning over the counter of the shop. */
internal fun DrawScope.shop() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF1D6), Color(0xFFFBE0B4))))
    val stripe = w / 12
    val drop = minOf(h * 0.13f, stripe * 0.9f)
    for (i in 0..11) {
        val color = if (i % 2 == 0) Color(0xFF2E9E8A) else Color(0xFFFFFBF2)
        drawRect(color, Offset(i * stripe, 0f), Size(stripe, drop))
        drawArc(color, 0f, 180f, true, Offset(i * stripe, drop - stripe / 2), Size(stripe, stripe))
    }
    counterTop()
}

/** The front of the counter, which hides whoever stands behind it. */
internal fun DrawScope.counterTop() {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFB98352), Offset(0f, h * 0.84f), Size(w, h * 0.16f))
    drawRect(Color(0xFFD9A873), Offset(0f, h * 0.84f), Size(w, h * 0.035f))
}
