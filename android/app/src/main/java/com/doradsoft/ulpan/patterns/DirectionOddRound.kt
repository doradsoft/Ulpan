package com.doradsoft.ulpan.patterns

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Every picture has one clear front. [upright] ones only face left or right, so a car never drives on its roof. */
internal enum class DirectionIcon(val label: String, val upright: Boolean = false) {
    ROCKET("טיל"),
    AIRPLANE("מטוס"),
    ARROW("חץ"),
    PENCIL("עיפרון"),
    KEY("מפתח"),
    FISH("דג", true),
    BOAT("סירה", true),
    CAR("מכונית", true),
}

/** One line of the worksheet. Headings are clockwise degrees from facing right. */
internal data class DirectionRow(
    val icon: DirectionIcon,
    val color: Color,
    val headings: List<Int>,
    val oddIndex: Int,
)

private val iconColors = listOf(
    Color(0xFF2B7A78),
    Color(0xFFD95D39),
    Color(0xFF3E6CB8),
    Color(0xFF8E54B5),
    Color(0xFF3B8C4F),
    Color(0xFFC27B1A),
)

/** Rows on a sheet, pictures in a row, base headings and the turns that make one picture odd. */
internal class DirectionPlan(val rows: Int, val columns: Int, val step: Int, val turns: List<Int>, val upright: Boolean)

internal fun directionPlan(level: Difficulty) = when (level) {
    Difficulty.BABY -> DirectionPlan(rows = 3, columns = 3, step = 90, turns = listOf(180), upright = true)
    Difficulty.LITTLE -> DirectionPlan(rows = 3, columns = 4, step = 45, turns = listOf(90, 180, 270), upright = true)
    Difficulty.BIG -> DirectionPlan(rows = 4, columns = 5, step = 45, turns = listOf(45, 315), upright = false)
    Difficulty.TEEN -> DirectionPlan(rows = 5, columns = 6, step = 15, turns = listOf(30, 330), upright = false)
}

internal fun directionOddRounds(level: Difficulty, random: Random): List<DirectionOddRound> {
    val plan = directionPlan(level)
    return List(3) {
        val colors = iconColors.shuffled(random)
        val icons = DirectionIcon.entries.filter { plan.upright || !it.upright }.shuffled(random).take(plan.rows)
        DirectionOddRound(icons.mapIndexed { row, icon ->
            val base = if (icon.upright) random.nextInt(2) * 180 else random.nextInt(360 / plan.step) * plan.step
            val turn = if (icon.upright) 180 else plan.turns.random(random)
            val odd = random.nextInt(plan.columns)
            DirectionRow(icon, colors[row], List(plan.columns) { if (it == odd) (base + turn) % 360 else base }, odd)
        })
    }
}

internal class DirectionOddRound(val rows: List<DirectionRow>) : Challenge {
    override val question = Reading("אי|זה פריט פו|נה ל|כי|וון שו|נה?", "ʔˈej|ze pʁˈit po|nˈe le|χi|vˈun ʃo|nˈe")
    override val source = "הקיפו בעיגול פריט אחד בכל שורה"
    override val varietyKey get() = rows.joinToString("|") { "${it.icon}:${it.headings}" }
    override val hint = TimedHint(4200)
    override val minimumHeight = (210 + rows.size * 72).dp

    private var found by mutableStateOf(setOf<Int>())
    private var miss by mutableStateOf<Pair<Int, Int>?>(null)
    private var attempt by mutableIntStateOf(0)

    override val progressValue get() = found.size

    /** The first line still to be marked. Number keys and the hint work on this line. */
    internal val activeRow get() = rows.indices.firstOrNull { it !in found }

    /** Returns true once every line is marked, false for a wrong picture and null for partial progress. */
    internal fun mark(row: Int, index: Int): Boolean? {
        if (row !in rows.indices || row in found || index !in rows[row].headings.indices) return null
        hint.dismiss()
        attempt++
        if (index != rows[row].oddIndex) {
            miss = row to index
            return false
        }
        miss = null
        found = found + row
        return if (found.size == rows.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = activeRow?.let { mark(it, index) }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        val sheet = RoundedCornerShape(20.dp)
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            val columns = rows.first().headings.size
            val lineHeight = minOf(maxHeight / rows.size, 132.dp)
            val width = minOf(maxWidth, lineHeight * 1.35f * columns)
            Column(
                Modifier.width(width).background(Color.White, sheet).border(1.5.dp, Color(0xFFB5D3CF), sheet),
            ) {
                rows.forEachIndexed { r, row ->
                    val done = solved || r in found
                    val active = !solved && r == activeRow
                    if (r > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(Color(0xFFD6E4E1)))
                    Row(Modifier.fillMaxWidth().height(lineHeight - 1.dp).testTag("direction-row-$r")) {
                        for (i in row.headings.indices) {
                            Picture(
                                row, i, circled = done && i == row.oddIndex, crossed = miss == r to i,
                                heading = hint.visible && active,
                                Modifier.weight(1f).fillMaxHeight()
                                    .testTag("direction-item-$r-$i")
                                    .clickable(enabled = !done) { mark(r, i)?.let(answer) }
                                    .semantics {
                                        contentDescription = "${row.icon.label}, שורה ${r + 1}, פריט ${i + 1}"
                                        selected = done && i == row.oddIndex
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Picture(
    row: DirectionRow, index: Int, circled: Boolean, crossed: Boolean, heading: Boolean, modifier: Modifier,
) {
    val sweep by animateFloatAsState(if (circled) 1f else 0f, tween(420), label = "circle")
    Canvas(modifier) {
        val room = minOf(size.width, size.height)
        val angle = row.headings[index].toFloat()
        withTransform({
            translate(center.x, center.y)
            // Turn an upright picture around instead of rolling it onto its back.
            if (row.icon.upright && angle == 180f) scale(-1f, 1f, Offset.Zero) else rotate(angle, Offset.Zero)
        }) {
            drawDirectionIcon(row.icon, row.color, room * 0.66f)
            if (heading) drawHeadingCue(room * 0.46f)
        }
        val pen = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)
        if (sweep > 0f) {
            // A pencil loop which overshoots its start, like a circle drawn on paper
            val loop = Size(room * 0.94f, room * 0.9f)
            rotate(-14f) {
                drawArc(MarkColor, -70f, 382f * sweep, false,
                    Offset(center.x - loop.width / 2, center.y - loop.height / 2), loop, style = pen)
            }
        }
        if (crossed) {
            val arm = room * 0.3f
            for (side in listOf(-1f, 1f)) {
                drawLine(MissColor, center + Offset(-arm, -arm * side), center + Offset(arm, arm * side),
                    pen.width, StrokeCap.Round)
            }
        }
    }
}

private val MarkColor = Color(0xFF1E9E6A)
private val MissColor = Color(0xFFB52F1E)

/** An arrow along the picture's own heading. */
private fun DrawScope.drawHeadingCue(reach: Float) {
    val amber = Color(0xFFD99A1E)
    val width = 3.dp.toPx()
    val head = reach * 0.3f
    drawLine(amber, Offset(-reach, 0f), Offset(reach, 0f), width, StrokeCap.Round)
    drawLine(amber, Offset(reach - head, -head), Offset(reach, 0f), width, StrokeCap.Round)
    drawLine(amber, Offset(reach - head, head), Offset(reach, 0f), width, StrokeCap.Round)
}

/** Draws each icon centered at (0, 0) pointing to +X (right) inside [-s/2, s/2]. */
private fun DrawScope.drawDirectionIcon(icon: DirectionIcon, color: Color, s: Float) {
    val r = s / 2f
    val outline = Color(0xFF1E2D2F)
    val accent = Color(0xFFFFD166)
    val stroke = Stroke(width = s * 0.038f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (icon) {
        DirectionIcon.ROCKET -> {
            // Fins
            val topFin = Path().apply {
                moveTo(-r * 0.65f, -r * 0.28f)
                lineTo(-r * 0.88f, -r * 0.62f)
                lineTo(-r * 0.25f, -r * 0.32f)
                close()
            }
            val botFin = Path().apply {
                moveTo(-r * 0.65f, r * 0.28f)
                lineTo(-r * 0.88f, r * 0.62f)
                lineTo(-r * 0.25f, r * 0.32f)
                close()
            }
            drawPath(topFin, accent)
            drawPath(botFin, accent)
            // Flame
            val flame = Path().apply {
                moveTo(-r * 0.68f, -r * 0.18f)
                lineTo(-r * 0.98f, 0f)
                lineTo(-r * 0.68f, r * 0.18f)
                close()
            }
            drawPath(flame, Color(0xFFE76F51))
            // Body pointing right
            val body = Path().apply {
                moveTo(-r * 0.68f, -r * 0.30f)
                lineTo(r * 0.30f, -r * 0.30f)
                quadraticTo(r * 0.72f, -r * 0.22f, r * 0.96f, 0f)
                quadraticTo(r * 0.72f, r * 0.22f, r * 0.30f, r * 0.30f)
                lineTo(-r * 0.68f, r * 0.30f)
                close()
            }
            drawPath(body, color)
            drawPath(body, outline, style = stroke)
            drawCircle(Color.White, r * 0.16f, Offset(r * 0.18f, 0f))
            drawCircle(outline, r * 0.16f, Offset(r * 0.18f, 0f), style = stroke)
        }
        DirectionIcon.AIRPLANE -> {
            val plane = Path().apply {
                moveTo(r * 0.92f, 0f)
                lineTo(r * 0.35f, -r * 0.15f)
                lineTo(-r * 0.08f, -r * 0.82f)
                lineTo(-r * 0.30f, -r * 0.82f)
                lineTo(-r * 0.12f, -r * 0.15f)
                lineTo(-r * 0.62f, -r * 0.12f)
                lineTo(-r * 0.84f, -r * 0.42f)
                lineTo(-r * 0.95f, -r * 0.42f)
                lineTo(-r * 0.82f, 0f)
                lineTo(-r * 0.95f, r * 0.42f)
                lineTo(-r * 0.84f, r * 0.42f)
                lineTo(-r * 0.62f, r * 0.12f)
                lineTo(-r * 0.12f, r * 0.15f)
                lineTo(-r * 0.30f, r * 0.82f)
                lineTo(-r * 0.08f, r * 0.82f)
                lineTo(r * 0.35f, r * 0.15f)
                close()
            }
            drawPath(plane, color)
            drawPath(plane, outline, style = stroke)
        }
        DirectionIcon.FISH -> {
            // Tail
            val tail = Path().apply {
                moveTo(-r * 0.42f, 0f)
                lineTo(-r * 0.92f, -r * 0.48f)
                lineTo(-r * 0.78f, 0f)
                lineTo(-r * 0.92f, r * 0.48f)
                close()
            }
            drawPath(tail, accent)
            drawPath(tail, outline, style = stroke)
            // Dorsal fin (asymmetric top!)
            val dorsal = Path().apply {
                moveTo(-r * 0.18f, -r * 0.35f)
                lineTo(r * 0.15f, -r * 0.72f)
                lineTo(r * 0.30f, -r * 0.34f)
                close()
            }
            drawPath(dorsal, accent)
            drawPath(dorsal, outline, style = stroke)
            // Body
            drawOval(color, Offset(-r * 0.52f, -r * 0.42f), Size(r * 1.44f, r * 0.84f))
            drawOval(outline, Offset(-r * 0.52f, -r * 0.42f), Size(r * 1.44f, r * 0.84f), style = stroke)
            // Eye on right-top
            drawCircle(Color.White, r * 0.12f, Offset(r * 0.48f, -r * 0.10f))
            drawCircle(outline, r * 0.06f, Offset(r * 0.51f, -r * 0.10f))
        }
        DirectionIcon.ARROW -> {
            val arrow = Path().apply {
                moveTo(-r * 0.88f, -r * 0.24f)
                lineTo(r * 0.12f, -r * 0.24f)
                lineTo(r * 0.12f, -r * 0.62f)
                lineTo(r * 0.92f, 0f)
                lineTo(r * 0.12f, r * 0.62f)
                lineTo(r * 0.12f, r * 0.24f)
                lineTo(-r * 0.88f, r * 0.24f)
                close()
            }
            drawPath(arrow, color)
            drawPath(arrow, outline, style = stroke)
        }
        DirectionIcon.BOAT -> {
            // Mast & asymmetric sail pointing right
            drawLine(outline, Offset(-r * 0.08f, r * 0.18f), Offset(-r * 0.08f, -r * 0.78f), strokeWidth = s * 0.05f, cap = StrokeCap.Round)
            val sail = Path().apply {
                moveTo(-r * 0.04f, -r * 0.74f)
                lineTo(r * 0.70f, r * 0.08f)
                lineTo(-r * 0.04f, r * 0.08f)
                close()
            }
            drawPath(sail, accent)
            drawPath(sail, outline, style = stroke)
            // Hull
            val hull = Path().apply {
                moveTo(-r * 0.84f, r * 0.18f)
                lineTo(r * 0.86f, r * 0.18f)
                lineTo(r * 0.58f, r * 0.64f)
                lineTo(-r * 0.64f, r * 0.64f)
                close()
            }
            drawPath(hull, color)
            drawPath(hull, outline, style = stroke)
        }
        DirectionIcon.CAR -> {
            // Cabin (asymmetric: hood on right)
            val cabin = Path().apply {
                moveTo(-r * 0.64f, 0f)
                lineTo(-r * 0.44f, -r * 0.46f)
                lineTo(r * 0.18f, -r * 0.46f)
                lineTo(r * 0.44f, 0f)
                close()
            }
            drawPath(cabin, color)
            drawPath(cabin, outline, style = stroke)
            // Lower body
            drawRoundRect(color, Offset(-r * 0.86f, -r * 0.04f), Size(r * 1.72f, r * 0.46f), CornerRadius(r * 0.16f, r * 0.16f))
            drawRoundRect(outline, Offset(-r * 0.86f, -r * 0.04f), Size(r * 1.72f, r * 0.46f), CornerRadius(r * 0.16f, r * 0.16f), style = stroke)
            // Headlight on right
            drawCircle(accent, r * 0.11f, Offset(r * 0.76f, r * 0.14f))
            // Wheels
            drawCircle(outline, r * 0.22f, Offset(-r * 0.46f, r * 0.44f))
            drawCircle(Color.White, r * 0.09f, Offset(-r * 0.46f, r * 0.44f))
            drawCircle(outline, r * 0.22f, Offset(r * 0.46f, r * 0.44f))
            drawCircle(Color.White, r * 0.09f, Offset(r * 0.46f, r * 0.44f))
        }
        DirectionIcon.PENCIL -> {
            // Eraser on left
            drawRoundRect(Color(0xFFF28482), Offset(-r * 0.88f, -r * 0.24f), Size(r * 0.28f, r * 0.48f), CornerRadius(r * 0.08f, r * 0.08f))
            // Shaft
            drawRect(color, Offset(-r * 0.62f, -r * 0.24f), Size(r * 1.06f, r * 0.48f))
            drawRect(outline, Offset(-r * 0.62f, -r * 0.24f), Size(r * 1.06f, r * 0.48f), style = stroke)
            // Tip pointing right
            val tip = Path().apply {
                moveTo(r * 0.44f, -r * 0.24f)
                lineTo(r * 0.94f, 0f)
                lineTo(r * 0.44f, r * 0.24f)
                close()
            }
            drawPath(tip, Color(0xFFF6D5A7))
            drawPath(tip, outline, style = stroke)
            val lead = Path().apply {
                moveTo(r * 0.72f, -r * 0.10f)
                lineTo(r * 0.94f, 0f)
                lineTo(r * 0.72f, r * 0.10f)
                close()
            }
            drawPath(lead, outline)
        }
        DirectionIcon.KEY -> {
            // Bow on left
            drawCircle(color, r * 0.36f, Offset(-r * 0.50f, 0f))
            drawCircle(outline, r * 0.36f, Offset(-r * 0.50f, 0f), style = stroke)
            drawCircle(Color.White, r * 0.14f, Offset(-r * 0.50f, 0f))
            drawCircle(outline, r * 0.14f, Offset(-r * 0.50f, 0f), style = stroke)
            // Shaft & asymmetric teeth pointing down-right
            val shaft = Path().apply {
                moveTo(-r * 0.14f, -r * 0.11f)
                lineTo(r * 0.88f, -r * 0.11f)
                lineTo(r * 0.88f, r * 0.11f)
                lineTo(r * 0.72f, r * 0.11f)
                lineTo(r * 0.72f, r * 0.42f)
                lineTo(r * 0.52f, r * 0.42f)
                lineTo(r * 0.52f, r * 0.11f)
                lineTo(r * 0.34f, r * 0.11f)
                lineTo(r * 0.34f, r * 0.34f)
                lineTo(r * 0.16f, r * 0.34f)
                lineTo(r * 0.16f, r * 0.11f)
                lineTo(-r * 0.14f, r * 0.11f)
                close()
            }
            drawPath(shaft, color)
            drawPath(shaft, outline, style = stroke)
        }
    }
}
