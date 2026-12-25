package com.doradsoft.ulpan.currency

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.money.moneyReading
import com.doradsoft.ulpan.money.moneyText
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val orderQuestion = Reading("סד|רו מ|ה|זול ל|י|קר", "sad|ʁˈu me|ha|zˈol la|ja|kˈaʁ")
private val cheaper = Reading("יש זול יו|תר", "jˈeʃ zˈol jo|tˈeʁ")
private val inOrder = Reading("מ|ה|זול ל|י|קר!", "me|ha|zˈol la|ja|kˈaʁ")

/** One shop abroad, and the price of the camera there. */
internal class Shop(val currency: Currency, val price: Int)

/** The same camera in three countries. The player taps the shops from cheap to dear, and every right one shows its price in shekels. */
internal class ShopsRound(val rates: List<Rate>, val shops: List<Shop>) : Challenge {
    override val question = orderQuestion
    override val source = "אותה מצלמה בשלוש מדינות. שערי תרגול בלבד"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = shops.map { it.currency.amount(it.price) } + rates.map { it.reading }
    override val completionReading get() = inOrder
    override val missReading get() = cheaper
    override val varietyKey get() = shops.joinToString { it.currency.text(it.price) }
    override val hint = TimedHint(8000)
    override val minimumHeight = 560.dp
    override val progressValue get() = chosen.size

    fun shekels(shop: Shop) = rates.first { it.currency == shop.currency }.shekels(shop.price)
    val order = shops.sortedBy(::shekels)

    internal var chosen by mutableStateOf(emptyList<Shop>())
        private set
    private var wrong by mutableStateOf<Shop?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun choose(shop: Shop): Boolean? {
        if (shop in chosen) return null
        hint.dismiss()
        if (shop != order[chosen.size]) {
            wrong = shop
            attempt++
            return false
        }
        chosen = chosen + shop
        return if (chosen.size == shops.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = shops.getOrNull(index)?.let(::choose)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(shops.map { it.currency.picture } + "camera")
        val shake = rememberShake(attempt)
        @Composable
        fun Stand(shop: Shop, modifier: Modifier) {
            val place = chosen.indexOf(shop)
            val lit = !solved && hint.visible && shop == order.getOrNull(chosen.size)
            val reading = shop.currency.amount(shop.price)
            Row(modifier.graphicsLayer { if (wrong == shop) translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value }.clip(RoundedCornerShape(16.dp)).background(Color.White)
                .border(if (lit || place >= 0) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else if (place >= 0) Color(0xFF3FA35B) else Color(0xFFDFD5BF), RoundedCornerShape(16.dp))
                .answerClick(enabled = !solved, onPreview = { reader.preview(reading) }) {
                    val result = choose(shop)
                    if (result == null) reader.preview(moneyReading(shekels(shop) * 100))
                    result?.let(answer)
                }.testTag("shop-${shop.currency}").semantics { contentDescription = "${shop.currency.country.text} ${reading.text}" }, Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Image(pictures.getValue(shop.currency.picture), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Image(pictures.getValue("camera"), null, Modifier.align(Alignment.BottomCenter).fillMaxHeight(0.62f))
                    if (place >= 0) Text("${place + 1}", Modifier.align(Alignment.TopStart).padding(8.dp).background(Color(0xFF3FA35B), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 2.dp),
                        color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 25.sp)
                }
                Column(Modifier.width(112.dp).padding(6.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                    Text(shop.currency.text(shop.price), Modifier.fillMaxWidth().background(Color(0xFFFFE36B), RoundedCornerShape(8.dp)), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp, lineHeight = 29.sp, maxLines = 1, textAlign = TextAlign.Center)
                    if (place >= 0) Text(moneyText(shekels(shop) * 100), color = Color(0xFF1E6B36), fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, lineHeight = 26.sp)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            if (maxWidth > 620.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp)) {
                RateBoard(rates, null, reader, Modifier.width(230.dp).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(10.dp)) { for (shop in shops) Stand(shop, Modifier.fillMaxWidth().weight(1f)) }
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
                RateBoard(rates, null, reader, Modifier.fillMaxWidth())
                for (shop in shops) Stand(shop, Modifier.fillMaxWidth().weight(1f))
            }
        }
    }

    companion object {
        fun deal(random: Random): ShopsRound {
            while (true) {
                val rates = listOf(Rate(Currency.DOLLAR, (32..38).random(random) * 10), Rate(Currency.EURO, (39..44).random(random) * 10), Rate(Currency.YEN, 250, per = 100))
                val shops = listOf(Shop(Currency.DOLLAR, listOf(10, 20).random(random)), Shop(Currency.EURO, listOf(10, 20).random(random)), Shop(Currency.YEN, listOf(1200, 1600, 2000, 2800).random(random)))
                val round = ShopsRound(rates, shops.shuffled(random))
                val prices = round.order.map(round::shekels)
                if (prices.zipWithNext().all { (a, b) -> b - a >= 3 }) return round
            }
        }
    }
}

private val rateQuestion = Reading("ה|זי|זו את ה|ש|ער", "ha|zˈi|zu ʔˈet ha|ʃˈa|ʔaʁ")
private val shouldCost = Reading("צרי|כה ל|ע|לות", "tsʁi|χˈa la|ʔa|lˈot")
private val stronger = Reading("ה|ש|קל הת|ח|זק!", "ha|ʃˈe|kel hit|χa|zˈek")
private val weaker = Reading("ה|ש|קל נ|ח|לש!", "ha|ʃˈe|kel ne|χe|lˈaʃ")

/** A bag costs 100 dollars. The player moves the rate until the bag costs the wanted shekels, and sees when the shekel gets stronger. */
internal class RateRound(val start: Int, val target: Int) : Challenge {
    override val question = rateQuestion
    override val source = if (target < start) "פחות שקלים לדולר: השקל חזק יותר" else "יותר שקלים לדולר: השקל חלש יותר"
    override val autoReadings get() = listOf(shouldCost + moneyReading(target * 100))
    override val readings get() = emptyList<Reading>()
    override val completionReading get() = if (target < start) stronger else weaker
    override val varietyKey get() = "$start:$target"
    override val hint = TimedHint(6000)
    override val minimumHeight = 520.dp

    internal var rate by mutableIntStateOf(start)
        private set

    internal fun move(to: Int) {
        hint.dismiss()
        rate = (to / 10f).roundToInt() * 10
        rate = rate.coerceIn(LOW, HIGH)
    }

    /** The rate was let go. */
    internal fun settle(): Boolean? = if (rate == target) true else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("suitcase"))
        val shown by animateFloatAsState((rate - LOW).toFloat() / (HIGH - LOW), label = "rate")
        fun done() {
            if (solved) return
            val result = settle()
            if (result == null) reader.preview(moneyReading(rate))
            result?.let(answer)
        }
        val latest by rememberUpdatedState(::done)
        val frozen by rememberUpdatedState(solved)
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Color(0xFFDFD5BF), RoundedCornerShape(16.dp)).padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$100", Modifier.background(Color(0xFFFFE36B), RoundedCornerShape(8.dp)).padding(horizontal = 14.dp), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 30.sp)
                    Image(pictures.getValue("suitcase"), null, Modifier.weight(1f))
                    Text(moneyText(rate * 100), Modifier.testTag("price"), color = if (rate == target) Color(0xFF2E8B45) else Color(0xFFB53A24), fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 42.sp)
                }
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(10.dp)) {
                    val wish = shouldCost + moneyReading(target * 100)
                    Text("${shouldCost.text}\n${moneyText(target * 100)}", Modifier.fillMaxWidth().background(Color(0xFFFFF7D6), RoundedCornerShape(12.dp)).border(2.dp, Color(0xFFE4C768), RoundedCornerShape(12.dp))
                        .answerClick(onPreview = { reader.preview(wish) }) { reader.preview(wish) }.padding(8.dp).testTag("wish"), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp, lineHeight = 30.sp, textAlign = TextAlign.Center)
                    RateBoard(listOf(Rate(Currency.DOLLAR, rate)), null, reader, Modifier.fillMaxWidth().weight(1f))
                }
            }
            // Cheap dollars are on the left and dear ones on the right.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth().height(76.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    @Composable
                    fun Step(by: Int) = Pressable(Modifier.size(54.dp), Color(if (!solved && hint.visible && (target > rate) == (by > 0)) 0xFFE79D13 else 0xFF2F78C8), Color(0x55000000), enabled = !solved,
                        tag = if (by > 0) "up" else "down", onClick = { move(rate + by); done() }, onPreview = { reader.preview(moneyReading(rate + by)) }) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) { Text(if (by > 0) "+" else "−", color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp) }
                    }
                    Step(-10)
                    Canvas(Modifier.weight(1f).fillMaxHeight().testTag("rate").semantics { contentDescription = moneyText(rate) }.teaches("rate", !solved) { size ->
                        val at = Offset(size.width * (0.05f + 0.9f * (rate - LOW) / (HIGH - LOW)), size.height / 2)
                        listOf(at, at + Offset(size.width * 0.15f, 0f), at - Offset(size.width * 0.15f, 0f))
                    }.pointerInput(Unit) {
                        detectDragGestures(onDragEnd = { latest() }) { change, _ ->
                            change.consume()
                            if (!frozen) move(LOW + ((change.position.x - 20.dp.toPx()) / (size.width - 40.dp.toPx()) * (HIGH - LOW)).roundToInt())
                        }
                    }) {
                        val edge = 20.dp.toPx()
                        val wide = size.width - edge * 2
                        drawRoundRect(Color(0xFFD9D2C0), Offset(edge, center.y - 6.dp.toPx()), Size(wide, 12.dp.toPx()), CornerRadius(6.dp.toPx()))
                        drawRoundRect(Color(0xFF4E8F5B), Offset(edge, center.y - 6.dp.toPx()), Size(wide * shown, 12.dp.toPx()), CornerRadius(6.dp.toPx()))
                        for (i in 0..(HIGH - LOW) / 10) drawCircle(Color(0x66FFFFFF), 2.dp.toPx(), Offset(edge + wide * i * 10 / (HIGH - LOW), center.y))
                        val old = edge + wide * (start - LOW) / (HIGH - LOW)
                        drawLine(Color(0xFF7C8794), Offset(old, center.y - 24.dp.toPx()), Offset(old, center.y + 24.dp.toPx()), 3.dp.toPx())
                        drawCircle(Color(0x33000000), 21.dp.toPx(), Offset(edge + wide * shown, center.y + 2.dp.toPx()))
                        drawCircle(Color(0xFFE79D13), 20.dp.toPx(), Offset(edge + wide * shown, center.y))
                        drawCircle(Color.White, 9.dp.toPx(), Offset(edge + wide * shown, center.y))
                    }
                    Step(10)
                }
            }
        }
    }

    companion object {
        const val LOW = 300
        const val HIGH = 430
    }
}
