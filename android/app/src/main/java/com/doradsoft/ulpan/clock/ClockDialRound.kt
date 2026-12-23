package com.doradsoft.ulpan.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.jigsaw.*
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun dialLabel(position: Int, minutes: Boolean): String = when {
    minutes -> (position * 5).toString().padStart(2, '0')
    position == 0 -> "12"
    else -> position.toString()
}

internal class ClockDialRound(
    val positions: List<Int>, val minutes: Boolean, random: Random,
) : ShadowRound(positions.size, random, "clock-dial") {
    override val minimumHeight = 530.dp
    override val question = if (minutes)
        Reading("ה|ני|חו את ה|ד|קות במ|קו|מן", "ha|nˈi|χu ʔet ha|da|kˈot bim|ko|mˈan")
    else Reading("ה|ני|חו את ה|ש|עות במ|קו|מן", "ha|nˈi|χu ʔet ha|ʃa|ʔˈot bim|ko|mˈan")
    override val instruction = "גררו מספר או בחרו בו"
    override val selectedInstruction = "בחרו מקום על השעון"
    override val source = if (minutes) "מתחילים ב־00 למעלה וסופרים בקפיצות של חמש דקות"
        else "מתחילים ב־12 למעלה וממשיכים ימינה לשעה אחת"
    private val color = if (minutes) MinuteColor else HourColor
    private val labels = positions.map { dialLabel(it, minutes) }
    private val spoken = labels.map { if (it == "00") Reading("א|פס", "ʔˈe|fes") else numberReading(it.toInt()) }
    override fun pieceReading(id: Int) = spoken[id]
    override fun hintLabel(id: Int) = pieceReading(id)
    override fun placeName(id: Int) = "בכיוון השעה ${dialLabel(positions[id], false)}"
    override fun layout(width: Float, height: Float, dp: Float) = dialLayout(width, height, dp, positions, 12)

    @Composable
    override fun Background(modifier: Modifier) {
        ClockBoard(modifier, minutes, positions)
        Box(modifier, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize(.44f)) {
                val r = size.minDimension / 2
                drawArc(color, 205f, 130f, false, style = Stroke(.065f*r, cap = StrokeCap.Round))
                val tip = center + direction(65f) * r
                for (angle in listOf(5f, -55f)) {
                    drawLine(color, tip, tip + direction(angle) * (.22f*r), .065f*r, StrokeCap.Round)
                }
            }
            ClockText(AnnotatedString(if (minutes) "דקות" else "שעות"),
                Modifier.fillMaxWidth(.42f), color, 34)
        }
    }

    @Composable
    override fun Piece(id: Int, selected: Boolean, modifier: Modifier) {
        val rim = if (selected) Color(0xFFFFBD32) else Color.White
        DialChip(labels[id], modifier, color, Color.White, rim, selected)
    }

    @Composable
    override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) {
        val background = when {
            filled -> color
            wrong -> Color(0xFFFFD9CD)
            hint -> Color(0xFFFFE6A7)
            else -> Color(0xFFEFE8D8)
        }
        val rim = when {
            filled -> Color.White
            wrong -> Color(0xFFB6341E)
            hint -> Color(0xFFFFB936)
            else -> Color(0xFFB39A74)
        }
        DialChip(if (filled || hint) labels[id] else "", modifier, background,
            if (filled) Color.White else color, rim, wrong)
    }
}

@Composable
internal fun ClockBoard(
    modifier: Modifier, minutes: Boolean = false, missing: List<Int> = emptyList(),
    accent: (Int) -> Color? = { null },
) {
    BoxWithConstraints(modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
        val board = Rect(Offset.Zero, Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
        Canvas(Modifier.fillMaxSize()) {
            clockRim()
            val r = size.minDimension / 2
            for (i in 0 until 60) {
                val v = direction(i * 6f) * r
                val major = i % 5 == 0
                drawLine(if (major) MinuteColor else Color(0xFFA99073),
                    center + v * (if (major) .635f else .665f), center + v * .69f,
                    r * if (major) .019f else .008f, StrokeCap.Round)
            }
        }
        for (position in 0..11) {
            val emphasis = accent(position)
            if (position in missing) {
                if (emphasis != null) {
                    DialChip("", puzzleArea(dialSlot(board, position, 12)), Color.Transparent, emphasis, emphasis, true)
                }
                continue
            }
            val ink = if (minutes) MinuteColor else HourColor
            DialChip(dialLabel(position, minutes), puzzleArea(dialSlot(board, position, 12)),
                Color.White, emphasis ?: ink, emphasis ?: ink, emphasis != null)
        }
    }
}

@Composable
private fun DialChip(
    label: String, modifier: Modifier, fill: Color, ink: Color, rim: Color, highlighted: Boolean,
) {
    val width = if (highlighted) 4.dp else 1.5.dp
    ClockText(AnnotatedString(label), modifier.background(fill, CircleShape)
        .border(width, rim, CircleShape).padding(4.dp), ink, 38, digits = true)
}
