package com.doradsoft.ulpan.tour

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Heading
import com.doradsoft.ulpan.Paper
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.gates.Gate

// North up. Simplified from Benherz's public-domain diagram, in its original layer coordinates.
// https://commons.wikimedia.org/wiki/File:Jerusalem_oldcity_hebrew.svg
// Each section begins at its gate and follows the wall clockwise up to the next gate.
private fun points(vararg xy: Int) = xy.indices.step(2).map { Offset(xy[it].toFloat(), xy[it + 1].toFloat()) }

private val wall = linkedMapOf(
    Gate.JAFFA to points(219,436, 196,413, 138,373, 138,364, 133,356, 151,336, 141,321, 145,318),
    Gate.NEW to points(153,322, 180,305, 185,308, 206,294, 220,306, 238,296, 251,283, 251,277,
        260,279, 300,244, 300,239, 309,232, 314,237, 325,229, 325,222),
    Gate.DAMASCUS to points(338,219, 350,214, 352,206, 364,200, 362,193, 365,189, 370,192,
        389,184, 426,179, 424,173, 444,170, 445,167, 452,170),
    Gate.FLOWERS to points(485,160, 502,158, 507,154, 515,155, 533,149, 538,140, 540,145,
        610,131, 613,163, 616,166, 616,186, 620,189, 615,194, 620,214, 616,218, 620,225),
    Gate.LIONS to points(619,254),
    Gate.MERCY to points(630,342, 646,464, 575,474, 575,481, 567,481, 570,506),
    Gate.DUNG to points(500,515, 469,519, 455,541, 420,555, 418,577, 379,581, 379,585,
        358,587, 344,594, 317,595, 311,599),
    Gate.ZION to points(258,596, 220,596, 220,591, 224,590, 224,577, 219,574, 226,570,
        221,553, 221,532, 214,530, 214,526, 222,525, 222,507, 223,505, 223,486, 217,481),
)

private fun line(points: List<Offset>) = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (i in 1..points.lastIndex) lineTo(points[i].x, points[i].y)
}

private val outline = line(wall.values.flatten()).apply { close() }
private val quarters = listOf(
    line(points(338,219, 347,229, 361,429, 255,433, 245,430, 219,436)),
    line(points(361,429, 366,434, 435,426, 507,409, 522,483, 575,474)),
    line(points(507,409, 483,301, 515,296, 515,292, 570,286, 579,286, 623,284)),
    line(points(258,596, 266,591, 341,586, 344,565, 351,557, 352,538, 362,538, 361,515, 366,434)),
)
private val districts = listOf(
    Color(0xFFECD3BE) to line(points(110,200, 338,219, 347,229, 361,429, 255,433, 219,436, 100,436)),
    Color(0xFFD4DDC4) to line(points(187,437, 361,429, 366,434, 361,515, 362,538, 352,538,
        351,557, 344,565, 341,586, 266,591, 258,596, 258,610, 187,610)),
    Color(0xFFECDDAE) to line(points(366,434, 435,426, 507,409, 522,483, 575,474, 590,610,
        258,610, 258,596, 266,591, 341,586, 344,565, 351,557, 352,538, 362,538, 361,515)),
    Color(0xFFC8DFDD) to line(points(483,301, 515,296, 570,286, 663,282, 668,475, 522,483, 507,409)),
)
private val names = mapOf(
    "הרובע הנוצרי" to Offset(261f, 362f),
    "הרובע המוסלמי" to Offset(457f, 250f),
    "הרובע הארמני" to Offset(290f, 502f),
    "הרובע היהודי" to Offset(432f, 474f),
    "הר הבית" to Offset(565f, 373f),
    "צ" to Offset(172f, 151f),
)

private class Leg(from: Gate, to: Gate) {
    private val gates = wall.keys.toList()
    private val clockwise = gates[(gates.indexOf(from) + 1) % gates.size] == to
    val path = line(
        if (clockwise) wall.getValue(from) + wall.getValue(to).first()
        else (wall.getValue(to) + wall.getValue(from).first()).asReversed()
    )
    val measure = PathMeasure().apply { setPath(path, false) }
}

private val routeStroke = Stroke(8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val futureStroke = Stroke(5f, cap = StrokeCap.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 10f)))
private val pin = Color(0xFFC63620)

@Composable
internal fun TourMap(tour: Tour, progress: Float, modifier: Modifier = Modifier) {
    val route = remember(tour.seed) { tour.route }
    val legs = remember(route) { route.zipWithNext(::Leg) }
    val measurer = rememberTextMeasurer()
    val labelSize = with(LocalDensity.current) { 24f.toSp() }
    val labels = remember(measurer, labelSize) {
        val style = TextStyle(color = Color(0xFF514639), fontFamily = Heading,
            fontWeight = FontWeight.Bold, fontSize = labelSize)
        names.map { (name, center) -> measurer.measure(name, style) to center }
    }
    Canvas(modifier) {
        drawRect(Color(0xFFFAF0D8))
        val scale = minOf(size.width / 600f, size.height / 540f)
        val compact = scale * 600f < 250.dp.toPx()
        withTransform({
            translate(center.x - 390f * scale, center.y - 365f * scale)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawCity()
            if (!compact) {
                for ((text, position) in labels) {
                    drawText(text, topLeft = position - Offset(text.size.width / 2f, text.size.height / 2f))
                }
            }

            val fraction = progress.coerceIn(0f, 1f)
            val moving = tour.index > 0 && fraction < 1f
            val next = if (moving) tour.index - 1 else tour.index
            var position = wall.getValue(route[tour.index]).first()
            for ((i, leg) in legs.withIndex()) {
                if (i < next) drawPath(leg.path, Teal, style = routeStroke)
                else drawPath(leg.path, Teal, style = futureStroke)
                if (moving && i == next) {
                    val distance = leg.measure.length * fraction
                    val travelled = Path()
                    leg.measure.getSegment(0f, distance, travelled)
                    drawPath(travelled, Teal, style = routeStroke)
                    position = leg.measure.getPosition(distance)
                }
            }
            legs.getOrNull(next)?.let { drawDirection(it.measure, compact) }
            for ((i, gate) in route.withIndex()) {
                val point = wall.getValue(gate).first()
                val visited = i < tour.index || (i == tour.index && tour.solved)
                val radius = if (compact) 15f else 11f
                drawCircle(Paper, radius + 3f, point)
                drawCircle(if (visited) Teal else Color(0xFF947650), radius, point)
                if (!visited) drawCircle(Paper, radius * 0.62f, point)
            }
            val radius = if (compact) 22f else 17f
            drawCircle(pin.copy(alpha = 0.19f), radius * 1.6f, position)
            drawCircle(Paper, radius + 4f, position)
            drawCircle(pin, radius, position)
            drawCircle(Paper, radius * 0.4f, position)
        }
    }
}

private fun DrawScope.drawDirection(measure: PathMeasure, compact: Boolean) {
    val at = measure.length * 0.55f
    val center = measure.getPosition(at)
    val along = measure.getTangent(at) * (if (compact) 14f else 10f)
    val across = Offset(-along.y, along.x)
    val arrow = line(listOf(center - along + across, center + along, center - along - across))
    drawPath(arrow, Paper, style = Stroke(14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(arrow, Teal, style = routeStroke)
}

private fun DrawScope.drawCity() {
    // Faint contour lines frame the city. The cream paths inside follow the quarter boundaries.
    for (i in 0..5) {
        val shift = i * 14f
        drawOval(Color(0xFFA7A872).copy(alpha = 0.33f), Offset(532f + shift, 386f + shift),
            Size(500f, 425f), style = Stroke(2f))
        drawOval(Color(0xFFA7A872).copy(alpha = 0.33f), Offset(-238f - shift, 376f + shift),
            Size(502f, 448f), style = Stroke(2f))
    }
    drawPath(outline, Color(0xFFE8DBBB))
    clipPath(outline) {
        for ((fill, path) in districts) drawPath(path, fill)
        // Irregular groups of small roofs give the illustration texture without adding street data.
        for (row in 0..19) {
            for (col in 0..20) {
                val x = 138f + col * 24f + row % 3 * 5f
                val y = 145f + row * 24f - col % 4 * 3f
                if ((row + col) % 5 == 0 || (x > 484 && y in 286f..478f)) continue
                drawRect(Color(0x21846439), Offset(x, y), Size(11f + col % 6, 9f + row % 5))
            }
        }
        for (path in quarters) drawPath(path, Paper, style = routeStroke)
    }
    drawPath(outline, Color(0xFF9C7953), style = Stroke(18f, join = StrokeJoin.Round))
    drawPath(outline, Color(0xFFE6C391), style = Stroke(13f, join = StrokeJoin.Round))
    // Compass needle.
    drawPath(line(points(172,172, 157,218, 172,209, 187,218)), Teal)
    drawPath(line(points(172,172, 172,209, 187,218)), Color(0xFF81A395))
}
