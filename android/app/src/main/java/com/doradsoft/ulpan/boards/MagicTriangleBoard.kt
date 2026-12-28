package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.puzzleArea

/** Physical positions, shared by the artwork, tap regions and drag targets. */
internal class MagicLayout(width: Float, height: Float, dp: Float, span: Int) {
    private val count = span * 3
    private val wide = width >= 590 * dp && width > height * 1.3f
    private val columns = if (wide || span == 2) 3 else 5
    private val rows = (count + columns - 1) / columns
    private val trayWidth = if (wide) minOf(width * .36f, 300 * dp) else minOf(width, 465 * dp)
    private val pitch = minOf((trayWidth - 12 * dp) / columns, height * (if (wide) .265f else .154f), 77 * dp)
    private val trayHeight = rows * pitch + 12 * dp
    val tray = Rect(Offset(if (wide) 0f else (width - trayWidth) / 2, if (wide) (height - trayHeight) / 2 else height - trayHeight),
        Size(trayWidth, trayHeight))
    val pockets = List(count) { id ->
        val row = id / columns
        val inRow = minOf(columns, count - row * columns)
        val center = Offset(tray.center.x + ((inRow - 1) * .5f - id % columns) * pitch,
            tray.center.y + (row - (rows - 1) * .5f) * pitch)
        Rect(center, pitch * .448f)
    }

    private val area = if (wide) Rect(tray.right + 13 * dp, 0f, width, height)
        else Rect(0f, 0f, width, tray.top - 9 * dp)
    val unit = minOf(area.width / 500, area.height / 440)
    fun point(x: Float, y: Float) = area.center + Offset(x - 250f, y - 220f) * unit
    val corners = listOf(point(250f, 45f), point(455f, 395f), point(45f, 395f))
    val sockets = List(count) { id ->
        val edge = id / span
        val here = corners[edge]
        val next = corners[(edge + 1) % 3]
        Rect(here + (next - here) * ((id % span).toFloat() / span), 38f * unit)
    }
    val totals = listOf(point(423f, 174f), point(250f, 311f), point(77f, 174f)).map { at ->
        Rect(at - Offset(46f, 27f) * unit, Size(92 * unit, 54 * unit))
    }

    fun target(point: Offset) = sockets.indexOfFirst { it.inflate(6f * unit).contains(point) }.takeIf { it >= 0 }
}

private data class NumberDrag(val value: Int, val at: Offset)

@Composable
internal fun MagicTriangleBoard(
    round: MagicTriangleRound, solved: Boolean, speak: (Int) -> Unit, check: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val dp = LocalDensity.current.density
            val layout = remember(constraints, dp, round) {
                MagicLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), dp, round.triangle.span)
            }
            TriangleStage(round, layout, solved, speak)
        }
        Row(Modifier.widthIn(max = 470.dp).fillMaxWidth().height(66.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            @Composable fun RowScope.Control(label: String, tag: String, enabled: Boolean, action: () -> Unit) {
                val fill = if (!enabled) Color(0xFFE3E9E5) else if (tag == "check") Teal else Color(0xFFFFE6B0)
                val ink = if (!enabled) Color(0xFF5B746A) else if (tag == "check") Color.White else Ink
                Pressable(Modifier.weight(1f), fill, if (enabled) Teal else Color(0xFFB6C6C1),
                    enabled, "triangle-$tag", action) {
                    Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        TriangleLabel(label, 20, ink)
                    }
                }
            }
            Control("בדיקה", "check", round.full && !solved, check)
            Control("ביטול", "undo", round.canUndo, round::undo)
            Control("מהתחלה", "reset", round.canUndo, round::reset)
        }
    }
}

@Composable
private fun TriangleStage(round: MagicTriangleRound, layout: MagicLayout, solved: Boolean, speak: (Int) -> Unit) {
    var drag by remember(layout) { mutableStateOf<NumberDrag?>(null) }
    val slots = round.slots
    val guide = round.guide
    val selected = round.selected
    Box(Modifier.fillMaxSize().testTag("triangle-stage").pointerInput(layout, slots, solved) {
        if (solved) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val start = layout.target(down.position)
            val value = if (start != null) slots[start].takeIf { it > 0 } else {
                val index = layout.pockets.indexOfFirst { it.contains(down.position) }
                round.tray.getOrNull(index)?.takeUnless { it in slots }
            }
            if (value == null) return@awaitEachGesture
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        change.consume()
                        drag = NumberDrag(value, change.position)
                        if (!change.pressed) {
                            val target = layout.target(change.position)
                            if (target != null || layout.tray.contains(change.position)) round.move(value, target)
                        }
                    }
                    if (!change.pressed) break
                }
            } finally {
                drag = null
            }
        }
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) { triangleRails(layout) }
        val raised = drag?.value
        val hover = drag?.let { layout.target(it.at) }
        for ((edge, total) in round.totals.withIndex()) {
            val label = listOf("סכום צלע ימין", "סכום הבסיס", "סכום צלע שמאל")[edge]
            val fill = if (round.rejected) Color(0xFFFFDAD1) else railColors[edge]
            Box(puzzleArea(layout.totals[edge]).clip(CircleShape).background(fill)
                .border(1.5.dp, Ink, CircleShape).testTag("triangle-total-$edge")
                .semantics(mergeDescendants = true) { contentDescription = label }.padding(3.dp),
                contentAlignment = Alignment.Center) {
                TriangleLabel(total.toString(), 25)
            }
        }
        val returnable = selected != null && selected in slots
        Box(puzzleArea(layout.tray).testTag("triangle-tray").clip(RoundedCornerShape(20.dp))
            .background(if (returnable) Color(0xFFFFE5A9) else Color(0xFFE4EFED))
            .border(1.5.dp, if (returnable) Color(0xFFC38528) else Color(0xFFA1C5BF), RoundedCornerShape(20.dp))
            .semantics { contentDescription = "מגש המספרים" }
            .clickable(enabled = !solved && returnable, role = Role.Button, onClickLabel = "החזרה למגש") {
                if (selected != null) round.move(selected, null)
            })
        for ((index, number) in round.tray.withIndex()) {
            val absent = number in slots || number == raised
            val area = puzzleArea(layout.pockets[index]).clip(CircleShape)
            if (absent) {
                Box(area.background(Color(0x16213C44)))
            } else {
                Coin(number, selected == number, guide?.number == number, area.testTag("triangle-number-$number")
                    .semantics { this.selected = selected == number }
                    .clickable(enabled = !solved, role = Role.Button, onClickLabel = "בחירת מספר") {
                        round.tapTray(number)
                        speak(number)
                    })
            }
        }
        for ((index, number) in slots.withIndex()) {
            val place = "מקום ${index + 1} מראש המשולש בכיוון השעון"
            val highlight = index == hover || guide?.slot == index
            val mod = puzzleArea(layout.sockets[index]).clip(CircleShape).testTag("triangle-slot-$index")
                .semantics {
                    contentDescription = if (number == 0) "$place, ריק" else place
                    this.selected = selected == number
                    if (guide?.slot == index) stateDescription = "מקום מסומן ברמז"
                }.clickable(enabled = !solved, role = Role.Button) {
                    if (number != 0 && selected == null) speak(number)
                    round.tapSlot(index)
                }
            if (number == 0 || number == raised) {
                Box(mod.background(if (highlight) Color(0xFFFFD75A) else Color.White)
                    .border(if (highlight) 3.dp else 2.dp, if (highlight) Color(0xFFA35F0C) else Teal, CircleShape),
                    contentAlignment = Alignment.Center) {
                    TriangleLabel("?", 28, if (highlight) Ink else Color(0xFF799A94))
                }
            } else Coin(number, selected == number, guide?.number == number || highlight, mod)
        }
        drag?.let {
            Coin(it.value, true, false, puzzleArea(Rect(it.at, layout.sockets.first().width / 2)))
        }
    }
}

@Composable
private fun Coin(value: Int, active: Boolean, highlighted: Boolean, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) { triangleCoin(active, highlighted) }
        Box(Modifier.fillMaxSize(.74f), contentAlignment = Alignment.Center) {
            TriangleLabel(value.toString(), 30, if (active) Color.White else Ink)
        }
    }
}

@Composable
private fun TriangleLabel(text: String, max: Int, ink: Color = Ink) {
    BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, max.sp, .5.sp),
        style = TextStyle(color = ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}
