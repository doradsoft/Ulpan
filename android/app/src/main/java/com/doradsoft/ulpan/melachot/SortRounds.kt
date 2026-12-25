package com.doradsoft.ulpan.melachot

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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

private val whenQuestion = Reading("מ|תי בור|רים?", "ma|tˈaj boʁ|ʁˈim")
private val howQuestion = Reading("ב|מה בור|רים?", "ba|mˈe boʁ|ʁˈim")
private val whatQuestion = Reading("מה לוק|חים?", "mˈa lok|χˈim")
private val beforeMeal = Reading("לפ|ני ה|סעו|דה", "lif|nˈej ha|sʔu|dˈa")
private val forLater = Reading("ב|בו|קר, ל|ע|רב", "ba|bˈo|keʁ la|ʔˈe|ʁev")
private val byHand = Reading("ב|יד", "ba|jˈad")
private val bySieve = Reading("ב|מס|נ|נת", "be|mis|nˈe|net")
private val near = Reading("ס|מוך ל|סעו|דה", "sa|mˈuχ la|sʔu|dˈa")
private val handOnly = Reading("רק ב|יד", "ʁˈak ba|jˈad")
private val foodOnly = Reading("רק ה|או|כל", "ʁˈak ha|ʔˈo|χel")
private val enjoy = Reading("ב|תי|א|בון!", "be|te|ʔa|vˈon")
private val strawberry = Reading("תות", "tˈut")
private val leaf = Reading("ע|לה", "ʔa|lˈe")

/** Every card goes to its place. A place may hold many cards, and its cards stay on it. */
internal class SortRound(val sorting: Sorting, val places: List<Thing>, val cards: List<Pair<Thing, Int>>) : Challenge {
    override val question get() = sorting.question
    override val source get() = sorting.source
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = (places + cards.map { it.first }).flatMap { listOfNotNull(it.reading, it.said) }.distinct() + sorting.miss
    override val completionReading get() = sorting.done
    override val missReading get() = sorting.miss
    override val varietyKey get() = "${question.text}${cards.map { it.first.reading.text }}"
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Int>())
        private set
    private var missed by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Whether [card] may stay at [place]. The two pots are both a first vessel. */
    private fun fits(card: Int, place: Int) = cards[card].second == place

    internal fun put(card: Int, place: Int): Boolean? {
        if (card in placed) return null
        hint.dismiss()
        // Cards with the same words are one and the same for the player.
        val chosen = cards.indices.firstOrNull { it !in placed && cards[it].first == cards[card].first && fits(it, place) }
        if (chosen == null) {
            missed = card
            attempt++
            return false
        }
        placed = placed + chosen
        return if (placed.size == cards.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((places + cards.map { it.first }).mapNotNull { it.picture })
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        var picked by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        fun act(result: Boolean?) {
            if (solved) return
            if (result == null) placed.lastOrNull()?.let { cards[it].first.said }?.let(reader::preview) else answer(result)
        }
        val pictured = cards.any { it.first.picture != null }
        // Whole sentences take two lines.
        val long = cards.any { it.first.reading.text.length > 13 }
        val colors = listOf(0xFFFFF0C2, 0xFFD9ECFB, 0xFFF9D9DF, 0xFFDDF0D3)
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val columns = if (maxWidth > 620.dp || places.size < 4) places.size else 2
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
                    for (row in places.indices.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                        for (place in row) {
                            val thing = places[place]
                            /** A tap on the place, or on a card in it, lays the chosen card. Without one it reads. */
                            fun touch(reading: Reading) = picked?.takeIf { it !in placed && !solved }?.let { act(put(it, place)) } ?: reader.preview(reading)
                            val lit = !solved && (over == place || hint.visible && picked?.let { it !in placed && fits(it, place) } == true)
                            Column(
                                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(if (lit) Color(0xFFFFC23C) else Color(colors[place])).onGloballyPositioned { frames[place] = it.boundsInRoot() }
                                    .answerClick(onPreview = { reader.preview(thing.reading) }) { touch(thing.reading) }.padding(8.dp).testTag("place-$place"),
                                Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
                            ) {
                                thing.picture?.let { Image(pictures.getValue(it), null, Modifier.weight(1f, false).heightIn(max = 130.dp)) }
                                Line(thing.reading.text, 18.sp)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    for (card in if (solved) cards.indices.toList() else placed) if (cards[card].second == place) {
                                        val here = cards[card].first
                                        val picture = here.picture
                                        val said = here.said
                                        if (said != null && picture != null) Row(Modifier.background(Color.White, RoundedCornerShape(12.dp)).answerClick(onPreview = { reader.preview(said) }) { touch(said) }.padding(horizontal = 6.dp, vertical = 3.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                                            Image(pictures.getValue(picture), null, Modifier.size(32.dp))
                                            Line(said.text, 15.sp)
                                        } else if (picture != null) Image(pictures.getValue(picture), here.reading.text, Modifier.size(52.dp).background(Color.White, RoundedCornerShape(12.dp)).answerClick(onPreview = { reader.preview(here.reading) }) { touch(here.reading) }.padding(5.dp))
                                        else Line(here.reading.text, 17.sp, Modifier.background(Color.White, RoundedCornerShape(12.dp)).answerClick(onPreview = { reader.preview(here.reading) }) { touch(here.reading) }.padding(horizontal = 9.dp, vertical = 5.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(cards.indices.toList(), { it !in placed }, if (pictured) 92.dp else if (long) 72.dp else 58.dp, if (cards.size > 4) 3 else 2) { card, modifier ->
                val thing = cards[card].first
                DragCard("card-$card", thing.reading, picked == card, if (missed == card) shake.value else 0f, frames, reader, { over = it }, { act(put(card, it)) }, {
                    picked = card
                    reader.preview(thing.reading)
                }, modifier, words = thing.picture == null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        thing.picture?.let { Image(pictures.getValue(it), null, Modifier.height(54.dp)) }
                        Line(thing.reading.text, if (long) 16.sp else if (thing.picture == null) 19.sp else 16.sp, lines = if (long && !pictured) 2 else 1)
                    }
                }
            }
        }
    }
}

/** Strawberries between leaves, on Shabbat. They are taken out near the meal, by hand, and the leaves stay. */
internal class BorerRound(random: Random) : Challenge {
    /** The things in the bowl, true for a strawberry. */
    val bowl = (List(4) { true } + List(4) { false }).shuffled(random)
    val swapped = random.nextBoolean()
    override val question get() = listOf(whenQuestion, howQuestion, whatQuestion)[stage]
    override val source = "אוכל מתוך פסולת, ביד, סמוך לסעודה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(beforeMeal, forLater, byHand, bySieve, strawberry, leaf, near, handOnly, foodOnly)
    override val completionReading get() = enjoy
    override val missReading get() = listOf(near, handOnly, foodOnly)[stage]
    override val varietyKey get() = "$bowl$swapped"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = stage + taken.size

    /** 0 is when, 1 is with what, and 2 is the picking itself. */
    internal var stage by mutableIntStateOf(0)
        private set
    internal var taken by mutableStateOf(emptyList<Int>())
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun choose(right: Boolean): Boolean? {
        if (stage == 2) return null
        hint.dismiss()
        if (!right) {
            attempt++
            return false
        }
        stage++
        return null
    }

    internal fun take(index: Int): Boolean? {
        if (stage < 2 || index in taken) return null
        hint.dismiss()
        if (!bowl[index]) {
            attempt++
            return false
        }
        taken = taken + index
        return if (taken.size == bowl.count { it }) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("strawberry", "leaves", "hand", "sieve", "challah", "moon", "plate_dairy"))
        val frames = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        val food = Color(0xFFFFF3D0)
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).zIndex(1f).graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }, Alignment.Center) {
                val side = minOf(maxWidth, maxHeight * 1.5f, 560.dp)
                Canvas(Modifier.size(side, side / 1.5f)) {
                    drawOval(Color(0xFF9C5A32), Offset(0f, size.height * 0.06f), Size(size.width, size.height * 0.94f))
                    drawOval(Color(0xFFD97F43), Offset.Zero, Size(size.width, size.height * 0.94f))
                    drawOval(food, Offset(size.width * 0.05f, size.height * 0.06f), Size(size.width * 0.9f, size.height * 0.8f))
                }
                Column(Modifier.width(side * 0.8f), Arrangement.spacedBy(6.dp)) {
                    for (row in bowl.indices.chunked(4)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                        for (i in row) Box(Modifier.weight(1f).aspectRatio(1f)) {
                            val fruit = bowl[i]
                            val gone = i in taken || solved && fruit
                            if (!gone && stage == 2 && !solved) DragCard("bowl-$i", if (fruit) strawberry else leaf, hint.visible && fruit, 0f, frames, reader, { over = it != null }, { act(take(i)) }, { act(take(i)) }, Modifier.fillMaxSize()) {
                                Image(pictures.getValue(if (fruit) "strawberry" else "leaves"), null, Modifier.fillMaxSize().padding(3.dp))
                            } else if (!gone) Image(pictures.getValue(if (fruit) "strawberry" else "leaves"), null, Modifier.fillMaxSize().padding(8.dp))
                        }
                    }
                }
            }
            if (stage < 2 && !solved) Row(Modifier.fillMaxWidth().height(150.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                val options = listOf(true, false).let { if (swapped) it.reversed() else it }
                for (right in options) {
                    val reading = if (stage == 0) if (right) beforeMeal else forLater else if (right) byHand else bySieve
                    val picture = if (stage == 0) if (right) "challah" else "moon" else if (right) "hand" else "sieve"
                    Pressable(Modifier.weight(1f).widthIn(max = 280.dp).fillMaxHeight(), if (hint.visible && right) Color(0xFFFFD98A) else Color.White, Color(0x33000000), tag = "choose-$right", onPreview = { reader.preview(reading) }, onClick = {
                        val result = choose(right)
                        if (result == null) reader.preview(reading) else act(result)
                    }) {
                        Column(Modifier.fillMaxSize().padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                            Image(pictures.getValue(picture), null, Modifier.weight(1f, false))
                            Line(reading.text, 20.sp, lines = 1)
                        }
                    }
                }
            } else Box(Modifier.size(300.dp, 150.dp).background(if (over) Color(0xFFFFD35A) else Color(0xFFD9ECFB), RoundedCornerShape(75.dp)).onGloballyPositioned { frames[Unit] = it.boundsInRoot() }.testTag("plate"), Alignment.Center) {
                Image(pictures.getValue("plate_dairy"), null, Modifier.fillMaxHeight())
                Row { repeat(if (solved) 4 else taken.size) { Image(pictures.getValue("strawberry"), null, Modifier.size(58.dp)) } }
            }
        }
    }
}
