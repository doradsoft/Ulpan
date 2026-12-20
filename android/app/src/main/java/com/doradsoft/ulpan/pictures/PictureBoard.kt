package com.doradsoft.ulpan.pictures

import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong
import kotlin.math.roundToInt

@Composable
internal fun PictureBoard(
    round: PictureRound, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit,
) {
    val scene = round.scene
    val resources = LocalContext.current.resources
    val bitmap = remember(scene, resources) { BitmapFactory.decodeResource(resources, scene.background) }
    val painting = remember(bitmap) { bitmap.asImageBitmap() }
    val patches = remember(bitmap, round) {
        if (round.comparing) round.targets.map { it.patch(bitmap, scene).asImageBitmap() } else emptyList()
    }
    var magnify by remember { mutableStateOf<Offset?>(null) }
    var found by rememberSaveable { mutableIntStateOf(0) }
    fun marked(index: Int) = found and (1 shl index) != 0
    val hint = if (round.hint.visible) round.targets.indices.firstOrNull { !marked(it) } else null
    fun choose(index: Int?) {
        if (solved) return
        if (index == null) return answer(false)
        if (marked(index)) return
        round.hint.dismiss()
        found = found or (1 shl index)
        if (found.countOneBits() == round.targets.size) answer(true)
    }
    val panel = @Composable { side: Int, modifier: Modifier, alignment: Alignment ->
        Box(modifier, contentAlignment = alignment) {
            val shape = RoundedCornerShape(16.dp)
            Box(Modifier.aspectRatio(round.scene.aspect).clip(shape).border(1.dp, Color(0xFFC6A26D), shape)
                .testTag("picture-$side").pointerInput(round, solved) {
                    if (!solved) detectTapGestures(
                        onTap = { tap ->
                            choose(round.hit(tap.x / size.width, tap.y / size.height, 14.dp.toPx() / size.width))
                        },
                        onLongPress = { at -> magnify = Offset(at.x / size.width, at.y / size.height) },
                        onPress = { try { tryAwaitRelease() } finally { magnify = null } },
                    )
                }) {
                // Hold either view to inspect the same detail in both. Keep the focal point under the finger.
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val point = magnify
                    scaleX = if (point == null) 1f else 2.25f
                    scaleY = scaleX
                    transformOrigin = point?.let { TransformOrigin(it.x, it.y) } ?: TransformOrigin.Center
                }) {
                    Image(painting, scene.description, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    Canvas(Modifier.fillMaxSize()) {
                        val sx = size.width / scene.width
                        val sy = size.height / scene.height
                        round.targets.forEachIndexed { i, d ->
                            val at = Offset(d.x * sx, d.y * sy)
                            if (side == round.alteredSide) {
                                drawImage(patches[i],
                                    dstOffset = IntOffset(((d.x - d.rx) * sx).roundToInt(), ((d.y - d.ry) * sy).roundToInt()),
                                    dstSize = IntSize((2 * d.rx * sx).roundToInt(), (2 * d.ry * sy).roundToInt()))
                            }
                            if (marked(i) || hint == i) {
                                val rx = (d.rx * sx + 4.dp.toPx()).coerceAtLeast(12.dp.toPx())
                                val ry = (d.ry * sy + 4.dp.toPx()).coerceAtLeast(12.dp.toPx())
                                val corner = at - Offset(rx, ry)
                                val oval = Size(2 * rx, 2 * ry)
                                drawOval(Color.White, corner, oval, style = Stroke(5.dp.toPx()))
                                drawOval(if (marked(i)) Teal else Color(0xFFE68511), corner, oval,
                                    style = Stroke(2.5.dp.toPx()))
                            }
                        }
                    }
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val across = maxWidth > maxHeight * 1.4f
        val short = maxHeight < 345.dp
        val labels = !short && maxWidth >= (round.targets.size * 88).dp
        val clueHeight = if (solved) 0.dp else if (short || round.comparing) 54.dp else 88.dp
        val stack = round.comparing && !across
        val paintingHeight = maxWidth / scene.aspect
        // On tall phones keep the prompt, artwork, clues and caption together.
        val limit = if (stack) paintingHeight * 2 + 8.dp else paintingHeight
        Column(Modifier.heightIn(max = limit + clueHeight + 16.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (round.comparing && across) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    panel(0, Modifier.weight(1f).fillMaxHeight(), Alignment.CenterEnd)
                    panel(1, Modifier.weight(1f).fillMaxHeight(), Alignment.CenterStart)
                }
            } else {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val slot = Modifier.fillMaxWidth().weight(1f)
                    if (round.comparing) {
                        panel(0, slot, Alignment.BottomCenter)
                        panel(1, slot, Alignment.TopCenter)
                    } else panel(0, slot, Alignment.Center)
                }
            }
            if (!solved) Row(Modifier.widthIn(max = 630.dp).fillMaxWidth().height(clueHeight),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                val total = round.targets.size
                val count = found.countOneBits()
                if (round.comparing) {
                    Text("מצאתם $count מתוך $total", Modifier.testTag("picture-progress")
                        .semantics { liveRegion = LiveRegionMode.Polite },
                        fontFamily = Body, fontSize = 19.sp, color = Ink, fontWeight = FontWeight.Bold)
                } else {
                    round.targets.forEachIndexed { i, target ->
                        val name = target.name
                        val done = marked(i)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                            .background(if (done) Color(0xFFCCF0DB) else Color(0xFFFFEDC1))
                            .testTag("clue-$i").clickable(enabled = !solved && reader.soundOn,
                                role = Role.Button) { reader.read(name) }
                            .semantics {
                                if (!labels) contentDescription = name.text
                                stateDescription = if (done) "נמצא" else "טרם נמצא"
                            }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(if (short) 48.dp else 60.dp)) {
                                Canvas(Modifier.fillMaxSize().padding(4.dp).clip(RoundedCornerShape(11.dp))) {
                                    drawClue(painting, scene, target)
                                }
                                if (done) Text("✓", Modifier.align(Alignment.TopEnd).background(Teal, CircleShape)
                                    .padding(horizontal = 3.dp), fontSize = 14.sp, color = Color.White)
                            }
                            if (labels) ReadAlongText(readAlong(name.text, reader.highlightFor(name)),
                                style = TextStyle(color = Ink, fontFamily = Body,
                                    fontSize = 15.sp, lineHeight = 24.sp), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Fit the full detail and some context into the clue without distorting the painting. */
private fun DrawScope.drawClue(painting: ImageBitmap, scene: PictureScene, target: Detail) {
    val scale = painting.width.toFloat() / scene.width
    val crop = maxOf(target.rx * 2 / size.width, target.ry * 2 / size.height) * scale * 1.28f
    val w = (size.width * crop).roundToInt().coerceIn(1, painting.width)
    val h = (size.height * crop).roundToInt().coerceIn(1, painting.height)
    val x = (target.x * scale - w / 2f).roundToInt().coerceIn(0, painting.width - w)
    val y = (target.y * scale - h / 2f).roundToInt().coerceIn(0, painting.height - h)
    drawImage(painting, srcOffset = IntOffset(x, y), srcSize = IntSize(w, h),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
}
