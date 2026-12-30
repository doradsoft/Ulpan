package com.doradsoft.ulpan.jigsaw

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.answerDragCancelled
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal fun Int.hasPiece(id: Int) = this and (1 shl id) != 0
internal data class Drag(val id: Int, val at: Offset)

/** Geometry is independent of drawing. All rectangles use physical pixels from the top left. */
internal interface PuzzleGeometry {
    val pockets: List<Rect>
    val places: List<Rect>
    fun dropAt(point: Offset, piece: Int): Int?
}

internal abstract class PuzzleRound<L : PuzzleGeometry>(
    val tag: String, hintMillis: Long = 3200,
) : Challenge {
    abstract val count: Int
    abstract val tray: List<Int>
    override val hint = TimedHint(hintMillis)
    open val instruction = "גררו חלק או בחרו בו"
    open val selectedInstruction = "בחרו מקום לחלק"
    open fun pieceReading(id: Int): Reading? = null
    open fun pieceLabel(id: Int): Reading? = pieceReading(id)
    @Composable open fun pieceDescription(id: Int): String? = pieceReading(id)?.text
    // The accessibility description may include information hidden from sighted players.
    open fun placeLabel(id: Int): String? = null
    open fun hintLabel(id: Int): Reading? = null
    abstract fun placeName(id: Int): String
    abstract fun layout(width: Float, height: Float, dp: Float): L
    @Composable abstract fun Art(layout: L, placed: Int, chosen: Int?, miss: Int?, drag: Drag?)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        PuzzleBoard(this, solved, reader, answer)
    }
}

@Composable
private fun <L : PuzzleGeometry> PuzzleBoard(
    round: PuzzleRound<L>, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit,
) {
    var placed by rememberSaveable { mutableIntStateOf(0) }
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    var miss by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(miss) {
        if (miss != null) {
            delay(650)
            miss = null
        }
    }
    fun place(piece: Int, spot: Int) {
        if (solved || placed.hasPiece(piece) || placed.hasPiece(spot)) return
        if (piece != spot) {
            chosen = piece
            miss = spot
            answer(false)
        } else {
            miss = null
            round.hint.dismiss()
            chosen = null
            placed = placed or (1 shl piece)
            if (placed.countOneBits() == round.count) answer(true)
        }
    }

    val text = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, color = Ink)
    val autoSize = TextAutoSize.StepBased(11.sp, 19.sp, .5.sp)
    fun select(id: Int?) {
        chosen = id
        if (id != null) round.pieceReading(id)?.let { reader.read(it) }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PuzzleStage(round, placed, chosen, miss, Modifier.weight(1f).fillMaxWidth(), reader, ::select, ::place)
        Row(Modifier.widthIn(max = 620.dp).fillMaxWidth().height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BasicText("${placed.countOneBits()} מתוך ${round.count}",
                Modifier.testTag("${round.tag}-count").semantics { liveRegion = LiveRegionMode.Polite }
                    .background(Color(0xFFDAF1E7), RoundedCornerShape(16.dp))
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                style = text.copy(color = Teal, fontSize = 17.sp))
            BasicText(when {
                solved -> ""
                chosen == null -> round.instruction
                else -> round.selectedInstruction
            },
                Modifier.weight(1f), maxLines = 1, style = text, autoSize = autoSize)
        }
    }
}

@Composable
private fun <L : PuzzleGeometry> PuzzleStage(
    round: PuzzleRound<L>, placed: Int, chosen: Int?, miss: Int?,
    modifier: Modifier, reader: BoardReader<Reading>, select: (Int?) -> Unit, place: (Int, Int) -> Unit,
) {
    BoxWithConstraints(modifier.padding(3.dp)) {
        if (constraints.maxWidth == 0 || constraints.maxHeight == 0) return@BoxWithConstraints
        val density = LocalDensity.current
        val layout = remember(round, constraints, density) {
            round.layout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), density.density)
        }
        var drag by remember(layout, placed) { mutableStateOf<Drag?>(null) }
        Box(Modifier.fillMaxSize().pointerInput(layout, placed) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val pocket = layout.pockets.indexOfFirst { it.contains(down.position) }
                val id = round.tray.getOrNull(pocket) ?: return@awaitEachGesture
                if (placed.hasPiece(id)) return@awaitEachGesture
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id } ?: break
                        if (answerDragCancelled(down, change, drag != null)) break
                        // Leave stationary presses to the same clickable controls as keyboard users.
                        if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            // A drag only borrows the highlight. Canceling preserves any tap selection.
                            if (drag == null) round.pieceReading(id)?.let(reader::lift)
                            change.consume()
                            drag = Drag(id, change.position)
                            if (!change.pressed && change.position.x >= 0 && change.position.x < size.width &&
                                change.position.y >= 0 && change.position.y < size.height) {
                                layout.dropAt(change.position, id)?.let { reader.drop { place(id, it) } }
                            }
                        }
                        if (!change.pressed) break
                    }
                } finally {
                    drag = null
                }
            }
        }, contentAlignment = AbsoluteAlignment.TopLeft) {
            val active = drag?.id ?: chosen
            round.Art(layout, placed, active, miss, drag)
            for ((index, id) in round.tray.withIndex()) {
                if (placed.hasPiece(id)) continue
                val label = round.pieceLabel(id)
                val description = round.pieceDescription(id)
                Box(puzzleArea(layout.pockets[index]).testTag("${round.tag}-piece-$id")
                    .semantics {
                        contentDescription = description ?: "חלק ${index + 1}"
                        selected = active == id
                    }.answerClick(onPreview = if (label == null) ConsumeAnswerHold else ({ reader.read(label) })) {
                        select(if (chosen == id) null else id)
                    })
            }
            for ((spot, rect) in layout.places.withIndex()) {
                if (placed.hasPiece(spot)) continue
                val label = round.placeLabel(spot)
                val hint = if (round.hint.visible) round.hintLabel(spot) else null
                val speakPlace: (() -> Unit)? = when {
                    miss == spot -> null
                    // A hint may expire while the child is holding the card.
                    hint != null -> ({ if (round.hint.visible) reader.preview(hint) })
                    label != null -> ({ reader.preview(label) })
                    else -> null
                }
                Box(puzzleArea(rect).testTag("${round.tag}-place-$spot").semantics {
                    contentDescription = round.placeName(spot)
                }.answerClick(enabled = chosen != null || speakPlace != null,
                    onClickLabel = if (chosen != null) "הנחת החלק" else "הקראת המקום",
                    onPreview = speakPlace ?: ConsumeAnswerHold,
                ) {
                    if (chosen != null) place(chosen, spot) else speakPlace?.invoke()
                })
            }
        }
    }
}

@Composable
internal fun puzzleArea(rect: Rect) = with(LocalDensity.current) {
    Modifier.absoluteOffset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
        .size(rect.width.toDp(), rect.height.toDp())
}
