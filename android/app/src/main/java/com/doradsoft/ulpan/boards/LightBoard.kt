package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val navy = Color(0xFF1B2149)
private val gold = Color(0xFFFFCC4D)
private enum class Lantern(val label: String, val color: Color) {
    SUN("שמש זהובה", gold), DROP("טיפה כחולה", Color(0xFF61B9FF)),
    LEAF("עלה ירוק", Color(0xFF9CDE62)), STAR("כוכב סגול", Color(0xFFC490FF)),
    HEART("לב אדום", Color(0xFFFF797D)), DIAMOND("יהלום בצבע מנטה", Color(0xFF51E4C9)),
}

@Composable
internal fun LightBoard(run: LightSequenceRound, glowing: Int?, best: Int, solved: Boolean, answer: (Boolean) -> Unit) {
    val phase = if (solved) LightPhase.FINISHED else run.phase
    val active = phase == LightPhase.SHOWING || phase == LightPhase.RECALL
    val length = run.sequence.size
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Label("אורך הרצף $length", Modifier.weight(1f).background(Color(0xFFE7DEFF), CircleShape).padding(5.dp))
            Label("השיא שלכם $best", Modifier.weight(1f).background(Color(0xFFFFEDC1), CircleShape)
                .testTag("lights-best").padding(5.dp))
        }
        val message = when (phase) {
            LightPhase.READY -> "מוכנים?"
            LightPhase.SHOWING -> "עכשיו מתבוננים"
            LightPhase.RECALL -> "תורכם · ${run.entered} מתוך $length"
            LightPhase.MISSED, LightPhase.FINISHED -> "אורך הרצף שזכרתם · ${run.recalled}"
        }
        Label(message, Modifier.fillMaxWidth().height(34.dp).testTag("lights-status")
            .semantics { liveRegion = LiveRegionMode.Polite }, if (phase == LightPhase.MISSED) Color(0xFF9B431F) else Teal)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val count = run.pattern.buttons
            val columns = if (count == 4) 2 else 3
            val rows = count / columns
            val side = minOf((maxWidth - 20.dp) / columns, (maxHeight - 20.dp) / rows, 210.dp)
            val frame = RoundedCornerShape(32.dp)
            Column(Modifier.testTag("lights-board").background(Brush.verticalGradient(listOf(Color(0xFF383C75), navy)), frame)
                .border(2.dp, Color(0xFF575E98), frame).padding(10.dp)) {
                repeat(rows) { row ->
                    Row {
                        repeat(columns) { column ->
                            val index = row * columns + column
                            LanternButton(index, index == glowing, phase == LightPhase.RECALL, Modifier.size(side)) {
                                run.onNumber(index)?.let(answer)
                            }
                        }
                    }
                }
            }
        }
        if (!solved) {
            Row(Modifier.widthIn(max = 500.dp).fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val title = when (phase) {
                    LightPhase.READY -> "מתחילים"
                    LightPhase.MISSED -> "משחק חדש"
                    else -> "שוב מהתחלה"
                }
                Pressable(Modifier.weight(1f), Teal, Ink, tag = if (active) "lights-replay" else "lights-start",
                    onClick = { if (active) run.replay() else run.start() }) {
                    Label(title, Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 6.dp), Color.White)
                }
                if (phase != LightPhase.READY) {
                    Pressable(Modifier.weight(1f), Color.White, Teal, tag = "lights-finish",
                        onClick = { run.finish()?.let(answer) }) {
                        Label("סיום המשחק", Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier, color: Color = Ink) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 21.sp, .5.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center))
    }
}

@Composable
private fun LanternButton(index: Int, lit: Boolean, enabled: Boolean, modifier: Modifier, tap: () -> Unit) {
    val lamp = Lantern.entries[index]
    Box(modifier.testTag("light-$index").clip(RoundedCornerShape(16.dp))
        .clickable(enabled = enabled, role = Role.Button, onClick = tap)
        .semantics {
            contentDescription = "${index + 1}, ${lamp.label}"
            stateDescription = if (lit) "מואר" else "כבוי"
            selected = lit
        }) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension * .424f
            val color = lamp.color
            if (lit) drawCircle(Brush.radialGradient(listOf(Color.White, color, Color.Transparent),
                radius = size.minDimension / 2))
            drawCircle(navy, radius, center + Offset(0f, radius * .07f))
            drawCircle(if (lit) Color.White else color.copy(alpha = .68f), radius)
            val fill = if (lit) listOf(Color.White, color) else listOf(lerp(navy, color, .33f), navy)
            drawCircle(Brush.radialGradient(fill, center, radius), radius * if (lit) .88f else .925f)
            lampShape(lamp, if (lit) navy else color, radius * if (lit) .72f else .61f)
        }
        Box(Modifier.align(Alignment.TopStart).padding(3.dp).size(25.dp)
            .background(if (lit) Color.White else lamp.color, CircleShape).clearAndSetSemantics {},
            contentAlignment = Alignment.Center) {
            Text("${index + 1}", color = navy, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}

private fun DrawScope.lampShape(lamp: Lantern, ink: Color, radius: Float) {
    fun point(x: Float, y: Float) = center + Offset(x, y) * radius
    fun stroke(from: Offset, to: Offset, color: Color = ink) =
        drawLine(color, from, to, radius * .11f, StrokeCap.Round)
    val cut = if (ink == navy) lamp.color else navy
    val path = Path()
    fun move(x: Float, y: Float) = path.moveTo(point(x, y).x, point(x, y).y)
    fun curve(a: Offset, b: Offset, end: Offset) = path.cubicTo(a.x, a.y, b.x, b.y, end.x, end.y)
    when (lamp) {
        Lantern.SUN -> {
            drawCircle(ink, radius * .58f)
            repeat(8) { i ->
                val angle = PI.toFloat() * i / 4
                val ray = Offset(cos(angle), sin(angle)) * radius
                stroke(center + ray * .76f, center + ray)
            }
        }
        Lantern.DROP -> {
            move(0f, -1f)
            curve(point(-.35f, -.46f), point(-.7f, -.12f), point(-.7f, .24f))
            curve(point(-.7f, 1.22f), point(.7f, 1.22f), point(.7f, .24f))
            curve(point(.7f, -.12f), point(.35f, -.46f), point(0f, -1f))
            drawPath(path, ink)
            drawCircle(cut, radius * .12f, point(-.36f, .22f))
        }
        Lantern.LEAF -> {
            move(.84f, -.87f)
            curve(point(-.4f, -.76f), point(-1.02f, -.47f), point(-.62f, .62f))
            curve(point(.45f, 1.02f), point(.83f, .24f), point(.84f, -.87f))
            drawPath(path, ink)
            stroke(point(-.85f, .85f), point(-.57f, .57f))
            stroke(point(-.62f, .62f), point(.44f, -.45f), cut)
            stroke(point(-.04f, .03f), point(-.07f, -.35f), cut)
        }
        Lantern.STAR -> {
            repeat(10) { i ->
                val angle = PI.toFloat() * (i * .2f - .5f)
                val vertex = center + Offset(cos(angle), sin(angle)) * radius * if (i % 2 == 0) 1f else .47f
                if (i == 0) path.moveTo(vertex.x, vertex.y) else path.lineTo(vertex.x, vertex.y)
            }
            path.close()
            drawPath(path, ink)
        }
        Lantern.HEART -> {
            move(0f, .9f)
            for (x in listOf(-1f, 1f)) {
                if (x > 0) move(0f, .9f)
                curve(point(.22f * x, .64f), point(.98f * x, .16f), point(.98f * x, -.33f))
                curve(point(.98f * x, -.96f), point(.26f * x, -.96f), point(0f, -.49f))
                path.close()
            }
            drawPath(path, ink)
        }
        Lantern.DIAMOND -> {
            move(0f, -1f)
            path.lineTo(point(.86f, 0f).x, center.y)
            path.lineTo(center.x, point(0f, 1f).y)
            path.lineTo(point(-.86f, 0f).x, center.y)
            path.close()
            drawPath(path, ink)
            stroke(point(-.79f, 0f), point(.79f, 0f), cut)
            stroke(point(0f, -.95f), point(0f, .95f), cut)
        }
    }
}
