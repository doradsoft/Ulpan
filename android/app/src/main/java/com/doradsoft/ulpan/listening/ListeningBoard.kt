package com.doradsoft.ulpan.listening

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Outline = Color(0xFF25414C)
private val Sheet = Color(0xFFFDF3D8)
private val calling = setOf(CallPhase.LISTEN, CallPhase.OPEN, CallPhase.REACT, CallPhase.NOISE, CallPhase.HUSH, CallPhase.REST)

@Composable
private fun picture(name: String): ImageBitmap {
    val assets = LocalContext.current.assets
    return remember(name) { checkNotNull(assets.illustration(name)) { name } }
}

@Composable
private fun Picture(name: String, modifier: Modifier) = Image(picture(name), null, modifier, contentScale = ContentScale.Fit)

/** The middle of the bottom edge is at the point ([x], [y]). */
private fun Modifier.stand(x: Dp, y: Dp, width: Dp, height: Dp) = offset(x - width / 2, y - height).size(width, height)

private fun words(size: Float, color: Color) = TextStyle(color = color, fontFamily = Heading, fontWeight = FontWeight.ExtraBold,
    fontSize = size.sp, textAlign = TextAlign.Center, textDirection = TextDirection.Rtl)

@Composable
internal fun BoxScope.StartButton(start: () -> Unit) = Button(start,
    Modifier.align(Alignment.Center).testTag("listening-start").heightIn(min = 60.dp),
    shape = RoundedCornerShape(20.dp), colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
    Text("מתחילים", Modifier.padding(horizontal = 14.dp), fontFamily = Heading, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp)
}

@Composable
private fun Scene(round: ListeningRound, art: String, modifier: Modifier, content: @Composable BoxWithConstraintsScope.() -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).testTag("listening-board")
        .semantics { stateDescription = round.run.phase.name }.then(modifier)) {
        Image(picture(art), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        content()
    }

/** One dot for each call, from the right. */
@Composable
private fun BoxScope.Steps(run: CallRun, solved: Boolean) = Row(
    Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).background(Color(0xCCFFFFFF), CircleShape).padding(10.dp, 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    for (index in run.round.calls.indices.reversed())
        Box(Modifier.size(11.dp).background(if (solved || index < run.index) Color(0xFF1F9D55) else Color(0xFFC9D6D6), CircleShape))
}

/** Goes once from 0 to 1 whenever the [key] changes. */
@Composable
private fun once(key: Any, millis: Int, wait: Int = 0, atStart: Boolean = false): Animatable<Float, AnimationVector1D> {
    val part = remember { Animatable(1f) }
    var before by remember { mutableStateOf(if (atStart) null else key) }
    LaunchedEffect(key) {
        if (key == before) return@LaunchedEffect
        before = key
        part.snapTo(0f)
        part.animateTo(1f, tween(millis, wait, LinearEasing))
    }
    return part
}

private fun shake(part: Float) = 9 * sin(part * 4 * PI.toFloat())

/** What was heard until now, so that reading ahead does not help. */
internal fun Reading.heard(syllable: Int) = if (syllable < 0) "" else text.take(syllables[minOf(syllable, syllables.lastIndex)].last + 1)

@Composable
internal fun Shore(round: ListeningRound, solved: Boolean) {
    val run = round.run
    val live = !solved && run.phase in calling
    val swipe = Modifier.pointerInput(round) {
        awaitPointerEventScope {
            var from = 0f
            var swiped = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.first()
                if (event.type == PointerEventType.Press) {
                    from = change.position.x
                    swiped = false
                }
                val far = change.position.x - from
                if (change.pressed && !swiped && abs(far) > 36.dp.toPx()) {
                    swiped = true
                    round.move(if (far < 0) SEA else LAND)
                }
                if (swiped) event.changes.forEach { it.consume() }
            }
        }
    }
    Scene(round, "object_shore", swipe.teaches("jump", run.phase == CallPhase.READY, 0.78f to 0.7f, 0.25f to 0.7f)) {
        val w = maxWidth
        val h = maxHeight
        for (side in listOf(SEA, LAND)) {
            val hinted = live && round.hint?.visible == true && run.call.target == side
            Box(Modifier.offset(if (side == SEA) 0.dp else w * 0.52f).size(w * if (side == SEA) 0.52f else 0.48f, h)
                .background(if (hinted) Color(0x70FFE45C) else Color.Transparent)
                .testTag("side-$side").clickable(null, null, enabled = !solved, role = Role.Button) { round.move(side) }) {
                Text(if (side == SEA) "ים" else "יבשה",
                    Modifier.align(if (side == SEA) Alignment.TopStart else Alignment.TopEnd).padding(horizontal = 12.dp)
                        .offset(y = h * 0.23f).background(Color(0xDDFFFFFF), RoundedCornerShape(14.dp)).padding(12.dp, 3.dp),
                    style = words(if (h < 380.dp) 18f else 23f, if (side == SEA) Color(0xFF11506E) else Color(0xFF7A4D12)))
            }
        }
        // A friend who shows toddlers the way, and teases the older ones.
        val call = run.call
        val hop = if (!live || round.level != Difficulty.BABY && !call.trick) 0 else (if (call.target == LAND) 1 else -1) * if (call.trick) -1 else 1
        val lead = once(run.attempt, 720, 150)
        val height = h * 0.29f
        Box(Modifier.stand(w * 0.52f, h * 0.5f, height * 240 / 410, height).graphicsLayer {
            val part = if (hop == 0) 0f else lead.value
            translationX = hop * part * w.toPx() * 0.18f
            translationY = -sin(part * PI.toFloat()) * h.toPx() * 0.09f
        }) {
            Picture("object_kid_girl", Modifier.fillMaxSize())
            Picture("object_megaphone", Modifier.offset(-height * 0.21f, height * 0.14f).size(height * 0.37f)
                .graphicsLayer { scaleX = -1f; rotationZ = 8f })
        }
        // After a mistake the whole call stays, so that it can be compared with what was heard.
        val missed = run.phase == CallPhase.MISSED
        if (live || missed) {
            val pop = once(run.attempt, 220, atStart = true)
            Row(Modifier.align(Alignment.TopCenter).offset(x = w * 0.02f, y = h * 0.025f).height(minOf(h * 0.16f, 84.dp))
                .graphicsLayer { scaleX = 0.5f + pop.value / 2; scaleY = scaleX }
                .background(Color.White, RoundedCornerShape(20.dp)).border(3.dp, Outline, RoundedCornerShape(20.dp))
                .widthIn(min = 84.dp).padding(horizontal = 18.dp, vertical = 5.dp).testTag("call"),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Text(if (missed || round.level == Difficulty.BABY) call.spoken.text else call.spoken.heard(round.syllable), maxLines = 1, style = words((h.value * 0.075f).coerceIn(22f, 42f), Outline))
                if (missed || round.level == Difficulty.BABY || round.syllable >= 0) call.art?.let { Picture(it, Modifier.fillMaxHeight().aspectRatio(1f)) }
            }
        }
        val x by animateFloatAsState(if (run.place == SEA) 0.25f else 0.78f, tween(360), label = "side")
        val jump = once(run.place, 360)
        val fall = once(run.phase == CallPhase.MISSED, 1000)
        val clock = rememberSceneClock()
        val tall = h * 0.4f
        val wide = tall * 240 / 420
        val wet = run.place == SEA
        val boy = picture(if (solved) "object_kid_boy_lift" else "object_kid_boy")
        Box(Modifier.stand(w * x, h * 0.9f, wide, tall).graphicsLayer {
            translationY = -sin(jump.value * PI.toFloat()) * tall.toPx() * 0.34f
            if (solved) translationY = -abs(sin(clock.floatValue * 6)) * tall.toPx() * 0.12f
            if (run.phase == CallPhase.MISSED) rotationZ = shake(fall.value)
        }) {
            // Only the part above the water shows.
            Image(boy, null, Modifier.fillMaxSize().drawWithContent {
                clipRect(bottom = if (wet) size.height * 0.64f else size.height) { this@drawWithContent.drawContent() }
            }, contentScale = ContentScale.Fit)
            if (wet) Canvas(Modifier.fillMaxSize()) {
                clipRect(left = -size.width, right = size.width * 2, top = size.height * 0.635f) {
                    val corner = Offset(-size.width * 0.12f, size.height * 0.59f)
                    val oval = Size(size.width * 1.24f, size.height * 0.1f)
                    drawOval(Color(0xFF7FD0EF), corner, oval)
                    drawOval(Color(0xFFD8F4FF), corner, oval, style = Stroke(3.dp.toPx()))
                }
            }
        }
        val splash = once(run.place, 600, 250)
        if (wet) Picture("object_splash", Modifier.stand(w * 0.25f, h * 0.9f, wide * 2.3f, wide * 1.6f).graphicsLayer {
            val part = splash.value
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleX = 0.5f + minOf(part, 0.5f)
            scaleY = if (part < 0.5f) 0.2f + part * 1.6f else 1.4f - part * 0.8f
            alpha = if (part == 0f) 0f else minOf(1f, 2 - part * 2)
        })
        Steps(run, solved)
    }
}

@Composable
internal fun Shul(round: ListeningRound, solved: Boolean, noisy: Boolean) {
    val run = round.run
    val clock = rememberSceneClock()
    val swing = Modifier.pointerInput(round) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.first()
                if (event.type == PointerEventType.Move) {
                    val least = if (change.pressed) 22f else 45f
                    round.rattle.follow(0, change.position.x / density, least, round.now)
                    round.rattle.follow(1, change.position.y / density, least, round.now)
                    // Swinging the gragger does not scroll the page.
                    if (change.pressed) change.consume()
                } else if (event.type == PointerEventType.Release || event.type == PointerEventType.Exit) round.rattle.lift()
            }
        }
    }
    Scene(round, "object_shul", swing) {
        val w = maxWidth
        val h = maxHeight
        val tall = h > w
        val reader = h * 0.48f
        Picture("object_dad", Modifier.offset(w / 2 - reader / 2, h * 0.015f).size(reader))
        val back = once(run.phase == CallPhase.MISSED, 500)
        val sheet = minOf(w * 0.9f, 720.dp)
        val shut = if (run.phase == CallPhase.MISSED) sin(back.value * PI.toFloat()) else 0f
        Box(Modifier.offset(y = h * 0.19f).align(Alignment.TopCenter).size(sheet * (1 - shut * 0.6f), h * if (tall) 0.43f else 0.4f)) {
            Box(Modifier.fillMaxSize().background(Sheet).border(2.dp, Color(0xFFD5B06C)).padding(horizontal = 24.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center) {
                if (round.level == Difficulty.BABY) {
                    if (run.phase in calling && !solved) Name(run.call, tall)
                } else Verse(round, solved)
            }
            for (side in listOf(Alignment.CenterStart to -9.dp, Alignment.CenterEnd to 9.dp))
                Box(Modifier.align(side.first).offset(x = side.second).requiredHeight(h * (if (tall) 0.43f else 0.4f) + 24.dp).width(20.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFA5672F), Color(0xFFDBA066), Color(0xFF7D4A23))), RoundedCornerShape(10.dp)))
        }
        val child = h * if (tall) 0.29f else 0.34f
        for ((index, name) in listOf("object_kid_boy_lift", "object_kid_friend").withIndex()) {
            val left = 0.04f * w.value + child.value * 0.3f
            Picture(name, Modifier.stand(if (index == 0) left.dp else w - left.dp, h * 0.95f, child, child).graphicsLayer {
                if (noisy || solved) translationY = -abs(sin(clock.floatValue * 9 + index)) * size.height * 0.14f
            })
        }
        val gragger = h * if (tall) 0.32f else 0.37f
        Picture("object_gragger", Modifier.stand(w / 2, h * 0.95f, gragger * 300 / 360, gragger)
            .teaches("rattle", run.phase == CallPhase.READY, 0.15f to 0.3f, 0.85f to 0.3f, 0.15f to 0.3f, 0.85f to 0.3f)
            .testTag("gragger")
            .pointerInput(round) {
                awaitPointerEventScope { while (true) if (awaitPointerEvent().type == PointerEventType.Press) round.strike() }
            }
            .clickable(null, null, enabled = !solved, onClickLabel = "להרעיש", role = Role.Button) { round.strike() }
            .semantics { contentDescription = "רעשן" }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.91f)
                rotationZ = if (noisy) 34 * sin(clock.floatValue * 20) else -8f
            })
        // The גבאי asks for quiet, because every word has to be heard.
        val up by animateFloatAsState(if (run.phase == CallPhase.HUSH && !solved) 1f else 0f, tween(250), label = "quiet")
        if (up > 0) {
            val man = h * 0.56f
            Picture("object_guest", Modifier.stand(w * 0.98f - man * 0.29f + man * (1 - up), h * 0.98f, man, man))
            if (run.phase == CallPhase.HUSH) Text("ששש...", Modifier.align(Alignment.TopEnd)
                .offset(x = -man * 0.52f, y = h * 0.43f).background(Color.White, RoundedCornerShape(18.dp))
                .border(3.dp, Outline, RoundedCornerShape(18.dp)).padding(16.dp, 5.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
                style = words((h.value * 0.06f).coerceIn(20f, 34f), Outline))
        }
        Steps(run, solved)
    }
}

@Composable
private fun Name(call: Call, tall: Boolean) {
    val art = checkNotNull(call.art)
    val label = @Composable { modifier: Modifier ->
        BasicText(call.spoken.text, modifier.testTag("call"), style = words(40f, Color(0xFF2B2018)), maxLines = 1,
            autoSize = TextAutoSize.StepBased(20.sp, 54.sp, 1.sp))
    }
    if (tall) Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        label(Modifier.weight(0.34f))
        Picture(art, Modifier.weight(0.66f))
    } else Row(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterVertically) {
        Picture(art, Modifier.weight(1f))
        label(Modifier.weight(1f))
    }
}

/** The verse on the scroll. The word that is read now stands out. */
@Composable
private fun Verse(round: ListeningRound, solved: Boolean) {
    val run = round.run
    val waiting = run.phase == CallPhase.MISSED || run.phase == CallPhase.READY
    val covered = round.level == Difficulty.TEEN && !solved
    val marked = round.hint?.visible == true
    val text = buildAnnotatedString {
        run.round.calls.forEachIndexed { c, call ->
            val reading = call.spoken
            val heard = c == run.index && !solved && !waiting
            val at = if (heard) reading.syllables.getOrNull(round.syllable)?.first else null
            for ((w, word) in reading.words.withIndex()) {
                val past = solved || !waiting && (c < run.index || heard && (round.syllable >= reading.syllables.size || at != null && at >= word.first))
                val now = at != null && at in word
                val style = when {
                    marked && call.target == LAND && w == reading.words.lastIndex -> SpanStyle(Color.White, background = Color(0xFFD9473A))
                    now -> SpanStyle(Color(0xFF2B2018), background = Color(0xFFFFD35C))
                    past -> SpanStyle(Color(0xFF2B2018))
                    // The same color for the word and its cover.
                    covered -> SpanStyle(Color(0xFFEBD9AF), background = Color(0xFFEBD9AF))
                    else -> SpanStyle(Color(0xFF8D7A5C))
                }
                if (length > 0) append(' ')
                withStyle(style) { append(reading.text.substring(word)) }
            }
        }
    }
    BasicText(text, Modifier.testTag("verse"), style = words(30f, Color(0xFF2B2018)).copy(lineHeight = 1.3.em),
        autoSize = TextAutoSize.StepBased(12.sp, 44.sp, 1.sp))
}
