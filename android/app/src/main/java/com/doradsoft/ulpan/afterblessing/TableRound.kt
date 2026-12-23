package com.doradsoft.ulpan.afterblessing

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.sin

private val blessQuestion = Reading("אוכ|לים, ו|אז מ|בר|כים", "ʔoχ|lˈim ve|ʔˈaz me|vaʁ|χˈim")
private val namesQuestion = Reading("מה ה|שי|עור?", "mˈa ha|ʃi|ʔˈuʁ")
private val eatFirst = Reading("קו|דם אוכ|לים", "kˈo|dem ʔoχ|lˈim")
private val allBlessed = Reading("ב|ר|כנו על ה|כול!", "be|ʁˈaχ|nu ʔˈal ha|kˈol")
private val allNamed = Reading("א|לה ה|שי|עו|רים!", "ʔˈe|le ha|ʃi|ʔu|ʁˈim")

/** Where the measure is on the gauge, from 0 to 1. */
private const val MARK = 0.62f

/** Bites in the time of the measure, and bites that go on long after it. */
private val quickTimes = listOf(0.04f, 0.16f, 0.28f)
private val slowTimes = listOf(0.04f, 0.52f, 0.94f)
private const val WINDOW = 0.36f

/** A table after a meal. The player eats what is on the plates, and then puts the right last blessing next to each. Keep in sync with SwiftUI. */
internal class TableRound(private val level: Difficulty, val plates: List<Plate>, val cards: List<Card>) : Challenge {
    private val names = plates[0].names
    /** The gauge shows when some plates have less than the measure, and the time when some were eaten slowly. */
    private val timed = plates.any { it.slow }
    private val measured = timed || plates.any { it.little }

    override val question = if (names) namesQuestion else blessQuestion
    override val source = when {
        names -> "הניחו ליד כל צלחת וכוס את שם השיעור"
        timed -> "אכלו הכול, ובדקו את השיעור ואת הזמן"
        measured -> "אכלו הכול, ובדקו אם הגיעו לשיעור"
        else -> "אכלו שיעור שלם, ואז הניחו ברכה ליד הצלחת"
    }
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading } + plates.map { it.reading }
    override val completionReading get() = if (names) allNamed else allBlessed
    override val missReading get() = told
    override val varietyKey get() = plates.map { "${it.foods}${it.little}${it.slow}" }.sorted().joinToString()
    override val hint = TimedHint(7000)
    override val minimumHeight = 640.dp
    override val progressValue get() = steps

    internal var eaten by mutableStateOf(plates.map { 0 })
        private set
    internal var placed by mutableStateOf(plates.map { emptySet<Card>() })
        private set
    internal var picked by mutableStateOf<Card?>(null)
        private set
    private var told by mutableStateOf<Reading?>(null)
    private var missed by mutableIntStateOf(-1)
    private var attempt by mutableIntStateOf(0)
    private var steps by mutableIntStateOf(0)

    internal fun finished(plate: Int) = eaten[plate] >= plates[plate].bites
    internal fun done(plate: Int) = placed[plate] == plates[plate].answer(level)

    internal fun eat(plate: Int): Boolean {
        if (finished(plate)) return false
        hint.dismiss()
        steps++
        eaten = eaten.mapIndexed { i, n -> if (i == plate) n + 1 else n }
        return true
    }

    internal fun pick(card: Card) {
        hint.dismiss()
        picked = if (picked == card) null else card
    }

    /** Returns null also when the plate still has something to eat. */
    internal fun put(card: Card, plate: Int): Boolean? {
        hint.dismiss()
        picked = null
        if (!finished(plate) || done(plate) || card in placed[plate]) return null
        if (card !in plates[plate].answer(level)) {
            told = plates[plate].reason(level, card, placed[plate])
            missed = plate
            attempt++
            return false
        }
        steps++
        placed = placed.mapIndexed { i, set -> if (i == plate) set + card else set }
        return if (plates.indices.all(::done)) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        cards.getOrNull(index)?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((plates.flatMap { plate -> plate.foods.filter { it.liquid == null }.map { it.picture } } + cards.flatMap { it.pictures }).distinct())
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun give(card: Card, plate: Int) {
            if (solved) return
            val ready = finished(plate)
            val result = put(card, plate)
            if (!ready) reader.preview(eatFirst) else if (result == null) reader.preview(card.reading)
            result?.let(answer)
        }
        val nextPlate = if (hint.visible) plates.indices.firstOrNull { !done(it) } else null
        val nextCard = nextPlate?.takeIf(::finished)?.let { plate -> plates[plate].answer(level).first { it !in placed[plate] } }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFFC98F5A)).padding(8.dp), Alignment.Center) {
                val columns = if (maxWidth > 620.dp || plates.size == 2) plates.size else 2
                val rows = plates.indices.chunked(columns)
                val width = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 270.dp)
                val height = minOf((maxHeight - 8.dp * (rows.size - 1)) / rows.size, width * 1.8f)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    for (row in rows) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in row) {
                            val plate = plates[i]
                            val full = solved || done(i)
                            val lit = over == i || nextPlate == i || picked != null && !full && finished(i)
                            Column(Modifier.size(width, height).graphicsLayer { translationX = if (missed == i) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f }
                                .onGloballyPositioned { places[i] = it.boundsInRoot() }.clip(RoundedCornerShape(18.dp)).background(Color(if (full) 0xFFE6F5E4 else 0xFFFFF8E8))
                                .border(if (lit || full) 5.dp else 2.dp, Color(if (full) 0xFF3FA35B else if (lit) 0xFFE79D13 else 0xFFE3CFA4), RoundedCornerShape(18.dp))
                                .answerClick(onPreview = { reader.preview(plate.reading) }) {
                                    val card = picked
                                    if (card != null) give(card, i) else {
                                        if (!solved) eat(i)
                                        reader.preview(plate.reading)
                                    }
                                }.padding(8.dp).testTag("plate-$i").semantics { contentDescription = plate.reading.text }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                                Dishes(plate, if (solved) plate.bites else eaten[i], pictures, Modifier.fillMaxWidth().weight(1f))
                                Text(plate.label, color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, maxLines = 2)
                                if (measured) Gauge(plate, if (solved) plate.bites else eaten[i])
                                if (timed) Times(plate, if (solved) plate.bites else eaten[i])
                                val here = if (solved) plate.answer(level) else placed[i]
                                for (card in here) Text(card.reading.text, Modifier.fillMaxWidth().background(Color(0xFF3FA35B), RoundedCornerShape(8.dp)).padding(vertical = 2.dp).testTag("placed-$i-$card"),
                                    color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (!solved) BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f)) {
                val columns = if (maxWidth > 620.dp) cards.size else if (cards.size == 4) 2 else minOf(cards.size, 3)
                val width = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 190.dp)
                val height = if (names) 58.dp else if (cards.size <= 3) 96.dp else 82.dp
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                    for (row in cards.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (card in row) DragCard("card-$card", card.reading, picked == card || nextCard == card, 0f, places, reader, { over = it }, { give(card, it) },
                            { pick(card); reader.preview(card.reading) }, Modifier.size(width, height)) { Booklet(card, pictures) }
                    }
                }
            }
        }
    }
}

/** A blessing card with pictures of what it is said for. */
@Composable
private fun Booklet(card: Card, pictures: Map<String, ImageBitmap>) = Column(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 5.dp), Arrangement.Center, Alignment.CenterHorizontally) {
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

/** A plate or a glass of everything that is eaten here, with [bites] taken from it. */
@Composable
private fun Dishes(plate: Plate, bites: Int, pictures: Map<String, ImageBitmap>, modifier: Modifier) = BoxWithConstraints(modifier, Alignment.Center) {
    val n = plate.foods.size
    val side = minOf(maxHeight, maxWidth / (if (n == 1) 1f else 1.75f))
    for ((i, food) in plate.foods.withIndex()) Box(Modifier.offset(x = if (n == 1) 0.dp else (maxWidth - side) / 2 * (if (i == 0) -1 else 1)).size(side).padding(2.dp), Alignment.Center) {
        if (food.liquid != null) Glass(Color(food.liquid), 1 - bites / 3f) else {
            Canvas(Modifier.fillMaxSize()) {
                dish()
                if (bites >= 3) for ((x, y, r) in listOf(Triple(0.4f, 0.45f, 0.022f), Triple(0.56f, 0.4f, 0.016f), Triple(0.5f, 0.58f, 0.026f), Triple(0.62f, 0.55f, 0.018f), Triple(0.37f, 0.6f, 0.015f)))
                    drawCircle(Color(0xFFC49A5E), size.width * r, Offset(size.width * x, size.height * y))
            }
            if (bites < 3) Image(pictures.getValue(food.picture), null, Modifier.fillMaxSize(0.68f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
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
private fun Glass(liquid: Color, full: Float) {
    val level by animateFloatAsState(full, tween(400), label = "glass")
    Canvas(Modifier.fillMaxSize()) {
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
private fun Gauge(plate: Plate, bites: Int) {
    val part by animateFloatAsState(if (plate.little) 0.36f * bites else 0.3f * bites, tween(400), label = "gauge")
    BoxWithConstraints(Modifier.fillMaxWidth().height(34.dp).semantics { contentDescription = if (part < MARK) "פחות מהשיעור" else "שיעור שלם" }) {
        val name = if (plate.drink) Card.QUARTER else Card.OLIVE
        Small(name.reading.text, Modifier.align(Alignment.TopEnd).padding(end = maxOf(0.dp, maxWidth * (1 - MARK) - 26.dp)))
        Canvas(Modifier.fillMaxSize()) {
            val top = 19.dp.toPx()
            val high = 12.dp.toPx()
            val round = CornerRadius(high / 2)
            drawRoundRect(Color(0xFFE3DCCB), Offset(0f, top), Size(size.width, high), round)
            val wide = size.width * part
            if (wide > 0) drawRoundRect(Color(if (part < MARK) 0xFFE79D13 else 0xFF3FA35B), Offset(size.width - wide, top), Size(wide, high), round)
            drawLine(Ink, Offset(size.width * (1 - MARK), top - 3.dp.toPx()), Offset(size.width * (1 - MARK), top + high + 2.dp.toPx()), 3.dp.toPx())
        }
    }
}

/** When every bite was taken. The green part is the time of the measure, and it starts on the right. */
@Composable
private fun Times(plate: Plate, bites: Int) = BoxWithConstraints(Modifier.fillMaxWidth().height(32.dp)) {
    Small((if (plate.drink) Card.QUARTER_TIME else Card.OLIVE_TIME).reading.text, Modifier.align(Alignment.TopStart))
    Canvas(Modifier.fillMaxSize()) {
        val y = 24.dp.toPx()
        drawLine(Color(0xFFC9BFA8), Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), StrokeCap.Round)
        drawRoundRect(Color(0xFFB9E2B4), Offset(size.width * (1 - WINDOW), y - 7.dp.toPx()), Size(size.width * WINDOW, 14.dp.toPx()), CornerRadius(5.dp.toPx()))
        for (time in (if (plate.slow) slowTimes else quickTimes).take(bites)) drawCircle(Color(0xFFB5542E), 5.dp.toPx(), Offset(size.width * (1 - time), y))
    }
}

@Composable
private fun Small(text: String, modifier: Modifier) = Text(text, modifier, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp, maxLines = 1, softWrap = false)
