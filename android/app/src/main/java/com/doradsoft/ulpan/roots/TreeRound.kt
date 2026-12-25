package com.doradsoft.ulpan.roots

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val findRoot = Reading("מה ה|שו|רש?", "mˈa ha|ʃˈo|ʁeʃ")
private val findFamily = Reading("מי מה|מש|פ|חה?", "mˈi meha|miʃ|pa|χˈa")
private val notInRoot = Reading("האות לא ב|שו|רש", "haʔˈot lˈo ba|ʃˈo|ʁeʃ")
private val otherRoot = Reading("שו|רש א|חר", "ʃˈo|ʁeʃ ʔa|χˈeʁ")
private val blooms = Reading("העץ פו|ר|ח!", "haʔˈets po|ʁˈe|aχ")
private val LEAF = Color(0xFF6DB656)

/** A tree of a root. Letters that are tapped in a word fall to the root stones, and then words of the family become its leaves. */
internal class TreeRound(val root: Root, random: Random) : Challenge {
    val cards = (root.family + root.strays).shuffled(random)
    override val question get() = if (grown) findFamily else findRoot
    override val source get() = if (grown) "גוררים אל העץ מילים מאותו שורש" else if (opened > 0) "האות שנעלמה חוזרת במילה הזאת" else "נוגעים באותיות השורש שבמילה"
    override val autoReadings get() = if (grown) emptyList() else listOf(opening.word)
    override val readings get() = root.openings.map { it.word } + cards + root.letters.map { letterNames.getValue(it) } + listOf(root.reading, findFamily, notInRoot, otherRoot)
    override val completionReading get() = blooms
    override val missReading get() = if (grown) otherRoot else notInRoot
    override val varietyKey get() = root.letters
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = fallen.size + placed.size

    /** Which of the opening words shows. */
    internal var opened by mutableIntStateOf(0)
        private set

    /** The letters of the root that fell to their stones, with where each came from: from the right, between 0 and 1. */
    internal var fallen by mutableStateOf(emptyMap<Int, Float>())
        private set

    /** The words that became leaves. */
    internal var placed by mutableStateOf(emptyList<Int>())
        private set
    private var wrong by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)
    internal val opening get() = root.openings[opened]
    internal val grown get() = fallen.size == root.letters.length

    internal fun tap(letter: Int): Boolean? {
        if (grown) return null
        val place = opening.place(letter)
        if (place in fallen) return null
        hint.dismiss()
        if (place == null) return miss(letter)
        fallen = fallen + (place to (letter + 0.5f) / opening.pattern.length)
        if (!grown && opening.pattern.indices.all { i -> opening.place(i)?.let { it in fallen } != false }) opened++
        return null
    }

    internal fun hang(card: Int): Boolean? {
        if (card in placed) return null
        hint.dismiss()
        if (cards[card] !in root.family) return miss(card)
        placed = placed + card
        return if (placed.size == root.family.size) true else null
    }

    private fun miss(at: Int): Boolean {
        wrong = at
        attempt++
        return false
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        val whole = solved || grown
        val green by animateFloatAsState(if (whole) 0.55f + 0.45f * (if (solved) 1f else placed.size / root.family.size.toFloat()) else 0.12f + 0.3f * fallen.size / root.letters.length, tween(900), label = "green")
        fun letter(i: Int) {
            if (solved || grown) return
            val name = opening.place(i)?.let { letterNames.getValue(root.letters[it]) }
            when (tap(i)) {
                false -> answer(false)
                else -> name?.let(reader::preview)
            }
        }
        fun card(i: Int) {
            if (!solved) hang(i)?.let(answer) ?: reader.preview(cards[i])
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).onGloballyPositioned { frames[0] = it.boundsInRoot() }
                        .answerClick(onPreview = { if (whole) reader.preview(root.reading) }) { picked?.takeIf { whole && !solved }?.let(::card) ?: if (whole) reader.preview(root.reading) else Unit }.testTag("tree"),
                ) {
                    val wide = maxWidth
                    val tall = maxHeight
                    val count = root.letters.length
                    val stone = minOf(56.dp, wide / (count + 2))
                    fun stoneX(i: Int) = wide / 2 + stone * 1.35f * ((count - 1) / 2f - i)
                    val stoneY = tall * 0.89f
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val bark = Color(0xFF8A5A34)
                        drawRect(Brush.verticalGradient(listOf(Color(0xFF9FDCF7), Color(0xFFEAF8FD))))
                        drawRect(Color(0xFF7A5230), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
                        drawRect(Color(0xFF7DBB5E), Offset(0f, h * 0.7f), Size(w, h * 0.04f))
                        val half = minOf(w * 0.05f, h * 0.05f)
                        for (i in 0 until count) {
                            val x = stoneX(i).toPx()
                            drawPath(Path().apply {
                                moveTo(w / 2, h * 0.68f)
                                quadraticTo(w / 2 + (x - w / 2) * 0.2f, h * 0.8f, x, stoneY.toPx())
                            }, Color(if (i in fallen || solved) 0xFFE9B949 else 0xFFB98A5E), style = Stroke(half * 0.7f, cap = StrokeCap.Round))
                        }
                        drawPath(Path().apply {
                            moveTo(w / 2 - half * 1.7f, h * 0.73f)
                            quadraticTo(w / 2 - half * 0.6f, h * 0.62f, w / 2 - half * 0.7f, h * 0.36f)
                            lineTo(w / 2 + half * 0.7f, h * 0.36f)
                            quadraticTo(w / 2 + half * 0.6f, h * 0.62f, w / 2 + half * 1.7f, h * 0.73f)
                            close()
                        }, bark)
                        for (side in listOf(-1f, 1f)) for ((x, y) in listOf(0.3f to 0.16f, 0.34f to 0.36f)) drawPath(Path().apply {
                            moveTo(w / 2, h * 0.52f)
                            quadraticTo(w / 2 + side * w * x * 0.4f, h * y * 1.15f, w / 2 + side * w * x, h * y)
                        }, bark, style = Stroke(half * 0.6f, cap = StrokeCap.Round))
                        // The leaves come out as the root is found, and grow with the family.
                        for (i in 0 until 60) {
                            val out = ((green - i / 60f) * 6).coerceIn(0f, 1f)
                            if (out == 0f) continue
                            val turn = i * 2.4f
                            val far = sqrt((i + 0.5f) / 60f)
                            val sway = sin(clock.floatValue * 1.2f + i) * 3.dp.toPx()
                            drawCircle(listOf(LEAF, Color(0xFF86C96B), Color(0xFF57A347))[i % 3].copy(alpha = 0.92f), h * 0.075f * out, Offset(w / 2 + cos(turn) * far * w * 0.41f + sway, h * 0.27f + sin(turn) * far * h * 0.21f))
                            if (solved && i % 6 == 0) drawCircle(Color(0xFFFFB7D5), h * 0.022f, Offset(w / 2 + cos(turn) * far * w * 0.41f + sway, h * 0.27f + sin(turn) * far * h * 0.21f))
                        }
                    }
                    for (i in root.letters.indices) {
                        val there = solved || i in fallen
                        val fall by animateFloatAsState(if (there) 1f else 0f, tween(800, easing = FastOutSlowInEasing), label = "letter")
                        Box(Modifier.offset(stoneX(i) - stone / 2, stoneY - stone / 2).size(stone).background(if (there && fall > 0.95f) Color(0xFFFFDF80) else Color(0xFFD9D4CB), RoundedCornerShape(stone * 0.4f)).border(3.dp, Color(0xFF9B9387), RoundedCornerShape(stone * 0.4f)), Alignment.Center) { if (!there) Line("?", 20.sp, color = Color(0xFF9B9387), lines = 1) }
                        if (there) {
                            val from = wide / 2 + minOf(wide * 0.94f, 64.dp * opening.pattern.length) * (0.5f - (fallen[i] ?: 0.5f))
                            Box(Modifier.offset(lerp(from, stoneX(i), fall) - stone / 2, lerp(tall * 0.27f, stoneY, fall) - stone / 2).size(stone), Alignment.Center) { Line(root.shape(i), 30.sp, lines = 1) }
                        }
                    }
                    if (!whole) {
                        // The letters of the word, from the right.
                        val length = opening.pattern.length
                        val tile = minOf(wide * 0.94f / length, 64.dp)
                        for (i in 0 until length) {
                            val place = opening.place(i)
                            val found = place in fallen
                            val shift = if (wrong == i) (sin(shake.value * 22f) * 8 * shake.value).dp else 0.dp
                            Box(
                                Modifier.offset(wide / 2 + tile * (length / 2f - i - 1) + 2.dp + shift, tall * 0.27f - 32.dp).size(tile - 4.dp, 64.dp)
                                    .background(if (found) Color(0xFFFFDF80) else if (hint.visible && place != null) Color(0xFFFFC23C) else Color.White, RoundedCornerShape(12.dp)).border(2.dp, if (found) Color(0xFFE79D13) else Color(0xFFB9C8D0), RoundedCornerShape(12.dp))
                                    .answerClick(onPreview = { reader.preview(opening.word) }) { letter(i) }.testTag("letter-$i"),
                                Alignment.Center,
                            ) { Line("${opening.word.text[i]}", 34.sp, lines = 1) }
                        }
                    } else {
                        val words = listOf(root.openings[0].word) + if (solved) root.family else placed.map { cards[it] }
                        val spots = listOf(0.5f to 0.09f, 0.24f to 0.22f, 0.76f to 0.22f, 0.5f to 0.36f)
                        for ((i, word) in words.withIndex()) {
                            val width = minOf(wide * 0.36f, 150.dp)
                            Box(Modifier.offset(wide * spots[i].first - width / 2, tall * spots[i].second - 21.dp).size(width, 42.dp).background(Color(0xFFF4FCEB), RoundedCornerShape(topStart = 4.dp, topEnd = 22.dp, bottomEnd = 4.dp, bottomStart = 22.dp)).answerClick(onPreview = { reader.preview(word) }) { reader.preview(word) }, Alignment.Center) { Line(word.text, 20.sp, lines = 1) }
                        }
                        if (over) Box(Modifier.fillMaxSize().border(5.dp, Color(0xFFE79D13), RoundedCornerShape(24.dp)))
                    }
                }
                if (whole && !solved) Hand(cards.indices.toList(), { it !in placed }, 58.dp, 3) { i, modifier ->
                    DragCard("card-$i", cards[i], picked == i || hint.visible && cards[i] in root.family, if (wrong == i) shake.value else 0f, frames, reader, { over = it != null }, { card(i) }, {
                        picked = i
                        reader.preview(cards[i])
                    }, modifier, words = true) { Line(cards[i].text, 21.sp, lines = 1) }
                }
            }
        }
    }
}
