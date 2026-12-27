package com.doradsoft.ulpan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs

private val mutedInk = Color(0xFF666D6B)
private val mint = Color(0xFFD9F0E7)
private val honey = Color(0xFFFFE4A1)

internal val Difficulty.accessibleLabel get() = "$label, $ageDescription"

@Composable
internal fun AgeLabel(level: Difficulty?, enabled: Boolean = true, active: Boolean = false) {
    BasicText(level?.label ?: "הכל", maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 16.sp),
        style = TextStyle(textAlign = TextAlign.Center, color = if (enabled) Ink else mutedInk,
            fontFamily = Body, fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
            lineHeight = 19.sp))
    // Reserve the same baseline for הכל. Keep the + and halves in physical order even in RTL.
    BasicText(level?.ageRange ?: " ", maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, 12.sp),
        style = TextStyle(textDirection = TextDirection.Ltr, textAlign = TextAlign.Center,
            fontFamily = Body, color = if (enabled) Teal else mutedInk, fontWeight = FontWeight.Medium, lineHeight = 15.sp))
}

@Composable
internal fun HomeButton(onHome: () -> Unit) {
    IconButton(onClick = onHome, modifier = Modifier.size(56.dp, 52.dp)
        .testTag("home-button").semantics { contentDescription = "לאולפן" }) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.BottomCenter) {
            // The book forms the base of the house. Keep the original aleph as its center.
            Canvas(Modifier.fillMaxSize()) {
                val u = size.minDimension / 48f
                drawLine(Teal, Offset(37*u, 8*u), Offset(37*u, 15*u), 4*u, StrokeCap.Round)
                val walls = Path().apply {
                    moveTo(6*u, 39*u)
                    lineTo(6*u, 18*u)
                    lineTo(24*u, 4*u)
                    lineTo(42*u, 18*u)
                    lineTo(42*u, 39*u)
                }
                drawPath(walls, Color(0xFFFFF2CE))
                drawPath(walls, Teal, style = Stroke(2.4f*u, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val roof = Path().apply {
                    moveTo(2.5f*u, 20*u)
                    lineTo(24*u, 3*u)
                    lineTo(45.5f*u, 20*u)
                }
                drawPath(roof, Teal, style = Stroke(4.5f*u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Image(painterResource(R.drawable.ulpan), null, Modifier.size(36.dp))
        }
    }
}

@Composable
fun GameControls(
    game: Game,
    difficulty: Difficulty,
    onDifficulty: (Difficulty) -> Unit,
    soundOn: Boolean,
    onSound: (Boolean) -> Unit,
) {
    var open by rememberSaveable(game) { mutableStateOf(false) }
    if (open) DifficultyPicker(game, difficulty, close = { open = false }) { level ->
        open = false
        if (level != difficulty) onDifficulty(level)
    }
    Row {
        IconButton(onClick = { open = true }, modifier = Modifier.size(48.dp).testTag("difficulty-button")
            .semantics { contentDescription = "רמת קושי"; stateDescription = difficulty.accessibleLabel }) {
            Box(Modifier.size(42.dp).background(honey, CircleShape), contentAlignment = Alignment.Center) {
                AgeIcon(difficulty, true, Modifier.size(34.dp))
                Canvas(Modifier.align(Alignment.BottomStart).size(16.dp).background(Teal, CircleShape)) {
                    for (i in 0..1) {
                        val y = size.height * (0.37f + 0.26f * i)
                        drawLine(Color.White, Offset(size.width * .22f, y), Offset(size.width * .78f, y), 1.dp.toPx())
                        drawCircle(Color.White, 1.6.dp.toPx(), Offset(size.width * (.38f + .24f * i), y))
                    }
                }
            }
        }
        IconToggleButton(checked = soundOn, onCheckedChange = onSound,
            modifier = Modifier.size(48.dp).testTag("sound-button").semantics {
                contentDescription = "צלילים"
                stateDescription = if (soundOn) "מופעלים" else "מושתקים"
            }) {
            Canvas(Modifier.size(42.dp).background(if (soundOn) mint else Color(0xFFFFE5D7), CircleShape)
                .padding(9.dp)) {
                val color = if (soundOn) Teal else Color(0xFFA33C28)
                val u = size.width / 24f
                drawPath(Path().apply {
                    moveTo(u, 8 * u); lineTo(6 * u, 8 * u); lineTo(12 * u, 3 * u)
                    lineTo(12 * u, 21 * u); lineTo(6 * u, 16 * u); lineTo(u, 16 * u); close()
                }, color)
                val stroke = Stroke(2.3f * u, cap = StrokeCap.Round)
                if (soundOn) {
                    for (r in listOf(5.5f, 10f)) {
                        drawArc(color, -46f, 92f, false, center - Offset(r * u, r * u),
                            Size(2 * r * u, 2 * r * u), style = stroke)
                    }
                } else {
                    drawLine(color, Offset(16 * u, 9 * u), Offset(22 * u, 15 * u), stroke.width, stroke.cap)
                    drawLine(color, Offset(16 * u, 15 * u), Offset(22 * u, 9 * u), stroke.width, stroke.cap)
                }
            }
        }
    }
}

@Composable
private fun DifficultyPicker(game: Game, difficulty: Difficulty, close: () -> Unit, pick: (Difficulty) -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val panel = RoundedCornerShape(28.dp)
        Column(Modifier.padding(12.dp).widthIn(max = 480.dp).fillMaxWidth()
            .clip(panel).background(Paper).border(1.dp, Color(0xFFDDD4C2), panel)
            .onPreviewKeyEvent {
                if (it.key != Key.Escape || it.type != KeyEventType.KeyDown) false
                else { close(); true }
            }.verticalScroll(rememberScrollState()).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("רמת קושי", Modifier.weight(1f).semantics { heading() },
                    fontFamily = Heading, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                TextButton(onClick = close) {
                    Text("סגירה", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Teal)
                }
            }
            LevelSlider(game.levels, difficulty, pick)
            if (game.levels.size < Difficulty.entries.size) {
                Text("הרמות באפור אינן זמינות במשחק הזה", Modifier.padding(top = 10.dp, bottom = 4.dp),
                    color = mutedInk, fontFamily = Body, textAlign = TextAlign.Center, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun LevelSlider(levels: Set<Difficulty>, difficulty: Difficulty, pick: (Difficulty) -> Unit) {
    val all = Difficulty.entries
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val focus = remember { all.associateWith { FocusRequester() } }
    val available = remember(levels) { all.filter { it in levels } }
    val initialFocus = difficulty.takeIf { it in levels } ?: available.firstOrNull()
    val choose by rememberUpdatedState(pick)
    var preview by remember { mutableStateOf<Difficulty?>(null) }
    val current = preview ?: difficulty
    val inset = 6.dp
    val faceSize = 56.dp
    val trackHeight = 40.dp
    Row(Modifier.fillMaxWidth().testTag("difficulty-slider").selectableGroup()
        .pointerInput(rtl, levels) {
            fun at(x: Float): Difficulty? {
                val fraction = (if (rtl) size.width - x else x) / size.width
                val slot = (fraction * all.size).toInt().coerceIn(all.indices)
                return all[slot].takeIf { it in levels }
            }
            // Children handle clicks. Intercept only horizontal drags, then commit once on release.
            awaitEachGesture {
                val down = awaitFirstDown(pass = PointerEventPass.Initial)
                if (at(down.position.x) == null) return@awaitEachGesture
                var dragging = false
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                        if (change.isConsumed || change.id != down.id) break
                        if (!dragging) {
                            val delta = change.position - down.position
                            if (abs(delta.y) > abs(delta.x) && abs(delta.y) > viewConfiguration.touchSlop) break
                            dragging = abs(delta.x) > viewConfiguration.touchSlop
                        }
                        if (dragging) {
                            change.consume()
                            preview = at(change.position.x)
                        }
                        if (!change.pressed) {
                            preview?.let(choose)
                            break
                        }
                    }
                } finally {
                    preview = null
                }
            }
        }.drawBehind {
            val step = size.width / all.size
            fun point(i: Int): Offset {
                val x = (i + 0.5f) * step
                return Offset(if (rtl) size.width - x else x, (inset + faceSize + trackHeight / 2).toPx())
            }
            for (i in 1..all.lastIndex) {
                val color = when {
                    all[i] !in levels || all[i - 1] !in levels -> Color(0xFFD1D5D3)
                    i <= current.ordinal -> Teal
                    else -> Color(0xFFA1CABD)
                }
                drawLine(color, point(i - 1), point(i), 7.dp.toPx())
            }
        }) {
        for (level in all) {
            val enabled = level in levels
            val active = enabled && current == level
            Column(Modifier.weight(1f).testTag("level-${level.name}").clip(RoundedCornerShape(18.dp))
                .semantics { contentDescription = level.accessibleLabel }
                // Allow focus immediately after opening by touch, before the first D-pad event.
                .focusRequester(focus.getValue(level)).focusProperties { canFocus = enabled }
                .onPreviewKeyEvent { event ->
                    val forward = when (event.key) {
                        Key.DirectionLeft -> rtl
                        Key.DirectionRight -> !rtl
                        else -> return@onPreviewKeyEvent false
                    }
                    if (event.type == KeyEventType.KeyDown) {
                        val target = available.indexOf(level) + if (forward) 1 else -1
                        available.getOrNull(target)?.let { focus.getValue(it).requestFocus() }
                    }
                    true
                }
                .selectable(selected = active, enabled = enabled, role = Role.RadioButton) {
                    if (enabled) pick(level)
                }.padding(vertical = inset),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(faceSize).background(if (active) honey else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center) {
                    AgeIcon(level, enabled, Modifier.size(48.dp))
                }
                Canvas(Modifier.fillMaxWidth().height(trackHeight)) {
                    val u = 1.dp.toPx()
                    drawCircle(if (enabled) Teal else Color(0xFFB4B9B7), (if (active) 15 else 9) * u)
                    when {
                        active -> {
                            drawLine(Color.White, center + Offset(-7 * u, 0f), center + Offset(-2 * u, 5 * u),
                                3 * u, StrokeCap.Round)
                            drawLine(Color.White, center + Offset(-2 * u, 5 * u), center + Offset(7 * u, -5 * u),
                                3 * u, StrokeCap.Round)
                        }
                        enabled -> drawCircle(Paper, 5 * u)
                        else -> drawLine(Color.White, center - Offset(4 * u, 0f), center + Offset(4 * u, 0f),
                            2 * u, StrokeCap.Round)
                    }
                }
                AgeLabel(level, enabled, active)
            }
        }
    }
    LaunchedEffect(initialFocus) { initialFocus?.let { focus.getValue(it).requestFocus() } }
}

@Composable
fun AgeIcon(difficulty: Difficulty, enabled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(48.dp)) {
        val edge = size.minDimension
        val line = if (enabled) Color(0xFF472E29) else mutedInk
        val skin = if (enabled) Color(0xFFFFD19D) else Color(0xFFDBDEDD)
        val blush = if (enabled) Color(0xFFF89B7D) else Color(0xFFBEC3C1)
        val hair = if (!enabled) Color(0xFF919895) else when (difficulty) {
            Difficulty.LITTLE -> Color(0xFFA95029)
            else -> Color(0xFF57372D)
        }
        val accent = if (enabled) Teal else mutedInk
        val baby = difficulty == Difficulty.BABY
        val teen = difficulty == Difficulty.TEEN
        withTransform({
            translate((size.width - edge) / 2, (size.height - edge) / 2)
            scale(edge / 64f, edge / 64f, Offset.Zero)
        }) {
            val radius = if (teen) 21f else 24f
            val head = Offset(32 - radius, if (baby) 14f else 9f)
            val face = Size(2 * radius, 59f - head.y)
            for (x in listOf(32 - radius, 32 + radius)) {
                drawCircle(line, 6.8f, Offset(x, 38f))
                drawCircle(skin, 4.7f, Offset(x, 38f))
            }
            drawOval(skin, head, face)
            drawOval(line, head, face, style = Stroke(2.4f))
            when (difficulty) {
                Difficulty.BABY -> drawPath(Path().apply {
                    moveTo(35f, 5f)
                    cubicTo(25f, 4f, 22f, 21f, 33f, 22f)
                    cubicTo(42f, 23f, 43f, 11f, 34f, 14f)
                }, hair, style = Stroke(3.6f, cap = StrokeCap.Round))
                Difficulty.LITTLE -> {
                    drawArc(hair, 180f, 180f, true, Offset(7f, 6f), Size(50f, 42f))
                    for (i in 0..3) drawCircle(hair, 9f, Offset(14f + i * 12f, if (i == 1) 13f else 17f))
                }
                Difficulty.BIG -> {
                    drawArc(accent, 180f, 180f, true, Offset(7f, 5f), Size(50f, 42f))
                    drawCircle(if (enabled) honey else skin, 4f, Offset(32f, 15f))
                    drawLine(line, Offset(9f, 25f), Offset(58f, 25f), 6f, StrokeCap.Round)
                }
                Difficulty.TEEN -> drawPath(Path().apply {
                    moveTo(10f, 35f)
                    cubicTo(4f, 8f, 23f, 2f, 48f, 5f)
                    lineTo(44f, 10f)
                    cubicTo(56f, 10f, 58f, 21f, 53f, 35f)
                    lineTo(43f, 19f)
                    cubicTo(33f, 27f, 24f, 28f, 15f, 27f)
                    close()
                }, hair)
            }
            for (x in listOf(22f, 42f)) {
                drawCircle(blush, 4f, Offset(if (x < 32) 17f else 47f, 43f))
                drawCircle(line, 2.8f, Offset(x, 36f))
                if (teen) drawCircle(accent, 8.3f, Offset(x, 36f), style = Stroke(2.8f))
            }
            if (teen) drawLine(accent, Offset(30f, 35f), Offset(34f, 35f), 3f)
            if (baby) {
                drawOval(accent, Offset(21f, 42f), Size(22f, 14f))
                drawCircle(Paper, 4.6f, Offset(32f, 51f), style = Stroke(2.6f))
            } else {
                drawArc(line, 30f, 120f, false, Offset(24f, 38f), Size(16f, 13f),
                    style = Stroke(2.8f, cap = StrokeCap.Round))
            }
        }
    }
}
