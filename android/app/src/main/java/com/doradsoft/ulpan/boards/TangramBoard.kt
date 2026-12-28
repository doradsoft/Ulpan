package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.puzzleArea
import kotlinx.coroutines.delay

/** Layout and pointer positions are in pixels from the physical top left, even in an RTL session. */
internal class TangramLayout(width: Float, height: Float, dp: Float, outline: TanPolygon) {
    private val wide = width >= 600 * dp && width > 1.25f * height
    private val gap = 7 * dp
    private val rows = if (wide) listOf(2, 3, 2) else if (width >= 600 * dp) listOf(7) else listOf(4, 3)
    private val slot = minOf(116 * dp, (width + gap) / rows.max() - gap,
        if (wide) minOf((height + gap) / 3 - gap, width * .116f) else height * .184f)
    private val pitch = slot + gap
    private val trayWidth = if (wide) pitch * 3 - gap else width
    private val trayHeight = pitch * rows.size - gap
    val panel = if (wide) Rect(0f, 0f, width - trayWidth - 2 * gap, height)
        else Rect(0f, 0f, width, height - trayHeight - 2 * gap)
    val pockets = rows.flatMapIndexed { row, count ->
        val top = (if (wide) (height - trayHeight) / 2 else height - trayHeight) + row * pitch
        List(count) { column ->
            val left = width - trayWidth / 2 + (count / 2f - 1 - column) * pitch + gap / 2
            Rect(Offset(left, top), Size(slot, slot))
        }
    }
    val unit = minOf((panel.width - 4 * gap) / outline.width, (panel.height - 4 * gap) / outline.height)
    private val extent = Size(outline.width * unit, outline.height * unit)
    val board = Rect(panel.center - Offset(extent.width, extent.height) / 2f, extent)
    fun grid(point: Offset) = (point - board.topLeft) / unit
    fun cell(center: Offset) = Rect(board.topLeft + (center - Offset(.5f, .5f)) * unit, Size(unit, unit))
    fun iconUnit(polygon: TanPolygon) = slot * .68f / maxOf(polygon.width, polygon.height)
    fun iconOrigin(index: Int, polygon: TanPolygon) = pockets[index].center -
        Offset(polygon.width.toFloat(), polygon.height.toFloat()) * (iconUnit(polygon) / 2)
}

internal data class TanDrag(val id: Int, val handle: Offset, val at: Offset)

private val pieceLabels = listOf("משולש גדול", "משולש גדול", "משולש בינוני", "משולש קטן", "משולש קטן", "ריבוע", "מקבילית")

@Composable
internal fun TangramBoard(game: TangramRound, solved: Boolean, answer: (Boolean) -> Unit) {
    LaunchedEffect(game.attempts) {
        if (game.miss != null) {
            delay(700)
            game.clearMiss()
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.widthIn(max = 460.dp).fillMaxWidth().height(36.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            TanText(game.target.name, Modifier.semantics { heading() })
            val count = if (solved) 7 else game.count
            TanText("$count מתוך 7", Modifier.testTag("tangram-count").semantics { liveRegion = LiveRegionMode.Polite }
                .background(Color(0xFFD9F0E9), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 4.dp))
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val dp = LocalDensity.current.density
            if (constraints.maxWidth < 180 * dp || constraints.maxHeight < 130 * dp) return@BoxWithConstraints
            val layout = remember(constraints, dp, game) {
                TangramLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), dp, game.target.outline)
            }
            TangramStage(game, layout, solved, answer)
        }
        Row(Modifier.widthIn(max = 600.dp).fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            @Composable fun RowScope.Control(title: String, tag: String, ready: Boolean, action: () -> Unit) {
                val enabled = !solved && ready
                Pressable(Modifier.weight(1f), if (enabled) Teal else Color(0xFFE4EBE8),
                    if (enabled) Ink else Color(0xFFBBCAC4), enabled = enabled, tag = "tangram-$tag", onClick = action) {
                    Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                        TanText(title, Modifier, if (enabled) Color.White else Color(0xFF556E65))
                    }
                }
            }
            Control("סובבו", "turn", game.chosen != null, game::turn)
            Control("הפכו", "flip", game.chosen == PARALLELOGRAM, game::flip)
            Control("ביטול", "undo", game.canUndo, game::undo)
            Control("איפוס", "reset", game.canUndo, game::reset)
        }
    }
}

@Composable
private fun TanText(title: String, modifier: Modifier, color: Color = Ink) {
    BasicText(title, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 20.sp, .5.sp),
        style = TextStyle(color = color, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}

@Composable
private fun TangramStage(game: TangramRound, layout: TangramLayout, solved: Boolean, answer: (Boolean) -> Unit) {
    var drag by remember(layout) { mutableStateOf<TanDrag?>(null) }
    var focused by remember(layout, game.chosen, game.poses) { mutableStateOf<TanMove?>(null) }
    val respond by rememberUpdatedState(answer)
    fun submit(move: TanMove) = game.place(move)?.let(respond)
    Box(Modifier.fillMaxSize().pointerInput(layout, game.poses, solved) {
        if (solved) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pocket = layout.pockets.indexOfFirst { it.contains(down.position) }
            val id = game.tray.getOrNull(pocket) ?: game.pieceAt(layout.grid(down.position)) ?: return@awaitEachGesture
            val shape = game.form(id)
            val local = if (pocket == -1) layout.grid(down.position) - game.poses[id].origin!!.point()
                else (down.position - layout.iconOrigin(pocket, shape)) / layout.iconUnit(shape)
            // Pressing the blank part of a triangular button still picks up its piece.
            val centerPress = pocket >= 0 && (down.position - layout.pockets[pocket].center).getDistance() < 4.dp.toPx()
            val handle = if (!centerPress && shape.contains(local)) local else shape.center
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        change.consume()
                        drag = TanDrag(id, handle, change.position)
                        if (!change.pressed) {
                            if (layout.panel.contains(change.position)) submit(game.snap(id, layout.grid(change.position), handle))
                            else if (pocket == -1 && layout.pockets.any { it.contains(change.position) }) game.takeBack(id)
                        }
                    }
                    if (!change.pressed) break
                }
            } finally {
                drag = null
            }
        }
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize().clipToBounds().testTag("tangram-surface")) {
            drawTangram(game, layout, solved, drag, focused)
        }
        if (solved) return@Box
        Box(puzzleArea(layout.board).testTag("tangram-board").semantics { contentDescription = "צללית ${game.target.name}" }
            .pointerInput(layout) {
                detectTapGestures { position ->
                    val at = position / layout.unit
                    val id = game.chosen
                    if (id == null) game.pieceAt(at)?.let(game::select) else submit(game.snap(id, at))
                }
            })
        game.tray.forEachIndexed { index, id ->
            Box(puzzleArea(layout.pockets[index]).testTag("tangram-piece-$id").clip(RoundedCornerShape(16.dp))
                .semantics {
                    contentDescription = "חלק ${index + 1}, ${pieceLabels[id]}"
                    selected = (drag?.id ?: game.chosen) == id
                    stateDescription = if (game.poses[id].origin == null) "במגש" else "בצללית"
                }.clickable(role = Role.Button) { game.select(id) }) {
                BasicText("${index + 1}", Modifier.padding(start = 7.dp, top = 3.dp).clearAndSetSemantics {},
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Teal))
            }
        }

        // Keyboard and accessibility users can preview and choose the same snapped positions.
        val id = game.chosen ?: return@Box
        val form = game.form(id)
        for (y in 0..game.target.outline.height - form.height) for (x in 0..game.target.outline.width - form.width) {
            val move = TanMove(id, IntOffset(x, y))
            Box(puzzleArea(layout.cell(move.origin.point() + form.center)).testTag("tangram-at-$x-$y")
                .semantics { contentDescription = "שורה ${y + 1}, טור ${x + 1} משמאל" }
                .onFocusChanged { if (it.isFocused) focused = move else if (focused == move) focused = null }
                .clickable(role = Role.Button) { submit(move) })
        }
    }
}
