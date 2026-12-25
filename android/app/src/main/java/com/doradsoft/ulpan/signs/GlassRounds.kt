package com.doradsoft.ulpan.signs

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val whichSigns = Reading("בוד|קים סי|מ|נים", "bod|kˈim si|ma|nˈim")
private val onlySlice = Reading("רק נ|תח. ה|דג כ|שר?", "ʁˈak nˈe|taχ ha|dˈaɡ ka|ʃˈeʁ")
private val lookMore = Reading("בוד|קים עוד", "bod|kˈim ʔˈod")
private val allHere = Reading("כל ה|סי|מ|נים כאן", "kˈol ha|si|ma|nˈim kˈan")
private val eaten = Reading("אוכ|לים", "ʔoχ|lˈim")
private val notEaten = Reading("לא אוכ|לים", "lˈo ʔoχ|lˈim")
private val finToo = Reading("יש גם סנ|פיר!", "jˈeʃ ɡˈam sna|pˈiʁ")
private val eggQuestion = Reading("ל|אי|לו בי|צים יש סי|מ|נים?", "le|ʔˈe|lu be|tsˈim jˈeʃ si|ma|nˈim")
private val eggsFound = Reading("מ|צ|אנו!", "ma|tsˈa|nu")
private val sameEnds = Reading("הקצ|וות ש|ווים", "hakts|vˈot ʃa|vˈim")
private val yolkOutside = Reading("ה|חל|מון ב|חוץ", "ha|χel|mˈon ba|χˈuts")
private val green = Color(0xFF5FAE4B)
private val red = Color(0xFFD9544A)

/** The glass goes over the animal and finds its signs, and then the animal is stamped. With [stars] small stars twinkle where a sign waits. */
internal class InspectRound(val creature: Creature, val stars: Boolean = false) : Challenge {
    override val question = if (creature == Creature.SLICE) onlySlice else whichSigns
    override val source = when (creature.home) {
        Home.LAND -> "ויקרא י״א: מפרסת פרסה, שוסעת שסע ומעלת גרה"
        Home.SEA -> "ויקרא י״א: סנפיר וקשקשת"
        Home.SHOP -> "משנה נידה ו׳: כל שיש לו קשקשת יש לו סנפיר"
        Home.YARD -> "חולין ג׳ ו׳, והרמ״א: אוכלים רק עוף שיש עליו מסורת"
    }
    override val autoReadings = listOf(creature.reading)
    override val readings get() = creature.marks.flatMap { listOf(it.sign.reading, it.sign.said(it.present)) }.distinct() + listOf(creature.reading, stamp(true), stamp(false), lookMore, allHere)
    override val completionReading get() = if (creature == Creature.SLICE) finToo else stamp(creature.good)
    override val missReading get() = missed
    override val varietyKey get() = "$creature"
    override val hint = TimedHint(8000)
    override val minimumHeight = 580.dp
    override val progressValue get() = found.size

    internal var found by mutableStateOf(emptySet<Sign>())
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun stamp(good: Boolean) = if (creature.isBird) if (good) eaten else notEaten else if (good) kosher else notKosher

    /** One missing sign is enough to tell, and so are scales, because whatever has scales has a fin. */
    internal val known get() = found.size == creature.marks.size || Sign.SCALE in found || creature.marks.any { it.sign in found && !it.present }

    internal fun find(sign: Sign) {
        hint.dismiss()
        found = found + sign
    }

    internal fun press(good: Boolean): Boolean {
        hint.dismiss()
        if (known && good == creature.good) return true
        missed = when {
            !known -> lookMore
            creature.good -> allHere
            else -> creature.marks.first { it.sign in found && !it.present }.let { it.sign.no }
        }
        attempt++
        return false
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf(creature.picture, "scroll_rolled") + creature.marks.map { it.closeup })
        val picture = pictures.getValue(creature.picture)
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        // The middle of the glass, in parts of the scene.
        var glass by remember { mutableStateOf(Offset(0.22f, 0.2f)) }
        var near by remember { mutableStateOf<Mark?>(null) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        val pop = remember { Animatable(1f) }
        LaunchedEffect(near) {
            if (near != null) {
                pop.snapTo(0.4f)
                pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f))
            }
        }
        val scroll = creature.marks.any { it.sign == Sign.TRADITION }
        fun frame(size: Size): Rect {
            val part = minOf(size.width * 0.88f / (picture.width * if (scroll) 1.4f else 1f), size.height * 0.82f / picture.height)
            val drawn = Size(picture.width * part, picture.height * part)
            return Rect(Offset((size.width - drawn.width * if (scroll) 1.4f else 1f) / 2, (size.height - drawn.height) / 2 + size.height * 0.04f), drawn)
        }
        fun at(mark: Mark, frame: Rect) = Offset(frame.left + frame.width * mark.x, frame.top + frame.height * mark.y)
        fun move(to: Offset, size: Size) {
            glass = Offset((to.x / size.width).coerceIn(0f, 1f), (to.y / size.height).coerceIn(0f, 1f))
            val frame = frame(size)
            val here = creature.marks.minBy { (at(it, frame) - to).getDistanceSquared() }.takeIf { (at(it, frame) - to).getDistance() < maxOf(frame.width, frame.height) * REACH }
            if (here != null && here != near) {
                find(here.sign)
                reader.preview(here.sign.said(here.present))
            }
            near = here
        }
        fun act(good: Boolean) {
            if (!solved) answer(press(good))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { places[Unit] = it.boundsInRoot() }.clip(RoundedCornerShape(24.dp))) {
                    Glass(glass, !solved, { to, size -> move(to, size) }, Modifier.fillMaxSize().testTag("glass").semantics { contentDescription = creature.reading.text }, scene = {
                        backdrop(creature.home) { clock.floatValue }
                        val frame = frame(size)
                        put(picture, frame)
                        if (scroll) {
                            val side = frame.width * 0.32f
                            put(pictures.getValue("scroll_rolled"), Rect(at(creature.marks.last(), frame) - Offset(side / 2, side / 2), Size(side, side)))
                        }
                        for (mark in creature.marks) {
                            val middle = at(mark, frame)
                            if (mark.sign in found) verdict(middle, 13.dp.toPx(), mark.present)
                            else if (hint.visible && !solved) drawCircle(Color(0xFFFFC23C), (22 + 5 * sin(clock.floatValue * 5)).dp.toPx(), middle, style = Stroke(5.dp.toPx()))
                            else if (stars && !solved) star(middle, (11 + 3 * sin(clock.floatValue * 4 + mark.x * 9)).dp.toPx(), 0.75f + 0.25f * sin(clock.floatValue * 4 + mark.x * 9))
                        }
                    }) { middle, radius ->
                        near?.let { mark ->
                            drawCircle(Color.White, radius, middle)
                            val half = radius * pop.value
                            put(pictures.getValue(mark.closeup), Rect(middle - Offset(half, half), Size(half * 2, half * 2)))
                        }
                        near != null
                    }
                    Line(creature.reading.text, 20.sp, Modifier.align(Alignment.TopEnd).padding(10.dp).background(Color.White, RoundedCornerShape(12.dp)).answerClick(onPreview = { reader.preview(creature.reading) }) { reader.preview(creature.reading) }.padding(horizontal = 12.dp, vertical = 5.dp), lines = 1)
                    if (over && !solved) Box(Modifier.fillMaxSize().background(Color(0x55FFC23C)))
                    if (solved) {
                        val fall = remember { Animatable(2.4f) }
                        LaunchedEffect(Unit) { fall.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
                        Mark(creature.good, 46, Modifier.align(Alignment.Center).graphicsLayer {
                            scaleX = fall.value
                            scaleY = fall.value
                            rotationZ = -12f
                        }.background(Color(0xCCFFFFFF), RoundedCornerShape(14.dp)))
                    }
                }
                for (row in creature.marks.chunked(if (creature.marks.size > 3) 3 else 2)) Row(Modifier.fillMaxWidth().height(50.dp), Arrangement.spacedBy(8.dp)) {
                    for (mark in row.reversed()) {
                        val seen = mark.sign in found
                        val said = if (seen) mark.sign.said(mark.present) else mark.sign.reading
                        Row(Modifier.weight(1f).fillMaxHeight().background(Color.White, RoundedCornerShape(16.dp)).answerClick(onPreview = { reader.preview(said) }) { reader.preview(said) }.padding(horizontal = 8.dp).testTag("sign-${mark.sign}"), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                            Line(mark.sign.reading.text, 16.sp, Modifier.weight(1f, false))
                            Canvas(Modifier.size(30.dp)) {
                                if (seen) verdict(center, size.minDimension / 2, mark.present) else drawCircle(Color(0xFFCFC6B2), size.minDimension / 2 - 2.dp.toPx(), style = Stroke(3.dp.toPx()))
                            }
                        }
                    }
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(84.dp).zIndex(1f), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                    for (good in listOf(false, true)) DragCard("stamp-$good", stamp(good), hint.visible && known && good == creature.good, if (missed != null) shake.value else 0f, places, reader, { over = it != null }, { act(good) }, { act(good) }, Modifier.weight(1f, false).widthIn(max = 260.dp).fillMaxSize()) {
                        Mark(good, 26, Modifier.graphicsLayer { rotationZ = -5f })
                    }
                }
            }
        }
    }

    /** What the rubber stamp leaves. */
    @Composable
    private fun Mark(good: Boolean, size: Int, modifier: Modifier) = Line(stamp(good).text, size.sp, modifier.border(4.dp, if (good) green else red, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 6.dp), if (good) green else red, 1)

    companion object {
        /** How near the glass has to come, as a part of the picture. */
        const val REACH = 0.13f
    }
}

/** A board that is looked at through a glass, which follows the finger. [through] draws what is special under it, or tells that the scene is only larger there. */
@Composable
private fun Glass(at: Offset, enabled: Boolean, onMove: (Offset, Size) -> Unit, modifier: Modifier, scene: DrawScope.() -> Unit, content: @Composable BoxScope.() -> Unit = {}, through: DrawScope.(Offset, Float) -> Boolean) {
    val move by rememberUpdatedState(onMove)
    val teacher = LocalTeacher.current
    var corner by remember { mutableStateOf(Offset.Zero) }
    // At first the glass moves by itself with a hand, and comes back.
    Box(modifier.onGloballyPositioned { corner = it.positionInRoot() }.teaches("glass", enabled) { size ->
        val from = Offset(size.width * at.x, size.height * at.y)
        listOf(from, Offset(size.width * 0.5f, size.height * 0.36f), Offset(size.width * (0.5f + (0.5f - at.x) * 0.6f), size.height * 0.6f), Offset(size.width * 0.5f, size.height * 0.36f), from)
    }.pointerInput(enabled) {
        if (enabled) detectTapGestures { move(it, Size(size.width.toFloat(), size.height.toFloat())) }
    }.pointerInput(enabled) {
        if (enabled) detectDragGestures(onDragStart = { move(it, Size(size.width.toFloat(), size.height.toFloat())) }) { change, _ ->
            change.consume()
            move(change.position, Size(size.width.toFloat(), size.height.toFloat()))
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            scene()
            if (enabled) {
                val radius = (size.minDimension * 0.2f).coerceIn(56.dp.toPx(), 110.dp.toPx())
                val middle = teacher?.finger("glass")?.minus(corner) ?: Offset(at.x * size.width, at.y * size.height)
                drawLine(Color(0xFF8A5A34), middle + Offset(radius * 0.7f, radius * 0.7f), middle + Offset(radius * 1.45f, radius * 1.45f), radius * 0.24f, StrokeCap.Round)
                clipPath(Path().apply { addOval(Rect(middle, radius)) }) {
                    if (!through(middle, radius)) scale(1.6f, middle) { scene() }
                }
                drawArc(Color(0x88FFFFFF), 200f, 60f, false, middle - Offset(radius * 0.8f, radius * 0.8f), Size(radius * 1.6f, radius * 1.6f), style = Stroke(radius * 0.07f, cap = StrokeCap.Round))
                drawCircle(Color(0xFF3F4757), radius, middle, style = Stroke(radius * 0.12f))
            }
        }
        content()
    }
}

private fun DrawScope.put(picture: ImageBitmap, frame: Rect) =
    drawImage(picture, dstOffset = IntOffset(frame.left.roundToInt(), frame.top.roundToInt()), dstSize = IntSize(frame.width.roundToInt(), frame.height.roundToInt()))

private fun DrawScope.star(middle: Offset, radius: Float, alpha: Float) {
    val star = Path().apply {
        for (i in 0..9) {
            val angle = (i * 36 - 90) * PI.toFloat() / 180
            val at = middle + Offset(cos(angle), sin(angle)) * (radius * if (i % 2 == 0) 1f else 0.48f)
            if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
        }
        close()
    }
    drawPath(star, Color(0xFFB57A00), alpha, Stroke(radius * 0.35f, join = StrokeJoin.Round))
    drawPath(star, Color(0xFFFFE27A), alpha)
}

/** A green V or a red X. */
private fun DrawScope.verdict(middle: Offset, radius: Float, good: Boolean) {
    drawCircle(Color.White, radius * 1.15f, middle)
    drawCircle(if (good) green else red, radius, middle)
    fun line(vararg points: Pair<Float, Float>) = drawPath(Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(middle.x + x * radius, middle.y + y * radius) else lineTo(middle.x + x * radius, middle.y + y * radius) }
    }, Color.White, style = Stroke(radius * 0.26f, cap = StrokeCap.Round))
    if (good) line(-0.45f to 0.05f, -0.12f to 0.38f, 0.48f to -0.32f) else {
        line(-0.36f to -0.36f, 0.36f to 0.36f)
        line(0.36f to -0.36f, -0.36f to 0.36f)
    }
}

private fun DrawScope.backdrop(home: Home, clock: () -> Float) {
    val floor = size.height * 0.74f
    when (home) {
        Home.LAND, Home.YARD -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF9FDCF7), Color(0xFFE8F8FE))))
            drawOval(Color(0xFFB4DB94), Offset(-size.width * 0.2f, floor - size.height * 0.14f), Size(size.width * 0.8f, size.height * 0.5f))
            drawOval(Color(0xFFA3D181), Offset(size.width * 0.4f, floor - size.height * 0.1f), Size(size.width * 0.9f, size.height * 0.5f))
            drawRect(Color(0xFF8CC66B), Offset(0f, floor), Size(size.width, size.height - floor))
            if (home == Home.YARD) for (i in 0..14) drawRoundRect(Color(0xFFE8CFA6), Offset(size.width * i / 14f - 5.dp.toPx(), floor - size.height * 0.16f), Size(10.dp.toPx(), size.height * 0.2f), CornerRadius(5.dp.toPx()))
            if (home == Home.YARD) drawRect(Color(0xFFD8B984), Offset(0f, floor - size.height * 0.09f), Size(size.width, 8.dp.toPx()))
        }
        Home.SEA -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF8AD4F0), Color(0xFF3E8FC4))))
            drawOval(Color(0xFFEBD9A8), Offset(-size.width * 0.1f, size.height * 0.88f), Size(size.width * 1.2f, size.height * 0.4f))
            for (i in 0..8) {
                val up = (clock() * 0.07f + i * 0.37f) % 1f
                drawCircle(Color(0x66FFFFFF), (4 + i % 3 * 3).dp.toPx(), Offset(size.width * ((i * 0.23f + 0.06f) % 1f), size.height * (1 - up)))
            }
        }
        Home.SHOP -> {
            drawRect(Color(0xFFE3F1F6))
            for (x in 0..7) for (y in 0..5) if ((x + y) % 2 == 0) drawRect(Color(0xFFD3E7EF), Offset(size.width * x / 8f, floor * y / 6f), Size(size.width / 8f, floor / 6f))
            drawRect(Color(0xFFB98A5E), Offset(0f, floor), Size(size.width, size.height - floor))
            drawRect(Color(0xFF9C6F45), Offset(0f, floor), Size(size.width, 8.dp.toPx()))
        }
    }
}

/** An egg, how it looks and what it has inside. */
internal enum class Egg(val picture: String, val fault: Reading?) {
    GOOD("egg_good", null), ROUND("egg_round", sameEnds), SHARP("egg_sharp", sameEnds), SWAPPED("egg_swapped", yolkOutside);
}

/** The glass shows the inside of eggs. The ones with both signs go to the basket. */
internal class EggRound(val eggs: List<Egg>) : Challenge {
    override val question get() = eggQuestion
    override val source = "קצה חד וקצה עגול, וחלמון בפנים. צריך גם לדעת מאיזה עוף, יו״ד פ״ו"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(sameEnds, yolkOutside)
    override val completionReading get() = eggsFound
    override val missReading get() = missed?.let { eggs[it].fault }
    override val varietyKey get() = "$eggs"
    override val hint = TimedHint(8000)
    override val minimumHeight = 560.dp
    override val progressValue get() = taken.size

    internal var taken by mutableStateOf(emptyList<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun take(index: Int): Boolean? {
        if (index in taken) return null
        hint.dismiss()
        if (eggs[index].fault != null) {
            missed = index
            attempt++
            return false
        }
        taken = taken + index
        return if (taken.size == eggs.count { it == Egg.GOOD }) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(Egg.entries.flatMap { listOf(it.picture, "${it.picture}_in") })
        var glass by remember { mutableStateOf(Offset(0.8f, 0.5f)) }
        val shake = rememberShake(attempt)
        val moved = if (solved) eggs.indices.filter { eggs[it] == Egg.GOOD } else taken
        fun DrawScope.eggs(open: Boolean) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE9C2), Color(0xFFF6CE8E))))
            for (i in eggs.indices) if (i !in moved) {
                val cell = Size(size.width / 3, size.height / 2)
                val high = minOf(cell.height * 0.78f, cell.width * 0.9f)
                val middle = Offset(cell.width * (2 - i % 3 + 0.5f), cell.height * (i / 3 + 0.5f)) + Offset(if (missed == i) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f, 0f)
                drawOval(Color(0x33000000), middle + Offset(-high * 0.32f, high * 0.4f), Size(high * 0.64f, high * 0.14f))
                if (hint.visible && !solved && eggs[i] == Egg.GOOD) drawCircle(Color(0x99FFC23C), high * 0.6f, middle)
                put(pictures.getValue(eggs[i].picture + if (open) "_in" else ""), Rect(middle - Offset(high * 5 / 12, high / 2), Size(high * 5 / 6, high)))
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
                    Glass(glass, !solved, { to, size ->
                        hint.dismiss()
                        glass = Offset((to.x / size.width).coerceIn(0f, 1f), (to.y / size.height).coerceIn(0f, 1f))
                    }, Modifier.fillMaxSize().testTag("glass"), scene = { eggs(open = false) }, content = {
                        // Under the finger there is an egg to tap, and a longer way moves the glass.
                        if (!solved) Column(Modifier.fillMaxSize()) {
                            for (row in eggs.indices.chunked(3)) Row(Modifier.fillMaxWidth().weight(1f)) {
                                for (i in row.reversed()) Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) {
                                    Box(Modifier.fillMaxSize(0.62f).answerClick(enabled = i !in taken, onPreview = {}) { take(i)?.let(answer) }.testTag("egg-$i").semantics { contentDescription = "${i + 1}" })
                                }
                            }
                        }
                    }) { middle, _ ->
                        scale(1.15f, middle) { eggs(open = true) }
                        true
                    }
                }
                Row(Modifier.fillMaxWidth().height(110.dp).background(Color.White, RoundedCornerShape(24.dp)).padding(8.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    for (i in 0 until eggs.count { it == Egg.GOOD }) Box(Modifier.size(70.dp, 84.dp).background(Color(0xFFF1E6D0), RoundedCornerShape(35.dp)), Alignment.Center) {
                        if (i < moved.size) Image(pictures.getValue("egg_good"), null, Modifier.fillMaxSize().padding(4.dp))
                    }
                }
            }
        }
    }

    companion object {
        fun deal(random: Random): EggRound {
            val good = 2 + random.nextInt(2)
            return EggRound((List(good) { Egg.GOOD } + listOf(Egg.ROUND, Egg.SHARP, Egg.SWAPPED, Egg.SWAPPED).take(6 - good)).shuffled(random))
        }
    }
}
