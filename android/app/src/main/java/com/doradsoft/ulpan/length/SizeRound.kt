package com.doradsoft.ulpan.length

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.DragCard
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.rememberShake
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.maleCount
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.random.Random
import kotlinx.coroutines.delay

/** Something with a size that everybody knows. Its [tag] is in a unit that hides how large it is, and [also] is the same size in another one. */
internal enum class Sized(val picture: String, val reading: Reading, val mm: Int, val tag: Reading, val also: String) {
    ANT("ant", Reading("נ|מ|לה", "ne|ma|lˈa"), 5, lengthReading(5, small = true), "0.5\u00a0ס״מ"),
    PENCIL("pencil", Reading("עי|פ|רון", "ʔi|pa|ʁˈon"), 180, lengthReading(180, small = true), "18\u00a0ס״מ"),
    SHOE("shoe", Reading("נ|על", "nˈa|ʔal"), 270, lengthReading(270, small = true), "27\u00a0ס״מ"),
    DOOR("door", Reading("ד|לת", "dˈe|let"), 2000, lengthReading(2000), "2\u00a0מטרים"),
    ELEPHANT("elephant", Reading("פיל", "pˈil"), 3000, lengthReading(3000), "3\u00a0מטרים"),
    BUS("bus_side", Reading("או|טו|בוס", "ʔˈo|to|bus"), 12_000, meters(12), "1,200\u00a0ס״מ"),
}

internal fun meters(n: Int) = Reading("$n\u00a0מטרים", maleCount(n, "mˈeteʁ", "mˈetʁim"))

private val sizeQuestion = Reading("מה ה|גו|דל ה|א|מי|תי?", "mˈa ha|ɡˈo|del ha|ʔa|mi|tˈi")
private val giant = Reading("ע|נק!", "ʔa|nˈak")
private val tiny = Reading("ז|עיר!", "za|ʔˈiʁ")

/** The labels of sizes fell off. A thing that gets a wrong label takes that size for a moment. Keep in sync with SwiftUI. */
internal class SizeRound(val things: List<Sized>, val tags: List<Sized>) : Challenge {
    override val question = sizeQuestion
    override val source = "10 מ״מ הם 1 ס״מ, ו־100 ס״מ הם מטר אחד"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = things.flatMap { listOf(it.reading, it.tag) } + giant + tiny
    override val completionReading get() = things.last().tag
    override val missReading get() = missed?.let { (tag, thing) -> if (tag.mm > thing.mm) giant else tiny }
    override val varietyKey get() = things.joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 600.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptySet<Sized>())
        private set
    internal var picked by mutableStateOf<Sized?>(null)
        private set
    /** The wrong label and the thing that got it. */
    internal var missed by mutableStateOf<Pair<Sized, Sized>?>(null)
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun pick(tag: Sized) {
        hint.dismiss()
        picked = if (picked == tag) null else tag
    }

    internal fun put(tag: Sized, thing: Sized): Boolean? {
        if (tag in placed || thing in placed) return null
        hint.dismiss()
        picked = null
        if (tag != thing) {
            missed = tag to thing
            attempt++
            return false
        }
        placed = placed + thing
        return if (placed.size == things.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        tags.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(things.map { it.picture })
        val places = remember { mutableStateMapOf<Sized, Rect>() }
        var over by remember { mutableStateOf<Sized?>(null) }
        val shake = rememberShake(attempt)
        val grow = remember { Animatable(1f) }
        LaunchedEffect(attempt) {
            missed?.let { (tag, thing) ->
                grow.animateTo(if (tag.mm > thing.mm) 3.4f else 0.08f, tween(450))
                delay(500)
                grow.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 200f))
            }
        }
        fun give(tag: Sized, thing: Sized) {
            if (solved) return
            val result = put(tag, thing)
            if (result == null && tag in placed) reader.preview(tag.tag)
            result?.let(answer)
        }
        val next = if (hint.visible) picked ?: tags.firstOrNull { it !in placed } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val columns = if (maxWidth > 620.dp) 4 else 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (row in things.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                        for (thing in row) {
                            val there = solved || thing in placed
                            val lit = over == thing || next == thing
                            Column(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[thing] = it.boundsInRoot() }.clip(RoundedCornerShape(20.dp)).background(Color(0xFFE3F1F7))
                                .border(if (lit) 5.dp else 2.dp, Color(if (lit) 0xFFE79D13 else 0xFFB9D3DF), RoundedCornerShape(20.dp))
                                .answerClick(onPreview = { reader.preview(thing.reading) }) { picked?.let { give(it, thing) } ?: reader.preview(thing.reading) }
                                .padding(8.dp).testTag("size-$thing"), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                                Image(pictures.getValue(thing.picture), thing.reading.text, Modifier.weight(1f).fillMaxWidth(0.72f).padding(vertical = 8.dp).graphicsLayer {
                                    scaleX = if (missed?.second == thing) grow.value else 1f
                                    scaleY = scaleX
                                })
                                Column(Modifier.fillMaxWidth().height(58.dp).background(if (there) Color(0xFFFFF7DC) else Color(0x22000000), RoundedCornerShape(12.dp)),
                                    Arrangement.Center, Alignment.CenterHorizontally) {
                                    if (there) {
                                        Line(thing.tag.text, 20.sp, lines = 1)
                                        Line("= ${thing.also}", 17.sp, color = Color(0xFF9A6B14), lines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(tags.indices.toList(), { tags[it] !in placed }, 58.dp, 2) { i, modifier ->
                val tag = tags[i]
                DragCard("tag-$tag", tag.tag, picked == tag || next == tag, if (missed?.first == tag) shake.value else 0f, places, reader, { over = it }, { give(tag, it) }, {
                    pick(tag)
                    reader.preview(tag.tag)
                }, modifier, words = true) { Line(tag.tag.text, 22.sp, lines = 1) }
            }
        }
    }

    companion object {
        /** The sizes are far from each other, so knowing the units is enough. */
        fun deal(random: Random): SizeRound {
            val things = listOf(Sized.ANT, listOf(Sized.PENCIL, Sized.SHOE).random(random), listOf(Sized.DOOR, Sized.ELEPHANT).random(random), Sized.BUS)
            return SizeRound(things.shuffled(random), things.shuffled(random))
        }
    }
}
