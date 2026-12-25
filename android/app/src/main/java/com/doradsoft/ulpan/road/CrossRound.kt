package com.doradsoft.ulpan.road

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.sin
import kotlinx.coroutines.launch

internal val crosswalkName = Reading("מ|ע|בר ח|צי|יה", "ma|ʔa|vˈaʁ χa|tsi|jˈa")

/** The places where somebody could step on the road. Keep in sync with SwiftUI. */
internal enum class Spot(val reading: Reading, val safe: Boolean) {
    ZEBRA(crosswalkName, true),
    LIGHT(Reading("מ|ע|בר עם רמ|זור", "ma|ʔa|vˈaʁ ʔˈim ʁam|zˈoʁ"), true),
    PARKED(Reading("בין מ|כו|ני|ות חו|נות", "bˈejn me|χo|ni|jˈot χo|nˈot"), false),
    BUS(Reading("ל|יד או|טו|בוס", "le|jˈad ʔo|to|bˈus"), false),
}

private val crossQuestion = Reading("חו|צים ב|בט|חה", "χo|tsˈim be|vit|χˈa")
private val hiddenRule = Reading("ה|נ|ה|גים לא רו|אים או|ת|נו כאן", "ha|ne|ha|ɡˈim lˈo ʁo|ʔˈim ʔo|tˈa|nu kˈan")
private val redRule = Reading("ב|א|דום עומ|דים", "be|ʔa|dˈom ʔom|dˈim")
private val carsRule = Reading("מ|ח|כים ש|ה|כביש ית|פ|נה", "me|χa|kˈim ʃe|ha|kvˈiʃ jit|pa|nˈe")
private val lookRule = Reading("מס|תכ|לים שמא|לה, י|מי|נה ו|שוב שמא|לה", "mis|tak|lˈim smˈo|la ja|mˈi|na ve|ʃˈuv smˈo|la")
private val bikeRule = Reading("יור|דים מ|ה|או|פ|נ|יים", "joʁ|dˈim me|ha|ʔo|fa|nˈa|jim")
private val arrived = Reading("ה|ג|ענו ב|ש|לום", "hi|ɡˈa|nu be|ʃa|lˈom")
private val leftWord = Reading("שמא|לה", "smˈo|la")
private val rightWord = Reading("י|מי|נה", "ja|mˈi|na")
private val goWord = Reading("חו|צים!", "χo|tsˈim")
private val downWord = Reading("יור|דים", "joʁ|dˈim")

/** Seconds in one round of the traffic. */
private const val CYCLE = 9f

/**
 * A living street. The player chooses where to cross, looks both ways where there is no light, and goes when the road is clear.
 * Small children cross with their father, and only the bigger boy with the [bike] is alone.
 */
internal class CrossRound(val spots: List<Spot>, val bike: Boolean = false) : Challenge {
    private val safeSpot = spots.indexOfFirst { it.safe }
    private val light = spots[safeSpot] == Spot.LIGHT

    override val question = crossQuestion
    override val source = if (spots.size > 1) "איפה הכי בטוח לחצות? הקישו על המקום" else "חכו לאיש הירוק והקישו על חוצים"
    override val readings get() = spots.map { it.reading } + listOf(hiddenRule, redRule, carsRule, lookRule, bikeRule, leftWord, rightWord, goWord, downWord)
    override val completionReading get() = arrived
    override val missReading get() = told
    override val varietyKey get() = "$spots:$bike"
    override val hint = TimedHint(4200)
    override val minimumHeight = 560.dp

    /** Where the walkers stand, or -1 before the player chose. */
    internal var at by mutableIntStateOf(if (spots.size == 1) 0 else -1)
        private set
    internal var looks by mutableStateOf(emptyList<Boolean>())
        private set
    internal var walking by mutableStateOf(!bike)
        private set
    internal var crossing by mutableStateOf(false)
        private set
    internal var told by mutableStateOf<Reading?>(null)
        private set
    /** The time of the street in seconds. */
    internal var clock by mutableFloatStateOf(0f)

    private val seen get() = light || looks.size == 3
    /** The green man is on exactly as long as there is time to cross. */
    internal val green get() = light && (clear || crossing)
    /** Whether nobody drives here for as long as it takes to cross. */
    internal val clear get() = clock.mod(CYCLE) in 4.7f..8f

    private fun miss(rule: Reading): Boolean {
        told = rule
        return false
    }

    internal fun walk(spot: Int): Boolean? {
        hint.dismiss()
        if (!spots[spot].safe) return miss(hiddenRule)
        told = null
        at = spot
        return null
    }

    /** Left, right and left again. Another order starts over. */
    internal fun look(left: Boolean) {
        hint.dismiss()
        told = null
        looks = if (looks.size < 3 && left == (looks.size % 2 == 0)) looks + left else if (left) listOf(true) else emptyList()
    }

    internal fun getDown() {
        hint.dismiss()
        told = null
        walking = true
    }

    /** Whether the walkers may go. They stay on the sidewalk after a mistake. */
    internal fun go(): Boolean {
        hint.dismiss()
        if (!walking) return miss(bikeRule)
        if (!seen) return miss(lookRule)
        if (!clear) return miss(if (light) redRule else carsRule)
        told = null
        crossing = true
        return true
    }

    /** Where the cars are, from 0 at their start of the road to 1 at its end, with their lane. */
    private fun cars(): List<Pair<Int, Float>> {
        val time = clock.mod(CYCLE)
        fun drive(offset: Float, lane: Int, from: Float = -0.2f) = lane to from + (time - offset) / 2.4f * 1.4f
        val moving = listOf(drive(0.9f, 0), drive(2.1f, 0), drive(0.3f, 1), drive(1.6f, 1))
        if (!light) return moving
        // At a red light the first car of each lane waits before the crossing, and it starts when the light changes.
        val x = (safeSpot + 0.5f) / spots.size
        val stops = listOf(x - 0.3f, 1 - x - 0.3f)
        return moving + stops.mapIndexed { lane, stop ->
            if (time > 4f) lane to -0.2f + (stop + 0.2f) * minOf(1f, (time - 4f) / 0.9f).let { it * (2 - it) }
            else if (clock >= CYCLE) drive(0f, lane, stop) else lane to -1f
        }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val who = if (bike) "boy_back" else "pair_back"
        val pictures = remember {
            listOf("${who}_0", "${who}_1", "car", "taxi", "bicycle", "house", "bus_side").associateWith { checkNotNull(assets.illustration("object_$it")) { it } }
        }
        val scope = rememberCoroutineScope()
        val way = remember { Animatable(if (solved) 1f else 0f) }
        LaunchedEffect(Unit) {
            var before = withInfiniteAnimationFrameNanos { it }
            while (true) withInfiniteAnimationFrameNanos {
                if (!crossing) clock += (it - before) / 1e9f
                before = it
            }
        }
        // Left and right are places in the street, so the board does not follow the direction of the text.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("street")) {
                    Street(pictures, way.value, solved)
                    if (!solved && !crossing) for (i in spots.indices) Box(Modifier.offset(x = maxWidth * i / spots.size).size(maxWidth / spots.size, maxHeight)
                        .answerClick(onPreview = { reader.preview(spots[i].reading) }) { walk(i)?.let(answer) ?: reader.preview(spots[i].reading) }
                        .testTag("spot-$i").semantics { contentDescription = spots[i].reading.text })
                    told?.takeIf { !solved }?.let { RuleSign(it) }
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(66.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    val ready = at >= 0 && !crossing
                    val next = when {
                        !hint.visible || !ready -> null
                        !walking -> downWord
                        !seen -> if (looks.size % 2 == 0) leftWord else rightWord
                        else -> goWord
                    }
                    if (!light) Control("שמאלה ◀", leftWord, ready, next, reader, Color(0xFF2F78C8), Modifier.weight(1f)) { look(true) }
                    if (!walking) Control("יורדים", downWord, ready, next, reader, Color(0xFFB5542E), Modifier.weight(1f)) { getDown() }
                    Control("חוצים!", goWord, ready, next, reader, Color(0xFF2E8B45), Modifier.weight(1.2f)) {
                        if (go()) scope.launch {
                            way.animateTo(1f, tween(1700, easing = LinearEasing))
                            answer(true)
                        } else answer(false)
                    }
                    if (!light) Control("▶ ימינה", rightWord, ready, next, reader, Color(0xFF2F78C8), Modifier.weight(1f)) { look(false) }
                }
            }
        }
    }

    @Composable
    private fun Control(text: String, words: Reading, ready: Boolean, next: Reading?, reader: BoardReader<Reading>, color: Color, modifier: Modifier, onClick: () -> Unit) {
        val lit = words == next
        Pressable(modifier.widthIn(max = 190.dp).fillMaxHeight(), if (!ready) Color(0xFFC9CDD3) else if (lit) Color(0xFFE79D13) else color, Color(0x55000000), enabled = ready,
            tag = "control-${words.text}", onClick = { reader.preview(words); onClick() }, onPreview = { reader.preview(words) }) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text(text, color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1, style = TextStyle(textDirection = TextDirection.Rtl))
            }
        }
    }

    @Composable
    private fun BoxWithConstraintsScope.Street(pictures: Map<String, ImageBitmap>, way: Float, solved: Boolean) {
        val w = maxWidth
        val h = maxHeight
        val car = minOf(w * 0.26f, h * 0.24f)
        fun middle(spot: Int) = w * ((spot + 0.5f) / spots.size)
        @Composable
        fun picture(name: String, x: Dp, y: Dp, side: Dp, flip: Boolean = false, tag: String? = null) = Image(pictures.getValue(name), null,
            Modifier.absoluteOffset(x - side / 2, y - side / 2).size(side).graphicsLayer { scaleX = if (flip) -1f else 1f }.then(if (tag == null) Modifier else Modifier.testTag(tag)),
            contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) { ground() }
        val home = if (at >= 0) at else safeSpot
        picture("house", middle(home) + minOf(w * 0.12f, h * 0.2f), h * 0.13f, h * 0.22f)
        for ((lane, place) in cars()) if (place > -0.25f && place < 1.3f && !solved) {
            // Traffic keeps to the right, so the near lane comes from the left.
            picture(if (lane == 0) "car" else "taxi", w * if (lane == 0) place else 1 - place, h * if (lane == 0) 0.585f else 0.385f, car, flip = lane == 0)
        }
        for ((i, spot) in spots.withIndex()) when (spot) {
            Spot.PARKED -> for (side in listOf(-1, 1)) picture(if (side < 0) "taxi" else "car", middle(i) + w / spots.size * 0.29f * side, h * 0.69f, w / spots.size * 0.5f, flip = true)
            Spot.BUS -> picture("bus_side", middle(i), h * 0.64f, minOf(w / spots.size * 1.05f, h * 0.5f))
            else -> Unit
        }
        // What was not looked at yet is hidden.
        val fog = at >= 0 && !seen && !crossing && !solved
        val gaze = looks.lastOrNull()
        for (left in listOf(true, false)) {
            val dark by animateFloatAsState(if (fog && gaze != left) 0.62f else 0f, tween(220), label = "fog")
            Canvas(Modifier.fillMaxSize()) {
                val edge = size.width * (at.coerceAtLeast(0) + 0.5f) / spots.size
                val top = size.height * 0.28f
                val area = Size(if (left) edge else size.width - edge, size.height * 0.46f)
                val corner = Offset(if (left) 0f else edge, top)
                drawRect(Brush.horizontalGradient(listOf(Color(0xFF2B3140).copy(alpha = if (left) dark else 0f), Color(0xFF2B3140).copy(alpha = if (left) 0f else dark)),
                    corner.x, corner.x + area.width), corner, area)
                drawRect(Color(0xFF2B3140).copy(alpha = dark * 0.6f), corner, area)
            }
        }
        val side = minOf(h * 0.27f, w * 0.34f)
        val x by animateFloatAsState(if (at >= 0) (at + 0.5f) / spots.size else 0.5f, tween(500), label = "walk")
        val y = h * (0.85f - 0.66f * way)
        val shrink = 1f - 0.25f * way
        if (bike) picture("bicycle", w * x + if (walking) side * 0.42f else 0.dp, y + side * if (walking) 0.24f else 0.34f, side * 0.72f * shrink)
        Image(pictures.getValue("${if (bike) "boy" else "pair"}_back_${if (sin(way * 34f) > 0) 1 else 0}"), null,
            Modifier.absoluteOffset(w * x - side * shrink / 2, y - side * shrink / 2).size(side * shrink).testTag("walkers"))
        if (light) Canvas(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(
            middle(safeSpot) - minOf(w / spots.size * 0.33f, h * 0.18f) - h * 0.1f, h * 0.05f).size(h * 0.1f, h * 0.22f)) { lamp(green) }
    }

    private fun DrawScope.ground() {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFBFE6F5), Color(0xFFEFF9F4)), 0f, h * 0.2f))
        drawRect(Color(0xFF8DBB62), Offset(0f, h * 0.14f), Size(w, h * 0.1f))
        drawRect(Color(0xFFD5D2C8), Offset(0f, h * 0.22f), Size(w, h * 0.06f))
        drawRect(Color(0xFF6B7280), Offset(0f, h * 0.28f), Size(w, h * 0.46f))
        drawRect(Color(0xFFD5D2C8), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
        for (i in 0..15) {
            for (y in listOf(0.27f, 0.735f)) drawRect(if (i % 2 == 0) Color.White else Color(0xFF9AA3AF), Offset(w * i / 16, h * y), Size(w / 16, h * 0.014f))
            drawRect(Color.White, Offset(w * i / 16 + w * 0.012f, h * 0.483f), Size(w * 0.036f, h * 0.01f))
        }
        for ((i, spot) in spots.withIndex()) if (spot.safe) {
            val wide = minOf(w / spots.size * 0.66f, h * 0.36f)
            val left = w * (i + 0.5f) / spots.size - wide / 2
            drawRect(Color(0xFF6B7280), Offset(left, h * 0.284f), Size(wide, h * 0.45f))
            for (stripe in 0..6) drawRect(Color.White, Offset(left, h * (0.3f + 0.0625f * stripe)), Size(wide, h * 0.036f))
        }
    }

    /** The light for people: a red man that stands and a green man that walks. */
    private fun DrawScope.lamp(green: Boolean) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF5C6675), Offset(w * 0.46f, h * 0.55f), Size(w * 0.08f, h * 0.45f))
        drawRoundRect(Color(0xFF20242C), Offset(w * 0.12f, 0f), Size(w * 0.76f, h * 0.62f), CornerRadius(w * 0.16f))
        for (go in listOf(false, true)) {
            val middle = Offset(w / 2, h * if (go) 0.455f else 0.165f)
            val on = go == green
            val color = if (go) Color(0xFF38D26B) else Color(0xFFFF4136)
            if (on) drawCircle(color.copy(alpha = 0.28f), w * 0.36f, middle)
            val ink = if (on) color else color.copy(alpha = 0.2f)
            val r = w * 0.26f
            drawCircle(ink, r * 0.25f, middle - Offset(0f, r * 0.7f))
            val spread = if (go) 0.5f else 0.16f
            drawLine(ink, middle - Offset(0f, r * 0.35f), middle + Offset(0f, r * 0.2f), r * 0.38f, StrokeCap.Round)
            for (side in listOf(-1, 1)) {
                drawLine(ink, middle + Offset(0f, r * 0.2f), middle + Offset(side * r * spread, r * 0.95f), r * 0.24f, StrokeCap.Round)
                drawLine(ink, middle - Offset(0f, r * 0.35f), middle + Offset(side * r * (spread + 0.12f), r * 0.1f), r * 0.18f, StrokeCap.Round)
            }
        }
    }
}
