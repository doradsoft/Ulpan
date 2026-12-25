package com.doradsoft.ulpan.opposites

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private val turnQuestion = Reading("הופ|כים את ה|תמו|נה", "hof|χˈim ʔˈet ha|tmu|nˈa")
private val mirrorQuestion = Reading("אי|פה ה|ה|פך?", "ʔˈej|fo ha|hˈe|feχ")
private val mirrored = Reading("ה|פוך על ה|פוך!", "ha|fˈuχ ʔˈal ha|fˈuχ")
private val notOpposite = Reading("זה לא ה|ה|פך", "zˈe lˈo ha|hˈe|feχ")
private val storyQuestion = Reading("הופ|כים את ה|סי|פור", "hof|χˈim ʔˈet ha|si|pˈuʁ")
private val storyTurned = Reading("ה|סי|פור הת|ה|פך!", "ha|si|pˈuʁ hit|ha|pˈeχ")

/** A finger turns the picture into its opposite, and the word turns with it. [back] starts from the second word. */
internal class TurnRound(val scene: Scene, val back: Boolean) : Challenge {
    val from = if (back) scene.b else scene.a
    val to = if (back) scene.a else scene.b
    override val question = turnQuestion
    override val source = "גוררים את התמונה או מקישים עליה"
    override val autoReadings = listOf(from)
    override val readings get() = listOf(from, to)
    override val completionReading get() = to
    override val missReading get() = null
    override val varietyKey get() = "$scene$back"
    override val hint = TimedHint(4000)
    override val minimumHeight = 520.dp
    override val progressValue get() = 0

    /** How much of the way is done. */
    internal var part by mutableFloatStateOf(0f)
        private set

    /** Turns the scene by a part of the way, and tells whether it is all the way there. */
    internal fun turn(by: Float): Boolean {
        hint.dismiss()
        part = (part + by).coerceIn(0f, 1f)
        if (part < 0.97f) return false
        part = 1f
        return true
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = scenePictures(listOf(scene))
        val hand = rememberPictures(listOf("hand")).getValue("hand")
        val clock = rememberSceneClock()
        val done = if (solved) 1f else part
        val shown by animateFloatAsState(done, spring(dampingRatio = 0.7f, stiffness = 500f), label = "turn")
        val dx = if (back) -scene.dx else scene.dx
        val dy = if (back) -scene.dy else scene.dy
        fun act(by: Float) {
            if (!solved && part < 1f && turn(by)) answer(true)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).teaches("scene", !solved) { size ->
                    val middle = Offset(size.width / 2, size.height / 2)
                    val way = Offset(dx, dy) * (minOf(size.width, size.height) * 0.25f)
                    listOf(middle - way, middle + way)
                }.pointerInput(solved) {
                    if (!solved) detectDragGestures { change, move ->
                        change.consume()
                        act((move.x * dx + move.y * dy) / (minOf(size.width, size.height) * 0.6f))
                    }
                }.answerClick(enabled = !solved, onPreview = { reader.preview(from) }) { act(0.34f) }.testTag("scene").semantics { contentDescription = from.text }) {
                    draw(scene, if (back) 1 - shown else shown, pictures)
                    if (hint.visible && !solved) {
                        val way = (clock.floatValue * 0.7f) % 1f - 0.5f
                        val side = size.minDimension * 0.2f
                        val middle = center + Offset(dx, dy) * (way * size.minDimension * 0.5f)
                        put(hand, Offset(middle.x - side / 2, middle.y - side / 2), Size(side, side), 1f - abs(way) * 1.2f)
                    }
                }
                // The first word is at the right, and the second one turns around with the picture.
                Row(Modifier.fillMaxWidth().height(84.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    val open = shown > 0.5f
                    Plate(if (open) to.text else "?", if (open) Color(0xFFDDF0D3) else Color(0xFFF1E6D0), Modifier.weight(1f).widthIn(max = 280.dp).graphicsLayer {
                        rotationX = if (open) (shown - 1) * 180 else shown * 180
                        cameraDistance = 12 * density
                    }) { if (open) reader.preview(to) }
                    Line("↔", 34.sp, lines = 1)
                    Plate(from.text, Color.White, Modifier.weight(1f).widthIn(max = 280.dp)) { reader.preview(from) }
                }
            }
        }
    }
}

@Composable
private fun Plate(text: String, color: Color, modifier: Modifier, read: () -> Unit) = Box(modifier.fillMaxHeight().background(color, RoundedCornerShape(20.dp)).answerClick(onPreview = read, onClick = read), Alignment.Center) { Line(text, 32.sp, lines = 1) }

/** One card of a pair. */
internal data class Side(val pair: Int, val second: Boolean)

/** Cards that are put on their opposites. A pair that was found becomes one card with two halves. */
internal class MirrorRound(val pairs: List<Contrast>, random: Random) : Challenge {
    val cards = pairs.indices.flatMap { listOf(Side(it, false), Side(it, true)) }.shuffled(random)
    override val question = mirrorQuestion
    override val source = "שמים כרטיס על ההפך שלו"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = pairs.flatMap { listOf(it.a, it.b) } + notOpposite
    override val completionReading get() = mirrored
    override val missReading get() = notOpposite
    override val varietyKey get() = cards.joinToString { reading(it).text }
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = found.size

    internal var found by mutableStateOf(emptyList<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun reading(side: Side) = pairs[side.pair].let { if (side.second) it.b else it.a }

    internal fun put(card: Int, onto: Int): Boolean? {
        val pair = cards[card].pair
        if (card == onto || pair in found || cards[onto].pair in found) return null
        hint.dismiss()
        if (cards[onto].pair != pair) {
            missed = card
            attempt++
            return false
        }
        found = found + pair
        return if (found.size == pairs.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = scenePictures(pairs.mapNotNull { it.scene })
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val pictured = pairs.all { it.scene != null }
        val gone = if (solved) pairs.indices.toList() else found
        fun act(card: Int, onto: Int) {
            if (!solved) put(card, onto)?.let(answer)
            picked = null
        }
        val lit = if (hint.visible) cards.indices.filter { cards[it].pair == pairs.indices.firstOrNull { pair -> pair !in gone } } else emptyList()
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val columns = if (maxWidth < 620.dp) 2 else if (cards.size == 6) 3 else 4
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
                    for (row in cards.indices.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp)) {
                        for (card in row) {
                            val side = cards[card]
                            val reading = reading(side)
                            if (side.pair in gone) Box(Modifier.weight(1f)) else DragCard("side-$card", reading, picked == card || over == card || card in lit, if (missed == card) shake.value else 0f, frames.filterKeys { it != card && cards[it].pair !in gone }, reader, { over = it }, { act(card, it) }, {
                                val first = picked
                                if (first == null || first == card) {
                                    picked = card
                                    reader.preview(reading)
                                } else act(first, card)
                            }, Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { frames[card] = it.boundsInRoot() }, words = true) { Face(side, pictures, if (pictured) 24 else 26) }
                        }
                        repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp), maxItemsInEachRow = 4) {
                for (i in pairs.indices) {
                    val pair = gone.getOrNull(i)
                    val turn by animateFloatAsState(if (pair == null) 0f else 360f, tween(700), label = "pair")
                    Row(Modifier.weight(1f).widthIn(max = 230.dp).height(if (pictured) 92.dp else 64.dp).graphicsLayer {
                        rotationY = turn
                        cameraDistance = 12 * density
                    }.clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1E6D0))) {
                        if (pair != null) for (second in listOf(false, true)) {
                            val reading = reading(Side(pair, second))
                            Box(Modifier.weight(1f).fillMaxHeight().background(if (second) Color(0xFFD9ECFB) else Color(0xFFFFF0C2)).answerClick(onPreview = { reader.preview(reading) }) { reader.preview(reading) }, Alignment.Center) { Face(Side(pair, second), pictures, 15) }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Face(side: Side, pictures: Map<String, ImageBitmap>, size: Int) = Column(Modifier.fillMaxSize().padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        pairs[side.pair].scene?.let { scene -> Canvas(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp))) { draw(scene, if (side.second) 1f else 0f, pictures) } }
        Line(reading(side).text, size.sp, lines = 1)
    }
}

/** What is asked and said around a story. */
internal data class Tale(val question: Reading, val source: String, val done: Reading, val miss: Reading)

internal val oppositeTale = Tale(storyQuestion, "שמים על כל מילה מודגשת את ההפך שלה", storyTurned, notOpposite)

/** A story whose marked words wait for the right ones out of [words]. */
internal class StoryRound(val bits: List<Bit>, val words: List<Reading>, private val tale: Tale) : Challenge {
    override val question get() = tale.question
    override val source get() = tale.source
    override val autoReadings = bits.flatMap { listOf(it.text, it.from) }
    override val readings get() = autoReadings + words + tale.miss
    override val completionReading get() = tale.done
    override val missReading get() = tale.miss
    override val varietyKey get() = "${bits.first().text.text}${words.map { it.text }}"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = turned.size

    internal var turned by mutableStateOf(emptySet<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun put(word: Int, bit: Int): Boolean? {
        if (bit in turned || words[word] in turned.map { bits[it].to }) return null
        hint.dismiss()
        if (bits[bit].to != words[word]) {
            missed = word
            attempt++
            return false
        }
        turned = turned + bit
        return if (turned.size == bits.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val whole by animateFloatAsState(if (solved) 360f else 0f, tween(1100), label = "story")
        fun act(word: Int, bit: Int) {
            if (!solved) put(word, bit)?.let(answer)
        }
        val waiting = bits.indices.firstOrNull { it !in turned }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.fillMaxWidth().weight(1f).graphicsLayer {
                    rotationX = whole
                    cameraDistance = 14 * density
                }.background(Brush.verticalGradient(listOf(Color(0xFFFFF6DC), Color(0xFFFFE6B0))), RoundedCornerShape(24.dp)).border(4.dp, Color(0xFFE0B65E), RoundedCornerShape(24.dp)).padding(16.dp),
                Arrangement.SpaceEvenly, Alignment.CenterHorizontally,
            ) {
                for ((i, bit) in bits.withIndex()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Line(bit.text.text, 28.sp, Modifier.answerClick(onPreview = { reader.preview(bit.text) }) { reader.preview(bit.text) }, lines = 1)
                    val turn by animateFloatAsState(if (solved || i in turned) 1f else 0f, tween(600), label = "word")
                    val word = if (turn > 0.5f) bit.to else bit.from
                    Box(
                        Modifier.graphicsLayer {
                            rotationX = if (turn > 0.5f) (turn - 1) * 180 else turn * 180
                            cameraDistance = 12 * density
                        }.onGloballyPositioned { frames[i] = it.boundsInRoot() }
                            .background(if (turn > 0.5f) Color(0xFFBFE3B4) else if (over == i || hint.visible && i == waiting) Color(0xFFFFC23C) else Color(0xFFD9ECFB), RoundedCornerShape(16.dp))
                            .answerClick(onPreview = { reader.preview(word) }) { picked?.takeIf { i !in turned && !solved }?.let { act(it, i) } ?: reader.preview(word) }.testTag("bit-$i").padding(horizontal = 16.dp, vertical = 12.dp),
                    ) { Line(word.text, 28.sp, lines = 1) }
                }
            }
            if (!solved) Hand(words.indices.toList(), { words[it] !in turned.map { bit -> bits[bit].to } }, 64.dp, 2) { word, modifier ->
                DragCard("word-$word", words[word], picked == word || hint.visible && waiting != null && bits[waiting].to == words[word], if (missed == word) shake.value else 0f, frames, reader, { over = it }, { act(word, it) }, {
                    picked = word
                    reader.preview(words[word])
                }, modifier, words = true) { Line(words[word].text, 23.sp, lines = 1) }
            }
        }
    }
}

@Composable
private fun scenePictures(scenes: List<Scene>) = rememberPictures(scenes.flatMap { scene -> scene.layers.map { it.picture } }.distinct())

/** The scene at a [part] of the way from its first word to its second one. */
private fun DrawScope.draw(scene: Scene, part: Float, pictures: Map<String, ImageBitmap>) {
    fun color(look: Look.() -> Long) = lerp(Color(scene.from.look()), Color(scene.to.look()), part)
    fun between(from: Float, to: Float) = from + (to - from) * part
    drawRect(Brush.verticalGradient(listOf(color { top }, color { bottom })))
    val square = size.minDimension
    val left = (size.width - square) / 2
    val above = size.height - square
    drawRect(color { floor }, Offset(0f, size.height * 0.82f), Size(size.width, size.height * 0.18f))
    for (layer in scene.layers) {
        val picture = pictures.getValue(layer.picture)
        val height = square * between(layer.from.height, layer.to.height)
        val drawn = Size(height * picture.width / picture.height * between(layer.from.sx, layer.to.sx), height * between(layer.from.sy, layer.to.sy))
        val foot = Offset(left + square * between(layer.from.x, layer.to.x), above + square * between(layer.from.foot, layer.to.foot))
        rotate(between(layer.from.turn, layer.to.turn), foot - Offset(0f, drawn.height / 2)) { put(picture, foot - Offset(drawn.width / 2, drawn.height), drawn, between(layer.from.alpha, layer.to.alpha)) }
    }
}

private fun DrawScope.put(picture: ImageBitmap, at: Offset, size: Size, alpha: Float) {
    if (alpha > 0f) drawImage(picture, dstOffset = IntOffset(at.x.roundToInt(), at.y.roundToInt()), dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)), alpha = alpha.coerceIn(0f, 1f))
}
