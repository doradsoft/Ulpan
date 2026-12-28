package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal

internal class WarehouseLayout(private val side: Int, width: Float) {
    val unit = width / side
    fun cell(index: Int) = Rect(Offset(index % side * unit, index / side * unit), Size(unit, unit))
}

internal fun DrawScope.warehouseArrow(step: WarehouseStep, at: Offset, length: Float, ink: Color) {
    val angle = when (step) {
        WarehouseStep.RIGHT -> 0f
        WarehouseStep.DOWN -> 90f
        WarehouseStep.LEFT -> 180f
        WarehouseStep.UP -> 270f
    }
    rotate(angle, at) {
        translate(at.x, at.y) {
            drawPath(Path().apply {
                moveTo(-length * .5f, -length * .13f)
                lineTo(0f, -length * .13f)
                lineTo(0f, -length * .42f)
                lineTo(length * .51f, 0f)
                lineTo(0f, length * .42f)
                lineTo(0f, length * .13f)
                lineTo(-length * .5f, length * .13f)
                close()
            }, ink)
        }
    }
}

internal fun DrawScope.warehouseArt(round: WarehouseRound, layout: WarehouseLayout) {
    val map = round.map
    val position = round.position
    val u = layout.unit
    drawRoundRect(Color(0xFF333F44), cornerRadius = CornerRadius(.13f * u))
    for (cell in 0 until map.side * map.side) {
        val area = layout.cell(cell)
        val goal = map.targets.indexOf(cell)
        val box = cell in position.boxes
        translate(area.left, area.top) {
            if (map.floor(cell)) {
                val floor = if ((cell / map.side + cell % map.side) % 2 == 0) Color(0xFFF7E1BE) else Color(0xFFEFD3A8)
                drawRect(floor, size = area.size)
                drawRect(Color(0xFFC99768), size = area.size, style = Stroke(.024f * u))
                if (goal >= 0) {
                    val center = Offset(.5f, .5f) * u
                    drawCircle(Color(0xFFFDF6D9), .38f * u, center)
                    drawCircle(Teal, .366f * u, center, style = Stroke(.063f * u))
                    if (!round.wordMode) drawCircle(Teal, .17f * u, center)
                }
                if (box) {
                    val ring = when {
                        goal < 0 -> Color(0xFF885129)
                        round.mismatch(goal) -> Color(0xFFC63428)
                        else -> Color(0xFF128456)
                    }
                    drawCrate(u, ring, round.wordMode)
                }
                if (cell == position.player) drawKeeper(u)
            } else {
                drawRoundRect(Color(0xFF3D5762), Offset(.025f, .04f) * u,
                    Size(u * .95f, u * .94f), CornerRadius(.095f * u))
                val face = Brush.linearGradient(listOf(Color(0xFF88ADB1), Color(0xFF577680)),
                    Offset.Zero, Offset(.34f, .91f) * u)
                drawRoundRect(face, Offset(.025f, .026f) * u, Size(u * .95f, u * .81f), CornerRadius(.085f * u))
                drawLine(Color(0xFFBAD2CE), Offset(.116f, .09f) * u, Offset(.86f, .09f) * u, .036f * u, StrokeCap.Round)
                for (x in listOf(.16f, .84f)) drawCircle(Color(0xFF405F69), .032f * u, Offset(x, .692f) * u)
            }
        }
    }
    round.guide?.let { step ->
        val at = layout.cell(position.player).center + Offset(step.dx.toFloat(), step.dy.toFloat()) * (.5f * u)
        drawCircle(Ink, .236f * u, at)
        warehouseArrow(step, at, .333f * u, Color(0xFFFFD45B))
    }
}

private fun DrawScope.drawCrate(u: Float, edge: Color, word: Boolean) {
    fun panel(x: Float, y: Float, w: Float, h: Float, color: Color) =
        drawRoundRect(color, Offset(x, y) * u, Size(w * u, h * u), CornerRadius(.055f * u))
    panel(.045f, .045f, .91f, .92f, edge)
    panel(.109f, .098f, .782f, .75f, Color(0xFFF8BB5B))
    panel(.18f, .172f, .64f, .595f, Color(0xFFAB5B25))
    for (i in 0..2) panel(.199f, .194f + .188f * i, .602f, .158f, Color(0xFFCF7C32))
    for (slope in listOf(-1f, 1f)) {
        val a = Offset(.2f, .47f - slope * .281f) * u
        val b = Offset(.8f, .47f + slope * .281f) * u
        drawLine(Color(0xFFB7672D), a, b, .128f * u)
        drawLine(Color(0xFFFFBE5D), a, b, .084f * u)
    }
    for (x in listOf(.15f, .85f)) for (y in listOf(.14f, .805f)) {
        drawCircle(Color(0xFF71401F), .026f * u, Offset(x, y) * u)
    }
    if (word) panel(.09f, .25f, .82f, .5f, Color(0xFFFFF3CC))
}

private fun DrawScope.drawKeeper(u: Float) {
    val navy = Color(0xFF1F405B)
    val skin = Color(0xFFFFC18C)
    val hat = Color(0xFFFFB829)
    fun oval(x: Float, y: Float, w: Float, h: Float, color: Color) {
        drawOval(color, Offset(x, y) * u, Size(w * u, h * u))
    }
    oval(.1f, .745f, .8f, .212f, Color(0x45312621))
    for (x in listOf(.255f, .53f)) oval(x, .762f, .21f, .166f, navy)
    oval(.22f, .421f, .56f, .43f, Color(0xFF1867A0))
    for (x in listOf(.13f, .71f)) oval(x, .55f, .16f, .202f, skin)
    for (x in listOf(.31f, .61f)) {
        drawRoundRect(Color(0xFFFF862A), Offset(x, .56f) * u, Size(.08f * u, .235f * u), CornerRadius(.02f * u))
    }
    oval(.161f, .125f, .678f, .539f, navy)
    oval(.214f, .245f, .572f, .394f, skin)
    for (x in listOf(.39f, .61f)) drawCircle(navy, .035f * u, Offset(x, .44f) * u)
    drawArc(Color(0xFF893D29), 18f, 144f, false, Offset(.429f, .471f) * u,
        Size(.142f * u, .093f * u), style = Stroke(.028f * u, cap = StrokeCap.Round))
    oval(.186f, .035f, .628f, .41f, hat)
    drawRoundRect(Color(0xFFED841D), Offset(.136f, .281f) * u, Size(.728f * u, .085f * u), CornerRadius(.052f * u))
    drawLine(Color(0xFFFFDC67), Offset(.5f, .065f) * u, Offset(.5f, .25f) * u, .081f * u, StrokeCap.Round)
}
