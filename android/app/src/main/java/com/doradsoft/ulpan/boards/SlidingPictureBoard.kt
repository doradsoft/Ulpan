package com.doradsoft.ulpan.boards

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.pictures.PictureScene
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SlidingPictureBoard(
    scene: PictureScene, position: SlidingPosition, hint: TimedHint, solved: Boolean, finish: () -> Unit,
) {
    val image = ImageBitmap.imageResource(scene.background)
    var reveal by remember { mutableStateOf(false) }
    LaunchedEffect(solved) {
        if (solved) {
            delay(400)
            reveal = true
        }
    }
    if (reveal) {
        Image(image, scene.description, Modifier.fillMaxSize().testTag("sliding-complete"), contentScale = ContentScale.Fit)
        return
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false), contentAlignment = Alignment.Center) {
            val frame = RoundedCornerShape(16.dp)
            Box(Modifier.size(minOf(maxWidth, maxHeight)).clip(frame)
                .background(Ink).border(2.dp, Teal, frame).padding(5.dp)) {
                when {
                    solved -> Image(image, scene.description, Modifier.fillMaxSize().testTag("sliding-restored"),
                        contentScale = ContentScale.Crop)
                    hint.visible -> Image(image, scene.description, Modifier.fillMaxSize().testTag("sliding-reference")
                        .clickable(onClickLabel = "סגירת הרמז", onClick = hint::dismiss), contentScale = ContentScale.Crop)
                    else -> SlidingTiles(image, position, finish)
                }
            }
        }
        Row(Modifier.widthIn(max = 420.dp).fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val enabled = !solved && !hint.visible && position.canUndo
            SlideAction("ביטול מהלך", "undo", enabled, position::undo)
            SlideAction("מהתחלה", "restart", enabled, position::restart)
        }
    }
}

@Composable
private fun RowScope.SlideAction(text: String, id: String, enabled: Boolean, action: () -> Unit) {
    Pressable(Modifier.weight(1f), if (enabled) Color(0xFFDBF2E8) else Color(0xFFF1F0E9),
        if (enabled) Teal else Color(0xFFC7CFCA), enabled, "sliding-$id", action) {
        Box(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 20.sp, .5.sp),
                style = TextStyle(color = if (enabled) Ink else Color(0xFF63736F), fontFamily = Body,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        }
    }
}

@Composable
private fun SlidingTiles(image: ImageBitmap, position: SlidingPosition, finish: () -> Unit) {
    val side = position.deal.side
    val blank = position.blank
    val reply by rememberUpdatedState(finish)
    fun move(slot: Int) {
        if (!position.canSlide(slot)) return
        position.slide(slot)
        if (position.complete) reply()
    }

    BoxWithConstraints(Modifier.fillMaxSize().testTag("sliding-board"), contentAlignment = AbsoluteAlignment.TopLeft) {
        val unit = constraints.maxWidth.toFloat() / side
        val tileSize = with(LocalDensity.current) { unit.toDp() }
        fun origin(slot: Int) = IntOffset((slot % side * unit).roundToInt(), (slot / side * unit).roundToInt())
        val region = minOf(image.width, image.height)
        val crop = IntOffset((image.width - region) / 2, (image.height - region) / 2)
        var drag by remember { mutableStateOf<IntOffset?>(null) }
        var moving by remember { mutableIntStateOf(-1) }

        for ((slot, id) in position.tiles.withIndex()) {
            if (id == position.deal.hidden) continue
            key(id) {
                val target = if (moving == id) drag ?: origin(slot) else origin(slot)
                val offset by animateIntOffsetAsState(target, tween(if (moving == id) 45 else 130), label = "slide")
                val x = id % side
                val y = id / side
                val src = IntOffset(x * region / side, y * region / side)
                val extent = IntSize((x + 1) * region / side - src.x, (y + 1) * region / side - src.y)
                Canvas(Modifier.absoluteOffset { offset }.size(tileSize).padding(1.5.dp)
                    .clip(RoundedCornerShape(5.dp))) {
                    drawImage(image, srcOffset = crop + src, srcSize = extent,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Medium)
                }
            }
        }

        // Keep the hit regions still while the art moves. Drag distances are measured
        // from the initial press, even when the pointer leaves the neighboring tile.
        for (slot in position.tiles.indices) {
            val home = origin(slot)
            val hit = Modifier.absoluteOffset { home }.size(tileSize).testTag("sliding-$slot")
            val label = "שורה ${slot / side + 1}, טור ${slot % side + 1} משמאל"
            if (slot == blank) {
                Box(hit.semantics { contentDescription = "מקום פנוי, $label" })
                continue
            }
            val id = position.tiles[slot]
            val canMove = position.canSlide(slot)
            val direction = origin(blank) - home
            Box(hit.semantics { contentDescription = "חלק ${id + 1}, $label" }
                .pointerInput(slot, blank, unit) {
                    if (!canMove) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        try {
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                val delta = change.position - down.position
                                if (moving == id || delta.getDistance() > viewConfiguration.touchSlop) {
                                    change.consume()
                                    moving = id
                                    val distance = if (direction.x == 0) delta.y * direction.y.compareTo(0)
                                        else delta.x * direction.x.compareTo(0)
                                    val across = if (direction.x == 0) abs(delta.x) else abs(delta.y)
                                    drag = home + direction * (distance / unit).coerceIn(0f, 1f)
                                    if (!change.pressed && distance > unit * .22f && distance > across) move(slot)
                                }
                                if (!change.pressed) break
                            }
                        } finally {
                            moving = -1
                            drag = null
                        }
                    }
                }.clickable(enabled = canMove, role = Role.Button, onClickLabel = "החלקה למקום הפנוי") {
                    move(slot)
                })
        }
    }
}
