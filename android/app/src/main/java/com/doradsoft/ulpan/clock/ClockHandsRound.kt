package com.doradsoft.ulpan.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.jigsaw.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/** The first two slots belong to the short and long hand. The other ten are valid
 * places to try, giving the same retry feedback as a misplaced puzzle piece. */
internal class ClockHandLayout(
    private val target: ClockTime, private val marks: List<Int>, width: Float, height: Float, dp: Float,
) : PuzzleGeometry {
    private val dial = dialLayout(width, height, dp, marks.take(2), 12)
    val board = dial.board
    override val pockets = dial.pockets
    override val places = marks.map { dialSlot(board, it, 12) }

    override fun dropAt(point: Offset, piece: Int): Int? {
        val offset = point - board.center
        val radius = offset.getDistance() / (board.width / 2)
        if (radius !in .18f..1.04f) return null
        val angle = offset.angle()
        // Accept dragging to the actual short-hand tip between numbers, as well
        // as dropping on the hour numeral. The latter is also the tap target.
        if (piece == 0 && radius < .69f && abs((angle - target.hourAngle + 540f) % 360f - 180f) <= 12f) return 0
        return marks.indexOf((angle / 30f).roundToInt().mod(12))
    }
}

internal class ClockHandsRound(
    val target: ClockTime, random: Random, val hideNumerals: Boolean = false,
) : PuzzleRound<ClockHandLayout>("clock-hand") {
    private val hour = target.hour % 12
    private val minute = target.minute / 5
    init { require(hour != minute) }
    val marks = listOf(hour, minute) + ((0..11).toList() - hour - minute)
    override val count = 2
    override val tray = listOf(0, 1).shuffled(random)
    override val question = Reading("ה|ני|חו את ה|מ|חו|גים", "ha|nˈi|χu ʔet ha|me|χu|ɡˈim")
    private val requested = target.reading()
    override val autoReadings = listOf(requested)
    override val readings = listOf(
        Reading("ה|מ|חוג ה|ק|צר", "ha|me|χˈuɡ ha|ka|tsˈaʁ"),
        Reading("ה|מ|חוג ה|א|רוך", "ha|me|χˈuɡ ha|ʔa|ʁˈoχ"),
    )
    override val instruction = "גררו מחוג או בחרו בו"
    override val selectedInstruction = if (hideNumerals) "בחרו מיקום על השעון" else "בחרו מספר על השעון"
    override val source = "המחוג הקצר מראה שעות והארוך מראה דקות"
    override val minimumHeight = 550.dp
    override fun pieceReading(id: Int) = readings[id]
    override fun placeLabel(id: Int) = dialLabel(marks[id], false)
    override fun placeName(id: Int) = "המספר ${dialLabel(marks[id], false)}"
    override fun layout(width: Float, height: Float, dp: Float) = ClockHandLayout(target, marks, width, height, dp)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 490.dp).fillMaxWidth().height(56.dp)
                .testTag("clock-request")
                .background(if (solved) Color(0xFFD9F4E2) else Color(0xFFFFEAC0), RoundedCornerShape(22.dp))
                .clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה חוזרת") {
                    reader.readPrompt(requested, emptyList())
                }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Digits(target, Modifier.weight(1f), max = 38)
                ClockReadAlong(readAlong(requested.text, reader.highlightFor(requested)),
                    Modifier.weight(1.85f), Ink, 24)
            }
            Box(Modifier.weight(1f)) { super.Play(solved, reader, answer) }
        }
    }

    @Composable
    override fun Art(layout: ClockHandLayout, placed: Int, chosen: Int?, miss: Int?, drag: Drag?) {
        val board = puzzleArea(layout.board)
        val hidden = if (hideNumerals && !hint.visible) (0..11).toList() else emptyList()
        ClockBoard(board, missing = hidden) { position ->
            val id = marks.indexOf(position)
            when {
                id == miss -> Color(0xFFBC2918)
                hint.visible && id < count && !placed.hasPiece(id) && (chosen == null || chosen == id) ->
                    if (id == 0) HourColor else MinuteColor
                else -> null
            }
        }
        Canvas(board.testTag("clock-hands").semantics {
            stateDescription = when {
                placed == 3 -> target.digital
                placed == 1 -> "מחוג השעות במקומו"
                placed == 2 -> "מחוג הדקות במקומו"
                else -> "שעון ללא מחוגים"
            }
        }) {
            val r = size.minDimension / 2
            for (id in 0..1) {
                val short = id == 0
                val angle = if (short) target.hourAngle else target.minuteAngle
                val length = if (short) .44f else .68f
                val color = if (short) HourColor else MinuteColor
                if (placed.hasPiece(id)) {
                    hand(angle, length, if (short) .048f else .028f, color,
                        if (short) Color(0xFF2CB5A1) else Color(0xFFFF9842))
                } else if (hint.visible && (chosen == null || chosen == id)) {
                    for (step in 2..9) {
                        drawCircle(color, r * .018f, center + direction(angle) * (r * length * step / 9))
                    }
                }
            }
            clockPin()
        }
        for ((index, id) in tray.withIndex()) {
            if (!placed.hasPiece(id) && id != drag?.id) {
                LooseHand(id == 0, chosen == id, puzzleArea(layout.pockets[index]))
            }
        }
        if (drag != null) {
            val card = layout.pockets[tray.indexOf(drag.id)]
            val ghost = Rect(drag.at - Offset(card.width / 2, card.height * .82f), card.size)
            LooseHand(drag.id == 0, true, puzzleArea(ghost).clearAndSetSemantics {})
        }
    }
}

@Composable
private fun LooseHand(short: Boolean, selected: Boolean, modifier: Modifier) {
    val color = if (short) HourColor else MinuteColor
    val shape = RoundedCornerShape(22)
    Box(modifier.background(if (selected) Color(0xFFFFE5A0) else Color.White, shape)
        .border(if (selected) 3.dp else 1.5.dp, color, shape), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            translate(left = -.6f*r, top = -.28f*r) {
                hand(90f, if (short) .8f else 1.32f, if (short) .097f else .059f, color,
                    if (short) Color(0xFF2CB5A1) else Color(0xFFFF9842))
                clockPin()
            }
        }
        ClockText(AnnotatedString(if (short) "קצר" else "ארוך"),
            Modifier.fillMaxWidth().fillMaxHeight(.46f).padding(bottom = 3.dp), color, 21)
    }
}
