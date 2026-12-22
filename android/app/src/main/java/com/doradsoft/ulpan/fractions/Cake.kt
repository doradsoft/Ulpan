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
internal fun Cake(
    fraction: Fraction,
    modifier: Modifier,
    startAngle: Float = -90f,
    flavor: Int = 0,
    filledSlots: Set<Int>? = null,
) {
    Canvas(modifier) {
        val scale = size.minDimension / 210f
        withTransform({
            translate(center.x, center.y - 4f * scale)
            scale(scale, scale, Offset.Zero)
        }) {
            drawPlate()
            drawSlices(fraction, startAngle, flavor, filledSlots)
        }
    }
}

internal data class CakeFlavor(val crust: Color, val edge: Color, val highlight: Color, val icing: Brush)

internal val cakeFlavors = listOf(
    CakeFlavor(
        Color(0xFF572B22), Color(0xFFE89D51), Color(0xFFEEAB72),
        Brush.radialGradient(listOf(Color(0xFFCE7850), Color(0xFF974425), Color(0xFF73311F)),
            center = Offset(-34f, -46f), radius = 126f),
    ),
    CakeFlavor(
        Color(0xFF6B223C), Color(0xFFF29AB4), Color(0xFFFFC1D3),
        Brush.radialGradient(listOf(Color(0xFFE66A94), Color(0xFFB53B67), Color(0xFF832347)),
            center = Offset(-34f, -46f), radius = 126f),
    ),
    CakeFlavor(
        Color(0xFF3E5929), Color(0xFFBBD786), Color(0xFFDDF0B5),
        Brush.radialGradient(listOf(Color(0xFF9EC96B), Color(0xFF6D9B3E), Color(0xFF4B7028)),
            center = Offset(-34f, -46f), radius = 126f),
    ),
    CakeFlavor(
        Color(0xFF764518), Color(0xFFF4C572), Color(0xFFFFE1A8),
        Brush.radialGradient(listOf(Color(0xFFF4BE5C), Color(0xFFD08928), Color(0xFF9A5C17)),
            center = Offset(-34f, -46f), radius = 126f),
    ),
)

private val china = Color(0xFFE9F6F5)
private val crust = Color(0xFF572B22)
private val cream = Color(0xFFFFF3CE)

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

internal fun DrawScope.drawCakeSection(start: Float, sweep: Float, flavor: Int = 0) {
    val style = cakeFlavors[flavor.mod(cakeFlavors.size)]
    // Sponge, filling and icing, all with exactly the same angle.
    fun layer(depth: Float, color: Color) {
        drawArc(color, start, sweep, true, corner + Offset(0f, depth), diameter)
    }
    layer(9f, style.crust)
    layer(7f, style.edge)
    layer(5f, cream)
    layer(3f, style.crust)
    drawArc(style.icing, start, sweep, true, corner, diameter)
    drawArc(style.crust, start, sweep, true, corner, diameter, style = Stroke(2f))
    drawArc(style.highlight, start, sweep, false, Offset(-76f, -76f), Size(152f, 152f),
        style = Stroke(2.5f))
}

internal fun DrawScope.drawTopping(middle: Float) {
    drawCherry(radialPoint(middle, 56f))
    drawCircle(Color(0xFFF8CE85), 2.6f, radialPoint(middle, 32f))
}

// Count every sector, including the empty ones. Toppings sit halfway between two cuts.
private fun DrawScope.drawSlices(fraction: Fraction, start: Float, flavor: Int, filledSlots: Set<Int>?) {
    val sector = 360f / fraction.denominator
    val style = cakeFlavors[flavor.mod(cakeFlavors.size)]
    val filled = filledSlots?.takeIf { it.size == fraction.numerator } ?: (0 until fraction.numerator).toSet()
    if (filledSlots == null) {
        drawCakeSection(start, fraction.numerator * sector, flavor)
    } else {
        for (i in 0 until fraction.denominator) {
            if (i in filled) drawCakeSection(start + i * sector, sector, flavor)
        }
    }
    for (i in 0 until fraction.denominator) {
        val angle = start + i * sector
        val edge = radialPoint(angle, cakeRadius)
        val prev = (i + fraction.denominator - 1) % fraction.denominator
        if (i in filled) {
            if (prev in filled) {
                drawLine(style.crust, Offset.Zero, edge, 6f)
                drawLine(cream, Offset.Zero, edge, 3.5f)
            }
            drawTopping(angle + sector / 2f)
        } else if (prev !in filled) {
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
