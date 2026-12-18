package com.doradsoft.ulpan.fractions

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun Cake(fraction: Fraction, modifier: Modifier) {
    Canvas(modifier) {
        val scale = size.minDimension / 210f
        withTransform({
            translate(center.x, center.y - 4f * scale)
            scale(scale, scale, Offset.Zero)
        }) {
            drawPlate()
            drawSlices(fraction)
        }
    }
}

private val china = Color(0xFFE9F6F5)
private val crust = Color(0xFF572B22)
private val cream = Color(0xFFFFF3CE)
private val icing = Brush.radialGradient(
    listOf(Color(0xFFCE7850), Color(0xFF974425), Color(0xFF73311F)),
    center = Offset(-34f, -46f), radius = 126f,
)

internal fun DrawScope.drawPlate() {
    drawCircle(Color(0x254B4039), 100f, Offset(2f, 8f))
    drawCircle(Color(0xFF78AFA7), 99f, Offset(0f, 4f))
    drawCircle(china, 99f, Offset.Zero)
    drawCircle(Color(0xFF77AFA6), 97f, Offset.Zero, style = Stroke(2f))
    drawCircle(Color.White, 92f, Offset.Zero, style = Stroke(5f))
    drawCircle(Color(0xFFA6CBC7), 83f, Offset.Zero)
    drawCircle(china, 81f, Offset(0f, 1f))
}

internal const val cakeRadius = 80f
private val diameter = Size(cakeRadius * 2, cakeRadius * 2)
private val corner = Offset(-cakeRadius, -cakeRadius)

internal fun DrawScope.drawCakeSection(start: Float, sweep: Float) {
    // Sponge, filling and chocolate icing, all with exactly the same angle.
    fun layer(depth: Float, color: Color) {
        drawArc(color, start, sweep, true, corner + Offset(0f, depth), diameter)
    }
    layer(9f, crust)
    layer(7f, Color(0xFFE89D51))
    layer(5f, cream)
    layer(3f, crust)
    drawArc(icing, start, sweep, true, corner, diameter)
    drawArc(crust, start, sweep, true, corner, diameter, style = Stroke(2f))
    drawArc(Color(0xFFEEAB72), start, sweep, false, Offset(-76f, -76f), Size(152f, 152f),
        style = Stroke(2.5f))
}

internal fun DrawScope.drawTopping(middle: Float) {
    drawCherry(radialPoint(middle, 56f))
    drawCircle(Color(0xFFF8CE85), 2.6f, radialPoint(middle, 32f))
}

// Count every sector, including the empty ones. Toppings sit halfway between two cuts.
private fun DrawScope.drawSlices(fraction: Fraction) {
    val sector = 360f / fraction.denominator
    val start = -90f
    drawCakeSection(start, fraction.numerator * sector)
    for (i in 0 until fraction.denominator) {
        val angle = start + i * sector
        val edge = radialPoint(angle, cakeRadius)
        if (i < fraction.numerator) {
            if (i > 0) {
                drawLine(crust, Offset.Zero, edge, 6f)
                drawLine(cream, Offset.Zero, edge, 3.5f)
            }
            drawTopping(angle + sector / 2f)
        } else if (i > fraction.numerator) {
            drawLine(Color(0xFF659B98), Offset.Zero, edge, 3f)
        }
    }
}

internal fun radialPoint(angle: Float, distance: Float): Offset {
    val radians = angle * PI / 180.0
    return Offset(cos(radians).toFloat(), sin(radians).toFloat()) * distance
}

private fun DrawScope.drawCherry(center: Offset) {
    drawCircle(Color(0x62401411), 14f, center + Offset(1f, 3f))
    for (i in 0 until 6) {
        drawCircle(cream, 7f, center + radialPoint(i * 60f, 8f))
    }
    drawCircle(Color.White, 12f, center + Offset(-1f, -1f))
    drawCircle(Color(0xFF961F31), 9f, center)
    drawCircle(Color(0xFFEB3946), 7.5f, center + Offset(-1f, -1f))
    drawCircle(Color(0xFFFFD2AC), 2.8f, center + Offset(-3f, -3f))
}
