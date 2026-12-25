package com.doradsoft.ulpan.recycling

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.emotions.Emotion
import com.doradsoft.ulpan.emotions.boy
import com.doradsoft.ulpan.emotions.children
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** The places of the yard, with the rule that is read after something wrong was brought there. Keep in sync with SwiftUI. */
internal enum class Bin(val reading: Reading, val rule: Reading, val picture: String, val color: Color, val cover: String? = null) {
    GREEN(Reading("ה|פח ה|י|רוק", "ha|pˈaχ ha|ja|ʁˈok"), Reading("ב|י|רוק: מה ש|לא מ|מח|ז|רים", "ba|ja|ʁˈok mˈa ʃe|lˈo me|maχ|ze|ʁˈim"),
        "object_bin_green", Color(0xFF3E9A4B), "object_cover_green"),
    ORANGE(Reading("ה|פח ה|כ|תום", "ha|pˈaχ ha|ka|tˈom"), Reading("ב|כ|תום: א|רי|זות רי|קות", "ba|ka|tˈom ʔa|ʁi|zˈot ʁe|kˈot"),
        "object_bin_orange", Color(0xFFF08A24), "object_cover_orange"),
    BLUE(Reading("ה|פח ה|כ|חול", "ha|pˈaχ ha|ka|χˈol"), Reading("ב|כ|חול: ני|יר נ|קי", "ba|ka|χˈol ne|jˈaʁ na|kˈi"),
        "object_bin_blue", Color(0xFF2F78C8), "object_cover_blue"),
    PURPLE(Reading("ה|פח ה|ס|גול", "ha|pˈaχ ha|sa|ɡˈol"),
        Reading("ב|ס|גול: בק|בו|קים ו|צנ|צ|נות מ|זכו|כית", "ba|sa|ɡˈol bak|bu|kˈim ve|tsin|tsa|nˈot mi|zχu|χˈit"),
        "object_bin_purple", Color(0xFF8A5CB8), "object_cover_purple"),
    PRUNE(Reading("ע|ר|מת ה|ג|זם", "ʔa|ʁe|mˈat ha|ɡˈe|zem"), Reading("ב|ג|זם: ע|נ|פים ו|ע|לים", "ba|ɡˈe|zem ʔa|na|fˈim ve|ʔa|lˈim"),
        "object_bin_prune", Color(0xFF5E8F3C)),
    DEPOSIT(Reading("פי|ק|דון", "pi|ka|dˈon"), Reading("ב|פי|ק|דון: מ|כ|לי שתי|יה עם תו", "ba|pi|ka|dˈon me|χa|lˈej ʃti|jˈa ʔˈim tˈav"),
        "object_bin_deposit", Color(0xFF2B8F6B)),
    CARTON(Reading("קר|טו|ני|יה", "kaʁ|to|ni|jˈa"), Reading("ב|קר|טו|ני|יה: קר|טו|נים גדו|לים", "ba|kaʁ|to|ni|jˈa kaʁ|to|nˈim ɡdo|lˈim"),
        "object_bin_carton", Color(0xFF4E5866)),
    ELECTRIC(Reading("סו|ל|לות ו|חש|מל", "so|le|lˈot ve|χaʃ|mˈal"),
        Reading("כאן: סו|ל|לות ו|מכ|שי|רי חש|מל", "kˈan so|le|lˈot u|maχ|ʃi|ʁˈej χaʃ|mˈal"), "object_bin_electric", Color(0xFF5C6675)),
    /** Worn holy books are not waste, so their cabinet stands apart from the yard. */
    GENIZA(Reading("הג|ני|זה", "haɡ|ni|zˈa"), Reading("בג|ני|זה: ספ|רי קו|דש ו|דב|רי תו|רה", "baɡ|ni|zˈa siv|ʁˈej kˈo|deʃ ve|div|ʁˈej to|ʁˈa"),
        "object_geniza", Color(0xFF8A5A30)),
    /** A boy at a workbench, who takes things apart all the time. */
    HELPER(Reading("תנו לי ל|פ|רק", "tnˈu lˈi le|fa|ʁˈek"), Reading("זה לא צ|ריך פי|רוק", "zˈe lˈo tsa|ʁˈiχ pe|ʁˈuk"), "object_package", Color(0xFFE79D13)),
}

/** Something to sort. A thing with [parts] has to be taken apart first, and then has no [bin] of its own. */
internal class Thing(val id: String, val reading: Reading, val bin: Bin?, val parts: List<Thing> = emptyList(), picture: String = id) {
    val picture = "object_$picture"
    /** Where it goes from the tray. */
    val place = bin ?: Bin.HELPER
}

private val jarLid = Thing("jar_lid", Reading("מכ|סה מ|ת|כת", "miχ|sˈe ma|tˈe|χet"), Bin.ORANGE)
private val jarOpen = Thing("jar_open", Reading("צנ|צ|נת בלי מכ|סה", "tsin|tsˈe|net blˈi miχ|sˈe"), Bin.PURPLE)
private val cereal = Thing("cereal", Reading("קופ|סת ד|ג|נים", "kuf|sˈat da|ɡa|nˈim"), Bin.BLUE)

/** By the rules of the municipalities and of the recycling corporations in Israel. */
internal val things = listOf(
    Thing("peel", Reading("קלי|פת ב|נ|נה", "kli|pˈat ba|nˈa|na"), Bin.GREEN),
    Thing("bone", Reading("ע|צם", "ʔˈe|tsem"), Bin.GREEN),
    Thing("diaper", Reading("חי|תול", "χi|tˈul"), Bin.GREEN),
    Thing("wipe", Reading("מג|בון מ|שו|מש", "maɡ|vˈon me|ʃu|mˈaʃ"), Bin.GREEN),
    Thing("shards", Reading("כוס שבו|רה", "kˈos ʃvu|ʁˈa"), Bin.GREEN),
    Thing("mirror", Reading("מר|אה", "maʁ|ʔˈa"), Bin.GREEN),
    Thing("newspaper", Reading("עי|תון", "ʔi|tˈon"), Bin.BLUE),
    Thing("notebook", Reading("מח|ב|רת י|ש|נה", "maχ|bˈe|ʁet je|ʃa|nˈa"), Bin.BLUE),
    Thing("egg_carton", Reading("תב|נית בי|צים", "tav|nˈit bej|tsˈim"), Bin.BLUE),
    cereal,
    Thing("yogurt", Reading("ג|בי|ע יו|גורט", "ɡa|vˈi|a jˈo|ɡuʁt"), Bin.ORANGE),
    Thing("snack", Reading("ש|קית ח|טיף", "sa|kˈit χa|tˈif"), Bin.ORANGE),
    Thing("tin", Reading("קופ|סת שי|מו|רים", "kuf|sˈat ʃi|mu|ʁˈim"), Bin.ORANGE),
    Thing("milk_carton", Reading("קר|טון ח|לב", "kaʁ|tˈon χa|lˈav"), Bin.ORANGE),
    Thing("juice", Reading("קר|טון מיץ", "kaʁ|tˈon mˈits"), Bin.ORANGE),
    Thing("soap", Reading("בק|בוק ס|בון", "bak|bˈuk sa|bˈon"), Bin.ORANGE),
    Thing("oil", Reading("בק|בוק ש|מן ז|ית", "bak|bˈuk ʃˈe|men zˈa|jit"), Bin.PURPLE),
    jarOpen,
    Thing("branches", Reading("ע|נ|פים", "ʔa|na|fˈim"), Bin.PRUNE),
    Thing("leaves", Reading("ע|לים י|ב|שים", "ʔa|lˈim je|ve|ʃˈim"), Bin.PRUNE),
    Thing("soda_bottle", Reading("בק|בוק שתי|יה", "bak|bˈuk ʃti|jˈa"), Bin.DEPOSIT),
    Thing("soda_can", Reading("פ|חית שתי|יה", "pa|χˈit ʃti|jˈa"), Bin.DEPOSIT),
    Thing("siddur", Reading("סי|דור ק|רו|ע", "si|dˈuʁ ka|ʁˈu|a"), Bin.GENIZA),
    Thing("chumash", Reading("חו|מש י|שן", "χu|mˈaʃ ja|ʃˈan"), Bin.GENIZA),
    Thing("sheet", Reading("דף פ|ר|שת ה|ש|בו|ע", "dˈaf pa|ʁa|ʃˈat ha|ʃa|vˈu|a"), Bin.GENIZA),
    Thing("battery", Reading("סו|ל|לה", "so|le|lˈa"), Bin.ELECTRIC),
    Thing("phone", Reading("ט|ל|פון י|שן", "tˈe|le|fon ja|ʃˈan"), Bin.ELECTRIC),
    Thing("radio", Reading("רד|יו מ|קול|קל", "ʁˈad|jo me|kul|kˈal"), Bin.ELECTRIC),
    Thing("bulb", Reading("נו|רה", "nu|ʁˈa"), Bin.ELECTRIC),
    Thing("jar", Reading("צנ|צ|נת", "tsin|tsˈe|net"), null, listOf(jarOpen, jarLid)),
    Thing("pizza_box", Reading("קופ|סת פי|צה", "kuf|sˈat pˈi|tsa"), null, listOf(
        Thing("pizza_base", Reading("תח|תית שמ|נו|נית", "taχ|tˈit ʃam|nu|nˈit"), Bin.GREEN),
        Thing("pizza_lid", Reading("מכ|סה קר|טון נ|קי", "miχ|sˈe kaʁ|tˈon na|kˈi"), Bin.BLUE))),
    Thing("cereal_bag", Reading("קופ|סה עם ש|קית", "kuf|sˈa ʔˈim sa|kˈit"), null, listOf(
        cereal, Thing("inner_bag", Reading("ש|קית רי|קה", "sa|kˈit ʁe|kˈa"), Bin.ORANGE)), "cereal"),
    Thing("package", Reading("קר|טון מש|לו|ח", "kaʁ|tˈon miʃ|lˈo|aχ"), null, listOf(
        Thing("flat_carton", Reading("קר|טון ג|דול", "kaʁ|tˈon ɡa|dˈol"), Bin.CARTON),
        Thing("foam", Reading("קל|קר", "kal|kˈaʁ"), Bin.ORANGE))),
)

private val sortQuestion = Reading("מיי|נו כל ד|בר ל|מ|קום ש|לו", "maj|nˈu kˈol da|vˈaʁ la|ma|kˈom ʃe|lˈo")
private val everythingSorted = Reading("ה|כול ב|מ|קום", "ha|kˈol ba|ma|kˈom")
private val takeApartFirst = Reading("קו|דם מ|פר|קים", "kˈo|dem me|faʁ|kˈim")
private val takenApart = Reading("פ|רק|נו", "pe|ʁˈak|nu")

private val babyThings = setOf("peel", "bone", "diaper", "newspaper", "notebook", "cereal", "yogurt", "snack", "tin", "branches", "leaves")
private val teenThings = setOf("shards", "mirror")
private val mainBins = listOf(Bin.ORANGE, Bin.BLUE, Bin.GREEN, Bin.PURPLE)

/** Four yards to clean. */
internal fun recyclingRounds(level: Difficulty, random: Random): List<RecyclingRound> {
    val used = mutableSetOf<String>()
    fun yard(bins: List<Bin>, count: Int, vararg whole: String): RecyclingRound {
        val dealt = whole.map { id -> things.first { it.id == id } }.toMutableList()
        fun add(from: Collection<Bin>) {
            val pool = things.filter { it.bin in from && it !in dealt && (level != Difficulty.BABY || it.id in babyThings) &&
                (level == Difficulty.TEEN || it.id !in teenThings) && dealt.none { whole -> whole.parts.any { part -> part.id == it.id } } }
            val thing = (pool.filter { it.id !in used }.ifEmpty { pool }).random(random)
            dealt += thing
            used += thing.id
        }
        // At least three places are needed, and the rest comes by chance, so counting does not give the last one away.
        val covered = dealt.flatMap { it.parts }.mapNotNull { it.bin }
        for (bin in (bins - covered.toSet()).sortedByDescending { it.ordinal >= Bin.DEPOSIT.ordinal || it == Bin.PRUNE }.take(if (level == Difficulty.BABY) 2 else 3)) add(listOf(bin))
        while (dealt.size < count) add(bins)
        return RecyclingRound(if (whole.isEmpty()) bins else bins + Bin.HELPER, dealt.shuffled(random))
    }
    return when (level) {
        Difficulty.BABY -> listOf(listOf(Bin.BLUE, Bin.GREEN), listOf(Bin.ORANGE, Bin.GREEN), listOf(Bin.ORANGE, Bin.BLUE), listOf(Bin.ORANGE, Bin.PRUNE)).map { yard(it, 3) }
        Difficulty.LITTLE -> List(4) { yard(mainBins + Bin.PRUNE, if (it < 2) 4 else 5) }
        Difficulty.BIG -> {
            val whole = listOf("jar", "pizza_box", "cereal_bag").shuffled(random)
            List(4) { yard(mainBins + Bin.DEPOSIT + Bin.PRUNE + if (it == 0) emptyList() else listOf(Bin.GENIZA), 5, whole[it % 3]) }
        }
        Difficulty.TEEN -> {
            val paper = listOf("pizza_box", "cereal_bag").shuffled(random)
            List(4) {
                if (it % 2 == 0) yard(mainBins + Bin.PRUNE + Bin.CARTON + Bin.ELECTRIC, 6, "package", if (it == 0) "jar" else paper[1])
                else yard(mainBins + Bin.DEPOSIT + Bin.PRUNE + Bin.GENIZA, 6, if (it == 1) paper[0] else "jar")
            }
        }
    }
}

internal class RecyclingRound(val bins: List<Bin>, val dealt: List<Thing>) : Challenge {
    private val total = dealt.sumOf { maxOf(1, it.parts.size) }
    private val names = dealt.flatMap { listOf(it) + it.parts }.map { it.reading }

    override val question = sortQuestion
    override val source = if (total > dealt.size) "מה שיש עליו מספריים נותנים לילד, והוא מפרק" else "גררו כל דבר אל הפח שלו"
    override val readings get() = names + bins.map { it.reading } + bins.map { it.rule } + takeApartFirst + takenApart
    override val completionReading get() = everythingSorted
    override val missReading get() = told
    override val varietyKey get() = dealt.joinToString(",") { it.id }
    override val hint = TimedHint(4200)
    override val minimumHeight = if (Bin.HELPER in bins) 720.dp else 600.dp
    override val progressValue get() = total - tray.count { it != null } + tray.count { it?.bin == null && it != null }

    /** The things that wait, each in its own spot. The empty spots at the end are for the parts of what is taken apart. */
    internal var tray by mutableStateOf(dealt + List(total - dealt.size) { null })
        private set
    internal var picked by mutableStateOf<Thing?>(null)
        private set
    /** What was brought to each place. */
    private var brought by mutableStateOf(emptyList<Bin>())
    /** The rule of the place where the last miss went, or the call to take a thing apart. */
    internal var told by mutableStateOf<Reading?>(null)
        private set
    private var missed by mutableStateOf<Thing?>(null)
    private var attempt by mutableIntStateOf(0)

    /** What the boy took apart last. */
    private var apart by mutableStateOf<Thing?>(null)

    internal fun pick(thing: Thing) {
        if (thing !in tray) return
        told = null
        picked = thing
    }

    /** The boy puts the parts back on the tray. */
    private fun split(thing: Thing) {
        val spots = listOf(tray.indexOf(thing)) + tray.indices.filter { tray[it] == null }.take(thing.parts.size - 1)
        tray = tray.mapIndexed { i, there -> spots.indexOf(i).let { if (it < 0) there else thing.parts[it] } }
        apart = thing
    }

    /** Returns false at the wrong place, and true when nothing is left. */
    internal fun bring(thing: Thing, bin: Bin): Boolean? {
        if (thing !in tray) return null
        hint.dismiss()
        picked = null
        if (thing.place != bin) {
            told = if (thing.bin == null) takeApartFirst else bin.rule
            missed = thing
            attempt++
            return false
        }
        told = null
        missed = null
        brought = brought + bin
        if (bin == Bin.HELPER) {
            split(thing)
            return null
        }
        tray = tray.map { it.takeIf { it != thing } }
        return if (tray.all { it == null }) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        tray.filterNotNull().getOrNull(index)?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember {
            (dealt.flatMap { listOf(it) + it.parts }.map { it.picture } + bins.flatMap { listOfNotNull(it.picture, it.cover) } + listOf("object_truck", "object_scissors", "object_package", "object_pizza_box"))
                .distinct().associateWith { checkNotNull(assets.illustration(it)) { it } }
        }
        val places = remember { mutableStateMapOf<Bin, Rect>() }
        var over by remember { mutableStateOf<Bin?>(null) }
        val hinted = if (hint.visible) picked ?: tray.firstOrNull { it != null } else null
        fun give(thing: Thing, bin: Bin) {
            if (thing !in tray) return
            val result = bring(thing, bin)
            if (result == null) reader.preview(if (bin == Bin.HELPER) takenApart else thing.reading)
            result?.let(answer)
        }
        val place: @Composable (Bin, Modifier) -> Unit = { bin, modifier ->
            Place(bin, pictures, open = over == bin || hinted?.place == bin, lit = hinted?.place == bin || picked != null && !solved,
                modifier.onGloballyPositioned { places[bin] = it.boundsInRoot() }.answerClick(enabled = !solved, onPreview = { reader.preview(bin.reading) }) {
                    val thing = picked
                    if (thing != null) give(thing, bin) else reader.preview(bin.reading)
                }.testTag("bin-${bin.name}").semantics { contentDescription = bin.reading.text })
        }
        val helper: @Composable (Modifier) -> Unit = { modifier ->
            Helper(pictures, lit = hinted?.place == Bin.HELPER || picked?.place == Bin.HELPER || over == Bin.HELPER || told == takeApartFirst,
                modifier.onGloballyPositioned { places[Bin.HELPER] = it.boundsInRoot() }.answerClick(onPreview = { reader.preview(Bin.HELPER.reading) }) {
                    val thing = picked
                    if (thing != null) give(thing, Bin.HELPER) else reader.preview(Bin.HELPER.reading)
                }.testTag("bin-HELPER").semantics { contentDescription = Bin.HELPER.reading.text })
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > 700.dp
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("yard")) {
                    val yard = bins - Bin.GENIZA - Bin.HELPER
                    val columns = if (maxWidth > maxHeight * 1.3f || yard.size < 3) yard.size else if (yard.size == 4) 2 else if (yard.size < 7) 3 else 4
                    val rows = yard.chunked(columns)
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFBFE6F5), Color(0xFFEFF9F4))))
                        // A fence at the back, and the pavement in front of it.
                        val ground = size.height * if (rows.size > 1) 0.3f else 0.52f
                        val board = size.width / 16
                        for (i in 0..15) drawRoundRect(if (i % 2 == 0) Color(0xFFD9B98A) else Color(0xFFCFAC7A), Offset(i * board + 1.dp.toPx(), ground * 0.42f),
                            Size(board - 2.dp.toPx(), ground), CornerRadius(board * 0.25f))
                        drawRect(Color(0xFF8DBB62), Offset(0f, ground * 0.94f), Size(size.width, size.height))
                        drawRect(Color(0xFFD5D2C8), Offset(0f, ground * 1.06f), Size(size.width, size.height))
                        for (i in 1..3) drawLine(Color(0xFFBDB9AD), Offset(0f, ground * 1.06f + (size.height - ground) * i / 4), Offset(size.width, ground * 1.06f + (size.height - ground) * i / 4), 1.5.dp.toPx())
                    }
                    Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
                        for (row in rows) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.Center) {
                            for (bin in row) place(bin, Modifier.weight(1f, fill = false).fillMaxWidth(if (row.size < columns) 0.96f else 1f).fillMaxHeight())
                        }
                    }
                    told?.takeIf { !solved }?.let {
                        Text(it.text, Modifier.align(Alignment.TopCenter).padding(8.dp).background(Color.White, RoundedCornerShape(14.dp))
                            .border(3.dp, bins.firstOrNull { bin -> bin.rule == it }?.color ?: Color(0xFFE79D13), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp).testTag("rule"), color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                            fontSize = 20.sp, lineHeight = 25.sp, textAlign = TextAlign.Center)
                    }
                    if (solved) Truck(pictures.getValue("object_truck"), maxWidth, minOf(maxHeight * 0.5f, maxWidth * 0.42f))
                }
                val geniza = Bin.GENIZA in bins
                // A narrow screen has the boy and the cabinet above the tray.
                if (!solved && !wide && Bin.HELPER in bins) Row(Modifier.fillMaxWidth().height(112.dp), Arrangement.spacedBy(8.dp)) {
                    helper(Modifier.weight(1f).fillMaxHeight())
                    if (geniza) place(Bin.GENIZA, Modifier.width(96.dp).fillMaxHeight())
                }
                if (!solved) Row(Modifier.fillMaxWidth().zIndex(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    if (wide && Bin.HELPER in bins) helper(Modifier.size(270.dp, 124.dp))
                    Tray(pictures, hinted, places, reader, { over = it }, ::give, Modifier.weight(1f).zIndex(1f))
                    if (wide && geniza) place(Bin.GENIZA, Modifier.size(96.dp, 124.dp))
                }
            }
        }
    }

    /** The boy cuts boxes all day, and opens what he gets at once. */
    @Composable
    private fun Helper(pictures: Map<String, ImageBitmap>, lit: Boolean, modifier: Modifier) {
        val clock = rememberSceneClock()
        // A new thing on the bench starts a new cut.
        val began = remember(apart) { clock.floatValue }
        val shape = RoundedCornerShape(20.dp)
        Box(modifier.clip(shape).background(Color(0xFFDDEFF6)).border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFF9CC3D3), shape)) {
            Canvas(Modifier.fillMaxSize()) {
                val time = clock.floatValue - began
                val turn = (time / 2.4f).toInt()
                val way = time / 2.4f - turn
                val jar = turn == 0 && apart?.picture == "object_jar"
                val picture = pictures.getValue(if (jar) "object_jar_open" else apart?.picture?.takeIf { turn == 0 } ?: if (turn % 2 == 0) "object_package" else "object_pizza_box")
                val h = size.height
                val top = h * 0.74f
                val r = h * 0.27f
                boy(children[2], (if (turn == 0 && apart != null) Emotion.HAPPY else Emotion.PROUD).face.pose, Offset(size.width - h * 0.52f, h * 0.4f + sin(time * 5) * h * 0.012f), r)
                drawRect(Color(0xFFB98452), Offset(0f, top), Size(size.width, h - top))
                drawRect(Color(0xFFD8A873), Offset(0f, top), Size(size.width, h * 0.05f))
                // The blades go down through the middle, and the halves fall apart.
                val side = h * 0.56f
                val broad = side * minOf(1f, picture.width.toFloat() / picture.height)
                val tall = broad * picture.height / picture.width
                val middle = size.width - h * 1.28f
                val gap = ((way - 0.55f) / 0.2f).coerceIn(0f, 1f) * h * 0.17f
                val shown = ((1 - way) / 0.12f).coerceIn(0f, 1f)
                for (half in 0..1) drawImage(picture, IntOffset(picture.width / 2 * half, 0), IntSize(picture.width / 2, picture.height),
                    IntOffset((middle - broad / 2 + broad / 2 * half + if (jar) 0f else if (half == 0) -gap else gap).toInt(), (top + h * 0.03f - tall).toInt()), IntSize((broad / 2).toInt() + 1, tall.toInt()), alpha = shown)
                // The lid of a jar is turned until it comes off.
                if (jar) {
                    val lid = pictures.getValue("object_jar_lid")
                    val off = ((way - 0.4f) / 0.35f).coerceIn(0f, 1f)
                    val wide = side * 0.6f * if (off == 0f) 0.93f + 0.07f * cos(way * 40f) else 1f
                    drawImage(lid, IntOffset.Zero, IntSize(lid.width, lid.height), IntOffset((middle - wide / 2 - off * side * 0.62f).toInt(), (top + h * 0.03f - side * (1.2f + 0.14f * sin(off * 3.14f) - 0.8f * off * off)).toInt()),
                        IntSize(wide.toInt(), (side * 0.6f * lid.height / lid.width).toInt()), alpha = shown)
                }
                val blades = pictures.getValue("object_scissors")
                val cut = (way / 0.55f).coerceAtMost(1f)
                val wide = h * 0.36f
                val snip = 0.75f + 0.25f * sin(time * 16)
                if (way < 0.62f && !jar) drawImage(blades, IntOffset.Zero, IntSize(blades.width, blades.height),
                    IntOffset((middle - wide * snip / 2).toInt(), (top - side - wide * 0.5f + cut * side * 0.75f).toInt()), IntSize((wide * snip).toInt(), wide.toInt()))
            }
            Text(Bin.HELPER.reading.text + "!", Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp), color = Color.White, fontFamily = Body,
                fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 21.sp, maxLines = 1)
        }
    }

    /** The truck comes for the bins when the yard is clean. */
    @Composable
    private fun BoxScope.Truck(picture: ImageBitmap, width: Dp, side: Dp) {
        val way = remember { Animatable(0f) }
        LaunchedEffect(Unit) { way.animateTo(1f, tween(1700, easing = LinearEasing)) }
        Image(picture, null, Modifier.align(AbsoluteAlignment.BottomLeft).size(side).graphicsLayer {
            translationX = width.toPx() - (width + side).toPx() * way.value
            translationY = sin(way.value * 60f) * 2.dp.toPx()
        })
    }

    @Composable
    private fun Place(bin: Bin, pictures: Map<String, ImageBitmap>, open: Boolean, lit: Boolean, modifier: Modifier) {
        val lift by animateFloatAsState(if (open) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 380f), label = "cover")
        val jump = remember { Animatable(0f) }
        val inside = brought.count { it == bin }
        LaunchedEffect(inside) {
            if (inside > 0) {
                jump.snapTo(1f)
                jump.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 260f))
            }
        }
        BoxWithConstraints(modifier, Alignment.BottomCenter) {
            val tall = minOf((maxHeight - 26.dp) * 0.84f, maxWidth * 1.12f)
            val wide = tall * (200f / 236f)
            Box(Modifier.padding(bottom = 27.dp).size(wide, tall).graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = 1f + jump.value * 0.12f + if (bin.cover == null) lift * 0.07f else 0f
                scaleY = 1f - jump.value * 0.12f + if (bin.cover == null) lift * 0.07f else 0f
            }) {
                Image(pictures.getValue(bin.picture), null, Modifier.fillMaxSize())
                // The cover turns on a hinge at the back.
                if (bin.cover != null) Image(pictures.getValue(bin.cover), null, Modifier.offset(y = -tall * 0.07f).size(wide, wide * 0.3f).graphicsLayer {
                    transformOrigin = TransformOrigin(0.97f, 0.88f)
                    rotationZ = lift * 62f
                })
            }
            Text(bin.reading.text, Modifier.background(if (lit) Color(0xFFFFE08A) else Paper, RoundedCornerShape(9.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
                color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 1)
        }
    }

    /** The things that wait. They are dragged to a place, or tapped and then brought there. */
    @Composable
    private fun Tray(
        pictures: Map<String, ImageBitmap>, hinted: Thing?, places: Map<Bin, Rect>, reader: BoardReader<Reading>, hover: (Bin?) -> Unit,
        give: (Thing, Bin) -> Unit, modifier: Modifier,
    ) {
        val shake = rememberShake(attempt)
        BoxWithConstraints(modifier.background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp)).border(2.dp, Color(0xFFC9AE80), RoundedCornerShape(20.dp)).padding(8.dp),
            Alignment.Center) {
            val columns = if (tray.size > 3 && maxWidth < 560.dp) (tray.size + 1) / 2 else tray.size
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (line in tray.indices.chunked(columns)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    for (spot in line) {
                        val thing = tray[spot]
                        val size = Modifier.weight(1f, fill = false).widthIn(max = if (columns < tray.size) 84.dp else 104.dp).aspectRatio(1f)
                        if (thing == null) Spacer(size) else key(thing) {
                            Card(thing, pictures, thing == hinted || thing == picked, if (thing == missed) shake.value else 0f, places, reader, hover, give, size)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Card(
        thing: Thing, pictures: Map<String, ImageBitmap>, lit: Boolean, shake: Float, places: Map<Bin, Rect>, reader: BoardReader<Reading>,
        hover: (Bin?) -> Unit, give: (Thing, Bin) -> Unit, modifier: Modifier,
    ) {
        DragCard("thing-${thing.id}", thing.reading, lit, shake, places, reader, hover, onDrop = { give(thing, it) },
            onTap = { pick(thing); reader.preview(thing.reading) }, modifier) {
            Image(pictures.getValue(thing.picture), null, Modifier.fillMaxSize(0.8f))
            if (thing.parts.isNotEmpty()) Image(pictures.getValue("object_scissors"), null, Modifier.align(AbsoluteAlignment.BottomLeft).padding(3.dp)
                .background(Color(0xFFFFE08A), RoundedCornerShape(10.dp)).padding(3.dp).fillMaxSize(0.28f))
        }
    }
}
