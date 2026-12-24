package com.doradsoft.ulpan.homes

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private val whereIsHome = Reading("אי|פה ה|ב|ית?", "ʔˈej|fo ha|bˈa|jit")
internal val everyoneHome = Reading("כו|לם ב|ב|ית!", "ku|lˈam ba|bˈa|jit")
internal val notMine = Reading("זה לא ה|ב|ית ש|לי", "zˈe lˈo ha|bˈa|jit ʃe|lˈi")

/** Homes in a green land. An animal that comes to its home goes in and peeps out of it. */
internal class HomeRound(val homes: List<Dwelling>, val guests: List<Animal>) : Challenge {
    override val question = whereIsHome
    override val source = "מחזירים כל בעל חיים הביתה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = homes.map { it.reading } + guests.map { it.reading } + notMine
    override val completionReading get() = everyoneHome
    override val missReading get() = notMine
    override val varietyKey get() = "$homes$guests"
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = inside.size

    /** The guests that are home, in the order in which they came. */
    internal var inside by mutableStateOf(emptyList<Animal>())
        private set
    private var wrong by mutableStateOf<Animal?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun enter(guest: Animal, home: Dwelling): Boolean? {
        if (guest in inside) return null
        hint.dismiss()
        if (guest.home != home) {
            wrong = guest
            attempt++
            return false
        }
        inside = inside + guest
        return if (inside.size == guests.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((homes.map { it.picture } + guests.flatMap { listOf(it.picture, it.inside) }).distinct())
        val frames = remember { mutableStateMapOf<Dwelling, Rect>() }
        var picked by remember { mutableStateOf<Animal?>(null) }
        var over by remember { mutableStateOf<Dwelling?>(null) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        val hinted = if (hint.visible) picked?.takeIf { it !in inside } ?: guests.firstOrNull { it !in inside } else null
        fun act(guest: Animal, home: Dwelling) {
            if (!solved) enter(guest, home)?.let(answer) ?: reader.preview(home.reading)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
                    val columns = if (maxWidth > maxHeight * 1.5f) homes.size else if (homes.size > 3) 2 else if (maxWidth > maxHeight) 3 else 1
                    val rows = (homes.size + columns - 1) / columns
                    val cell = maxHeight / rows
                    val side = minOf(maxWidth / columns - 10.dp, cell - 46.dp)
                    val wide = maxWidth / columns - 6.dp
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFF9FDCF7), Color(0xFFE8F8FE)), 0f, size.height * 0.4f))
                        drawCircle(Color(0xFFFFD35A), size.minDimension * 0.07f, Offset(size.width * 0.9f, size.height * 0.08f))
                        drawOval(Color(0xFFA9D68C), Offset(-size.width * 0.3f, size.height * 0.12f), Size(size.width, size.height * 0.5f))
                        drawOval(Color(0xFF9CCB7C), Offset(size.width * 0.3f, size.height * 0.16f), Size(size.width, size.height * 0.5f))
                        drawRect(Color(0xFF8CC66B), Offset(0f, size.height * 0.36f), size)
                    }
                    Column(Modifier.fillMaxSize()) {
                        for (row in homes.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                            for (home in row.reversed()) {
                                Column(
                                    Modifier.width(wide).onGloballyPositioned { frames[home] = it.boundsInRoot() }
                                        .background(if (over == home || hinted?.home == home) Color(0xB3FFC23C) else Color.Transparent, RoundedCornerShape(20.dp))
                                        .answerClick(onPreview = { reader.preview(home.reading) }) { picked?.takeIf { it !in inside }?.let { act(it, home) } ?: reader.preview(home.reading) }.testTag("home-${home.name}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    val here = (if (solved) guests else inside).filter { it.home == home }
                                    Box(Modifier.size(side).clip(RoundedCornerShape(20.dp))) {
                                        home.dark?.let { Box(Modifier.offset(side * it.left, side * it.top).size(side * it.width, side * it.height).background(Color(0xFF4A2E1E))) }
                                        val front = home == Dwelling.WEB
                                        if (front) Image(pictures.getValue(home.picture), null, Modifier.fillMaxSize())
                                        for ((i, guest) in here.withIndex()) Peeping(guest, pictures.getValue(guest.inside), home, side, i - (here.size - 1) / 2f, here.size, clock, solved)
                                        if (!front) Image(pictures.getValue(home.picture), null, Modifier.fillMaxSize())
                                    }
                                    Line(home.reading.text, 18.sp, Modifier.background(Color(0xFFFFF6DC), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 3.dp), lines = 1)
                                }
                            }
                        }
                    }
                }
                if (!solved) Hand(guests.indices.toList(), { guests[it] !in inside }, 88.dp, 3) { i, modifier ->
                    val guest = guests[i]
                    DragCard("guest-${guest.name}", guest.reading, picked == guest || hinted == guest, if (wrong == guest) shake.value else 0f, frames, reader, { over = it }, { act(guest, it) }, {
                        picked = guest
                        reader.preview(guest.reading)
                    }, modifier) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(pictures.getValue(guest.picture), null, Modifier.size(56.dp))
                            Line(guest.reading.text, 15.sp, lines = 1)
                        }
                    }
                }
            }
        }
    }

    /** It comes up from below, and then moves up and down a little. */
    @Composable
    private fun Peeping(guest: Animal, picture: ImageBitmap, home: Dwelling, side: Dp, place: Float, count: Int, clock: FloatState, solved: Boolean) {
        val come = remember(guest) { Animatable(if (solved) 1f else 0f) }
        LaunchedEffect(guest) { come.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 120f)) }
        val size = side * home.size * if (count > 1) 0.8f else 1f
        Image(picture, null, Modifier.offset(side * home.x - size / 2 + size * place * 0.95f, side * home.y - size / 2).size(size).graphicsLayer {
            translationY = size.toPx() * ((1 - come.value) * 0.9f + sin(clock.floatValue * 2.4f + guest.ordinal) * 0.035f)
        }.testTag("inside-${guest.name}"))
    }
}
