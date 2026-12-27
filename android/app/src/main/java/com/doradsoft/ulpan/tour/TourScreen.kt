package com.doradsoft.ulpan.tour

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.gates.*
import com.doradsoft.ulpan.speech.*
import kotlin.math.roundToInt

private val sand = Color(0xFFE1D1B6)
private val gold = Color(0xFFFFD785)
private val panel = RoundedCornerShape(22.dp)
internal val tourQuestion = Reading("אי|זה ש|ער ל|פ|ני|נו?", "ˈe|ze ʃˈa|ʔaʁ le|fa|nˈe|nu")

@Composable
fun TourScreen(onHome: () -> Unit, difficulty: Difficulty = Difficulty.BIG) {
    var tour by rememberSaveable {
        mutableStateOf(DealHistory.dealFresh("TOUR", signature = { it.route.joinToString(",") }) {
            Tour(seed = it, difficulty = difficulty)
        }.second)
    }
    val reader = rememberBoardReader(remember { Gate.entries.associateWith { it.reading } }, listOf(tourQuestion, retry))
    var arrived by rememberSaveable { mutableStateOf(false) }
    val journey = remember(tour.seed, tour.index) {
        Animatable(if (arrived || tour.selection != null) 1f else 0f)
    }
    val progress = if (arrived || tour.selection != null) 1f else journey.value
    val scroll = key(tour.seed, tour.index) { rememberScrollState() }
    var target by remember { mutableStateOf(Rect.Zero) }
    var root by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf<Gate?>(null) }
    var cursor by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(difficulty) {
        if (tour.difficulty != difficulty) {
            reader.stop()
            dragging = null
            tour = tour.withDifficulty(difficulty)
        }
    }
    LaunchedEffect(journey) {
        if (journey.value < 1f) {
            journey.animateTo(1f, tween(1800, easing = LinearEasing))
            arrived = true
        }
    }
    fun pick(gate: Gate) {
        if (tour.solved && gate != tour.gate) return
        val next = tour.pick(gate)
        if (next.mistake) Analytics.visit.mistake()
        reader.read(gate, if (next.mistake) retry else null,
            applause = Applause.forCompletion(!tour.solved && next.solved, next.complete))
        tour = next
    }
    val pickOnDrop by rememberUpdatedState { gate: Gate -> pick(gate) }
    val advance = {
        reader.stop()
        val next = tour.advance()
        arrived = !tour.complete && next.walkingFrom == null
        tour = next
    }
    var detail by rememberSaveable { mutableStateOf<MapDetail?>(null) }
    var studying by rememberSaveable { mutableStateOf(false) }
    if (studying) StudyUnit(Game.TOUR) { studying = false }
    fun jump(target: Gate) {
        val current = target == tour.gate
        reader.stop()
        detail = null
        dragging = null
        arrived = true
        tour = tour.jump(target)
        if (tour.solved) reader.read(target)
        else if (current) reader.read(null, tourQuestion)
    }
    detail?.let { MapDialog(tour, progress, it, onGate = ::jump, onChange = { detail = it }) }
    AutoReadQuestion(reader, tourQuestion, key = tour.seed to tour.index,
        ready = !studying && arrived && tour.selection == null && detail == null && dragging == null)
    BoxWithConstraints(
        Modifier.fillMaxSize().onGloballyPositioned { root = it.positionInRoot() }
            .gameKeys(journey, { tour.options.getOrNull(it)?.let(::pick) }, onEnter = if (tour.solved) advance else null),
        contentAlignment = Alignment.Center,
    ) {
        val wide = maxWidth >= 720.dp || maxWidth >= 580.dp && maxHeight < 490.dp
        val width = maxWidth.coerceAtMost(if (wide) 1360.dp else 570.dp)
        val padding = if (wide) 26.dp else 14.dp
        val panelGap = 22.dp
        val innerWidth = width - padding * 2
        val controlsWidth = if (wide) ((innerWidth - panelGap) / 2.55f).coerceAtLeast(276.dp) else innerWidth
        val choices = tour.options
        val columns = if (choices.size == 6 && controlsWidth >= 440.dp) 3 else 2
        val rows = choices.size / columns
        val compactGrid = rows == 3 && maxHeight < 740.dp
        val gap = if (compactGrid) 6.dp else if (maxHeight < 670.dp) 8.dp else 14.dp
        val usable = (maxHeight - 96.dp - gap * 3).coerceIn(330.dp, 815.dp)
        val answerHeight = if (compactGrid) 48.dp else if (usable < 500.dp) 52.dp else 64.dp
        val answersHeight = answerHeight * rows + gap * (rows - 1)
        val mapHeight = if (wide) (usable - answersHeight - 64.dp - gap * 3).coerceAtLeast(115.dp)
            else (usable * 0.21f).coerceIn(114.dp, 175.dp)
        val sceneHeight = if (wide) usable else
            (usable - mapHeight - answersHeight - 64.dp - gap * 4).coerceIn(190.dp, 405.dp)

        val overGate = dragging?.takeIf { target.contains(cursor) }
        val scene = @Composable { modifier: Modifier ->
            StopView(tour, reader, progress, overGate, modifier
                .height(sceneHeight).onGloballyPositioned { target = it.boundsInRoot() })
        }
        val controls = @Composable { modifier: Modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
                MapPanel(tour, progress, Modifier.fillMaxWidth().height(mapHeight)
                    .clip(panel).border(1.dp, sand, panel), onGate = ::jump) {
                    reader.stop()
                    detail = it
                }
                repeat(rows) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(columns) { col ->
                            val slot = row * columns + col
                            val gate = choices[slot]
                            val chosen = tour.selection == gate
                            val enabled = !tour.solved || chosen
                            val fill = when {
                                dragging == gate -> gold
                                chosen && tour.solved -> Color(0xFFCEF0DE)
                                chosen -> Color(0xFFFFE6D8)
                                else -> Color.White
                            }
                            val edge = if (!chosen) sand else if (tour.solved) Teal else Color(0xFFAE4120)
                            var origin by remember { mutableStateOf(Offset.Zero) }
                            Pressable(
                                Modifier.weight(1f).height(answerHeight).semantics { selected = chosen }
                                    .onGloballyPositioned { origin = it.positionInRoot() }
                                    .dragAnswer(gate, !tour.solved, { origin }, { position ->
                                        dragging = if (position == null) null else gate
                                        if (position != null) cursor = position
                                    }, { if (target.contains(it)) pickOnDrop(gate) }),
                                fill, edge, enabled = enabled, tag = "option-${gate.name}",
                                onPreview = { reader.read(gate) },
                                onClick = { pick(gate) },
                            ) {
                                Row(Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (tour.solved && chosen) "✓" else (slot + 1).toString(),
                                        Modifier.size(25.dp).background(Paper, CircleShape), fontFamily = Body, color = Ink,
                                        fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    GateName(gate, reader.highlight.takeIf { reader.active == gate },
                                        Modifier.weight(1f).padding(horizontal = 3.dp))
                                }
                            }
                        }
                    }
                }
                TourFooter(tour, reader, advance)
            }
        }
        Column(
            Modifier.width(width).verticalScroll(scroll).padding(horizontal = padding, vertical = gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            GameHeader(Game.TOUR, tour.index + 1, tour.route.size, onHome,
                completed = tour.completed.mapTo(mutableSetOf()) { tour.route.indexOf(it) },
                onHint = {
                    reader.stop()
                    detail = MapDetail.HINT
                },
                hintVisible = detail == MapDetail.HINT,
                onStudy = {
                    reader.stop()
                    studying = true
                },
                onStep = { jump(tour.route[it]) })
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(panelGap),
                    verticalAlignment = Alignment.CenterVertically) {
                    scene(Modifier.weight(1f))
                    controls(Modifier.width(controlsWidth))
                }
            } else {
                scene(Modifier.fillMaxWidth())
                controls(Modifier.fillMaxWidth())
            }
        }
        dragging?.takeIf { overGate == null }?.let { gate ->
            Text(gate.label, Modifier.align(Alignment.TopEnd).absoluteOffset {
                IntOffset((cursor.x - root.x).roundToInt() - 75.dp.roundToPx(),
                    (cursor.y - root.y).roundToInt() - 52.dp.roundToPx())
            }.width(150.dp).background(gold, panel).padding(8.dp),
                textAlign = TextAlign.Center, color = Ink, fontFamily = Body,
                fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun StopView(tour: Tour, reader: BoardReader<Gate>, progress: Float, hovered: Gate?,
                     modifier: Modifier) {
    val arrive = photoOpacity(progress)
    Column(modifier.clip(panel).border(1.dp, sand, panel).testTag("stop-${tour.gate.name}")) {
        Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
            if (arrive < 1f) WallApproach(progress, Modifier.fillMaxSize().graphicsLayer {
                scaleX = if (tour.clockwise) 1f else -1f
            })
            Image(painterResource(tour.gate.photo), if (tour.solved) tour.gate.label else "השער שלפנינו",
                Modifier.fillMaxSize().testTag("gate-picture").graphicsLayer {
                    alpha = arrive
                    scaleX = 1f + 0.06f * (1f - arrive)
                    scaleY = scaleX
                }.background(Ink), contentScale = ContentScale.Fit)
        }
        // Keep the full photo and drop target steady from arrival through the answer.
        val label = when {
            tour.complete -> "יישר כוח! זיהיתם את כל השערים"
            tour.solved -> "✓  " + tour.gate.label
            hovered != null -> "הניחו כאן · " + hovered.label
            arrive < 0.3f -> "בדרך לשער…"
            else -> null
        }
        val fill = if (hovered != null) gold else if (tour.solved) Teal else Color.White
        Box(Modifier.fillMaxWidth().height(52.dp).background(fill).testTag("gate-caption"),
            contentAlignment = Alignment.Center) {
            if (label == null) {
                QuestionSign(reader, tourQuestion, Modifier.fillMaxSize())
            } else {
                BasicText(label, Modifier.padding(horizontal = 12.dp), maxLines = 1,
                    autoSize = TextAutoSize.StepBased(12.sp, 23.sp, 0.5.sp),
                    style = TextStyle(textAlign = TextAlign.Center, fontFamily = Heading,
                        fontWeight = FontWeight.ExtraBold, color = if (tour.solved) Color.White else Ink))
            }
        }
    }
}

@Composable
private fun TourFooter(tour: Tour, reader: BoardReader<Gate>, advance: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
        when {
            tour.solved -> AdvanceButton(if (tour.complete) "סיבוב נוסף" else "לשער הבא", tour.complete, tour.gate, onClick = advance)
            tour.mistake -> RetryMessage(reader.highlightFor(retry))
            else -> Text("גררו את שם השער לתמונה או הקישו עליו", fontFamily = Body,
                color = Teal, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

private fun Modifier.dragAnswer(
    gate: Gate, enabled: Boolean, origin: () -> Offset,
    move: (Offset?) -> Unit, drop: (Offset) -> Unit,
): Modifier = if (!enabled) this else pointerInput(gate) {
    awaitEachGesture {
        val press = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var moved = false
        try {
            while (true) {
                val pointer = awaitPointerEvent(PointerEventPass.Initial).changes
                    .firstOrNull { it.id == press.id } ?: break
                if (answerDragCancelled(press, pointer, moved)) break
                if ((pointer.position - press.position).getDistance() > viewConfiguration.touchSlop) moved = true
                if (moved) {
                    pointer.consume()
                    move(origin() + pointer.position)
                }
                if (!pointer.pressed) {
                    if (moved) drop(origin() + pointer.position)
                    break
                }
            }
        } finally {
            move(null)
        }
    }
}
