package com.doradsoft.ulpan.washing

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.sin

internal const val BOARD_WIDTH = 400f
internal const val BOARD_HEIGHT = 440f
internal val CUP_HOME = Offset(200f, 74f)

private fun path(data: String) = PathParser().parsePathString(data).toPath()
private val drop by lazy { path("M0-10C3-4 7-1 7 4A7 7 0 0 1-7 4C-7-1-3-4 0-10Z") }
private val sparkles by lazy {
    path("M-52 200l4 10 10 4-10 4-4 10-4-10-10-4 10-4ZM50 176l5 12 12 5-12 5-5 12-5-12-12-5 12-5ZM44 330l4 9 9 4-9 4-4 9-4-9-9-4 9-4Z")
}
private val hills by lazy { path("M25 80Q61 66 97 80V97H25Z") }
private val streaks by lazy { listOf("M0 200Q-24 214-25 352", "M0 200V358", "M0 200Q24 214 25 352").map(::path) }
private val spout by lazy { path("M0 112V214") }

/** Base x, tip x and tip y of each finger, from the little finger to the index finger. */
private val fingers = listOf(Triple(-28f, -36f, 218f), Triple(-10f, -13f, 191f), Triple(9f, 10f, 184f), Triple(27f, 33f, 199f))
private val wet = listOf(Offset(-14f, 268f), Offset(16f, 296f), Offset(-4f, 232f))
private val blue = Color(0xFF2F9FDB)
private val waterBlue = Color(0xFF5FB9E6)

/** The whole board, in units of 400 by 440. The drawings match the website and SwiftUI. */
internal fun DrawScope.washing(
    look: Look, poured: Int, glow: Hand?, pulse: Float, stream: Pour?, water: Float, spilled: Int, spill: Float,
    cup: Offset, turn: Float, picture: ImageBitmap, solved: Boolean,
) = scale(size.width / BOARD_WIDTH, Offset.Zero) {
    room(look)
    for (hand in Hand.entries) {
        val count = hand.washed(poured)
        val shake = if (stream?.missed == true && stream.hand == hand) sin(water * 4 * PI.toFloat()) * 9 * (1 - water) else 0f
        translate(hand.middle + shake, 0f) {
            scale(if (hand == Hand.RIGHT) -1f else 1f, 1f, Offset.Zero) { hand(look, if (glow == hand) pulse else 0f) }
            if (solved) drawPath(sparkles, Color(0xFFFFC23C), pulse)
            else for (at in wet.take(count)) translate(at.x, at.y) {
                drawPath(drop, waterBlue)
                drawPath(drop, Color.White, style = Stroke(1.5f))
            }
            box(-46f, 396f, 92f, 36f, 18f, Color.White)
            repeat(3) { i ->
                val full = i < count
                translate((i - 1) * 27f, 415f) {
                    scale(1.25f, Offset.Zero) {
                        drawPath(drop, if (full) blue else Color(0xFFE8EFF1))
                        drawPath(drop, if (full) Color(0xFF17719F) else Color(0xFFB5C6CC), style = Stroke(1.6f))
                    }
                }
            }
            if (spill < 1) repeat(hand.washed(spilled)) { i ->
                translate((i - 1) * 27f, 415f + 70 * spill * spill) { drawPath(drop, blue, 1 - spill * spill) }
            }
        }
    }
    if (stream != null) translate(stream.hand.middle, 0f) {
        run(spout, 17f, (water * POUR_MILLIS - 100) / 520)
        for (streak in streaks) run(streak, 13f, (water * POUR_MILLIS - 220) / 420)
    }
    withTransform({
        translate(cup.x, cup.y)
        rotate(turn, Offset.Zero)
    }) { drawImage(picture, dstOffset = IntOffset(-47, -43), dstSize = IntSize(94, 86)) }
}

/** Water that enters at the beginning of a [way] and leaves at its end. */
private fun DrawScope.run(way: Path, wide: Float, time: Float) {
    if (time <= 0f || time >= 1f) return
    val measure = PathMeasure().apply { setPath(way, false) }
    val part = Path()
    measure.getSegment(measure.length * (time * 2 - 1).coerceAtLeast(0f), measure.length * (time * 2).coerceAtMost(1f), part, true)
    drawPath(part, waterBlue, 0.85f, Stroke(wide, cap = StrokeCap.Round))
}

private fun DrawScope.box(x: Float, y: Float, width: Float, height: Float, round: Float, color: Color) =
    drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(round))

private fun DrawScope.oval(y: Float, rx: Float, ry: Float, color: Color) = drawOval(color, Offset(200 - rx, y - ry), Size(rx * 2, ry * 2))

private fun DrawScope.room(look: Look) {
    drawRect(look.wall, size = Size(BOARD_WIDTH, BOARD_HEIGHT))
    val grout = Color.White.copy(alpha = 0.6f)
    for (y in listOf(60f, 120f, 180f)) drawLine(grout, Offset(0f, y), Offset(400f, y), 3f)
    for (x in listOf(50f, 125f, 200f, 275f, 350f)) drawLine(grout, Offset(x, 0f), Offset(x, 240f), 3f)
    // It is morning.
    box(18f, 16f, 86f, 88f, 10f, Color.White)
    box(25f, 23f, 72f, 74f, 5f, Color(0xFFBFE5FA))
    drawCircle(Color(0xFFFFC94A), 17f, Offset(61f, 78f))
    drawPath(hills, Color(0xFF8CC06B))
    drawLine(Color.White, Offset(61f, 23f), Offset(61f, 97f), 4f)
    drawLine(Color.White, Offset(25f, 58f), Offset(97f, 58f), 4f)
    drawLine(Color(0xFF9B7A52), Offset(296f, 26f), Offset(388f, 26f), 7f, StrokeCap.Round)
    box(310f, 22f, 64f, 86f, 6f, Color.White)
    for (y in listOf(82f, 92f)) drawLine(look.sleeve, Offset(310f, y), Offset(374f, y), 5f)
    drawRect(Color(0xFFD9B98C), Offset(0f, 236f), Size(400f, 204f))
    drawRect(Color(0xFFC39F6E), Offset(0f, 236f), Size(400f, 8f))
    oval(306f, 194f, 112f, Color(0xFFA9BFC6))
    oval(300f, 194f, 112f, Color.White)
    oval(304f, 172f, 93f, Color(0xFFD5ECF5))
    oval(322f, 140f, 62f, Color(0xFFBFE2F1))
    oval(318f, 11f, 11f, Color(0xFF8FA9B3))
    oval(318f, 6f, 6f, Color(0xFF5F7A85))
}

/** The back of a left hand, with its thumb on the right. A right hand is its mirror image. */
private fun DrawScope.hand(look: Look, glow: Float) {
    fun shape(color: Color, extra: Float) {
        for ((base, x, y) in fingers) drawLine(color, Offset(base, 268f), Offset(x, y), 18 + extra, StrokeCap.Round)
        drawLine(color, Offset(22f, 322f), Offset(60f, 272f), 20 + extra, StrokeCap.Round)
        box(-37 - extra / 2, 254 - extra / 2, 74 + extra, 82 + extra, 24 + extra / 2, color)
        drawLine(color, Offset(0f, 320f), Offset(0f, 390f), 50 + extra)
    }
    // Translucent parts would show where they overlap, so the glow changes its color instead.
    if (glow > 0) shape(lerp(Color(0xFFFFE3A8), Color(0xFFFFB52E), glow), 20f)
    shape(look.edge, 5f)
    shape(look.skin, 0f)
    val nail = Color.White.copy(alpha = 0.6f)
    for ((_, x, y) in fingers) drawOval(nail, Offset(x - 5, y - 6), Size(10f, 12f))
    rotate(38f, Offset(59f, 273f)) { drawOval(nail, Offset(54f, 266.5f), Size(10f, 13f)) }
    box(-52f, 376f, 104f, 80f, 14f, look.sleeve)
    box(-52f, 376f, 104f, 13f, 6.5f, Color.White.copy(alpha = 0.45f))
}
