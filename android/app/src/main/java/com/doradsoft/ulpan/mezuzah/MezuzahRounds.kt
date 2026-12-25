package com.doradsoft.ulpan.mezuzah

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val doorpost = Reading("מ|זו|זת ה|פ|תח", "me|zu|zˈat ha|pˈe|taχ")
private val theMezuzah = Reading("מ|זו|זה", "me|zu|zˈa")
private val fixQuestion = Reading("קב|עו את ה|מ|זו|זה", "kiv|ʔˈu ʔˈet ha|me|zu|zˈa")
private val fixed = Reading("ה|מ|זו|זה ב|מ|קום!", "ha|me|zu|zˈa ba|ma|kˈom")
private val rightSide = Reading("ב|צד י|מין של ה|נכ|נס", "be|tsˈad ja|mˈin ʃˈel ha|niχ|nˈas")
private val fromLintel = Reading("ר|חוק מ|ה|מש|קוף", "ʁa|χˈok me|ha|maʃ|kˈof")
private val higher = Reading("ג|בו|ה יו|תר", "ɡa|vˈo|a jo|tˈeʁ")
private val upperThird = Reading("ב|שליש ה|על|יון", "ba|ʃlˈiʃ ha|ʔel|jˈon")
private val houseQuestion = Reading("אי|פה צ|ריך מ|זו|זה?", "ʔˈej|fo tsa|ʁˈiχ me|zu|zˈa")
private val noNeed = Reading("פ|טור מ|מ|זו|זה", "pa|tˈuʁ mi|me|zu|zˈa")
private val houseDone = Reading("ה|ב|ית מו|כן!", "ha|bˈa|jit mu|χˈan")
private val scrollQuestion = Reading("מה כ|תוב ב|קלף?", "mˈa ka|tˈuv ba|klˈaf")
private val inTefillin = Reading("זה בת|פי|לין", "zˈe bit|fi|lˈin")
private val before = Reading("קו|דם", "kˈo|dem")
private val rollIt = Reading("גל|לו את ה|קלף", "ɡa|lˈu ʔˈet ha|klˈaf")
private val rolledUp = Reading("ה|קלף ב|תוך ה|ב|ית!", "ha|klˈaf be|tˈoχ ha|bˈa|jit")
private val hingeQuestion = Reading("י|מין ל|פי ה|ד|לת", "ja|mˈin le|fˈi ha|dˈe|let")
private val hingeMiss = Reading("נכ|נ|סים ל|אן ש|ה|ד|לת נפ|ת|חת", "niχ|na|sˈim le|ʔˈan ʃe|ha|dˈe|let nif|tˈa|χat")

/** A doorway that somebody is entering. The mezuzah goes on the right of whoever enters, in the upper third, and [tilt] also asks for its angle.
 *  From [inside] the player sees the entering child from the front, so that right is on the left. Keep in sync with SwiftUI. */
internal class FixRound(val inside: Boolean, val tilt: Tilt?, val look: Int) : Challenge {
    val goal = Place(!inside, Height.THIRD)
    override val question = fixQuestion
    override val source = if (inside) "מבט מתוך הבית: הילד נכנס אלינו" else "הילד נכנס בדלת"
    override val autoReadings get() = listOfNotNull(tilt?.title)
    override val readings get() = listOfNotNull(tilt?.title)
    override val completionReading get() = fixed
    override val missReading get() = missed?.let { if (it.right != goal.right) rightSide else if (it.height == Height.EDGE) fromLintel else if (it.height == Height.MIDDLE) upperThird else higher } ?: tilt?.miss
    override val varietyKey get() = "$inside$tilt$look"
    override val hint = TimedHint(6000)
    override val minimumHeight = 600.dp
    override val progressValue get() = steps

    internal var placed by mutableStateOf(false)
        private set
    internal var angle by mutableIntStateOf(tilt?.start ?: 0)
        private set
    private var missed by mutableStateOf<Place?>(null)
    private var steps by mutableIntStateOf(0)
    private var attempt by mutableIntStateOf(0)

    internal fun put(place: Place): Boolean? {
        if (placed) return null
        hint.dismiss()
        if (place != goal) {
            missed = place
            attempt++
            return false
        }
        missed = null
        placed = true
        steps++
        return if (tilt == null) true else null
    }

    internal fun turn(by: Int): Boolean? {
        if (!placed || tilt == null) return null
        hint.dismiss()
        angle += by
        if (tilt.right(angle)) return true
        val away = if (tilt == Tilt.SEPHARAD) angle > tilt.start else angle > 0
        if (away) angle = tilt.start else steps++
        return if (away) false else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("mezuzah", "couch", "boy_back_0", "child", "child_happy", "tree_green"))
        val places = remember { mutableStateMapOf<Place, Rect>() }
        var over by remember { mutableStateOf<Place?>(null) }
        val shake = rememberShake(attempt)
        val shown by animateFloatAsState(if (solved) (tilt?.let { if (it == Tilt.SEPHARAD) 0 else -30 } ?: 0).toFloat() else angle.toFloat(), tween(300), label = "tilt")
        val there = solved || placed
        fun give(place: Place) {
            if (!solved) put(place)?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            if (tilt != null) Line(tilt.title.text, 22.sp, Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(tilt.title) }) { reader.preview(tilt.title) }
                .padding(vertical = 6.dp).testTag("title"), Color.White, 1)
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Canvas(Modifier.fillMaxSize()) { wall(inside, look) }
                    BoxWithConstraints(Modifier.fillMaxSize(), Alignment.BottomCenter) {
                        val high = maxHeight * 0.95f
                        val wide = minOf(maxWidth * 0.92f, high * 0.86f)
                        val wood = listOf(Color(0xFF9C6236), Color(0xFF5F7F9E), Color(0xFF7A4E7E), Color(0xFF4E7D5B), Color(0xFFB4553F), Color(0xFF6B5A48))[look]
                        Column(Modifier.size(wide, high)) {
                            Box(Modifier.fillMaxWidth().weight(0.1f).background(lerp(wood, Color.Black, 0.15f), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)))
                            Row(Modifier.fillMaxWidth().weight(0.9f)) {
                                for (part in listOf(false, null, true)) if (part == null) Box(Modifier.weight(0.58f).fillMaxHeight().clip(RoundedCornerShape(2.dp))) { Doorway(inside, pictures) } else BoxWithConstraints(Modifier.weight(0.21f).fillMaxHeight()
                                    .background(Brush.horizontalGradient(listOf(lerp(wood, Color.White, 0.18f), wood)))) {
                                    val third = maxHeight / 3
                                    for (i in 1..2) Box(Modifier.offset(y = third * i).fillMaxWidth().height(2.dp).background(Color(0x55FFFFFF)))
                                    Column(Modifier.fillMaxSize()) {
                                        for (height in Height.entries) {
                                            val place = Place(part, height)
                                            val lit = over == place || hint.visible && !there && place == goal
                                            Box(Modifier.fillMaxWidth().weight(height.part).onGloballyPositioned { places[place] = it.boundsInRoot() }.background(if (lit) Color(0x99FFC23C) else Color.Transparent)
                                                .answerClick(onPreview = { reader.preview(height.reading) }) { give(place) }.testTag("place-$part-$height"))
                                        }
                                    }
                                    if (there && part == goal.right) Image(pictures.getValue("mezuzah"), null, Modifier.offset(y = maxHeight * 0.14f).fillMaxWidth().height(maxHeight * 0.22f).graphicsLayer { rotationZ = shown }.testTag("mezuzah"))
                                }
                            }
                        }
                    }
                }
            }
            if (!solved) {
                if (!placed) Hand(listOf(0), { true }, 116.dp, 3) { _, modifier ->
                    DragCard("mezuzah-card", theMezuzah, hint.visible, shake.value, places, reader, { over = it }, { give(it) }, {}, modifier) { Image(pictures.getValue("mezuzah"), null, Modifier.fillMaxSize().padding(6.dp)) }
                } else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxWidth().height(116.dp), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
                        for (by in listOf(-15, 15)) Pressable(Modifier.width(150.dp).fillMaxHeight(), if (hint.visible && by < 0) Color(0xFFE79D13) else Color.White, Color(0x33000000), tag = if (by < 0) "turn-left" else "turn-right", onClick = { if (!solved) turn(by)?.let(answer) }) {
                            Image(pictures.getValue("mezuzah"), null, Modifier.fillMaxSize().padding(16.dp).graphicsLayer { rotationZ = by * 2f })
                            Canvas(Modifier.fillMaxSize().padding(16.dp)) { bend(by < 0) }
                        }
                    }
                }
            }
        }
    }
}

/** An arrow that turns to the [left] or to the right. */
private fun DrawScope.bend(left: Boolean) {
    val r = size.height * 0.52f
    val from = if (left) -60f else -120f
    val turn = if (left) -60f else 60f
    drawArc(Color(0xFF2F78C8), from, turn, false, Offset(center.x - r, center.y - r * 0.9f), Size(r * 2, r * 2), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
    val a = (from + turn) * PI.toFloat() / 180
    val tip = Offset(center.x + r * cos(a), center.y + r * 0.1f + r * sin(a))
    val d = if (left) -1 else 1
    val side = 9.dp.toPx()
    drawPath(Path().apply { moveTo(tip.x + d * side, tip.y + side * 0.8f); lineTo(tip.x - d * side * 0.9f, tip.y + side * 0.5f); lineTo(tip.x + d * side * 0.5f, tip.y - side); close() }, Color(0xFF2F78C8))
}

/** Stones outside, or wallpaper inside. */
private fun DrawScope.wall(inside: Boolean, look: Int) {
    if (inside) {
        drawRect(Color(0xFFF7E3C0))
        for (i in 0..14) drawRect(Color(0xFFF1D5A6), Offset(size.width * i / 14 - 4.dp.toPx(), 0f), Size(8.dp.toPx(), size.height))
        drawRect(Color(0xFFB98A5A), Offset(0f, size.height * 0.96f), Size(size.width, size.height * 0.04f))
        return
    }
    drawRect(Color(0xFFCDB48A))
    val high = size.height / 11
    val wide = high * 2
    for (y in 0..10) for (x in -1..(size.width / wide).toInt()) drawRoundRect(if ((x * 7 + y * 3 + look) % 4 == 0) Color(0xFFE6D0A6) else Color(0xFFDDC698), Offset(x * wide + y % 2 * wide / 2 + 2, y * high + 2), Size(wide - 4, high - 4), CornerRadius(8f))
    drawRect(Color(0xFF9A8F80), Offset(0f, size.height * 0.96f), Size(size.width, size.height * 0.04f))
}

/** What is behind the door, with the child who enters. */
@Composable
private fun Doorway(inside: Boolean, pictures: Map<String, ImageBitmap>) = BoxWithConstraints(Modifier.fillMaxSize(), Alignment.BottomCenter) {
    Canvas(Modifier.fillMaxSize()) {
        if (inside) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFE3F6FD))))
            drawRect(Color(0xFF8CC56A), Offset(0f, size.height * 0.66f), Size(size.width, size.height * 0.34f))
            drawPath(Path().apply { moveTo(size.width * 0.36f, size.height * 0.66f); lineTo(size.width * 0.64f, size.height * 0.66f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, Color(0xFFE3CFA4))
        } else {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF0CC), Color(0xFFFFE0A3))))
            drawRect(Color(0xFFC98F5A), Offset(0f, size.height * 0.72f), Size(size.width, size.height * 0.28f))
        }
    }
    if (inside) {
        Image(pictures.getValue("tree_green"), null, Modifier.align(Alignment.TopStart).offset(y = maxHeight * 0.3f).size(maxWidth * 0.42f))
        for (name in listOf("child", "child_happy")) Image(pictures.getValue(name), null, Modifier.height(maxHeight * 0.62f))
    } else {
        Image(pictures.getValue("couch"), null, Modifier.offset(y = -maxHeight * 0.24f).size(maxWidth * 0.75f))
        Image(pictures.getValue("boy_back_0"), null, Modifier.height(maxHeight * 0.6f), contentScale = ContentScale.FillHeight)
    }
}

/** A house from the side. Every room that needs a mezuzah gets one. */
internal class HouseRound(val rooms: List<Room>) : Challenge {
    val needs = rooms.filter { it.needs }
    override val question = houseQuestion
    override val source = "חדר שגרים בו צריך מזוזה בפתח"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = rooms.map { it.reading }
    override val completionReading get() = houseDone
    override val missReading get() = noNeed
    override val varietyKey get() = rooms.sorted().toString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 600.dp
    override val progressValue get() = done.size

    internal var done by mutableStateOf(emptySet<Room>())
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun fix(room: Room): Boolean? {
        if (room in done) return null
        hint.dismiss()
        if (!room.needs) {
            attempt++
            return false
        }
        done = done + room
        return if (done.size == needs.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = rooms.getOrNull(index)?.let(::fix)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(rooms.map { it.picture } + "mezuzah")
        val places = remember { mutableStateMapOf<Room, Rect>() }
        var over by remember { mutableStateOf<Room?>(null) }
        val shake = rememberShake(attempt)
        fun give(room: Room) {
            if (solved) return
            val result = fix(room)
            if (result == null) reader.preview(room.reading)
            result?.let(answer)
        }
        val inside = if (solved) needs.toSet() else done
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            Canvas(Modifier.fillMaxWidth().height(46.dp)) {
                drawPath(Path().apply { moveTo(0f, size.height); lineTo(size.width * 0.14f, 0f); lineTo(size.width * 0.86f, 0f); lineTo(size.width, size.height); close() }, Color(0xFFC4553D))
                for (i in 1..2) drawLine(Color(0xFFA2412C), Offset(size.width * 0.14f * (1 - i / 3f), size.height * i / 3), Offset(size.width * (1 - 0.14f * (1 - i / 3f)), size.height * i / 3), 3.dp.toPx())
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF8A5B36)).padding(6.dp)) {
                val columns = if (maxWidth > 620.dp) if (rooms.size == 4) 4 else 3 else 2
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp)) {
                    for (row in rooms.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(6.dp)) {
                        for (room in row) {
                            val lit = over == room || hint.visible && room.needs && room !in inside
                            Row(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[room] = it.boundsInRoot() }.background(Color(room.color)).border(if (lit) 5.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent)
                                .answerClick(onPreview = { reader.preview(room.reading) }) { give(room) }.testTag("room-$room")) {
                                // The doorpost of the room.
                                Box(Modifier.width(28.dp).fillMaxHeight().background(Color(0xFFB98A5A)), Alignment.TopCenter) {
                                    if (room in inside) Image(pictures.getValue("mezuzah"), null, Modifier.fillMaxHeight(0.55f).padding(top = 14.dp).width(22.dp))
                                }
                                Column(Modifier.weight(1f).fillMaxHeight().padding(6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                                    Image(pictures.getValue(room.picture), null, Modifier.weight(1f, fill = false).sizeIn(maxHeight = 130.dp))
                                    Line(room.reading.text, 17.sp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!solved) Hand(listOf(0), { true }, 100.dp, 3) { _, modifier ->
                DragCard("mezuzah-card", theMezuzah, false, shake.value, places, reader, { over = it }, { give(it) }, {}, modifier) { Image(pictures.getValue("mezuzah"), null, Modifier.fillMaxSize().padding(6.dp)) }
            }
        }
    }
}

/** The two passages are written on the parchment in their order, and then it is rolled from its end to its beginning. */
internal class ScrollRound(random: Random) : Challenge {
    val cards = Passage.entries.shuffled(random)
    override val question = scrollQuestion
    override val source = "שתי פרשיות, ואז גוללים מהסוף להתחלה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading } + rollIt
    override val completionReading get() = rolledUp
    override val missReading get() = if (missed == Passage.VEHAYA) before + Passage.SHEMA.reading else inTefillin
    override val varietyKey get() = "$cards"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = written.size

    internal var written by mutableStateOf(emptyList<Passage>())
        private set
    /** How much of the parchment is rolled. */
    internal var rolled by mutableFloatStateOf(0f)
        private set
    private var missed by mutableStateOf<Passage?>(null)
    private var attempt by mutableIntStateOf(0)
    val full get() = written.size == 2

    internal fun write(passage: Passage): Boolean? {
        if (full || passage in written) return null
        hint.dismiss()
        if (passage.ordinal != written.size) {
            missed = passage
            attempt++
            return false
        }
        written = written + passage
        return null
    }

    internal fun roll(by: Float): Boolean? {
        if (!full || rolled >= 1f) return null
        hint.dismiss()
        rolled = (rolled + by).coerceIn(0f, 1f)
        if (rolled > 0.96f) rolled = 1f
        return if (rolled == 1f) true else null
    }

    override fun onNumber(index: Int): Boolean? = if (full) roll(0.25f) else cards.getOrNull(index)?.let(::write)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("scroll_rolled", "mezuzah"))
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun give(passage: Passage) {
            if (solved) return
            val result = write(passage)
            if (result == null) reader.preview(if (full) rollIt else passage.reading)
            result?.let(answer)
        }
        val lines = if (solved) Passage.entries.take(2) else written
        val part by animateFloatAsState(if (solved) 1f else rolled, tween(120), label = "roll")
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFF7A5233)).border(if (over) 5.dp else 0.dp, if (over) Color(0xFFFFC23C) else Color.Transparent, RoundedCornerShape(24.dp))
                .onGloballyPositioned { places[Unit] = it.boundsInRoot() }.testTag("parchment")
                .teaches("roll", !solved && full, 0.2f to 0.5f, 0.7f to 0.5f)
                .pointerInput(solved, full) { if (!solved && full) detectTapGestures { roll(0.25f)?.let(answer) } }
                .pointerInput(solved, full) { if (!solved && full) detectHorizontalDragGestures { change, by -> change.consume(); roll(by / size.width)?.let(answer) } }, Alignment.Center) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(Modifier.fillMaxSize().padding(22.dp)) {
                        val high = minOf(maxHeight, maxWidth * 0.9f)
                        val top = (maxHeight - high) / 2
                        val sheet = maxWidth
                        val open = maxWidth * (1 - part)
                        Box(Modifier.absoluteOffset(x = maxWidth - open, y = top).size(open, high).clip(RoundedCornerShape(4.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFF6DC), Color(0xFFF0DDB0))))) {
                            Column(Modifier.requiredWidth(sheet).align(Alignment.CenterEnd).fillMaxHeight().padding(18.dp), Arrangement.spacedBy(12.dp)) {
                                for (i in 0..1) Box(Modifier.fillMaxWidth().weight(1f).then(if (i < lines.size) Modifier else Modifier.border(2.dp, Color(0x66A9854E), RoundedCornerShape(12.dp))), Alignment.Center) {
                                    if (i < lines.size) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Line("${lines[i].reading.text}…\u200F", 27.sp, color = Color(0xFF2B2320), lines = 1)
                                        Canvas(Modifier.fillMaxWidth().height(high * 0.2f)) { for (y in 0..3) drawLine(Color(0x553A2F28), Offset(size.width * (if (y == 3) 0.35f else 0f), size.height * (0.15f + y * 0.25f)), Offset(size.width, size.height * (0.15f + y * 0.25f)), 5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 12f, 52f, 12f, 22f, 12f))) }
                                    } else Line("${i + 1}", 26.sp, color = Color(0xFFA9854E), lines = 1)
                                }
                            }
                        }
                        // The roll grows a little as the parchment gets shorter.
                        val roll = high * (0.1f + 0.16f * part)
                        if (part > 0.01f || full && !solved) Image(pictures.getValue(if (solved && part > 0.99f) "mezuzah" else "scroll_rolled"), null,
                            Modifier.absoluteOffset(x = if (solved) (maxWidth - high * 0.4f) / 2 else (maxWidth - open - roll / 2).coerceAtMost(maxWidth - roll), y = top).size(if (solved) high * 0.4f else roll, high), contentScale = if (solved) ContentScale.Fit else ContentScale.FillBounds)
                        if (full && !solved && rolled == 0f) Canvas(Modifier.absoluteOffset(x = roll, y = top + high * 0.42f).size(maxWidth * 0.3f, high * 0.16f)) {
                            val y = size.height / 2
                            drawLine(Color(0xFFE79D13), Offset(0f, y), Offset(size.width * 0.85f, y), 9.dp.toPx(), StrokeCap.Round)
                            drawPath(Path().apply { moveTo(size.width, y); lineTo(size.width * 0.72f, y - size.height * 0.4f); lineTo(size.width * 0.72f, y + size.height * 0.4f); close() }, Color(0xFFE79D13))
                        }
                    }
                }
            }
            if (!solved) {
                if (full) Line(rollIt.text, 24.sp, Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).answerClick(onPreview = { reader.preview(rollIt) }) { reader.preview(rollIt) }.padding(14.dp).testTag("roll-it"), lines = 1)
                else Hand(cards.indices.toList(), { cards[it] !in written }, 72.dp, 2) { i, modifier ->
                    val passage = cards[i]
                    DragCard("passage-$passage", passage.reading, hint.visible && passage.ordinal == written.size, if (missed == passage) shake.value else 0f, places, reader, { over = it != null }, { give(passage) }, { give(passage) }, modifier, words = true) {
                        Box(Modifier.fillMaxSize().padding(6.dp), Alignment.Center) { Line("${passage.reading.text}…", 20.sp) }
                    }
                }
            }
        }
    }
}

/** Plans of doors between two rooms. Whoever enters goes to where the door opens. */
internal class HingeRound(val doors: List<Hinge>) : Challenge {
    override val question = hingeQuestion
    override val source = "היכר ציר: מבט מלמעלה על פתח בין שני חדרים"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = emptyList<Reading>()
    override val completionReading get() = fixed
    override val missReading get() = hingeMiss
    override val varietyKey get() = "$doors"
    override val hint = TimedHint(7000)
    override val minimumHeight = 600.dp
    override val progressValue get() = at

    internal var at by mutableIntStateOf(0)
        private set
    private var attempt by mutableIntStateOf(0)

    /** [right] is the side of the plan that got the mezuzah. */
    internal fun fix(right: Boolean): Boolean? {
        if (at == doors.size) return null
        hint.dismiss()
        if (doors[at].opensUp != right) {
            attempt++
            return false
        }
        at++
        return if (at == doors.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("mezuzah", "boy_back_0", "child", "child_happy"))
        val places = remember { mutableStateMapOf<Boolean, Rect>() }
        var over by remember { mutableStateOf<Boolean?>(null) }
        val shake = rememberShake(attempt)
        fun give(right: Boolean) {
            if (!solved) fix(right)?.let(answer)
        }
        val door = doors[minOf(at, doors.lastIndex)]
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("plan")) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val gap = minOf(maxWidth * 0.36f, maxHeight * 0.34f)
                        val middle = maxHeight / 2
                        Canvas(Modifier.fillMaxSize()) { plan(door, gap.toPx()) }
                        // Whoever enters stands in front of the door that opens away.
                        if (hint.visible || solved) {
                            val boy = gap * 0.9f
                            Box(Modifier.absoluteOffset(x = maxWidth / 2 - boy / 2, y = if (door.opensUp) middle + 24.dp else middle - 24.dp - boy).size(boy), Alignment.Center) {
                                for (name in if (door.opensUp) listOf("boy_back_0") else listOf("child", "child_happy")) Image(pictures.getValue(name), null, Modifier.fillMaxSize())
                            }
                        }
                        for (right in listOf(false, true)) {
                            val side = 86.dp
                            val lit = over == right || hint.visible && door.opensUp == right
                            Box(Modifier.absoluteOffset(x = if (right) maxWidth / 2 + gap / 2 - 6.dp else maxWidth / 2 - gap / 2 + 6.dp - side, y = middle - side / 2).size(side).onGloballyPositioned { places[right] = it.boundsInRoot() }
                                .clip(CircleShape).background(if (lit) Color(0xCCFFC23C) else Color(0x88FFFFFF)).border(3.dp, Color(0xFFE79D13), CircleShape).answerClick(onPreview = { reader.preview(doorpost) }) { give(right) }.testTag("post-$right"), Alignment.Center) {
                                if (solved && door.opensUp == right) Image(pictures.getValue("mezuzah"), null, Modifier.fillMaxSize().padding(8.dp))
                            }
                        }
                    }
                }
            }
            if (!solved) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    for (i in doors.indices) Box(Modifier.weight(1f).height(12.dp).background(if (i < at) Color(0xFF3FA35B) else Color(0x22000000), CircleShape))
                }
                Hand(listOf(0), { true }, 100.dp, 3) { _, modifier ->
                    DragCard("mezuzah-card", theMezuzah, false, shake.value, places, reader, { over = it }, { give(it) }, {}, modifier) { Image(pictures.getValue("mezuzah"), null, Modifier.fillMaxSize().padding(6.dp)) }
                }
            }
        }
    }
}

/** Two rooms from above, their wall, and a door that swings over one of them. */
private fun DrawScope.plan(door: Hinge, gap: Float) {
    val y = size.height / 2
    val thick = 26.dp.toPx()
    for ((i, colors) in listOf(Color(0xFFE9CFA0) to Color(0xFFDDBD86), Color(0xFFCFE3EC) to Color(0xFFBCD6E2)).withIndex()) {
        drawRect(colors.first, Offset(0f, i * y), Size(size.width, y))
        val tile = 46.dp.toPx()
        for (x in 0..(size.width / tile).toInt()) for (r in 0..(y / tile).toInt()) if ((x + r) % 2 == 0) drawRect(colors.second, Offset(x * tile, i * y + r * tile), Size(tile, minOf(tile, y - r * tile)))
    }
    val left = center.x - gap / 2
    for ((from, to) in listOf(0f to left, left + gap to size.width)) drawRect(Color(0xFF6B4A34), Offset(from, y - thick / 2), Size(to - from, thick))
    val hinge = Offset(if (door.hingeRight) left + gap else left, y)
    val up = if (door.opensUp) -1 else 1
    val start = if (door.hingeRight) 180f else 0f
    val sweep = 90f * up * if (door.hingeRight) -1 else 1
    drawArc(Color(0x552F78C8), start, sweep, true, hinge - Offset(gap, gap), Size(gap * 2, gap * 2))
    drawArc(Color(0xFF2F78C8), start, sweep, false, hinge - Offset(gap, gap), Size(gap * 2, gap * 2), style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))))
    drawLine(Color(0xFFB4631F), hinge, hinge + Offset(0f, gap * up), 13.dp.toPx(), StrokeCap.Round)
    drawCircle(Color(0xFF6B4225), 9.dp.toPx(), hinge)
}
