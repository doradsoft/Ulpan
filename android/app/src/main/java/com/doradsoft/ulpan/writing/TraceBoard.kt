package com.doradsoft.ulpan.writing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

// Save the child's own pen lines in notebook coordinates across rotation and PC resizing.
private val inkSaver = listSaver<List<List<Offset>>, FloatArray>(
    save = { strokes -> strokes.map { line ->
        FloatArray(line.size * 2) { if (it % 2 == 0) line[it / 2].x else line[it / 2].y }
    } },
    restore = { strokes -> strokes.map { line ->
        List(line.size / 2) { Offset(line[2 * it], line[2 * it + 1]) }
    } },
)

@Composable
internal fun TraceBoard(
    round: TraceRound, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit,
) {
    val neighbors = round.practice?.neighbors ?: rememberSaveable { mutableStateOf(true) }
    val context = round.word != null && neighbors.value
    var accepted by rememberSaveable(stateSaver = inkSaver) {
        mutableStateOf(emptyList<List<Offset>>())
    }
    var demo by remember { mutableStateOf(false) }
    var mistake by remember { mutableStateOf(emptyList<Offset>()) }
    val ink = remember { mutableStateListOf<Offset>() }
    val focus = round.focus(accepted.size)
    val model = round.models[focus]
    val paths = round.inkFor(focus, accepted)
    val step = paths.size
    val current = model.strokes.getOrNull(step)
    val demonstration = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(demo, step) {
        if (demo) {
            demonstration.snapTo(0f)
            demonstration.animateTo(1f, tween(1500, easing = LinearEasing))
            delay(350)
            demo = false
        }
    }
    LaunchedEffect(mistake) {
        if (mistake.isNotEmpty()) {
            fade.snapTo(1f)
            fade.animateTo(0f, tween(600))
            mistake = emptyList()
        }
    }

    val showExample = {
        reader.readPrompt(model.reading, emptyList())
        demo = current != null
    }
    val undo = {
        reader.stop()
        demo = false
        mistake = emptyList()
        accepted = accepted.dropLast(1)
    }
    val pad = @Composable { modifier: Modifier ->
        Canvas(modifier
            .testTag("trace-pad").semantics {
                contentDescription = "כתיבת האות ${model.letter}"
                stateDescription = if (solved) "הושלם" else "קו ${step + 1} מתוך ${model.strokes.size}"
            }
            .pointerInput(accepted.size, solved, context) {
                if (current == null || solved) return@pointerInput
                // Consume the first movement too, so vertical strokes cannot scroll the page.
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    // The PC window can change size between strokes without a new pointer handler.
                    val unit = size.width / 100f
                    reader.stop()
                    demo = false
                    mistake = emptyList()
                    ink.add(down.position / unit)
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            change.consume()
                            val point = change.position / unit
                            if ((point - ink.last()).getDistance() > .65f && ink.size < 512) ink.add(point)
                            if (!change.pressed) {
                                val line = ink.toList()
                                if (matchesStroke(current, line)) {
                                    accepted = accepted + listOf(line)
                                    if (accepted.size == round.strokeCount) answer(true)
                                    else if (round.focus(accepted.size) != focus) {
                                        reader.readPrompt(round.models[focus + 1].reading, emptyList())
                                    }
                                } else {
                                    mistake = line
                                    answer(false)
                                }
                                break
                            }
                        }
                    } finally {
                        ink.clear()
                    }
                }
            }) {
            drawNotebook(model, round.dashSpacing, paths, ink, mistake, fade.value,
                if (demo) demonstration.value else null)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val strip = (maxHeight * .16f).coerceIn(62.dp, 90.dp)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (round.practice != null || round.word != null) {
                TraceSettings(round.practice, round.word != null, neighbors)
            }
            if (round.word != null) {
                TraceWord(round, accepted, ink, reader, Modifier.height(strip).widthIn(max = 620.dp).fillMaxWidth())
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                if (solved && round.word != null) {
                    FinishedWord(round, accepted)
                } else {
                    WritingDesk(model, step, solved, accepted.isNotEmpty(), showExample, undo,
                        Modifier.weight(1f).fillMaxWidth(), context) { side ->
                        TraceSheet(round, accepted, focus, context, side, pad)
                    }
                }
            }
        }
    }
}

@Composable
private fun TraceSheet(
    round: TraceRound, strokes: List<List<Offset>>, focus: Int, context: Boolean, side: Dp,
    pad: @Composable (Modifier) -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val width = if (context) side * sheetRatio else side
    Box(Modifier.size(width, side).clip(shape).background(Color.White)
        .border(1.dp, Color(0xFFE1CCA5), shape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) { drawRules() }
        if (context) {
            // Hebrew moves from right to left. Empty margins at either end keep the pen area stable.
            for (index in listOf(focus - 1, focus + 1)) {
                val alignment = if (index < focus) Alignment.CenterStart else Alignment.CenterEnd
                val slot = Modifier.align(alignment).fillMaxHeight().width((width - side) / 2)
                    .background(Color(0x16126558))
                if (index in round.models.indices) {
                    val neighbor = round.models[index]
                    val paths = round.inkFor(index, strokes)
                    Canvas(slot.testTag("trace-neighbor-$index").semantics {
                        contentDescription = neighbor.reading.text
                        stateDescription = if (index < focus) "הושלם" else "טרם נכתב"
                    }) { drawWordLetter(neighbor, paths) }
                } else Spacer(slot)
            }
        }
        pad(Modifier.size(side))
    }
}

@Composable
private fun FinishedWord(round: TraceRound, strokes: List<List<Offset>>) {
    val shape = RoundedCornerShape(20.dp)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val cell = minOf(maxWidth / round.models.size, maxHeight * .68f, 148.dp)
        Box(Modifier.size(cell * round.models.size, cell / .68f).clip(shape)
            .background(Color.White).border(1.dp, Color(0xFFE1CCA5), shape).testTag("trace-complete")) {
            Canvas(Modifier.fillMaxSize()) { drawRules() }
            Row(Modifier.fillMaxSize()) {
                for ((index, model) in round.models.withIndex()) {
                    val paths = round.inkFor(index, strokes)
                    Canvas(Modifier.weight(1f).fillMaxHeight()) { drawWordLetter(model, paths) }
                }
            }
        }
    }
}

private const val sheetRatio = 2.12f

@Composable
private fun WritingDesk(
    model: TraceLetter, step: Int, solved: Boolean, canUndo: Boolean,
    showExample: () -> Unit, undo: () -> Unit, modifier: Modifier, context: Boolean,
    sheet: @Composable (Dp) -> Unit,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = 10.dp
        val ratio = if (context) sheetRatio else 1f
        val sideBySide = maxWidth >= 490.dp && maxWidth >= maxHeight
        val label = if (solved) "כל הכבוד!" else "קו ${step + 1} מתוך ${model.strokes.size}"
        val preview = @Composable { modifier: Modifier ->
            Pressable(modifier, Color(0xFFFFEAB7), Color(0xFFDCA650), tag = "trace-demo", onClick = showExample) {
                Column(Modifier.fillMaxSize().padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.weight(1f).aspectRatio(1f).semantics {
                        contentDescription = "האות ${model.letter}"
                    }) { drawExample(model, step) }
                    TraceText(if (solved) model.reading.text else "הדגמה", Modifier.fillMaxWidth(), Ink)
                }
            }
        }
        val back = @Composable { modifier: Modifier ->
            val enabled = canUndo && !solved
            Pressable(modifier.height(48.dp), if (enabled) Color.White else Color(0xFFF6F2E9),
                Color(0xFFD7C6A7), enabled, "trace-undo", undo) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TraceText("ביטול קו", Modifier.fillMaxWidth(), if (enabled) Teal else Color(0xFF847F75))
                }
            }
        }
        if (sideBySide) {
            val panel = (maxHeight * .44f).coerceIn(98.dp, 168.dp)
            val side = minOf(maxHeight, (maxWidth - panel - gap) / ratio, 550.dp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
                Column(Modifier.width(panel), verticalArrangement = Arrangement.spacedBy(gap)) {
                    preview(Modifier.fillMaxWidth().height(minOf(panel * 1.22f, this@BoxWithConstraints.maxHeight - 104.dp)))
                    TraceText(label, Modifier.fillMaxWidth(), Teal)
                    back(Modifier.fillMaxWidth())
                }
                sheet(side)
            }
        } else {
            val bar = (maxHeight * .24f).coerceIn(82.dp, 130.dp)
            val side = minOf(maxHeight - bar - gap, maxWidth / ratio, 550.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.widthIn(max = 550.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    preview(Modifier.size(minOf(bar, this@BoxWithConstraints.maxWidth * .32f), bar))
                    TraceText(label, Modifier.weight(1f), Teal)
                    back(Modifier.width(minOf(114.dp, this@BoxWithConstraints.maxWidth * .31f)))
                }
                sheet(side)
            }
        }
    }
}
