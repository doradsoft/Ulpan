package com.doradsoft.ulpan.creation

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where a creation lives, as a share of the world's width and height, and its size as a share of the shorter side. */
private class Home(val x: Float, val y: Float, val size: Float)

private val homes = mapOf(
    Creation.SUN to Home(0.84f, 0.22f, 0.24f), Creation.MOON to Home(0.14f, 0.24f, 0.17f),
    Creation.TREE to Home(0.88f, 0.56f, 0.34f), Creation.WHEAT to Home(0.56f, 0.66f, 0.18f), Creation.FLOWERS to Home(0.78f, 0.9f, 0.16f),
    Creation.DOLPHIN to Home(0.12f, 0.76f, 0.2f), Creation.SHARK to Home(0.3f, 0.91f, 0.2f), Creation.WHALE to Home(0.1f, 0.93f, 0.2f),
    Creation.DOVE to Home(0.44f, 0.3f, 0.17f), Creation.OWL to Home(0.28f, 0.42f, 0.16f), Creation.PARROT to Home(0.63f, 0.4f, 0.17f),
    Creation.LION to Home(0.67f, 0.78f, 0.21f), Creation.HORSE to Home(0.9f, 0.82f, 0.21f), Creation.MONKEY to Home(0.54f, 0.86f, 0.17f),
    Creation.ADAM to Home(0.78f, 0.66f, 0.2f),
)

private fun spot(i: Int, salt: Int) = abs(sin(i * 12.9898f + salt * 78.233f) * 43758.547f) % 1f

/** [grown] says how much of each creation has appeared, from 0 to 1. A [candle] turns the scene into a quiet Shabbat. */
internal fun DrawScope.drawWorld(
    grown: (Creation) -> Float, pictures: Map<Creation, ImageBitmap>, drift: Float, candle: Float?, sunset: Float,
) {
    val w = size.width
    val h = size.height
    val unit = size.minDimension
    val light = grown(Creation.LIGHT)
    val sky = grown(Creation.SKY)
    val land = grown(Creation.LAND)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF070B1C), Color(0xFF101B3A))))
    // The light spreads from the right. The left stays night.
    if (light > 0f) {
        drawRect(Brush.horizontalGradient(0f to Color(0xFF1B2C5E), 0.3f to Color(0xFF4C6FB3), 0.62f to Color(0xFFA9DBF5), 1f to Color(0xFFFFF0B8)),
            alpha = light)
        if (sky == 0f || light < 1f) drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f * light), Color.Transparent),
            Offset(w * 0.8f, h * 0.35f), unit * 0.6f), unit * 0.6f, Offset(w * 0.8f, h * 0.35f))
    }
    if (sunset > 0f) {
        drawRect(Brush.verticalGradient(0f to Color(0xFF111936), 0.34f to Color(0xFF473472),
            0.51f to Color(0xFFD16982), 0.65f to Color(0xFFFFC172), 1f to Color(0xFF5E4976)), alpha = sunset)
        // Sink the same sun behind the waves before painting the rest of the world.
        val home = homes.getValue(Creation.SUN)
        val sun = Offset(w * (home.x - 0.52f * sunset), h * (home.y + 0.43f * sunset))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE08E), Color.Transparent), sun, unit * .26f),
            unit * .26f, sun, alpha = sunset)
        drawCreation(Creation.SUN, sun, unit * home.size, pictures, drift)
    }
    fun waves(level: Float, color: Color, alpha: Float, salt: Int, down: Boolean = true) {
        val path = Path().apply {
            moveTo(0f, if (down) h else 0f)
            for (i in 0..24) lineTo(w * i / 24f, level + sin(i * 0.8f + drift + salt) * unit * 0.014f)
            lineTo(w, if (down) h else 0f)
            close()
        }
        drawPath(path, color, alpha = alpha)
    }
    // Before the second day the water fills everything. The sky then parts the upper water from the lower.
    val lower = h * (0.1f + 0.56f * sky)
    waves(lower, Color(0xFF2F78B5), 0.55f, 0)
    waves(lower + h * 0.05f, Color(0xFF1F5F9C), 0.55f, 2)
    waves(lower + h * 0.13f, Color(0xFF174B80), 0.6f, 4)
    // Until there is light, the deep is dark.
    if (light < 1f) drawRect(Color(0xFF050816), alpha = 0.72f * (1 - light))
    if (sky > 0f) {
        waves(h * 0.09f * sky, Color(0xFF5FA9DA), 0.75f * (1 - sunset), 1, down = false)
        waves(h * 0.05f * sky, Color(0xFF3F8AC4), 0.8f * (1 - sunset), 3, down = false)
        for (i in 0 until 5) {
            val at = Offset(w * (spot(i, 1) + 0.02f * sin(drift + i)), h * (0.17f + 0.22f * spot(i, 2)))
            for ((dx, r) in listOf(-0.05f to 0.035f, 0f to 0.05f, 0.05f to 0.037f)) {
                drawCircle(Color.White, unit * r, at + Offset(unit * dx, 0f), alpha = 0.5f * sky * (1 - sunset))
            }
        }
    }
    if (land > 0f) {
        val rise = h * 0.5f * (1 - land)
        fun hill(cx: Float, cy: Float, rx: Float, ry: Float, color: Color) =
            drawOval(color, Offset(w * (cx - rx), h * (cy - ry) + rise), Size(w * rx * 2, h * ry * 2))
        hill(0.78f, 1.06f, 0.4f, 0.47f, Color(0xFFE9CD8B))
        hill(0.8f, 1.1f, 0.38f, 0.46f, Color(0xFF7DBB5C))
        hill(0.95f, 1.12f, 0.34f, 0.5f, Color(0xFF69A94C))
    }
    val stars = grown(Creation.STARS)
    if (stars > 0f) for (i in 0 until 26) {
        val at = Offset(w * 0.46f * spot(i, 5), h * (0.1f + 0.42f * spot(i, 6)))
        drawStar(at, unit * (0.007f + 0.009f * spot(i, 7)) * stars, 0.6f + 0.4f * sin(drift * 3 + i))
    }
    // Birds and fish drift, and what stands farther up is drawn first.
    for ((creation, home) in homes.entries.sortedBy { it.value.y }) {
        if (creation == Creation.SUN && sunset > 0f) continue
        val size = grown(creation)
        if (size <= 0f) continue
        val sways = creation.day == 5 && candle == null
        val at = Offset(w * home.x + if (sways) sin(drift + home.x * 9) * unit * 0.025f else 0f,
            h * home.y + if (sways) cos(drift * 2 + home.x * 9) * unit * 0.01f else 0f)
        drawCreation(creation, at, unit * home.size * size, pictures, drift)
    }
    if (sunset > 0f) drawRect(Color(0xFF24143D), alpha = .18f * sunset)
    if (candle != null) {
        drawRect(Color(0xFF2A1A4A), alpha = 0.35f)
        for (side in listOf(-1, 1)) drawCandle(Offset(w * 0.5f + side * unit * 0.13f, h * 0.62f), unit * 0.3f, candle, drift + side)
    }
}

/** Draws one creation centered at [at] inside a square with the given [side]. */
internal fun DrawScope.drawCreation(creation: Creation, at: Offset, side: Float, pictures: Map<Creation, ImageBitmap>, drift: Float) {
    if (side <= 0f) return
    val r = side / 2
    pictures[creation]?.let { picture ->
        val scale = side / maxOf(picture.width, picture.height)
        val width = picture.width * scale
        val height = picture.height * scale
        drawImage(picture, dstOffset = IntOffset((at.x - width / 2).roundToInt(), (at.y - height / 2).roundToInt()),
            dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1)), filterQuality = FilterQuality.Medium)
        return
    }
    when (creation) {
        Creation.LIGHT -> {
            drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xAAFFF1B0), Color.Transparent), at, r), r, at)
        }
        Creation.SKY -> {
            drawArc(Color(0xFF9ADCF7), 180f, 180f, true, at - Offset(r, r * 0.6f), Size(side, side * 1.2f))
            drawRect(Color(0xFF2F78B5), at + Offset(-r, r * 0.1f), Size(side, r * 0.55f))
            for ((dx, rr) in listOf(-0.35f to 0.2f, 0f to 0.28f, 0.35f to 0.2f)) drawCircle(Color.White, r * rr, at + Offset(r * dx, -r * 0.2f))
        }
        Creation.LAND -> {
            drawRoundRect(Color(0xFF2F78B5), at + Offset(-r, r * 0.15f), Size(side, r * 0.6f), cornerRadius(r * 0.2f))
            drawArc(Color(0xFFE9CD8B), 180f, 180f, true, at - Offset(r * 0.85f, r * 0.55f), Size(side * 0.85f, side * 0.85f))
            drawArc(Color(0xFF7DBB5C), 180f, 180f, true, at - Offset(r * 0.6f, r * 0.55f), Size(side * 0.6f, side * 0.6f))
        }
        Creation.SUN -> {
            for (i in 0 until 12) {
                val a = i * PI.toFloat() / 6 + drift / 12
                val way = Offset(cos(a), sin(a))
                drawLine(Color(0xFFFFB52E), at + way * r * 0.68f, at + way * r * 0.96f, side * 0.06f, StrokeCap.Round)
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3A8), Color(0xFFFFC21F)), at, r * 0.6f), r * 0.58f, at)
        }
        Creation.MOON -> {
            val full = Path().apply { addOval(Rect(at, r * 0.85f)) }
            val bite = Path().apply { addOval(Rect(at + Offset(r * 0.42f, -r * 0.15f), r * 0.72f)) }
            drawPath(Path.combine(PathOperation.Difference, full, bite), Color(0xFFFFF0C2))
        }
        Creation.STARS -> for ((dx, dy, s) in listOf(Triple(-0.35f, 0.25f, 0.4f), Triple(0.3f, -0.3f, 0.5f), Triple(0.45f, 0.45f, 0.28f))) {
            drawStar(at + Offset(r * dx, r * dy), r * s, 1f)
        }
        Creation.ADAM -> {
            // A simple figure in a robe, seen from behind as it looks out at the world.
            val robe = Path().apply {
                moveTo(at.x - r * 0.2f, at.y - r * 0.28f)
                quadraticTo(at.x - r * 0.5f, at.y + r * 0.4f, at.x - r * 0.46f, at.y + r)
                lineTo(at.x + r * 0.46f, at.y + r)
                quadraticTo(at.x + r * 0.5f, at.y + r * 0.4f, at.x + r * 0.2f, at.y - r * 0.28f)
                close()
            }
            for (way in listOf(-1, 1)) drawLine(Color(0xFFE3B083), at + Offset(way * r * 0.24f, -r * 0.1f),
                at + Offset(way * r * 0.72f, -r * 0.45f), side * 0.08f, StrokeCap.Round)
            drawPath(robe, Color(0xFFF7F1E1))
            drawPath(robe, Color(0xFFCDBB94), style = Stroke(side * 0.02f))
            drawCircle(Color(0xFF5B3A22), r * 0.3f, at + Offset(0f, -r * 0.56f))
        }
        else -> Unit
    }
}

private fun cornerRadius(radius: Float) = CornerRadius(radius)

internal fun DrawScope.drawStar(at: Offset, radius: Float, alpha: Float) {
    val star = Path().apply {
        for (i in 0 until 10) {
            val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5
            val far = if (i % 2 == 0) radius else radius * 0.45f
            val p = at + Offset(cos(a), sin(a)) * far
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(star, Color(0xFFFFE07A), alpha = alpha.coerceIn(0f, 1f))
}

private fun DrawScope.drawCandle(at: Offset, height: Float, glow: Float, drift: Float) {
    val width = height * 0.2f
    drawRoundRect(Color(0xFFC9CED8), at + Offset(-width * 0.9f, height * 0.5f), Size(width * 1.8f, height * 0.1f), cornerRadius(width * 0.2f))
    drawRoundRect(Color(0xFFFFFBEF), at + Offset(-width / 2, -height * 0.2f), Size(width, height * 0.7f), cornerRadius(width * 0.2f))
    val flame = min(1f, 0.25f + glow)
    val tip = at + Offset(sin(drift * 3) * width * 0.08f, -height * (0.24f + 0.3f * flame))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A0).copy(alpha = 0.7f * glow), Color.Transparent), at + Offset(0f, -height * 0.35f),
        height * (0.35f + 1.3f * glow)), height * (0.35f + 1.3f * glow), at + Offset(0f, -height * 0.35f))
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        quadraticTo(at.x + width * 0.75f * flame, at.y - height * 0.28f, at.x, at.y - height * 0.2f)
        quadraticTo(at.x - width * 0.75f * flame, at.y - height * 0.28f, tip.x, tip.y)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFF6C2), Color(0xFFFF9A2E)), tip.y, at.y - height * 0.2f))
}
