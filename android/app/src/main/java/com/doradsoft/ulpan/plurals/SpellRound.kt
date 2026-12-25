package com.doradsoft.ulpan.plurals

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private val spellQuestion = Reading("מה ה|סי|ו|מת?", "mˈa ha|si|jˈo|met")
private val otherEnding = Reading("סי|ו|מת א|ח|רת", "si|jˈo|met ʔa|χˈe|ʁet")
private val onlyTwo = Reading("כאן יש שני|ים", "kˈan jˈeʃ ʃnˈa|jim")
private val moreThanTwo = Reading("כאן יש הר|בה", "kˈan jˈeʃ haʁ|bˈe")
private val two = Reading("שני|ים", "ʃnˈa|jim")
private val many = Reading("הר|בה", "haʁ|bˈe")
private val magic = Reading("א|יזה ק|סם!", "ʔˈej|ze kˈe|sem")
private const val MANY = 6

/** Magic that multiplies: an ending that is put on its word turns one thing into two or into many. */
internal class SpellRound(val spells: List<Spell>) : Challenge {
    override val question = spellQuestion
    override val source = "גוררים סיומת אל המילה, והקסם מכפיל"
    override val autoReadings get() = listOf(spell.one)
    override val readings get() = spells.flatMap { spell -> listOf(spell.one, spell.many) + spell.parts.flatMap { listOf(it.one, it.many) } } + Ending.entries.map { it.reading } + listOf(two, many, otherEnding, onlyTwo, moreThanTwo)
    override val completionReading get() = magic
    override val missReading get() = missed
    override val varietyKey get() = spells.joinToString { it.many.text }
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = at * 2 + done.size

    internal var at by mutableIntStateOf(0)
        private set
    internal var done by mutableStateOf(emptySet<Int>())
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var wrong by mutableStateOf<Ending?>(null)
    private var attempt by mutableIntStateOf(0)
    internal val spell get() = spells[at]
    internal val multiplied get() = done.size == spell.parts.size

    internal fun put(ending: Ending, part: Int): Boolean? {
        if (part in done) return null
        hint.dismiss()
        if (spell.parts[part].ending != ending) {
            missed = if (spell.two) onlyTwo else if (ending == Ending.AYIM) moreThanTwo else otherEnding
            wrong = ending
            attempt++
            return false
        }
        done = done + part
        return if (multiplied && at == spells.lastIndex) true else null
    }

    /** The next thing comes after the last one was multiplied. */
    internal fun next(): Boolean {
        if (!multiplied || at == spells.lastIndex) return false
        done = emptySet()
        at++
        return true
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(spells.map { it.picture }.distinct())
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Ending?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        val grown = remember { Animatable(0f) }
        val all = solved || multiplied
        val waiting = spell.parts.indices.firstOrNull { it !in done }
        LaunchedEffect(at, all) {
            if (!all) grown.snapTo(0f) else {
                grown.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 90f))
                if (!solved) {
                    delay(900)
                    next()
                }
            }
        }
        fun act(ending: Ending, part: Int) {
            if (solved || multiplied) return
            val result = put(ending, part)
            if (result != null) answer(result) else {
                picked = null
                reader.preview(if (multiplied) spell.many else spell.parts[part].many)
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).answerClick(onPreview = { reader.preview(if (all) spell.many else spell.one) }) { reader.preview(if (all) spell.many else spell.one) }) {
                    val wide = maxWidth
                    val tall = maxHeight
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFF2B1F63), Color(0xFF7B5BC7))))
                        for (i in 0..26) drawCircle(Color.White.copy(alpha = 0.35f + 0.3f * sin(clock.floatValue * 2 + i)), (1.5f + i % 3).dp.toPx(), Offset(size.width * ((i * 37 % 100) / 100f), size.height * ((i * 53 % 78) / 100f)))
                        drawOval(Color(0xFFF2C14E), Offset(size.width * 0.06f, size.height * 0.8f), Size(size.width * 0.88f, size.height * 0.18f))
                        drawOval(Color(0xFFFFE08A), Offset(size.width * 0.09f, size.height * 0.8f), Size(size.width * 0.82f, size.height * 0.14f))
                        // Sparks fly out of the thing while it is multiplied.
                        val part = grown.value
                        if (part > 0f && part < 0.98f) for (i in 0..17) {
                            val turn = i * 2 * PI.toFloat() / 18
                            val far = size.minDimension * (0.15f + 0.45f * part)
                            drawCircle(Color(if (i % 2 == 0) 0xFFFFE08A else 0xFFFF9BD2).copy(alpha = (1 - part).coerceIn(0f, 1f)), (7 - i % 3 * 2).dp.toPx(), Offset(size.width / 2 + cos(turn) * far, size.height * 0.5f + sin(turn) * far))
                        }
                    }
                    val count = if (all) if (spell.two) 2 else MANY else 1
                    val columns = if (count == 1) 1 else if (count == 2) 2 else if (wide > tall * 1.6f) MANY else 3
                    val rows = (count + columns - 1) / columns
                    val big = minOf(wide * 0.6f, tall * 0.62f)
                    val cell = if (count == 1) big else minOf(wide * 0.94f / columns, tall * 0.8f / rows)
                    val part = if (all) grown.value else 0f
                    for (i in 0 until count) {
                        val x = wide / 2 + cell * (i % columns - (columns - 1) / 2f) * part
                        val y = tall * 0.47f + cell * (i / columns - (rows - 1) / 2f) * part
                        val side = lerp(big, cell * 0.92f, part)
                        Image(pictures.getValue(spell.picture), null, Modifier.offset(x - side / 2, y - side / 2).size(side))
                    }
                    val sign = if (spell.two) two else many
                    Box(Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color(0xFFFFE08A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(sign) }) { reader.preview(sign) }.padding(horizontal = 14.dp, vertical = 6.dp)) { Line(if (spell.two) "×2" else sign.text, 24.sp, lines = 1) }
                }
                // The words, from the right, each with a place for its ending.
                Row(Modifier.fillMaxWidth().height(74.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    for (i in spell.parts.indices.reversed()) {
                        val part = spell.parts[i]
                        val there = solved || i in done
                        val word = if (there) part.many else part.one
                        Row(
                            Modifier.weight(1f, false).width(300.dp).fillMaxHeight().onGloballyPositioned { frames[i] = it.boundsInRoot() }
                                .background(if (there) Color(0xFFDDF0D3) else if (over == i || hint.visible && i == waiting) Color(0xFFFFC23C) else Color(0xFFFFF0C2), RoundedCornerShape(16.dp))
                                .answerClick(onPreview = { reader.preview(word) }) { picked?.takeIf { !there }?.let { act(it, i) } ?: reader.preview(word) }.testTag("word-$i").padding(horizontal = 8.dp),
                            Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
                        ) {
                            if (!there) Box(Modifier.size(50.dp, 46.dp).border(3.dp, Color(0xFFB79B5B), RoundedCornerShape(12.dp)), Alignment.Center) { Line("?", 20.sp, lines = 1) }
                            Line(word.text, 27.sp, lines = 1)
                        }
                    }
                }
                if (!solved) Hand(Ending.entries.map { it.ordinal }, { true }, 62.dp, 3) { card, modifier ->
                    val ending = Ending.entries[card]
                    DragCard("ending-${ending.name}", ending.reading, picked == ending || hint.visible && waiting != null && spell.parts[waiting].ending == ending, if (wrong == ending) shake.value else 0f, frames, reader, { over = it }, { act(ending, it) }, {
                        picked = ending
                        reader.preview(ending.reading)
                    }, modifier, words = true) { Line("־${ending.reading.text}", 26.sp, lines = 1) }
                }
            }
        }
    }
}
