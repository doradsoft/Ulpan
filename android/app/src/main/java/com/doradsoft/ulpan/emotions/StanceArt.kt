package com.doradsoft.ulpan.emotions

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** What a body says without a face. The first feeling is the one that is named. Keep in sync with SwiftUI. */
internal enum class Stance(
    val shows: List<Emotion>,
    /** The elbow and the hand of the right arm, measured from its shoulder. */
    val elbow: Offset, val hand: Offset,
    /** How far the head sinks between the shoulders, and how far the knees bend. */
    val sink: Float, val crouch: Float,
) {
    JUMPS(listOf(Emotion.HAPPY, Emotion.EXCITED, Emotion.PROUD, Emotion.GRATEFUL), Offset(0.62f, -0.5f), Offset(0.85f, -1.35f), 0f, 0f),
    DROOPS(listOf(Emotion.SAD, Emotion.DISAPPOINTED), Offset(0.08f, 0.8f), Offset(-0.02f, 1.6f), 0.62f, 0.12f),
    STAMPS(listOf(Emotion.ANGRY, Emotion.FRUSTRATED), Offset(0.72f, 0.5f), Offset(0.5f, 1.15f), 0.12f, 0f),
    HIDES(listOf(Emotion.AFRAID, Emotion.WORRIED), Offset(0.72f, -0.2f), Offset(-0.05f, -0.85f), 0.45f, 0.75f),
}

/** The boy stands with his back to the player and moves as he feels. */
@Composable
internal fun Standing(child: Child, body: Stance, modifier: Modifier = Modifier) {
    val time by rememberSceneClock()
    Canvas(modifier.clip(RoundedCornerShape(28.dp)).background(Color(0xFFDDEBF3)).testTag("body")) { standing(child, body, time) }
}

private fun DrawScope.standing(child: Child, body: Stance, time: Float) {
    val r = minOf(size.height / 7.4f, size.width / 6f)
    val floor = size.height - r * 0.75f
    drawRect(Color(0xFFE5CFA9), Offset(0f, floor - r * 0.35f), Size(size.width, size.height))
    val beat = abs(sin(time * PI.toFloat() * 1.3f))
    val jump = if (body == Stance.JUMPS) r * 0.75f * beat else 0f
    val stamp = if (body == Stance.STAMPS) maxOf(0f, sin(time * PI.toFloat() * 2.4f)) else 0f
    val tremble = if (body == Stance.HIDES) sin(time * 42f) * r * 0.045f else 0f
    val sigh = if (body == Stance.DROOPS) sin(time * 1.6f) * r * 0.05f else 0f
    val middle = size.width / 2 + tremble
    drawOval(Color.Black.copy(alpha = 0.14f), Offset(size.width / 2 - r * (1.1f - jump / r * 0.4f), floor - r * 0.14f), Size(r * (2.2f - jump / r * 0.8f), r * 0.36f))

    val hip = floor - jump - r * (1.75f - body.crouch)
    val shoulder = hip - r * 1.75f + sigh
    fun limb(color: Color, width: Float, points: List<Offset>) = drawPath(Path().apply {
        points.forEachIndexed { i, point -> if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
    }, color, style = Stroke(r * width, cap = StrokeCap.Round, join = StrokeJoin.Round))

    for (side in listOf(-1f, 1f)) {
        val up = if (side > 0) stamp * r * 0.6f else 0f
        val foot = Offset(middle + side * r * 0.42f, floor - jump - up)
        val knee = Offset(middle + side * r * (0.42f + body.crouch * 0.55f), (hip + foot.y) / 2)
        limb(Color(0xFF3F4C6B), 0.5f, listOf(Offset(middle + side * r * 0.36f, hip), knee, foot - Offset(0f, r * 0.15f)))
        drawRoundRect(Color(0xFF2E2622), foot + Offset(-r * 0.3f, -r * 0.18f), Size(r * 0.6f, r * 0.3f), CornerRadius(r * 0.14f))
    }
    if (body == Stance.STAMPS && stamp == 0f) for (side in listOf(-1f, 1f))
        limb(Color(0xFFB08B5A), 0.09f, listOf(Offset(middle + r * (0.42f + side * 0.5f), floor), Offset(middle + r * (0.42f + side * 0.8f), floor - r * 0.22f)))
    drawRoundRect(child.shirt, Offset(middle - r * 0.8f, shoulder - r * 0.2f), Size(r * 1.6f, hip - shoulder + r * 0.45f), CornerRadius(r * 0.45f))

    val head = Offset(middle, shoulder - r * (1.12f - body.sink))
    drawRoundRect(child.skin, Offset(middle - r * 0.22f, head.y), Size(r * 0.44f, shoulder - head.y + r * 0.05f), CornerRadius(r * 0.1f))
    for (side in listOf(-1f, 1f)) drawCircle(child.skin, r * 0.18f, head + Offset(side * r * 0.88f, r * 0.08f))
    drawCircle(child.hair, r * 0.9f, head)
    // A bowed head hides most of the kippah, and only its edge is seen.
    val cap = if (body == Stance.DROOPS) 0.34f else 0.72f
    drawOval(child.cap, head + Offset(-r * 0.56f, -r * 0.92f), Size(r * 1.12f, r * cap))
    drawOval(Color.Black.copy(alpha = 0.18f), head + Offset(-r * 0.56f, -r * 0.92f), Size(r * 1.12f, r * cap), style = Stroke(r * 0.03f))

    for (side in listOf(-1f, 1f)) {
        val from = Offset(middle + side * r * 0.66f, shoulder + r * 0.08f)
        val shake = if (body == Stance.STAMPS) sin(time * 24f) * 0.03f else 0f
        fun at(point: Offset) = from + Offset(side * r * point.x, r * (point.y + shake))
        limb(child.shirt, 0.4f, listOf(from, at(body.elbow)))
        limb(child.skin, 0.3f, listOf(at(body.elbow), at(body.hand)))
        drawCircle(child.skin, r * if (body == Stance.STAMPS) 0.26f else 0.21f, at(body.hand))
    }
    if (body == Stance.HIDES) for (side in listOf(-1f, 1f)) for (step in 0..1)
        limb(Color(0xFF7F9BB0), 0.07f, listOf(Offset(middle + side * r * (1.75f + step * 0.3f), head.y - r * 0.3f), Offset(middle + side * r * (1.85f + step * 0.3f), head.y), Offset(middle + side * r * (1.75f + step * 0.3f), head.y + r * 0.3f)))
}
