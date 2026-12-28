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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.answerClick
import kotlinx.coroutines.delay

/** Physical positions from the left, shared by drawing, pointer input and accessibility. */
internal class BlockLayout(width: Float, height: Float, dp: Float, private val side: Int, count: Int) {
    private val gap = 8 * dp
    private val columns = if (width < 580 * dp) minOf(4, count) else count
    private val rows = (count + columns - 1) / columns
    private val slot = minOf((width + gap) / columns - gap, height * (if (rows == 1) .28f else .185f), 120 * dp)
    private val trayHeight = rows * (slot + gap) - gap
    private val boardSize = minOf((width - 32 * dp) / 1.6f, height - trayHeight - 56 * dp, 418 * dp)
    private val sampleSize = boardSize * .6f
    private val gapBetween = minOf(width - boardSize - sampleSize - 14 * dp, 48 * dp)
    private val left = (width - boardSize - sampleSize - gapBetween) / 2
    private val top = (height - trayHeight - boardSize + 12 * dp) / 2
    val board = Rect(Offset(left, top), Size(boardSize, boardSize))
    val sample = Rect(Offset(board.right + gapBetween, board.center.y - sampleSize / 2), Size(sampleSize, sampleSize))
    val tile = boardSize / side

    val slots = List(count) { index ->
        val row = index / columns
        val inRow = minOf(columns, count - row * columns)
        val x = width / 2 + (inRow / 2f - 1 - index % columns) * (slot + gap) + gap / 2
        val y = height - trayHeight + row * (slot + gap)
        Rect(Offset(x, y), Size(slot, slot))
    }

    fun cellRect(cell: IntOffset) = Rect(board.topLeft + Offset(cell.x * tile, cell.y * tile), Size(tile, tile))

    fun cellAt(at: Offset): IntOffset? {
        if (!board.contains(at)) return null
        val p = (at - board.topLeft) / tile
        return IntOffset(p.x.toInt().coerceAtMost(side - 1), p.y.toInt().coerceAtMost(side - 1))
    }
}

internal class BlockIcon(slot: Rect, cells: Set<IntOffset>) {
    private val width = cells.maxOf { it.x } + 1
    private val height = cells.maxOf { it.y } + 1
    val unit = slot.width * .73f / maxOf(width, height)
    val origin = slot.center - Offset(width * unit, height * unit) / 2f
    fun handle(cells: Set<IntOffset>, point: Offset) = cells.minBy {
        (origin + Offset(it.x + .5f, it.y + .5f) * unit - point).getDistanceSquared()
    }
}

internal data class BlockDrag(val id: Int, val handle: IntOffset, val at: Offset)

@Composable
internal fun BlockBoard(round: BlockModelsRound, solved: Boolean, answer: (Boolean) -> Unit) {
    LaunchedEffect(round.attempts) {
        if (round.miss != null) {
            delay(700)
            round.clearMiss()
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = AbsoluteAlignment.TopLeft) {
            val dp = LocalDensity.current.density
            if (constraints.maxHeight < 100 * dp || constraints.maxWidth < 160 * dp) return@BoxWithConstraints
            val layout = remember(round, constraints, dp) {
                BlockLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), dp, round.side, round.tray.size)
            }
            BlockStage(round, layout, solved, answer)
        }
        Row(Modifier.widthIn(max = 440.dp).fillMaxWidth().height(60.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            val count = if (solved) round.blocks.size else round.placed.size
            Caption("$count מתוך ${round.blocks.size}", Modifier.weight(1f, fill = false)
                .testTag("blocks-count").semantics { liveRegion = LiveRegionMode.Polite }
                .background(Color(0xFFDAF1E7), RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 6.dp))
            if (round.side > 3 && !solved) {
                val enabled = round.chosen != null
                val fill = when {
                    !enabled -> Color(0xFFE3E9E6)
                    round.needsTurn -> Color(0xFFFFD878)
                    else -> Teal
                }
                val ink = if (fill == Teal) Color.White else Ink
                Pressable(Modifier.width(134.dp), fill, if (enabled) Ink else Color(0xFFB4C3BC),
                    enabled = enabled, tag = "blocks-turn", onClick = round::turn) {
                    Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(23.dp)) {
                            drawArc(ink, 8f, 288f, false, style = Stroke(2.4.dp.toPx()))
                            val u = size.width
                            drawPath(Path().apply {
                                moveTo(u * .42f, u * .29f)
                                lineTo(u * .92f, u * .35f)
                                lineTo(u * .84f, -u * .1f)
                                close()
                            }, ink)
                        }
                        Caption("סובבו", Modifier, ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun Caption(label: String, modifier: Modifier, ink: Color = Teal) {
    BasicText(label, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 20.sp, .5.sp),
        style = TextStyle(color = ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
}

@Composable
private fun BlockStage(round: BlockModelsRound, layout: BlockLayout, solved: Boolean, answer: (Boolean) -> Unit) {
    var drag by remember(layout) { mutableStateOf<BlockDrag?>(null) }
    val reply by rememberUpdatedState(answer)
    Box(Modifier.fillMaxSize().pointerInput(layout, round.placed, solved) {
        if (solved) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slot = layout.slots.indexOfFirst { it.contains(down.position) }
            val id = round.tray.getOrNull(slot) ?: return@awaitEachGesture
            if (id in round.placed) return@awaitEachGesture
            val cells = round.shapes[id]
            val handle = BlockIcon(layout.slots[slot], cells).handle(cells, down.position)
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        change.consume()
                        drag = BlockDrag(id, handle, change.position)
                        if (!change.pressed) layout.cellAt(change.position)?.let { target ->
                            round.place(id, target, handle)?.let(reply)
                        }
                    }
                    if (!change.pressed) break
                }
            } finally {
                drag = null
            }
        }
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) { drawBlockStage(round, layout, solved, drag) }
        val dp = LocalDensity.current.density
        fun title(rect: Rect) = Rect(rect.left, rect.top - 34 * dp, rect.right, rect.top - 9 * dp)
        Caption("הדגם", puzzleArea(title(layout.sample)).semantics { heading() })
        Caption("הלוח שלכם", puzzleArea(title(layout.board)).semantics { heading() })
        Box(puzzleArea(layout.sample).testTag("blocks-model").semantics {
            contentDescription = (0 until round.side).joinToString(". ") { y ->
                "שורה ${y + 1} משמאל לימין " + (0 until round.side).joinToString(", ") { x ->
                    round.colors.getValue(IntOffset(x, y)).label
                }
            }
        })
        Box(puzzleArea(layout.board).testTag("blocks-board"))
        if (solved) return@Box
        val guide = round.guide
        round.tray.forEachIndexed { index, id ->
            if (id in round.placed) return@forEachIndexed
            val cells = round.shapes[id]
            Box(puzzleArea(layout.slots[index]).testTag("block-$id").clip(RoundedCornerShape(16.dp))
                .semantics {
                    contentDescription = "חלק ${index + 1}, ${round.blocks[id].shade.label}, ${cells.size} משבצות"
                    selected = (drag?.id ?: round.chosen) == id
                    if (id == guide) stateDescription = "החלק המסומן ברמז"
                }.clickable(role = Role.Button) { round.select(id) })
        }
        for ((cell, shade) in round.colors) {
            val used = round.placed.any { round.blocks[it].shade == shade }
            Box(puzzleArea(layout.cellRect(cell)).testTag("block-cell-${cell.x}-${cell.y}").semantics {
                contentDescription = "שורה ${cell.y + 1}, טור ${cell.x + 1} משמאל"
                if (used) stateDescription = shade.label
                else if (guide != null && cell in round.blocks[guide].target) stateDescription = "מקום לחלק המסומן"
            }.answerClick(enabled = round.chosen != null && !used, onPreview = ConsumeAnswerHold,
                onClickLabel = "הנחת החלק") {
                round.chosen?.let { round.place(it, cell)?.let(reply) }
            })
        }
    }
}
