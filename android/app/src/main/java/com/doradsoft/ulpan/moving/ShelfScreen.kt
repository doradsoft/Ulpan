package com.doradsoft.ulpan.moving

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.*
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun ShelfScreen(onHome: () -> Unit, difficulty: Difficulty) {
    var mode by rememberSaveable(difficulty) { mutableStateOf<ShelfMode?>(null) }
    val paused = rememberSaveable { mutableStateOf(false) }
    key(difficulty, mode) {
        ChallengeRounds(Game.SHELVES, onHome, difficulty) { level, random ->
            shelfGames(level, random, mode).map { game ->
                ShelfRound(game, level, mode, paused) { mode = it }
            }
        }
    }
}

internal class ShelfRound(
    private val game: ShelfGame,
    private val level: Difficulty,
    private val mode: ShelfMode?,
    private val paused: MutableState<Boolean>,
    private val select: (ShelfMode?) -> Unit,
) : Challenge {
    override val question = game.question
    override val autoReadings = listOf(game.prompt)
    override val readings = game.choices.map { it.reading }
    override val source = ""
    override val minimumHeight = 378.dp
    override val caption: @Composable () -> Unit = { Controls(level, mode, select, paused) }
    private var attempted by mutableIntStateOf(-1)

    override fun onNumber(index: Int): Boolean? {
        if (index !in game.choices.indices) return null
        attempted = index
        return game.accepts(index)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val phase = movingPhase(!solved && !paused.value)
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 3.dp)) {
            val scene: @Composable (Modifier) -> Unit = { modifier ->
                Fridge(modifier) {
                    // Each shelf is a separate lane. Even two choices get their own shelves.
                    val upper = (game.choices.size + 1) / 2
                    for (row in game.choices.indices.chunked(upper)) {
                        Row(Modifier.fillMaxWidth().weight(1f).glassShelf()) {
                            for (index in row) {
                                val item = game.choices[index]
                                MovingChoice(Modifier.weight(1f).fillMaxHeight(), phase, index, row.size,
                                    item.reading.text, solved && game.accepts(index), !solved && attempted == index,
                                    !solved || reader.soundOn, onClick = {
                                        if (solved) reader.read(item.reading)
                                        else onNumber(index)?.let(answer)
                                    }) { ShelfItem(item, it) }
                            }
                        }
                    }
                }
            }
            if (maxHeight < 300.dp || maxWidth > maxHeight * 1.15f) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Guide(game, reader, level, Modifier.weight(.3f).fillMaxHeight())
                    scene(Modifier.weight(.7f).fillMaxHeight())
                }
            } else {
                val guideHeight = minOf(184.dp, maxHeight * .31f)
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Guide(game, reader, level, Modifier.fillMaxWidth().height(guideHeight))
                    scene(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Controls(level: Difficulty, mode: ShelfMode?, select: (ShelfMode?) -> Unit, paused: MutableState<Boolean>) {
    val modes = listOf(null) + shelfModes(level)
    val label = { item: ShelfMode? -> item?.title ?: "הכול" }
    Row(Modifier.widthIn(max = 780.dp).fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.weight(1f)) {
            if (maxWidth >= 62.dp * modes.size) {
                Row(Modifier.fillMaxSize().selectableGroup().background(Color(0xFFF3E7D2), CircleShape)) {
                    for (item in modes) {
                        val active = item == mode
                        Box(Modifier.weight(1f).fillMaxHeight().testTag("shelf-mode-${item?.name ?: "ALL"}")
                            .clip(CircleShape).background(if (active) Teal else Color.Transparent)
                            .selectable(active, role = Role.RadioButton) { select(item) },
                            contentAlignment = Alignment.Center) {
                            BasicText(label(item), Modifier.padding(horizontal = 4.dp), maxLines = 1,
                                autoSize = TextAutoSize.StepBased(11.sp, 19.sp),
                                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else Ink))
                        }
                    }
                }
            } else {
                var expanded by remember { mutableStateOf(false) }
                Box(Modifier.fillMaxSize().testTag("shelf-modes").clip(CircleShape).background(Teal)
                    .clickable(role = Role.Button, onClickLabel = "בחירת נושא") { expanded = true },
                    contentAlignment = Alignment.Center) {
                    Text("נושא · ${label(mode)}  ▾", color = Color.White, fontFamily = Body,
                        fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                DropdownMenu(expanded, { expanded = false }, containerColor = Paper) {
                    for (item in modes) DropdownMenuItem(
                        text = { Text(label(item), color = Ink, fontFamily = Body, fontSize = 18.sp) },
                        modifier = Modifier.testTag("shelf-mode-${item?.name ?: "ALL"}")
                            .semantics { selected = item == mode },
                        onClick = { expanded = false; select(item) })
                }
            }
        }
        val still = paused.value
        Box(Modifier.size(48.dp).testTag("shelf-motion").clip(CircleShape).background(Color(0xFFFFE4A1))
            .clickable(role = Role.Button) { paused.value = !still }
            .semantics { contentDescription = if (still) "המשך תנועה" else "עצירת תנועה" },
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(18.dp)) {
                if (still) drawPath(Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, center.y)
                    lineTo(0f, size.height)
                    close()
                }, Ink)
                else for (x in listOf(.3f, .7f)) drawLine(Ink, Offset(size.width * x, 0f),
                    Offset(size.width * x, size.height), size.width * .23f, StrokeCap.Round)
            }
        }
    }
}

private val caramel = Color(0xFFD69D52)

@Composable
private fun Guide(game: ShelfGame, reader: BoardReader<Reading>, level: Difficulty, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val wide = maxWidth > maxHeight * 1.32f
        val child = if (wide) maxHeight else minOf(maxWidth * .94f, maxHeight * .61f)
        val w = if (wide) minOf(264.dp, maxWidth - child) else maxWidth * .94f
        val h = if (wide) child * .72f else minOf(maxHeight - child, w * .67f)
        val x = if (wide) (maxWidth - child - w) / 2 else 0.dp
        val y = if (wide) 0.dp else maxHeight - child - h
        Image(painterResource(R.drawable.shelf_guide), null,
            Modifier.align(AbsoluteAlignment.BottomLeft).absoluteOffset(x = if (wide) x + w else maxWidth - child)
                .size(child))
        Canvas(Modifier.fillMaxSize()) {
            val unit = h.toPx().coerceAtMost(96.dp.toPx())
            for (i in 0..1) {
                val point = if (wide) Offset((x + w).toPx() + unit * (.05f + .12f * i),
                    h.toPx() * (.58f + .13f * i))
                else Offset(w.toPx() * (.28f + .10f * i), (y + h).toPx() + unit * (.08f + .12f * i))
                val radius = unit * (.075f - .03f * i)
                drawCircle(Color.White, radius, point)
                drawCircle(caramel, radius, point, style = Stroke(1.dp.toPx()))
            }
        }
        val prompt = game.prompt
        Row(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x, y).size(w, h)
            .testTag("shelf-prompt").clip(CircleShape).background(Color.White)
            .border(2.dp, caramel, CircleShape)
            .clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה חוזרת") {
                reader.readPrompt(prompt, emptyList())
            }.padding(horizontal = w * .11f, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            val symbol = Modifier.size(minOf(w * .25f, h * .6f))
            val paint = game.answer.paint
            if (paint != null) {
                Box(symbol.background(paint.ink, CircleShape).border(1.dp, Ink.copy(alpha = .35f), CircleShape))
            } else if (game.mode == ShelfMode.GEOMETRY && level <= Difficulty.LITTLE) {
                ShelfItem(game.answer, symbol)
            }
            BasicText(readAlong(prompt.text, reader.highlightFor(prompt)), Modifier.weight(1f, fill = false),
                maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 68.sp),
                style = TextStyle(color = Ink, fontWeight = FontWeight.ExtraBold, fontFamily = Body,
                    textDirection = if (game.mode.arithmetic || game.mode == ShelfMode.NUMBER) TextDirection.Ltr
                        else TextDirection.Rtl, textAlign = TextAlign.Center))
        }
    }
}

/** Keep a stable, generous tap area. Only its illustration slides, never across a sibling. */
@Composable
private fun MovingChoice(
    modifier: Modifier, phase: State<Float>, index: Int, columns: Int, label: String,
    correct: Boolean, wrong: Boolean, enabled: Boolean, onClick: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val input = remember { MutableInteractionSource() }
    val hover by input.collectIsHoveredAsState()
    val focus by input.collectIsFocusedAsState()
    val accent = when {
        correct -> Teal
        wrong -> Color(0xFFB54629)
        enabled && (hover || focus) -> Color(0xFF368476)
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(14.dp)
    BoxWithConstraints(modifier.padding(2.dp).testTag("shelf-choice-$index")
        .clip(shape).background(accent.copy(alpha = accent.alpha * .12f)).border(2.dp, accent, shape)
        .clickable(input, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics {
            contentDescription = label
            if (correct || wrong) stateDescription = if (correct) "נכון" else "נסו שוב"
        }, contentAlignment = Alignment.Center) {
        val travel = maxWidth * if (columns == 1) .16f else .08f
        content(Modifier.fillMaxHeight().width(maxWidth - travel * 2).graphicsLayer {
            translationX = travel.toPx() * sin(phase.value * 2f * PI.toFloat() + index * 1.7f)
        }.testTag("shelf-picture-$index"))
        if (correct || wrong || maxWidth > 190.dp) {
            Box(Modifier.align(Alignment.TopStart).padding(4.dp).size(23.dp).clearAndSetSemantics {}
                .background(if (correct || wrong) accent else Paper, CircleShape),
                contentAlignment = Alignment.Center) {
                Text(if (correct) "✓" else if (wrong) "×" else "${index + 1}", fontFamily = Body,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    color = if (correct || wrong) Color.White else Ink)
            }
        }
    }
}

@Composable
private fun movingPhase(running: Boolean): State<Float> {
    // InfiniteTransition respects Android's animation scale. Disposing it freezes the current frame.
    val frozen = remember { mutableFloatStateOf(0f) }
    if (!running) return frozen
    val start = remember { frozen.floatValue }
    val phase = rememberInfiniteTransition(label = "Shelf motion").animateFloat(start, start + 1f,
        infiniteRepeatable(tween(7700, easing = LinearEasing)), label = "Slide")
    DisposableEffect(phase) { onDispose { frozen.floatValue = phase.value % 1f } }
    return phase
}

@Composable
private fun Fridge(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier) {
        val edge = (minOf(maxWidth, maxHeight) * .05f).coerceIn(7.dp, 20.dp)
        val door = maxWidth * .105f
        Canvas(Modifier.fillMaxSize()) {
            val t = edge.toPx()
            val d = door.toPx()
            val w = size.width
            val h = size.height
            val rim = Color(0xFF438476)
            val enamel = Brush.verticalGradient(listOf(Color(0xFFA2E0CA), Color(0xFF64BAAC), Color(0xFF4F998F)))
            drawRoundRect(rim, Offset(d, 0f), Size(w - d, h), CornerRadius(1.5f * t))
            drawRoundRect(enamel, Offset(d + .1f*t, .1f*t), Size(w - d - .2f*t, h - .32f*t), CornerRadius(1.44f*t))
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFB3D8D9), Color(0xFFF9FFF8), Color(0xFFCEEAE5)),
                d + t, w - t), Offset(d + t, t), Size(w - d - 2*t, h - 2*t), CornerRadius(.7f*t))
            drawRoundRect(Color(0xFF367369), Offset(d + t, t), Size(w - d - 2*t, h - 2*t),
                CornerRadius(.7f*t), style = Stroke(1.6.dp.toPx()))
            drawRoundRect(Color(0xFFFFEDB4), Offset((w + d) / 2 - 2*t, .28f*t), Size(4*t, .46f*t), CornerRadius(t))
            // Open door seen at an angle, with two shallow bins and bright chrome hinges.
            val outline = Path().apply {
                moveTo(d + .1f*t, .14f*t)
                lineTo(.1f*t, h * .065f)
                lineTo(.1f*t, h * .935f)
                lineTo(d + .1f*t, h - .14f*t)
                close()
            }
            drawPath(outline, Color(0xFFDBF3E9))
            drawPath(outline, rim, style = Stroke(.17f*t, join = StrokeJoin.Round))
            for (position in listOf(.32f, .72f)) {
                drawRoundRect(enamel, Offset(.15f*t, h * position), Size(d - .16f*t, h * .12f), CornerRadius(.25f*t))
                drawRoundRect(Color(0xFFE1F5F6), Offset(d - .18f*t, h * position),
                    Size(.52f*t, h * .10f), CornerRadius(.12f*t))
            }
        }
        Column(Modifier.fillMaxSize().absolutePadding(door + edge, edge, edge, edge), content = content)
    }
}

private fun Modifier.glassShelf() = drawBehind {
    val lip = (size.height * .08f).coerceAtMost(10.dp.toPx())
    drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFF89C4BE), Color(0xFF518883)),
        size.height - lip, size.height), Offset(0f, size.height - lip), Size(size.width, lip), CornerRadius(lip / 3))
}.padding(bottom = 9.dp)
