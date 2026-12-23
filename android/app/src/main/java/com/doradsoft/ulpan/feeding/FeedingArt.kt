package com.doradsoft.ulpan.feeding

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** A clearing with strings of lanterns. Keep in sync with SwiftUI. */
internal fun DrawScope.meadow() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE3B3), Color(0xFFFFF6DE)), 0f, h * 0.5f))
    drawCircle(Color(0xFFFFC766), minOf(w, h) * 0.13f, Offset(w * 0.5f, h * 0.4f))
    drawOval(Color(0xFFC9D98C), Offset(-w * 0.2f, h * 0.34f), Size(w * 0.8f, h * 0.5f))
    drawOval(Color(0xFFB4CC78), Offset(w * 0.42f, h * 0.36f), Size(w * 0.85f, h * 0.5f))
    drawRect(Brush.verticalGradient(listOf(Color(0xFF9CC267), Color(0xFF7BAA50)), h * 0.5f, h), Offset(0f, h * 0.5f), Size(w, h * 0.5f))
    for (i in 0..13) {
        // Tufts of grass.
        val x = w * ((i * 0.273f + 0.05f) % 1f)
        val y = h * (0.56f + 0.4f * ((i * 0.417f) % 1f))
        for (lean in -1..1) drawLine(Color(0xFF5E8F3C), Offset(x, y), Offset(x + lean * h * 0.012f, y - h * 0.03f), h * 0.005f)
    }
    val rope = Path().apply {
        moveTo(0f, h * 0.03f)
        for (i in 1..3) quadraticTo(w * (i - 0.5f) / 3, h * 0.13f, w * i / 3, h * 0.03f)
    }
    drawPath(rope, Color(0xFF7A5A38), style = Stroke(h * 0.006f))
    val colors = listOf(Color(0xFFE4573D), Color(0xFFF2B233), Color(0xFF3D9A8B))
    for (i in 0..11) {
        val t = (i % 4 + 0.5f) / 4
        val at = Offset(w * (i / 4 + t) / 3, h * (0.03f + 0.2f * t * (1 - t)))
        drawCircle(Color(0x55FFE9A0), h * 0.032f, at + Offset(0f, h * 0.02f))
        drawCircle(colors[i % 3], h * 0.016f, at + Offset(0f, h * 0.02f))
    }
}

internal fun DrawScope.table(diet: Diet, lit: Boolean, strong: Boolean) {
    val w = size.width
    val h = size.height
    val cloth = listOf(Color(0xFF6FAE57), Color(0xFFD9604A), Color(0xFFE5A93B))[diet.ordinal]
    drawOval(Color(0x33402A10), Offset(w * 0.08f, h * 0.78f), Size(w * 0.84f, h * 0.2f))
    drawPath(Path().apply {
        moveTo(w * 0.02f, h * 0.24f)
        lineTo(w * 0.98f, h * 0.24f)
        lineTo(w * 0.9f, h * 0.84f)
        // The hem of the cloth hangs in waves.
        for (i in 0..5) quadraticTo(w * (0.9f - 0.8f * (i + 0.5f) / 6), h * 0.95f, w * (0.9f - 0.8f * (i + 1) / 6), h * 0.84f)
        close()
    }, cloth)
    drawOval(cloth, Offset(0f, h * 0.02f), Size(w, h * 0.46f))
    drawOval(Color.White.copy(alpha = 0.78f), Offset(w * 0.06f, h * 0.06f), Size(w * 0.88f, h * 0.36f))
    if (lit) drawOval(Color(0xFFFFC94A), Offset(0f, h * 0.02f), Size(w, h * 0.46f), style = Stroke(w * if (strong) 0.04f else 0.02f))
}

/** An open mouth from the side, with the front teeth on the left. The teeth are the only clue. */
internal fun DrawScope.mouth(diet: Diet) {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFF7A2E3A), Offset(w * 0.08f, h * 0.14f), Size(w * 0.84f, h * 0.72f), CornerRadius(w * 0.2f))
    drawOval(Color(0xFFE58A8F), Offset(w * 0.3f, h * 0.44f), Size(w * 0.56f, h * 0.18f))
    val gum = Color(0xFFF2A6A2)
    drawRoundRect(gum, Offset(w * 0.08f, h * 0.12f), Size(w * 0.84f, h * 0.16f), CornerRadius(w * 0.08f))
    drawRoundRect(gum, Offset(w * 0.08f, h * 0.72f), Size(w * 0.84f, h * 0.16f), CornerRadius(w * 0.08f))
    for (down in listOf(true, false)) {
        val root = if (down) h * 0.26f else h * 0.74f
        val way = if (down) 1 else -1
        fun flat(x: Float, width: Float, length: Float) {
            val top = if (down) root else root - h * length
            drawRoundRect(Color(0xFFFFFBEF), Offset(w * x, top), Size(w * width, h * length), CornerRadius(w * 0.022f))
            drawRoundRect(Color(0xFFD8C7A2), Offset(w * x, top), Size(w * width, h * length), CornerRadius(w * 0.022f), style = Stroke(w * 0.01f))
        }
        fun pointed(x: Float, width: Float, length: Float) {
            val tooth = Path().apply {
                moveTo(w * x, root)
                quadraticTo(w * (x + width * 0.1f), root + way * h * length * 0.7f, w * (x + width * 0.62f), root + way * h * length)
                quadraticTo(w * (x + width), root + way * h * length * 0.5f, w * (x + width), root)
                close()
            }
            drawPath(tooth, Color(0xFFFFFBEF))
            drawPath(tooth, Color(0xFFD8C7A2), style = Stroke(w * 0.01f))
        }
        when (diet) {
            Diet.PLANTS -> {
                // Grazers bite with the lower front teeth and grind with wide flat ones behind a gap.
                if (!down) for (i in 0..2) flat(0.13f + i * 0.055f, 0.05f, 0.09f)
                for (i in 0..3) flat(0.44f + i * 0.115f, 0.108f, 0.12f)
            }
            Diet.MEAT -> {
                for (i in 0..1) pointed(0.12f + i * 0.055f, 0.05f, 0.06f)
                pointed(if (down) 0.25f else 0.235f, 0.12f, 0.27f)
                for (i in 0..2) pointed(0.46f + i * 0.14f, 0.14f, 0.13f)
            }
            Diet.ALL -> {
                for (i in 0..1) flat(0.12f + i * 0.055f, 0.05f, 0.07f)
                pointed(if (down) 0.25f else 0.235f, 0.1f, 0.19f)
                for (i in 0..3) flat(0.44f + i * 0.115f, 0.108f, 0.1f)
            }
        }
    }
}
