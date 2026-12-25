package com.doradsoft.ulpan.hanukkiah

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val lightQuestion = Reading("מד|לי|קים נ|רות!", "mad|li|kˈim ne|ʁˈot")
private val tooMany = Reading("יו|תר מ|דיי", "jo|tˈeʁ mi|dˈaj")
private val missing = Reading("ח|סר נר", "χa|sˈeʁ nˈeʁ")
private val fromSide = Reading("מת|חי|לים מ|ה|צד", "mat|χi|lˈim me|ha|tsˈad")
private val fromNew = Reading("מת|חי|לים מ|ה|נר ה|ח|דש", "mat|χi|lˈim me|ha|nˈeʁ ha|χa|dˈaʃ")
private val withShamash = Reading("מד|לי|קים עם ה|ש|מש", "mad|li|kˈim ʔˈim ha|ʃa|mˈaʃ")
private val shamash = Reading("ש|מש", "ʃa|mˈaʃ")
private val candle = Reading("נר", "nˈeʁ")
private val happyHanukkah = Reading("חג ח|נו|כה ש|מ|ח!", "χˈaɡ χa|nu|kˈa sa|mˈe|aχ")
private val whichWords = Reading("אי|זו ב|ר|כה עכ|שיו?", "ʔˈej|zo be|ʁa|χˈa ʔaχ|ʃˈav")
private val firstNight = Reading("רק ב|לי|לה ה|רא|שון", "ʁˈak ba|lˈaj|la ha|ʁi|ʃˈon")
private val before = Reading("קו|דם", "kˈo|dem")
private val forgeQuestion = Reading("תק|נו את ה|ח|נו|כי|יה", "tak|nˈu ʔˈet ha|χa|nu|ki|jˈa")
private val forged = Reading("שמו|נה ב|שו|רה א|חת!", "ʃmo|nˈa be|ʃu|ʁˈa ʔa|χˈat")

/** Where the parts of a hanukkiah are in a space: nine cups, one line of [top], and the shamash above it. The slots go from the left. */
private class Shape(val area: Size, step: Float) {
    val slot = minOf(area.width * 0.96f / 9, area.height * 0.115f, 74 * step)
    val top = area.height * 0.5f
    val rise = slot * 0.8f
    val tall = slot * 1.05f
    fun x(slotIndex: Int) = area.width / 2 + (slotIndex - 4) * slot
}

/** The slot of a candle, when the first candle is the rightmost and the shamash is in the middle. */
private fun slotOf(candle: Int) = if (candle < 4) 8 - candle else 7 - candle

private val waxes = listOf(Color(0xFFE5432F), Color(0xFF2F78C8), Color(0xFFF7F3E6), Color(0xFF5E9F46))

internal fun DrawScope.flame(at: Offset, size: Float, clock: Float) {
    val sway = sin(clock * 5 + at.x) * size * 0.06f
    drawCircle(Brush.radialGradient(listOf(Color(0x88FFD36B), Color(0x00FFD36B)), at - Offset(0f, size * 0.5f), size * 1.5f), size * 1.5f, at - Offset(0f, size * 0.5f))
    for ((part, color) in listOf(1f to Color(0xFFFFA726), 0.58f to Color(0xFFFFF3B0))) drawPath(Path().apply {
        val h = size * part
        moveTo(at.x + sway, at.y - h)
        quadraticTo(at.x + h * 0.42f, at.y - h * 0.32f, at.x, at.y)
        quadraticTo(at.x - h * 0.42f, at.y - h * 0.32f, at.x + sway, at.y - h)
    }, color)
}

private fun DrawScope.wax(at: Offset, shape: Shape, color: Color) = drawRoundRect(color, Offset(at.x - shape.slot * 0.17f, at.y - shape.tall), Size(shape.slot * 0.34f, shape.tall), CornerRadius(shape.slot * 0.06f))

/** The gold body. [lift] is how much higher than the line the cup of every slot is. */
private fun DrawScope.body(shape: Shape, lift: (Int) -> Float) {
    val gold = Color(0xFFE0A62E)
    val dark = Color(0xFFA9700F)
    val foot = minOf(size.height * 0.97f, shape.top + shape.slot * 5f)
    for ((width, color) in listOf(0.3f to dark, 0.18f to gold)) {
        for (arm in 1..4) {
            val x = arm * shape.slot
            for (side in listOf(-1, 1)) drawPath(Path().apply {
                moveTo(size.width / 2 + side * x, shape.top + shape.slot * 0.2f - lift(4 + side * arm))
                lineTo(size.width / 2 + side * x, shape.top + shape.slot * 0.3f)
                quadraticTo(size.width / 2 + side * x, shape.top + shape.slot * (0.5f + arm * 0.85f), size.width / 2, shape.top + shape.slot * (0.5f + arm * 0.85f))
            }, color, style = Stroke(shape.slot * width))
        }
        drawLine(color, Offset(size.width / 2, shape.top + shape.slot * 0.2f - lift(4)), Offset(size.width / 2, foot), shape.slot * (width + 0.08f))
    }
    drawArc(gold, 180f, 180f, true, Offset(size.width / 2 - shape.slot * 1.7f, foot - shape.slot * 0.6f), Size(shape.slot * 3.4f, shape.slot * 1.2f))
    drawRoundRect(dark, Offset(size.width / 2 - shape.slot * 1.9f, foot - shape.slot * 0.08f), Size(shape.slot * 3.8f, shape.slot * 0.22f), CornerRadius(shape.slot * 0.1f))
    for (slot in 0..8) {
        val at = Offset(shape.x(slot), shape.top - lift(slot))
        drawPath(Path().apply {
            moveTo(at.x - shape.slot * 0.32f, at.y)
            lineTo(at.x + shape.slot * 0.32f, at.y)
            lineTo(at.x + shape.slot * 0.2f, at.y + shape.slot * 0.34f)
            lineTo(at.x - shape.slot * 0.2f, at.y + shape.slot * 0.34f)
            close()
        }, if (slot == 4) Color(0xFFC98A1C) else gold)
    }
}

/** A window to the street at night. Its houses light up, and people stop to look as [light] grows. */
@Composable
private fun Street(light: Float, pictures: Map<String, ImageBitmap>, clock: FloatState) = BoxWithConstraints(Modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1538), Color(0xFF35407E))))
        for (i in 0..16) drawCircle(Color.White, (1.3f + i % 3 * 0.6f).dp.toPx(), Offset(size.width * (i * 37 % 100) / 100f, size.height * (4 + i * 23 % 30) / 100f), 0.5f + 0.4f * sin(clock.floatValue * 1.5f + i))
        // The moon of the end of Kislev is a thin crescent.
        val moon = Offset(size.width * 0.86f, size.height * 0.1f)
        val r = size.height * 0.035f
        drawPath(Path.combine(PathOperation.Difference, Path().apply { addOval(Rect(moon, r)) }, Path().apply { addOval(Rect(moon - Offset(r * 0.5f, 0f), r)) }), Color(0xFFFFF3C4))
        val ground = size.height * 0.8f
        val house = size.width / 5
        for (i in 0..4) {
            val top = ground - size.height * (0.3f + (i * 3 % 4) * 0.055f)
            drawRect(Color(0xFF1D2550), Offset(i * house, top), Size(house * 0.94f, ground - top))
            for (row in 0..2) for (column in 0..1) drawRect(if (light * 8 > (i * 5 + row * 3 + column) % 9) Color(0xFFFFCB62) else Color(0xFF10173A), Offset(i * house + house * (0.16f + column * 0.4f), top + size.height * (0.035f + row * 0.075f)), Size(house * 0.22f, size.height * 0.042f))
        }
        drawRect(Color(0xFF6E6A86), Offset(0f, ground), Size(size.width, size.height - ground))
    }
    val crowd = listOf("family" to 0.04f, "child" to 0.8f, "sheep" to 0f)
    for ((i, one) in crowd.take(2).withIndex()) {
        val come by animateFloatAsState(if (light > i * 0.5f) 1f else 0f, tween(1100), label = "crowd")
        val high = maxHeight * 0.3f
        if (come > 0) Box(Modifier.offset(x = if (i == 0) (maxWidth * 0.02f + high) * come - high else maxWidth - (maxWidth * 0.02f + high * 0.8f) * come, y = maxHeight * 0.58f).height(high)) {
            Image(pictures.getValue(one.first), null, Modifier.fillMaxHeight())
            if (i == 1) Image(pictures.getValue("child_happy"), null, Modifier.fillMaxHeight())
        }
    }
}

/**
 * The night's candles are put in, in any order, in the cups of one side. The shamash is taken, and it lights them from the new one on, which is
 * the innermost: או״ח תרע״ו ה׳ puts them in on the right and lights to the right, and the לבוש and the ט״ז there put them in on the left and light to the left. The player
 * chooses by the side, and is the one who counts: the shamash is taken only when there are enough. Without [ordered] a candle goes to its place by
 * itself. With [bless] the blessings come first.
 */
internal class LightRound(val night: Int, val ordered: Boolean, val bless: Boolean) : Challenge {
    override val question get() = if (blessing) whichWords else lightQuestion
    override val source = if (ordered) "מתחילים להדליק מהנר החדש. מניחים מימין, ויש שמניחים משמאל" else "בכל לילה מוסיפים נר"
    override val autoReadings get() = listOf(nights[night - 1])
    override val readings get() = listOf(nights[night - 1], candle, shamash, tooMany, missing, withShamash, fromNew, fromSide) + if (bless) Blessing.entries.map { it.reading } + firstNight else emptyList()
    override val completionReading get() = happyHanukkah
    override val missReading get() = missed
    override val varietyKey get() = "$night"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed + lit + said + if (held) 1 else 0

    /** The cups that have a candle and the ones that burn, where 0 is the rightmost cup. */
    internal var cups by mutableStateOf(emptyList<Int>())
        private set
    internal var burning by mutableStateOf(emptyList<Int>())
        private set
    internal val placed get() = cups.size
    internal val lit get() = burning.size

    /** The two customs, each as the order of lighting. On the eighth night both have the same cups. */
    private val customs = listOf((night - 1 downTo 0).toList(), (8 - night..7).toList())
    /** What the player did fits these. */
    private val open get() = customs.filter { it.containsAll(cups) && it.take(lit) == burning }
    /** All the cups of the night, for the side that the player chose. */
    internal val row get() = (open.firstOrNull() ?: customs[0])
    internal var said by mutableIntStateOf(0)
        private set
    internal var held by mutableStateOf(false)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)
    private val toSay = if (night == 1) 3 else 2
    internal val blessing get() = held && bless && said < toSay

    private fun miss(why: Reading): Boolean {
        missed = why
        attempt++
        return false
    }

    /** Puts a candle in a cup, where 0 is the rightmost. */
    internal fun place(at: Int): Boolean? {
        if (held || ordered && at in cups) return null
        hint.dismiss()
        if (placed == night) return miss(tooMany)
        if (ordered && customs.none { it.containsAll(cups + at) }) return miss(fromSide)
        cups = cups + if (ordered) at else placed
        return null
    }

    internal fun take(): Boolean? {
        if (held) return null
        hint.dismiss()
        if (placed < night) return miss(missing)
        held = true
        return null
    }

    internal fun say(words: Blessing): Boolean? {
        if (!blessing || words.ordinal < said) return null
        hint.dismiss()
        if (words == Blessing.TIME && night > 1) return miss(firstNight)
        if (words.ordinal != said) return miss(before + Blessing.entries[said].reading)
        said++
        return null
    }

    /** Lights the candle in a cup, from the newest one on. */
    internal fun light(at: Int): Boolean? {
        if (at !in cups || at in burning || blessing) return null
        hint.dismiss()
        if (!held) return if (placed < night) null else miss(withShamash)
        if (ordered && open.none { it[lit] == at }) return miss(fromNew)
        burning = burning + at
        return if (lit == night) true else null
    }

    override fun onNumber(index: Int): Boolean? = if (blessing) Blessing.entries.getOrNull(index)?.let(::say) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("family", "child", "child_happy"))
        val clock = rememberSceneClock()
        val places = remember { mutableStateMapOf<Int, Rect>() }
        val shake = rememberShake(attempt)
        val step = LocalDensity.current.density
        var over by remember { mutableStateOf<Int?>(null) }
        var finger by remember { mutableStateOf<Offset?>(null) }
        val full = if (solved && lit < night) row else cups
        val fires = if (solved) full else burning
        val glow by animateFloatAsState(fires.size / 8f, tween(900), label = "glow")
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(nights[night - 1]) }) { reader.preview(nights[night - 1]) }.padding(horizontal = 14.dp, vertical = 5.dp).testTag("night"),
                Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Line(nights[night - 1].text, 22.sp, color = Color.White, lines = 1)
                Box(Modifier.size(38.dp).background(Color(0xFFFFD35A), CircleShape), Alignment.Center) { Line("$night", 24.sp, lines = 1) }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).border(8.dp, Color(0xFF8A5B36), RoundedCornerShape(24.dp)).testTag("window")) {
                    val shape = Shape(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), step)
                    val home = Offset(shape.x(4), shape.top - shape.rise)
                    Street(glow, pictures, clock)
                    fun near(point: Offset): Int? = (0..7).firstOrNull { abs(shape.x(slotOf(it)) - point.x) < shape.slot * 0.5f && point.y in shape.top - shape.tall * 2.4f..shape.top + shape.slot }
                    // The gesture is around the cups, which take the taps.
                    Box(Modifier.fillMaxSize().pointerInput(shape.slot, shape.top) {
                        var last: Int? = null
                        var carrying = false
                        detectDragGestures(onDragStart = { at ->
                            last = null
                            if (!solved && abs(at.x - home.x) < shape.slot * 0.6f && at.y < shape.top) act(take())
                            carrying = held && !blessing && !solved
                            if (carrying) finger = at
                        }, onDragCancel = { finger = null }, onDragEnd = { finger = null }) { change, _ ->
                            change.consume()
                            if (!carrying || solved) return@detectDragGestures
                            finger = change.position
                            val now = near(change.position)
                            if (now != null && now != last) light(now)?.let {
                                // One mistake is enough until the shamash is taken again.
                                carrying = false
                                finger = null
                                act(it)
                            }
                            last = now
                        }
                    }) {
                        Canvas(Modifier.fillMaxSize().graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }) {
                            body(shape) { if (it == 4) shape.rise else 0f }
                            val next = when {
                                solved || !hint.visible -> null
                                !held && placed < night -> row.reversed().first { it !in cups }
                                held && !blessing -> row[lit]
                                else -> null
                            }
                            for (at in listOfNotNull(next, over)) drawCircle(Color(0xAAFFC23C), shape.slot * 0.5f, Offset(shape.x(slotOf(at)), shape.top - shape.slot * 0.3f))
                            for (i in full) {
                                val at = Offset(shape.x(slotOf(i)), shape.top)
                                wax(at, shape, waxes[i % 4])
                                if (i in fires) flame(at - Offset(0f, shape.tall), shape.slot * 0.85f, clock.floatValue)
                            }
                            // The shamash burns in its place, floats when it is taken, and follows the finger.
                            val at = finger?.let { it + Offset(0f, shape.tall * 0.4f) } ?: if (held && !solved) home - Offset(0f, shape.slot * (0.35f + 0.08f * sin(clock.floatValue * 3))) else home
                            if (hint.visible && !solved && !held && placed == night) drawCircle(Color(0xAAFFC23C), shape.slot * 0.8f, at - Offset(0f, shape.tall * 0.6f))
                            wax(at, shape, Color.White)
                            flame(at - Offset(0f, shape.tall), shape.slot * 0.95f, clock.floatValue)
                        }
                        if (!solved) {
                            val slot = with(LocalDensity.current) { shape.slot.toDp() }
                            val top = with(LocalDensity.current) { shape.top.toDp() }
                            val whole = with(LocalDensity.current) { shape.area.width.toDp() }
                            for (i in 0..7) Box(Modifier.offset(x = whole / 2 + slot * (slotOf(i) - 4.5f), y = top - slot * 2).size(slot, slot * 3).onGloballyPositioned { places[i] = it.boundsInRoot() }
                                .answerClick(onPreview = { reader.preview(candle) }) { if (held || i in cups) act(light(i)) else act(place(i)) }.testTag("cup-$i"))
                            Box(Modifier.offset(x = whole / 2 - slot / 2, y = top - slot * 3.2f).size(slot, slot * 3.2f).answerClick(onPreview = { reader.preview(shamash) }) { if (!held) act(take()) else reader.preview(shamash) }.testTag("shamash"))
                        }
                    }
                }
            }
            if (!solved) {
                if (blessing) Hand(Blessing.entries.map { it.ordinal }, { it >= said }, 72.dp, 3) { i, modifier ->
                    val words = Blessing.entries[i]
                    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).border(if (hint.visible && i == said) 5.dp else 2.dp, if (hint.visible && i == said) Color(0xFFE79D13) else Color(0xFFDFD5BF), RoundedCornerShape(16.dp))
                        .answerClick(onPreview = { reader.preview(words.reading) }) { act(say(words)) }.testTag("words-$words"), Alignment.Center) { Line(words.reading.text, 19.sp) }
                } else if (!held) Hand(listOf(0), { true }, 104.dp, 3) { _, modifier ->
                    DragCard("candle-card", candle, false, 0f, places, reader, { over = it }, { act(place(it)) }, { if (ordered) reader.preview(candle) else act(place(placed)) }, modifier) {
                        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                            for (i in 0..3) drawRoundRect(waxes[(placed + i) % 4], Offset(size.width * (0.2f + i * 0.17f), size.height * 0.15f), Size(size.width * 0.11f, size.height * 0.75f), CornerRadius(4.dp.toPx()))
                        }
                    }
                } else Box(Modifier.fillMaxWidth().height(20.dp))
            }
        }
    }
}

/** A hanukkiah whose arms are pulled up and down until its eight cups are in one line, and the shamash is above them. It is done by itself. */
internal class ForgeRound(start: List<Int>) : Challenge {
    override val question = forgeQuestion
    override val source = "שמונה נרות בשורה ישרה ובגובה שווה, והשמש ניכר"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(shamash)
    override val completionReading get() = forged
    override val varietyKey = "$start"
    override val hint = TimedHint(6000)
    override val minimumHeight = 520.dp
    override val progressValue get() = heights.count { it == LINE }

    /** The heights of the nine cups from the left, with the shamash in the middle. */
    internal var heights by mutableStateOf(start)
        private set

    internal fun kosher() = heights.filterIndexed { i, _ -> i != 4 }.distinct().size == 1 && heights[4] > heights[0]

    internal fun move(slot: Int, height: Int) {
        hint.dismiss()
        heights = heights.toMutableList().also { it[slot] = height.coerceIn(0, TOP) }
    }

    /** Looks at the row when the finger is lifted. */
    internal fun rest(): Boolean? = if (kosher()) true else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val density = LocalDensity.current
        val shown = heights.map { animateFloatAsState(it.toFloat(), tween(140), label = "arm").value }
        val fire by animateFloatAsState(if (solved) 1f else 0f, tween(700), label = "fire")
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF4A3A5E), Color(0xFF8C5A4A)))).testTag("forge")) {
                val shape = Shape(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()), density.density)
                val unit = shape.slot * 0.55f
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFF5A3A22), Offset(0f, size.height * 0.93f), Size(size.width, size.height * 0.07f))
                    // A stretched string shows the line of the smith.
                    if (hint.visible && !solved) {
                        val y = shape.top - unit * heights.filterIndexed { i, _ -> i != 4 }.groupingBy { it }.eachCount().maxBy { it.value }.key
                        drawLine(Color(0xFFFFC23C), Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                    }
                    body(shape) { shown[it] * unit }
                    for (slot in 0..8) {
                        val at = Offset(shape.x(slot), shape.top - shown[slot] * unit)
                        wax(at, shape, if (slot == 4) Color.White else waxes[slot % 4])
                        if (fire > 0) flame(at - Offset(0f, shape.tall), shape.slot * 0.85f * fire, clock.floatValue)
                    }
                }
                if (!solved) with(density) {
                    for (slot in 0..8) Box(Modifier.offset(x = (shape.x(slot) - shape.slot / 2).toDp(), y = 0.dp).size(shape.slot.toDp(), (shape.top + shape.slot).toDp()).testTag("arm-$slot").teaches("arm", slot == 1, 0.5f to 0.8f, 0.5f to 0.5f, 0.5f to 0.8f).pointerInput(slot, unit) {
                        var way = 0f
                        var from = 0
                        detectVerticalDragGestures(onDragStart = {
                            way = 0f
                            from = heights[slot]
                        }, onDragEnd = { rest()?.let(answer) }) { change, move ->
                            change.consume()
                            way -= move
                            move(slot, from + (way / unit).roundToInt())
                        }
                    }.answerClick(onPreview = { if (slot == 4) reader.preview(shamash) }) {
                        move(slot, (heights[slot] + 1) % (TOP + 1))
                        rest()?.let(answer)
                    }.semantics { contentDescription = if (slot == 4) "שמש, גובה ${heights[4]}" else "קנה ${slot + 1}, גובה ${heights[slot]}" })
                }
            }
        }
    }

    companion object {
        const val TOP = 5
        const val LINE = 2

        /** Bends [off] of the eight arms. When all but one are bent, the shamash hides in the row too. */
        fun deal(off: Int, random: Random): ForgeRound {
            val bent = (listOf(0, 1, 2, 3, 5, 6, 7, 8)).shuffled(random).take(off)
            return ForgeRound(List(9) { slot -> if (slot == 4) if (off > 4) LINE else LINE + 2 else if (slot in bent) listOf(0, 1, 3, 4).random(random) else LINE })
        }
    }
}
