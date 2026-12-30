package com.doradsoft.ulpan.perception

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.JoinsPlaces
import com.doradsoft.ulpan.LocalPairs
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.matching.DropMatchingGame
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.SilentAnswer
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.answerDragCancelled
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.roundToInt
import kotlin.random.Random

/** Sorting games share picking, dragging, the fall, feedback and restoration. */
internal abstract class DropRound<T : Any, D : Any>(
    pieces: List<T>, random: Random, destination: (T) -> D,
) : DropMatchingGame<T, D>(pieces, random, destination), Challenge {
    abstract val instruction: String
    open val labelled = true
    // Most placed pieces turn into a plain checkmark. Only a still-labelled card can replay.
    open val replayPlaced = false
    abstract fun pieceName(item: T): String
    abstract fun targetName(target: D): String
    open fun reading(item: T): Reading? = null
    open fun targetReading(target: D): Reading? = null

    @Composable abstract fun Piece(item: T)
    @Composable open fun Placed(item: T) { BoardText("✓", color = Teal) }
    @Composable abstract fun Target(target: D, contents: List<T>, newest: T?)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        DropBoard(this, solved, reader, answer)
    }
}

/** Physical coordinates, with the first item on the right. A release over a lane falls into it. */
internal class DropLayout(val width: Float, val height: Float, count: Int, destinations: Int, gap: Float) {
    private val columns = if (count > 4) count / 2 else count
    private val rows = count / columns
    private val shelf = (height - 6 * gap) / 2
    val pieces = List(count) { index ->
        val col = columns - 1 - index % columns
        val row = index / columns
        Rect(col * width / columns, row * shelf / rows,
            (col + 1) * width / columns, (row + 1) * shelf / rows).deflate(gap / 2)
    }
    val targets = List(destinations) { index ->
        val col = destinations - 1 - index
        Rect(col * width / destinations, height - shelf, (col + 1) * width / destinations, height)
            .deflate(gap / 2)
    }

    fun lane(point: Offset): Int? {
        if (point.x !in 0f..width || point.y !in shelf..height) return null
        return targets.lastIndex - (point.x * targets.size / width).toInt().coerceAtMost(targets.lastIndex)
    }
}

private data class Drag(val piece: Int, val point: Offset)
private data class Flight(val piece: Int, val target: Int, val from: Offset)

@Composable
private fun <T : Any, D : Any> DropBoard(
    game: DropRound<T, D>, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit,
) {
    var state by rememberSaveable { mutableStateOf(game.start) }
    var newest by remember { mutableStateOf<T?>(null) }
    BoxWithConstraints(Modifier.widthIn(max = 900.dp).heightIn(max = 580.dp).fillMaxSize(),
        contentAlignment = AbsoluteAlignment.TopLeft) {
        val density = LocalDensity.current
        val layout = remember(constraints, density, game) {
            DropLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
                game.pieces.size, game.targets.size, with(density) { 7.dp.toPx() })
        }
        fun area(rect: Rect) = with(density) {
            Modifier.absoluteOffset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                .size(rect.width.toDp(), rect.height.toDp())
        }
        var drag by remember(layout) { mutableStateOf<Drag?>(null) }
        var flight by remember(layout) { mutableStateOf<Flight?>(null) }
        val fall = remember(flight) { Animatable(0f) }
        val enabled = !solved && flight == null
        val hover = drag?.let { layout.lane(it.point) }
        val shape = RoundedCornerShape(18.dp)
        val pairs = LocalPairs.current
        var corner by remember { mutableStateOf(Offset.Zero) }
        val places = layout.targets.withIndex().associate { (i, rect) -> i to rect.translate(corner) }
        JoinsPlaces(places, hover, drag?.piece)
        val latest by rememberUpdatedState(places)
        val guide = if (game.hint?.visible == true && enabled)
            state.first ?: game.pieces.indices.firstOrNull { it !in state.matched } else null
        fun release(piece: Int, target: Int, at: Offset) {
            if (!enabled || piece in state.matched) return
            game.hint?.dismiss()
            pairs?.joined()
            val landing = layout.targets[target].center
            val start = Offset(at.x, minOf(at.y, landing.y - layout.height * .16f))
            flight = Flight(piece, target, start)
        }
        LaunchedEffect(flight) {
            val drop = flight ?: return@LaunchedEffect
            fall.animateTo(1f, tween(400, easing = LinearEasing))
            val next = game.drop(state, drop.piece, drop.target)
            if (next === state) {
                reader.drop { answer(false) }
                fall.animateTo(0f, tween(280))
                state = state.copy(first = null)
            } else {
                state = next
                newest = game.pieces[drop.piece]
                if (game.solved(next)) reader.drop { answer(true) }
            }
            flight = null
        }

        Box(Modifier.fillMaxSize().onGloballyPositioned { corner = it.positionInRoot() }.pointerInput(layout, state, enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val piece = layout.pieces.indexOfFirst { it.contains(down.position) }
                if (piece < 0 || piece in state.matched) return@awaitEachGesture
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id } ?: break
                        if (answerDragCancelled(down, change, drag != null)) break
                        if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            change.consume()
                            if (drag == null) {
                                pairs?.begin()
                                if (game.labelled) game.reading(game.pieces[piece])?.let(reader::lift)
                            }
                            drag = Drag(piece, change.position)
                        }
                        if (change.pressed) continue
                        if (drag != null) layout.lane(change.position)?.let { lane ->
                            pairs?.drop(lane, latest[lane], piece) { release(piece, it, change.position) } ?: release(piece, lane, change.position)
                        }
                        break
                    }
                } finally {
                    drag = null
                }
            }
        }, contentAlignment = AbsoluteAlignment.TopLeft) {
            for ((index, item) in game.pieces.withIndex()) {
                val reading = game.reading(item)
                val placed = index in state.matched
                val moving = drag?.piece == index || flight?.piece == index
                val active = (drag?.piece ?: state.first) == index
                Box(area(layout.pieces[index]).clip(shape)
                    .background(when {
                        placed -> Color(0xFFE1F3EB)
                        active || guide == index -> Color(0xFFFFEAC0)
                        else -> Color.White
                    }).border(if (active) 2.dp else 1.dp, if (active) Teal else Color(0xFFE7D2AE), shape)
                    .testTag("drop-piece-$index").semantics {
                        contentDescription = game.pieceName(item)
                        selected = active
                        if (placed) stateDescription = "הושלם"
                    }.answerClick(enabled = if (placed) game.replayPlaced && reading != null && flight == null else enabled,
                        onPreview = if (game.labelled && reading != null) ({ reader.read(reading) }) else ConsumeAnswerHold,
                        card = index,
                    ) {
                        fun read() {
                            reading?.let { reader.read(it) }
                        }
                        if (placed) {
                            read()
                            return@answerClick
                        }
                        fun tap() {
                            state = if (active) state.copy(first = null) else game.pickFirst(state, index)
                            read()
                        }
                        pairs?.tap(places, ::read, { release(index, it, layout.pieces[index].center) }, ::tap) ?: tap()
                    }, contentAlignment = Alignment.Center) {
                    if (placed) game.Placed(item) else if (!moving) game.Piece(item)
                }
            }
            BoardText(if (solved) "✓" else game.instruction,
                Modifier.align(Alignment.Center).height(36.dp), Teal)
            for ((index, target) in game.targets.withIndex()) {
                val reading = game.targetReading(target)
                val speakTarget: (() -> Unit)? = when {
                    reading != null -> ({ reader.read(reading) })
                    game.labelled -> ({ reader.preview(game.targetName(target)) })
                    else -> null
                }
                val occupants = game.contents(state, index)
                val marked = hover == index || flight?.target == index ||
                    (guide != null && game.accepts(guide, index))
                Box(area(layout.targets[index]).clip(shape)
                    .background(if (marked) Color(0xFFFFE6A6) else Color(0xFFE3F2EF))
                    .testTag("drop-target-$index").semantics {
                        contentDescription = game.targetName(target)
                        stateDescription = "הונחו ${occupants.size}"
                    }.answerClick(enabled = enabled,
                        onPreview = speakTarget ?: SilentAnswer,
                    ) {
                        val piece = state.first
                        if (piece == null) speakTarget?.invoke()
                        else release(piece, index, layout.pieces[piece].center)
                    }, contentAlignment = Alignment.Center) {
                    game.Target(target, occupants, newest)
                }
            }
            val moving = drag ?: flight?.let { drop ->
                val target = layout.targets[drop.target].center
                val t = fall.value
                // Constant horizontal speed, vertical acceleration proportional to elapsed time.
                val point = lerp(drop.from, target, t)
                Drag(drop.piece, Offset(point.x, drop.from.y + (target.y - drop.from.y) * t * t))
            }
            if (moving != null) {
                val box = layout.pieces[moving.piece]
                Box(area(box.translate(moving.point - box.center)).testTag("drop-moving"),
                    contentAlignment = Alignment.Center) { game.Piece(game.pieces[moving.piece]) }
            }
        }
    }
}
