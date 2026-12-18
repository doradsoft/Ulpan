package com.doradsoft.ulpan.fractions

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal

private val bronze = Color(0xFF8B4E1B)
private val gold = Color(0xFFF4AE3A)
private val gleam = Color(0xFFFFE89F)
private val brass = listOf(gleam, gold, Color(0xFFDA782A), bronze)

// Measurements share the 360-unit canvas used to place the interactive weights.
internal fun DrawScope.drawScales(height: Float, left: Offset, right: Offset, suspension: Float) {
    val pivot = (left + right) / 2f
    val foot = height - 22f
    drawOval(Color(0x195F3909), Offset(110f, foot + 9f), Size(140f, 12f))
    drawRoundRect(
        Brush.horizontalGradient(listOf(Ink, Teal, Color(0xFF509B83), Teal, Ink), 168f, 192f),
        Offset(168f, pivot.y), Size(24f, foot - pivot.y), CornerRadius(8f))
    drawLine(Color(0x994BBD9B), Offset(174f, pivot.y), Offset(174f, foot), 2f)

    fun step(y: Float, halfWidth: Float, thickness: Float) {
        drawRoundRect(bronze, Offset(180f - halfWidth, y + 2f),
            Size(halfWidth * 2f, thickness), CornerRadius(4f))
        drawRoundRect(Brush.verticalGradient(brass, y, y + thickness + 3f),
            Offset(180f - halfWidth, y), Size(halfWidth * 2f, thickness), CornerRadius(4f))
    }
    step(pivot.y + 25f, 16f, 6f)
    step(foot - 22f, 17f, 6f)
    step(foot - 10f, 24f, 11f)
    drawRoundRect(Ink, Offset(135f, foot - 4f), Size(90f, 18f), CornerRadius(8f))
    drawRoundRect(Teal, Offset(137f, foot - 4f), Size(86f, 10f), CornerRadius(6f))
    step(foot + 6f, 53f, 8f)

    // The brass pointer is perpendicular to the beam and swings between the fixed marks.
    val radius = minOf(41f, pivot.y - 3f)
    for (i in -2..2) {
        val offset = Offset(i * 8f, radius - i * i * 0.75f)
        drawLine(if (i == 0) bronze else gold, pivot - offset, pivot - offset * 0.84f, 2f, StrokeCap.Round)
    }
    val arm = right - pivot
    val tip = pivot + Offset(arm.y, -arm.x) * ((radius - 5f) / 112f)
    drawLine(bronze, pivot, tip, 5f, StrokeCap.Round)
    drawLine(gold, pivot, tip, 2f, StrokeCap.Round)

    for (joint in listOf(left, right)) {
        val pan = joint + Offset(0f, suspension)
        for (side in listOf(-1f, 1f)) {
            val hook = pan + Offset(54f * side, 0f)
            drawLine(bronze, joint, hook, 2.8f, StrokeCap.Round)
            drawLine(gold, joint, hook, 1.1f, StrokeCap.Round)
        }
        drawPan(pan)
    }

    drawLine(bronze, left, right, 13f, StrokeCap.Round)
    drawLine(gold, left, right, 10f, StrokeCap.Round)
    drawLine(gleam, left - Offset(0f, 3f), right - Offset(0f, 3f), 2f, StrokeCap.Round)
    for (joint in listOf(left, right)) {
        drawCircle(bronze, 11f, joint)
        drawCircle(gold, 9f, joint)
        drawCircle(gleam, 6f, joint)
        drawCircle(Ink, 4f, joint)
    }
    drawCircle(bronze, 24f, pivot)
    drawCircle(Brush.verticalGradient(brass, pivot.y - 23f, pivot.y + 26f), 22f, pivot)
    drawCircle(Ink, 17f, pivot)
    drawCircle(Teal, 15f, pivot)
    drawCircle(gleam, 13f, pivot, style = Stroke(1f))
    drawPath(Path().apply {
        moveTo(pivot.x, pivot.y - 11f)
        for ((x, y) in listOf(3 to -3, 10 to 0, 3 to 3, 0 to 11, -3 to 3, -10 to 0, -3 to -3)) {
            lineTo(pivot.x + x, pivot.y + y)
        }
        close()
    }, gleam)
}

private fun DrawScope.drawPan(center: Offset) {
    val x = center.x
    val y = center.y
    val bowl = Path().apply {
        moveTo(x - 56f, y)
        cubicTo(x - 44f, y + 25f, x + 44f, y + 25f, x + 56f, y)
        close()
    }
    drawPath(bowl, Brush.verticalGradient(brass, y, y + 23f))
    drawPath(bowl, bronze, style = Stroke(1.7f))
    drawRoundRect(bronze, Offset(x - 59f, y - 3f), Size(118f, 8f), CornerRadius(4f))
    drawRoundRect(gold, Offset(x - 58f, y - 2f), Size(116f, 5f), CornerRadius(3f))
    drawLine(gleam, Offset(x - 53f, y), Offset(x + 53f, y), 1.8f, StrokeCap.Round)
}
