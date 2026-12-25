package com.doradsoft.ulpan.sabbath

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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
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
import kotlin.math.sin
import kotlin.random.Random

private val setQuestion = Reading("ער|כו את ה|שול|חן", "ʔiʁ|χˈu ʔˈet ha|ʃul|χˈan")
private val setDone = Reading("ה|שול|חן ע|רוך!", "ha|ʃul|χˈan ʔa|ʁˈuχ")
private val notHere = Reading("ל|זה מ|קום א|חר", "le|zˈe ma|kˈom ʔa|χˈeʁ")
private val whatNow = Reading("מה עו|שים עכ|שיו?", "mˈa ʔo|sˈim ʔaχ|ʃˈav")
private val whichWords = Reading("אי|זו ב|ר|כה עכ|שיו?", "ʔˈej|zo be|ʁa|χˈa ʔaχ|ʃˈav")
private val sabbathPeace = Reading("ש|בת ש|לום!", "ʃa|bˈat ʃa|lˈom")
private val goodWeek = Reading("ש|בו|ע טוב!", "ʃa|vˈu|ʔa tˈov")
private val goodHoliday = Reading("חג ש|מ|ח!", "χˈaɡ sa|mˈe|aχ")
private val before = Reading("קו|דם", "kˈo|dem")
private val mealsQuestion = Reading("ל|חם מש|נה ל|כל ס|עו|דה", "lˈe|χem miʃ|nˈe le|χˈol se|ʔu|dˈa")
private val mealsDone = Reading("ש|לוש ס|עו|דות!", "ʃa|lˈoʃ se|ʔu|dˈot")
private val whole = Reading("ח|לה של|מה", "χa|lˈa ʃle|mˈa")
private val broken = Reading("ח|לה פרו|סה", "χa|lˈa pʁu|sˈa")
private val needWhole = Reading("צ|ריך ח|לה של|מה", "tsa|ʁˈiχ χa|lˈa ʃle|mˈa")
private val spiceQuestion = Reading("מה מ|בר|כים?", "mˈa me|vaʁ|χˈim")
private val spiceDone = Reading("אי|זה רי|ח טוב!", "ʔˈej|ze ʁˈe|aχ tˈov")
private val ofSepharad = Reading("מנ|הג ספ|רד", "min|hˈaɡ sfa|ʁˈad")
private val ofAshkenaz = Reading("מנ|הג אש|כ|נז", "min|hˈaɡ ʔaʃ|ke|nˈaz")

/** The room of an evening: a window, a wall that glows when a light burns, and a table with a white cloth. */
@Composable
private fun Room(night: Boolean, stars: Boolean, light: Boolean, over: Boolean, modifier: Modifier, table: @Composable RowScope.(Dp) -> Unit) = BoxWithConstraints(modifier.clip(RoundedCornerShape(24.dp))
    .border(if (over) 5.dp else 0.dp, if (over) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(24.dp))) {
    val glow by animateFloatAsState(if (light) 1f else 0f, tween(900), label = "glow")
    val dark by animateFloatAsState(if (night) 1f else 0f, tween(1200), label = "night")
    val shine by animateFloatAsState(if (stars) 1f else 0f, tween(1500), label = "stars")
    Canvas(Modifier.fillMaxSize()) {
        val top = size.height * 0.62f
        drawRect(lerp(Color(0xFF8C7FA6), Color(0xFFFFE2A6), 0.35f + 0.65f * glow))
        val window = Size(minOf(size.width * 0.5f, size.height * 0.62f), top * 0.62f)
        val at = Offset(center.x - window.width / 2, top * 0.07f)
        drawRoundRect(Color(0xFF8A5B36), at - Offset(9.dp.toPx(), 9.dp.toPx()), Size(window.width + 18.dp.toPx(), window.height + 18.dp.toPx()), CornerRadius(12.dp.toPx()))
        drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFF6C6BB4), Color(0xFF101739), dark), lerp(Color(0xFFFF9C5E), Color(0xFF3B4380), dark)), at.y, at.y + window.height), at, window)
        if (dark < 1) drawCircle(Color(0xFFFFD35A), window.height * 0.13f, at + Offset(window.width * 0.7f, window.height * (0.74f + dark * 0.1f)), 1 - dark)
        for ((i, p) in listOf(Offset(0.2f, 0.3f), Offset(0.66f, 0.2f), Offset(0.8f, 0.58f)).withIndex()) {
            val part = ((shine * 3) - i).coerceIn(0f, 1f)
            val star = at + Offset(window.width * p.x, window.height * p.y)
            val r = window.height * 0.085f * part
            if (part > 0) for (turn in 0..1) for (side in listOf(-1f, 1f)) {
                val tip = if (turn == 0) Offset(0f, r * side) else Offset(r * side, 0f)
                val wide = if (turn == 0) Offset(r * 0.26f, 0f) else Offset(0f, r * 0.26f)
                drawPath(Path().apply { moveTo(star.x + tip.x, star.y + tip.y); lineTo(star.x + wide.x, star.y + wide.y); lineTo(star.x - wide.x, star.y - wide.y); close() }, Color(0xFFFFF3B8))
            }
        }
        drawRect(Color(0xFF8A5B36), Offset(center.x - 3.dp.toPx(), at.y), Size(6.dp.toPx(), window.height))
        drawRect(Color(0xFF8A5B36), Offset(at.x, at.y + window.height / 2 - 3.dp.toPx()), Size(window.width, 6.dp.toPx()))
        // The cloth hangs over the edge of the table.
        drawRect(Color(0xFFFDFBF4), Offset(0f, top), Size(size.width, size.height - top))
        drawRect(Color(0xFFE8E1D0), Offset(0f, size.height * 0.88f), Size(size.width, size.height * 0.12f))
        for (i in 0..24) drawCircle(Color(0xFFE8E1D0), size.width / 46, Offset(size.width * i / 24, size.height * 0.88f))
        for (i in 0..24) drawCircle(Color(0xFFFDFBF4), size.width / 90, Offset(size.width * i / 24, size.height * 0.94f))
    }
    val high = maxHeight * 0.42f
    Row(Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp).padding(bottom = maxHeight * 0.15f).widthIn(max = 720.dp).fillMaxWidth().height(high), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), Alignment.Bottom) { table(high) }
}

/** One thing on the table. It moves for a moment when it becomes [done], and a [shadow] is a place that still waits for it. */
@Composable
private fun Prop(spot: Spot, picture: ImageBitmap, done: Boolean, shadow: Boolean = false) {
    val act = remember { Animatable(1f) }
    LaunchedEffect(done) {
        if (done) {
            act.snapTo(0f)
            act.animateTo(1f, tween(900))
        }
    }
    Image(picture, null, Modifier.fillMaxSize().graphicsLayer {
        val lift = sin(PI.toFloat() * act.value)
        when (spot) {
            Spot.CUP -> translationY = -size.height * 0.24f * lift
            Spot.NATLA -> rotationZ = -50 * lift
            else -> { scaleX = 1 + 0.14f * lift; scaleY = scaleX }
        }
        transformOrigin = TransformOrigin(0.5f, 1f)
        alpha = if (shadow) 0.3f else 1f
    }, Alignment.BottomCenter, ContentScale.Fit, colorFilter = if (shadow) ColorFilter.tint(Color(0xFF6B5A44)) else null)
}

/** Two loaves, and their cover. */
@Composable
private fun Loaves(pictures: Map<String, ImageBitmap>, loaves: Boolean, cover: Boolean, cut: Boolean) = BoxWithConstraints(Modifier.fillMaxSize(), Alignment.BottomCenter) {
    val wide = minOf(maxWidth, maxHeight * 1.5f)
    val waits = ColorFilter.tint(Color(0xFF6B5A44))
    for (i in 1 downTo 0) Image(pictures.getValue(if (cut && i == 0) "challah_cut" else "challah"), null, Modifier.width(wide * 0.88f).offset(x = wide * if (i == 0) -0.04f else 0.05f, y = -wide * 0.17f * i),
        alpha = if (loaves) 1f else 0.3f, colorFilter = if (loaves) null else waits)
    if (cover) Image(pictures.getValue("challah_cover"), null, Modifier.width(wide))
}

@Composable
internal fun <T> ThingCard(tag: String, picture: String?, reading: Reading, pictures: Map<String, ImageBitmap>, lit: Boolean, shake: Float, places: Map<T, Rect>, reader: BoardReader<Reading>, hover: (T?) -> Unit, onDrop: (T) -> Unit,
    onTap: () -> Unit, modifier: Modifier) = DragCard(tag, reading, lit, shake, places, reader, hover, onDrop, onTap, modifier, words = picture == null) {
    Column(Modifier.fillMaxSize().padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        if (picture != null) Image(pictures.getValue(picture), null, Modifier.weight(1f))
        Line(reading.text, if (picture == null) 20.sp else 16.sp, lines = if (picture == null) 3 else 1)
    }
}

/** A child sets the table. Shadows wait for the things, and the lights go on when everything is there. Keep in sync with SwiftUI. */
internal class SetRound(val things: List<Thing>) : Challenge {
    val havdalah = Thing.SPICES in things
    val spots = Spot.entries.filter { spot -> things.any { it.spot == spot } }
    override val question = setQuestion
    override val source = if (havdalah) "שולחן ההבדלה" else "שולחן השבת"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = things.map { it.reading }
    override val completionReading get() = if (havdalah) goodWeek else sabbathPeace
    override val missReading get() = if (missed == Thing.COVER && Thing.CHALLOT !in placed) before + Thing.CHALLOT.reading else notHere
    override val varietyKey get() = "$things"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Thing>())
        private set
    internal var picked by mutableStateOf<Thing?>(null)
        private set
    private var missed by mutableStateOf<Thing?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(thing: Thing) {
        hint.dismiss()
        picked = if (picked == thing) null else thing
    }

    internal fun put(thing: Thing, spot: Spot): Boolean? {
        if (thing in placed) return null
        hint.dismiss()
        picked = null
        if (thing.spot != spot || thing == Thing.COVER && Thing.CHALLOT !in placed) {
            missed = thing
            attempt++
            return false
        }
        placed = placed + thing
        return if (placed.size == things.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        things.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((things.map { it.picture } + things.map { it.spot.done }).distinct())
        val places = remember { mutableStateMapOf<Spot, Rect>() }
        var over by remember { mutableStateOf<Spot?>(null) }
        val shake = rememberShake(attempt)
        fun give(thing: Thing, spot: Spot) {
            if (solved) return
            val result = put(thing, spot)
            if (result == null && thing in placed) reader.preview(thing.reading)
            result?.let(answer)
        }
        val inside = if (solved) things else placed
        val next = if (hint.visible) picked ?: Thing.entries.first { it in things && it !in placed } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Room(havdalah, havdalah, solved, false, Modifier.fillMaxWidth().weight(1f)) {
                for (spot in spots) {
                    val lit = over == spot || next?.spot == spot
                    val name = things.first { it.spot == spot }.reading
                    Box(Modifier.weight(spot.wide, fill = false).widthIn(max = 150.dp * spot.wide).fillMaxSize().onGloballyPositioned { places[spot] = it.boundsInRoot() }.background(if (lit) Color(0x66FFC23C) else Color.Transparent, RoundedCornerShape(14.dp))
                        .answerClick(onPreview = { reader.preview(name) }) { picked?.let { give(it, spot) } ?: reader.preview(name) }.testTag("spot-$spot"), Alignment.BottomCenter) {
                        if (spot == Spot.CHALLOT) Loaves(pictures, Thing.CHALLOT in inside, Thing.COVER in inside, false)
                        else (things.first { it.spot == spot } in inside).let { there -> Prop(spot, pictures.getValue(if (solved) spot.done else spot.idle!!), there, !there) }
                    }
                }
            }
            if (!solved) Hand(things.indices.toList(), { things[it] !in placed }, 112.dp, if (things.size == 4) 2 else 3) { i, modifier ->
                val thing = things[i]
                ThingCard("thing-$thing", thing.picture, thing.reading, pictures, picked == thing || next == thing, if (missed == thing) shake.value else 0f, places, reader, { over = it }, { give(thing, it) },
                    { pick(thing); reader.preview(thing.reading) }, modifier)
            }
        }
    }
}

/** The acts of an [evening] are done one after the other, and the room answers to each. With [words] the cards are blessings. */
internal class ActsRound(val evening: Evening, val words: Boolean, random: Random) : Challenge {
    val cards = (evening.acts + listOfNotNull(evening.extra)).shuffled(random)
    private fun name(act: Act) = if (words) act.words else act.reading
    override val question = if (words) whichWords else whatNow
    override val source = evening.source
    override val autoReadings get() = listOf(evening.title)
    override val readings get() = cards.map(::name)
    override val completionReading get() = if (evening == Evening.YAKNEHAZ) goodHoliday else if (evening.night || evening == Evening.HAVDALAH) goodWeek else sabbathPeace
    override val missReading get() = if (missed == evening.extra) evening.reason else evening.acts.getOrNull(done)?.let { before + name(it) }
    override val varietyKey get() = "$evening$cards"
    override val hint = TimedHint(7000)
    override val minimumHeight = 620.dp
    override val progressValue get() = done

    /** How many acts were done. */
    internal var done by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Act?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun act(act: Act): Boolean? {
        if (evening.acts.indexOf(act) in 0 until done) return null
        hint.dismiss()
        if (evening.acts[done] != act) {
            missed = act
            attempt++
            return false
        }
        done++
        return if (done == evening.acts.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = cards.getOrNull(index)?.let(::act)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((cards.map { it.picture } + evening.spots.flatMap { listOfNotNull(it.idle, it.done) } + listOf("challah", "challah_cover", "challah_cut")).distinct())
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun give(act: Act) {
            if (solved) return
            val result = act(act)
            if (result == null) reader.preview(name(act))
            result?.let(answer)
        }
        val past = if (solved) evening.acts else evening.acts.take(done)
        val fires = listOf(Act.CANDLES, Act.LIGHT, Act.FIRE)
        val light = evening == Evening.YAKNEHAZ || past.any { it in fires }
        val night = evening.night || Act.STARS in past || Act.KIDDUSH in past
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Line(evening.title.text, 21.sp, Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(evening.title) }) { reader.preview(evening.title) }
                .padding(vertical = 6.dp).testTag("title"), Color.White, 1)
            Room(night, evening.night || Act.STARS in past, light, over, Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { places[Unit] = it.boundsInRoot() }.testTag("room")) {
                for (spot in evening.spots) Box(Modifier.weight(spot.wide, fill = false).widthIn(max = 150.dp * spot.wide).fillMaxSize(), Alignment.BottomCenter) {
                    val used = past.count { it.spot == spot }
                    if (spot == Spot.CHALLOT) Loaves(pictures, true, Act.BREAD !in past && (Act.COVER in past || Act.COVER !in evening.acts), Act.BREAD in past)
                    else (if (used > 0) spot.done else spot.idle)?.let { key(used) { Prop(spot, pictures.getValue(it), used > 0) } }
                }
            }
            if (!solved) {
                // What was already done stands in its order.
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    for (i in evening.acts.indices) Box(Modifier.weight(1f, fill = false).widthIn(max = 150.dp).fillMaxWidth().height(34.dp).background(if (i < done) Color(0xFF3FA35B) else Color(0x18000000), RoundedCornerShape(10.dp)), Alignment.Center) {
                        Line(if (i < done) evening.acts[i].reading.text else "${i + 1}", 14.sp, color = if (i < done) Color.White else Color(0xFF7A6A52), lines = 1)
                    }
                }
                Hand(cards.indices.toList(), { cards[it] !in past }, if (words) 84.dp else 100.dp, if (words || cards.size == 4) 2 else 3) { i, modifier ->
                    val act = cards[i]
                    ThingCard("act-$act", if (words) null else act.picture, name(act), pictures, hint.visible && evening.acts.getOrNull(done) == act, if (missed == act) shake.value else 0f, places, reader, { over = it != null }, { give(act) },
                        { give(act) }, modifier)
                }
            }
        }
    }
}

/** Every meal of Shabbat gets two whole loaves. A loaf that was cut is not enough. */
internal class MealsRound(random: Random) : Challenge {
    /** Whether each loaf is whole. */
    val loaves = List(8) { it < 6 }.shuffled(random)
    override val question = mealsQuestion
    override val source = "שתי חלות שלמות, זכר למן הכפול שירד ביום שישי"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(whole, broken) + Meal.entries.map { it.reading }
    override val completionReading get() = mealsDone
    override val missReading get() = needWhole
    override val varietyKey get() = "$loaves"
    override val hint = TimedHint(6000)
    override val minimumHeight = 600.dp
    override val progressValue get() = placed.size

    /** The meal of each loaf that was served. */
    internal var placed by mutableStateOf(emptyMap<Int, Meal>())
        private set
    private var missed by mutableIntStateOf(-1)
    private var attempt by mutableIntStateOf(0)

    internal fun count(meal: Meal) = placed.values.count { it == meal }

    internal fun serve(loaf: Int, meal: Meal): Boolean? {
        if (loaf in placed) return null
        hint.dismiss()
        if (!loaves[loaf]) {
            missed = loaf
            attempt++
            return false
        }
        if (count(meal) == 2) return null
        placed = placed + (loaf to meal)
        return if (placed.size == 6) true else null
    }

    private fun next() = Meal.entries.first { count(it) < 2 }

    override fun onNumber(index: Int): Boolean? = if (index in loaves.indices) serve(index, next()) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("challah", "challah_cut") + Meal.entries.map { it.picture })
        val places = remember { mutableStateMapOf<Meal, Rect>() }
        var over by remember { mutableStateOf<Meal?>(null) }
        val shake = rememberShake(attempt)
        fun give(loaf: Int, meal: Meal) {
            if (!solved) serve(loaf, meal)?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            for (meal in Meal.entries) {
                val there = if (solved) 2 else count(meal)
                val lit = over == meal || hint.visible && there < 2
                Row(Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { places[meal] = it.boundsInRoot() }.clip(RoundedCornerShape(20.dp)).background(Color(0xFFFDFBF4))
                    .border(if (lit) 5.dp else 2.dp, Color(if (lit) 0xFFE79D13 else 0xFFDFD5BF), RoundedCornerShape(20.dp)).answerClick(onPreview = { reader.preview(meal.reading) }) { reader.preview(meal.reading) }.testTag("meal-$meal"),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(0.42f).fillMaxHeight().background(Color(meal.sky)).padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        Image(pictures.getValue(meal.picture), null, Modifier.weight(1f, fill = false).sizeIn(maxHeight = 70.dp))
                        Line(meal.reading.text, 18.sp, color = if (meal == Meal.NIGHT) Color.White else Color(0xFF17403A), lines = 2)
                    }
                    Row(Modifier.weight(1f).fillMaxHeight().padding(10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        for (i in 0..1) Box(Modifier.weight(1f).fillMaxHeight(0.8f).background(Color(0x14000000), RoundedCornerShape(16.dp)).padding(8.dp), Alignment.Center) {
                            if (i < there) Image(pictures.getValue("challah"), null, Modifier.fillMaxSize())
                        }
                    }
                }
            }
            if (!solved) Hand(loaves.indices.toList(), { it !in placed }, 70.dp, 4) { i, modifier ->
                val reading = if (loaves[i]) whole else broken
                DragCard("loaf-$i", reading, hint.visible && loaves[i], if (missed == i) shake.value else 0f, places, reader, { over = it }, { give(i, it) }, { give(i, next()) }, modifier) {
                    Image(pictures.getValue(if (loaves[i]) "challah" else "challah_cut"), null, Modifier.fillMaxSize().padding(8.dp))
                }
            }
        }
    }
}

/** The smells of havdalah on the shelves of their blessings, by the custom of Sepharad, or all on one by the custom of Ashkenaz. */
internal class SpiceRound(val ashkenaz: Boolean, random: Random) : Challenge {
    val cards = Spice.entries.shuffled(random)
    private val custom = if (ashkenaz) ofAshkenaz else ofSepharad
    override val question = spiceQuestion
    override val source = if (ashkenaz) "רבים מברכים בהבדלה ברכה אחת, כדי שלא לטעות" else "לכל צמח הברכה שלו"
    override val autoReadings get() = listOf(custom)
    override val readings get() = cards.map { it.reading } + smells
    override val completionReading get() = spiceDone
    override val missReading get() = custom
    override val varietyKey get() = "$ashkenaz$cards"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Spice>())
        private set
    internal var picked by mutableStateOf<Spice?>(null)
        private set
    private var missed by mutableStateOf<Spice?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun shelf(spice: Spice) = if (ashkenaz) smells.lastIndex else spice.ordinal

    internal fun pick(spice: Spice) {
        hint.dismiss()
        picked = if (picked == spice) null else spice
    }

    internal fun put(spice: Spice, shelf: Int): Boolean? {
        if (spice in placed) return null
        hint.dismiss()
        picked = null
        if (shelf(spice) != shelf) {
            missed = spice
            attempt++
            return false
        }
        placed = placed + spice
        return if (placed.size == cards.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        cards.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(cards.map { it.picture } + "spice_box")
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun give(spice: Spice, shelf: Int) {
            if (solved) return
            val result = put(spice, shelf)
            if (result == null && spice in placed) reader.preview(spice.reading)
            result?.let(answer)
        }
        val inside = if (solved) cards else placed
        val next = if (hint.visible) picked ?: cards.firstOrNull { it !in placed } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(custom) }) { reader.preview(custom) }.padding(6.dp).testTag("title"),
                Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Image(pictures.getValue("spice_box"), null, Modifier.height(44.dp))
                Line(custom.text, 22.sp, color = Color.White, lines = 1)
            }
            for ((shelf, reading) in smells.withIndex()) {
                val lit = over == shelf || next != null && shelf(next) == shelf || picked != null && !solved
                Column(Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { places[shelf] = it.boundsInRoot() }.clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8A5B36), Color(0xFF6B4225))))
                    .border(if (lit) 5.dp else 0.dp, if (lit) Color(0xFFFFC23C) else Color.Transparent, RoundedCornerShape(16.dp))
                    .answerClick(onPreview = { reader.preview(reading) }) { picked?.let { give(it, shelf) } ?: reader.preview(reading) }.testTag("shelf-$shelf")) {
                    Row(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), Alignment.Bottom) {
                        for (spice in inside) if (shelf(spice) == shelf) Image(pictures.getValue(spice.picture), spice.reading.text, Modifier.fillMaxHeight().widthIn(max = 110.dp), Alignment.BottomCenter)
                    }
                    Line(reading.text, 20.sp, Modifier.fillMaxWidth().background(Color(0xFFE9C58E)).padding(vertical = 5.dp), lines = 1)
                }
            }
            if (!solved) Hand(cards.indices.toList(), { cards[it] !in placed }, 116.dp, 3) { i, modifier ->
                val spice = cards[i]
                ThingCard("spice-$spice", spice.picture, spice.reading, pictures, picked == spice || next == spice, if (missed == spice) shake.value else 0f, places, reader, { over = it }, { give(spice, it) },
                    { pick(spice); reader.preview(spice.reading) }, modifier)
            }
        }
    }
}
