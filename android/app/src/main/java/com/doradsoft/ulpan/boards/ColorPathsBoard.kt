package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.puzzleArea

internal class PipeLayout(val side: Int, width: Float) {
    val unit = width / side
    fun cell(id: Int) = Rect(Offset(id % side * unit, id / side * unit), Size(unit, unit))
    fun index(point: Offset): Int? {
        if (point.x < 0f || point.y < 0f || point.x >= side * unit || point.y >= side * unit) return null
        return (point.y / unit).toInt() * side + (point.x / unit).toInt()
    }
}

@Composable
internal fun ColorPathsBoard(round: ColorPathsRound, solved: Boolean, finish: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 640.dp).weight(1f, fill = false).aspectRatio(1f)
            .background(Color(0xFF103344), RoundedCornerShape(19.dp)).padding(7.dp)) {
            val layout = remember(round, constraints) { PipeLayout(round.grid.side, constraints.maxWidth.toFloat()) }
            ColorPathStage(round, layout, solved, finish)
        }
        Row(Modifier.widthIn(max = 438.dp).fillMaxWidth().height(67.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            @Composable fun RowScope.Control(text: String, tag: String, action: () -> Unit) {
                val enabled = round.canUndo && !solved
                Pressable(Modifier.weight(1f), if (enabled) Color(0xFFDAF0E8) else Color(0xFFF0F0E9),
                    if (enabled) Teal else Color(0xFFBAC9C4), enabled, tag, action) {
                    Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        PathText(text, if (enabled) Ink else Color(0xFF60736C))
                    }
                }
            }
            Control("ביטול", "paths-undo", round::undo)
            val holes = round.gaps.isNotEmpty()
            Box(Modifier.weight(1f).height(43.dp).background(if (holes) Color(0xFFFFE3A4)
                else Color(0xFFDAF0E8), RoundedCornerShape(20.dp)).padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center) {
                PathText("${round.count} מתוך ${round.marks.size}", Ink, Modifier.testTag("paths-count")
                    .semantics { liveRegion = LiveRegionMode.Polite })
            }
            Control("מהתחלה", "paths-reset", round::reset)
        }
    }
}

@Composable
private fun PathText(text: String, ink: Color, modifier: Modifier = Modifier) {
    BasicText(text, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 19.sp, .5.sp),
        style = TextStyle(color = ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}

@Composable
private fun ColorPathStage(round: ColorPathsRound, layout: PipeLayout, solved: Boolean, finish: () -> Unit) {
    val reply by rememberUpdatedState(finish)
    Box(Modifier.fillMaxSize().testTag("paths-board").pointerInput(layout, solved) {
        if (solved) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val start = layout.index(down.position) ?: return@awaitEachGesture
            var drawing = false
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (drawing || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        change.consume()
                        if (!drawing) {
                            round.begin(start)
                            drawing = true
                        }
                        val cell = layout.index(change.position)
                        if (cell != null) round.visit(cell)
                        if (!change.pressed && cell != null && round.end()) reply()
                    }
                    if (!change.pressed) break
                }
            } finally {
                round.cancel()
            }
        }
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) { drawColorPaths(round, layout) }
        val routes = round.lines.routes
        val gaps = round.gaps
        for (cell in round.grid.cells) {
            val dot = round.grid.dot(cell)
            val owner = if (dot >= 0) dot else routes.indexOfFirst { cell in it }
            val location = "שורה ${cell / layout.side + 1}, טור ${cell % layout.side + 1} משמאל"
            val name = when {
                dot >= 0 -> round.marks[dot].label
                owner >= 0 -> "שביל ${round.marks[owner].label}"
                else -> "משבצת ריקה"
            }
            Box(puzzleArea(layout.cell(cell)).testTag("paths-cell-$cell").semantics {
                contentDescription = "$name, $location"
                selected = owner >= 0 && owner == round.lines.active
                if (cell in gaps) stateDescription = "יש למלא את המשבצת"
                else if (owner >= 0 && round.grid.connected(owner, routes[owner])) stateDescription = "מחובר"
            }.clickable(enabled = !solved, role = Role.Button) {
                if (round.tap(cell)) reply()
            })
        }
    }
}
