package com.doradsoft.ulpan.afterblessing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

private val blessQuestion = Reading("מה מ|בר|כים?", "mˈa me|vaʁ|χˈim")
private val namesQuestion = Reading("מה ה|שי|עור?", "mˈa ha|ʃi|ʔˈuʁ")
private val lastBlessing = Reading("בר|כה אח|רו|נה", "bʁa|χˈa ʔaχ|ʁo|nˈa")
private val allBlessed = Reading("ב|ר|כנו על ה|כול!", "be|ʁˈaχ|nu ʔˈal ha|kˈol")
private val allNamed = Reading("א|לה ה|שי|עו|רים!", "ʔˈe|le ha|ʃi|ʔu|ʁˈim")

/** Where the measure is on the gauge, from 0 to 1. */
private const val MARK = 0.62f

/** Bites in the time of the measure, and bites that go on long after it. */
private val quickTimes = listOf(0.04f, 0.16f, 0.28f)
private val slowTimes = listOf(0.04f, 0.52f, 0.94f)
private const val WINDOW = 0.36f

/** The game decides what a boy eats and drinks and shows it, and then the player puts all that he says after the whole meal in his booklet. Keep in sync with SwiftUI. */
internal class TableRound(private val level: Difficulty, val meal: List<Part>, val cards: List<Card>) : Challenge {
    val right = blessings(level, meal)
    /** The gauge shows when something is less than the measure, and the time when something was eaten slowly. */
    private val timed = meal.any { it.slow }
    private val measured = timed || meal.any { it.little }

    override val question = blessQuestion
    override val source = if (timed) "ברכה על כל הסעודה, לפי השיעור והזמן" else if (measured) "ברכה על כל הסעודה, לפי השיעור" else "ברכה אחרונה על כל הסעודה יחד"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading } + meal.map { it.food.reading } + lastBlessing
    override val completionReading get() = allBlessed
    override val missReading get() = told
    override val varietyKey get() = meal.map { "${it.food}${it.little}${it.slow}" }.sorted().joinToString()
    override val hint = TimedHint(9000)
    override val minimumHeight = 640.dp
    override val progressValue get() = placed.size

    internal var eaten by mutableStateOf(meal.map { 0 })
        private set
    internal var placed by mutableStateOf(emptySet<Card>())
        private set
    private var told by mutableStateOf<Reading?>(null)
    private var wrong by mutableStateOf<Card?>(null)
    private var attempt by mutableIntStateOf(0)

    /** What is eaten now, or null after the meal. */
    internal val eating get() = meal.indices.firstOrNull { eaten[it] < meal[it].bites }

    internal fun bite() {
        val now = eating ?: return
        eaten = eaten.mapIndexed { i, n -> if (i == now) n + 1 else n }
    }

    /** Whoever already knows the blessing does not have to wait for the meal to end. */
    internal fun put(card: Card): Boolean? {
        hint.dismiss()
        eaten = meal.map { it.bites }
        if (card in placed) return null
        if (card !in right) {
            told = reason(level, meal, card, placed)
            wrong = card
            attempt++
            return false
        }
        placed = placed + card
        return if (placed == right) true else null
    }

    override fun onNumber(index: Int): Boolean? = cards.getOrNull(index)?.let(::put)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((meal.map { it.food }.filter { it.liquid == null }.map { it.picture } + cards.flatMap { it.pictures } + "kid_boy").distinct())
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf<Unit?>(null) }
        val shake = rememberShake(attempt)
        val flight = remember { Animatable(0f) }
        LaunchedEffect(solved) {
            if (solved) return@LaunchedEffect
            delay(700)
            while (true) {
                val part = meal[eating ?: break]
                flight.animateTo(1f, tween(380))
                bite()
                delay(260)
                flight.animateTo(0f, tween(300))
                delay(if (part.slow) 900 else 120)
            }
            flight.snapTo(0f)
        }
        fun give(card: Card) {
            if (solved) return
            put(card)?.let(answer) ?: reader.preview(card.reading)
        }
        val here = if (solved) right else placed
        val next = if (hint.visible && eating == null) right.first { it !in placed } else null
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFF3D9), Color(0xFFF6DDB4))))) {
                    val wide = maxWidth
                    val table = maxHeight * if (measured) 0.46f else 0.52f
                    val boy = minOf(table * 1.5f, wide * 0.8f)
                    val middle = boy * 240f / 420f / 2 + 6.dp
                    val now = eating
                    Image(pictures.getValue("kid_boy"), null, Modifier.offset(middle - boy * 240f / 420f / 2, table - boy * 0.62f + boy * 0.012f * sin(flight.value * PI.toFloat())).height(boy))
                    Box(Modifier.offset(y = table).fillMaxSize().background(Color(0xFFC98F5A)))
                    Box(Modifier.offset(y = table).fillMaxWidth().height(9.dp).background(Color(0xFFE0AC78)))
                    Booklet(here, solved || here == right, over != null || next != null, wide, table, middle * 2) { modifier ->
                        modifier.onGloballyPositioned { places[Unit] = it.boundsInRoot() }.answerClick(onPreview = { reader.preview(lastBlessing) }) { reader.preview(lastBlessing) }.testTag("booklet")
                    }
                    val each = minOf(wide / meal.size, 230.dp)
                    val start = (wide - each * meal.size) / 2
                    val extra = 34.dp + (if (measured) 34.dp else 0.dp) + if (timed) 32.dp else 0.dp
                    val side = minOf(each - 12.dp, maxHeight - table - extra - 6.dp)
                    for ((i, part) in meal.withIndex()) {
                        val bites = if (solved) part.bites else eaten[i]
                        // The first food is on the right.
                        val x = start + each * (meal.size - 1 - i)
                        val away = if (now == i) flight.value else 0f
                        Column(Modifier.offset(x, table + 4.dp).size(each, maxHeight - table - 4.dp).zIndex(if (now == i) 1f else 0f).answerClick(onPreview = { reader.preview(part.food.reading) }) { reader.preview(part.food.reading) }
                            .testTag("food-$i").semantics { contentDescription = part.food.reading.text }.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val mouth = DpOffset(middle - (x + each / 2), table - boy * 0.62f + boy * 0.32f - (table + 4.dp + side / 2))
                            Dish(part.food, bites, pictures, Modifier.size(side), away, mouth)
                            Line(part.food.reading.text, 18.sp, color = Color.White, lines = 1)
                            if (measured) Gauge(part, bites)
                            if (timed) Times(part, bites)
                        }
                    }
                }
                if (!solved) Tray(cards, 82.dp) { card, modifier ->
                    DragCard("card-$card", card.reading, next == card, if (wrong == card) shake.value else 0f, places, reader, { over = it }, { give(card) }, { give(card) }, modifier) { Face(card, pictures) }
                }
            }
        }
    }
}

/** The booklet of blessings on the wall. All the parts of one blessing are on one green page. */
@Composable
private fun Booklet(cards: Set<Card>, done: Boolean, lit: Boolean, wide: Dp, high: Dp, start: Dp, act: @Composable (Modifier) -> Modifier) {
    val width = minOf(wide - start - 14.dp, 380.dp)
    Box(Modifier.offset(start + (wide - start - width) / 2, 10.dp).size(width, high - 20.dp).then(act(Modifier)).background(if (lit) Color(0xFFFFC23C) else Color(0xFF2F4F8A), RoundedCornerShape(18.dp)).padding(6.dp)) {
        Column(Modifier.fillMaxSize().background(Color(0xFFFFFAEB), RoundedCornerShape(13.dp)).padding(8.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
            Line(lastBlessing.text, 18.sp, color = Color(0xFF2F4F8A), lines = 1)
            for (page in listOf(cards.filter { it.threefold }, cards.filterNot { it.threefold })) if (page.isNotEmpty())
                Column(Modifier.fillMaxWidth().background(Color(0xFF3FA35B), RoundedCornerShape(10.dp)).padding(horizontal = 4.dp, vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    for (card in page.sorted()) Line(card.reading.text, 18.sp, Modifier.testTag("placed-$card"), Color.White, 1)
                }
            if (!done) Box(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 54.dp).fillMaxHeight().border(2.dp, Color(0xFFCDBB8E), RoundedCornerShape(10.dp)), Alignment.Center) { Line("?", 20.sp, color = Color(0xFFB39F6C), lines = 1) }
        }
    }
}

/** The cards in rows under the board, from the right. */
@Composable
private fun Tray(cards: List<Card>, high: Dp, content: @Composable (Card, Modifier) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f)) {
    val columns = if (maxWidth > 620.dp) cards.size else if (cards.size == 4) 2 else minOf(cards.size, 3)
    val width = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 190.dp)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        for (row in cards.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (card in row.reversed()) content(card, Modifier.size(width, high)) }
    }
}

/** Foods and drinks that wait for the names of their measures. */
internal class MeasureRound(private val level: Difficulty, val foods: List<Food>, val cards: List<Card>) : Challenge {
    override val question = namesQuestion
    override val source = "הניחו ליד כל מאכל ומשקה את שם השיעור"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading } + foods.map { it.reading }
    override val completionReading get() = allNamed
    override val missReading get() = told
    override val varietyKey get() = foods.sorted().joinToString()
    override val hint = TimedHint(7000)
    override val minimumHeight = 600.dp
    override val progressValue get() = placed.sumOf { it.size }

    internal var placed by mutableStateOf(foods.map { emptySet<Card>() })
        private set
    private var told by mutableStateOf<Reading?>(null)
    private var missed by mutableIntStateOf(-1)
    private var attempt by mutableIntStateOf(0)

    internal fun done(i: Int) = placed[i] == measures(level, foods[i])

    internal fun put(card: Card, i: Int): Boolean? {
        hint.dismiss()
        if (card in placed[i]) return null
        if (card !in measures(level, foods[i])) {
            told = measureReason(foods[i])
            missed = i
            attempt++
            return false
        }
        placed = placed.mapIndexed { at, set -> if (at == i) set + card else set }
        return if (foods.indices.all(::done)) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(foods.filter { it.liquid == null }.map { it.picture })
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Card?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun give(card: Card, i: Int) {
            if (solved) return
            picked = null
            put(card, i)?.let(answer) ?: reader.preview(card.reading)
        }
        val waiting = if (hint.visible) foods.indices.firstOrNull { !done(it) } else null
        val next = waiting?.let { i -> measures(level, foods[i]).first { it !in placed[i] } }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFFC98F5A)).padding(8.dp), Alignment.Center) {
                    val columns = if (maxWidth > 620.dp || foods.size == 2) foods.size else 2
                    val rows = foods.indices.chunked(columns)
                    val width = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 270.dp)
                    val height = minOf((maxHeight - 8.dp * (rows.size - 1)) / rows.size, width * 1.4f)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (row in rows) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (i in row.reversed()) {
                                val food = foods[i]
                                val full = solved || done(i)
                                val lit = over == i || waiting == i
                                Column(Modifier.size(width, height).graphicsLayer { translationX = if (missed == i) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f }
                                    .onGloballyPositioned { places[i] = it.boundsInRoot() }.clip(RoundedCornerShape(18.dp)).background(Color(if (full) 0xFFE6F5E4 else 0xFFFFF8E8))
                                    .border(if (lit || full) 5.dp else 2.dp, Color(if (full) 0xFF3FA35B else if (lit) 0xFFE79D13 else 0xFFE3CFA4), RoundedCornerShape(18.dp))
                                    .answerClick(onPreview = { reader.preview(food.reading) }) { picked?.let { give(it, i) } ?: reader.preview(food.reading) }.padding(8.dp).testTag("plate-$i").semantics { contentDescription = food.reading.text },
                                    Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                                    Dish(food, 0, pictures, Modifier.fillMaxWidth().weight(1f))
                                    Line(food.reading.text, 18.sp, lines = 1)
                                    for (card in if (solved) measures(level, food) else placed[i])
                                        Line(card.reading.text, 17.sp, Modifier.fillMaxWidth().background(Color(0xFF3FA35B), RoundedCornerShape(8.dp)).padding(vertical = 2.dp).testTag("placed-$i-$card"), Color.White, 1)
                                }
                            }
                        }
                    }
                }
                if (!solved) Tray(cards, 58.dp) { card, modifier ->
                    DragCard("card-$card", card.reading, picked == card || next == card, 0f, places, reader, { over = it }, { give(card, it) }, {
                        hint.dismiss()
                        picked = if (picked == card) null else card
                        reader.preview(card.reading)
                    }, modifier, words = true) { Line(card.reading.text, 17.sp) }
                }
            }
        }
    }
}

/** A blessing card with pictures of what it is said for. */
@Composable
private fun Face(card: Card, pictures: Map<String, ImageBitmap>) = Column(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 5.dp), Arrangement.Center, Alignment.CenterHorizontally) {
    if (card.pictures.isNotEmpty()) Row(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { for (name in card.pictures) Image(pictures.getValue(name), null, Modifier.fillMaxHeight().widthIn(max = 46.dp)) }
    if (card == Card.NONE) Canvas(Modifier.weight(1f).aspectRatio(1f)) { dish(); drawLine(Color(0xFFC0392B), Offset(size.width * 0.15f, size.height * 0.85f), Offset(size.width * 0.85f, size.height * 0.15f), size.width * 0.09f, StrokeCap.Round) }
    Text(card.reading.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, maxLines = 2)
}

private fun DrawScope.dish() {
    val r = size.minDimension / 2
    drawCircle(Color(0x33000000), r * 0.98f, center + Offset(0f, r * 0.05f))
    drawCircle(Color(0xFFFDFDFB), r * 0.96f)
    drawCircle(Color(0xFFD5E3EC), r * 0.96f, style = Stroke(r * 0.05f))
    drawCircle(Color(0xFFE9F0F4), r * 0.68f, style = Stroke(r * 0.03f))
}

/** A plate or a glass, with [bites] taken from it. The food itself, or the whole glass, is a part of the way [away] to a [mouth]. */
@Composable
private fun Dish(food: Food, bites: Int, pictures: Map<String, ImageBitmap>, modifier: Modifier, away: Float = 0f, mouth: DpOffset = DpOffset.Zero) = BoxWithConstraints(modifier, Alignment.Center) {
    val side = minOf(maxHeight, maxWidth)
    val moved = Modifier.graphicsLayer {
        translationX = mouth.x.toPx() * away
        translationY = mouth.y.toPx() * away
        scaleX = 1f - 0.58f * away
        scaleY = scaleX
    }
    Box(Modifier.size(side).padding(2.dp), Alignment.Center) {
        if (food.liquid != null) Glass(Color(food.liquid), 1 - bites / 3f, moved.graphicsLayer { rotationZ = 28f * away }) else {
            Canvas(Modifier.fillMaxSize()) {
                dish()
                if (bites >= 3) for ((x, y, r) in listOf(Triple(0.4f, 0.45f, 0.022f), Triple(0.56f, 0.4f, 0.016f), Triple(0.5f, 0.58f, 0.026f), Triple(0.62f, 0.55f, 0.018f), Triple(0.37f, 0.6f, 0.015f)))
                    drawCircle(Color(0xFFC49A5E), size.width * r, Offset(size.width * x, size.height * y))
            }
            if (bites < 3) Image(pictures.getValue(food.picture), null, moved.fillMaxSize(0.68f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                drawContent()
                // Every bite takes three round pieces out of the top.
                for (b in 0 until bites) for (k in 0..2) drawCircle(Color.Black, size.width * 0.17f,
                    Offset(size.width * (0.12f + 0.38f * k), size.height * (0.08f + 0.34f * b + if (k == 1) 0.05f else 0f)), blendMode = BlendMode.Clear)
                if (bites > 1) drawRect(Color.Black, Offset.Zero, Size(size.width, size.height * 0.34f), blendMode = BlendMode.Clear)
            })
        }
    }
}

@Composable
private fun Glass(liquid: Color, full: Float, modifier: Modifier) {
    val level by animateFloatAsState(full, tween(400), label = "glass")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.06f)
            lineTo(w * 0.76f, h * 0.06f)
            lineTo(w * 0.68f, h * 0.94f)
            lineTo(w * 0.32f, h * 0.94f)
            close()
        }
        drawPath(cup, Color(0xFFEAF4F9))
        clipPath(cup) { if (level > 0.01f) drawRect(liquid, Offset(0f, h * (0.9f - 0.72f * level)), Size(w, h)) }
        drawPath(cup, Color(0xFF9DB6C4), style = Stroke(w * 0.025f, join = StrokeJoin.Round))
        drawLine(Color(0xAAFFFFFF), Offset(w * 0.34f, h * 0.16f), Offset(w * 0.385f, h * 0.8f), w * 0.04f, StrokeCap.Round)
    }
}

/** How much was eaten, against the measure. */
@Composable
private fun Gauge(part: Part, bites: Int) {
    val much by animateFloatAsState(if (part.little) 0.36f * bites else 0.3f * bites, tween(400), label = "gauge")
    BoxWithConstraints(Modifier.fillMaxWidth().height(34.dp).semantics { contentDescription = if (much < MARK) "פחות מהשיעור" else "שיעור שלם" }) {
        val name = if (part.drink) Card.QUARTER else Card.OLIVE
        Small(name.reading.text, Modifier.align(Alignment.TopEnd).padding(end = maxOf(0.dp, maxWidth * (1 - MARK) - 26.dp)))
        Canvas(Modifier.fillMaxSize()) {
            val top = 19.dp.toPx()
            val high = 12.dp.toPx()
            val round = CornerRadius(high / 2)
            drawRoundRect(Color(0xFFE3DCCB), Offset(0f, top), Size(size.width, high), round)
            val wide = size.width * much
            if (wide > 0) drawRoundRect(Color(if (much < MARK) 0xFFE79D13 else 0xFF3FA35B), Offset(size.width - wide, top), Size(wide, high), round)
            drawLine(Ink, Offset(size.width * (1 - MARK), top - 3.dp.toPx()), Offset(size.width * (1 - MARK), top + high + 2.dp.toPx()), 3.dp.toPx())
        }
    }
}

/** When every bite was taken. The green part is the time of the measure, and it starts on the right. */
@Composable
private fun Times(part: Part, bites: Int) = Box(Modifier.fillMaxWidth().height(32.dp)) {
    Small((if (part.drink) Card.QUARTER_TIME else Card.OLIVE_TIME).reading.text, Modifier.align(Alignment.TopStart))
    Canvas(Modifier.fillMaxSize()) {
        val y = 24.dp.toPx()
        drawLine(Color(0xFFC9BFA8), Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), StrokeCap.Round)
        drawRoundRect(Color(0xFFB9E2B4), Offset(size.width * (1 - WINDOW), y - 7.dp.toPx()), Size(size.width * WINDOW, 14.dp.toPx()), CornerRadius(5.dp.toPx()))
        for (time in (if (part.slow) slowTimes else quickTimes).take(bites)) drawCircle(Color(0xFFB5542E), 5.dp.toPx(), Offset(size.width * (1 - time), y))
    }
}

@Composable
private fun Small(text: String, modifier: Modifier) = Text(text, modifier, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp, maxLines = 1, softWrap = false)
