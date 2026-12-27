package com.doradsoft.ulpan.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.Drag
import com.doradsoft.ulpan.jigsaw.puzzleArea
import com.doradsoft.ulpan.perception.DropLayout
import com.doradsoft.ulpan.speech.*
import kotlinx.coroutines.delay

@Composable
internal fun ContinentScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val world = remember(assets) {
        Continents(assets.open("continents.tsv").bufferedReader().use { it.readLines() })
    }
    ChallengeRounds(game, home, level) { difficulty, random ->
        world.deal(difficulty, random).map(::ContinentRound)
    }
}

internal class ContinentRound(private val board: ContinentBoard) : Challenge {
    override val question = Reading("גר|רו כל מ|די|נה ל|י|ב|שת ש|לה", "ɡiʁ|ʁˈu kˈol me|di|nˈa la|ja|bˈe|ʃet ʃe|lˈa")
    override val readings = board.pieces.map { it.name } + board.targets
    override val source = "אפשר גם ללחוץ על מדינה ואז על יבשת"
    override val hint = TimedHint(4200)
    override fun minimumHeightFor(width: Dp) = if (width >= 105.dp * board.targets.size + 24.dp) 414.dp else 484.dp
    private var saved by mutableStateOf<MutableState<CountryTray>?>(null)
    private var feedback by mutableIntStateOf(-1)
    private var correct by mutableStateOf(false)
    private var attempt by mutableIntStateOf(0)
    override val progressValue get() = saved?.value?.progress?.matched?.size ?: 0

    private fun select(slot: Int, reader: BoardReader<Reading>, toggle: Boolean = false) {
        val tray = saved?.value ?: return
        val piece = tray.slots.getOrNull(slot) ?: return
        val next = if (toggle && piece == tray.progress.first) tray.progress.copy(first = null)
            else board.pickFirst(tray.progress, piece)
        saved?.value = tray.copy(progress = next)
        feedback = -1
        reader.read(board.pieces[piece].name)
    }

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? {
        if (saved?.value?.slots?.getOrNull(index) != null) hint.dismiss()
        select(index, reader, toggle = true)
        return null
    }

    override fun onLetter(index: Int, reader: BoardReader<Reading>): Boolean? {
        val region = board.targets.getOrNull(index) ?: return null
        val tray = saved?.value ?: return null
        val piece = tray.progress.first
        if (piece != null) {
            hint.dismiss()
            val next = board.place(tray, piece, index)
            feedback = index
            correct = next !== tray
            attempt++
            if (!correct) return false
            saved?.value = next
            if (board.solved(next.progress)) return true
        }
        reader.read(region)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val tray = rememberSaveable { mutableStateOf(board.initial) }
        SideEffect { saved = tray }
        val (progress, slots) = tray.value
        LaunchedEffect(attempt) {
            if (feedback >= 0) {
                delay(820)
                feedback = -1
            }
        }
        LaunchedEffect(hint.visible) {
            if (hint.visible && progress.first == null) select(slots.indexOfFirst { it != null }, reader)
        }
        fun place(target: Int) {
            onLetter(target, reader)?.let(answer)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max = 520.dp).fillMaxHeight(),
            contentAlignment = AbsoluteAlignment.TopLeft) {
            val dp = LocalDensity.current.density
            val count = board.targets.size
            val rows = if (count > 3 && maxWidth < 105.dp * count && maxHeight >= 236.dp) 2 else 1
            val gap = 7 * dp
            val layout = remember(constraints, dp, rows) {
                DropLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), 3, count / rows, gap)
            }
            // Each column can contain two continents on a phone. Hit-test the actual tiles.
            val targets = remember(layout) {
                List(count) { i ->
                    val column = layout.targets[i % layout.targets.size]
                    val row = i / layout.targets.size
                    val h = (column.height + gap) / rows
                    val top = column.top + row * h
                    Rect(column.left, top, column.right, top + h - gap)
                }
            }
            var drag by remember(layout, slots) { mutableStateOf<Drag?>(null) }
            Box(Modifier.fillMaxSize().pointerInput(layout, slots, solved) {
                if (solved) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val slot = layout.pieces.indexOfFirst { it.contains(down.position) }
                    if (slots.getOrNull(slot) == null) return@awaitEachGesture
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id } ?: break
                            if (answerDragCancelled(down, event, drag != null)) break
                            if (drag != null || (event.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                if (drag == null && saved?.value?.progress?.first != slots[slot]) {
                                    hint.dismiss()
                                    select(slot, reader)
                                }
                                event.consume()
                                drag = Drag(slot, event.position)
                                if (!event.pressed) {
                                    val destination = targets.indexOfFirst { it.contains(event.position) }
                                    if (destination >= 0) place(destination)
                                }
                            }
                            if (!event.pressed) break
                        }
                    } finally {
                        drag = null
                    }
                }
            }, contentAlignment = AbsoluteAlignment.TopLeft) {
                for ((slot, piece) in slots.withIndex()) {
                    if (piece == null) continue
                    val card = board.pieces[piece]
                    val active = progress.first == piece
                    val bounds = layout.pieces[slot]
                    val move = drag?.takeIf { it.id == slot }
                    val cardArea = if (move == null) puzzleArea(bounds) else {
                        // Lift the original card above the fingertip, leaving its destination visible.
                        val moving = bounds.translate(move.at - bounds.center)
                        puzzleArea(moving).zIndex(1f).graphicsLayer {
                            translationY = -bounds.height * .36f
                            scaleX = .77f
                            scaleY = .77f
                            alpha = .9f
                        }
                    }
                    CountryCard(card, slot, reader, active, cardArea
                        .testTag("country-$slot").semantics {
                            contentDescription = card.name.text
                            selected = active
                        }.answerClick(onPreview = { reader.read(card.name) }) { onNumber(slot, reader) })
                }
                Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    BasicText("${progress.matched.size} מתוך ${board.total}",
                        Modifier.testTag("continent-count").semantics { liveRegion = LiveRegionMode.Polite },
                        maxLines = 1, style = label.copy(color = Teal, fontSize = 17.sp))
                    Box(Modifier.size(108.dp, 7.dp).clip(CircleShape).background(Color(0xFFD0E8DF))) {
                        Box(Modifier.fillMaxWidth(progress.matched.size.toFloat() / board.total)
                            .fillMaxHeight().background(Teal))
                    }
                }
                for ((i, region) in board.targets.withIndex()) {
                    val contents = board.contents(progress, i)
                    val guided = hint.visible && progress.first?.let { board.accepts(it, i) } == true
                    val hover = drag?.let { targets[i].contains(it.at) } == true
                    val fill = when {
                        guided || hover -> Color(0xFFFFE7AD)
                        feedback == i -> if (correct) Color(0xFFB7ECCA) else Color(0xFFFFD7CD)
                        else -> Color(0xFFE3F2EF)
                    }
                    val edge = when {
                        guided || hover -> Color(0xFFBB7413)
                        feedback == i && !correct -> Color(0xFFB52F1E)
                        else -> Teal
                    }
                    Box(puzzleArea(targets[i]).tile(fill, edge)
                        .testTag("continent-$i").semantics {
                            contentDescription = region.text
                            stateDescription = if (guided) "היבשת המתאימה" else "הונחו ${contents.size}"
                        }.answerClick(enabled = !solved, onPreview = { reader.read(region) }) { place(i) }) {
                        Shortcut(matchingLetters[i].toString())
                        Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Name(region, reader, Modifier.weight(1f, fill = false))
                            if (contents.isNotEmpty()) {
                                BasicText("✓ ${contents.size} · ${contents.last().name.text}",
                                    Modifier.weight(.58f, fill = false), maxLines = 1,
                                    autoSize = TextAutoSize.StepBased(8.sp, 17.sp), style = label.copy(color = Teal))
                            }
                        }
                    }
                }
            }
        }
    }
}

private val label = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
private val shape = RoundedCornerShape(16.dp)

private fun Modifier.tile(fill: Color, edge: Color) = clip(shape).background(fill).border(2.dp, edge, shape)

@Composable
private fun Shortcut(text: String) {
    BasicText(text, Modifier.padding(3.dp).size(19.dp)
        .background(Paper, CircleShape).clearAndSetSemantics {},
        style = label.copy(fontSize = 14.sp, lineHeight = 18.sp, color = Teal))
}

@Composable
private fun Name(name: Reading, reader: BoardReader<Reading>, modifier: Modifier) {
    ReadAlongText(readAlong(name.text, reader.highlightFor(name)), modifier,
        maxLines = wordLines(name.text), style = label, autoSize = TextAutoSize.StepBased(9.sp, 23.sp))
}

@Composable
private fun CountryCard(
    country: Country, slot: Int, reader: BoardReader<Reading>, active: Boolean, modifier: Modifier,
) {
    Box(modifier.tile(if (active) Color(0xFFFFE7AD) else Color.White,
        if (active) Color(0xFFAA5E10) else Color(0xFF8CBAB4))) {
        Column(Modifier.fillMaxSize().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            val name = country.name.text
            RegionMap(country.map, "מפת $name", Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(10.dp)).background(Color(0xFFDAF1F1)).clearAndSetSemantics {})
            Row(Modifier.heightIn(max = 48.dp).weight(.72f, fill = false),
                verticalAlignment = Alignment.CenterVertically) {
                Shortcut((slot + 1).toString())
                Name(country.name, reader, Modifier.weight(1f))
            }
        }
    }
}
