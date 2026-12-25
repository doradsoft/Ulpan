package com.doradsoft.ulpan.money

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.random.Random

private val moreQuestion = Reading("אי|פה יש יו|תר כ|סף?", "ʔˈej|fo jˈeʃ jo|tˈeʁ kˈe|sef")

/** Two heaps of money on a balance that is still locked. The player says which is worth more, and the balance is let go. Keep in sync with SwiftUI. */
internal class BalanceRound(val left: List<Int>, val right: List<Int>) : Challenge {
    val sums = listOf(left.sum(), right.sum())
    val target = if (sums[0] > sums[1]) 0 else 1
    override val question = moreQuestion
    override val source = "הרבה מטבעות הם לא תמיד הרבה כסף"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = (left + right).distinct().map(::moneyReading) + sums.map(::moneyReading)
    override val completionReading get() = moneyReading(sums[target])
    override val missReading get() = moneyReading(sums[1 - target])
    override val varietyKey get() = "$left:$right"
    override val hint = TimedHint(6000)
    override val minimumHeight = 480.dp

    private var attempt by mutableIntStateOf(0)

    internal fun choose(side: Int): Boolean {
        hint.dismiss()
        if (side == target) return true
        attempt++
        return false
    }

    override fun onNumber(index: Int): Boolean? = if (index in 0..1) choose(index) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        // 1 when the right pan is down.
        val tilt = remember { Animatable(0f) }
        val way = if (target == 1) 1f else -1f
        LaunchedEffect(solved) { if (solved) tilt.animateTo(way, spring(dampingRatio = 0.35f, stiffness = 60f)) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                tilt.animateTo(way * 0.3f, tween(250))
                tilt.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 120f))
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFDFF1EA)).testTag("balance")) {
                val swing = maxHeight * 0.13f
                val pan = maxWidth * 0.45f
                val unit = minOf(pan / 3.5f, maxHeight * 0.1f, 76.dp)
                Canvas(Modifier.fillMaxSize()) {
                    val dip = swing.toPx() * tilt.value
                    val top = size.height * 0.16f
                    val wood = Color(0xFF8A5B36)
                    val x = listOf(size.width * 0.25f, size.width * 0.75f)
                    drawRect(Color(0xFFD8A873), Offset(0f, size.height * 0.93f), Size(size.width, size.height * 0.07f))
                    drawLine(wood, Offset(center.x, top), Offset(center.x, size.height * 0.93f), 14.dp.toPx())
                    drawRoundRect(wood, Offset(center.x - 60.dp.toPx(), size.height * 0.9f), Size(120.dp.toPx(), size.height * 0.05f), CornerRadius(10.dp.toPx()))
                    val ends = listOf(Offset(x[0], top - dip), Offset(x[1], top + dip))
                    drawLine(Color(0xFFC98F3C), ends[0], ends[1], 12.dp.toPx(), StrokeCap.Round)
                    drawCircle(Color(0xFFE7B84E), 13.dp.toPx(), Offset(center.x, top))
                    for ((side, end) in ends.withIndex()) {
                        val y = size.height * 0.72f + if (side == 0) -dip else dip
                        for (edge in listOf(-1f, 1f)) drawLine(Color(0xFF9A7B4F), end, Offset(end.x + edge * pan.toPx() * 0.48f, y), 3.dp.toPx())
                        drawRoundRect(Color(0xFFE7B84E), Offset(end.x - pan.toPx() / 2, y), Size(pan.toPx(), 14.dp.toPx()), CornerRadius(7.dp.toPx()))
                    }
                }
                for ((side, pieces) in listOf(left, right).withIndex()) {
                    val lit = hint.visible && side == target
                    Column(Modifier.align(if (side == 0) AbsoluteAlignment.TopLeft else AbsoluteAlignment.TopRight).padding(horizontal = maxWidth * 0.025f).width(pan).height(maxHeight * 0.72f)
                        .graphicsLayer { translationY = swing.toPx() * tilt.value * if (side == 0) -1 else 1 }
                        .answerClick(enabled = !solved, onPreview = {}) { answer(choose(side)) }.testTag("pan-$side")
                        .semantics { contentDescription = pieces.joinToString { moneyText(it) } }, Arrangement.Bottom, Alignment.CenterHorizontally) {
                        if (solved) Line(moneyText(sums[side]), 26.sp, Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 3.dp), lines = 1)
                        FlowRow(Modifier.border(if (lit) 5.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(16.dp)).padding(6.dp),
                            Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(5.dp, Alignment.Bottom)) {
                            for (value in pieces) MoneyPiece(value, unit)
                        }
                    }
                }
            }
        }
    }

    companion object {
        /** One heap has few large pieces and the other has many small ones, and either of them may be worth more. */
        fun deal(random: Random): BalanceRound {
            while (true) {
                val few = List((1..2).random(random)) { listOf(1000, 2000, 5000).random(random) }.sortedDescending()
                val many = List((4..6).random(random)) { listOf(50, 100, 200, 500, 1000).random(random) }.sortedDescending()
                val gap = kotlin.math.abs(few.sum() - many.sum())
                if (gap in 100..1500) return if (random.nextBoolean()) BalanceRound(few, many) else BalanceRound(many, few)
            }
        }
    }
}
