package com.doradsoft.ulpan.clock

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.boldTypeface
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val HOUR_TIP = .48f
private const val MINUTE_TIP = .805f

internal fun direction(angle: Float): Offset {
    val a = Math.toRadians(angle.toDouble())
    return Offset(sin(a).toFloat(), -cos(a).toFloat())
}

internal fun Offset.angle() = Math.toDegrees(atan2(x, -y).toDouble()).toFloat()

private fun ClockTime.grab(point: Offset): Hand {
    val short = (point - direction(hourAngle) * HOUR_TIP).getDistance()
    val long = (point - direction(minuteAngle) * MINUTE_TIP).getDistance()
    return if (short < long) Hand.HOUR else Hand.MINUTE
}

internal fun showClockNumerals(step: Int, hint: Boolean) = step > 5 || hint

@Composable
internal fun ClockFace(
    time: ClockTime, step: Int, setting: Boolean, hint: Boolean, guide: ClockTime?,
    modifier: Modifier, turn: (ClockTime) -> Unit,
) {
    val current by rememberUpdatedState(time)
    val update by rememberUpdatedState(turn)
    val interaction = if (!setting) Modifier else Modifier.pointerInput(step) {
        val centre = Offset(size.width / 2f, size.height / 2f)
        val radius = size.width / 2f
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            val point = (down.position - centre) / radius
            if (point.getDistance() !in .12f..1f) return@awaitEachGesture
            val start = current
            val hand = if (step == 60) Hand.HOUR else start.grab(point)
            var lastAngle = point.angle()
            var sweep = 0f
            var dragged = false
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                    .firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                val next = (change.position - centre) / radius
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) dragged = true
                if (dragged) {
                    change.consume()
                    if (next.getDistance() >= .10f) {
                        val angle = next.angle()
                        sweep += (angle - lastAngle + 540f) % 360f - 180f
                        lastAngle = angle
                        update(start.turn(sweep, hand, step))
                    }
                } else if (!change.pressed) {
                    // A tap on a numeral sets the hour. The outer tick ring sets minutes.
                    val ring = if (step == 60 || point.getDistance() < .75f) Hand.HOUR else Hand.MINUTE
                    update(start.atMark(point.angle(), ring, step))
                }
                if (!change.pressed) break
            }
        }
    }
    val bold = boldTypeface()
    val paint = remember(bold) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = bold
        }
    }
    Canvas(modifier.testTag("clock-face").semantics {
        contentDescription = if (setting) "שעון לכיוון" else "שעון מחוגים"
        stateDescription = time.digital
    }.then(interaction)) {
        val r = size.minDimension / 2
        clockRim()

        fun digit(value: String, at: Offset, scale: Float, ink: Color) {
            paint.textSize = r * scale
            paint.color = ink.toArgb()
            drawContext.canvas.nativeCanvas.drawText(value, at.x, at.y - (paint.ascent() + paint.descent()) * .5f, paint)
        }
        val showNumerals = showClockNumerals(step, hint)
        for (i in 0 until 60) {
            val vector = direction(i * 6f)
            val major = i % 5 == 0
            val quarter = i % 15 == 0
            val inner = when {
                quarter && !showNumerals -> .73f
                major -> .76f
                else -> .80f
            }
            val stroke = when {
                quarter && !showNumerals -> .030f
                major -> .023f
                else -> .009f
            }
            drawLine(if (major) MinuteColor else Color(0xFF957D60),
                center + vector * (r * inner),
                center + vector * (r * .835f), r * stroke, StrokeCap.Round)
            if (major) {
                if (showNumerals) {
                    digit((if (i == 0) 12 else i / 5).toString(), center + vector * (.626f*r),
                        if (quarter) .205f else .175f, HourColor)
                }
                if (hint && step < 60) {
                    val mark = center + vector * (.909f*r)
                    drawCircle(MinuteColor, .079f*r, mark)
                    digit(i.toString().padStart(2, '0'), mark, .093f, Color.White)
                }
            }
        }
        if (guide != null) {
            fun ghost(angle: Float, length: Float, ink: Color) {
                val tip = center + direction(angle) * (r * length)
                drawLine(ink.copy(alpha = .68f), center, tip, r * .034f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * .044f, r * .036f)))
                drawCircle(ink, .05f*r, tip, style = Stroke(.018f*r))
            }
            ghost(guide.hourAngle, HOUR_TIP, HourColor)
            if (step < 60) ghost(guide.minuteAngle, MINUTE_TIP, MinuteColor)
        }
        hand(time.hourAngle, HOUR_TIP, .047f, HourColor, Color(0xFF2CB5A1))
        hand(time.minuteAngle, MINUTE_TIP, .027f, MinuteColor, Color(0xFFFF9842))
        clockPin()
    }
}

internal fun DrawScope.clockRim() {
    val r = size.minDimension / 2
    drawCircle(Color(0x220C3D37), .97f*r, center + Offset(0f, .03f*r))
    drawCircle(Ink, .978f*r)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF61BCAC), Color(0xFF217D71), HourColor)), .963f*r)
    drawCircle(Color(0xFFFFD178), .90f*r)
    drawCircle(Color(0xFFA96626), .87f*r)
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFFFF9EB), Color(0xFFFFEBCA))), .86f*r)
}

internal fun DrawScope.clockPin() {
    val r = size.minDimension / 2
    drawCircle(Ink, r * .084f)
    drawCircle(Color(0xFFFFD178), r * .065f)
    drawCircle(Ink, r * .032f)
}

internal fun DrawScope.hand(angle: Float, length: Float, halfWidth: Float, ink: Color, highlight: Color) {
    val r = size.minDimension / 2
    val w = halfWidth * r
    val tip = center.y - length * r
    val x = center.x
    rotate(angle) {
        val blade = Path().apply {
            moveTo(x, tip)
            lineTo(x + 1.55f*w, tip + .095f*r)
            lineTo(x + .76f*w, tip + .095f*r)
            lineTo(x + w, center.y + .11f*r)
            quadraticTo(x, center.y + .165f*r, x - w, center.y + .11f*r)
            lineTo(x - .76f*w, tip + .095f*r)
            lineTo(x - 1.55f*w, tip + .095f*r)
            close()
        }
        drawPath(blade, Color.White, style = Stroke(.013f*r, join = StrokeJoin.Round))
        drawPath(blade, ink)
        drawLine(highlight, Offset(x - .3f*w, center.y - .07f*r), Offset(x - .25f*w, tip + .103f*r),
            w * .42f, StrokeCap.Round)
    }
}
