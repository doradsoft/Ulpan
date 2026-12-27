package com.doradsoft.ulpan.moving

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.*
import kotlin.math.roundToInt

@Composable
internal fun ShelfScreen(game: Game, onHome: () -> Unit, difficulty: Difficulty) {
    val mode = checkNotNull(game.shelfMode)
    val paused = rememberSaveable { mutableStateOf(false) }
    key(game, difficulty) {
        ChallengeRounds(game, onHome, difficulty) { level, random ->
            shelfGames(level, random, mode).map { ShelfRound(it, level, paused) }
        }
    }
}

internal class ShelfRound(
    private val game: ShelfGame,
    private val level: Difficulty,
    private val paused: MutableState<Boolean>,
) : Challenge {
    override val question = game.question
    override val autoReadings = listOf(game.prompt)
    override val readings = game.choices.map { it.reading }
    override val source = "לחצו על החצים כדי להזיז את המדפים"
    override val minimumHeight = 378.dp
    override val boardWidth = 1240.dp
    override val stepsPerPhase = SHELF_STEPS
    private var marks by mutableStateOf<MutableIntState?>(null)
    private val visible = BooleanArray(game.choices.size)
    private var attempted by mutableIntStateOf(-1)
    override val progressValue get() = marks?.intValue?.countOneBits() ?: 0

    override fun onLetter(index: Int, reader: BoardReader<Reading>) = onNumber(index + 9, reader)

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? {
        val found = marks ?: return null
        if (index !in visible.indices || !visible[index]) return null
        val bit = 1 shl index
        if (found.intValue and bit != 0) return null
        attempted = index
        if (!game.accepts(index)) return false
        found.intValue = found.intValue or bit
        if (progressValue == game.targets.size) return true
        reader.read(game.choices[index].reading)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        // Both physical keys and pointer clicks update the same saved set of item indices.
        val found = rememberSaveable { mutableIntStateOf(0) }
        SideEffect { marks = found }
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 3.dp)) {
            val compact = maxWidth < 560.dp
            val landscape = maxWidth > maxHeight * 1.15f || maxHeight < 290.dp
            val scene: @Composable (Modifier) -> Unit = { modifier ->
                MovingShelves(modifier, game, paused.value || solved) { index, item, inView, tile ->
                    SideEffect { visible[index] = inView }
                    val picked = found.intValue and (1 shl index) != 0
                    Choice(tile, index, item.reading.text, game.mode == ShelfMode.NUMBER || game.mode.arithmetic,
                        picked, !solved && !picked && attempted == index,
                        inView && ((!solved && !picked) || reader.soundOn), onClick = {
                            if (solved || picked) reader.read(item.reading)
                            else onNumber(index, reader)?.let(answer)
                        }) { ShelfItem(item, it) }
                }
            }
            val progress: @Composable (Modifier) -> Unit = { modifier ->
                BasicText("נמצאו ${found.intValue.countOneBits()} מתוך ${game.targets.size}",
                    modifier.testTag("shelf-progress").semantics { liveRegion = LiveRegionMode.Polite },
                    maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 22.sp),
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal,
                        textAlign = TextAlign.Center))
            }
            if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(.28f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Guide(game, reader, level, Modifier.fillMaxWidth().weight(1f))
                        if (compact) {
                            progress(Modifier.fillMaxWidth())
                            MotionButton(paused)
                        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            progress(Modifier.weight(1f))
                            MotionButton(paused)
                        }
                    }
                    scene(Modifier.weight(.72f).fillMaxHeight())
                }
            } else {
                val guideHeight = minOf(170.dp, maxHeight * .27f)
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth().height(guideHeight), verticalAlignment = Alignment.CenterVertically) {
                        Guide(game, reader, level, Modifier.weight(1f).fillMaxHeight())
                        Column(Modifier.width(100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            progress(Modifier.fillMaxWidth())
                            MotionButton(paused)
                        }
                    }
                    scene(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MotionButton(paused: MutableState<Boolean>) {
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

private val caramel = Color(0xFFD69D52)

@Composable
private fun Guide(game: ShelfGame, reader: BoardReader<Reading>, level: Difficulty, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val wide = maxWidth > maxHeight * 1.32f
        val child = if (wide) minOf(maxWidth * .44f, maxHeight) else minOf(maxWidth * .94f, maxHeight * .61f)
        val w = if (wide) minOf(264.dp, maxWidth - child) else maxWidth * .94f
        val h = if (wide) child * .72f else minOf(maxHeight - child, w * .67f)
        val x = if (wide) (maxWidth - child - w) / 2 else 0.dp
        val y = if (wide) maxHeight - child else maxHeight - child - h
        Image(painterResource(R.drawable.shelf_guide), null,
            Modifier.align(AbsoluteAlignment.BottomLeft).absoluteOffset(x = if (wide) x + w else maxWidth - child)
                .size(child))
        Canvas(Modifier.fillMaxSize()) {
            val unit = h.toPx().coerceAtMost(96.dp.toPx())
            for (i in 0..1) {
                val point = if (wide) Offset((x + w).toPx() + unit * (.05f + .12f * i),
                    y.toPx() + h.toPx() * (.58f + .13f * i))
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
            val symbol = Modifier.testTag("shelf-symbol").size(minOf(w * .25f, h * .6f))
            val paint = game.answer.paint
            if (level == Difficulty.BABY && paint != null) {
                Box(symbol.background(paint.ink, CircleShape).border(1.dp, Ink.copy(alpha = .35f), CircleShape))
            } else if (game.mode == ShelfMode.GEOMETRY && level == Difficulty.BABY) {
                ShelfItem(game.answer, symbol)
            }
            ReadAlongText(readAlong(prompt.text, reader.highlightFor(prompt)), Modifier.weight(1f, fill = false),
                maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 68.sp),
                style = TextStyle(color = Ink, fontWeight = FontWeight.ExtraBold, fontFamily = Body,
                    textDirection = if (game.mode.arithmetic || game.mode == ShelfMode.NUMBER) TextDirection.Ltr
                        else TextDirection.Rtl, textAlign = TextAlign.Center))
        }
    }
}

/** Each item has a single physical hit target and a stable shortcut. A slot wraps only
 * after leaving the viewport, so repeated passes cannot create a duplicate answer. */
@Composable
internal fun <T> MovingShelves(
    modifier: Modifier, game: MovingChallenge<T>, paused: Boolean,
    content: @Composable (index: Int, item: T, inView: Boolean, tile: Modifier) -> Unit,
) {
    val shifts = rememberSaveable { mutableStateOf(intArrayOf(0, 0)) }
    val perRow = game.choices.size / 2
    var touching by remember { mutableStateOf(false) }
    Fridge(modifier, advance = { lane ->
        shifts.value = shifts.value.copyOf().also { it[lane]++ }
    }) {
        Column(Modifier.fillMaxSize().pointerInput(Unit) {
            // Stop at first contact without consuming the click, even for a long press.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                touching = true
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                } finally {
                    touching = false
                }
            }
        }) {
            repeat(2) { lane ->
                val phase = movingPhase(paused, touching, perRow, perRow * (2600 + lane * 400))
                val shift = animateFloatAsState(shifts.value[lane].toFloat(), tween(320), label = "Manual step")
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).glassShelf().clipToBounds()
                    .testTag("shelf-lane-$lane"), contentAlignment = AbsoluteAlignment.TopLeft) {
                    val columns = if (maxWidth >= 510.dp && perRow >= 5) 3 else 2
                    val slot = maxWidth / columns
                    repeat(perRow) { item ->
                        val index = lane * perRow + item
                        // Range [-1, perRow - 1). Count from the right, like the Hebrew labels.
                        val position = remember(phase, shift, perRow, lane, item, game) {
                            {
                                val distance = phase.value * perRow + shift.value
                                val forward = (lane == 0) != ((game as? ShelfGame)?.flipLanes == true)
                                val turn = if (forward) distance else -distance
                                (item + turn + 1f).mod(perRow.toFloat()) - 1f
                            }
                        }
                        // A clipped six-pack can look like five. Fade the edges and only accept
                        // picks while the centre of every unit (up to six per row) is in view.
                        val clipped by remember(position, columns) {
                            derivedStateOf { position() !in -.08f..(columns - 1 + .08f) }
                        }
                        val tile = Modifier.width(slot).fillMaxHeight().absoluteOffset {
                            IntOffset(((columns - 1 - position()) * slot.toPx()).roundToInt(), 0)
                        }.graphicsLayer {
                            val x = position()
                            val outside = maxOf(0f, -x, x - (columns - 1))
                            alpha = (1f - outside * 1.75f).coerceIn(.2f, 1f)
                        }
                        content(index, game.choices[index], !clipped, tile)
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(
    modifier: Modifier, index: Int, label: String, group: Boolean, correct: Boolean, wrong: Boolean,
    enabled: Boolean, onClick: () -> Unit, content: @Composable (Modifier) -> Unit,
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
    val outlined = group && accent == Color.Transparent
    BoxWithConstraints(modifier.padding(2.dp).testTag("shelf-choice-$index")
        .clip(shape).background(if (outlined) Color(0x75FFFFFF) else accent.copy(alpha = accent.alpha * .12f))
        .border(if (outlined) 1.dp else 2.dp, if (outlined) Color(0x6657908A) else accent, shape)
        .answerClick(enabled, interactionSource = input, onPreview = ConsumeAnswerHold, onClick = onClick)
        .semantics {
            contentDescription = label
            if (correct || wrong) stateDescription = if (correct) "נכון" else "נסו שוב"
        }) {
        val badge = (maxHeight * .16f).coerceIn(18.dp, 26.dp)
        val inset = if (group) 4.dp else 0.dp
        content(Modifier.fillMaxSize().padding(start = inset, end = inset, top = badge + 3.dp, bottom = inset)
            .testTag("shelf-picture-$index"))
        Box(Modifier.align(Alignment.TopCenter).padding(top = 2.dp).size(badge)
            .testTag("shelf-key-$index").clearAndSetSemantics {}
            .background(if (correct || wrong) accent else Paper, CircleShape), contentAlignment = Alignment.Center) {
            BasicText(if (index < 9) "${index + 1}" else ('A' + (index - 9)).toString(),
                maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 18.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                    color = if (correct || wrong) Color.White else Ink))
        }
        if (correct || wrong) {
            BasicText(if (correct) "✓" else "×", Modifier.align(Alignment.TopStart)
                .padding(start = 7.dp).height(badge).clearAndSetSemantics {},
                autoSize = TextAutoSize.StepBased(10.sp, 21.sp), maxLines = 1,
                style = TextStyle(fontFamily = Body, color = accent, fontWeight = FontWeight.ExtraBold))
        }
    }
}

@Composable
private fun movingPhase(paused: Boolean, touching: Boolean, slots: Int, duration: Int): State<Float> {
    val frozen = rememberSaveable { mutableFloatStateOf(0f) }
    if (paused || touching) {
        // The running animation's onDispose captures its last frame before this effect.
        // Align whole groups for counting and stepping, but never move one under a finger.
        if (paused && !touching) SideEffect {
            frozen.floatValue = (frozen.floatValue * slots).roundToInt().toFloat() / slots
        }
        return frozen
    }
    val start = remember { frozen.floatValue }
    val phase = rememberInfiniteTransition(label = "Shelf motion").animateFloat(start, start + 1f,
        infiniteRepeatable(tween(duration, easing = LinearEasing)), label = "Slide")
    DisposableEffect(phase) { onDispose { frozen.floatValue = phase.value % 1f } }
    return phase
}

@Composable
private fun Fridge(modifier: Modifier, advance: (Int) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier) {
        val edge = (minOf(maxWidth, maxHeight) * .05f).coerceIn(7.dp, 20.dp)
        val door = maxOf(48.dp, maxWidth * .086f)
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
        Column(Modifier.align(AbsoluteAlignment.CenterLeft).fillMaxHeight().width(door)) {
            repeat(2) { lane ->
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(48.dp).testTag("shelf-next-$lane").clip(CircleShape)
                        .clickable(role = Role.Button) { advance(lane) }
                        .semantics {
                            contentDescription = if (lane == 0) "הזזת המדף העליון" else "הזזת המדף התחתון"
                        }, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(38.dp).background(Teal, CircleShape)) {
                            val dx = size.width * if (lane == 0) -.13f else .13f
                            val tip = center + Offset(dx, 0f)
                            for (y in listOf(.29f, .71f)) {
                                drawLine(Color.White, Offset(center.x - dx, size.height * y), tip,
                                    3.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    }
                }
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
