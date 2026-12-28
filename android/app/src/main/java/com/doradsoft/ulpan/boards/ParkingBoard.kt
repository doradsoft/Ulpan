package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.puzzleArea
import kotlin.math.roundToInt

internal class ParkingLayout(width: Float, height: Float) {
    val unit = minOf(width / 7.28f, height / 6.4f)
    val origin = Offset((width - 6.88f * unit) / 2f, (height - 6 * unit) / 2f)
    val spaces = Rect(origin, Size(6 * unit, 6 * unit))

    fun rect(car: ParkedCar, along: Float): Rect {
        val at = if (car.vertical) Offset(car.lane.toFloat(), along) else Offset(along, car.lane.toFloat())
        val size = if (car.vertical) Size(unit, unit * car.length) else Size(unit * car.length, unit)
        return Rect(origin + at * unit, size)
    }
}

internal data class ParkingDrag(val id: Int, val distance: Float)

@Composable
internal fun ParkingBoard(round: ParkingRound, solved: Boolean, finish: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 800.dp).weight(1f, fill = false)
            .aspectRatio(7.28f / 6.4f)) {
            val layout = remember(constraints) {
                ParkingLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
            ParkingStage(round, layout, solved, finish)
        }
        ParkingControls(round, solved, finish)
    }
}

@Composable
private fun ParkingStage(round: ParkingRound, layout: ParkingLayout, solved: Boolean, finish: () -> Unit) {
    var drag by remember(layout) { mutableStateOf<ParkingDrag?>(null) }
    val reply by rememberUpdatedState(finish)
    val lot = round.lot
    val state = round.state
    val bounds = remember(layout, state) {
        lot.cars.mapIndexed { id, car -> layout.rect(car, lot.coordinate(state, id).toFloat()) }
    }
    Box(Modifier.fillMaxSize().testTag("parking-stage").pointerInput(layout, state, solved) {
        if (solved) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val id = bounds.indexOfFirst { it.contains(down.position) }
            if (id < 0) return@awaitEachGesture
            val range = lot.travel(state, id)
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    val delta = change.position - down.position
                    if (drag != null || delta.getDistance() > viewConfiguration.touchSlop) {
                        change.consume()
                        round.select(id)
                        val amount = (if (lot.cars[id].vertical) delta.y else delta.x) / layout.unit
                        val distance = amount.coerceIn(range.first.toFloat(), range.last.toFloat())
                        drag = ParkingDrag(id, distance)
                        if (!change.pressed && round.slide(id, distance.roundToInt())) reply()
                    }
                    if (!change.pressed) break
                }
            } finally {
                drag = null
            }
        }
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) { drawParking(layout, round, drag, solved) }
        Box(puzzleArea(layout.spaces).testTag("parking-grid"))
        if (solved) return@Box
        for ((id, car) in lot.cars.withIndex()) {
            val along = lot.coordinate(state, id)
            val row = (if (car.vertical) along else car.lane) + 1
            val column = (if (car.vertical) car.lane else along) + 1
            val label = if (id == 0) "המכונית האדומה" else "מכונית ${id + 1}"
            val direction = if (car.vertical) "אנכית" else "אופקית"
            Box(puzzleArea(bounds[id]).testTag("parking-car-$id").semantics {
                contentDescription = "$label, $direction, שורה $row, טור $column משמאל"
                selected = round.selected == id
                if (round.guide?.id == id) stateDescription = round.source
            }.clickable(role = Role.Button, onClickLabel = "בחירת מכונית") { round.select(id) })
        }
    }
}

@Composable
private fun ParkingControls(round: ParkingRound, solved: Boolean, finish: () -> Unit) {
    val id = round.selected
    val vertical = round.lot.cars[id].vertical
    val range = round.lot.travel(round.state, id)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.widthIn(max = 478.dp).fillMaxWidth().height(68.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (step in listOf(-1, 1)) {
                val enabled = !solved && step in range
                val direction = when {
                    vertical -> if (step < 0) "למעלה" else "למטה"
                    else -> if (step < 0) "שמאלה" else "ימינה"
                }
                val tag = if (step < 0) "parking-back" else "parking-forward"
                Pressable(Modifier.weight(1f), if (enabled) Teal else Color(0xFFE4EBE8),
                    if (enabled) Ink else Color(0xFFBBCAC4), enabled, tag,
                    onClick = { if (round.slide(id, step)) finish() }) {
                    Canvas(Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = "הזזה $direction" }) {
                        val offset = if (vertical) Offset(0f, step * 12.dp.toPx()) else Offset(step * 12.dp.toPx(), 0f)
                        parkingArrow(center - offset, center + offset, 4.dp.toPx(), if (enabled) Color.White else Color(0xFF738983))
                    }
                }
            }
            val ready = round.canUndo && !solved
            @Composable fun RowScope.Action(text: String, tag: String, run: () -> Unit) {
                Pressable(Modifier.weight(1.25f), if (ready) Color(0xFFFFEBBD) else Color(0xFFF1F0E9),
                    if (ready) Color(0xFFD5A24C) else Color(0xFFBBCAC4), ready, tag, run) {
                    Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                        BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, 19.sp, .5.sp),
                            style = TextStyle(color = if (ready) Ink else Color(0xFF60736C),
                                fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                    }
                }
            }
            Action("ביטול", "parking-undo", round::undo)
            Action("מהתחלה", "parking-restart", round::restart)
        }
    }
}
