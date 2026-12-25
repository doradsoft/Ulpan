package com.doradsoft.ulpan.tzitzit

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import kotlin.math.abs
import kotlin.math.sin

private val whoseQuestion = Reading("ל|פי מי כור|כים?", "le|fˈi mˈi koʁ|χˈim")
private val windQuestion = Reading("כור|כים ל|בן ותכ|לת", "koʁ|χˈim la|vˈan utχˈe|let")
private val nowWhite = Reading("עכ|שיו ל|בן", "ʔaχ|ʃˈav la|vˈan")
private val nowBlue = Reading("עכ|שיו תכ|לת", "ʔaχ|ʃˈav tχˈe|let")
private val white = Reading("חוט ל|בן", "χˈut la|vˈan")
private val blue = Reading("חוט תכ|לת", "χˈut tχˈe|let")
private val finished = Reading("פתיל תכ|לת!", "ptˈil tχˈe|let")
private val blueShade = Color(0xFF17326E)
private val blueColor = Color(0xFF2F62C4)

/**
 * A way to wind with תכלת. [ends] of the eight ends are blue, and a turn of [groups] is true when it is blue. [knots] close every group,
 * and by the רמב״ם there are only small spaces. The numbers of the parts are [big] and [teen]. Keep in sync with SwiftUI.
 */
internal enum class Tekhelet(val title: Reading, val ends: Int, val groups: List<List<Boolean>>, val knots: Boolean, val big: IntRange, val teen: IntRange, val rule: String) {
    RAMBAM(Reading("ל|פי ה|רמ|ב״ם", "le|fˈi ha|ʁam|bˈam"), 1, listOf(listOf(false, true, true)) + List(5) { List(3) { true } } + listOf(listOf(true, true, false)), false, 0..2, 3..6,
        "קצה אחד תכלת. הכריכה הראשונה והאחרונה לבנות, והשאר תכלת"),
    RAAVAD(Reading("ל|פי ה|ר|א|ב״ד", "le|fˈi ha|ʁa|ʔa|vˈad"), 2, List(4) { List(7) { it % 2 == 1 } }, true, 0..1, 2..3, "שני קצוות תכלת. לבן ותכלת לסירוגין, פותחים ומסיימים בלבן"),
    TOSAFOT(Reading("ל|פי תו|ס|פות", "le|fˈi to|sa|fˈot"), 4, List(3) { List(6) { it >= 3 } } + listOf(List(3) { false }), true, 0..1, 1..3, "ארבעה קצוות תכלת. שלוש כריכות לבנות, שלוש תכלת, ומסיימים בלבן"),
    GRA(Reading("ל|פי ה|גר״א", "le|fˈi ha|ɡʁˈa"), 2, List(3) { List(12) { it / 3 % 2 == 1 } } + listOf(List(3) { false }), true, 0..0, 2..3, "שני קצוות תכלת. שלוש כריכות לבנות, שלוש תכלת, ומסיימים בלבן"),
}

/** The player chooses whose way to follow, and winds white and blue strings by it. A younger player sees the finished cord beside. */
internal class TekheletRound(private val teen: Boolean) : Challenge {
    internal var custom by mutableStateOf<Tekhelet?>(null)
        private set
    /** How many turns are around the cord. */
    internal var done by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    override val question get() = if (custom == null) whoseQuestion else windQuestion
    override val source get() = custom?.rule ?: "לכל שיטה מספר משלה של חוטי תכלת וסדר כריכות משלה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = Tekhelet.entries.map { it.title } + listOf(whoseQuestion, windQuestion, nowWhite, nowBlue, white, blue)
    override val completionReading get() = finished
    override val missReading get() = missed
    override val varietyKey get() = "tekhelet"
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = if (custom == null) 0 else 1 + done

    private val all get() = custom!!.groups.flatten()
    private val end get() = custom!!.let { it.groups.take((if (teen) it.teen else it.big).last + 1).sumOf { group -> group.size } }
    /** The color of the next turn, or null when the part of the player is done. */
    internal val next get() = if (custom == null || done == end) null else all[done]

    internal fun choose(way: Tekhelet) {
        hint.dismiss()
        custom = way
        done = way.groups.take((if (teen) way.teen else way.big).first).sumOf { it.size }
    }

    /** One turn with the [tinted] string or with the white one. */
    internal fun wind(tinted: Boolean): Boolean? {
        val right = next ?: return null
        hint.dismiss()
        if (tinted != right) {
            missed = if (right) nowBlue else nowWhite
            attempt++
            return false
        }
        done++
        return if (done == end) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val way = custom
            if (way == null) Ways(reader) else Cord(way, solved, reader, answer)
        }
    }

    @Composable
    private fun Ways(reader: BoardReader<Reading>) = BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
        val columns = if (maxWidth > 620.dp) 4 else 2
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
            for (row in Tekhelet.entries.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                for (way in row.reversed()) Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(paperOfCord).border(if (hint.visible) 5.dp else 2.dp, Color(if (hint.visible) 0xFFE79D13 else 0xFFDFD5BF), RoundedCornerShape(22.dp))
                    .answerClick(onPreview = { reader.preview(way.title) }) {
                        choose(way)
                        reader.preview(way.title)
                    }.testTag("way-$way").padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.fillMaxWidth().weight(1f)) { cord(way, way.groups.sumOf { it.size }) }
                    Line(way.title.text, 20.sp, Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(12.dp)).padding(vertical = 5.dp), Color.White, 1)
                }
            }
        }
    }

    @Composable
    private fun Cord(way: Tekhelet, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shake = rememberShake(attempt)
        var finger by remember { mutableStateOf<Offset?>(null) }
        var held by remember { mutableStateOf(false) }
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Line(way.title.text, 22.sp, Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(way.title) }) { reader.preview(way.title) }.padding(vertical = 6.dp).testTag("title"), Color.White, 1)
            Row(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(paperOfCord)) {
                Box(Modifier.weight(1f).fillMaxHeight().graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }
                    .teaches("tekhelet", !solved, 0.84f to 0.8f, 0.2f to 0.6f, 0.8f to 0.55f).pointerInput(solved) {
                        if (solved) return@pointerInput
                        var side = 0
                        var wrong = false
                        detectDragGestures(onDragStart = {
                            // The blue string is on the left and the white one on the right.
                            held = it.x < size.width / 2
                            side = if (held) -1 else 1
                            wrong = false
                            finger = it
                            reader.preview(if (held) blue else white)
                        }, onDragCancel = { finger = null }, onDragEnd = { finger = null }) { change, _ ->
                            change.consume()
                            if (wrong) return@detectDragGestures
                            finger = change.position
                            // A turn is a pass over the middle, a little beyond it.
                            val away = change.position.x - size.width / 2
                            if (abs(away) > 14.dp.toPx() && (if (away < 0) -1 else 1) != side) {
                                side = -side
                                val result = wind(held)
                                if (result == false) {
                                    wrong = true
                                    finger = null
                                }
                                act(result)
                            }
                        }
                    }) {
                    Canvas(Modifier.fillMaxSize().testTag("cord").semantics { contentDescription = "$done" }) {
                        val at = cord(way, if (solved) way.groups.sumOf { it.size } else done, solved)
                        if (!solved) for (tinted in listOf(true, false)) {
                            val rest = Offset(size.width * if (tinted) 0.16f else 0.84f, size.height * 0.8f)
                            val end = finger?.takeIf { held == tinted } ?: rest
                            val from = Offset(center.x + if (end.x < center.x) -wideOfCord * 0.5f else wideOfCord * 0.5f, at)
                            for ((color, line) in listOf((if (tinted) blueShade else stringShade) to 0.26f, (if (tinted) blueColor else Color.White) to 0.18f)) drawPath(Path().apply {
                                moveTo(from.x, from.y)
                                quadraticTo((from.x + end.x) / 2, maxOf(from.y, end.y), end.x, end.y)
                            }, color, style = Stroke(wideOfCord * line, cap = StrokeCap.Round))
                        }
                    }
                    if (!solved) for (tinted in listOf(true, false)) Box(Modifier.align(if (tinted) Alignment.BottomStart else Alignment.BottomEnd).fillMaxWidth(0.32f).fillMaxHeight(0.32f).answerClick(onPreview = { reader.preview(if (tinted) blue else white) }) { act(wind(tinted)) }
                        .testTag(if (tinted) "blue" else "white").semantics { contentDescription = (if (tinted) blue else white).text }, Alignment.Center) {
                        val lit = hint.visible && next == tinted
                        Box(Modifier.size(64.dp).background(if (tinted) blueColor else Color.White, CircleShape).border(if (lit) 6.dp else 3.dp, if (lit) Color(0xFFFFC23C) else if (tinted) blueShade else stringShade, CircleShape))
                    }
                }
                // The finished cord, with a mark beside the turn that is done now.
                if (!solved && (!teen || hint.visible)) Box(Modifier.width(92.dp).fillMaxHeight().background(Color(0x55FFFFFF)).testTag("model")) {
                    Canvas(Modifier.fillMaxSize()) {
                        cord(way, way.groups.sumOf { it.size })
                        val y = turnPlaces(way)[minOf(done, all.lastIndex)]
                        drawPath(Path().apply {
                            moveTo(center.x + wideOfCord * 0.75f, y)
                            lineTo(center.x + wideOfCord * 0.75f + 11.dp.toPx(), y - 8.dp.toPx())
                            lineTo(center.x + wideOfCord * 0.75f + 11.dp.toPx(), y + 8.dp.toPx())
                            close()
                        }, Color(0xFFE79D13))
                    }
                }
            }
        }
    }
}

private val paperOfCord = Brush.verticalGradient(listOf(Color(0xFF9CC79A), Color(0xFF6E9F74)))
private val DrawScope.wideOfCord get() = minOf(size.height * 0.075f, size.width * 0.3f)
private val DrawScope.topOfCord get() = size.height * 0.13f
private fun DrawScope.unitOfCord(way: Tekhelet) = size.height * 0.56f / (way.groups.sumOf { it.size } + (way.groups.size + 1) * if (way.knots) 1.5f else 0.6f)

/** The height of every turn. */
private fun DrawScope.turnPlaces(way: Tekhelet): List<Float> {
    val unit = unitOfCord(way)
    var y = topOfCord + unit
    return way.groups.flatMap { group ->
        y += unit * if (way.knots) 1.5f else 0.6f
        group.map { y.also { y += unit } + unit * 0.55f }
    }
}

/** A corner of a garment with [count] turns around its strings. Returns where the last turn ends. */
private fun DrawScope.cord(way: Tekhelet, count: Int, whole: Boolean = count == way.groups.sumOf { it.size }): Float {
    val wide = wideOfCord
    val top = topOfCord
    val unit = unitOfCord(way)
    cloth(top, Offset(center.x, top * 0.55f), wide * 0.3f)
    for (i in 0..7) {
        val x = center.x + (i - 3.5f) * wide * 0.13f
        val out = center.x + (i - 3.5f) * wide * 0.5f
        // The blue ends lie among the white ones.
        val tinted = i in listOf(3, 5, 1, 6).take(way.ends)
        for ((color, line) in listOf((if (tinted) blueShade else stringShade) to 0.24f, (if (tinted) blueColor else Color.White) to 0.17f)) drawPath(Path().apply {
            moveTo(x, top * 0.6f)
            lineTo(x, size.height * 0.72f)
            quadraticTo(x, size.height * 0.84f, out, size.height * 0.95f)
        }, color, style = Stroke(wide * line, cap = StrokeCap.Round))
    }
    val colors = way.groups.flatten()
    val places = turnPlaces(way)
    for (i in 0 until count) for ((color, line) in listOf((if (colors[i]) blueShade else stringShade) to 0.95f, (if (colors[i]) blueColor else Color.White) to 0.7f))
        drawLine(color, Offset(center.x - wide * 0.52f, places[i] + unit * 0.2f), Offset(center.x + wide * 0.52f, places[i] - unit * 0.2f), unit * line, StrokeCap.Round)
    if (way.knots) {
        var before = 0
        for (i in 0..way.groups.size) {
            if (count < before || i == way.groups.size && !whole) break
            val y = if (i < way.groups.size) places[before] - unit * 1.35f else places.last() + unit * 1.2f
            knot(Offset(center.x, y), wide)
            before += way.groups.getOrNull(i)?.size ?: 0
        }
    }
    return if (count == 0) places[0] - unit * 0.5f else places[count - 1] + unit * 0.3f
}
