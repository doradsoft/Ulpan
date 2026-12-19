package com.doradsoft.ulpan.jigsaw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal fun Int.hasPiece(id: Int) = this and (1 shl id) != 0
internal data class Drag(val id: Int, val at: Offset)

@Composable
internal fun JigsawBoard(round: JigsawRound, solved: Boolean, answer: (Boolean) -> Unit) {
    val image = ImageBitmap.imageResource(round.scene.background)
    var placed by rememberSaveable { mutableIntStateOf(0) }
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    var hint by remember { mutableStateOf(false) }
    var miss by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(hint) {
        if (hint) {
            delay(3200)
            hint = false
        }
    }
    LaunchedEffect(miss) {
        if (miss != null) {
            delay(650)
            miss = null
        }
    }
    fun place(piece: Int, spot: Int) {
        if (solved || placed.hasPiece(piece) || placed.hasPiece(spot)) return
        if (piece != spot) {
            miss = spot
            answer(false)
        } else {
            miss = null
            hint = false
            chosen = null
            placed = placed or (1 shl piece)
            if (placed.countOneBits() == round.count) answer(true)
        }
    }

    val text = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, color = Ink)
    val autoSize = TextAutoSize.StepBased(11.sp, 19.sp, .5.sp)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (solved) {
            Image(image, round.source, Modifier.fillMaxWidth().weight(1f).testTag("jigsaw-complete"))
            BasicText(round.source, Modifier.padding(top = 6.dp), style = text, autoSize = autoSize, maxLines = 1)
            return@Column
        }
        JigsawStage(round, image, placed, chosen, hint, miss, Modifier.weight(1f).fillMaxWidth(),
            select = { chosen = it }, place = ::place)
        Row(Modifier.widthIn(max = 620.dp).fillMaxWidth().height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BasicText("${placed.countOneBits()} מתוך ${round.count}",
                Modifier.testTag("jigsaw-count").semantics { liveRegion = LiveRegionMode.Polite }
                    .background(Color(0xFFDAF1E7), RoundedCornerShape(16.dp))
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                style = text.copy(color = Teal, fontSize = 17.sp))
            BasicText(if (chosen == null) "גררו חלק או בחרו בו" else "בחרו מקום לחלק",
                Modifier.weight(1f), maxLines = 1, style = text, autoSize = autoSize)
            TextButton(onClick = { hint = !hint }, modifier = Modifier.testTag("jigsaw-hint")
                .semantics { stateDescription = if (hint) "רמז מוצג" else "רמז מוסתר" }) {
                Text("רמז", color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun JigsawStage(
    round: JigsawRound, image: ImageBitmap, placed: Int, chosen: Int?, hint: Boolean, miss: Int?,
    modifier: Modifier, select: (Int?) -> Unit, place: (Int, Int) -> Unit,
) {
    BoxWithConstraints(modifier.padding(3.dp)) {
        if (constraints.maxWidth == 0 || constraints.maxHeight == 0) return@BoxWithConstraints
        val density = LocalDensity.current
        val layout = remember(round, constraints, density) {
            JigsawLayout(round, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
                with(density) { 9.dp.toPx() })
        }
        val art = remember(layout) { JigsawArt(round, layout) }
        var drag by remember(layout, placed) { mutableStateOf<Drag?>(null) }
        fun area(rect: Rect) = with(density) {
            Modifier.absoluteOffset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                .size(rect.width.toDp(), rect.height.toDp())
        }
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
                        if (change.isConsumed) break
                        // Leave stationary presses to the same clickable controls as keyboard users.
                        if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            if (drag == null) select(id)
                            change.consume()
                            drag = Drag(id, change.position)
                            if (!change.pressed) layout.dropAt(change.position, id)?.let { place(id, it) }
                        }
                        if (!change.pressed) break
                    }
                } finally {
                    drag = null
                }
            }
        }, contentAlignment = AbsoluteAlignment.TopLeft) {
            Canvas(Modifier.fillMaxSize()) {
                with(art) { draw(image, placed, chosen, hint, miss, drag) }
            }
            for ((index, id) in round.tray.withIndex()) {
                if (placed.hasPiece(id)) continue
                Box(area(layout.pockets[index]).testTag("jigsaw-piece-$id")
                    .semantics {
                        contentDescription = "חלק ${index + 1}"
                        selected = chosen == id
                    }.clickable(role = Role.Button) { select(if (chosen == id) null else id) })
            }
            for ((spot, rect) in layout.places.withIndex()) {
                if (placed.hasPiece(spot)) continue
                Box(area(rect).testTag("jigsaw-place-$spot").semantics {
                    val row = spot / round.columns + 1
                    val column = round.columns - spot % round.columns
                    contentDescription = "שורה $row, עמודה $column מימין"
                }.clickable(enabled = chosen != null, role = Role.Button, onClickLabel = "הנחת החלק") {
                    if (chosen != null) place(chosen, spot)
                })
            }
        }
    }
}
