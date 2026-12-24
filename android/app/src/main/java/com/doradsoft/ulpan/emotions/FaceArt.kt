package com.doradsoft.ulpan.emotions

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath

/** The positions of one face, which move smoothly from one to another. Keep in sync with SwiftUI. */
internal data class Pose(
    /** How high the brows are, and how their inner ends turn: -1 is angry and 1 is worried. */
    val lift: Float, val tilt: Float,
    /** How far the eyes are open, and 1 when they are bent by a smile. */
    val open: Float, val bend: Float,
    /** The corners of the mouth go up at 1, and [gape] opens it. */
    val curve: Float, val gape: Float,
)

internal class Child(val skin: Color, val hair: Color, val cap: Color, val shirt: Color)

internal val children = listOf(
    Child(Color(0xFFF6CFA8), Color(0xFF6B4226), Color(0xFF2F62C4), Color(0xFF3D9A8B)),
    Child(Color(0xFFC98F63), Color(0xFF2B1D16), Color(0xFFF4F1E8), Color(0xFFE59A35)),
    Child(Color(0xFFFBDDC2), Color(0xFFC9752F), Color(0xFF7A3E8E), Color(0xFF5B79D6)),
    Child(Color(0xFF8E5B3C), Color(0xFF1E1512), Color(0xFFD8452F), Color(0xFF6FAE57)),
)

/** A boy with a kippah. His head is centered at [at], and [r] is its radius. */
internal fun DrawScope.boy(child: Child, pose: Pose, at: Offset, r: Float, blush: Float = 0f) {
    fun p(x: Float, y: Float) = at + Offset(r * x, r * y)
    val line = Color(0xFF3A2A22)
    // Shoulders and neck.
    drawRoundRect(child.shirt, p(-1.05f, 1.15f), Size(r * 2.1f, r * 4f), CornerRadius(r * 0.55f))
    drawRoundRect(child.skin, p(-0.26f, 0.8f), Size(r * 0.52f, r * 0.55f), CornerRadius(r * 0.2f))
    drawOval(Color.Black.copy(alpha = 0.08f), p(-0.26f, 0.88f), Size(r * 0.52f, r * 0.2f))
    for (side in listOf(-1f, 1f)) {
        drawCircle(child.skin, r * 0.2f, p(side * 0.98f, 0.08f))
        drawCircle(Color.Black.copy(alpha = 0.1f), r * 0.1f, p(side * 0.98f, 0.08f))
    }
    drawCircle(child.hair, r * 1.03f, p(0f, -0.08f))
    drawOval(child.skin, p(-0.93f, -0.72f), Size(r * 1.86f, r * 1.76f))
    // The fringe, and the kippah above it.
    val head = Path().apply { addOval(Rect(p(-0.95f, -1.05f), Size(r * 1.9f, r * 2.05f))) }
    clipPath(head) {
        drawPath(Path().apply {
            moveTo(p(-1.1f, 0f).x, p(0f, -0.34f).y)
            for ((control, end) in listOf(p(-0.75f, -0.56f) to p(-0.5f, -0.72f), p(-0.2f, -0.54f) to p(0.1f, -0.74f), p(0.4f, -0.56f) to p(0.62f, -0.7f), p(0.85f, -0.54f) to p(1.1f, -0.34f)))
                quadraticTo(control.x, control.y, end.x, end.y)
            lineTo(p(1.1f, -1.3f).x, p(0f, -1.3f).y)
            lineTo(p(-1.1f, -1.3f).x, p(0f, -1.3f).y)
            close()
        }, child.hair)
    }
    drawArc(child.cap, 180f, 180f, true, p(-0.62f, -1.2f), Size(r * 1.24f, r * 0.84f))
    drawArc(Color.Black.copy(alpha = 0.18f), 180f, 180f, false, p(-0.62f, -1.2f), Size(r * 1.24f, r * 0.84f), style = Stroke(r * 0.03f))
    for (side in listOf(-1f, 1f)) drawOval(Color(0xFFE8705E).copy(alpha = 0.16f + 0.2f * maxOf(0f, pose.curve) + 0.45f * blush),
        p(side * 0.58f - 0.17f, 0.3f), Size(r * 0.34f, r * 0.22f))

    for (side in listOf(-1f, 1f)) {
        val eye = p(side * 0.38f, 0.02f)
        if (pose.bend > 0.5f) {
            drawPath(Path().apply {
                moveTo(eye.x - r * 0.17f, eye.y + r * 0.06f)
                quadraticTo(eye.x, eye.y - r * 0.2f, eye.x + r * 0.17f, eye.y + r * 0.06f)
            }, line, style = Stroke(r * 0.07f, cap = StrokeCap.Round))
        } else {
            val high = r * 0.21f * pose.open
            val shape = Path().apply { addOval(Rect(eye - Offset(r * 0.18f, high), Size(r * 0.36f, high * 2))) }
            drawPath(shape, Color.White)
            clipPath(shape) {
                drawCircle(Color(0xFF4A2F20), r * 0.115f, eye)
                drawCircle(Color.White, r * 0.035f, eye + Offset(r * 0.04f, -r * 0.04f))
            }
            drawPath(shape, line, style = Stroke(r * 0.03f))
            // A heavy lid shows tired eyes.
            if (pose.open < 0.75f) drawLine(line, eye + Offset(-r * 0.2f, -high * 0.8f), eye + Offset(r * 0.2f, -high * 0.8f), r * 0.06f, StrokeCap.Round)
        }
        val y = -0.29f - 0.11f * pose.lift
        val inner = p(side * 0.2f, y - 0.13f * pose.tilt)
        val outer = p(side * 0.6f, y + 0.09f * pose.tilt)
        val top = p(side * 0.42f, y - 0.09f - 0.03f * pose.lift)
        drawPath(Path().apply {
            moveTo(inner.x, inner.y)
            quadraticTo(top.x, top.y, outer.x, outer.y)
        }, child.hair, style = Stroke(r * 0.085f, cap = StrokeCap.Round))
    }
    drawPath(Path().apply {
        moveTo(p(-0.07f, 0.3f).x, p(0f, 0.3f).y)
        quadraticTo(at.x, p(0f, 0.38f).y, p(0.07f, 0.3f).x, p(0f, 0.3f).y)
    }, line.copy(alpha = 0.55f), style = Stroke(r * 0.04f, cap = StrokeCap.Round))
    mouth(p(0f, 0.58f), r, pose, line)
}

private fun DrawScope.mouth(at: Offset, r: Float, pose: Pose, line: Color) {
    // An open mouth is narrower, like an O.
    val half = r * (0.34f - 0.18f * pose.gape * (1 - maxOf(0f, pose.curve)))
    val corner = at.y - r * 0.12f * pose.curve
    val middle = at.y + r * 0.16f * pose.curve
    val shape = Path().apply {
        moveTo(at.x - half, corner)
        cubicTo(at.x - half * 0.8f, middle - r * 0.26f * pose.gape, at.x + half * 0.8f, middle - r * 0.26f * pose.gape, at.x + half, corner)
        cubicTo(at.x + half * 0.8f, middle + r * 0.34f * pose.gape, at.x - half * 0.8f, middle + r * 0.34f * pose.gape, at.x - half, corner)
        close()
    }
    drawPath(shape, Color(0xFF8C2F35))
    if (pose.gape > 0.3f) clipPath(shape) { drawCircle(Color(0xFFE58A8F), r * 0.16f, Offset(at.x, middle + r * 0.3f * pose.gape)) }
    drawPath(shape, line, style = Stroke(r * 0.05f, cap = StrokeCap.Round))
}
