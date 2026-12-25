package com.doradsoft.ulpan.sticks

import androidx.compose.animation.core.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.puzzles.Command
import com.doradsoft.ulpan.puzzles.back
import com.doradsoft.ulpan.puzzles.restart
import com.doradsoft.ulpan.puzzles.rtl
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

private val fix = Reading("מ|תק|נים את ה|תר|גיל!", "me|tak|nˈim ʔˈet ha|taʁ|ɡˈil")
private val turn = Reading("הופ|כים את ה|דג!", "hof|χˈim ʔˈet ha|dˈaɡ")
private val squareGoals = mapOf(
    2 to Reading("עו|שים שני רי|בו|עים!", "ʔo|sˈim ʃnˈej ʁi|bu|ʔˈim"), 3 to Reading("עו|שים שלו|שה רי|בו|עים!", "ʔo|sˈim ʃlo|ʃˈa ʁi|bu|ʔˈim"),
    4 to Reading("עו|שים אר|ב|עה רי|בו|עים!", "ʔo|sˈim ʔaʁ|ba|ʔˈa ʁi|bu|ʔˈim"), 5 to Reading("עו|שים ח|מי|שה רי|בו|עים!", "ʔo|sˈim χa|mi|ʃˈa ʁi|bu|ʔˈim"),
    6 to Reading("עו|שים שי|שה רי|בו|עים!", "ʔo|sˈim ʃi|ʃˈa ʁi|bu|ʔˈim"),
)
private val triangleGoals = mapOf(
    3 to Reading("עו|שים שלו|שה מ|שו|ל|שים!", "ʔo|sˈim ʃlo|ʃˈa me|ʃu|la|ʃˈim"), 4 to Reading("עו|שים אר|ב|עה מ|שו|ל|שים!", "ʔo|sˈim ʔaʁ|ba|ʔˈa me|ʃu|la|ʃˈim"),
    5 to Reading("עו|שים ח|מי|שה מ|שו|ל|שים!", "ʔo|sˈim χa|mi|ʃˈa me|ʃu|la|ʃˈim"), 6 to Reading("עו|שים שי|שה מ|שו|ל|שים!", "ʔo|sˈim ʃi|ʃˈa me|ʃu|la|ʃˈim"),
)
private val moveOne = Reading("מ|זי|זים מ|קל א|חד", "me|zi|zˈim ma|kˈel ʔe|χˈad")
private val moveTwo = Reading("מ|זי|זים שני מק|לות", "me|zi|zˈim ʃnˈej mak|lˈot")
private val moveThree = Reading("מ|זי|זים שלו|שה מק|לות", "me|zi|zˈim ʃlo|ʃˈa mak|lˈot")
private val removeTwo = Reading("מ|סי|רים שני מק|לות", "me|si|ʁˈim ʃnˈej mak|lˈot")
internal val trueNow = Reading("ה|תר|גיל נ|כון!", "ha|taʁ|ɡˈil na|χˈon")
internal val exactly = Reading("ב|די|וק!", "be|di|jˈuk")
internal val swims = Reading("ה|דג שו|חה י|מי|נה!", "ha|dˈaɡ so|χˈe ja|mˈi|na")
internal val stillNot = Reading("עוד לא!", "ʔˈod lˈo")

private val colors = listOf(Color(0xFFE5533D), Color(0xFFF5B833), Color(0xFF55B56A), Color(0xFF3F8FD6), Color(0xFF9566C9))
private val fills = listOf(Color(0xFFFFD35A), Color(0xFF7FD1E8), Color(0xFFFF9E8A), Color(0xFFA9DE8B), Color(0xFFC9A6EC))
private const val AWAY = -1

/** Sticks on a felt board. Every answer that is right is taken, and it ends by itself. */
internal class StickRound(val task: Task) : Challenge {
    private val field = task.field
    override val question = when (field) {
        is Exercise -> fix
        is Net -> (if (field.triangles) triangleGoals else squareGoals).getValue(field.want)
        else -> turn
    }
    override val source = when (field) {
        is Exercise -> "מקל שהוזז לא נעלם: מחפשים לו מקום אחר"
        is Net -> "סופרים גדולים וקטנים, ובלי מקלות מיותרים"
        else -> "הדג שוחה שמאלה, ורוצה לשחות ימינה"
    }
    private val order = if (task.removes) removeTwo else listOf(moveOne, moveTwo, moveThree)[task.moves - 1]
    override val autoReadings get() = listOf(order)
    override val readings get() = listOf(back, restart, stillNot)
    override val completionReading get() = if (field is Exercise) trueNow else if (field is Net) exactly else swims
    override val missReading get() = stillNot
    override val varietyKey get() = "${task.start}${task.goal}"
    override val hint = TimedHint(12000)
    override val minimumHeight = 540.dp

    /** Counts what was done, except when all the moves were made and it is not right. */
    override var progressValue by mutableIntStateOf(0)
        private set
    private val first = (0 until field.places).filter { task.start shr it and 1 == 1L }
    private var steps by mutableStateOf(listOf(first))

    /** The place of every stick, or [AWAY]. */
    internal val at get() = steps.last()
    internal val sticks get() = at.fold(0L) { sum, place -> if (place == AWAY) sum else sum or bits(place) }
    internal val moved get() = at.indices.count { at[it] != first[it] }
    internal var held by mutableStateOf<Int?>(null)
        private set
    private var refused by mutableIntStateOf(0)

    /** Lifts a stick, if one more may be moved. */
    internal fun lift(stick: Int): Boolean {
        hint.dismiss()
        val may = at[stick] != AWAY && (at[stick] != first[stick] || moved < task.moves)
        if (may) held = stick else refused++
        return may
    }

    /** Lays the lifted stick on a free place, or takes it off the board. */
    internal fun lay(place: Int): Boolean? {
        val stick = held ?: return null
        held = null
        if (place != AWAY && sticks shr place and 1 == 1L || (place == AWAY) != task.removes) return null
        steps = steps + listOf(at.toMutableList().also { it[stick] = place })
        val result = if (field.right(sticks)) true else if (moved == task.moves) false else null
        if (result != false) progressValue++
        return result
    }

    internal fun undo(all: Boolean) {
        held = null
        steps = if (all) steps.take(1) else steps.dropLast(1).ifEmpty { steps }
    }

    /** A stick that is not a part of the answer, and a place that waits for one. */
    internal fun next(): Pair<Int?, Int?> = at.indices.firstOrNull { at[it] != AWAY && task.goal shr at[it] and 1 == 0L } to (0 until field.places).firstOrNull { task.goal and sticks.inv() shr it and 1 == 1L }

    /** How the field lies in a room: the length of a stick, and where the corner is. */
    internal fun spread(wide: Float, tall: Float, most: Float): Triple<Float, Offset, Boolean> {
        val two = field is Exercise && wide < tall * 1.5f
        val all = field.shape(two) + field.fixed(two)
        val left = all.minOf { minOf(it.x1, it.x2) }
        val right = all.maxOf { maxOf(it.x1, it.x2) }
        val top = all.minOf { minOf(it.y1, it.y2) }
        val bottom = all.maxOf { maxOf(it.y1, it.y2) }
        val unit = minOf(wide * 0.88f / (right - left), tall * 0.84f / (bottom - top), most)
        return Triple(unit, Offset((wide - unit * (right + left)) / 2, (tall - unit * (bottom + top)) / 2), two)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val shake = rememberShake(refused)
        var finger by remember { mutableStateOf<Offset?>(null) }
        val help = if (hint.visible && !solved) next() else null
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(42.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    if (field is Net) Chip("עכשיו: ${field.whole(sticks).size}", Color(0xFFE3F1FB), Modifier.answerClick(onPreview = {}) {})
                    Chip("${order.text}: $moved/${task.moves}", if (moved == task.moves && !solved) Color(0xFFFFD9CF) else Color(0xFFFFF0C2), Modifier.graphicsLayer { translationX = shake.value * 10.dp.toPx() }.answerClick(onPreview = { reader.preview(order) }) { reader.preview(order) })
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2F7F67), Color(0xFF1F5F50))))) {
                    val density = LocalDensity.current
                    val room = with(density) { Offset(maxWidth.toPx(), maxHeight.toPx()) }
                    val (unit, corner, two) = spread(room.x, room.y, with(density) { 120.dp.toPx() })
                    val shape = remember(two) { field.shape(two) }
                    val fixed = remember(two) { field.fixed(two) }
                    fun Seg.middle() = Offset((x1 + x2) / 2, (y1 + y2) / 2) * unit + corner
                    fun far(point: Offset, seg: Seg): Float {
                        val a = Offset(seg.x1, seg.y1) * unit + corner
                        val way = Offset(seg.x2 - seg.x1, seg.y2 - seg.y1) * unit
                        val part = (((point - a).x * way.x + (point - a).y * way.y) / way.getDistanceSquared()).coerceIn(0f, 1f)
                        return (point - a - way * part).getDistance()
                    }

                    fun stick(point: Offset) = at.indices.filter { at[it] != AWAY }.minByOrNull { far(point, shape[at[it]]) }?.takeIf { far(point, shape[at[it]]) < unit * 0.42f }
                    fun free(point: Offset) = (0 until field.places).filter { sticks shr it and 1 == 0L || at[held ?: 0] == it }.minByOrNull { far(point, shape[it]) }?.takeIf { far(point, shape[it]) < unit * 0.5f }
                    fun put(point: Offset) {
                        val stick = held ?: return
                        val place = free(point)
                        if (task.removes) lay(AWAY)?.let(answer) else if (place == null || place == at[stick]) held = null else lay(place)?.let(answer)
                    }
                    Box(
                        Modifier.fillMaxSize().teaches("stick", !solved) {
                            val start = shape[at.first { it != AWAY }].middle()
                            listOf(start, start + Offset(unit, -unit) * 0.8f)
                        }.pointerInput(solved, unit) {
                            if (!solved) detectTapGestures { point ->
                                val touched = stick(point)
                                if (task.removes) {
                                    if (touched != null && lift(touched)) lay(AWAY)?.let(answer)
                                } else if (held == null || touched != null && touched != held) touched?.let(::lift) else put(point)
                            }
                        }.pointerInput(solved, unit, 1) {
                            if (!solved) detectDragGestures(
                                onDragStart = { start ->
                                    held = null
                                    if (stick(start)?.let(::lift) == true) finger = start
                                },
                                onDragEnd = {
                                    finger?.let(::put)
                                    finger = null
                                },
                                onDragCancel = {
                                    held = null
                                    finger = null
                                },
                            ) { change, drag ->
                                change.consume()
                                finger = finger?.plus(drag)
                            }
                        }.testTag("sticks"),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            felt()
                            if (field is Net) for ((i, face) in field.faces.withIndex()) if (face and sticks == face) fill(field.outlines[i], unit, corner, fills[i % fills.size].copy(alpha = if (solved) 0.6f + 0.2f * sin(clock.floatValue * 4 + i) else 0.28f))
                            if (solved && field is Fish) field.scales(sticks)?.let { body ->
                                fill(body, unit, corner, Color(0xFFFF9F45))
                                val eye = Offset((body[0].first + body[2].first) / 2 + 0.25f, body[0].second - 0.12f) * unit + corner
                                drawCircle(Color.White, unit * 0.13f, eye)
                                drawCircle(Color(0xFF17332C), unit * 0.07f, eye + Offset(unit * 0.03f, 0f))
                                for (i in 0..3) {
                                    val up = (clock.floatValue * 0.5f + i * 0.27f) % 1
                                    drawCircle(Color.White.copy(alpha = 0.7f * (1 - up)), unit * (0.05f + 0.02f * i), Offset(body[0].first + 0.2f + 0.1f * i, body[0].second - up * 1.2f) * unit + corner, style = Stroke(2.dp.toPx()))
                                }
                            }
                            for ((i, seg) in shape.withIndex()) {
                                val lit = held != null && (sticks shr i and 1 == 0L) || help?.second == i && !task.removes
                                rod(seg, unit, corner, if (help?.second == i) Color(0xCCFFC23C) else Color.White.copy(alpha = if (lit) 0.4f else 0.13f))
                            }
                            for (seg in fixed) stick(seg.middle(), seg, unit, Color(0xFFD9B48A), 0f)
                        }
                        for (i in at.indices) {
                            val place = at[i]
                            val seg = shape[if (place == AWAY) first[i] else place]
                            val lifted = held == i
                            val goal = if (place == AWAY) Offset(room.x * 0.5f, -unit) else seg.middle()
                            val spot by animateOffsetAsState(goal, tween(320), label = "stick")
                            // A stick has no front, so it never turns more than a quarter.
                            val angle by animateFloatAsState(atan2(seg.y2 - seg.y1, seg.x2 - seg.x1) * 57.29578f, tween(320), label = "angle")
                            Canvas(Modifier.fillMaxSize()) {
                                val middle = finger?.takeIf { lifted } ?: spot
                                val long = hypot(seg.x2 - seg.x1, seg.y2 - seg.y1) / 2
                                val wave = if (solved) sin(clock.floatValue * 5 + i) * 3 else 0f
                                rotate(angle + wave, middle) { stick(middle, Seg(-long, 0f, long, 0f), unit, colors[i % colors.size], if (lifted) 1f else 0f, help?.first == i) }
                            }
                        }
                    }
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(52.dp), Arrangement.spacedBy(8.dp)) {
                    Command(back, Color(0xFFE6E0F5), steps.size > 1, Modifier.weight(1f).testTag("undo"), reader) { undo(false) }
                    Command(restart, Color(0xFFE6E0F5), steps.size > 1, Modifier.weight(1f).testTag("restart"), reader) { undo(true) }
                }
            }
        }
    }

    @Composable
    private fun Chip(text: String, color: Color, modifier: Modifier) = Line(rtl(text), 19.sp, modifier.background(color, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp), lines = 1)

    private fun DrawScope.felt() {
        for (i in 0..60) drawCircle(Color.White.copy(alpha = 0.04f), (6 + i % 5 * 5).dp.toPx(), Offset(size.width * ((i * 37 % 101) / 101f), size.height * ((i * 53 % 97) / 97f)))
    }

    private fun DrawScope.fill(way: List<Pair<Float, Float>>, unit: Float, corner: Offset, color: Color) = drawPath(Path().apply {
        for ((i, point) in way.withIndex()) if (i == 0) moveTo(point.first * unit + corner.x, point.second * unit + corner.y) else lineTo(point.first * unit + corner.x, point.second * unit + corner.y)
        close()
    }, color)

    /** A place without a stick. */
    private fun DrawScope.rod(seg: Seg, unit: Float, corner: Offset, color: Color) {
        val from = Offset(seg.x1, seg.y1) * unit + corner
        val way = Offset(seg.x2 - seg.x1, seg.y2 - seg.y1) * unit
        drawLine(color, from + way * 0.14f, from + way * 0.86f, unit * 0.13f, StrokeCap.Round)
    }

    /** A wooden stick around [middle]. */
    private fun DrawScope.stick(middle: Offset, seg: Seg, unit: Float, color: Color, high: Float, lit: Boolean = false) {
        val way = Offset(seg.x2 - seg.x1, seg.y2 - seg.y1) * unit * (0.41f + 0.03f * high)
        val thick = unit * (0.15f + 0.03f * high)
        val drop = Offset(0f, unit * (0.03f + 0.1f * high))
        drawLine(Color(0x55000000), middle - way + drop, middle + way + drop, thick, StrokeCap.Round)
        if (lit) drawLine(Color(0xFFFFE08A), middle - way, middle + way, thick * 1.7f, StrokeCap.Round)
        drawLine(lerp(color, Color.Black, 0.25f), middle - way, middle + way, thick, StrokeCap.Round)
        drawLine(color, middle - way, middle + way, thick * 0.74f, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.45f), middle - way * 0.86f, middle + way * 0.86f, thick * 0.18f, StrokeCap.Round)
    }
}
