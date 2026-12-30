package com.doradsoft.ulpan.feeding

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The tables of the restaurant, from right to left. */
internal enum class Diet(val reading: Reading, val menu: List<String>) {
    PLANTS(Reading("אוכ|לי צמ|חים", "ʔoχ|lˈej tsma|χˈim"), listOf("object_herb", "object_carrot", "organism_wheat")),
    MEAT(Reading("אוכ|לי ב|שר", "ʔoχ|lˈej ba|sˈaʁ"), listOf("object_fish", "object_meat", "object_mouse")),
    ALL(Reading("אוכ|לי כול", "ʔoχ|lˈej kˈol"), listOf("object_grapes", "object_worm", "object_egg")),
}

/** A guest and what it usually eats in nature. Every species belongs to one table without doubt. */
internal class Guest(
    val id: String, val reading: Reading, val diet: Diet, val foods: List<String>, val picture: String = "object_$id",
    /** Whether a drawing of its teeth tells the diet. Only land mammals with typical teeth qualify. */
    val teeth: Boolean = false,
)

internal val guests = listOf(
    Guest("cow", Reading("פ|רה", "pa|ʁˈa"), Diet.PLANTS, listOf("object_herb", "object_sprout", "organism_wheat"), teeth = true),
    Guest("sheep", Reading("כ|בש", "kˈe|ves"), Diet.PLANTS, listOf("object_sprout", "object_herb", "object_flower"), teeth = true),
    Guest("goat", Reading("עז", "ʔˈez"), Diet.PLANTS, listOf("object_herb", "object_flower", "object_sprout"), teeth = true),
    Guest("horse", Reading("סוס", "sˈus"), Diet.PLANTS, listOf("object_sprout", "object_apple", "organism_wheat"), "organism_horse", teeth = true),
    Guest("camel", Reading("ג|מל", "ɡa|mˈal"), Diet.PLANTS, listOf("object_herb", "organism_prickly_pear", "object_sprout"), teeth = true),
    Guest("deer", Reading("א|ייל", "ʔa|jˈal"), Diet.PLANTS, listOf("object_herb", "object_sprout", "object_flower"), teeth = true),
    Guest("rabbit", Reading("אר|נב", "ʔaʁ|nˈav"), Diet.PLANTS, listOf("object_sprout", "object_carrot", "object_herb")),
    Guest("zebra", Reading("זב|רה", "zˈeb|ʁa"), Diet.PLANTS, listOf("object_sprout", "object_herb", "organism_wheat")),
    Guest("elephant", Reading("פיל", "pˈil"), Diet.PLANTS, listOf("object_herb", "object_banana", "object_sprout")),
    Guest("lion", Reading("אר|יה", "ʔaʁ|jˈe"), Diet.MEAT, listOf("object_meat", "object_chicken"), "organism_lion", teeth = true),
    Guest("leopard", Reading("נ|מר", "na|mˈeʁ"), Diet.MEAT, listOf("object_meat", "object_chicken"), teeth = true),
    Guest("tiger", Reading("טיג|ריס", "tˈiɡ|ʁis"), Diet.MEAT, listOf("object_meat", "object_fish", "object_chicken"), teeth = true),
    Guest("eagle", Reading("ע|יט", "ʔˈa|jit"), Diet.MEAT, listOf("object_fish", "object_mouse", "object_snake")),
    Guest("owl", Reading("ינ|שוף", "jan|ʃˈuf"), Diet.MEAT, listOf("object_mouse", "object_lizard"), "organism_owl"),
    Guest("shark", Reading("כ|ריש", "ka|ʁˈiʃ"), Diet.MEAT, listOf("object_fish", "organism_squid", "organism_octopus"), "organism_shark"),
    Guest("dolphin", Reading("דול|פין", "dol|fˈin"), Diet.MEAT, listOf("object_fish", "organism_squid", "organism_octopus"), "organism_dolphin"),
    Guest("snake", Reading("נ|חש", "na|χˈaʃ"), Diet.MEAT, listOf("object_mouse", "object_egg", "object_lizard")),
    Guest("crocodile", Reading("ת|נין", "ta|nˈin"), Diet.MEAT, listOf("object_fish", "object_meat", "object_chicken")),
    Guest("pig", Reading("ח|זיר", "χa|zˈiʁ"), Diet.ALL, listOf("object_corn", "object_worm", "object_mushroom"), teeth = true),
    Guest("badger", Reading("גי|רית", "ɡi|ʁˈit"), Diet.ALL, listOf("object_worm", "object_grapes", "object_corn"), teeth = true),
    Guest("raccoon", Reading("ד|בי|בון", "de|vi|vˈon"), Diet.ALL, listOf("object_corn", "object_egg", "object_fish"), teeth = true),
    Guest("hedgehog", Reading("קי|פוד", "ki|pˈod"), Diet.ALL, listOf("object_worm", "organism_snail", "object_apple")),
    Guest("rooster", Reading("תר|נ|גול", "taʁ|ne|ɡˈol"), Diet.ALL, listOf("organism_wheat", "object_worm", "organism_ant"), "organism_rooster"),
    Guest("duck", Reading("בר|ווז", "baʁ|vˈaz"), Diet.ALL, listOf("object_sprout", "organism_snail", "organism_wheat"), "organism_duck"),
    Guest("monkey", Reading("קוף", "kˈof"), Diet.ALL, listOf("object_banana", "organism_ant", "object_herb"), "organism_monkey"),
)

private val seatQuestion = Reading("הו|שי|בו כל ח|יה ל|יד ה|שול|חן ש|לה", "ho|ʃˈi|vu kˈol χa|jˈa le|jˈad ha|ʃul|χˈan ʃe|lˈa")
private val teethQuestion = Reading("מה אוכ|לת הח|יה? הס|תכ|לו ב|שי|נ|יים", "mˈa ʔoχ|lˈet haχa|jˈa? his|tak|lˈu ba|ʃi|nˈa|jim")

/**
 * Four sittings. LITTLE seats animals it can see. From the third sitting BIG meets guests behind a curtain and has only their teeth to go by.
 */
internal fun feedingRounds(level: Difficulty, random: Random): List<FeedingRound> {
    val used = mutableSetOf<Guest>()
    return List(4) { sitting ->
        // Teeth of an animal that was already seen are still a riddle.
        if (level == Difficulty.BIG && sitting == 2) used.clear()
        val masked = level == Difficulty.BIG && sitting >= 2
        val size = if (masked) 4 else if (level == Difficulty.BIG) 6 else if (sitting < 2) 4 else 5
        val pool = guests.filter { it !in used && (it.teeth || !masked) }.shuffled(random)
        // Every table gets a guest. The rest come by chance, so counting does not give the last one away.
        val first = Diet.entries.map { diet -> pool.firstOrNull { it.diet == diet } ?: guests.filter { it.diet == diet }.random(random) }
        val dealt = first + (pool - first.toSet()).take(size - first.size)
        used += dealt
        FeedingRound(dealt.shuffled(random), masked)
    }
}

internal class FeedingRound(val tray: List<Guest>, val masked: Boolean) : Challenge {
    override val question = if (masked) teethQuestion else seatQuestion
    override val source = if (masked) "שיניים שטוחות טוחנות צמחים, וניבים חדים אוכלים בשר" else "מה כל חיה אוכלת בטבע?"
    override val readings get() = tray.map { it.reading } + Diet.entries.map { it.reading }
    override val completionReading get() = last?.reading
    override val missReading get() = missed?.takeIf { !masked }?.reading
    override val varietyKey get() = "$masked:${tray.joinToString(",") { it.id }}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 600.dp
    override val progressValue get() = seated.size

    /** Each seated guest with its table, in the order in which they sat down. */
    internal var seated by mutableStateOf(emptyList<Guest>())
        private set
    /** The guest that waits for the player to choose its table. */
    internal var picked by mutableStateOf<Guest?>(null)
        private set
    private var last by mutableStateOf<Guest?>(null)
    private var missed by mutableStateOf<Guest?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(guest: Guest) {
        if (guest in tray && guest !in seated) picked = guest
    }

    /** Returns false at the wrong table, and true when everybody eats. */
    internal fun seat(guest: Guest, diet: Diet): Boolean? {
        if (guest !in tray || guest in seated) return null
        hint.dismiss()
        picked = null
        if (guest.diet != diet) {
            missed = guest
            attempt++
            return false
        }
        missed = null
        last = guest
        seated = seated + guest
        return if (seated.size == tray.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        tray.getOrNull(index)?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember {
            (tray.flatMap { it.foods + it.picture } + Diet.entries.flatMap { it.menu }).distinct()
                .associateWith { checkNotNull(assets.illustration(it)) { it } }
        }
        val eating by rememberInfiniteTransition(label = "eating").animateFloat(0f, 2 * PI.toFloat(),
            infiniteRepeatable(tween(900, easing = LinearEasing)), label = "eating")
        val sitting = if (solved) tray.sortedBy { seated.indexOf(it) } else seated
        val tables = remember { mutableStateMapOf<Diet, Rect>() }
        fun give(guest: Guest, diet: Diet) {
            val before = seated.size
            val result = seat(guest, diet)
            if (result == null && seated.size > before) reader.preview(guest.reading)
            result?.let(answer)
        }
        val hinted = if (hint.visible) picked ?: tray.firstOrNull { it !in seated } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("restaurant")) {
                Canvas(Modifier.fillMaxSize()) { meadow() }
                // On a phone the meat table stands behind the other two, so all of them can be larger.
                val tall = maxHeight > maxWidth * 1.15f
                val area = if (tall) maxWidth / 2 else maxWidth / 3
                val board = minOf(area * 0.94f, maxHeight * (if (tall) 0.36f else 0.62f))
                val zone = if (tall) maxHeight / 2 else maxHeight
                for (diet in Diet.entries) {
                    val behind = tall && diet == Diet.MEAT
                    val center = if (behind) maxWidth / 2 else if (tall) area * (if (diet == Diet.PLANTS) 1.5f else 0.5f) else area * (2.5f - diet.ordinal)
                    val ceiling = if (tall && !behind) zone else 0.dp
                    val top = if (tall) ceiling + zone * (if (behind) 0.58f else 0.46f) else maxHeight * 0.6f
                    val here = sitting.filter { it.diet == diet }
                    // The guests sit side by side behind their table and squeeze together when there are many.
                    val side = minOf(area * 0.46f, zone * 0.34f) * (if (here.size > 2) 0.82f else 1f)
                    val gap = minOf(side, area * 0.96f / here.size.coerceAtLeast(1))
                    for ((place, guest) in here.withIndex()) {
                        Eater(guest, pictures.getValue(guest.picture), center + gap * ((here.size - 1) / 2f - place), top - side * 0.42f, side, { eating }, solved)
                    }
                    Box(
                        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(center - area / 2, ceiling).size(area, zone)
                            .onGloballyPositioned { tables[diet] = it.boundsInRoot() }
                            .answerClick(enabled = !solved, onPreview = { reader.preview(diet.reading) }) {
                                val guest = picked
                                if (guest != null) give(guest, diet) else reader.preview(diet.reading)
                            }.testTag("table-${diet.name}").semantics { contentDescription = diet.reading.text },
                    ) {
                        val lit = picked != null || hinted?.diet == diet
                        Table(diet, here.lastOrNull()?.foods ?: diet.menu, pictures, board, top - ceiling - 6.dp, lit = lit, strong = hinted?.diet == diet)
                    }
                }
            }
            if (!solved) Queue(pictures, hinted, tables, reader, ::give)
        }
    }

    /** A guest at its table, centered at ([x], [y]). It bobs while it eats. */
    @Composable
    private fun BoxScope.Eater(guest: Guest, picture: ImageBitmap, x: Dp, y: Dp, side: Dp, eating: () -> Float, solved: Boolean) {
        val arrival = remember(guest) { Animatable(if (solved) 1f else 0f) }
        LaunchedEffect(guest) { arrival.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
        Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x - side / 2, y - side / 2).size(side).graphicsLayer {
            scaleX = 0.6f + 0.4f * arrival.value
            scaleY = scaleX
            translationY = sin(eating() + guest.id.length) * size.height * 0.025f
        }.testTag("eater-${guest.id}").semantics { contentDescription = guest.reading.text }, Alignment.Center) {
            Image(picture, null, Modifier.fillMaxSize(0.94f))
        }
    }

    /** The guests wait in line. They are dragged to a table, or tapped and then seated. */
    @Composable
    private fun Queue(
        pictures: Map<String, ImageBitmap>, hinted: Guest?, tables: Map<Diet, Rect>, reader: BoardReader<Reading>,
        give: (Guest, Diet) -> Unit,
    ) {
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp))
                .border(2.dp, Color(0xFFC9AE80), RoundedCornerShape(20.dp)).padding(8.dp), Alignment.Center,
        ) {
            // More than four guests stand in two lines on a phone.
            val columns = if (tray.size > 4 && maxWidth < 600.dp) 3 else tray.size
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (line in tray.chunked(columns)) Line(line, pictures, hinted, tables, shake.value, reader, give)
            }
        }
    }

    @Composable
    private fun Line(
        line: List<Guest>, pictures: Map<String, ImageBitmap>, hinted: Guest?, tables: Map<Diet, Rect>, shake: Float,
        reader: BoardReader<Reading>, give: (Guest, Diet) -> Unit,
    ) {
        val pairs = LocalPairs.current
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            for (guest in line) {
                var drag by remember { mutableStateOf(Offset.Zero) }
                var held by remember { mutableStateOf(false) }
                var bounds by remember { mutableStateOf(Rect.Zero) }
                val gone = guest in seated
                fun under() = tables.entries.minByOrNull { (_, area) -> (area.center - bounds.center - drag).getDistanceSquared() }?.key
                var over by remember { mutableStateOf<Diet?>(null) }
                JoinsPlaces(tables, over, guest)
                val lit = guest == hinted || guest == picked
                Box(
                    Modifier.weight(1f, fill = false).widthIn(max = if (line.size < tray.size) 88.dp else 116.dp).aspectRatio(1f).zIndex(if (held) 1f else 0f)
                        .onGloballyPositioned { bounds = it.boundsInRoot() }
                        .testTag("guest-${guest.id}").teaches("card", true, 0.5f to 0.5f, 0.5f to -1.2f).pointerInput(guest) {
                            detectDragGestures(onDragStart = {
                                held = true
                                pairs?.begin()
                                if (!masked) reader.lift(guest.reading)
                            }, onDragCancel = { held = false; drag = Offset.Zero; over = null }, onDragEnd = {
                                val thrown = drag.y < -size.height * 0.4f
                                held = false
                                val table = under()
                                drag = Offset.Zero
                                over = null
                                if (thrown && guest !in seated && table != null) pairs?.drop(table, tables[table], guest) { give(guest, it) } ?: reader.drop { give(guest, table) }
                            }) { change, move ->
                                change.consume()
                                drag += move
                                over = if (drag.y < -size.height * 0.4f) under() else null
                            }
                        }.graphicsLayer {
                            translationX = if (missed == guest) sin(shake * 22f) * 10.dp.toPx() * shake else 0f
                            alpha = if (gone) 0f else 1f
                        }.background(Color.White, RoundedCornerShape(18.dp))
                        .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFFDFD5BF), RoundedCornerShape(18.dp))
                        // Naming a hidden guest would give its table away.
                        .answerClick(enabled = !gone, onPreview = if (masked) ConsumeAnswerHold else ({ reader.preview(guest.reading) }), card = guest) {
                            fun read() {
                                if (!masked) reader.preview(guest.reading)
                            }
                            fun tap() {
                                pick(guest)
                                read()
                            }
                            pairs?.tap(tables, ::read, { give(guest, it) }, ::tap) ?: tap()
                        }.semantics { contentDescription = if (masked) "אורח מסתורי ${tray.indexOf(guest) + 1}" else guest.reading.text },
                    contentAlignment = Alignment.Center,
                ) {
                    if (masked) Canvas(Modifier.fillMaxSize().offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) }) { mouth(guest.diet) }
                    else Image(pictures.getValue(guest.picture), null, Modifier.fillMaxSize(0.78f).offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) })
                }
            }
        }
    }
}

/** A round table with a sign, and on it the dishes in [foods]. */
@Composable
private fun BoxScope.Table(
    diet: Diet, foods: List<String>, pictures: Map<String, ImageBitmap>, width: Dp, top: Dp, lit: Boolean, strong: Boolean,
) {
    val serve = remember { Animatable(1f) }
    LaunchedEffect(foods) {
        serve.snapTo(0.5f)
        serve.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 320f))
    }
    Box(Modifier.align(Alignment.TopCenter).offset(y = top).size(width, width * 0.62f)) {
        Canvas(Modifier.fillMaxSize()) { table(diet, lit, strong) }
        Row(Modifier.align(Alignment.TopCenter).padding(top = width * 0.02f).fillMaxWidth(0.8f).graphicsLayer {
            scaleX = serve.value
            scaleY = serve.value
        }, Arrangement.SpaceEvenly) {
            for (food in foods) Image(pictures.getValue(food), null, Modifier.size(width * 0.235f))
        }
        Text(diet.reading.text, Modifier.align(Alignment.BottomCenter).offset(y = -width * 0.08f)
            .background(Paper, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp), color = Ink, fontFamily = Body,
            fontWeight = FontWeight.Bold, fontSize = (width.value * 0.095f).coerceIn(12f, 24f).sp, maxLines = 1)
    }
}
