package com.doradsoft.ulpan.tefillin

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import kotlin.math.sin
import kotlin.random.Random

private val notHere = Reading("לא כאן", "lˈo kˈan")
private val daysQuestion = Reading("מ|תי מ|ני|חים תפי|לין?", "ma|tˈaj me|ni|χˈim tfi|lˈin")
private val dayIsSign = Reading("ה|יום הוא אות", "ha|jˈom hˈu ʔˈot")
private val daysDone = Reading("ה|כול נ|כון!", "ha|kˈol na|χˈon")
private val rightSide = Reading("י|מין", "ja|mˈin")
private val leftSide = Reading("שמאל", "smˈol")
private val parchment = Color(0xFFFFF3D0)
private val leather = Color(0xFF17181D)

/** Cards that are put in their places: strips in the boxes, blessings or the letter on the sides of the box. */
internal class MatchRound(val match: Match, random: Random) : Challenge {
    val order = match.cards.indices.shuffled(random)
    override val question get() = match.question
    override val source get() = match.source
    override val autoReadings get() = listOfNotNull(match.title)
    override val readings get() = match.cards.distinct() + notHere + listOf(Piece.YAD.reading, Piece.ROSH.reading) + if (match == Match.SHIN) listOf(rightSide, leftSide) else emptyList()
    override val completionReading get() = match.done
    override val missReading get() = notHere
    override val varietyKey get() = "$match$order"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed.size

    /** The card in every place. */
    internal var placed by mutableStateOf(emptyMap<Int, Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun put(card: Int, slot: Int): Boolean? {
        if (slot in placed || card in placed.values) return null
        hint.dismiss()
        if (slot !in match.right[card]) {
            missed = card
            attempt++
            return false
        }
        placed = placed + (slot to card)
        return if (placed.size == match.needed) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("tefillin_yad", "tefillin_rosh", "shin_3", "shin_4", "tefillin_boy", "tefillin_rosh_worn"))
        val places = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        var picked by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }

        @Composable
        fun Face(card: Int, size: Int, color: Color = Ink) {
            if (match == Match.SHIN) Image(pictures.getValue("shin_${card + 3}"), match.cards[card].text, Modifier.fillMaxSize().padding(8.dp))
            else Line(match.cards[card].text, size.sp, Modifier.padding(4.dp), color, 3)
        }

        @Composable
        fun Slot(slot: Int, modifier: Modifier, empty: Color = Color(0xFF4A4D59)) {
            val card = placed[slot] ?: if (solved) match.right.indexOfFirst { slot in it } else null
            val name = card?.let { match.cards[it] } ?: if (match == Match.ROOMS && slot == 4) Piece.YAD.reading else if (match == Match.SHIN) if (slot == 0) rightSide else leftSide else placeNames[slot]
            val lit = card == null && (over == slot || hint.visible && picked?.let { slot in match.right[it] } == true)
            Box(modifier.clip(RoundedCornerShape(10.dp)).background(if (card != null) parchment else if (lit) Color(0xFFFFC23C) else empty).onGloballyPositioned { places[slot] = it.boundsInRoot() }
                .answerClick(onPreview = { reader.preview(name) }) { picked?.takeIf { card == null }?.let { act(put(it, slot)) } ?: reader.preview(name) }.testTag("slot-$slot"), Alignment.Center) { if (card != null) Face(card, 17) }
        }

        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            match.title?.let { title ->
                Line(title.text, 22.sp, Modifier.fillMaxWidth().background(Color(0xFF2F4F8A), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(title) }) { reader.preview(title) }.padding(8.dp).testTag("title"), Color.White, 1)
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF7FA9DC), Color(0xFF5B7FB8)))).padding(12.dp), Alignment.Center) {
                val high = maxHeight
                when (match) {
                    Match.ROOMS, Match.RASHI, Match.TAM -> Column(Modifier.widthIn(max = 620.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                        // The box from its front, open. The first place is at the right of whoever looks at it.
                        val rooms = high * if (match == Match.ROOMS) 0.36f else 0.62f
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth(0.9f).height(rooms).background(leather, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).padding(8.dp), Arrangement.spacedBy(6.dp)) { for (slot in 0..3) Slot(slot, Modifier.weight(1f).fillMaxHeight()) }
                            Line(if (match == Match.ROOMS) Piece.ROSH.reading.text else "", 18.sp, Modifier.fillMaxWidth().background(leather, RoundedCornerShape(6.dp)).padding(3.dp), Color.White, 1)
                        }
                        if (match == Match.ROOMS) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth(0.42f).height(rooms).background(leather, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).padding(8.dp)) { Slot(4, Modifier.fillMaxSize()) }
                            Line(Piece.YAD.reading.text, 18.sp, Modifier.fillMaxWidth(0.55f).background(leather, RoundedCornerShape(6.dp)).padding(3.dp), Color.White, 1)
                        }
                    }
                    Match.ASHKENAZ, Match.SEPHARAD -> Row(Modifier.widthIn(max = 620.dp), Arrangement.spacedBy(12.dp)) {
                        for ((slot, piece) in listOf(Piece.YAD, Piece.ROSH).withIndex()) Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                            Image(pictures.getValue(piece.picture), null, Modifier.height(high * 0.42f).answerClick(onPreview = { reader.preview(piece.reading) }) { reader.preview(piece.reading) })
                            Line(piece.reading.text, 22.sp, color = Color.White, lines = 1)
                            Slot(slot, Modifier.fillMaxWidth().height(minOf(high * 0.3f, 110.dp)), Color(0x55FFFFFF))
                        }
                    }
                    Match.SHIN -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        // He looks at the player, so his right side is at the left.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (part in 0..2) if (part == 1) Box(Modifier.weight(1.3f).widthIn(max = 420.dp).aspectRatio(400f / 450f)) {
                                for (name in listOf("tefillin_boy", "tefillin_rosh_worn")) Image(pictures.getValue(name), null, Modifier.fillMaxSize())
                            } else {
                                val side = if (part == 0) rightSide else leftSide
                                Column(Modifier.weight(1f).widthIn(max = 220.dp).background(leather, RoundedCornerShape(14.dp)).padding(8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                                    Slot(part / 2, Modifier.fillMaxWidth().aspectRatio(1f))
                                    Line(side.text, 20.sp, Modifier.answerClick(onPreview = { reader.preview(side) }) { reader.preview(side) }, Color.White, 1)
                                }
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(order, { it !in placed.values }, if (match == Match.SHIN) 104.dp else 76.dp, if (match.cards.size == 5) 3 else 2) { card, modifier ->
                DragCard("card-$card", match.cards[card], picked == card, if (missed == card) shake.value else 0f, places, reader, { over = it }, { act(put(card, it)) }, {
                    picked = card
                    reader.preview(match.cards[card])
                }, modifier, words = true) { Box(Modifier.fillMaxSize().background(parchment), Alignment.Center) { Face(card, 19) } }
            }
        }
    }
}

/** The leaves of the year. Every day of תפילין is stamped, and a day that is a sign by itself stays clean. */
internal class DaysRound(val days: List<Day>) : Challenge {
    override val question = daysQuestion
    override val source = "שבת ויום טוב הם אות בעצמם"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = days.map { it.reading } + dayIsSign
    override val completionReading get() = daysDone
    override val missReading get() = dayIsSign
    override val varietyKey get() = days.joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 480.dp
    override val progressValue get() = stamped.size

    internal var stamped by mutableStateOf(emptySet<Day>())
        private set
    private var missed by mutableStateOf<Day?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun stamp(day: Day): Boolean? {
        if (day in stamped) return null
        hint.dismiss()
        if (!day.worn) {
            missed = day
            attempt++
            return false
        }
        stamped = stamped + day
        return if (stamped.size == days.count { it.worn }) true else null
    }

    override fun onNumber(index: Int): Boolean? = days.getOrNull(index)?.let(::stamp)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("tefillin_rosh"))
        val shake = rememberShake(attempt)
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            val columns = if (maxWidth > 620.dp) 4 else 2
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
                for (row in days.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                    for (day in row) {
                        val done = day in stamped || solved && day.worn
                        Pressable(Modifier.weight(1f).fillMaxHeight().graphicsLayer { if (missed == day) translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value }, if (hint.visible && day.worn && !done) Color(0xFFFFD98A) else parchment, Color(0x33000000), tag = "day-$day",
                            onPreview = { reader.preview(day.reading) }, onClick = {
                                if (!solved) {
                                    val result = stamp(day)
                                    if (result == null) reader.preview(day.reading) else answer(result)
                                }
                            }) {
                            Box(Modifier.fillMaxWidth().height(14.dp).background(Color(0xFFC94B3C)))
                            Column(Modifier.fillMaxSize().padding(top = 18.dp, bottom = 6.dp, start = 6.dp, end = 6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                                Line(day.reading.text, 21.sp)
                                Box(Modifier.weight(1f, false).heightIn(max = 90.dp).fillMaxWidth(), Alignment.Center) { if (done) Image(pictures.getValue("tefillin_rosh"), null, Modifier.fillMaxHeight()) }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        fun deal(random: Random) = DaysRound((Day.entries.filter { it.worn }.shuffled(random).take(5) + Day.entries.filter { !it.worn }.shuffled(random).take(3)).shuffled(random))
    }
}
