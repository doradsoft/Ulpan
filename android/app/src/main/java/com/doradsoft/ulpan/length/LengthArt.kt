package com.doradsoft.ulpan.length

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText

/** Things that fill their length exactly from the left tip to the right one. Keep in sync with SwiftUI. */
internal enum class Tool { PENCIL, BRUSH, KEY, NAIL, SPOON }

internal fun DrawScope.tool(tool: Tool, area: Rect) {
    val (x, y) = area.topLeft
    val w = area.width
    val h = area.height
    fun box(color: Color, left: Float, top: Float, width: Float, height: Float, corner: Float = 0f) =
        drawRoundRect(color, Offset(x + left, y + h * top), Size(width, h * height), CornerRadius(h * corner))
    fun shape(color: Color, vararg points: Pair<Float, Float>) = drawPath(Path().apply {
        points.forEachIndexed { i, (px, py) -> if (i == 0) moveTo(x + px, y + h * py) else lineTo(x + px, y + h * py) }
        close()
    }, color)
    when (tool) {
        Tool.PENCIL -> {
            box(Color(0xFFEF8E9B), 0f, 0.2f, h * 0.5f, 0.6f, 0.15f)
            box(Color(0xFFB9C2CC), h * 0.35f, 0.2f, h * 0.3f, 0.6f)
            box(Color(0xFFF4B53A), h * 0.65f, 0.2f, w - h * 1.65f, 0.6f)
            box(Color(0xFFFFD36B), h * 0.65f, 0.38f, w - h * 1.65f, 0.2f)
            shape(Color(0xFFF1D3A6), w - h to 0.2f, w to 0.5f, w - h to 0.8f)
            shape(Color(0xFF39434E), w - h * 0.36f to 0.39f, w to 0.5f, w - h * 0.36f to 0.61f)
        }
        Tool.BRUSH -> {
            box(Color(0xFF3F8FC4), 0f, 0.34f, w - h * 1.3f, 0.32f, 0.16f)
            box(Color(0xFFB9C2CC), w - h * 1.6f, 0.26f, h * 0.6f, 0.48f, 0.05f)
            drawPath(Path().apply {
                moveTo(x + w - h, y + h * 0.24f)
                quadraticTo(x + w - h * 0.4f, y + h * 0.1f, x + w, y + h * 0.5f)
                quadraticTo(x + w - h * 0.4f, y + h * 0.9f, x + w - h, y + h * 0.76f)
                close()
            }, Color(0xFFD9533F))
        }
        Tool.KEY -> {
            val gold = Color(0xFFE0A92E)
            drawCircle(gold, h * 0.36f, Offset(x + h * 0.45f, y + h * 0.5f), style = Stroke(h * 0.18f))
            box(gold, h * 0.85f, 0.41f, w - h * 0.85f, 0.18f)
            box(gold, w - h * 0.2f, 0.5f, h * 0.2f, 0.36f)
            box(gold, w - h * 0.62f, 0.5f, h * 0.2f, 0.28f)
        }
        Tool.NAIL -> {
            box(Color(0xFF7F8A96), 0f, 0.16f, h * 0.2f, 0.68f, 0.06f)
            box(Color(0xFFA9B3BE), h * 0.2f, 0.36f, w - h * 0.7f, 0.28f)
            shape(Color(0xFFA9B3BE), w - h * 0.51f to 0.36f, w to 0.5f, w - h * 0.51f to 0.64f)
        }
        Tool.SPOON -> {
            box(Color(0xFFB57A48), 0f, 0.4f, w - h * 0.9f, 0.2f, 0.1f)
            drawOval(Color(0xFFB57A48), Offset(x + w - h * 1.4f, y + h * 0.1f), Size(h * 1.4f, h * 0.8f))
            drawOval(Color(0xFF94602F), Offset(x + w - h * 1.18f, y + h * 0.24f), Size(h, h * 0.52f))
        }
    }
}

/** A ruler whose first mark, [first] cm, is at [zero]. [mm] is the width of a millimeter. [step] is the finest mark. */
internal fun DrawScope.ruler(zero: Float, top: Float, height: Float, mm: Float, first: Int, step: Int, text: TextMeasurer, style: TextStyle) {
    val end = zero + (RULER + 3) * mm
    val broken = first > 0
    val left = zero - 3 * mm
    drawPath(Path().apply {
        moveTo(left, top)
        lineTo(end, top)
        lineTo(end, top + height)
        lineTo(left, top + height)
        if (broken) {
            lineTo(left + mm * 2, top + height * 0.72f)
            lineTo(left - mm * 1.5f, top + height * 0.5f)
            lineTo(left + mm * 1.5f, top + height * 0.25f)
        }
        close()
    }, Brush.verticalGradient(listOf(Color(0xFFFFE9A8), Color(0xFFF2C75B)), top, top + height))
    for (at in 0..RULER step step) {
        val mark = when {
            at % 10 == 0 -> 0.42f
            at % 5 == 0 -> 0.3f
            else -> 0.18f
        }
        val x = zero + at * mm
        drawLine(Color(0xFF5E4A1B), Offset(x, top), Offset(x, top + height * mark), if (at % 10 == 0) mm * 0.55f.coerceAtLeast(0.4f) else mm * 0.4f)
        if (at % 10 == 0) {
            val label = text.measure("${first + at / 10}", style)
            drawText(label, topLeft = Offset(x - label.size.width / 2f, top + height * 0.44f))
        }
    }
}

internal fun DrawScope.ribbon(from: Float, to: Float, y: Float, height: Float) {
    drawRect(Color(0xFFD94F7A), Offset(from, y - height / 2), Size(to - from, height))
    drawRect(Color(0xFFF58FAE), Offset(from, y - height * 0.14f), Size(to - from, height * 0.28f))
}

internal fun DrawScope.scissors(at: Offset, side: Float) {
    val blade = Color(0xFFAEB9C5)
    val handle = Color(0xFF2E7FB8)
    // The blades point down and meet on the line of the cut.
    for (way in listOf(-1f, 1f)) {
        drawLine(blade, at + Offset(-way * side * 0.05f, side * 0.45f), at + Offset(way * side * 0.14f, -side * 0.3f), side * 0.09f)
        drawCircle(handle, side * 0.15f, at + Offset(way * side * 0.19f, -side * 0.46f), style = Stroke(side * 0.09f))
    }
    drawCircle(Color(0xFF39434E), side * 0.045f, at + Offset(0f, -side * 0.08f))
}

internal fun DrawScope.guide(x: Float, from: Float, to: Float) =
    drawLine(Color(0xFFE0672C), Offset(x, from), Offset(x, to), size.minDimension * 0.008f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(size.minDimension * 0.025f, size.minDimension * 0.02f)))

internal val plankColors = listOf(Color(0xFFC98A52), Color(0xFFB8704A), Color(0xFFD9A860))

internal fun DrawScope.plank(area: Rect, color: Color) {
    drawRoundRect(color, area.topLeft, area.size, CornerRadius(area.height * 0.15f))
    for (i in 1..2) drawLine(Color(0x553A2414), area.topLeft + Offset(area.width * 0.04f, area.height * i / 3), area.topLeft + Offset(area.width * 0.96f, area.height * i / 3), area.height * 0.06f)
    for (x in listOf(0.05f, 0.95f)) drawCircle(Color(0xFF6B4A2E), area.height * 0.09f, area.topLeft + Offset(area.width * x, area.height / 2))
}

/** A stream between two banks. The grass is at [ground], and the gap is [gap] wide around the middle. */
internal fun DrawScope.stream(gap: Float, ground: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFBDE7F8), Color(0xFFF2FBF0)), 0f, ground))
    drawCircle(Color(0xFFFFE27A), minOf(w, h) * 0.09f, Offset(w * 0.86f, h * 0.16f))
    drawOval(Color(0xFFC5E0B0), Offset(-w * 0.1f, ground - h * 0.2f), Size(w * 0.7f, h * 0.6f))
    drawOval(Color(0xFFB3D59B), Offset(w * 0.4f, ground - h * 0.14f), Size(w * 0.75f, h * 0.5f))
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6FC1E8), Color(0xFF2E86BE)), ground + h * 0.08f, h), Offset(0f, ground + h * 0.08f), Size(w, h))
    for (i in 0..4) drawArc(Color.White.copy(alpha = 0.6f), 20f, 140f, false,
        Offset(w / 2 - gap * 0.42f + gap * 0.17f * i, ground + h * (0.16f + 0.07f * (i % 3))), Size(gap * 0.15f, h * 0.04f), style = Stroke(h * 0.008f))
    for (right in listOf(false, true)) {
        val from = if (right) (w + gap) / 2 else 0f
        val bank = (w - gap) / 2
        drawRect(Color(0xFFA9774B), Offset(from, ground), Size(bank, h - ground))
        drawRect(Color(0xFF6FB155), Offset(from, ground), Size(bank, h * 0.07f))
    }
}
