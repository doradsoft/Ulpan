package com.doradsoft.ulpan.clock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.abs
import kotlin.random.Random

private val turnOn = Reading("סוב|בו את המ|חוג עד ה|סוף", "sov|vˈu ʔˈet ham|χˈoɡ ʔˈad ha|sˈof")
private val turnBack = Reading("סוב|בו את המ|חוג א|חו|רה", "sov|vˈu ʔˈet ham|χˈoɡ ʔa|χˈo|ʁa")

internal fun dialRounds(level: Difficulty, random: Random): List<Challenge> {
    if (level != Difficulty.TEEN) return journeyRounds(level, random).map { DialRound(it as JourneyRound) }
    fun five(from: Int, to: Int) = random.nextInt(from / 5, to / 5 + 1) * 5
    fun one(missing: Missing, story: Story, hour: IntRange, minute: Int, vararg lengths: Int) =
        DialRound(JourneyRound(missing, story, hour.random(random) * 60 + minute, lengths.toList(), 5, false))
    val stories = listOf(Story.TRAIN, Story.BREAD, Story.RIDE, Story.MATCH, Story.BOOK).shuffled(random)
    return listOf(one(Missing.END, stories[0], 8..10, five(25, 50), five(65, 100)), one(Missing.LENGTH, stories[1], 13..15, five(20, 50), five(35, 55)),
        one(Missing.START, Story.CANDLES, 15..16, five(35, 55), five(35, 80)), one(Missing.END, Story.ERRAND, 13..15, five(5, 50), five(15, 25), five(35, 55)),
        one(Missing.LENGTH, stories[2], 8..10, five(20, 50), five(65, 95)))
}

/**
 * The same stories as on the road of time, on a clock with hands. The time that passes is a slice of the dial: a quarter of the
 * dial is a quarter of an hour, and a second hour lies in an inner ring. Keep in sync with SwiftUI.
 */
internal class DialRound(val trip: JourneyRound) : Challenge by trip {
    override val question = when (trip.missing) {
        Missing.END -> turnOn
        Missing.START -> turnBack
        Missing.LENGTH -> trip.question
    }
    override val source = when (trip.missing) {
        Missing.LENGTH -> "הניחו פרוסות זמן עד שעת הסיום"
        else -> "הפרוסה הצבעונית מראה כמה זמן עבר"
    }
    override val minimumHeight = 580.dp

    /** The hand was let go. Too much is a miss, and too little waits for more. */
    internal fun letGo(): Boolean? {
        val way = if (trip.missing == Missing.START) -1 else 1
        val rest = (trip.goal - trip.at) * way
        return if (rest == 0) true else if (rest < 0) false else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            val slices = trip.missing == Missing.LENGTH && !solved
            if (maxWidth > 560.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                    trip.Lines(solved, reader, words = true)
                    if (slices) Tray(reader, answer)
                }
                Dial(solved, reader, answer, minOf(this@BoxWithConstraints.maxHeight, this@BoxWithConstraints.maxWidth * 0.52f))
            } else Column(Modifier.fillMaxSize(), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
                trip.Lines(solved, reader, words = true)
                Dial(solved, reader, answer, minOf(this@BoxWithConstraints.maxWidth, this@BoxWithConstraints.maxHeight - if (slices) 240.dp else 140.dp))
                if (slices) Tray(reader, answer)
            }
        }
    }

    @Composable
    private fun Dial(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit, side: Dp) {
        val hint = trip.hint.visible
        val now = if (solved) trip.goal else trip.at
        val place by animateFloatAsState(now.toFloat(), tween(if (trip.missing == Missing.LENGTH) 500 else 60), label = "place")
        val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        } }
        Canvas(Modifier.size(side).testTag("dial").semantics { stateDescription = ClockTime(now.mod(720)).digital }.pointerInput(solved) {
            if (solved || trip.missing == Missing.LENGTH) return@pointerInput
            awaitEachGesture {
                val centre = Offset(size.width / 2f, size.height / 2f)
                val down = awaitFirstDown()
                down.consume()
                var angle = (down.position - centre).angle()
                // The hand turns as far as the finger, from where it was.
                var turned = trip.at.toFloat()
                drag(down.id) { change ->
                    val next = (change.position - centre).angle()
                    if (change.positionChange() != Offset.Zero && (change.position - centre).getDistance() > size.width * 0.06f) {
                        turned += ((next - angle + 540f).mod(360f) - 180f) / 6f
                        turned = turned.coerceIn(trip.from.toFloat(), trip.to.toFloat())
                        trip.hold(turned)
                    }
                    angle = next
                    change.consume()
                }
                letGo()?.let(answer)
            }
        }) {
            val r = size.minDimension / 2
            clockRim()
            val runs = if (trip.missing == Missing.LENGTH && !solved) trip.laid.map { it to timePieces.getValue(it) }
                else if (trip.lengths.size > 1 && solved) trip.lengths.zip(listOf(timePieces.getValue(30), timePieces.getValue(15)))
                else listOf(null to timePieces.getValue(30))
            var walked = 0f
            for ((length, color) in runs) {
                val piece = length?.toFloat() ?: (place - trip.anchor)
                slice(trip.anchor, walked, piece, r, color.copy(alpha = 0.55f), null)
                walked += piece
            }
            if (hint) slice(trip.anchor, 0f, (trip.goal - trip.anchor).toFloat(), r, Color(0xFFE79D13), Stroke(r * 0.03f))
            for (i in 0 until 60) {
                val major = i % 5 == 0
                drawLine(if (major) MinuteColor else Color(0xFF957D60), center + direction(i * 6f) * (r * if (major) 0.76f else 0.8f),
                    center + direction(i * 6f) * (r * 0.835f), r * if (major) 0.023f else 0.009f, StrokeCap.Round)
                // TEEN has no numerals, as in the clock game.
                if (major && (trip.step > 5 || hint)) {
                    val at = center + direction(i * 6f) * (r * 0.64f)
                    paint.textSize = r * if (i % 15 == 0) 0.19f else 0.16f
                    paint.color = HourColor.toArgb()
                    drawContext.canvas.nativeCanvas.drawText("${if (i == 0) 12 else i / 5}", at.x, at.y - (paint.ascent() + paint.descent()) / 2, paint)
                }
            }
            hand(place / 2, 0.48f, 0.047f, HourColor, Color(0xFF2CB5A1))
            hand(place * 6, 0.805f, 0.027f, MinuteColor, Color(0xFFFF9842))
            clockPin()
        }
    }

    /** The slices of time, in the shape that they have on the dial. */
    @Composable
    private fun Tray(reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        Row(Modifier.widthIn(max = 460.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            val next = trip.pieces.firstOrNull { trip.at + it <= trip.end }
            for (piece in trip.pieces) {
                val lit = trip.hint.visible && piece == next
                val words = lengthOfTime(piece)
                val shape = RoundedCornerShape(16.dp)
                Column(Modifier.weight(1f, fill = false).widthIn(max = 110.dp).fillMaxWidth().height(88.dp).clip(shape).background(Color.White)
                    .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFFDFD5BF), shape)
                    .answerClick(onPreview = { reader.preview(words) }) {
                        val done = trip.lay(piece)
                        if (done == null) reader.preview(words) else answer(done)
                    }.testTag("slice-$piece").padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(48.dp)) {
                        drawCircle(Color(0xFFF1E9DA))
                        drawArc(timePieces.getValue(piece), -90f, piece * 6f, true)
                    }
                    Text("$piece דק׳", color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 20.sp, maxLines = 1)
                }
            }
            if (trip.laid.isNotEmpty()) Column(Modifier.weight(1f, fill = false).widthIn(max = 110.dp).fillMaxWidth().height(88.dp).clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFFE1D3)).answerClick { trip.lift(trip.laid.lastIndex)?.let(answer) }.testTag("slice-back"), Arrangement.Center, Alignment.CenterHorizontally) {
                Text("↶", color = MinuteColor, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp)
                Text("חזרה", color = MinuteColor, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 20.sp)
            }
        }
    }
}

/** A slice of the dial, [from] minutes after the start and as long as [length]. Every full hour goes to a smaller ring. */
private fun DrawScope.slice(start: Int, from: Float, length: Float, r: Float, color: Color, stroke: Stroke?) {
    var at = from
    var rest = length
    while (abs(rest) > 0.01f) {
        val ring = (abs(at) / 60).toInt()
        val part = if (rest > 0) minOf(rest, 60 * (ring + 1) - at) else maxOf(rest, -60f * (ring + 1) - at)
        val radius = r * (0.74f - 0.2f * ring).coerceAtLeast(0.2f)
        val box = Size(radius * 2, radius * 2)
        val corner = center - Offset(radius, radius)
        val begin = (start + at) * 6 - 90
        if (stroke == null) drawArc(color, begin, part * 6, true, corner, box) else drawArc(color, begin, part * 6, true, corner, box, style = stroke)
        at += part
        rest -= part
    }
}
