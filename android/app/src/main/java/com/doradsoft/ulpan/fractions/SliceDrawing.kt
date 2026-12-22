package com.doradsoft.ulpan.fractions

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

// Physical coordinates throughout. The plate is above the tray on phones, to its left on wide screens.
internal class SliceLayout(width: Float, height: Float, val total: Int, val baseAngle: Float = -90f) {
    private val wide = width >= height
    private val side = if (wide) minOf(width * .55f, height) else minOf(height * .6f, width)
    val scale = side / 210f
    private val middle = Offset(width / 2, height / 2)
    val plate = Rect(middle - if (wide) Offset(.4f * side, 0f) else Offset(0f, .32f * side), side / 2)
    val heap = if (wide) {
        Rect(Offset(plate.right + side * .08f, middle.y - side * .45f), Size(side * .72f, side * .9f))
    } else {
        Rect(Offset(middle.x - side * .43f, plate.bottom + side * .04f), Size(side * .86f, side * .6f))
    }
    val center = plate.center - Offset(0f, 4f * scale)
    val sweep = 360f / total

    fun slotAt(point: Offset): Int? {
        val delta = point - center
        if (delta.getDistance() > cakeRadius * scale) return null
        val degrees = ((atan2(delta.y, delta.x) * 180 / PI - baseAngle) % 360 + 360) % 360
        return (degrees / sweep).toInt().coerceAtMost(total - 1)
    }
}

internal fun DrawScope.drawMold(layout: SliceLayout, cake: SliceCake, preview: Int?, flavor: Int = 0) {
    val corner = Offset(-cakeRadius, -cakeRadius)
    val diameter = Size(cakeRadius * 2, cakeRadius * 2)
    withTransform({
        translate(center.x, center.y - 4f * layout.scale)
        scale(layout.scale, layout.scale, Offset.Zero)
    }) {
        drawPlate()
        drawCircle(Color(0xFFACD2CA), cakeRadius, Offset.Zero)
        drawCircle(Color(0xFFFFF5DF), cakeRadius - 2f, Offset(0f, 2f))
        for (i in 0 until cake.total) {
            val angle = layout.baseAngle + i * layout.sweep
            if (i in cake.filled || i == preview) {
                drawCakeSection(angle, layout.sweep, flavor)
                drawTopping(angle + layout.sweep / 2)
            }
        }
        for (i in 0 until cake.total) {
            val edge = radialPoint(layout.baseAngle + i * layout.sweep, cakeRadius)
            val onCake = i in cake.filled || (i + cake.total - 1) % cake.total in cake.filled
            drawLine(if (onCake) Color(0xFF602E1B) else Color(0xFF61928A), Offset.Zero, edge, 3f)
            if (onCake) drawLine(Color(0xFFFFEABB), Offset.Zero, edge, 1.4f)
        }
        if (preview != null) {
            drawArc(Color(0xFFFFCE42), layout.baseAngle + preview * layout.sweep, layout.sweep,
                true, corner, diameter, style = Stroke(4f))
        }
    }
}

// The slice stays centered under the finger until it snaps to an empty sector.
internal fun DrawScope.drawLooseSlice(at: Offset, scale: Float, sweep: Float, flavor: Int = 0) {
    withTransform({
        translate(at.x - 40f * scale, at.y - 4f * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        drawCakeSection(-sweep / 2, sweep, flavor)
        drawTopping(0f)
    }
}

internal fun DrawScope.drawHeap(remaining: Int, sweep: Float, flavor: Int = 0) {
    val layers = minOf(3, remaining)
    if (layers == 0) return
    val span = 2 * cakeRadius * sin(sweep * PI / 360).toFloat()
    val scale = minOf(size.width / 113f, size.height / (span + 58f))
    drawOval(Color(0xFFD6AC71), Offset(size.width * .1f, size.height * .78f),
        Size(size.width * .8f, size.height * .16f))
    for (i in 0 until layers) {
        val depth = (layers - 1) / 2f - i
        drawLooseSlice(center + Offset(7f, 20f) * (scale * depth), scale, sweep, flavor)
    }
}
