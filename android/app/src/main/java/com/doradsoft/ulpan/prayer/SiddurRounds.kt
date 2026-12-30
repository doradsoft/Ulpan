package com.doradsoft.ulpan.prayer

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.random.Random

private val orderQuestion = Reading("סד|רו ל|פי ה|ס|דר", "sad|ʁˈu le|fˈi ha|sˈe|deʁ")
private val whatFirst = Reading("מה בא קו|דם?", "mˈa bˈa kˈo|dem")
private val allOrdered = Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom")
private val packQuestion = Reading("ה|כי|נו את ה|סי|דור", "ha|χˈi|nu ʔˈet ha|si|dˈuʁ")
private val notToday = Reading("לא ה|יום", "lˈo ha|jˈom")
private val siddurReady = Reading("ה|סי|דור מו|כן!", "ha|si|dˈuʁ mu|χˈan")

/** One thing in an order, with a picture or with [words] that it is known by. */
internal class Step(val reading: Reading, val picture: String? = null, val words: Reading? = null)

/** The player puts the [steps] in their order: the day under a sky that goes on, or the parts of the prayer on the page of a siddur. */
internal class OrderRound(val steps: List<Step>, private val book: Boolean, random: Random) : Challenge {
    val cards = steps.indices.shuffled(random)
    override val question = orderQuestion
    override val source = if (book) "הסדר המשותף לכל העדות" else "מתחילים מהבוקר"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = steps.map { it.reading }
    override val completionReading get() = allOrdered
    override val missReading get() = whatFirst
    override val varietyKey get() = "${steps.size}$book$cards"
    override val hint = TimedHint(6000)
    override val minimumHeight = 640.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptySet<Int>())
        private set
    internal var picked by mutableIntStateOf(-1)
        private set
    private var missed by mutableIntStateOf(-1)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(step: Int) {
        hint.dismiss()
        picked = if (picked == step) -1 else step
    }

    internal fun put(step: Int, place: Int): Boolean? {
        if (step in placed || place in placed) return null
        hint.dismiss()
        picked = -1
        if (step != place) {
            missed = step
            attempt++
            return false
        }
        placed = placed + step
        return if (placed.size == steps.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        cards.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(steps.mapNotNull { it.picture }.distinct())
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun give(step: Int, place: Int) {
            if (solved) return
            val result = put(step, place)
            if (result == null && step in placed) reader.preview(steps[step].reading)
            result?.let(answer)
        }
        val next = if (hint.visible) steps.indices.first { it !in placed } else -1
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(22.dp)).background(Color(if (book) 0xFF2F4F8A else 0xFFFFFFFF)).padding(if (book) 8.dp else 0.dp)) {
                for ((i, step) in steps.withIndex()) {
                    val done = solved || i in placed
                    val lit = over == i || next == i || picked >= 0 && !done
                    val light = sky(i / (steps.size - 1f) * if (steps.last().picture == "bed_prayer") 0.95f else 0.38f)
                    Row(Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { places[i] = it.boundsInRoot() }
                        .background(if (book) Brush.horizontalGradient(listOf(Color(0xFFFFFAEB), Color(0xFFF3E6C6))) else Brush.horizontalGradient(listOf(light.second, light.first)))
                        .border(if (lit) 4.dp else 1.dp, if (lit) Color(0xFFE79D13) else Color(0x22000000))
                        .answerClick(onPreview = { reader.preview(if (done) step.reading else placeNames[i]) }) { if (picked >= 0) give(picked, i) else reader.preview(if (done) step.reading else placeNames[i]) }
                        .padding(horizontal = 12.dp, vertical = 4.dp).testTag("place-$i"), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Line("${i + 1}", 22.sp, Modifier.background(Color(0xFFFFE36B), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 2.dp))
                        if (done) {
                            step.picture?.let { Image(pictures.getValue(it), null, Modifier.fillMaxHeight().aspectRatio(1.2f).background(Color(0xE6FFFFFF), RoundedCornerShape(12.dp)).padding(3.dp)) }
                            Column(Modifier.weight(1f), Arrangement.Center) {
                                Line(step.reading.text, 20.sp, if (book) Modifier else Modifier.background(Color(0xE6FFFFFF), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 3.dp), lines = 1)
                                step.words?.let { Line("${it.text}…", 16.sp, color = Color(0xFF7A5A2E), lines = 1) }
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(cards, { it !in placed }, if (book) 62.dp else 104.dp, if (book) 2 else 3) { step, modifier ->
                val item = steps[step]
                DragCard("step-$step", item.reading, picked == step || next == step, if (missed == step) shake.value else 0f, places, reader, { over = it }, { give(step, it) },
                    { pick(step); reader.preview(item.reading) }, modifier, words = item.picture == null) {
                    Column(Modifier.padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        item.picture?.let { Image(pictures.getValue(it), null, Modifier.weight(1f)) }
                        Line(item.reading.text, 16.sp)
                    }
                }
            }
        }
    }
}

/** The cards that wait below the board. A used card leaves its place empty. */
@Composable
internal fun Hand(cards: List<Int>, shown: (Int) -> Boolean, height: Dp, narrow: Int, card: @Composable (Int, Modifier) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f)) {
    val columns = if (maxWidth > 620.dp) minOf(cards.size, 6) else narrow
    val width = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 220.dp)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        for (row in cards.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in row) Box(Modifier.size(width, height)) { if (shown(i)) card(i, Modifier.fillMaxSize()) }
        }
    }
}

/** An open siddur. */
internal fun DrawScope.openBook() {
    drawRoundRect(Color(0xFF2F4F8A), size = size, cornerRadius = CornerRadius(18.dp.toPx()))
    val edge = 7.dp.toPx()
    val half = size.width / 2
    for (left in listOf(true, false)) {
        val x = if (left) edge else half
        val wide = half - edge
        drawRoundRect(Color(0xFFE5D3A6), Offset(x, edge), Size(wide, size.height - edge * 2), CornerRadius(10.dp.toPx()))
        drawRoundRect(Brush.horizontalGradient(if (left) listOf(Color(0xFFFFFAEB), Color(0xFFFFFAEB), Color(0xFFE9D9B2)) else listOf(Color(0xFFE9D9B2), Color(0xFFFFFAEB), Color(0xFFFFFAEB)), x, x + wide),
            Offset(x, edge), Size(wide, size.height - edge * 2 - 4.dp.toPx()), CornerRadius(10.dp.toPx()))
    }
}

/** The player packs the siddur of one [day] with every part that the day adds. */
internal class PackRound(val day: SpecialDay, random: Random) : Challenge {
    val cards = Extra.entries.shuffled(random)
    override val question = packQuestion
    override val source = "מה מוסיפים היום? אין היום מועד נוסף"
    override val autoReadings get() = listOf(day.reading)
    override val readings get() = cards.map { it.reading }
    override val completionReading get() = siddurReady
    override val missReading get() = notToday
    override val varietyKey get() = day.name
    override val hint = TimedHint(6000)
    override val minimumHeight = 600.dp
    override val progressValue get() = packed.size

    internal var packed by mutableStateOf(emptyList<Extra>())
        private set
    private var missed by mutableStateOf<Extra?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pack(extra: Extra): Boolean? {
        if (extra in packed) return null
        hint.dismiss()
        if (extra !in day.extras) {
            missed = extra
            attempt++
            return false
        }
        packed = packed + extra
        return if (packed.size == day.extras.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = cards.getOrNull(index)?.let(::pack)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf(day.picture))
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun give(extra: Extra) {
            if (solved) return
            val result = pack(extra)
            if (result == null) reader.preview(extra.reading)
            result?.let(answer)
        }
        val inside = if (solved) day.extras.toList() else packed
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f).testTag("siddur").onGloballyPositioned { places[Unit] = it.boundsInRoot() }, Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    openBook()
                    if (over) drawRoundRect(Color(0xFFE79D13), size = size, cornerRadius = CornerRadius(18.dp.toPx()), style = Stroke(5.dp.toPx()))
                }
                Row(Modifier.fillMaxSize().padding(16.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight().answerClick(onPreview = { reader.preview(day.reading) }) { reader.preview(day.reading) }.padding(6.dp).testTag("day"),
                        Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                        Image(pictures.getValue(day.picture), null, Modifier.sizeIn(maxWidth = 130.dp, maxHeight = 130.dp).weight(1f, fill = false))
                        Line(day.reading.text, 25.sp)
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().padding(start = 12.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                        for (i in day.extras.indices) {
                            val extra = inside.getOrNull(i)
                            Box(Modifier.fillMaxWidth().heightIn(max = 84.dp).weight(1f, fill = false).fillMaxHeight().background(if (extra == null) Color(0x14000000) else Color(0xFF3FA35B), RoundedCornerShape(12.dp))
                                .border(2.dp, if (extra == null) Color(0xFFCBB684) else Color(0xFF2E8B45), RoundedCornerShape(12.dp)).testTag("pocket-$i"), Alignment.Center) {
                                if (extra != null) Line(extra.reading.text, 19.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(cards.indices.toList(), { cards[it] !in packed }, 66.dp, 2) { i, modifier ->
                val extra = cards[i]
                DragCard("page-$extra", extra.reading, hint.visible && extra in day.extras, if (missed == extra) shake.value else 0f, places, reader, { over = it != null }, { give(extra) }, { give(extra) }, modifier, words = true) {
                    Line(extra.reading.text, 19.sp)
                }
            }
        }
    }
}

private val sheets = listOf(1..10, 11..19)
private val whereQuestion = Reading("ב|אי|זו בר|כה?", "be|ʔˈej|zo bʁa|χˈa")
private val whatQuestion = Reading("מה מו|סי|פים?", "mˈa mo|si|fˈim")
private val prayerReady = Reading("הת|פי|לה מו|כ|נה!", "hat|fi|lˈa mu|χa|nˈa")

/**
 * The nineteen blessings of a weekday Amidah on two pages. The player puts every slip on its blessing. Without a [day] all the [slips] have a place,
 * and with a day only its own.
 */
internal class AmidahRound(val day: AmidahDay?, val slips: List<Slip>) : Challenge {
    val needed = slips.filter { day == null || it in day.slips }
    override val question = if (day == null) whereQuestion else whatQuestion
    override val source = when {
        Slip.LEADER in slips -> "שליח הציבור אומר עננו כברכה לעצמה בין גאולה לרפואה"
        day == null -> "הניחו כל תוספת על הברכה שלה"
        else -> "תפילה של יום חול בארץ ישראל"
    }
    override val autoReadings get() = listOfNotNull(day?.reading)
    override val readings get() = slips.map { it.reading } + amidah
    override val completionReading get() = prayerReady
    override val missReading get() = told
    override val varietyKey get() = "$day${if (day == null) needed.sorted() else ""}"
    override val hint = TimedHint(8000)
    override val minimumHeight = 680.dp
    override fun minimumHeightFor(width: Dp) = if (width < 600.dp && slips.size > 4) 808.dp else minimumHeight
    override val progressValue get() = placed.size

    internal var currentPage by mutableIntStateOf(0)
        private set

    private var pageOnWideScreen by mutableStateOf(false)
    override val wideHeaderAction: @Composable (Modifier) -> Unit = { modifier ->
        Pressable(modifier.height(44.dp), Color.White, Teal, tag = "amidah-layout",
            onClick = { pageOnWideScreen = !pageOnWideScreen }) {
            val label = if (pageOnWideScreen) "שני עמודים" else "דפדוף"
            Line(label, 16.sp, Modifier.fillMaxSize().wrapContentHeight().semantics {
                contentDescription = if (pageOnWideScreen) "הצגת שני עמודים יחד" else "מעבר לדפדוף בסידור"
            }, lines = 1)
        }
    }

    internal fun setPage(index: Int) {
        if (index in sheets.indices) currentPage = index
    }

    internal val suggestedSlip: Slip?
        get() = picked?.takeIf { it in needed } ?: needed.firstOrNull { it !in placed }

    internal fun showHintPage() {
        val blessing = suggestedSlip?.blessings?.firstOrNull() ?: return
        setPage(sheets.indexOfFirst { blessing in it })
    }

    internal var placed by mutableStateOf(emptyMap<Slip, Int>())
        private set
    internal var picked by mutableStateOf<Slip?>(null)
        private set
    private var told by mutableStateOf<Reading?>(null)
    private var missed by mutableStateOf<Slip?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(slip: Slip) {
        hint.dismiss()
        picked = if (picked == slip) null else slip
    }

    /** [blessing] counts from 1. */
    internal fun put(slip: Slip, blessing: Int): Boolean? {
        if (slip in placed) return null
        hint.dismiss()
        picked = null
        if (slip !in needed || blessing !in slip.blessings) {
            told = if (slip in needed) amidah[blessing - 1] else notToday
            missed = slip
            attempt++
            return false
        }
        placed = placed + (slip to blessing)
        return if (placed.size == needed.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        slips.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun give(slip: Slip, blessing: Int) {
            if (solved) return
            val result = put(slip, blessing)
            if (result == null && slip in placed) reader.preview(slip.reading)
            result?.let(answer)
        }
        val next = if (hint.visible) suggestedSlip else null
        val here = if (solved) needed.associateWith { placed[it] ?: it.blessings.first() } else placed
        val pairs = LocalPairs.current
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
            if (day != null) Line(day.reading.text, 21.sp, Modifier.fillMaxWidth().background(Color(0xFFFFE36B), RoundedCornerShape(12.dp)).answerClick(onPreview = { reader.preview(day.reading) }) { reader.preview(day.reading) }
                .padding(vertical = 5.dp).testTag("day"), lines = 1)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                // ChallengeRounds pads the available window by 12 dp on each side.
                val paged = maxWidth + 24.dp < 600.dp || pageOnWideScreen
                LaunchedEffect(paged, next) {
                    pairs?.chosen = null
                    if (paged && next != null) showHintPage()
                }
                if (paged) {
                    FlipBook(sheets.size, currentPage, ::setPage, Modifier.fillMaxSize()) { index ->
                        Box(Modifier.fillMaxSize().background(Color(0xFF2F4F8A)).padding(7.dp)
                            .background(Brush.horizontalGradient(listOf(Color(0xFFFFFAEB), Color(0xFFF3E6C6))),
                                RoundedCornerShape(12.dp)).padding(5.dp)) {
                            Sheet(index, currentPage == index, here, over, next, places, reader, ::give)
                        }
                    }
                } else {
                    Canvas(Modifier.fillMaxSize()) { openBook() }
                    Row(Modifier.fillMaxSize().padding(12.dp).testTag("amidah-spread"), Arrangement.spacedBy(16.dp)) {
                        for (index in sheets.indices) Box(Modifier.weight(1f).fillMaxHeight()) {
                            Sheet(index, true, here, over, next, places, reader, ::give)
                        }
                    }
                }
            }
            if (!solved) Hand(slips.indices.toList(), { slips[it] !in placed }, 52.dp, 2) { i, modifier ->
                val slip = slips[i]
                DragCard("slip-$slip", slip.reading, picked == slip || next == slip, if (missed == slip) shake.value else 0f, places, reader, { over = it }, { give(slip, it) },
                    { pick(slip); reader.preview(slip.reading) }, modifier, words = true) { Line(slip.reading.text, 16.sp, Modifier.padding(horizontal = 4.dp)) }
            }
        }
    }

    @Composable
    private fun Sheet(
        index: Int, active: Boolean, here: Map<Slip, Int>, over: Int?, next: Slip?,
        places: MutableMap<Int, Rect>, reader: BoardReader<Reading>, give: (Slip, Int) -> Unit,
    ) {
        val origin = LocalPlacementOrigin.current
        Column(Modifier.fillMaxSize()) {
            for (n in sheets[index]) {
                val slip = here.entries.firstOrNull { it.value == n }?.key
                val lit = over == n || next?.blessings?.first() == n
                // DragCard and Pairs use game-root coordinates. A page is a nested ComposeView,
                // so its local row bounds need the viewport origin, and only one page can receive a drop.
                var local by remember { mutableStateOf(Rect.Zero) }
                if (active && local != Rect.Zero) DisposableEffect(n, origin, local) {
                    val target = local.translate(origin)
                    places[n] = target
                    onDispose { if (places[n] == target) places.remove(n) }
                }
                Row(Modifier.fillMaxWidth().weight(1f).padding(vertical = 1.dp)
                    .onGloballyPositioned { local = it.boundsInRoot() }
                    .background(Color(if (slip != null) 0xFFCDEBCF else if (lit) 0xFFFFE9A8 else 0x00FFFFFF), RoundedCornerShape(7.dp))
                    .border(if (lit) 3.dp else 1.dp, Color(if (lit) 0xFFE79D13 else 0x33A98B4A), RoundedCornerShape(7.dp))
                    .answerClick(enabled = active, onPreview = { reader.preview(amidah[n - 1]) }) {
                        picked?.let { give(it, n) } ?: reader.preview(amidah[n - 1])
                    }.padding(horizontal = 5.dp).testTag("blessing-$n"), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                    Line("$n", 13.sp, Modifier.widthIn(min = 15.dp), Color(0xFF9A7B3C), 1)
                    Line(amidah[n - 1].text, 16.sp, Modifier.weight(1f), lines = 1)
                    if (slip != null) Line(slip.reading.text, 14.sp, Modifier.weight(1.3f), Color(0xFF1E6B36), 1)
                }
            }
            if (index == sheets.lastIndex) Spacer(Modifier.weight(1f))
        }
    }
}
