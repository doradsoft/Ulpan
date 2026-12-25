package com.doradsoft.ulpan.moon

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private val whenIsIt = Reading("מ|תי ה|י|ר|ח כ|זה?", "ma|tˈaj ha|ja|ʁˈe|aχ ka|zˈe")
private val otherDay = Reading("ב|יום א|חר", "be|jˈom ʔa|χˈeʁ")
private val wholeMonth = Reading("חו|דש ש|לם!", "χˈo|deʃ ʃa|lˈem")

/** Moons that are hung on their days, over the arc of a month that goes from the right to the left. */
internal class OrderRound(val days: List<Int>, random: Random) : Challenge {
    val cards = days.shuffled(random)
    override val question = whenIsIt
    override val source = "הירח מתמלא עד ט״ו בחודש, ואז מתמעט"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = days.map(::moonName).distinct() + days.map(moonDates::getValue) + otherDay
    override val completionReading get() = wholeMonth
    override val missReading get() = otherDay
    override val varietyKey get() = cards.joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = placed.size
    internal var placed by mutableStateOf(emptySet<Int>())
        private set
    private var wrong by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Puts the moon of [card] on [day]. */
    internal fun put(card: Int, day: Int): Boolean? {
        if (card in placed || day in placed) return null
        hint.dismiss()
        if (card != day) {
            wrong = card
            attempt++
            return false
        }
        placed = placed + day
        return if (placed.size == days.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(days.map(::moonPicture))
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        fun act(card: Int, day: Int) {
            if (!solved) put(card, day)?.let(answer) ?: reader.preview(moonName(card))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF0E1433), Color(0xFF3A4890))))) {
                    val wide = maxWidth
                    val tall = maxHeight
                    val side = minOf(wide / days.size * if (wide > tall) 0.86f else 1.25f, tall * 0.24f, 120.dp)
                    // A narrow sky has a steeper arc, so that the moons do not touch.
                    fun x(i: Int) = side / 2 + 8.dp + (wide - side - 16.dp) * (1 - i / (days.size - 1f))
                    fun y(i: Int) = tall * 0.76f - (tall * 0.76f - side * 0.7f) * sin(PI.toFloat() * i / (days.size - 1))
                    Canvas(Modifier.fillMaxSize()) {
                        for (i in 0..40) drawCircle(Color.White.copy(alpha = 0.4f + 0.3f * sin(clock.floatValue * 1.6f + i)), (1f + i % 3 * 0.6f).dp.toPx(), Offset(size.width * ((i * 37 % 100) / 100f), size.height * ((i * 53 % 100) / 100f)))
                        drawOval(Color(0xFF2F5A4A), Offset(-size.width * 0.2f, size.height * 0.92f), Size(size.width * 1.4f, size.height * 0.5f))
                    }
                    for ((i, day) in days.withIndex()) {
                        val there = solved || day in placed
                        fun tell() = reader.preview(if (there) moonDates.getValue(day) + moonName(day) else moonDates.getValue(day))
                        Column(Modifier.offset(x(i) - side / 2, y(i) - side / 2).width(side), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(side).onGloballyPositioned { frames[day] = it.boundsInRoot() }.clip(CircleShape).background(if (over == day || hint.visible && picked == day) Color(0xFFFFC23C) else Color(0x33FFFFFF)).border(3.dp, Color(0xFFAEB9EC), CircleShape)
                                    .answerClick(onPreview = { tell() }) { picked?.takeIf { !there }?.let { act(it, day) } ?: tell() }.testTag("day-$day"),
                                Alignment.Center,
                            ) { if (there) Image(pictures.getValue(moonPicture(day)), null, Modifier.fillMaxSize().padding(3.dp)) }
                            Line(moonDays.getValue(day), 20.sp, color = Color.White, lines = 1)
                        }
                    }
                }
                if (!solved) Hand(cards, { it !in placed }, 78.dp, 4) { card, modifier ->
                    DragCard("moon-$card", moonName(card), picked == card, if (wrong == card) shake.value else 0f, frames, reader, { over = it }, { act(card, it) }, {
                        picked = card
                        reader.preview(moonName(card))
                    }, modifier) { Box(Modifier.size(68.dp).background(NIGHT, RoundedCornerShape(14.dp)), Alignment.Center) { Image(pictures.getValue(moonPicture(card)), null, Modifier.size(58.dp)) } }
                }
            }
        }
    }
}

private val NIGHT = Color(0xFF1B2248)
