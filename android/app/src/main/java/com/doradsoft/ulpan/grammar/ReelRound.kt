package com.doradsoft.ulpan.grammar

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

private val spinQuestion = Reading("מה ה|מס|פר?", "mˈa ha|mis|pˈaʁ")
private val countAgain = Reading("סופ|רים שוב", "sof|ʁˈim ʃˈuv")
private val otherNumber = Reading("מס|פר א|חר", "mis|pˈaʁ ʔa|χˈeʁ")
private val inMale = Reading("זה ב|ז|כר", "zˈe be|za|χˈaʁ")
private val inFemale = Reading("זה בנ|ק|בה", "zˈe bin|ke|vˈa")
private val allRight = Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom")

/** A machine with a reel of number words. The reel turns until its word fits the things and their name, and a button prints the words. */
internal class ReelRound(val orders: List<Order>, random: Random) : Challenge {
    val reels = orders.map { it.words(random) }
    override val question = spinQuestion
    override val source = "מסובבים את הגלגל, ואז מדפיסים"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = reels.flatten() + orders.flatMap { listOfNotNull(it.before, it.after, it.said) } + listOf(countAgain, otherNumber, inMale, inFemale)
    override val completionReading get() = allRight
    override val missReading get() = missed
    override val varietyKey get() = orders.joinToString { "${it.number}${it.picture}" }
    override val hint = TimedHint(6000)
    override val minimumHeight = 580.dp
    override val progressValue get() = done

    /** How many orders were printed. */
    internal var done by mutableIntStateOf(0)
        private set

    /** The word that shows, in the reel of this order. */
    internal var shown by mutableIntStateOf(0)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)
    internal val order get() = orders[done.coerceAtMost(orders.lastIndex)]
    internal val reel get() = reels[done.coerceAtMost(orders.lastIndex)]

    internal fun turn(by: Int): Reading {
        hint.dismiss()
        shown = (shown + by).mod(reel.size)
        return reel[shown]
    }

    internal fun print(): Boolean? {
        hint.dismiss()
        val word = reel[shown]
        if (word != order.answer) {
            val sameNumber = word == male.getValue(order.number) || word == female.getValue(order.number)
            missed = if (sameNumber) if (order.masculine) inMale else inFemale else if (order.group == Group.PLAIN) otherNumber else countAgain
            attempt++
            return false
        }
        done++
        if (done == orders.size) return true
        shown = 0
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(orders.map { it.picture }.distinct())
        val shake = rememberShake(attempt)
        val turned = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val order = order
        val reel = reel
        val now = if (solved) reel.indexOf(order.answer) else shown
        fun spin(by: Int) {
            if (solved) return
            reader.preview(turn(by))
            scope.launch {
                turned.snapTo(turned.value + by)
                turned.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 300f))
            }
        }
        fun press() {
            if (solved) return
            val said = order.said
            when (val result = print()) {
                null -> reader.preview(said)
                else -> answer(result)
            }
        }
        val red = Color(0xFFD9544A)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f).background(red, RoundedCornerShape(28.dp)).padding(12.dp), Arrangement.spacedBy(10.dp)) {
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).background(Color(0xFFFFF6DC), RoundedCornerShape(20.dp)).padding(8.dp).semantics { contentDescription = "${order.number}" }, Alignment.Center) {
                        val picture = pictures.getValue(order.picture)
                        val wide = maxWidth
                        val tall = maxHeight
                        if (order.group == Group.PLAIN) Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            val side = minOf(tall * 0.8f, wide * 0.42f, 170.dp)
                            Image(picture, null, Modifier.size(side))
                            Line("${order.number}", 84.sp, lines = 1)
                        } else {
                            val ratio = wide / tall
                            val columns = (1..order.number).maxBy { minOf(ratio / it, 1f / ((order.number + it - 1) / it)) }
                            val rows = (order.number + columns - 1) / columns
                            val side = minOf(wide / columns, tall / rows, 120.dp)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                for (row in 0 until rows) Row { repeat(minOf(columns, order.number - row * columns)) { Image(picture, null, Modifier.size(side).padding(side * 0.06f)) } }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().height(174.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        order.after?.let { Name(it, reader, Modifier.weight(1f)) }
                        Column(Modifier.weight(1.25f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                            Turn("▲", "up", Modifier.fillMaxWidth()) { spin(-1) }
                            BoxWithConstraints(
                                Modifier.fillMaxWidth().weight(1f).graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }.clip(RoundedCornerShape(14.dp)).background(Color.White)
                                    .border(4.dp, if (hint.visible && reel[now] == order.answer) Color(0xFF5FAE4B) else Color(0xFF3F4757), RoundedCornerShape(14.dp)).teaches("reel", !solved, 0.5f to 0.8f, 0.5f to 0.2f).pointerInput(done, solved) {
                                        if (solved) return@pointerInput
                                        var left = 0f
                                        detectVerticalDragGestures(onDragStart = { left = 0f }) { change, move ->
                                            change.consume()
                                            left += move
                                            val step = 44.dp.toPx()
                                            if (abs(left) > step) {
                                                spin(if (left < 0) 1 else -1)
                                                left = 0f
                                            }
                                        }
                                    }.answerClick(enabled = !solved, onPreview = { reader.preview(reel[now]) }) { reader.preview(reel[now]) }.testTag("reel").semantics { contentDescription = reel[now].text },
                                Alignment.Center,
                            ) {
                                val step = maxHeight * 0.62f
                                for (i in -1..1) Line(reel[(now + i).mod(reel.size)].text, 26.sp, Modifier.offset { IntOffset(0, (step.toPx() * (i + turned.value)).roundToInt()) }.graphicsLayer { alpha = 1 - abs(i + turned.value) * 0.7f }, lines = 1)
                            }
                            Turn("▼", "down", Modifier.fillMaxWidth()) { spin(1) }
                        }
                        order.before?.let { Name(it, reader, Modifier.weight(1f)) }
                    }
                }
                Row(Modifier.fillMaxWidth().height(76.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    // The words that were printed, from the right.
                    FlowRow(Modifier.weight(1f), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp)) {
                        for (printed in orders.take(if (solved) orders.size else done).reversed()) Line(printed.said.text, 15.sp, Modifier.background(Color.White, RoundedCornerShape(10.dp)).answerClick(onPreview = { reader.preview(printed.said) }) { reader.preview(printed.said) }.padding(horizontal = 8.dp, vertical = 5.dp), lines = 1)
                    }
                    if (!solved) Box(Modifier.size(120.dp, 64.dp).background(Color(0xFF3F8F46), RoundedCornerShape(20.dp)).answerClick(onPreview = {}) { press() }.testTag("print"), Alignment.Center) { Line("מדפיסים", 22.sp, color = Color.White, lines = 1) }
                }
            }
        }
    }
}

@Composable
private fun Name(name: Reading, reader: BoardReader<Reading>, modifier: Modifier) = Box(modifier.height(72.dp).background(Color(0xFFFFE9B0), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(name) }) { reader.preview(name) }, Alignment.Center) { Line(name.text, 24.sp, lines = 1) }

@Composable
private fun Turn(sign: String, tag: String, modifier: Modifier, turn: () -> Unit) = Box(modifier.height(44.dp).background(Color(0xFFB23B33), RoundedCornerShape(12.dp)).answerClick(onPreview = {}, onClick = turn).testTag(tag), Alignment.Center) { Line(sign, 20.sp, color = Color.White, lines = 1) }
