package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs

private val enamel = listOf(
    Color(0xFFF23F39), Color(0xFF38A8F2), Color(0xFFFFBC32), Color(0xFF46C38D),
    Color(0xFFAF8FEC), Color(0xFF56D3D3), Color(0xFFF08CB6), Color(0xFFEE8D37),
    Color(0xFF8ACE62), Color(0xFF829EE8), Color(0xFFE1EBF1), Color(0xFFF0CF52), Color(0xFFA58AE1),
)
private val gold = Color(0xFFFFD455)
private val night = Color(0xFF142739)

internal fun DrawScope.parkingArrow(from: Offset, to: Offset, stroke: Float, ink: Color) {
    val axis = (to - from) / (to - from).getDistance()
    val across = Offset(-axis.y, axis.x)
    drawLine(ink, from, to, stroke, StrokeCap.Round)
    val arm = (to - from).getDistance().coerceAtMost(5 * stroke) * .44f
    for (sign in listOf(-1f, 1f)) {
        drawLine(ink, to - (axis + across * sign) * arm, to, stroke, StrokeCap.Round)
    }
}

internal fun DrawScope.drawParking(layout: ParkingLayout, round: ParkingRound, drag: ParkingDrag?, solved: Boolean) {
    val u = layout.unit
    val lot = round.lot
    val state = round.state
    val guide = round.guide
    val rim = layout.spaces.inflate(.15f * u)
    val corner = CornerRadius(.24f * u)
    drawRoundRect(Color(0xFF24534D), rim.topLeft + Offset(0f, .05f * u), rim.size, corner)
    drawRoundRect(Color(0xFF5B9182), rim.topLeft, rim.size, corner)
    drawRoundRect(Color(0xFF334856), layout.origin, layout.spaces.size, CornerRadius(.12f * u))
    for (row in 0..5) for (col in 0..5) {
        val p = layout.origin + Offset(col + .025f, row + .025f) * u
        val fill = when {
            row == 2 -> Color(0xFF637070)
            (row + col) % 2 == 0 -> Color(0xFF4D6373)
            else -> Color(0xFF495E6C)
        }
        drawRoundRect(fill, p, Size(.95f * u, .95f * u), CornerRadius(.07f * u))
        if (row == 2) drawLine(gold.copy(alpha = .68f), p + Offset(.29f, .48f) * u,
            p + Offset(.66f, .48f) * u, .055f * u, StrokeCap.Round)
    }
    val exit = layout.origin + Offset(6.48f, 2.5f) * u
    drawRoundRect(if (solved) Color(0xFF37AB76) else gold, exit - Offset(.54f, .47f) * u,
        Size(1.04f * u, .94f * u), CornerRadius(.12f * u))
    parkingArrow(exit - Offset(.29f * u, 0f), exit + Offset(.24f * u, 0f), .095f * u,
        if (solved) Color.White else night)

    for ((id, car) in lot.cars.withIndex()) {
        val along = lot.coordinate(state, id) + if (drag?.id == id) drag.distance else 0f
        val bounds = layout.rect(car, along)
        val ring = when {
            solved && id == 0 -> Color(0xFFA8F5CB)
            !solved && id == (guide?.id ?: round.selected) -> if (guide == null) Color.White else gold
            else -> null
        }
        if (ring != null) {
            val edge = bounds.deflate(.028f * u)
            drawRoundRect(ring, edge.topLeft, edge.size, CornerRadius(.21f * u), style = Stroke(.05f * u))
        }
        rotate(if (car.vertical) 90f else 0f, bounds.center) {
            val origin = bounds.center - Offset(car.length * .5f, .5f) * u
            translate(origin.x, origin.y) {
                drawCar(id, car.length, u)
            }
        }
    }
    if (guide != null && drag == null && !solved) {
        val car = lot.cars[guide.id]
        val center = layout.rect(car, lot.coordinate(state, guide.id).toFloat()).center
        val axis = if (car.vertical) Offset(0f, 1f) else Offset(1f, 0f)
        val direction = axis * (if (guide.delta > 0) u else -u)
        val from = center + direction * (car.length * .5f - .5f)
        val target = from + direction * abs(guide.delta).toFloat()
        drawCircle(night, .15f * u, from)
        parkingArrow(from, target, .19f * u, night)
        parkingArrow(from, target, .11f * u, gold)
    }
}

/** Draw in car-local coordinates, with the bonnet facing right and rotated for vertical lanes. */
private fun DrawScope.drawCar(id: Int, length: Int, unit: Float) {
    val paint = if (id == 0) enamel[0] else enamel[1 + (id - 1) % (enamel.size - 1)]
    val light = lerp(paint, Color.White, .47f)
    val dark = lerp(paint, night, .44f)
    val glass = Color(0xFF17344D)
    val reflection = Color(0xFF8BD6E9)
    val front = length.toFloat()
    val back = front - 2f
    fun at(x: Float, y: Float) = Offset(x * unit, y * unit)
    fun panel(x: Float, y: Float, w: Float, h: Float, radius: Float, ink: Color) {
        drawRoundRect(ink, at(x, y), Size(w * unit, h * unit), CornerRadius(radius * unit))
    }
    panel(.07f, .16f, front - .14f, .75f, .2f, night.copy(alpha = .78f))
    for (y in listOf(.067f, .798f)) {
        panel(.29f, y, .32f, .135f, .045f, night)
        panel(front - .62f, y, .32f, .135f, .045f, night)
    }
    drawRoundRect(Brush.linearGradient(listOf(light, paint, paint, dark), at(0f, .12f), at(0f, .89f)),
        at(.078f, .115f), Size((front - .156f) * unit, .77f * unit), CornerRadius(.19f * unit))
    panel(.17f, .146f, front - .42f, .04f, .02f, light)
    panel(.22f, .82f, front - .48f, .03f, .02f, dark)
    for (y in listOf(.23f, .61f)) {
        panel(.084f, y, .073f, .16f, .026f, Color(0xFFAD373B))
        panel(front - .18f, y, .091f, .16f, .035f, Color(0xFFFFF1A4))
        panel(front - .153f, y + .015f, .047f, .111f, .022f, Color.White)
    }
    panel(front - .112f, .417f, .044f, .166f, .017f, night)
    if (length == 3) {
        panel(.19f, .174f, 1.56f, .68f, .07f, dark)
        panel(.2f, .157f, 1.48f, .645f, .06f, light)
        for (n in 0..5) panel(.33f + .22f * n, .22f, .084f, .52f, .036f, paint)
    } else {
        panel(.29f, .228f, .693f, .548f, .109f, glass)
        panel(.35f, .27f, .057f, .338f, .027f, reflection)
    }
    val cab = if (length == 3) back + .79f else .59f
    val roof = back + 1.16f - cab
    panel(cab, .196f, roof + .38f, .61f, .119f, glass)
    panel(cab, .252f, roof, .5f, .083f, dark)
    panel(cab + .012f, .228f, roof - .022f, .483f, .076f, paint)
    panel(cab + .063f, .264f, roof - .12f, .052f, .026f, light)
    drawLine(reflection, at(back + 1.255f, .59f), at(back + 1.397f, .311f), .053f * unit, StrokeCap.Round)
    drawLine(reflection.copy(alpha = .56f), at(back + 1.35f, .66f), at(back + 1.43f, .502f),
        .026f * unit, StrokeCap.Round)
    if (id == 0) for (y in listOf(.41f, .534f)) {
        panel(.58f, y, .58f, .056f, .013f, Color.White)
        panel(1.54f, y, .265f, .056f, .013f, Color.White)
    }
}
