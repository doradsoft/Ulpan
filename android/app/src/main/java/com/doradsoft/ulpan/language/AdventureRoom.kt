package com.doradsoft.ulpan.language

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick

@Composable
internal fun Room(
    board: RoomBoard, play: AdventurePlay, pack: AdventurePack, reader: BoardReader<Reading>, available: Dp,
    choose: (String) -> Unit, onPlace: (String, Position) -> Unit,
) {
    val placed = board.instructions.take(if (play.solved) board.instructions.size else play.step)
    val targets = remember(play.step, play.solved) { mutableStateMapOf<Position, Rect>() }
    val pairs = remember(reader, play.step, play.solved) { Pairs(reader) { play.step } }
    var hover by remember { mutableStateOf<Position?>(null) }
    fun place(item: String, position: Position) {
        pairs.joined()
        onPlace(item, position)
    }

    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Keep tray and table simultaneously reachable in a short landscape window.
        val sideTray = maxWidth > 530.dp && available < 340.dp
        val width = if (sideTray) maxWidth * .61f else maxWidth
        val tray = minOf(maxWidth / board.choices.size - 8.dp, (available * .24f).coerceIn(65.dp, 135.dp))
        val scene = minOf(width * .86f, if (sideTray) available else (available - tray - 12.dp).coerceAtLeast(170.dp))
        val card = if (sideTray) minOf((maxWidth - width) / 2 - 10.dp, scene / 2 - 5.dp) else tray
        val total = if (sideTray) scene else scene + tray + 12.dp
        Box(Modifier.height(total).fillMaxWidth()) {
            Paired(pairs) {
                val sceneAlign = if (sideTray) Alignment.CenterStart else Alignment.TopCenter
                Box(Modifier.fillMaxSize()) {
                    BoxWithConstraints(Modifier.align(sceneAlign).width(minOf(width, scene * 1.85f)).height(scene)
                        .clip(RoundedCornerShape(22.dp)).testTag("room-scene"), contentAlignment = AbsoluteAlignment.TopLeft) {
                        Image(painterResource(R.drawable.lang_room_bg), null, Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop)
                        // The table art is square. Its top surface is at 17–31%, and its feet end at 90%.
                        val table = minOf(maxHeight * .87f, maxWidth * .57f)
                        val center = maxWidth * if (board.places.size == 2) .5f else .43f
                        val top = maxHeight * .94f - table * .9f
                        Image(painterResource(R.drawable.lang_table), "table",
                            Modifier.absoluteOffset(center - table / 2, top).size(table))
                        val zone = (table * .38f).coerceAtLeast(48.dp)
                        for (position in board.places) {
                            val x = if (position == Position.NEXT) center + table * .71f else center
                            val y = top + table * if (position == Position.ON) .25f else .86f
                            val spot = Modifier.absoluteOffset(x - zone / 2, y - zone).size(zone)
                            val filled = placed.firstOrNull { it.place == position }
                            val tag = position.name.lowercase()
                            if (filled != null) {
                                val entry = pack.words.getValue(filled.item)
                                Illustration(entry, spot.testTag("room-placed-$tag").clickable(role = Role.Button) {
                                    reader.preview(pack.pronunciations.getValue(filled.text))
                                })
                            } else if (!play.solved) {
                                val lit = hover == position
                                val reading = pack.pronunciations.getValue(position.spoken)
                                Box(spot.testTag("room-place-$tag").onGloballyPositioned { targets[position] = it.boundsInRoot() }
                                    .drawBehind {
                                        val corner = CornerRadius(15.dp.toPx())
                                        drawRoundRect(if (lit) Color(0xFFFFE090) else Color(0xCDFFFEF2), cornerRadius = corner)
                                        drawRoundRect(Teal, cornerRadius = corner,
                                            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(
                                                floatArrayOf(7.dp.toPx(), 4.dp.toPx()))))
                                    }.answerClick(onPreview = { reader.preview(reading) }) {
                                        play.picks.singleOrNull()?.let { place(it, position) }
                                    }.semantics { contentDescription = reading.text })
                            }
                        }
                    }
                    val perRow = if (sideTray) 2 else board.choices.size
                    Column(Modifier.align(if (sideTray) Alignment.CenterEnd else Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        board.choices.chunked(perRow).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (id in row) {
                                    val entry = pack.words.getValue(id)
                                    val reading = pack.pronunciations.getValue(entry.text)
                                    if (placed.any { it.item == id } || play.solved) {
                                        Box(Modifier.size(card).background(Color(0xFFEFEADA), RoundedCornerShape(18.dp)))
                                    } else {
                                        val selected = id in play.picks
                                        DragCard("room-item-$id", reading, selected, 0f, targets, reader, { hover = it },
                                            onDrop = { place(id, it) }, onTap = { choose(id) }, modifier = Modifier.size(card),
                                            paper = if (selected && play.wrong) Color(0xFFFFE1D9) else Color.White) {
                                            Illustration(entry, Modifier.fillMaxSize().padding(6.dp), null)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
