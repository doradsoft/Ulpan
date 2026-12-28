package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong

private val inks = listOf(Color(0xFF21BB96), Color(0xFF669AF2), Color(0xFFEF8A47), Color(0xFFB58AF2), Color(0xFFE782A7))
private val clue = Color(0xFFFFC03F)
private val type = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

@Composable
internal fun WordSearchBoard(
    round: WordSearchRound, reader: BoardReader<Reading>, solved: Boolean, choose: (Int?, Int) -> Unit,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
            BasicText("${round.topic}  ·  ${round.found.size} מתוך ${round.readings.size}",
                Modifier.testTag("words-count").semantics { liveRegion = LiveRegionMode.Polite },
                maxLines = 1, autoSize = TextAutoSize.StepBased(13.sp, 22.sp, .5.sp), style = type)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
            if (maxWidth >= 580.dp && maxWidth > maxHeight) {
                val listWidth = minOf(248.dp, maxWidth * .35f)
                val listHeight = minOf(maxHeight, 525.dp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    SearchLetters(round, solved, Modifier.weight(1f, fill = false), choose)
                    Column(Modifier.width(listWidth).heightIn(max = listHeight),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        round.square.terms.indices.forEach { id ->
                            SearchCard(round, reader, id, true, Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }
            } else {
                val cardsHeight = minOf(maxHeight * .24f, 125.dp)
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterVertically)) {
                    SearchLetters(round, solved, Modifier.weight(1f, fill = false), choose)
                    Row(Modifier.height(cardsHeight).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        round.square.terms.indices.forEach { id ->
                            SearchCard(round, reader, id, false, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchCard(round: WordSearchRound, reader: BoardReader<Reading>, id: Int, wide: Boolean, modifier: Modifier) {
    val term = round.square.terms[id]
    val done = id in round.found
    val accent = when {
        done -> inks[id]
        id == round.guide -> clue
        else -> Color(0xFFCCDBD6)
    }
    val shape = RoundedCornerShape(14.dp)
    val picture = studyPicture(term.art)
    val spoken = reader.highlightFor(term.reading)
    @Composable fun Label(mod: Modifier) {
        ReadAlongText(readAlong(term.text, spoken), mod, style = type, maxLines = 1,
            autoSize = TextAutoSize.StepBased(8.sp, if (wide) 27.sp else 22.sp, .5.sp))
    }
    Box(modifier.clip(shape).background(Color.White).background(accent.copy(alpha = if (done) .22f else .07f))
        .border(if (done || id == round.guide) 2.dp else 1.dp, accent, shape)
        .testTag("words-entry-$id").semantics { stateDescription = if (done) "נמצאה" else "טרם נמצאה" }
        .clickable(role = Role.Button, onClickLabel = "הקראת המילה") { reader.read(term.reading) }
        .padding(4.dp), contentAlignment = Alignment.Center) {
        if (wide) {
            Row(Modifier.fillMaxSize().padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(picture, null, Modifier.fillMaxWidth(.37f).fillMaxHeight())
                Label(Modifier.weight(1f).padding(horizontal = 6.dp))
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Image(picture, null, Modifier.fillMaxWidth().weight(1f))
                Label(Modifier.fillMaxWidth())
            }
        }
        if (done) Box(Modifier.align(Alignment.TopStart).size(19.dp).background(Teal, CircleShape),
            contentAlignment = Alignment.Center) {
            BasicText("✓", style = type.copy(color = Color.White, fontSize = 14.sp))
        }
    }
}

private class SearchLayout(val side: Int, width: Float) {
    val unit = width / side
    fun rect(id: Int) = Rect(Offset(id % side * unit, id / side * unit), Size(unit, unit))
    fun cell(at: Offset): Int? {
        if (at.x < 0 || at.y < 0 || at.x >= unit * side || at.y >= unit * side) return null
        return (at.y / unit).toInt() * side + (at.x / unit).toInt()
    }
}

@Composable
private fun SearchLetters(round: WordSearchRound, solved: Boolean, modifier: Modifier, choose: (Int?, Int) -> Unit) {
    val square = round.square
    val reply by rememberUpdatedState(choose)
    val shape = RoundedCornerShape(17.dp)
    BoxWithConstraints(modifier.aspectRatio(1f).clip(shape).background(Color.White)
        .border(2.dp, Color(0xFF9FC9BF), shape).padding(4.dp)) {
        val layout = remember(square, constraints) { SearchLayout(square.side, constraints.maxWidth.toFloat()) }
        val owners = remember(square, round.found.toMap()) {
            square.letters.indices.map { cell -> round.found.filterValues { cell in it }.keys.toList() }
        }
        var drag by remember(layout) { mutableStateOf<Pair<Int, Int>?>(null) }
        Box(Modifier.fillMaxSize().testTag("words-grid").pointerInput(layout, solved) {
            if (solved) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val start = layout.cell(down.position) ?: return@awaitEachGesture
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            change.consume()
                            val end = layout.cell(change.position)
                            if (end != null) {
                                drag = start to end
                                if (!change.pressed) reply(start, end)
                            }
                        }
                        if (!change.pressed) break
                    }
                } finally {
                    drag = null
                }
            }
        }, contentAlignment = AbsoluteAlignment.TopLeft) {
            Canvas(Modifier.fillMaxSize()) { drawSelections(round, layout, drag, owners) }
            for ((cell, letter) in square.letters.withIndex()) {
                val marked = owners[cell]
                Box(puzzleArea(layout.rect(cell)).testTag("words-cell-$cell").semantics {
                    contentDescription = "$letter, שורה ${cell / square.side + 1}, טור ${cell % square.side + 1} משמאל"
                    selected = round.anchor == cell
                    if (marked.isNotEmpty()) stateDescription = marked.joinToString { square.terms[it].text }
                }.clickable(enabled = !solved, role = Role.Button) { reply(null, cell) },
                    contentAlignment = Alignment.Center) {
                    BasicText(letter.toString(), Modifier.fillMaxWidth(), maxLines = 1,
                        autoSize = TextAutoSize.StepBased(10.sp, 39.sp, .5.sp), style = type)
                }
            }
        }
    }
}

private fun DrawScope.drawSelections(
    round: WordSearchRound, layout: SearchLayout, drag: Pair<Int, Int>?, owners: List<List<Int>>,
) {
    val u = layout.unit
    val grid = Color(0xFFDCEAE6)
    for (i in 1 until layout.side) {
        drawLine(grid, Offset(i * u, 0f), Offset(i * u, size.height), 1.dp.toPx())
        drawLine(grid, Offset(0f, i * u), Offset(size.width, i * u), 1.dp.toPx())
    }
    fun mark(from: Int, to: Int, ink: Color) {
        val a = layout.rect(from).center
        val b = layout.rect(to).center
        drawLine(ink, a, b, .84f * u, StrokeCap.Round, alpha = .46f)
    }
    for ((id, path) in round.found) mark(path.first(), path.last(), inks[id])
    // Separate arcs preserve the identity of each word even at a crossing.
    for ((cell, found) in owners.withIndex()) {
        if (found.size < 2) continue
        val area = layout.rect(cell).deflate(.084f * u)
        val sweep = 360f / found.size
        for ((i, id) in found.withIndex()) drawArc(inks[id], sweep * i + 5f, sweep - 10f,
            false, area.topLeft, area.size, style = Stroke(.058f * u))
    }
    round.guide?.let { id ->
        val path = round.square.placements[id]
        mark(path.first(), path.last(), clue)
    }
    round.miss?.let { mark(it.first(), it.last(), Color(0xFFFF7867)) }
    if (drag == null) {
        round.anchor?.let { drawCircle(Teal, .428f * u, layout.rect(it).center, style = Stroke(.055f * u)) }
    } else {
        val legal = round.square.run(drag.first, drag.second) != null
        mark(drag.first, drag.second, if (legal) Teal else Color(0xFFDF9987))
    }
}
