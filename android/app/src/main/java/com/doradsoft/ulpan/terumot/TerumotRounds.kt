package com.doradsoft.ulpan.terumot

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.sabbath.ThingCard
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val giveQuestion = Reading("ל|מי נות|נים?", "le|mˈi not|nˈim")
private val notTheirs = Reading("זה לא ש|לו", "zˈe lˈo ʃe|lˈo")
private val before = Reading("קו|דם", "kˈo|dem")
private val wheelQuestion = Reading("איזה מ|ע|שר ב|כל ש|נה?", "ʔˈejze ma|ʔa|sˈeʁ be|χˈol ʃa|nˈa")
private val otherYear = Reading("לא ב|ש|נה הזאת", "lˈo ba|ʃa|nˈa hazˈot")
private val countQuestion = Reading("כ|מה מפ|רי|שים?", "kˈa|ma maf|ʁi|ʃˈim")
private val tooMany = Reading("יו|תר מ|די", "jo|tˈeʁ mi|dˈaj")
private val kitchenQuestion = Reading("מה עו|שים עכ|שיו?", "mˈa ʔo|sˈim ʔaχ|ʃˈav")
private val fieldQuestion = Reading("ח|יי|בים ל|הפ|ריש?", "χa|ja|vˈim le|haf|ʁˈiʃ")
private val allGiven = Reading("הכול ה|גי|ע!", "hakˈol hi|ɡˈi|a")
private val ready = Reading("מו|תר ל|א|כול!", "mu|tˈaʁ le|ʔe|χˈol")

/** Fruits in rows, for a gift of [count]. */
@Composable
private fun Heap(picture: ImageBitmap, count: Int, modifier: Modifier) = BoxWithConstraints(modifier, Alignment.Center) {
    val columns = if (count > 6) 4 else if (count > 2) 3 else count
    val rows = (count + columns - 1) / columns
    val side = minOf(maxWidth / columns, maxHeight / rows, 54.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) { for (row in 0 until rows) Row { repeat(minOf(columns, count - row * columns)) { Image(picture, null, Modifier.size(side).padding(1.dp)) } } }
}

/** Every gift goes to whoever gets it. An [ordered] round also keeps the order of the separation. Keep in sync with SwiftUI. */
internal class GiveRound(val last: Gift, val ordered: Boolean, random: Random) : Challenge {
    val gifts = listOf(Gift.TERUMAH, Gift.FIRST, Gift.OF_FIRST, last)
    val cards = gifts.shuffled(random)
    val takers = listOf(Taker.KOHEN, Taker.LEVI, last.taker)
    override val question = giveQuestion
    override val source = if (ordered) "לפי סדר ההפרשה" else if (last == Gift.SECOND) "מעשר שני אוכלים בירושלים" else "בשנה השלישית והשישית"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading } + takers.map { it.reading }
    override val completionReading get() = allGiven
    override val missReading get() = if (early) before + gifts.first { it !in placed }.reading else notTheirs
    override val varietyKey get() = "$last$ordered$cards"
    override val hint = TimedHint(6000)
    override val minimumHeight = 620.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Gift>())
        private set
    internal var picked by mutableStateOf<Gift?>(null)
        private set
    private var missed by mutableStateOf<Gift?>(null)
    private var early = false
    private var attempt by mutableIntStateOf(0)

    internal fun pick(gift: Gift) {
        hint.dismiss()
        picked = if (picked == gift) null else gift
    }

    internal fun give(gift: Gift, taker: Taker): Boolean? {
        if (gift in placed) return null
        hint.dismiss()
        picked = null
        early = ordered && gifts.first { it !in placed } != gift
        if (early || gift.taker != taker) {
            missed = gift
            attempt++
            return false
        }
        placed = placed + gift
        return if (placed.size == gifts.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        cards.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(takers.map { it.picture } + "orange")
        val places = remember { mutableStateMapOf<Taker, Rect>() }
        var over by remember { mutableStateOf<Taker?>(null) }
        val shake = rememberShake(attempt)
        fun hand(gift: Gift, taker: Taker) {
            if (solved) return
            val result = give(gift, taker)
            if (result == null && gift in placed) reader.preview(gift.reading)
            result?.let(answer)
        }
        val inside = if (solved) gifts else placed
        val next = if (hint.visible) picked ?: gifts.firstOrNull { it !in placed } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp)) {
                for (taker in takers) {
                    val lit = over == taker || next?.taker == taker || picked != null && !solved
                    Column(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[taker] = it.boundsInRoot() }.clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Color(0xFFCBE8F6), Color(0xFFE7F0C8))))
                        .border(if (lit) 5.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(20.dp))
                        .answerClick(onPreview = { reader.preview(taker.reading) }) { picked?.let { hand(it, taker) } ?: reader.preview(taker.reading) }.padding(6.dp).testTag("taker-$taker"),
                        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                        Image(pictures.getValue(taker.picture), null, Modifier.fillMaxWidth().weight(1f), Alignment.BottomCenter)
                        Line(taker.reading.text, 21.sp, lines = 1)
                        Column(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(5.dp)) {
                            for (gift in inside) if (gift.taker == taker) Column(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 150.dp).background(Color.White, RoundedCornerShape(12.dp)).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Heap(pictures.getValue("orange"), gift.size, Modifier.fillMaxWidth().weight(1f))
                                Line(gift.reading.text, 14.sp, lines = 1)
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(cards.indices.toList(), { cards[it] !in placed }, 104.dp, 2) { i, modifier ->
                val gift = cards[i]
                DragCard("gift-$gift", gift.reading, picked == gift || next == gift, if (missed == gift) shake.value else 0f, places, reader, { over = it }, { hand(gift, it) }, { pick(gift); reader.preview(gift.reading) }, modifier) {
                    Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Heap(pictures.getValue("orange"), gift.size, Modifier.fillMaxWidth().weight(1f))
                        Line(gift.reading.text, 17.sp, lines = 1)
                    }
                }
            }
        }
    }
}

/** The wheel of the seven years. Each kind of year is painted where it belongs. */
internal class WheelRound(random: Random) : Challenge {
    val cards = Kind.entries.shuffled(random)
    override val question = wheelQuestion
    override val source = "בחרו צבע וצבעו את שנות השמיטה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading } + Year.entries.map { it.reading }
    override val completionReading get() = Reading("ה|גל|גל מ|לא!", "ha|ɡal|ɡˈal ma|lˈe")
    override val missReading get() = otherYear
    override val varietyKey get() = "wheel$cards"
    override val hint = TimedHint(6000)
    override val minimumHeight = 620.dp
    override val progressValue get() = painted.size

    internal var painted by mutableStateOf(emptySet<Year>())
        private set
    internal var brush by mutableStateOf<Kind?>(null)
        private set
    private var missed by mutableStateOf<Kind?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun left(kind: Kind) = Year.entries.count { it.kind == kind && it !in painted }

    internal fun pick(kind: Kind) {
        hint.dismiss()
        brush = kind
    }

    internal fun paint(year: Year, kind: Kind): Boolean? {
        if (year in painted) return null
        hint.dismiss()
        brush = kind
        if (year.kind != kind) {
            missed = kind
            attempt++
            return false
        }
        painted = painted + year
        if (left(kind) == 0) brush = null
        return if (painted.size == Year.entries.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        cards.getOrNull(index)?.takeIf { left(it) > 0 }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(cards.map { it.picture })
        val places = remember { mutableStateMapOf<Year, Rect>() }
        var over by remember { mutableStateOf<Year?>(null) }
        val shake = rememberShake(attempt)
        fun put(year: Year, kind: Kind) {
            if (solved) return
            val result = paint(year, kind)
            if (result == null) reader.preview(year.reading)
            result?.let(answer)
        }
        val inside = if (solved) Year.entries.toSet() else painted
        val next = if (hint.visible) brush ?: cards.first { left(it) > 0 } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                val side = minOf(maxWidth, maxHeight)
                Box(Modifier.size(side), Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val turn = 360f / 7
                        drawCircle(Color(0xFF6B4225))
                        for (year in Year.entries) {
                            val color = if (year in inside) Color(year.kind.color) else Color(0xFFFFF6E0)
                            val inset = size.width * 0.03f
                            drawArc(color, -90f - turn / 2 + turn * year.ordinal, turn, true, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2))
                            val a = (-90 - turn / 2 + turn * year.ordinal) * PI.toFloat() / 180
                            drawLine(Color(0xFF6B4225), center, center + Offset(cos(a), sin(a)) * (size.width / 2), size.width * 0.012f)
                        }
                        drawCircle(Color(0xFF6B4225), size.width * 0.13f)
                        drawCircle(Color(0xFFE9C58E), size.width * 0.11f)
                    }
                    Line("שמיטה", 15.sp, lines = 1)
                    for (year in Year.entries) {
                        val a = (-90 + 360f / 7 * year.ordinal) * PI.toFloat() / 180
                        val lit = over == year || next?.let { year.kind == it && year !in painted } == true
                        Column(Modifier.absoluteOffset(x = side * 0.33f * cos(a), y = side * 0.33f * sin(a)).size(side * 0.25f).onGloballyPositioned { places[year] = it.boundsInRoot() }.clip(CircleShape)
                            .background(if (lit) Color(0x88FFC23C) else Color.Transparent).answerClick(onPreview = { reader.preview(year.reading) }) { brush?.let { put(year, it) } ?: reader.preview(year.reading) }.testTag("year-$year"),
                            Arrangement.Center, Alignment.CenterHorizontally) {
                            Line(year.letter, 25.sp, lines = 1)
                            if (year in inside) Image(pictures.getValue(year.kind.picture), null, Modifier.size(side * 0.12f))
                        }
                    }
                }
            }
            if (!solved) Hand(cards.indices.toList(), { left(cards[it]) > 0 }, 112.dp, 3) { i, modifier ->
                val kind = cards[i]
                DragCard("kind-$kind", kind.reading, brush == kind || next == kind, if (missed == kind) shake.value else 0f, places, reader, { over = it }, { put(it, kind) }, { pick(kind); reader.preview(kind.reading) }, modifier, paper = lerp(Color.White, Color(kind.color), 0.45f)) {
                    Column(Modifier.fillMaxSize().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(pictures.getValue(kind.picture), null, Modifier.weight(1f))
                        Line(kind.reading.text, 16.sp)
                    }
                }
            }
        }
    }
}

/** Fruits lie in a crate, and a finger that passes over them marks as many as belong to a gift. */
internal class CountRound(val shares: List<Share>) : Challenge {
    private val now get() = shares[minOf(at, shares.lastIndex)]
    override val question = countQuestion
    override val source = "העבירו אצבע על הפירות"
    override val autoReadings get() = listOf(shares[0].name, shares[0].part)
    // The same all along, so that the voice is not started again in the middle of the round.
    override val readings = shares.map { it.name + it.part } + shares.map { it.taker.reading }
    override val completionReading get() = allGiven
    override val missReading get() = tooMany
    override val varietyKey get() = shares.joinToString { "${it.need}/${it.total}" }
    override val hint = TimedHint(7000)
    override val minimumHeight = 620.dp
    override val progressValue get() = at

    internal var at by mutableIntStateOf(0)
        private set
    internal var marked by mutableStateOf(emptySet<Int>())
        private set

    internal fun mark(fruit: Int) {
        if (at < shares.size && fruit in 0 until now.total) {
            hint.dismiss()
            marked = marked + fruit
        }
    }

    internal fun unmark(fruit: Int) {
        hint.dismiss()
        marked = marked - fruit
    }

    /** The finger was lifted. Too few fruits wait for more. */
    internal fun rest(): Boolean? = when {
        marked.size < now.need -> null
        marked.size > now.need -> {
            marked = emptySet()
            false
        }
        else -> {
            marked = emptySet()
            at++
            if (at == shares.size) true else null
        }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(shares.map { it.taker.picture } + "orange")
        val share = if (solved) shares.last() else now
        fun lifted() {
            val before = at
            val result = rest()
            if (result != null) answer(result) else if (at != before) reader.preview(now.name + now.part)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().height(112.dp).background(Color.White, RoundedCornerShape(20.dp)).border(2.dp, Color(0xFFDFD5BF), RoundedCornerShape(20.dp)).answerClick(onPreview = { reader.preview(share.name + share.part) }) { reader.preview(share.name + share.part) }
                .padding(8.dp).testTag("share"), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Image(pictures.getValue(share.taker.picture), null, Modifier.fillMaxHeight())
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Line(share.name.text, 22.sp, lines = 1)
                    Line(share.part.text, 26.sp, color = Color(0xFFB4631F), lines = 1)
                }
                // The fruits that were marked, and all of them.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Line("${if (solved) share.need else marked.size}", 34.sp, Modifier.testTag("marked"), lines = 1)
                    Line("מתוך ${share.total}", 15.sp, lines = 1)
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                val columns = if (share.total == 120) 12 else if (share.total == 10) 5 else 10
                val rows = share.total / columns
                val cell = minOf((maxWidth - 20.dp) / columns, (maxHeight - 20.dp) / rows, 90.dp)
                Box(Modifier.background(Color(0xFF8A5B36), RoundedCornerShape(18.dp)).padding(10.dp)) {
                    // The finger counts from the left, and the fruits do not care.
                    Canvas(Modifier.size(cell * columns, cell * rows).testTag("crate").semantics { contentDescription = "${share.total}" }
                        .teaches("crate", !solved) { size -> listOf(0.5f, 2.5f).map { Offset(size.width * it / columns, size.height / rows / 2) } }.pointerInput(solved, at) {
                        if (solved) return@pointerInput
                        fun fruit(p: Offset) = if (p.x < 0 || p.y < 0 || p.x >= size.width || p.y >= size.height) -1 else (p.y / size.height * rows).toInt() * columns + (p.x / size.width * columns).toInt()
                        awaitEachGesture {
                            val down = awaitPointerEvent().changes.first()
                            if (!down.pressed) return@awaitEachGesture
                            down.consume()
                            val first = fruit(down.position)
                            val again = first in marked
                            if (again) unmark(first) else mark(first)
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                // A fast finger does not jump over fruits.
                                val steps = 1 + ((change.position - change.previousPosition).getDistance() / (size.width / columns / 3f)).toInt()
                                if (!again) for (step in 1..steps) mark(fruit(change.previousPosition + (change.position - change.previousPosition) * (step / steps.toFloat())))
                                change.consume()
                            }
                            lifted()
                        }
                    }) {
                        val side = size.width / columns
                        for (i in 0 until share.total) {
                            val on = if (solved) i < share.need else i in marked
                            val at = Offset(side * (i % columns), side * (i / columns))
                            val hinted = hint.visible && i < share.need
                            if (on || hinted) drawRoundRect(if (on) Color(0xFFFFE36B) else Color(0x66FFE36B), at, Size(side, side), CornerRadius(side * 0.2f))
                            val inset = side * if (on) 0.04f else 0.09f
                            drawImage(pictures.getValue("orange"), dstOffset = IntOffset((at.x + inset).roundToInt(), (at.y + inset).roundToInt()),
                                dstSize = IntSize((side - inset * 2).roundToInt(), (side - inset * 2).roundToInt()), alpha = if (on || marked.isEmpty()) 1f else 0.75f)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                for ((i, one) in shares.withIndex()) {
                    val done = solved || i < at
                    Box(Modifier.weight(1f).height(38.dp).background(if (done) Color(0xFF3FA35B) else Color(0x18000000), RoundedCornerShape(10.dp)), Alignment.Center) {
                        Line(if (done) "${one.need} מתוך ${one.total}" else "${i + 1}", 16.sp, color = if (done) Color.White else Color(0xFF7A6A52), lines = 1)
                    }
                }
            }
        }
    }
}

/** What is done today with a [basket] in a kitchen, deed after deed. */
internal class KitchenRound(val basket: Basket, random: Random) : Challenge {
    val cards = (basket.deeds + basket.extra).shuffled(random)
    override val question = kitchenQuestion
    override val source = "לא כל הקלפים נחוצים. אומרים את הנוסח המלא מהסידור"
    override val autoReadings get() = listOf(basket.title)
    override val readings get() = cards.map { it.reading }
    override val completionReading get() = ready
    override val missReading get() = if (missed == basket.extra) basket.reason else before + next().reading
    override val varietyKey get() = "$basket$cards"
    override val hint = TimedHint(7000)
    override val minimumHeight = 640.dp
    override val progressValue get() = done.size

    internal var done by mutableStateOf(emptyList<Deed>())
        private set
    private var missed by mutableStateOf<Deed?>(null)
    private var attempt by mutableIntStateOf(0)

    private fun next() = basket.deeds.first { it !in done }

    internal fun act(deed: Deed): Boolean? {
        if (deed in done) return null
        hint.dismiss()
        if (!basket.fits(deed, done)) {
            missed = deed
            attempt++
            return false
        }
        done = done + deed
        return if (done.size == basket.deeds.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = cards.getOrNull(index)?.let(::act)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((cards.map { it.picture } + listOf("tomato", "siddur", "notebook")).distinct())
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun give(deed: Deed) {
            if (solved) return
            val result = act(deed)
            if (result == null) reader.preview(deed.reading)
            result?.let(answer)
        }
        val past = if (solved) basket.deeds else done
        val cut by animateFloatAsState(if (Deed.CUT in past) 1f else 0f, tween(700), label = "cut")
        val paid by animateFloatAsState(if (Deed.REDEEM in past) 1f else 0f, tween(800), label = "coin")
        val came by animateFloatAsState(if (Deed.GIVE in past) 1f else 0f, tween(900), label = "poor")
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Line(basket.title.text, 21.sp, Modifier.fillMaxWidth().background(Color(0xFF4B8B3B), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(basket.title) }) { reader.preview(basket.title) }
                .padding(vertical = 6.dp).testTag("title"), Color.White, 1)
            // The scene has a left and a right of its own.
            Box(Modifier.fillMaxWidth().weight(1f)) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).onGloballyPositioned { places[Unit] = it.boundsInRoot() }.border(if (over) 5.dp else 0.dp, if (over) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(24.dp))
                .testTag("kitchen")) {
                val w = maxWidth
                val h = maxHeight
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xFFE4F2EF))
                    val tile = size.height / 9
                    for (y in 0..5) for (x in 0..(size.width / tile).toInt()) drawRoundRect(Color(0xFFF7FCFB), Offset(x * tile + 2, y * tile + 2), Size(tile - 4, tile - 4), CornerRadius(5f))
                    drawRect(Color(0xFFB98A5A), Offset(0f, size.height * 0.62f), Size(size.width, size.height * 0.38f))
                    drawRect(Color(0xFFD8AE7E), Offset(0f, size.height * 0.62f), Size(size.width, size.height * 0.035f))
                }
                if (came > 0) Image(pictures.getValue("poor_man"), null, Modifier.absoluteOffset(x = w * (1f - 0.54f * came), y = h * 0.28f).size(h * 0.34f))
                // The basket is on the right, and what is separated from it on a board on the left.
                val pile = minOf(w * 0.52f, h * 0.62f)
                Box(Modifier.absoluteOffset(x = w * 0.96f - pile, y = h * 0.9f - pile * 0.8f).size(pile, pile * 0.8f)) {
                    val fruit = pile * 0.27f
                    for ((row, count) in listOf(2, 3, 4).withIndex()) for (i in 0 until count) Image(pictures.getValue("tomato"), null, Modifier.absoluteOffset(x = pile * 0.5f + fruit * 0.82f * (i - (count - 1) / 2f) - fruit / 2, y = fruit * 0.62f * row).size(fruit))
                    Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(pile * 0.3f)) {
                        drawRoundRect(Color(0xFFB5772F), cornerRadius = CornerRadius(size.height * 0.3f))
                        for (i in 1..9) drawLine(Color(0xFF8A5620), Offset(size.width * i / 10, size.height * 0.1f), Offset(size.width * i / 10, size.height * 0.9f), 4f)
                        drawRoundRect(Color(0xFFD49A52), size = Size(size.width, size.height * 0.22f), cornerRadius = CornerRadius(size.height * 0.1f))
                    }
                }
                val board = minOf(w * 0.36f, h * 0.5f)
                Canvas(Modifier.absoluteOffset(x = w * 0.04f, y = h * 0.74f).size(board, h * 0.15f)) { drawRoundRect(Color(0xFFF0D3A2), cornerRadius = CornerRadius(20f)); drawRoundRect(Color(0xFFC79A5B), cornerRadius = CornerRadius(20f), style = Stroke(5f)) }
                if (cut > 0) Image(pictures.getValue(if (Deed.WRAP in past) "wrapped" else "tomato"), null, Modifier.absoluteOffset(x = w * 0.04f + board * 0.28f + w * 0.4f * (1 - cut), y = h * 0.82f - board * 0.42f - h * 0.2f * sin(PI.toFloat() * cut)).size(board * 0.42f))
                if (Deed.SAY in past) for ((text, left) in listOf(Gift.FIRST.reading to false, (if (basket.poor) Gift.POOR.reading else Gift.SECOND.reading) to true)) {
                    Line("${if (left) "בדרום" else "בצפון"}: ${text.text}", 13.sp, Modifier.absoluteOffset(x = w * 0.96f - pile + if (left) (-6).dp else pile * 0.52f, y = h * 0.9f - pile * 0.19f).width(pile * 0.5f).background(Color(0xFFFFF3C4), RoundedCornerShape(7.dp)).padding(2.dp), lines = 2)
                }
                val book = minOf(w * 0.2f, h * 0.24f)
                for ((i, deed) in listOf(Deed.BLESS, Deed.SAY).withIndex()) if (deed in past) Image(pictures.getValue(deed.picture), null, Modifier.absoluteOffset(x = w * 0.05f + book * 1.1f * i, y = h * 0.62f - book).size(book))
                if (paid > 0) Image(pictures.getValue("coin"), null, Modifier.absoluteOffset(x = w * 0.42f, y = h * (0.45f + 0.24f * paid)).size(h * 0.13f).graphicsLayer { rotationY = 720 * paid })
            }
            } }
            if (!solved) Hand(cards.indices.toList(), { cards[it] !in past }, 100.dp, 3) { i, modifier ->
                val deed = cards[i]
                ThingCard("deed-$deed", deed.picture, deed.reading, pictures, hint.visible && next() == deed, if (missed == deed) shake.value else 0f, places, reader, { over = it != null }, { give(deed) }, { give(deed) }, modifier)
            }
        }
    }
}

/** Produce from the land, from abroad, from a year of שמיטה or from a doubt, and what each asks for. */
internal class FieldRound(val produce: List<Produce>) : Challenge {
    override val question = fieldQuestion
    override val source = "קראו מאיפה הגיע כל ארגז"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = produce.map { it.reading } + Duty.entries.map { it.reading }
    override val completionReading get() = allGiven
    override val missReading get() = missed?.reason
    override val varietyKey get() = produce.sorted().toString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 620.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Produce>())
        private set
    internal var picked by mutableStateOf<Produce?>(null)
        private set
    private var missed by mutableStateOf<Produce?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(one: Produce) {
        hint.dismiss()
        picked = if (picked == one) null else one
    }

    internal fun put(one: Produce, duty: Duty): Boolean? {
        if (one in placed) return null
        hint.dismiss()
        picked = null
        if (one.duty != duty) {
            missed = one
            attempt++
            return false
        }
        placed = placed + one
        return if (placed.size == produce.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        produce.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(produce.map { it.picture })
        val places = remember { mutableStateMapOf<Duty, Rect>() }
        var over by remember { mutableStateOf<Duty?>(null) }
        val shake = rememberShake(attempt)
        fun give(one: Produce, duty: Duty) {
            if (solved) return
            val result = put(one, duty)
            if (result == null && one in placed) reader.preview(one.reading)
            result?.let(answer)
        }
        val inside = if (solved) produce else placed
        val next = if (hint.visible) picked ?: produce.firstOrNull { it !in placed } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            for (duty in Duty.entries) {
                val lit = over == duty || next?.duty == duty || picked != null && !solved
                Column(Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { places[duty] = it.boundsInRoot() }.clip(RoundedCornerShape(18.dp)).background(Color(duty.color).copy(alpha = 0.3f))
                    .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(duty.color), RoundedCornerShape(18.dp))
                    .answerClick(onPreview = { reader.preview(duty.reading) }) { picked?.let { give(it, duty) } ?: reader.preview(duty.reading) }.testTag("duty-$duty")) {
                    Line(duty.reading.text, 20.sp, Modifier.fillMaxWidth().background(Color(duty.color)).padding(vertical = 5.dp), Color.White, 1)
                    Row(Modifier.fillMaxWidth().weight(1f).padding(6.dp), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                        for (one in inside) if (one.duty == duty) Heap(pictures.getValue(one.picture), 3, Modifier.width(120.dp).fillMaxHeight())
                    }
                }
            }
            if (!solved) Hand(produce.indices.toList(), { produce[it] !in placed }, 96.dp, 3) { i, modifier ->
                val one = produce[i]
                DragCard("produce-$one", one.reading, picked == one || next == one, if (missed == one) shake.value else 0f, places, reader, { over = it }, { give(one, it) }, { pick(one); reader.preview(one.reading) }, modifier) {
                    Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(pictures.getValue(one.picture), null, Modifier.weight(1f))
                        Line(one.reading.text, 15.sp)
                    }
                }
            }
        }
    }
}
