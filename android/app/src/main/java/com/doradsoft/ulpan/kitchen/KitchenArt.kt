package com.doradsoft.ulpan.kitchen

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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** A tiled wall over a marble counter. Keep all drawings in sync with SwiftUI. */
internal fun DrawScope.kitchen(counter: Float) {
    drawRect(Color(0xFFEAF5F2))
    val tile = size.minDimension / 6
    var y = counter
    while (y > -tile) {
        y -= tile
        drawLine(Color(0xFFCFE5DF), Offset(0f, y), Offset(size.width, y), tile * 0.03f)
    }
    var x = tile / 2
    while (x < size.width) {
        drawLine(Color(0xFFCFE5DF), Offset(x, 0f), Offset(x, counter), tile * 0.03f)
        x += tile
    }
    drawRect(Color(0xFFD8CFC4), Offset(0f, counter), Size(size.width, size.height - counter))
    drawRect(Color(0xFFF4EEE6), Offset(0f, counter), Size(size.width, (size.height - counter) * 0.3f))
}

/** The inside of the cup, a little narrower at the bottom. */
private fun glass(area: Rect) = Path().apply {
    val slope = area.width * 0.06f
    moveTo(area.left, area.top)
    lineTo(area.right, area.top)
    lineTo(area.right - slope, area.bottom)
    lineTo(area.left + slope, area.bottom)
    close()
}

/** A clear cup. When it is held at a [tilt] in degrees, its liquid stays level. [level] is from 0 to 1, and [labels] name some of the [marks]. [flow] is the time while something is poured. */
internal fun DrawScope.cup(
    area: Rect, level: Float, liquid: Color, marks: Int, labels: Map<Int, String>, line: Int?, lit: Boolean, wave: Float,
    text: TextMeasurer, style: TextStyle, tilt: Float = 0f,
) {
    val slope = tan(-tilt * PI.toFloat() / 180)
    val shape = glass(area)
    val room = area.height * FULL
    fun height(share: Float) = area.bottom - room * share
    drawArc(Color(0xFF9FC3CF), -80f, 160f, false, Offset(area.right - area.width * 0.17f, area.top + area.height * 0.2f),
        Size(area.width * 0.36f, area.height * 0.5f), style = Stroke(area.width * 0.055f))
    drawPath(shape, Color(0xCCF4FCFF))
    if (level > 0) clipPath(shape) {
        val top = height(level)
        val swell = area.height * 0.012f
        val surface = Path().apply {
            moveTo(area.left, area.bottom)
            lineTo(area.left, top - area.width * 0.5f * slope)
            for (i in 0..12) lineTo(area.left + area.width * i / 12, top + area.width * (i / 12f - 0.5f) * slope + sin(wave * 9f + i * 0.9f) * swell * (if (wave == 0f) 0f else 1f))
            lineTo(area.right, area.bottom)
            close()
        }
        drawPath(surface, liquid)
        if (tilt == 0f) drawRect(Color.White.copy(alpha = 0.25f), Offset(area.left, top), Size(area.width, swell * 2))
    }
    for (mark in 1..marks) {
        val label = labels[mark]
        val y = height(mark / marks.toFloat())
        val long = if (label != null) 0.24f else 0.14f
        drawLine(Color(0xFF35606E), Offset(area.left + area.width * 0.07f, y), Offset(area.left + area.width * (0.07f + long), y), area.height * 0.009f)
        if (label != null) {
            val drawn = text.measure(label, style)
            drawText(drawn, topLeft = Offset(area.left + area.width * 0.35f, y - drawn.size.height / 2f))
        }
    }
    if (line != null) {
        val y = height(line / marks.toFloat())
        drawLine(Color(0xFFE0562C), Offset(area.left - area.width * 0.05f, y), Offset(area.right + area.width * 0.02f, y), area.height * 0.018f)
        val nose = Path().apply {
            moveTo(area.left - area.width * 0.03f, y)
            lineTo(area.left - area.width * 0.16f, y - area.height * 0.045f)
            lineTo(area.left - area.width * 0.16f, y + area.height * 0.045f)
            close()
        }
        drawPath(nose, Color(0xFFE0562C))
    }
    drawPath(shape, if (lit) Color(0xFFFFB92E) else Color(0xFF8DB4C1), style = Stroke(area.width * (if (lit) 0.035f else 0.022f)))
}

/** The jug turns on its [lip] by [tip], from 0 to 1, and its liquid runs down to [surface] with the [stream] from 0 to 1. */
internal fun DrawScope.jug(lip: Offset, side: Float, liquid: Color, tip: Float, stream: Float, surface: Float) {
    if (stream > 0) drawLine(liquid, lip + Offset(0f, side * 0.02f), Offset(lip.x, surface), side * (0.03f + 0.08f * stream), StrokeCap.Round)
    rotate(-8f - JUG_TURN * tip, lip) {
        val body = Path().apply {
            moveTo(lip.x, lip.y)
            lineTo(lip.x + side * 0.14f, lip.y + side * 0.1f)
            lineTo(lip.x + side * 0.08f, lip.y + side * 0.8f)
            lineTo(lip.x + side * 0.72f, lip.y + side * 0.8f)
            lineTo(lip.x + side * 0.66f, lip.y)
            close()
        }
        drawArc(Color(0xFF4A7FB5), -80f, 160f, false, lip + Offset(side * 0.5f, side * 0.16f), Size(side * 0.36f, side * 0.46f), style = Stroke(side * 0.07f))
        drawPath(body, Color(0xFF6FA3D8))
        drawPath(Path().apply {
            moveTo(lip.x + side * 0.12f, lip.y + side * 0.36f)
            lineTo(lip.x + side * 0.69f, lip.y + side * 0.36f)
            lineTo(lip.x + side * 0.7f, lip.y + side * 0.5f)
            lineTo(lip.x + side * 0.11f, lip.y + side * 0.5f)
            close()
        }, Color.White.copy(alpha = 0.55f))
    }
}

/** What the cup is emptied into, with the middle of its rim at [rim]. */
internal fun DrawScope.basin(rim: Offset, wide: Float) {
    drawPath(Path().apply {
        moveTo(rim.x - wide / 2, rim.y)
        lineTo(rim.x + wide / 2, rim.y)
        cubicTo(rim.x + wide * 0.42f, rim.y + wide * 0.34f, rim.x - wide * 0.42f, rim.y + wide * 0.34f, rim.x - wide / 2, rim.y)
        close()
    }, Color(0xFFC3CCD5))
    drawOval(Color(0xFF6B7783), rim - Offset(wide / 2, wide * 0.07f), Size(wide, wide * 0.14f))
}

/** A kitchen scale with a bowl on it. [shown] is what the needle tells and [heap] how full the bowl is, from 0 to 1. */
internal fun DrawScope.scale(area: Rect, shown: Float, heap: Float, powder: Color, text: TextMeasurer, style: TextStyle) {
    val w = area.width
    val h = area.height
    fun at(x: Float, y: Float) = area.topLeft + Offset(w * x, h * y)
    drawOval(Color(0x33402A10), at(0.12f, 0.95f), Size(w * 0.76f, h * 0.06f))
    // The bowl and what is in it.
    if (heap > 0) drawPath(Path().apply {
        val a = at(0.24f, 0.13f)
        val top = at(0.5f, 0.12f - 0.24f * heap)
        val b = at(0.76f, 0.13f)
        moveTo(a.x, a.y)
        quadraticTo(top.x - w * 0.13f, top.y, top.x, top.y)
        quadraticTo(top.x + w * 0.13f, top.y, b.x, b.y)
        close()
    }, powder)
    drawPath(Path().apply {
        val a = at(0.17f, 0.12f)
        val b = at(0.83f, 0.12f)
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        cubicTo(b.x - w * 0.04f, b.y + h * 0.16f, b.x - w * 0.16f, b.y + h * 0.19f, at(0.6f, 0f).x, at(0f, 0.31f).y)
        lineTo(at(0.4f, 0f).x, at(0f, 0.31f).y)
        cubicTo(a.x + w * 0.16f, a.y + h * 0.19f, a.x + w * 0.04f, a.y + h * 0.16f, a.x, a.y)
        close()
    }, Color(0xFF58A7C9))
    drawRoundRect(Color(0xFF8A96A3), at(0.22f, 0.31f), Size(w * 0.56f, h * 0.045f), CornerRadius(h * 0.02f))
    drawPath(Path().apply {
        val points = listOf(at(0.3f, 0.35f), at(0.7f, 0.35f), at(0.9f, 0.97f), at(0.1f, 0.97f))
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    }, Color(0xFFD9534A))
    val center = at(0.5f, 0.665f)
    val radius = minOf(w * 0.3f, h * 0.285f)
    drawCircle(Color(0xFFFFFDF6), radius, center)
    drawCircle(Color(0xFF7C2A25), radius, center, style = Stroke(radius * 0.05f))
    for (mark in 0 until SCALE / 50) {
        val angle = angle(mark * 50f)
        val way = Offset(cos(angle), sin(angle))
        val big = mark % 2 == 0
        drawLine(Color(0xFF39434E), center + way * radius * 0.93f, center + way * radius * (if (big) 0.8f else 0.86f), radius * (if (big) 0.035f else 0.02f))
        if (big) {
            val label = text.measure("${mark * 50}", style)
            drawText(label, topLeft = center + way * radius * 0.62f - Offset(label.size.width / 2f, label.size.height / 2f))
        }
    }
    val angle = angle(shown)
    val way = Offset(cos(angle), sin(angle))
    drawLine(Color(0xFFE0562C), center - way * radius * 0.14f, center + way * radius * 0.88f, radius * 0.045f, StrokeCap.Round)
    drawCircle(Color(0xFF39434E), radius * 0.08f, center)
}

/** The needle stands up at zero and goes round once for the whole [SCALE]. */
private fun angle(grams: Float) = (grams / SCALE * 2 * PI - PI / 2).toFloat()

/** A heaped scoop. */
internal fun DrawScope.scoop(share: Float, powder: Color) {
    val w = size.width * share
    val h = size.height * share
    val x = (size.width - w) / 2
    val y = (size.height - h) / 2
    drawLine(Color(0xFF8A96A3), Offset(x + w * 0.6f, y + h * 0.55f), Offset(x + w * 0.98f, y + h * 0.4f), h * 0.1f, StrokeCap.Round)
    drawOval(powder, Offset(x + w * 0.06f, y + h * 0.18f), Size(w * 0.56f, h * 0.6f))
    drawArc(Color(0xFFAAB5C0), 0f, 180f, true, Offset(x, y + h * 0.1f), Size(w * 0.68f, h * 0.8f))
}

/** How much of the glass is below the highest mark. */
internal const val FULL = 0.88f
/** The dial goes round once for a kilogram. */
internal const val SCALE = 1000

/** A whisk that leans by [angle], in degrees. */
internal fun DrawScope.whisk(at: Offset, tall: Float, angle: Float) = rotate(angle, at) {
    drawLine(Color(0xFFB57A48), at + Offset(0f, -tall / 2), at, tall * 0.1f, StrokeCap.Round)
    for (part in listOf(0.18f, 0.36f)) drawOval(Color(0xFF8A96A3), at + Offset(-tall * part / 2, -tall * 0.04f), Size(tall * part, tall * 0.5f), style = Stroke(tall * 0.03f))
}

/** A bowl where every spoon stays a heap of its own, until the whisk goes round and there is a dough. The last heap falls by [drop]. */
internal fun DrawScope.spoonBowl(count: Int, drop: Float, turn: Float, powder: Color) {
    val wide = minOf(size.width * 0.86f, size.height * 1.05f)
    val rim = Offset(size.width / 2, size.height * 0.56f)
    drawArc(Color(0xFF3F8FB5), 0f, 180f, true, rim - Offset(wide / 2, wide * 0.36f), Size(wide, wide * 0.72f))
    drawOval(Color(0xFF2F6F8F), rim - Offset(wide / 2, wide * 0.17f), Size(wide, wide * 0.34f))
    drawOval(Color(0xFFDCEFF6), rim - Offset(wide * 0.46f, wide * 0.145f), Size(wide * 0.92f, wide * 0.29f))
    val r = wide * 0.085f
    if (turn < 1) for (i in 0 until count) {
        val column = i % 4
        val at = rim + Offset(wide * (column - 1.5f) * 0.2f, wide * if (i < 4) -0.035f else 0.075f)
        val high = if (i == count - 1) (1 - drop) * size.height * 0.4f else 0f
        for ((color, grow) in listOf(Color(0xFFB9A98C) to 1.12f, powder to 1f)) {
            val wing = r * grow
            drawArc(color, 180f, 180f, true, at - Offset(wing, wing + high), Size(wing * 2, wing * 2), alpha = 1 - turn)
            drawArc(color, 0f, 180f, true, at - Offset(wing, wing * 0.3f + high), Size(wing * 2, wing * 0.6f), alpha = 1 - turn)
        }
    }
    if (turn > 0) {
        drawOval(Color(0xFFF1D9A6), rim - Offset(wide * 0.4f, wide * 0.115f), Size(wide * 0.8f, wide * 0.23f), alpha = turn)
        val way = turn * 6 * PI.toFloat()
        whisk(rim + Offset(kotlin.math.cos(way) * wide * 0.2f, sin(way) * wide * 0.05f - wide * 0.12f), wide * 0.5f, 14f)
    }
}

/** How far a jug turns until it is empty, in degrees. */
internal const val JUG_TURN = 62f
