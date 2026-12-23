package com.doradsoft.ulpan.currency

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.money.moneyText
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlinx.coroutines.delay
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.sin

internal val payQuestion = Reading("של|מו בש|ק|לים", "ʃal|mˈu biʃ|ka|lˈim")
internal val changeQuestion = Reading("הח|לי|פו ל|אי|רו", "haχ|lˈi|fu le|ʔˈe|ʁo")
internal val payerQuestion = Reading("כ|מה הוא מ|ש|לם?", "kˈa|ma hˈu me|ʃa|lˈem")
internal val takerQuestion = Reading("כ|מה הוא מ|ק|בל?", "kˈa|ma hˈu me|ka|bˈel")
internal val itemCosts = Reading("ה|מ|חיר:", "ha|me|χˈiʁ")
internal val weHave = Reading("יש ל|נו", "jˈeʃ lˈa|nu")
internal val customerBuys = Reading("ה|ל|קו|ח קו|נה", "ha|la|kˈo|aχ ko|nˈe")
internal val customerSells = Reading("ה|ל|קו|ח מו|כר", "ha|la|kˈo|aχ mo|χˈeʁ")
internal val sellRate = Reading("ה|דל|פק מו|כר לו", "ha|del|pˈek mo|χˈeʁ lˈo")
internal val buyRate = Reading("ה|דל|פק קו|נה מ|מ|נו", "ha|del|pˈek ko|nˈe mi|mˈe|nu")

private const val TRAY = 14

/**
 * The exchange counter. The player reads the rate and puts the right money on the tray, and the round ends by itself on the right sum.
 * With [live] the tray shows its worth in the other money. The sum of the wrong column is a [trap], which is a miss with a [reason].
 */
internal class ExchangeRound(
    val rates: List<Rate>, override val question: Reading, val story: Reading, val picture: String, val tag: String, val money: Currency, val drawer: List<Int>, val target: Int,
    val live: Boolean, val trap: Int? = null, val reason: Reading? = null, val buyColumn: Boolean? = null,
) : Challenge {
    override val source = "שערי תרגול בלבד, לא השער של היום"
    override val autoReadings get() = listOf(story)
    override val readings get() = drawer.map(money::amount) + rates.map { it.reading }
    override val completionReading get() = money.amount(target)
    override val missReading get() = reason
    override val varietyKey get() = "${story.text}:$target"
    override val hint = TimedHint(7000)
    override val minimumHeight = 640.dp
    override val progressValue get() = steps

    internal var tray by mutableStateOf(emptyList<Int>())
        private set
    private var steps by mutableIntStateOf(0)
    private var attempt by mutableIntStateOf(0)
    val sum get() = tray.sum()

    private fun settled(): Boolean? = if (sum == target) true else null.also { steps++ }

    /** The sum of the wrong column can also be on the way to the right one, so it is a miss only when it stays on the tray. */
    internal val trapped get() = sum == trap

    internal fun reject(): Boolean {
        attempt++
        return false
    }

    internal fun put(value: Int): Boolean? {
        if (value !in drawer || tray.size >= TRAY || sum == target) return null
        hint.dismiss()
        tray = (tray + value).sortedDescending()
        return settled()
    }

    internal fun takeBack(place: Int): Boolean? {
        if (place !in tray.indices) return null
        hint.dismiss()
        tray = tray.filterIndexed { i, _ -> i != place }
        return settled()
    }

    internal val next: Int? get() = drawer.filter { it <= target - sum }.maxOrNull()

    override fun onNumber(index: Int): Boolean? = drawer.getOrNull(index)?.let(::put)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf(picture))
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        LaunchedEffect(tray) {
            if (trapped && !solved) {
                delay(2500)
                answer(reject())
            }
        }
        fun pay(value: Int) {
            if (solved) return
            val before = tray.size
            val result = put(value)
            if (result == null && tray.size > before) reader.preview(money.amount(value))
            result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                Offer(pictures.getValue(picture), reader, Modifier.weight(1f).fillMaxHeight())
                RateBoard(rates, buyColumn.takeIf { hint.visible || attempt > 0 || solved }, reader, Modifier.weight(if (rates[0].buy != null) 1.5f else 1.15f).fillMaxHeight())
            }
            Box(Modifier.fillMaxWidth().weight(0.85f).onGloballyPositioned { places[Unit] = it.boundsInRoot() }.graphicsLayer { translationX = sin(shake.value * 22f) * 8.dp.toPx() * shake.value }
                .background(if (over) Color(0xFFE79D13) else Color(0xFF8A5B36), RoundedCornerShape(22.dp)).padding(5.dp).background(Color(0xFF2F6F62), RoundedCornerShape(18.dp))
                .padding(8.dp).testTag("tray"), Alignment.Center) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    tray.forEachIndexed { place, value ->
                        Box(Modifier.answerClick(enabled = !solved, onPreview = { reader.preview(money.amount(value)) }) { takeBack(place)?.let(answer) }.testTag("placed-$place")
                            .semantics { contentDescription = money.amount(value).text }) { Piece(money, value, if (tray.size > 6) 66.dp else 84.dp) }
                    }
                }
                if (tray.isNotEmpty()) Row(Modifier.align(Alignment.BottomEnd).background(Color.White, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp).testTag("sum"),
                    Arrangement.spacedBy(6.dp)) {
                    // The worth of the tray in the other money. Shekels that do not make a whole unit are not shown.
                    val rate = rates[0]
                    val worth = if (!live) null else if (money != Currency.SHEKEL) moneyText(rate.shekels(sum) * 100) else if (sum * 100 % rate.sell == 0) rate.currency.text(sum * 100 / rate.sell) else null
                    Text(money.amount(maxOf(sum, 1)).text + if (worth == null) "" else " = \u200E$worth", color = if (sum > target) Color(0xFFB53A24) else Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp, lineHeight = 24.sp, maxLines = 1)
                }
            }
            if (!solved) BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f)) {
                val columns = if (drawer.size > 5 && maxWidth < 620.dp) (drawer.size + 1) / 2 else drawer.size
                val width = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 112.dp)
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                    for (row in drawer.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (value in row) DragCard("cash-$value", money.amount(value), hint.visible && next == value, 0f, places, reader, { over = it != null }, { pay(value) }, { pay(value) },
                            Modifier.size(width, minOf(width * 0.72f, 70.dp))) { Piece(money, value, minOf(width * 0.84f, 92.dp)) }
                    }
                }
            }
        }
    }

    /** What is exchanged, with its price tag. */
    @Composable
    private fun Offer(image: ImageBitmap, reader: BoardReader<Reading>, modifier: Modifier) =
        Column(modifier.background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Color(0xFFDFD5BF), RoundedCornerShape(16.dp))
            .answerClick(onPreview = { reader.preview(story) }) { reader.preview(story) }.padding(8.dp).testTag("story"), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            Text(story.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
            Image(image, null, Modifier.weight(1f))
            Text(tag, Modifier.background(Color(0xFFFFE36B), RoundedCornerShape(8.dp)).padding(horizontal = 14.dp), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp,
                lineHeight = 30.sp, maxLines = 1)
        }
}
