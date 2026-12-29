package com.doradsoft.ulpan.shofar

import android.view.KeyEvent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlin.math.sin

/** Room after the line, for a תקיעה that is longer than it has to be. */
private const val AXIS = 1.28f
private val brown = Color(0xFF6D5733)
private val wrong = Color(0xFF9B431F)

@Composable
internal fun ShofarBoard(round: ShofarRound, solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
    val run = round.run
    val guided = round.mode == ShofarMode.GUIDED
    val assets = LocalContext.current.assets
    val scope = rememberCoroutineScope()
    val sound = remember(round) { ShofarSound(assets, scope) }
    DisposableEffect(sound) { onDispose { sound.close() } }
    var last by remember(round) { mutableStateOf<Blown?>(null) }
    var fallen by remember(round) { mutableStateOf<List<List<Long>>?>(null) }
    val fall = remember(round) { Animatable(1f) }
    val shake = remember(round) { Animatable(0f) }
    var mistakes by remember(round) { mutableIntStateOf(0) }
    var now by remember(round) { mutableLongStateOf(0) }
    var example by remember(round) { mutableStateOf<Long?>(null) }
    var heard by remember(round) { mutableStateOf(round.mode != ShofarMode.ECHO) }
    var here by remember { mutableStateOf(false) }
    val showing = example?.let { run.example(now - it) }
    val notes = showing?.notes ?: run.notes

    fun settle(result: Blown?, before: List<List<Long>>) {
        if (result == null) return
        sound.stop()
        if (result != Blown.EXTRA) last = result
        when (result) {
            Blown.LONG -> { fallen = before; mistakes++; answer(false) }
            Blown.SHORT -> mistakes++
            Blown.DONE -> answer(true)
            else -> {}
        }
    }
    fun press() {
        if (solved || !here || example != null || !heard) return
        now = round.clock()
        if (!run.press(now)) return
        reader.stop()
        last = null
        if (reader.soundOn) sound.blow()
    }
    fun release() {
        val before = run.notes
        val result = run.release(round.clock())
        sound.stop()
        settle(result, before)
    }
    fun listen() {
        if (solved || !here || example != null) return
        run.cancel()
        sound.stop()
        reader.stop()
        last = null
        now = round.clock()
        example = now
    }

    LaunchedEffect(run.blowing, example) {
        if (!run.blowing && example == null) return@LaunchedEffect
        var sounding = false
        while (true) {
            now = round.clock()
            val start = example
            if (start != null) {
                val state = run.example(now - start)
                if (state.sounding != sounding) {
                    sounding = state.sounding
                    if (sounding && reader.soundOn) sound.blow() else sound.stop()
                }
                if (state.ended) {
                    heard = true
                    example = null
                    break
                }
            } else {
                val before = run.notes
                settle(run.tick(now), before)
                if (!run.blowing) break
            }
            delay(16)
        }
    }
    LaunchedEffect(mistakes) {
        if (mistakes == 0) return@LaunchedEffect
        if (last == Blown.LONG) {
            fall.snapTo(0f)
            fall.animateTo(1f, tween(750))
        } else {
            shake.snapTo(1f)
            shake.animateTo(0f, tween(400))
        }
    }
    LaunchedEffect(reader, sound) { snapshotFlow { reader.soundOn }.collect { if (!it) sound.stop() } }
    // Leaving the board is not a mistake. The interrupted sound does not count.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(round, lifecycle, focused) {
        if (focused) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            here = true
            try {
                awaitCancellation()
            } finally {
                here = false
                run.cancel()
                example = null
                sound.stop()
            }
        }
    }
    // An echo begins by itself once its question was read.
    LaunchedEffect(round, here, heard, example) {
        if (here && !heard && example == null) {
            delay(2400)
            listen()
        }
    }

    val current = run.parts.getOrNull(run.part)
    val held = if (run.blowing) run.held(now) else 0
    val reached = current == Blast.TEKIAH && held >= run.target
    val middle = run.parts.indices.filter { run.parts[it] != Blast.TEKIAH }
    val message = when {
        solved || current == null -> run.set.reading.text
        showing != null || !heard -> "מקשיבים"
        last == Blown.LONG -> "ארוך מדי! " + (if (middle.size > 1) "השברים־תרועה" else "ה" + run.parts[middle[0]].reading.text) + " מההתחלה"
        last == Blown.SHORT -> if (current == Blast.TEKIAH) "קצרה מדי. תוקעים עד הקו" else "קצר מדי לשבר"
        reached -> "הגעתם לקו, אפשר לעצור"
        !guided && run.notes[run.part].isEmpty() && current != Blast.TEKIAH -> "ומה עכשיו?"
        current == Blast.TEKIAH -> "תקיעה ארוכה, עד הקו"
        current == Blast.SHEVARIM -> "שברים · ${run.notes[run.part].size} מתוך 3"
        else -> "תרועה, נגיעות קצרות · ${run.notes[run.part].size} מתוך 9"
    }

    @Composable
    fun Rows(modifier: Modifier) {
        val rows = if (run.parts.size == 1) listOf(listOf(0)) else listOf(listOf(0), middle, listOf(run.parts.lastIndex))
        val frame = RoundedCornerShape(26.dp)
        Box(modifier.clip(frame).background(Color(0xFFFFF7E6)).border(2.dp, Color(0xFFEAD5A8), frame)
            .padding(horizontal = 14.dp, vertical = 8.dp)) {
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(4.dp)) {
                rows.forEachIndexed { r, row ->
                    Column(Modifier.weight(1f).fillMaxWidth()) {
                        Row(Modifier.height(27.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                            for (i in row) {
                                val kind = run.parts[i]
                                val known = solved || guided || i < run.part || notes[i].isNotEmpty()
                                val turn = !solved && showing == null && i == run.part
                                if (known && (guided || showing == null)) {
                                    Box(Modifier.clip(CircleShape).background(if (turn) Teal else Color.Transparent)
                                        .clickable(enabled = showing == null && !run.blowing) { reader.read(kind.reading) }
                                        .testTag("shofar-name-$i").padding(horizontal = 11.dp)) {
                                        Words(kind.reading.text, 18.sp, if (turn) Color.White else brown)
                                    }
                                } else if (i == row[0]) Words("?", 18.sp, brown, Modifier.padding(horizontal = 11.dp))
                            }
                        }
                        Canvas(Modifier.weight(1f).heightIn(max = 90.dp).fillMaxWidth().testTag("shofar-row-$r")) {
                            val scale = size.width / (run.targetUnits * AXIS)
                            val sway = if (run.part in row) sin(shake.value * 12) * 7.dp.toPx() * shake.value else 0f
                            row.forEachIndexed { k, i ->
                                val kind = run.parts[i]
                                val width = if (kind == Blast.TEKIAH) run.targetUnits else kind.units
                                // Hebrew reads from the right, and so does the breath.
                                fun note(n: Int, units: Float, ghost: Boolean, drop: Float = 0f) = ribbon(kind,
                                    size.width - (k * 9 + n * width) * scale + sway,
                                    minOf(units, run.targetUnits * AXIS) * scale, ghost, drop)
                                if (guided) repeat(kind.count) { note(it, width.toFloat(), ghost = true) }
                                val live = showing == null && run.blowing && i == run.part
                                (if (live) notes[i] + held else notes[i]).forEachIndexed { n, length ->
                                    note(n, length.toFloat() / run.unit, ghost = false)
                                }
                                if (fall.value < 1 && kind != Blast.TEKIAH) fallen?.get(i)?.forEachIndexed { n, length ->
                                    note(n, length.toFloat() / run.unit, ghost = false, drop = fall.value)
                                }
                            }
                        }
                    }
                }
            }
            Canvas(Modifier.fillMaxSize().testTag("shofar-line").semantics { selected = reached }) {
                val x = size.width * (1 - 1 / AXIS)
                val dash = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))
                drawLine(if (reached) Color(0xFF2C9A5B) else Color(0xFFB88B2C), Offset(x, 0f), Offset(x, size.height),
                    (if (reached) 5 else 3).dp.toPx(), pathEffect = if (reached) null else dash)
            }
        }
    }

    @Composable
    fun Status(modifier: Modifier) = Box(modifier.height(34.dp).testTag("shofar-status")
        .semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) {
        Words(message, 21.sp, if (last == Blown.LONG || last == Blown.SHORT) wrong else Teal)
    }

    @Composable
    fun Horn(modifier: Modifier) {
        val sounding = run.blowing || showing?.sounding == true
        val ready = !solved && showing == null && heard
        val latestPress by rememberUpdatedState(::press)
        val latestRelease by rememberUpdatedState(::release)
        Box(modifier.clip(RoundedCornerShape(26.dp))
            .background(Brush.radialGradient(listOf(Color(0xFFFFE3B8), Color(0xFFFBD0A4))))) {
            Box(Modifier.fillMaxSize().testTag("shofar").semantics {
                contentDescription = "השופר. לוחצים ומחזיקים כדי לתקוע, ומרימים כדי להפסיק"
                if (!ready) disabled()
            }.teaches("blow", round.first && ready, 0.5f to 0.55f, 0.5f to 0.56f)
                .pointerInput(round) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        latestPress()
                        try {
                            // Only the finger that began the breath can end it, wherever it is lifted.
                            do {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                change?.consume()
                            } while (change?.pressed == true)
                        } catch (cancelled: CancellationException) {
                            run.cancel()
                            sound.stop()
                            throw cancelled
                        }
                        latestRelease()
                    }
                }, contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.logo_shofar), null,
                    Modifier.fillMaxSize().padding(vertical = 8.dp).scale(if (sounding) 1.05f else 1f))
                if (sounding) Canvas(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                    val u = size.minDimension / 96
                    val wave = (now % 450) / 450f
                    repeat(3) { i ->
                        val reach = (11 + 8 * i + 5 * wave) * u
                        val bell = center + Offset(28 * u, -26 * u)
                        drawArc(Color(0xFFC26A1C), 228f, 84f, false, bell - Offset(reach, reach), Size(reach * 2, reach * 2),
                            alpha = (1f - i * .22f) * (1f - wave * .4f), style = Stroke(2.4f * u, cap = StrokeCap.Round))
                    }
                }
            }
            if (!solved) Pressable(Modifier.align(Alignment.BottomEnd).padding(10.dp), Color.White, Teal,
                enabled = showing == null, tag = "shofar-listen", onClick = ::listen) {
                Words(if (round.mode == ShofarMode.ECHO && heard) "▶ שוב" else "▶ השמעה", 18.sp, Teal,
                    Modifier.height(44.dp).padding(horizontal = 14.dp))
            }
        }
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(round, solved) { if (!solved) focus.requestFocus() }
    BoxWithConstraints(Modifier.fillMaxSize().onKeyEvent { event ->
        val key = event.nativeKeyEvent
        if (key.keyCode != KeyEvent.KEYCODE_SPACE) return@onKeyEvent false
        if (key.action == KeyEvent.ACTION_UP) release() else if (key.repeatCount == 0) press()
        true
    }.focusRequester(focus).focusable(!solved), contentAlignment = Alignment.Center) {
        if (maxWidth > 560.dp && maxHeight < 400.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.7f)) {
                Rows(Modifier.weight(1f).fillMaxWidth())
                Status(Modifier.fillMaxWidth())
            }
            Horn(Modifier.weight(1f).fillMaxHeight())
        } else Column(Modifier.widthIn(max = 760.dp).fillMaxSize(), Arrangement.spacedBy(5.dp)) {
            Rows(Modifier.weight(if (run.parts.size == 1) .6f else 1.1f).fillMaxWidth())
            Status(Modifier.fillMaxWidth())
            Horn(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun Words(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, size, .5.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center))
    }
}

/** Every sound keeps its true length. The small gap belongs to the end of its place. */
private fun DrawScope.ribbon(kind: Blast, right: Float, length: Float, ghost: Boolean, drop: Float) {
    val wide = (length - 2.dp.toPx()).coerceAtLeast(5.dp.toPx())
    val area = Size(wide, size.height)
    val corner = CornerRadius(minOf(9.dp.toPx(), wide / 2))
    val at = Offset(right - wide, drop * drop * 60.dp.toPx())
    val line = 1.5.dp.toPx()
    val alpha = 1 - drop
    drawRoundRect(if (ghost) lerp(Color.White, kind.color, .17f) else kind.color, at, area, corner, alpha = alpha)
    if (!ghost) drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .35f), Color.Transparent),
        at.y, at.y + area.height * .55f), at, area, corner, alpha = alpha)
    drawRoundRect(if (ghost) lerp(Color.White, kind.color, .38f) else kind.edge, at + Offset(line / 2, line / 2),
        Size(wide - line, area.height - line), corner, Stroke(line), alpha)
}
