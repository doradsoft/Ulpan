package com.doradsoft.ulpan.length

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.maleCount
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The length of both rulers in millimeters. */
internal const val RULER = 140

internal enum class LengthTask(val question: Reading, val source: String) {
    MATCH(Reading("גז|רו סר|ט ב|או|רך של ה|ח|פץ", "ɡiz|ʁˈu sˈe|ʁet be|ʔˈo|ʁeχ ʃel ha|χˈe|fets"), "מדדו למעלה, גזרו למטה"),
    ORDER(Reading("גז|רו סר|ט ל|פי ה|הז|מ|נה", "ɡiz|ʁˈu sˈe|ʁet le|fˈi ha|haz|ma|nˈa"), "גררו את המספריים אל המידה"),
    GAP(Reading("ב|כ|מה א|רוך ה|ח|פץ ה|על|יון? גז|רו סר|ט כ|זה", "be|χa|mˈa ʔa|ʁˈoχ ha|χˈe|fets ha|ʔel|jˈon ɡiz|ʁˈu sˈe|ʁet ka|zˈe"),
        "מדדו את שני החפצים, וגזרו את ההפרש"),
}

private val bridgeQuestion = Reading("אי|זה ק|רש מ|גיע ל|צד הש|ני?", "ʔˈej|ze kˈe|ʁeʃ ma|ɡˈia la|tsˈad ha|ʃenˈi")
private val tooShort = Reading("ק|צר מ|די", "ka|tsˈaʁ mi|dˈaj")
private val tooLong = Reading("א|רוך מ|די", "ʔa|ʁˈoχ mi|dˈaj")

/** [mm] in centimeters, or in millimeters when [small]. */
internal fun lengthReading(mm: Int, small: Boolean = false): Reading {
    fun millimeters(n: Int) = maleCount(n, "milimˈeteʁ", "milimˈetʁim")
    if (small) return Reading("$mm\u00a0מ״מ", millimeters(mm))
    val whole = maleCount(mm / 10, "santimˈeteʁ", "santimˈetʁim")
    val part = mm % 10
    return Reading(if (part == 0) "${mm / 10}\u00a0ס״מ" else "${mm / 10}.$part\u00a0ס״מ", when (part) {
        0 -> whole
        5 -> "$whole,vaχˈetsi"
        else -> "$whole,ve${millimeters(part)}"
    })
}

internal class Measured(val tool: Tool, val length: Int)

internal fun lengthRounds(level: Difficulty, random: Random): List<Challenge> {
    if (level == Difficulty.BABY) return List(4) { index ->
        // The wrong planks come closer to the right one from round to round.
        val short = listOf(listOf(0.45f), listOf(0.4f, 0.65f), listOf(0.5f, 0.72f), listOf(0.6f, 0.8f))[index]
        BridgeRound((short + 1.16f).shuffled(random), index)
    }
    val tools = Tool.entries.shuffled(random)
    fun orders(from: IntRange, step: Int, odd: Boolean = false) = from.filter { it % step == 0 && (!odd || it % 10 != 0 && it % 5 != 0) }.random(random)
    return when (level) {
        Difficulty.LITTLE -> {
            val sizes = (4..12).shuffled(random).take(4).map { it * 10 }
            listOf(LengthRound(LengthTask.ORDER, emptyList(), sizes[0], 10),
                LengthRound(LengthTask.MATCH, listOf(Measured(tools[0], sizes[1])), sizes[1], 10),
                LengthRound(LengthTask.ORDER, emptyList(), sizes[2], 10),
                LengthRound(LengthTask.MATCH, listOf(Measured(tools[1], sizes[3])), sizes[3], 10))
        }
        Difficulty.BIG -> {
            val whole = orders(50..100, 10)
            val half = orders(50..90, 10) + 5
            val base = orders(35..55, 5)
            val gap = orders(20..45, 5)
            fun shift() = (12..34).random(random)
            listOf(LengthRound(LengthTask.MATCH, listOf(Measured(tools[0], whole)), whole, 5, shift = shift()),
                LengthRound(LengthTask.ORDER, emptyList(), orders(30..110, 10) + 5, 5),
                LengthRound(LengthTask.MATCH, listOf(Measured(tools[1], half)), half, 5, shift = shift()),
                LengthRound(LengthTask.GAP, listOf(Measured(tools[2], base + gap), Measured(tools[3], base)), gap, 5, shift = shift()))
        }
        else -> {
            val first = orders(55..95, 1, odd = true)
            val second = orders(45..85, 1, odd = true)
            val base = orders(35..50, 1, odd = true)
            val gap = orders(21..45, 1, odd = true)
            fun shift() = (12..34).random(random)
            listOf(LengthRound(LengthTask.ORDER, emptyList(), orders(31..119, 1, odd = true), 1),
                SizeRound.deal(random),
                LengthRound(LengthTask.MATCH, listOf(Measured(tools[0], first)), first, 1, shift = shift()),
                // The start of this ruler broke off, so its marks have to be subtracted.
                LengthRound(LengthTask.MATCH, listOf(Measured(tools[1], second)), second, 1, shift = shift(), firstMark = (3..7).random(random)),
                LengthRound(LengthTask.GAP, listOf(Measured(tools[2], base + gap), Measured(tools[3], base)), gap, 1, shift = shift()))
        }
    }
}

/**
 * The player measures at the top and cuts a ribbon at the bottom. All lengths are in millimeters.
 * [shift] is where the things begin. Above zero, the upper ruler starts elsewhere and has to be dragged to them.
 */
internal class LengthRound(
    val task: LengthTask, val things: List<Measured>, val target: Int, val step: Int, val shift: Int = 0, val firstMark: Int = 0,
) : Challenge {
    override val question = task.question
    override val source = if (firstMark > 0) "הסרגל נשבר ולא מתחיל באפס" else task.source
    val order = if (task == LengthTask.ORDER) lengthReading(target, small = step == 1) else null
    override val autoReadings get() = listOfNotNull(order)
    override val readings get() = listOf(tooShort, tooLong)
    override val completionReading get() = lengthReading(target)
    override val varietyKey get() = "$task:$target:$firstMark:${things.joinToString(",") { "${it.tool}${it.length}" }}"
    override val hint = TimedHint(6000)
    override val minimumHeight = 520.dp

    /** Where the scissors stand. */
    internal var cut by mutableIntStateOf(START)
        private set
    /** Where the upper ruler starts. */
    internal var rulerAt by mutableIntStateOf(0)
        private set
    /** The last wrong ribbon, which stays beside the thing until the next move. */
    internal var wrong by mutableStateOf<Int?>(null)
        private set

    internal fun moveCut(mm: Int) {
        val next = ((mm.toFloat() / step).roundToInt() * step).coerceIn(step, RULER)
        if (next == cut) return
        hint.dismiss()
        wrong = null
        cut = next
    }

    /** The ruler holds on to the start of the things, like a magnet. */
    internal fun moveRuler(mm: Int) {
        if (shift == 0) return
        rulerAt = if (abs(mm - shift) <= 2) shift else mm.coerceIn(0, 45)
    }

    /** A millimeter more or less is still a good measurement, but an order is cut exactly. */
    private fun fits(): Boolean {
        val slack = if (step == 1 && task != LengthTask.ORDER) 1 else 0
        return abs(cut - target) <= slack
    }

    /** The scissors rest. They cut a right ribbon by themselves, and a wrong one is laid beside the thing without a miss. */
    internal fun settle(): Boolean? {
        wrong = if (fits()) null else cut
        return if (wrong == null) true else null
    }

    /** What is said about a wrong ribbon. An order is not told more than what was measured. */
    internal val told get() = wrong?.let { if (order != null) lengthReading(it, small = step == 1) else if (it < target) tooShort else tooLong }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shown = if (solved) target else cut
        OnRest(cut, !solved) { settle()?.let(answer) ?: told?.let(reader::preview) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                if (order != null) Ticket(order, solved, reader, Modifier.weight(0.8f)) else Bench(solved, reader, Modifier.weight(1.15f))
                Board(shown, solved, Modifier.weight(1f))
                if (!solved) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(60.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    Nudge("−", "קצת פחות", "cut-less") { moveCut(cut - step) }
                    Nudge("+", "קצת יותר", "cut-more") { moveCut(cut + step) }
                }
            }
        }
    }

    @Composable
    private fun Nudge(sign: String, name: String, tag: String, onClick: () -> Unit) {
        Pressable(Modifier.width(56.dp), Color.White, Color(0xFFDFD5BF), tag = tag, onClick = onClick) {
            Text(sign, Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics { contentDescription = name }, color = Ink, fontFamily = Body,
                fontWeight = FontWeight.Bold, fontSize = 24.sp, textAlign = TextAlign.Center)
        }
    }

    /** What the customer asked for. */
    @Composable
    private fun Ticket(order: Reading, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier) {
        val assets = LocalContext.current.assets
        val bouquet = remember { checkNotNull(assets.illustration("object_bouquet")) }
        BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFFBE6CF)), Alignment.Center) {
            val side = minOf(maxHeight * 0.86f, 240.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    Image(bouquet, null, Modifier.size(side))
                    if (solved) Canvas(Modifier.size(side)) { bow(Offset(size.width * 0.5f, size.height * 0.7f), size.width * 0.17f) }
                }
                Text(order.text, Modifier.answerClick(onPreview = { reader.preview(order) }) { reader.preview(order) }
                    .background(Paper, RoundedCornerShape(16.dp)).border(3.dp, Color(0xFFD94F7A), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp).testTag("order"), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    fontSize = 34.sp, maxLines = 1, style = TextStyle(textDirection = TextDirection.Rtl))
            }
        }
    }

    /** The things and the ruler that measures them. */
    @Composable
    private fun Bench(solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier) {
        val text = rememberTextMeasurer()
        BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFE6C79C))) {
            val mm = with(LocalDensity.current) { (maxWidth.toPx() - 2 * EDGE.toPx()) / RULER }
            val style = rulerStyle(maxWidth.value)
            Canvas(Modifier.fillMaxSize().testTag("bench").semantics {
                contentDescription = things.joinToString { "${it.tool.name.lowercase()} ${lengthReading(it.length).text}" }
            }.then(if (shift == 0 || solved) Modifier else Modifier.pointerInput(Unit) {
                var from = 0f
                detectDragGestures(onDragStart = { from = rulerAt.toFloat() }) { change, move ->
                    change.consume()
                    from += move.x / mm
                    moveRuler(from.roundToInt())
                }
            })) {
                val edge = EDGE.toPx()
                val start = edge + shift * mm
                val rulerTop = size.height * 0.66f
                val height = minOf(size.height * 0.08f, 16.dp.toPx())
                val lane = size.height * (if (things.size > 1) 0.27f else 0.4f)
                val tall = minOf(lane * 0.8f, 64.dp.toPx())
                // The lowest thing lies just above the ruler, with room for the ribbon between them.
                val top = rulerTop - height * 1.8f - tall - lane * (things.size - 1)
                for (i in 0..6) drawLine(Color(0x22704214), Offset(0f, size.height * i / 6.5f), Offset(size.width, size.height * (i + 0.15f) / 6.5f), 2.dp.toPx())
                things.forEachIndexed { i, thing ->
                    tool(thing.tool, Rect(Offset(start, top + lane * i), Size(thing.length * mm, tall)))
                }
                // The ribbon is laid beside the thing, so the difference shows.
                val laid = if (solved) target else wrong
                val from = if (task == LengthTask.GAP) start + things[1].length * mm else start
                if (laid != null) ribbon(from, from + laid * mm, if (task == LengthTask.GAP) top + lane + tall / 2 else rulerTop - height * 0.9f, height)
                ruler(edge + rulerAt * mm, rulerTop, size.height * 0.27f, mm, firstMark, minOf(step, 5), text, style)
                if (hint.visible) {
                    guide(start, top, rulerTop + size.height * 0.12f)
                    for (thing in things) guide(start + thing.length * mm, top, rulerTop + size.height * 0.12f)
                }
            }
            if (shift > 0 && rulerAt == 0 && !solved) Text("↔ גררו את הסרגל", Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp)
                .background(Paper.copy(alpha = 0.92f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp), color = Ink, fontFamily = Body,
                fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }

    /** The ribbon and the scissors, which follow the finger anywhere on the board. */
    @Composable
    private fun Board(shown: Int, solved: Boolean, modifier: Modifier) {
        val text = rememberTextMeasurer()
        BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF3E8E7E))) {
            val mm = with(LocalDensity.current) { (maxWidth.toPx() - 2 * EDGE.toPx()) / RULER }
            val style = rulerStyle(maxWidth.value)
            val at by animateFloatAsState(shown.toFloat(), spring(stiffness = 1500f), label = "scissors")
            Canvas(Modifier.fillMaxSize().testTag("ribbon").semantics {
                contentDescription = "סרט"
                stateDescription = lengthReading(shown).text
            }.then(if (solved) Modifier else Modifier.teaches("scissors") { size ->
                val at = Offset((size.width - RULER * mm) / 2 + shown * mm, size.height * 0.4f)
                listOf(at, at + Offset(size.width * 0.2f, 0f), at - Offset(size.width * 0.1f, 0f))
            }.pointerInput(Unit) {
                awaitEachGesture {
                    fun follow(x: Float) = moveCut(((x - EDGE.toPx()) / mm).roundToInt())
                    val down = awaitFirstDown()
                    follow(down.position.x)
                    drag(down.id) { change ->
                        change.consume()
                        follow(change.position.x)
                    }
                }
            })) {
                val edge = EDGE.toPx()
                val rulerTop = size.height * 0.6f
                val high = minOf(size.height * 0.2f, 40.dp.toPx())
                val middle = rulerTop - high * 0.75f
                ribbon(0f, edge + at * mm, middle, high)
                // The part before zero is the holder of the roll.
                drawRect(Color(0xFF2B6558), Offset(0f, 0f), Size(edge - 1.dp.toPx(), size.height))
                ruler(edge, rulerTop, size.height * 0.32f, mm, 0, minOf(step, 5), text, style)
                val x = edge + at * mm
                if (!solved) {
                    drawLine(Color.White, Offset(x, middle - high * 0.8f), Offset(x, rulerTop + size.height * 0.14f), 1.5.dp.toPx())
                    scissors(Offset(x, middle - high * 0.35f), minOf(size.height * 0.5f, 92.dp.toPx()))
                }
                if (hint.visible && step == 10) drawCircle(Color(0x66FFC94A), size.height * 0.13f, Offset(edge + target * mm, rulerTop + size.height * 0.2f))
            }
        }
    }

    private fun rulerStyle(width: Float) = TextStyle(color = Color(0xFF4A3810), fontFamily = Body, fontWeight = FontWeight.Bold,
        fontSize = (width / 24).coerceIn(12f, 24f).sp)

    private companion object {
        const val START = 10
        val EDGE = 18.dp
    }
}

private fun DrawScope.bow(at: Offset, side: Float) {
    for (way in listOf(-1f, 1f)) {
        drawOval(Color(0xFFD94F7A), at + Offset(if (way < 0) -side * 1.1f else 0.1f * side, -side * 0.45f), Size(side, side * 0.8f))
        drawLine(Color(0xFFD94F7A), at, at + Offset(way * side * 0.7f, side * 1.2f), side * 0.25f)
    }
    drawCircle(Color(0xFFF58FAE), side * 0.26f, at)
}

/** A duck wants to cross a stream, and one plank is long enough. [planks] are lengths in units of the gap. */
internal class BridgeRound(val planks: List<Float>, private val place: Int) : Challenge {
    override val question = bridgeQuestion
    override val source = "גררו קרש אל הנחל"
    override val readings get() = listOf(tooShort)
    override val missReading get() = missed?.let { tooShort }
    override val varietyKey get() = planks.joinToString()
    override val hint = TimedHint(4200)
    override val minimumHeight = 480.dp
    val target get() = planks.indexOf(planks.max())

    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun lay(plank: Int): Boolean {
        hint.dismiss()
        val right = plank == target
        missed = if (right) null else plank
        attempt++
        return right
    }

    override fun onNumber(index: Int): Boolean? = if (index in planks.indices) lay(index) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val friend = remember { checkNotNull(assets.illustration(listOf("object_duck", "object_sheep", "object_rabbit", "object_hedgehog")[place])) }
        val walk = remember { Animatable(0f) }
        val fall = remember { Animatable(1f) }
        LaunchedEffect(solved) { if (solved) walk.animateTo(1f, tween(2600, 300, LinearEasing)) }
        LaunchedEffect(attempt) {
            if (missed != null) {
                fall.snapTo(0f)
                fall.animateTo(1f, tween(1100, easing = LinearEasing))
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("stream")) {
                    val gap = maxWidth * GAP
                    val ground = maxHeight * 0.62f
                    val thick = minOf(maxHeight * 0.07f, 26.dp)
                    Canvas(Modifier.fillMaxSize()) {
                        stream(gap.toPx(), ground.toPx())
                        val board = if (solved) target else missed
                        if (board != null && (solved || fall.value < 1f)) {
                            val width = gap.toPx() * planks[board]
                            // A short plank hangs over the water for a moment and then drops into it.
                            val drop = if (solved) 0f else ((fall.value - 0.3f) / 0.7f).coerceAtLeast(0f)
                            val left = if (solved) (size.width - width) / 2 else (size.width - gap.toPx()) / 2 - 4.dp.toPx()
                            plank(Rect(Offset(left, ground.toPx() - thick.toPx() * 0.6f + drop * drop * size.height * 0.45f), Size(width, thick.toPx())), plankColors[board])
                        }
                    }
                    val side = minOf(maxHeight * 0.34f, maxWidth * 0.2f, 130.dp)
                    val bob = abs(sin(walk.value * 26f)) * (if (walk.value in 0.01f..0.99f) 1f else 0f)
                    Image(friend, null, Modifier.offset((maxWidth - gap) / 4 - side / 2 + (maxWidth + gap) / 2 * walk.value,
                        ground - side * 0.94f - thick * 0.5f * (if (walk.value in 0.18f..0.82f) 1f else 0f) - side * 0.08f * bob)
                        .size(side).graphicsLayer { scaleX = -1f }.testTag("friend"))
                }
                if (!solved) BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp)).padding(vertical = 8.dp)) {
                    val unit = maxWidth * GAP
                    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                        planks.forEachIndexed { i, length -> Plank(i, unit * length, answer) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Plank(index: Int, width: Dp, answer: (Boolean) -> Unit) {
        var drag by remember { mutableStateOf(Offset.Zero) }
        val lit = hint.visible && index == target
        Box(
            Modifier.width(width + 16.dp).height(52.dp).zIndex(if (drag == Offset.Zero) 0f else 1f)
                .graphicsLayer { translationX = drag.x; translationY = drag.y }.testTag("plank-$index").teaches("card", true, 0.5f to 0.5f, 0.5f to -2f).pointerInput(index) {
                    detectDragGestures(onDragCancel = { drag = Offset.Zero }, onDragEnd = {
                        val thrown = drag.y < -size.height
                        drag = Offset.Zero
                        if (thrown) answer(lay(index))
                    }) { change, move ->
                        change.consume()
                        drag += move
                    }
                }.border(if (lit) 4.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(12.dp))
                .answerClick { answer(lay(index)) }.semantics { contentDescription = "קרש ${index + 1}" },
            Alignment.Center,
        ) { Canvas(Modifier.size(width, 28.dp)) { plank(Rect(Offset.Zero, size), plankColors[index]) } }
    }

    private companion object { const val GAP = 0.46f }
}
