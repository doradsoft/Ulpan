package com.doradsoft.ulpan.friends

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin
import kotlin.random.Random

private val thanks = Reading("תו|דה ר|בה!", "to|dˈa ʁa|bˈa")
private val talkQuestion = Reading("מה לא אומ|רים?", "mˈa lˈo ʔom|ʁˈim")
private val guarded = Reading("שומ|רים על ה|ל|שון!", "ʃom|ʁˈim ʔˈal ha|la|ʃˈon")
private val kindWords = Reading("מי|לים טו|בות", "mi|lˈim to|vˈot")
private val ladderQuestion = Reading("בנו סו|לם צד|קה", "bnˈu su|lˈam tsda|kˈa")
private val atTheTop = Reading("ה|גע|נו ל|ראש!", "hi|ɡˈa|nu la|ʁˈoʃ")
private val otherRung = Reading("מד|ר|גה א|ח|רת", "mad|ʁe|ɡˈa ʔa|χˈe|ʁet")

/** The size that heights of [Actor] are parts of, so that people fit narrow frames and wide ones. */
private fun unit(width: Dp, height: Dp) = minOf(height, width * 0.95f)

/** Draws what is behind the people. */
private fun DrawScope.backdrop(place: Backdrop) {
    val floor = size.height * 0.8f
    when (place) {
        Backdrop.BUS -> {
            drawRect(Color(0xFFE9EDF2))
            for (i in 0..2) {
                val at = Offset(size.width * (0.04f + i * 0.33f), size.height * 0.1f)
                drawRoundRect(Color(0xFF5B6070), at, Size(size.width * 0.28f, size.height * 0.36f), CornerRadius(12.dp.toPx()))
                drawRoundRect(Color(0xFF9FD8F6), at + Offset(4.dp.toPx(), 4.dp.toPx()), Size(size.width * 0.28f - 8.dp.toPx(), size.height * 0.36f - 8.dp.toPx()), CornerRadius(9.dp.toPx()))
            }
            drawLine(Color(0xFFF2B632), Offset(0f, size.height * 0.05f), Offset(size.width, size.height * 0.05f), 6.dp.toPx())
            drawRect(Color(0xFF8D97A3), Offset(0f, floor), Size(size.width, size.height - floor))
        }
        Backdrop.HOME -> {
            drawRect(Color(0xFFFDEFD3))
            for (i in 0..8) drawRect(Color(0x22E0A54B), Offset(size.width * i / 8f, 0f), Size(size.width / 16f, floor))
            val frame = Size(size.width * 0.2f, size.height * 0.24f)
            drawRoundRect(Color(0xFF8A5A34), Offset(size.width * 0.42f, size.height * 0.1f), frame, CornerRadius(6.dp.toPx()))
            drawRect(Color(0xFF9FD8F6), Offset(size.width * 0.42f + 5.dp.toPx(), size.height * 0.1f + 5.dp.toPx()), Size(frame.width - 10.dp.toPx(), frame.height - 10.dp.toPx()))
            drawRect(Color(0xFFC98B5A), Offset(0f, floor), Size(size.width, size.height - floor))
            drawRect(Color(0xFF8A5A34), Offset(0f, floor), Size(size.width, 5.dp.toPx()))
        }
        Backdrop.STREET -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFE3F6FD))))
            for ((i, color) in listOf(0xFFF3C98B, 0xFFE7A08F, 0xFFBFD7A8, 0xFFD8C3E6).withIndex()) {
                val left = size.width * (i * 0.26f - 0.02f)
                val top = size.height * (if (i % 2 == 0) 0.2f else 0.3f)
                drawRect(Color(color), Offset(left, top), Size(size.width * 0.24f, floor - top))
                for (row in 0..1) for (column in 0..1) drawRect(Color(0xCCFFFFFF), Offset(left + size.width * (0.04f + column * 0.1f), top + size.height * (0.07f + row * 0.16f)), Size(size.width * 0.055f, size.height * 0.08f))
            }
            drawRect(Color(0xFFC9CED6), Offset(0f, floor), Size(size.width, size.height - floor))
            drawRect(Color(0xFF9AA0A8), Offset(0f, floor), Size(size.width, 5.dp.toPx()))
        }
    }
}

/** Where [actor] stands in a frame. */
@Composable
private fun BoxWithConstraintsScope.standing(actor: Actor, picture: ImageBitmap): Modifier {
    val high = unit(maxWidth, maxHeight) * actor.height
    val wide = high * (picture.width.toFloat() / picture.height)
    return Modifier.offset(maxWidth * actor.x - wide / 2, maxHeight * actor.foot - high).size(wide, high)
}

@Composable
private fun Frame(place: Backdrop, actors: List<Actor>, pictures: Map<String, ImageBitmap>, modifier: Modifier, content: @Composable BoxWithConstraintsScope.() -> Unit = {}) {
    BoxWithConstraints(modifier.background(Color.White, RoundedCornerShape(14.dp)).border(4.dp, Color(0xFF2B2F3A), RoundedCornerShape(14.dp)).padding(4.dp)) {
        val room = this
        Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))) { backdrop(place) }
        for (actor in actors) {
            val picture = pictures.getValue(actor.picture)
            Image(picture, null, room.standing(actor, picture))
        }
        content()
    }
}

/** A comic. The player finishes its middle frame by carrying something, and then the last frame wakes up. */
internal class StoryRound(val story: Story) : Challenge {
    override val question get() = story.question
    override val source get() = story.source
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = story.movers.map { it.reading } + story.targets.map { actorNames.getValue(it.picture) }.distinct() + story.miss
    override val completionReading get() = thanks
    override val missReading get() = story.miss
    override val varietyKey get() = "$story"
    override val hint = TimedHint(6000)
    override val minimumHeight = 620.dp
    private var attempt by mutableIntStateOf(0)

    internal fun put(mover: Int, target: Int): Boolean {
        hint.dismiss()
        if (mover == 0 && target == 0) return true
        attempt++
        return false
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((story.before + story.still + story.after + story.end + story.movers.map { it.actor }).map { it.picture }.distinct() + story.thought)
        val clock = rememberSceneClock()
        val shake = rememberShake(attempt)
        var picked by remember { mutableStateOf<Int?>(null) }
        val woken by animateFloatAsState(if (solved) 1f else 0f, spring(0.45f, 260f), label = "woken")
        fun give(mover: Int, target: Int) {
            if (!solved) answer(put(mover, target))
        }

        @Composable
        fun First(modifier: Modifier) = Frame(story.backdrop, story.before, pictures, modifier) {
            val side = unit(maxWidth, maxHeight) * 0.3f
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(side).graphicsLayer { translationY = sin(clock.floatValue * 2) * 3.dp.toPx() }.background(Color.White, CircleShape).border(2.dp, Color(0xFF2B2F3A), CircleShape), Alignment.Center) {
                Image(pictures.getValue(story.thought), null, Modifier.fillMaxSize(0.66f))
            }
        }

        @Composable
        fun Last(modifier: Modifier) = Box(modifier) {
            Frame(story.backdrop, story.end, pictures, Modifier.fillMaxSize().graphicsLayer {
                scaleX = 0.9f + 0.1f * woken
                scaleY = 0.9f + 0.1f * woken
                alpha = woken.coerceIn(0f, 1f)
            }) {
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 0..4) heart(Offset(size.width * (0.14f + 0.18f * i), size.height * (0.32f - ((clock.floatValue * 0.12f + i * 0.21f) % 0.3f))), minOf(size.width, size.height) * 0.05f)
                }
            }
            if (!solved) Box(Modifier.fillMaxSize().background(Color(0xFFE6DFCF), RoundedCornerShape(14.dp)).border(4.dp, Color(0xFFB9B1A0), RoundedCornerShape(14.dp)), Alignment.Center) { Line("?", 44.sp, color = Color(0xFFB9B1A0), lines = 1) }
        }

        @Composable
        fun Middle(modifier: Modifier) = Frame(story.backdrop, if (solved) story.after else story.still, pictures, modifier.zIndex(1f)) {
            if (!solved) {
                val places = remember { mutableStateMapOf<Int, Rect>() }
                var over by remember { mutableStateOf<Int?>(null) }
                for ((i, target) in story.targets.withIndex()) {
                    val lit = over == i || hint.visible && i == 0
                    Box(standing(target, pictures.getValue(target.picture)).background(if (lit) Color(0x88FFC23C) else Color.Transparent, RoundedCornerShape(20.dp)).onGloballyPositioned { places[i] = it.boundsInRoot() }
                        .answerClick(onPreview = { reader.preview(actorNames.getValue(target.picture)) }) { picked?.let { give(it, i) } ?: reader.preview(actorNames.getValue(target.picture)) }.testTag("target-$i"))
                }
                for ((i, mover) in story.movers.withIndex()) {
                    val picture = pictures.getValue(mover.actor.picture)
                    Carried("mover-$i", mover.reading, picture, picked == i || hint.visible && i == 0, if (i == 0) shake.value else 0f, places, { over = it }, { give(i, it) }, {
                        picked = i
                        reader.preview(mover.reading)
                    }, { reader.preview(mover.reading) }, { reader.lift(mover.reading) }, standing(mover.actor, picture))
                }
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                // The comic is read from the right.
                if (maxWidth > 620.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
                    Last(Modifier.weight(1f).fillMaxHeight())
                    Middle(Modifier.weight(2f).fillMaxHeight())
                    First(Modifier.weight(1f).fillMaxHeight())
                } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
                    First(Modifier.weight(0.75f).fillMaxWidth())
                    Middle(Modifier.weight(1.5f).fillMaxWidth())
                    Last(Modifier.weight(0.75f).fillMaxWidth())
                }
            }
        }
    }
}

private fun DrawScope.heart(at: Offset, r: Float) = drawPath(Path().apply {
    moveTo(at.x, at.y + r)
    cubicTo(at.x - r * 2, at.y - r * 0.3f, at.x - r * 0.9f, at.y - r * 1.5f, at.x, at.y - r * 0.4f)
    cubicTo(at.x + r * 0.9f, at.y - r * 1.5f, at.x + r * 2, at.y - r * 0.3f, at.x, at.y + r)
}, Color(0xFFE4574C))

/** A picture that follows the finger. It is let go on the place that its middle is over. */
@Composable
private fun Carried(tag: String, reading: Reading, picture: ImageBitmap, lit: Boolean, shake: Float, places: Map<Int, Rect>, hover: (Int?) -> Unit, drop: (Int) -> Unit, tap: () -> Unit, preview: () -> Unit, lift: () -> Unit, modifier: Modifier) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val onDrop by rememberUpdatedState(drop)
    val pairs = LocalPairs.current
    var over by remember { mutableStateOf<Int?>(null) }
    JoinsPlaces(places, over, tag)
    fun under() = places.entries.firstOrNull { it.value.contains(bounds.center + drag) }?.key
    Box(modifier.zIndex(if (drag == Offset.Zero) 0f else 2f).onGloballyPositioned { bounds = it.boundsInRoot() }.teaches("card") { size ->
        val middle = Offset(size.width / 2, size.height / 2)
        val goal = places.values.fold(Offset.Zero) { sum, area -> sum + area.center } / places.size.coerceAtLeast(1).toFloat()
        if (places.isEmpty()) emptyList() else listOf(middle, middle + (goal - bounds.center) * 0.6f)
    }.pointerInput(tag) {
        detectDragGestures(onDragStart = {
            pairs?.begin()
            lift()
        }, onDragCancel = {
            drag = Offset.Zero
            over = null
            hover(null)
        }, onDragEnd = {
            under()?.let { pairs?.drop(it, places[it], tag, onDrop) ?: onDrop(it) }
            drag = Offset.Zero
            over = null
            hover(null)
        }) { change, move ->
            change.consume()
            drag += move
            over = under()
            hover(over)
        }
    }.answerClick(onPreview = preview, card = tag) { pairs?.tap(places, preview, drop, tap) ?: tap() }.semantics { contentDescription = reading.text }.testTag(tag)) {
        Image(picture, null, Modifier.fillMaxSize().graphicsLayer {
            translationX = drag.x + sin(shake * 22f) * 10.dp.toPx() * shake
            translationY = drag.y
            val grow = if (drag != Offset.Zero) 1.1f else 1f
            scaleX = grow
            scaleY = grow
        }.background(if (lit && drag == Offset.Zero) Color(0x66FFC23C) else Color.Transparent, RoundedCornerShape(16.dp)))
    }
}

/** Words fly between two friends. The harmful ones are burst before they arrive, and the good ones stay. */
internal class TalkRound(val sayings: List<Saying>) : Challenge {
    override val question = talkQuestion
    override val source = "מפוצצים מילים שפוגעות"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = sayings.map { it.reading } + kindWords
    override val completionReading get() = guarded
    override val missReading get() = kindWords
    override val varietyKey get() = sayings.joinToString { it.reading.text }
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = burst.size

    internal var burst by mutableStateOf(emptySet<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun burst(index: Int): Boolean? {
        if (index in burst) return null
        hint.dismiss()
        if (sayings[index].good) {
            missed = index
            attempt++
            return false
        }
        burst = burst + index
        return if (burst.size == sayings.count { !it.good }) true else null
    }

    override fun onNumber(index: Int): Boolean? = if (index in sayings.indices) burst(index) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("kid_boy_wave", "kid_friend"))
        val clock = rememberSceneClock()
        val shake = rememberShake(attempt)
        val people = listOf(Actor("kid_friend", 0.2f, 0.98f, 0.42f), Actor("kid_boy_wave", 0.8f, 0.98f, 0.42f))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Frame(Backdrop.STREET, people, pictures, Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                val columns = if (maxWidth > 620.dp) 3 else 2
                Column(Modifier.fillMaxWidth().fillMaxHeight(if (columns == 3) 0.58f else 0.68f).padding(10.dp), Arrangement.spacedBy(10.dp)) {
                    for (row in sayings.indices.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                        for (i in row) Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) {
                            val saying = sayings[i]
                            val gone = i in burst || solved && !saying.good
                            val pop by animateFloatAsState(if (gone) 1f else 0f, tween(420), label = "pop")
                            if (pop < 1f) Pressable(
                                Modifier.fillMaxSize().graphicsLayer {
                                    translationY = sin(clock.floatValue * 1.8f + i * 1.3f) * 5.dp.toPx()
                                    translationX = if (missed == i) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f
                                    scaleX = 1 + pop * 0.35f
                                    scaleY = 1 + pop * 0.35f
                                    alpha = 1 - pop
                                },
                                if (solved) Color(0xFFDDF0D3) else if (hint.visible && !saying.good) Color(0xFFFFD98A) else Color.White, Color(0x33000000), tag = "saying-$i",
                                onPreview = { reader.preview(saying.reading) }, onClick = {
                                    val result = if (solved || gone) null else burst(i)
                                    if (result == null) reader.preview(saying.reading) else answer(result)
                                },
                            ) { Box(Modifier.fillMaxSize().padding(8.dp), Alignment.Center) { Line(saying.reading.text + "\u200F", 20.sp) } }
                        }
                    }
                }
            }
        }
    }
}

/** The eight steps of צדקה by the Rambam. The missing ones are put in their places, and the boy climbs over every step that is there. */
internal class LadderRound(val missing: List<Int>) : Challenge {
    override val question = ladderQuestion
    override val source = "רמב״ם מתנות עניים י׳: המעלה הגבוהה למעלה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = steps + otherRung
    override val completionReading get() = atTheTop
    override val missReading get() = otherRung
    override val varietyKey get() = missing.sorted().joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 640.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptySet<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    private fun there(step: Int) = step !in missing || step in placed

    /** How many steps from the bottom the boy can climb. */
    internal val climbed get() = steps.indices.reversed().takeWhile(::there).size

    /** The steps go from 0 at the top to 7 at the bottom. */
    internal fun put(step: Int, at: Int): Boolean? {
        if (there(step)) return null
        hint.dismiss()
        if (step != at) {
            missed = step
            attempt++
            return false
        }
        placed = placed + step
        return if (placed.size == missing.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("kid_boy", "kid_boy_wave"))
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        var picked by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val height by animateFloatAsState(if (solved) 8f else climbed.toFloat(), tween(900), label = "climb")
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFE3F6FD))))) {
                    val rung = maxHeight / 8.6f
                    val boy = minOf(rung * 2.1f, 130.dp)
                    val room = boy * 0.62f
                    Canvas(Modifier.fillMaxSize()) {
                        for (x in listOf(room.toPx() + 14.dp.toPx(), size.width - 14.dp.toPx())) drawLine(Color(0xFF8A5A34), Offset(x, 4.dp.toPx()), Offset(x, size.height), 10.dp.toPx(), StrokeCap.Round)
                    }
                    Column(Modifier.fillMaxSize().padding(start = room, top = rung * 0.3f, bottom = rung * 0.3f)) {
                        for (step in steps.indices) {
                            val here = solved || there(step)
                            val name = if (here) steps[step] else placeNames[step]
                            val lit = !here && (over == step || hint.visible && picked == step)
                            Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp, horizontal = 6.dp).background(if (here) Color(if (step in missing) 0xFFF2C94C else 0xFFE0A54B) else if (lit) Color(0xFFFFC23C) else Color(0x66FFFFFF), RoundedCornerShape(10.dp)).onGloballyPositioned { places[step] = it.boundsInRoot() }
                                .answerClick(onPreview = { reader.preview(name) }) { picked?.takeIf { !here }?.let { act(put(it, step)) } ?: reader.preview(name) }.testTag("rung-$step"), Alignment.Center) {
                                Line(if (here) steps[step].text else "", 17.sp, lines = 1)
                            }
                        }
                    }
                    // His feet are on the highest step that he can reach.
                    Image(pictures.getValue(if (solved) "kid_boy_wave" else "kid_boy"), null, Modifier.offset(0.dp, maxOf(maxHeight - boy - rung * (height * 0.93f), 0.dp)).size(room * 1.1f, boy).testTag("climber"))
                }
                if (!solved) Hand(missing, { it !in placed }, 58.dp, 2) { step, modifier ->
                    DragCard("step-$step", steps[step], picked == step, if (missed == step) shake.value else 0f, places, reader, { over = it }, { act(put(step, it)) }, {
                        picked = step
                        reader.preview(steps[step])
                    }, modifier, words = true) { Line(steps[step].text, 16.sp) }
                }
            }
        }
    }

    companion object {
        /** From the highest to the lowest. */
        val steps = listOf(
            Reading("עו|זר לו ל|הת|פר|נס", "ʔo|zˈeʁ lˈo le|hit|paʁ|nˈes"), Reading("אף א|חד לא יו|ד|ע מי", "ʔˈaf ʔe|χˈad lˈo jo|dˈe|ʔa mˈi"), Reading("רק ה|נו|תן יו|ד|ע", "ʁˈak ha|no|tˈen jo|dˈe|ʔa"), Reading("רק ה|ע|ני יו|ד|ע", "ʁˈak ha|ʔa|nˈi jo|dˈe|ʔa"),
            Reading("נו|תן לפ|ני ש|בי|קש", "no|tˈen lif|nˈej ʃe|bi|kˈeʃ"), Reading("נו|תן א|ח|רי ש|בי|קש", "no|tˈen ʔa|χa|ʁˈej ʃe|bi|kˈeʃ"), Reading("נו|תן פ|חות, ב|חי|יוך", "no|tˈen pa|χˈot be|χi|jˈuχ"), Reading("נו|תן ב|ע|צב", "no|tˈen be|ʔˈe|tsev"),
        )

        fun deal(random: Random) = LadderRound(steps.indices.shuffled(random).take(4))
    }
}
